package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.balance.entity.BalanceHistory;
import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.repository.BalanceHistoryRepository;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.bank.repository.BankAccountRepository;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import efub.awa.moamoa.bank.scheduler.BankMaturityScheduler;
import efub.awa.moamoa.bank.support.BankNotificationMessages;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.notification.entity.Notification;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.repository.NotificationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;

//만기 처리는 "지급 + 상태 변경 + 알림"이 한 트랜잭션이고 알림은 커밋 뒤에 저장되므로, 실제로 커밋되는 흐름으로 확인한다.
//(테스트 프로필에서는 스케줄러가 저절로 돌지 않으므로, 스케줄러 메서드를 직접 호출한다. 만든 데이터는 직접 정리한다)
@SpringBootTest
@ActiveProfiles("test")
class BankMaturityServiceIntegrationTest {

    @Autowired
    private BankAccountService bankAccountService;
    @Autowired
    private BankMaturityService bankMaturityService;
    @Autowired
    private BankMaturityScheduler bankMaturityScheduler;
    @Autowired
    private BankAccountRepository bankAccountRepository;
    @Autowired
    private BankProductRepository bankProductRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private BalanceHistoryRepository balanceHistoryRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long productId;
    private Long memberId;

    @BeforeEach
    void setUp() {
        //새싹 예금: 이자율 3.4%, 7일, 최소 100 ~ 최대 1,000
        productId = bankProductRepository.save(
                bankProduct(null, "새싹 예금", "0.0340", "설명", 7, 100, 1000)).getId();
        memberId = memberRepository.save(Member.builder()
                .name("만기").nickname("bank-mtr").age(20).type(MemberType.SELF).capital(5000L).build()).getId();
    }

    @AfterEach
    void tearDown() {
        notificationRepository.deleteAll(notificationsOfMember());
        bankAccountRepository.deleteAll();
        memberRepository.deleteById(memberId);   // 잔액 내역은 회원 삭제 때 함께 삭제된다
        bankProductRepository.deleteById(productId);
    }

    //1,000을 예치해 계좌를 만들고(잔액 5,000 -> 4,000), 만기 시각을 1분 전으로 당겨 만기가 지난 계좌로 만든다.
    private Long subscribeAndMakeMatured() {
        Long accountId = bankAccountService.subscribe(memberId, productId, 1000L).bankAccountId();
        jdbcTemplate.update("update bank_account set maturity_date = ? where id = ?",
                Timestamp.valueOf(LocalDateTime.now().minusMinutes(1)), accountId);
        return accountId;
    }

    //이 테스트 회원의 알림만 조회한다. (다른 테스트가 남긴 알림이 섞이지 않도록)
    private List<Notification> notificationsOfMember() {
        return notificationRepository.findActiveByMemberId(memberId, LocalDateTime.now().minusDays(30));
    }

    private long capital() {
        return memberRepository.findById(memberId).orElseThrow().getCapital();
    }

    private List<BalanceHistory> depositHistories(Long accountId) {
        return balanceHistoryRepository.findAll().stream()
                .filter(h -> h.getType() == BalanceChangeType.BANK_DEPOSIT && accountId.equals(h.getReferenceId()))
                .toList();
    }

    @Test
    @DisplayName("만기 처리하면 원금 + 이자가 잔액에 들어가고, 계좌가 COMPLETED가 되고, 만기 알림이 생긴다")
    void settle() {
        Long accountId = subscribeAndMakeMatured();
        assertThat(capital()).isEqualTo(4000L);

        bankMaturityService.settleMaturedAccount(accountId);

        assertThat(capital()).isEqualTo(5034L);   // 4,000 + 원금 1,000 + 이자 34
        BankAccount account = bankAccountRepository.findById(accountId).orElseThrow();
        assertThat(account.getStatus()).isEqualTo(AccountStatus.COMPLETED);

        List<BalanceHistory> histories = depositHistories(accountId);
        assertThat(histories).hasSize(1);
        assertThat(histories.get(0).getAmount()).isEqualTo(1034L);
        assertThat(histories.get(0).getBalanceAfter()).isEqualTo(5034L);
        assertThat(histories.get(0).getReferenceType()).isEqualTo(ReferenceType.BANK_PRODUCT);

        List<Notification> notifications = notificationsOfMember();
        assertThat(notifications).hasSize(1);
        assertThat(notifications.get(0).getType()).isEqualTo(NotificationType.DEPOSIT);
        assertThat(notifications.get(0).getContent()).isEqualTo(BankNotificationMessages.matured("새싹 예금", 1034L));
        assertThat(notifications.get(0).isRead()).isFalse();
    }

    @Test
    @DisplayName("같은 계좌를 두 번 처리해도 지급과 알림은 한 번뿐이다")
    void settleTwice() {
        Long accountId = subscribeAndMakeMatured();

        bankMaturityService.settleMaturedAccount(accountId);
        bankMaturityService.settleMaturedAccount(accountId);

        assertThat(capital()).isEqualTo(5034L);
        assertThat(depositHistories(accountId)).hasSize(1);
        assertThat(notificationsOfMember()).hasSize(1);
    }

    @Test
    @DisplayName("스케줄러는 만기가 지난 계좌만 처리하고, 아직 만기 전인 계좌는 그대로 둔다")
    void schedulerSettlesOnlyMatured() {
        Long maturedId = subscribeAndMakeMatured();
        Long notYetId = bankAccountService.subscribe(memberId, productId, 500L).bankAccountId();   // 만기는 7일 뒤

        bankMaturityScheduler.settleMaturedAccounts();

        assertThat(bankAccountRepository.findById(maturedId).orElseThrow().getStatus()).isEqualTo(AccountStatus.COMPLETED);
        assertThat(bankAccountRepository.findById(notYetId).orElseThrow().getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(capital()).isEqualTo(5000L - 1000L - 500L + 1034L);
        assertThat(notificationsOfMember()).hasSize(1);
    }

    @Test
    @DisplayName("스케줄러를 다시 실행해도 이미 처리한 계좌는 중복 지급하지 않는다")
    void schedulerIsIdempotent() {
        subscribeAndMakeMatured();

        bankMaturityScheduler.settleMaturedAccounts();
        bankMaturityScheduler.settleMaturedAccounts();

        assertThat(capital()).isEqualTo(5034L);
        assertThat(notificationsOfMember()).hasSize(1);
    }
}
