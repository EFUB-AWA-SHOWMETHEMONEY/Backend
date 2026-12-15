package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.service.BalanceService;
import efub.awa.moamoa.bank.dto.response.BankAccountDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankAccountListResponse;
import efub.awa.moamoa.bank.dto.response.BankAccountResponse;
import efub.awa.moamoa.bank.dto.response.SubscribeBankProductResponse;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.repository.BankAccountRepository;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import efub.awa.moamoa.bank.support.InterestCalculator;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankAccountService {

    private final BankProductRepository bankProductRepository;
    private final BankAccountRepository bankAccountRepository;
    private final MemberRepository memberRepository;
    private final BalanceService balanceService;

    //예금 상품에 가입한다. 계좌 저장과 잔액 차감은 한 트랜잭션이라, 잔액이 부족하는 등 중간에 실패하면 계좌도 만들어지지 않는다.
    //검사 순서: 상품 존재(404) -> 최소 예치금(400) -> 최대 예치금(400) -> 잔액(400, 차감 단계)
    //같은 상품에 여러 번 가입할 수 있다. (가입 횟수 제한 없음)
    @Transactional
    public SubscribeBankProductResponse subscribe(Long memberId, Long productId, Long deposit) {
        BankProduct product = bankProductRepository.findById(productId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 은행 상품 가입 시도 - memberId: {}, productId: {}", memberId, productId);
                    return new CustomException(ErrorCode.BANK_PRODUCT_NOT_FOUND);
                });

        validateDeposit(memberId, product, deposit);

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 회원의 은행 상품 가입 시도 - memberId: {}", memberId);
                    return new CustomException(ErrorCode.MEMBER_NOT_FOUND);
                });

        //시작 시각은 초 단위로 자른다. 만기 시각은 시작 시각 + 상품 기간(일)이다.
        LocalDateTime startDate = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        long expectedInterest = InterestCalculator.calculateExpectedInterest(deposit, product.getInterestRate());

        BankAccount account = bankAccountRepository.save(BankAccount.builder()
                .member(member)
                .bankProduct(product)
                .startDate(startDate)
                .maturityDate(startDate.plusDays(product.getDurationDays()))
                .startMoney(deposit)
                .expectedInterest(expectedInterest)
                .build());

        //잔액 내역의 참조 id는 방금 만든 계좌 id다. 잔액이 부족하면 여기서 예외가 나고 계좌 저장도 함께 롤백된다.
        Long money = balanceService.withdraw(memberId, deposit, BalanceChangeType.BANK_WITHDRAW,
                ReferenceType.BANK_PRODUCT, account.getId());

        log.info("은행 예금 상품 가입 성공 - memberId: {}, productId: {}, bankAccountId: {}, deposit: {}, expectedInterest: {}",
                memberId, productId, account.getId(), deposit, expectedInterest);
        return SubscribeBankProductResponse.of(memberId, money, account);
    }

    //내 계좌를 최근 가입순으로 모두 조회한다. 진행 중(ACTIVE)과 종료(COMPLETED) 계좌를 둘 다 돌려주고, 계좌가 없으면 빈 목록이다.
    //status는 DB 값 그대로다. 만기가 지났어도 만기 처리 전까지는 ACTIVE로 내려간다.
    @Transactional(readOnly = true)
    public BankAccountListResponse getMyBankAccounts(Long memberId) {
        List<BankAccountResponse> bankAccounts = bankAccountRepository.findAllByMemberIdOrderByIdDesc(memberId).stream()
                .map(BankAccountResponse::from)
                .toList();

        log.info("내 은행 계좌 목록 조회 성공 - memberId: {}, count: {}", memberId, bankAccounts.size());
        return BankAccountListResponse.of(bankAccounts, bankAccounts.size());
    }

    //내 계좌 한 건을 상세 조회한다. 진행 중(ACTIVE)과 종료(COMPLETED) 계좌 모두 조회할 수 있다.
    //검사 순서: 존재 여부(404) -> 본인 계좌 여부(403)
    @Transactional(readOnly = true)
    public BankAccountDetailResponse getBankAccount(Long memberId, Long accountId) {
        BankAccount account = bankAccountRepository.findWithBankProductById(accountId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 은행 계좌 조회 - memberId: {}, accountId: {}", memberId, accountId);
                    return new CustomException(ErrorCode.BANK_ACCOUNT_NOT_FOUND);
                });

        if (!account.getMember().getId().equals(memberId)) {
            log.warn("다른 회원의 은행 계좌 조회 시도 - memberId: {}, accountId: {}", memberId, accountId);
            throw new CustomException(ErrorCode.FORBIDDEN_BANK_ACCOUNT_RIGHT);
        }

        log.info("은행 계좌 상세 조회 성공 - memberId: {}, accountId: {}", memberId, accountId);
        return BankAccountDetailResponse.from(account);
    }

    private void validateDeposit(Long memberId, BankProduct product, Long deposit) {
        if (deposit < product.getMinDeposit()) {
            log.warn("최소 예치금 미만으로 가입 시도 - memberId: {}, productId: {}, deposit: {}, min: {}",
                    memberId, product.getId(), deposit, product.getMinDeposit());
            throw new CustomException(ErrorCode.DEPOSIT_TOO_LOW);
        }
        if (deposit > product.getMaxDeposit()) {
            log.warn("최대 예치금 초과로 가입 시도 - memberId: {}, productId: {}, deposit: {}, max: {}",
                    memberId, product.getId(), deposit, product.getMaxDeposit());
            throw new CustomException(ErrorCode.DEPOSIT_TOO_HIGH);
        }
    }
}
