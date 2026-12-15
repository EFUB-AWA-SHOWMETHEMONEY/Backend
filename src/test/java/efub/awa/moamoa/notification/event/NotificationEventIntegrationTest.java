package efub.awa.moamoa.notification.event;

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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

//알림 이벤트가 "커밋된 뒤에만, 별도 트랜잭션으로" 저장되는지 실제 스프링 컨텍스트로 확인한다.
//(테스트 자체를 @Transactional로 감싸면 커밋이 일어나지 않아 확인할 수 없으므로, 직접 트랜잭션을 열고 정리한다)
@SpringBootTest
@ActiveProfiles("test")
class NotificationEventIntegrationTest {

    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private NotificationRepository notificationRepository;

    private TransactionTemplate transaction;
    private Long memberId;

    @BeforeEach
    void setUp() {
        transaction = new TransactionTemplate(transactionManager);
        memberId = memberRepository.save(Member.builder()
                .name("알림").nickname("noti-event").age(20).type(MemberType.SELF).capital(0L).build()).getId();
    }

    @AfterEach
    void tearDown() {
        notificationRepository.deleteAll();
        memberRepository.deleteById(memberId);
    }

    @Test
    @DisplayName("이벤트를 발행한 트랜잭션이 커밋되면 알림이 저장된다")
    void savedAfterCommit() {
        transaction.executeWithoutResult(status ->
                eventPublisher.publishEvent(new NotificationEvent(memberId, NotificationType.AUCTION, "낙찰되었습니다!")));

        List<Notification> saved = notificationRepository.findAll();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getContent()).isEqualTo("낙찰되었습니다!");
        assertThat(saved.get(0).getType()).isEqualTo(NotificationType.AUCTION);
        assertThat(saved.get(0).isRead()).isFalse();
    }

    @Test
    @DisplayName("이벤트를 발행한 트랜잭션이 롤백되면 알림은 만들어지지 않는다")
    void notSavedOnRollback() {
        transaction.executeWithoutResult(status -> {
            eventPublisher.publishEvent(new NotificationEvent(memberId, NotificationType.AUCTION, "낙찰되었습니다!"));
            status.setRollbackOnly();
        });

        assertThat(notificationRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("받는 회원이 없어도 예외 없이 지나가고 알림은 만들어지지 않는다")
    void memberMissingIsSkipped() {
        transaction.executeWithoutResult(status ->
                eventPublisher.publishEvent(new NotificationEvent(999_999L, NotificationType.AUCTION, "낙찰되었습니다!")));

        assertThat(notificationRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("100자를 넘는 내용은 100자로 잘려 저장된다")
    void longContentIsTruncated() {
        transaction.executeWithoutResult(status ->
                eventPublisher.publishEvent(new NotificationEvent(memberId, NotificationType.AUCTION, "가".repeat(150))));

        assertThat(notificationRepository.findAll()).hasSize(1)
                .allSatisfy(n -> assertThat(n.getContent()).hasSize(100));
    }
}
