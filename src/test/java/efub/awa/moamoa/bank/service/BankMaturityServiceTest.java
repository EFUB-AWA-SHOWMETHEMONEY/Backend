package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.service.BalanceService;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.bank.repository.BankAccountRepository;
import efub.awa.moamoa.bank.support.BankNotificationMessages;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.event.NotificationEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BankMaturityServiceTest {

    private static final Long MEMBER_ID = 1L;
    private static final Long ACCOUNT_ID = 12L;

    private BankAccountRepository bankAccountRepository;
    private BalanceService balanceService;
    private ApplicationEventPublisher eventPublisher;
    private BankMaturityService service;

    private BankAccount account;

    @BeforeEach
    void setUp() {
        bankAccountRepository = mock(BankAccountRepository.class);
        balanceService = mock(BalanceService.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new BankMaturityService(bankAccountRepository, balanceService, eventPublisher);

        //새싹 예금에 1,000을 넣은 진행 중 계좌: 예상 이자 34 -> 만기 지급액 1,034
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(MEMBER_ID);
        BankProduct product = bankProduct(1L, "새싹 예금", "0.0340", "설명", 7, 100, 1000);
        LocalDateTime start = LocalDateTime.of(2026, 9, 18, 10, 30, 0);
        account = BankAccount.builder()
                .member(member)
                .bankProduct(product)
                .startDate(start)
                .maturityDate(start.plusDays(7))
                .startMoney(1000L)
                .expectedInterest(34L)
                .build();
        ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
        when(bankAccountRepository.findByIdForUpdate(ACCOUNT_ID)).thenReturn(Optional.of(account));
    }

    @Test
    @DisplayName("만기 처리: 원금 + 이자를 BANK_DEPOSIT으로 지급하고 계좌를 COMPLETED로 바꾼다")
    void settle_success() {
        service.settleMaturedAccount(ACCOUNT_ID);

        verify(balanceService).deposit(eq(MEMBER_ID), eq(1034L), eq(BalanceChangeType.BANK_DEPOSIT),
                eq(ReferenceType.BANK_PRODUCT), eq(ACCOUNT_ID));
        assertThat(account.getStatus()).isEqualTo(AccountStatus.COMPLETED);
    }

    @Test
    @DisplayName("만기 처리: 계좌 주인에게 DEPOSIT 알림 이벤트를 발행한다 (내용은 지급 총액 기준)")
    void settle_publishesNotification() {
        service.settleMaturedAccount(ACCOUNT_ID);

        verify(eventPublisher).publishEvent(new NotificationEvent(MEMBER_ID, NotificationType.DEPOSIT,
                BankNotificationMessages.matured("새싹 예금", 1034L)));
    }

    @Test
    @DisplayName("만기 처리: 지급이 끝난 뒤에 알림 이벤트를 발행한다")
    void settle_depositBeforeEvent() {
        service.settleMaturedAccount(ACCOUNT_ID);

        InOrder inOrder = inOrder(balanceService, eventPublisher);
        inOrder.verify(balanceService).deposit(anyLong(), anyLong(), any(), any(), anyLong());
        inOrder.verify(eventPublisher).publishEvent(any(NotificationEvent.class));
    }

    @Test
    @DisplayName("만기 처리: 이미 COMPLETED인 계좌는 지급도 알림도 하지 않는다 (중복 지급 방지)")
    void settle_alreadyCompleted() {
        account.updateStatus(AccountStatus.COMPLETED);

        service.settleMaturedAccount(ACCOUNT_ID);

        verifyNoInteractions(balanceService, eventPublisher);
        assertThat(account.getStatus()).isEqualTo(AccountStatus.COMPLETED);
    }

    @Test
    @DisplayName("만기 처리: 계좌가 없으면 에러 없이 건너뛴다")
    void settle_accountMissing() {
        when(bankAccountRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());

        service.settleMaturedAccount(404L);

        verifyNoInteractions(balanceService, eventPublisher);
    }

    @Test
    @DisplayName("만기 처리: 지급이 실패하면 예외가 올라가고, 계좌는 ACTIVE 그대로이며 알림도 발행하지 않는다")
    void settle_depositFails() {
        when(balanceService.deposit(anyLong(), anyLong(), any(), any(), anyLong()))
                .thenThrow(new IllegalStateException("지급 실패"));

        assertThatThrownBy(() -> service.settleMaturedAccount(ACCOUNT_ID))
                .isInstanceOf(IllegalStateException.class);

        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("만기 대상 조회: 진행 중(ACTIVE) 계좌를 now 기준으로 조회한다")
    void getMaturedAccountIds() {
        LocalDateTime now = LocalDateTime.of(2026, 9, 25, 10, 31, 0);
        when(bankAccountRepository.findMaturedAccountIds(AccountStatus.ACTIVE, now)).thenReturn(List.of(12L, 15L));

        assertThat(service.getMaturedAccountIds(now)).containsExactly(12L, 15L);
    }
}
