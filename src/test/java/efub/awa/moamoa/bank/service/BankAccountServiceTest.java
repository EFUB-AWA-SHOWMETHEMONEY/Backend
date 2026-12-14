package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.service.BalanceService;
import efub.awa.moamoa.bank.dto.response.BankAccountDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankAccountListResponse;
import efub.awa.moamoa.bank.dto.response.SubscribeBankProductResponse;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.bank.repository.BankAccountRepository;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BankAccountServiceTest {

    private static final Long MEMBER_ID = 1L;
    private static final Long PRODUCT_ID = 1L;
    private static final Long ACCOUNT_ID = 12L;

    private BankProductRepository bankProductRepository;
    private BankAccountRepository bankAccountRepository;
    private MemberRepository memberRepository;
    private BalanceService balanceService;
    private BankAccountService service;

    private BankProduct product;
    private Member member;

    @BeforeEach
    void setUp() {
        bankProductRepository = mock(BankProductRepository.class);
        bankAccountRepository = mock(BankAccountRepository.class);
        memberRepository = mock(MemberRepository.class);
        balanceService = mock(BalanceService.class);
        service = new BankAccountService(bankProductRepository, bankAccountRepository, memberRepository, balanceService);

        //새싹 예금: 이자율 3.4%, 7일, 최소 100 ~ 최대 1,000
        product = bankProduct(PRODUCT_ID, "새싹 예금", "0.0340", "설명", 7, 100, 1000);
        member = mock(Member.class);
        when(bankProductRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(memberRepository.findById(MEMBER_ID)).thenReturn(Optional.of(member));
        //저장하면 계좌 id가 생긴 것처럼 꾸민다.
        when(bankAccountRepository.save(any(BankAccount.class))).thenAnswer(invocation -> {
            BankAccount account = invocation.getArgument(0);
            ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
            return account;
        });
        when(balanceService.withdraw(anyLong(), anyLong(), any(), any(), anyLong())).thenReturn(200L);
    }

    @Test
    @DisplayName("가입: 계좌를 저장한 뒤 예치금을 차감하고, 가입 결과를 돌려준다")
    void subscribe_success() {
        LocalDateTime before = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        SubscribeBankProductResponse response = service.subscribe(MEMBER_ID, PRODUCT_ID, 1000L);

        LocalDateTime after = LocalDateTime.now();
        assertThat(response.memberId()).isEqualTo(MEMBER_ID);
        assertThat(response.money()).isEqualTo(200L);
        assertThat(response.bankAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(response.bankProductId()).isEqualTo(PRODUCT_ID);
        assertThat(response.bankProductName()).isEqualTo("새싹 예금");
        assertThat(response.startMoney()).isEqualTo(1000L);
        assertThat(response.expectedInterest()).isEqualTo(34L);
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(response.startDate()).isBetween(before, after);
        assertThat(response.startDate().getNano()).isZero();   // 초 단위
        assertThat(response.endDate()).isEqualTo(response.startDate().plusDays(7));
    }

    @Test
    @DisplayName("가입: 저장하는 계좌에는 회원, 상품, 예치금, 예상 이자, ACTIVE 상태가 담긴다")
    void subscribe_savedAccount() {
        service.subscribe(MEMBER_ID, PRODUCT_ID, 1000L);

        ArgumentCaptor<BankAccount> captor = ArgumentCaptor.forClass(BankAccount.class);
        verify(bankAccountRepository).save(captor.capture());
        BankAccount saved = captor.getValue();
        assertThat(saved.getMember()).isSameAs(member);
        assertThat(saved.getBankProduct()).isSameAs(product);
        assertThat(saved.getStartMoney()).isEqualTo(1000L);
        assertThat(saved.getExpectedInterest()).isEqualTo(34L);
        assertThat(saved.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(saved.getMaturityDate()).isEqualTo(saved.getStartDate().plusDays(7));
    }

    @Test
    @DisplayName("가입: 잔액 내역은 BANK_WITHDRAW, 참조 BANK_PRODUCT, 참조 id는 계좌 id이며 계좌 저장 뒤에 차감한다")
    void subscribe_withdrawAfterSave() {
        service.subscribe(MEMBER_ID, PRODUCT_ID, 1000L);

        InOrder inOrder = inOrder(bankAccountRepository, balanceService);
        inOrder.verify(bankAccountRepository).save(any(BankAccount.class));
        inOrder.verify(balanceService).withdraw(eq(MEMBER_ID), eq(1000L), eq(BalanceChangeType.BANK_WITHDRAW),
                eq(ReferenceType.BANK_PRODUCT), eq(ACCOUNT_ID));
    }

    @Test
    @DisplayName("가입: 예상 이자는 소수점 이하를 버린다 (100 x 3.4% = 3.4 -> 3)")
    void subscribe_interestRoundsDown() {
        SubscribeBankProductResponse response = service.subscribe(MEMBER_ID, PRODUCT_ID, 100L);

        assertThat(response.expectedInterest()).isEqualTo(3L);
    }

    @Test
    @DisplayName("가입: 최소 예치금과 최대 예치금 경계값은 가입할 수 있다")
    void subscribe_boundaries() {
        assertThat(service.subscribe(MEMBER_ID, PRODUCT_ID, 100L).startMoney()).isEqualTo(100L);
        assertThat(service.subscribe(MEMBER_ID, PRODUCT_ID, 1000L).startMoney()).isEqualTo(1000L);
    }

    @Test
    @DisplayName("가입: 최소 예치금보다 적으면 DEPOSIT_TOO_LOW, 0과 음수도 같다. 저장·차감하지 않는다")
    void subscribe_tooLow() {
        assertErrorCode(() -> service.subscribe(MEMBER_ID, PRODUCT_ID, 99L), ErrorCode.DEPOSIT_TOO_LOW);
        assertErrorCode(() -> service.subscribe(MEMBER_ID, PRODUCT_ID, 0L), ErrorCode.DEPOSIT_TOO_LOW);
        assertErrorCode(() -> service.subscribe(MEMBER_ID, PRODUCT_ID, -500L), ErrorCode.DEPOSIT_TOO_LOW);

        verify(bankAccountRepository, never()).save(any());
        verify(balanceService, never()).withdraw(anyLong(), anyLong(), any(), any(), anyLong());
    }

    @Test
    @DisplayName("가입: 최대 예치금을 넘으면 DEPOSIT_TOO_HIGH. 저장·차감하지 않는다")
    void subscribe_tooHigh() {
        assertErrorCode(() -> service.subscribe(MEMBER_ID, PRODUCT_ID, 1001L), ErrorCode.DEPOSIT_TOO_HIGH);

        verify(bankAccountRepository, never()).save(any());
        verify(balanceService, never()).withdraw(anyLong(), anyLong(), any(), any(), anyLong());
    }

    @Test
    @DisplayName("가입: 없는 상품이면 BANK_PRODUCT_NOT_FOUND. 저장·차감하지 않는다")
    void subscribe_productNotFound() {
        assertErrorCode(() -> service.subscribe(MEMBER_ID, 404L, 1000L), ErrorCode.BANK_PRODUCT_NOT_FOUND);

        verify(bankAccountRepository, never()).save(any());
        verify(balanceService, never()).withdraw(anyLong(), anyLong(), any(), any(), anyLong());
    }

    @Test
    @DisplayName("가입: 없는 상품이면 예치금이 범위 밖이어도 404가 먼저다")
    void subscribe_productCheckedBeforeRange() {
        assertErrorCode(() -> service.subscribe(MEMBER_ID, 404L, 1L), ErrorCode.BANK_PRODUCT_NOT_FOUND);
    }

    @Test
    @DisplayName("가입: 없는 회원이면 MEMBER_NOT_FOUND. 저장·차감하지 않는다")
    void subscribe_memberNotFound() {
        when(memberRepository.findById(999L)).thenReturn(Optional.empty());

        assertErrorCode(() -> service.subscribe(999L, PRODUCT_ID, 1000L), ErrorCode.MEMBER_NOT_FOUND);

        verify(bankAccountRepository, never()).save(any());
        verify(balanceService, never()).withdraw(anyLong(), anyLong(), any(), any(), anyLong());
    }

    @Test
    @DisplayName("가입: 잔액이 부족해 차감이 실패하면 INSUFFICIENT_BALANCE가 그대로 올라간다 (트랜잭션 롤백으로 계좌도 남지 않는다)")
    void subscribe_insufficientBalance() {
        when(balanceService.withdraw(anyLong(), anyLong(), any(), any(), anyLong()))
                .thenThrow(new CustomException(ErrorCode.INSUFFICIENT_BALANCE));

        assertErrorCode(() -> service.subscribe(MEMBER_ID, PRODUCT_ID, 1000L), ErrorCode.INSUFFICIENT_BALANCE);
    }

    // ---------- 내 계좌 목록 ----------

    //상품 product(새싹 예금)에 가입한 계좌를 만든다. 가입 직후는 ACTIVE다.
    private BankAccount account(Long id, long startMoney, long expectedInterest) {
        LocalDateTime start = LocalDateTime.of(2026, 9, 18, 10, 30, 0);
        BankAccount account = BankAccount.builder()
                .member(member)
                .bankProduct(product)
                .startDate(start)
                .maturityDate(start.plusDays(7))
                .startMoney(startMoney)
                .expectedInterest(expectedInterest)
                .build();
        ReflectionTestUtils.setField(account, "id", id);
        return account;
    }

    @Test
    @DisplayName("내 계좌 목록: 리포지토리가 준 순서(최근 가입순) 그대로, 상품명·금액·만기·상태가 내려간다")
    void getMyBankAccounts() {
        BankAccount newer = account(15L, 1000L, 34L);
        BankAccount older = account(12L, 500L, 17L);
        older.updateStatus(AccountStatus.COMPLETED);
        when(bankAccountRepository.findAllByMemberIdOrderByIdDesc(MEMBER_ID)).thenReturn(List.of(newer, older));

        BankAccountListResponse response = service.getMyBankAccounts(MEMBER_ID);

        assertThat(response.totalCount()).isEqualTo(2);
        assertThat(response.bankAccounts()).extracting("bankAccountId").containsExactly(15L, 12L);
        assertThat(response.bankAccounts()).extracting("bankProductId").containsExactly(PRODUCT_ID, PRODUCT_ID);
        assertThat(response.bankAccounts()).extracting("bankProductName").containsExactly("새싹 예금", "새싹 예금");
        assertThat(response.bankAccounts()).extracting("startMoney").containsExactly(1000L, 500L);
        assertThat(response.bankAccounts()).extracting("expectedInterest").containsExactly(34L, 17L);
        assertThat(response.bankAccounts()).extracting("status")
                .containsExactly(AccountStatus.ACTIVE, AccountStatus.COMPLETED);
        assertThat(response.bankAccounts().get(0).endDate()).isEqualTo(LocalDateTime.of(2026, 9, 25, 10, 30, 0));
    }

    @Test
    @DisplayName("내 계좌 목록: 계좌가 없으면 에러 없이 빈 목록과 totalCount 0을 돌려준다")
    void getMyBankAccounts_empty() {
        when(bankAccountRepository.findAllByMemberIdOrderByIdDesc(MEMBER_ID)).thenReturn(List.of());

        BankAccountListResponse response = service.getMyBankAccounts(MEMBER_ID);

        assertThat(response.bankAccounts()).isEmpty();
        assertThat(response.totalCount()).isZero();
    }

    // ---------- 계좌 상세 ----------

    //owner가 가입한 계좌를 만들고, 상세 조회(findWithBankProductById)에서 조회되게 한다.
    private BankAccount ownedAccount(Long id, Member owner) {
        BankAccount account = account(id, 1000L, 34L);
        ReflectionTestUtils.setField(account, "member", owner);
        when(bankAccountRepository.findWithBankProductById(id)).thenReturn(Optional.of(account));
        return account;
    }

    @Test
    @DisplayName("계좌 상세: 내 계좌면 가입 정보와 상품명, 시작·만기 시각, 상태가 내려간다")
    void getBankAccount() {
        when(member.getId()).thenReturn(MEMBER_ID);
        ownedAccount(12L, member);

        BankAccountDetailResponse response = service.getBankAccount(MEMBER_ID, 12L);

        assertThat(response.memberId()).isEqualTo(MEMBER_ID);
        assertThat(response.bankAccountId()).isEqualTo(12L);
        assertThat(response.bankProductId()).isEqualTo(PRODUCT_ID);
        assertThat(response.bankProductName()).isEqualTo("새싹 예금");
        assertThat(response.startDate()).isEqualTo(LocalDateTime.of(2026, 9, 18, 10, 30, 0));
        assertThat(response.endDate()).isEqualTo(LocalDateTime.of(2026, 9, 25, 10, 30, 0));
        assertThat(response.startMoney()).isEqualTo(1000L);
        assertThat(response.expectedInterest()).isEqualTo(34L);
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("계좌 상세: 종료(COMPLETED)된 내 계좌도 조회된다")
    void getBankAccount_completed() {
        when(member.getId()).thenReturn(MEMBER_ID);
        ownedAccount(12L, member).updateStatus(AccountStatus.COMPLETED);

        assertThat(service.getBankAccount(MEMBER_ID, 12L).status()).isEqualTo(AccountStatus.COMPLETED);
    }

    @Test
    @DisplayName("계좌 상세: 없는 계좌면 BANK_ACCOUNT_NOT_FOUND")
    void getBankAccount_notFound() {
        when(bankAccountRepository.findWithBankProductById(404L)).thenReturn(Optional.empty());

        assertErrorCode(() -> service.getBankAccount(MEMBER_ID, 404L), ErrorCode.BANK_ACCOUNT_NOT_FOUND);
    }

    @Test
    @DisplayName("계좌 상세: 다른 회원의 계좌면 FORBIDDEN_BANK_ACCOUNT_RIGHT")
    void getBankAccount_forbidden() {
        Member other = mock(Member.class);
        when(other.getId()).thenReturn(99L);
        ownedAccount(12L, other);

        assertErrorCode(() -> service.getBankAccount(MEMBER_ID, 12L), ErrorCode.FORBIDDEN_BANK_ACCOUNT_RIGHT);
    }

    private void assertErrorCode(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run)
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(expected);
    }
}