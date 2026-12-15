package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.balance.entity.BalanceHistory;
import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.repository.BalanceHistoryRepository;
import efub.awa.moamoa.bank.dto.response.BankAccountDetailResponse;
import efub.awa.moamoa.bank.dto.response.SubscribeBankProductResponse;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.bank.repository.BankAccountRepository;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

//가입은 "계좌 저장 + 잔액 차감"이 한 트랜잭션이어야 하므로, 실제로 커밋되는 흐름으로 확인한다.
//(테스트 자체를 @Transactional로 감싸면 롤백 여부를 확인할 수 없어서, 직접 만든 데이터를 정리한다)
@SpringBootTest
@ActiveProfiles("test")
class BankAccountServiceIntegrationTest {

    @Autowired
    private BankAccountService bankAccountService;
    @Autowired
    private BankAccountRepository bankAccountRepository;
    @Autowired
    private BankProductRepository bankProductRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private BalanceHistoryRepository balanceHistoryRepository;

    private Long productId;
    private Long memberId;

    @BeforeEach
    void setUp() {
        //새싹 예금: 이자율 3.4%, 7일, 최소 100 ~ 최대 1,000
        productId = bankProductRepository.save(
                bankProduct(null, "새싹 예금", "0.0340", "설명", 7, 100, 1000)).getId();
        memberId = saveMember("bank-sub", 5000L);
    }

    @AfterEach
    void tearDown() {
        bankAccountRepository.deleteAll();
        memberRepository.deleteById(memberId);   // 잔액 내역은 회원 삭제 때 함께 삭제된다
        bankProductRepository.deleteById(productId);
    }

    private Long saveMember(String nickname, long capital) {
        return memberRepository.save(Member.builder()
                .name("가입").nickname(nickname).age(20).type(MemberType.SELF).capital(capital).build()).getId();
    }

    private long capitalOf(Long id) {
        return memberRepository.findById(id).orElseThrow().getCapital();
    }

    @Test
    @DisplayName("가입하면 계좌가 저장되고, 잔액이 예치금만큼 줄고, 잔액 내역이 남는다")
    void subscribe() {
        SubscribeBankProductResponse response = bankAccountService.subscribe(memberId, productId, 1000L);

        assertThat(response.money()).isEqualTo(4000L);
        assertThat(capitalOf(memberId)).isEqualTo(4000L);

        BankAccount account = bankAccountRepository.findById(response.bankAccountId()).orElseThrow();
        assertThat(account.getStartMoney()).isEqualTo(1000L);
        assertThat(account.getExpectedInterest()).isEqualTo(34L);
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(Duration.between(account.getStartDate(), account.getMaturityDate()).toDays()).isEqualTo(7);

        List<BalanceHistory> histories = balanceHistoryRepository.findAll().stream()
                .filter(h -> h.getType() == BalanceChangeType.BANK_WITHDRAW
                        && response.bankAccountId().equals(h.getReferenceId()))
                .toList();
        assertThat(histories).hasSize(1);
        assertThat(histories.get(0).getAmount()).isEqualTo(-1000L);
        assertThat(histories.get(0).getBalanceAfter()).isEqualTo(4000L);
        assertThat(histories.get(0).getReferenceType()).isEqualTo(ReferenceType.BANK_PRODUCT);
    }

    @Test
    @DisplayName("같은 상품에 여러 번 가입할 수 있고, 가입할 때마다 계좌가 따로 생긴다")
    void subscribeTwice() {
        long before = bankAccountRepository.count();

        SubscribeBankProductResponse first = bankAccountService.subscribe(memberId, productId, 1000L);
        SubscribeBankProductResponse second = bankAccountService.subscribe(memberId, productId, 500L);

        assertThat(bankAccountRepository.count()).isEqualTo(before + 2);
        assertThat(first.bankAccountId()).isNotEqualTo(second.bankAccountId());
        assertThat(capitalOf(memberId)).isEqualTo(3500L);
    }

    @Test
    @DisplayName("잔액이 부족하면 INSUFFICIENT_BALANCE이고, 계좌도 남지 않고 잔액도 그대로다")
    void insufficientBalanceRollsBack() {
        Long poorId = saveMember("bank-poor", 500L);
        try {
            long before = bankAccountRepository.count();

            assertThatThrownBy(() -> bankAccountService.subscribe(poorId, productId, 1000L))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);

            assertThat(bankAccountRepository.count()).isEqualTo(before);   // 계좌 저장도 롤백됨
            assertThat(capitalOf(poorId)).isEqualTo(500L);
        } finally {
            memberRepository.deleteById(poorId);
        }
    }

    @Test
    @DisplayName("예치금이 범위를 벗어나면 잔액은 그대로이고 계좌도 만들어지지 않는다")
    void outOfRange() {
        long before = bankAccountRepository.count();

        assertThatThrownBy(() -> bankAccountService.subscribe(memberId, productId, 1001L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.DEPOSIT_TOO_HIGH);
        assertThatThrownBy(() -> bankAccountService.subscribe(memberId, productId, 99L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.DEPOSIT_TOO_LOW);

        assertThat(bankAccountRepository.count()).isEqualTo(before);
        assertThat(capitalOf(memberId)).isEqualTo(5000L);
    }

    @Test
    @DisplayName("가입한 계좌를 상세 조회하면 가입 결과와 같은 값이 나온다")
    void getBankAccountAfterSubscribe() {
        SubscribeBankProductResponse subscribed = bankAccountService.subscribe(memberId, productId, 1000L);

        BankAccountDetailResponse detail = bankAccountService.getBankAccount(memberId, subscribed.bankAccountId());

        assertThat(detail.memberId()).isEqualTo(memberId);
        assertThat(detail.bankAccountId()).isEqualTo(subscribed.bankAccountId());
        assertThat(detail.bankProductId()).isEqualTo(productId);
        assertThat(detail.bankProductName()).isEqualTo("새싹 예금");
        assertThat(detail.startDate()).isEqualTo(subscribed.startDate());
        assertThat(detail.endDate()).isEqualTo(subscribed.endDate());
        assertThat(detail.startMoney()).isEqualTo(1000L);
        assertThat(detail.expectedInterest()).isEqualTo(34L);
        assertThat(detail.status()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("다른 회원의 계좌는 상세 조회할 수 없다 (FORBIDDEN_BANK_ACCOUNT_RIGHT)")
    void getBankAccountOfOtherMember() {
        Long otherId = saveMember("bank-other", 0L);
        try {
            Long accountId = bankAccountService.subscribe(memberId, productId, 1000L).bankAccountId();

            assertThatThrownBy(() -> bankAccountService.getBankAccount(otherId, accountId))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.FORBIDDEN_BANK_ACCOUNT_RIGHT);
        } finally {
            memberRepository.deleteById(otherId);
        }
    }

    @Test
    @DisplayName("없는 계좌는 BANK_ACCOUNT_NOT_FOUND")
    void getBankAccountNotFound() {
        assertThatThrownBy(() -> bankAccountService.getBankAccount(memberId, 999_999L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.BANK_ACCOUNT_NOT_FOUND);
    }
}
