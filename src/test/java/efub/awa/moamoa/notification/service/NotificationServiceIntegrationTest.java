package efub.awa.moamoa.notification.service;

import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.notification.dto.response.NotificationDeleteResponse;
import efub.awa.moamoa.notification.dto.response.NotificationReadResponse;
import efub.awa.moamoa.notification.entity.Notification;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.repository.NotificationRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

//실제 DB(H2)로 읽음 처리 흐름을 확인한다. 특히 "방금 읽은 알림이 unreadCount에서 빠지는지"는 mock으로는 확인할 수 없다.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationServiceIntegrationTest {

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private EntityManager em;

    private Member me;
    private Member other;

    @BeforeEach
    void setUp() {
        me = memberRepository.save(Member.builder()
                .name("나").nickname("noti-rd-me").age(20).type(MemberType.SELF).capital(0L).build());
        other = memberRepository.save(Member.builder()
                .name("남").nickname("noti-rd-ot").age(21).type(MemberType.SELF).capital(0L).build());
    }

    private Long save(Member member) {
        return notificationRepository.saveAndFlush(Notification.builder()
                .member(member).content("내용").type(NotificationType.AUCTION).build()).getId();
    }

    private void markExpired(Long id) {
        em.createNativeQuery("update notification set expired = true where id = :id")
                .setParameter("id", id)
                .executeUpdate();
        em.clear();
    }

    @Test
    @DisplayName("읽음 처리하면 알림이 읽음으로 바뀌고, 방금 읽은 알림은 unreadCount에서 빠진다")
    void readUpdatesUnreadCount() {
        Long first = save(me);
        save(me);
        save(other);

        NotificationReadResponse response = notificationService.readNotification(me.getId(), first);

        assertThat(response.notificationId()).isEqualTo(first);
        assertThat(response.isRead()).isTrue();
        assertThat(response.unreadCount()).isEqualTo(1);   // 안 읽은 2건 중 1건을 읽음 (다른 회원의 알림은 세지 않는다)
        assertThat(notificationRepository.findById(first).orElseThrow().isRead()).isTrue();
    }

    @Test
    @DisplayName("이미 읽은 알림을 다시 읽음 처리해도 성공하고 unreadCount는 그대로다")
    void readTwiceIsIdempotent() {
        Long first = save(me);
        save(me);

        NotificationReadResponse once = notificationService.readNotification(me.getId(), first);
        NotificationReadResponse twice = notificationService.readNotification(me.getId(), first);

        assertThat(once.unreadCount()).isEqualTo(1);
        assertThat(twice.unreadCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("삭제 처리(expired=true)된 알림은 NOTIFICATION_NOT_FOUND")
    void expiredIsNotFound() {
        Long id = save(me);
        markExpired(id);

        assertThatThrownBy(() -> notificationService.readNotification(me.getId(), id))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    @Test
    @DisplayName("다른 회원의 알림은 FORBIDDEN_NOTIFICATION_RIGHT")
    void otherMembersIsForbidden() {
        Long id = save(other);

        assertThatThrownBy(() -> notificationService.readNotification(me.getId(), id))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN_NOTIFICATION_RIGHT);
    }

    // ---------- 삭제 처리 ----------

    private void markCreatedAt(Long id, LocalDateTime createdAt) {
        em.createNativeQuery("update notification set created_at = :createdAt where id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", id)
                .executeUpdate();
        em.clear();
    }

    @Test
    @DisplayName("삭제 처리하면 expired = true가 되고, 안 읽은 알림이었다면 unreadCount에서 빠진다")
    void deleteUpdatesUnreadCount() {
        Long first = save(me);
        save(me);
        save(other);

        NotificationDeleteResponse response = notificationService.deleteNotification(me.getId(), first);

        assertThat(response.notificationId()).isEqualTo(first);
        assertThat(response.expired()).isTrue();
        assertThat(response.unreadCount()).isEqualTo(1);   // 안 읽은 2건 중 1건 삭제 (다른 회원의 알림은 세지 않는다)
        assertThat(notificationRepository.findById(first).orElseThrow().isExpired()).isTrue();
    }

    @Test
    @DisplayName("삭제 처리해도 행은 지워지지 않고, 목록 조회에서만 사라진다")
    void deletedNotificationDisappearsFromList() {
        Long first = save(me);
        Long second = save(me);

        notificationService.deleteNotification(me.getId(), first);

        assertThat(notificationRepository.findById(first)).isPresent();   // 소프트 삭제라 행은 그대로
        List<Notification> active = notificationRepository.findActiveByMemberId(me.getId(), LocalDateTime.now().minusDays(30));
        assertThat(active).extracting(Notification::getId).containsExactly(second);
    }

    @Test
    @DisplayName("이미 삭제 처리된 알림을 다시 삭제 처리해도 성공한다")
    void deleteTwiceIsIdempotent() {
        Long id = save(me);
        save(me);

        NotificationDeleteResponse once = notificationService.deleteNotification(me.getId(), id);
        NotificationDeleteResponse twice = notificationService.deleteNotification(me.getId(), id);

        assertThat(once.unreadCount()).isEqualTo(1);
        assertThat(twice.unreadCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("생성된 지 30일이 지난 알림도 삭제 처리할 수 있다")
    void deleteOldNotification() {
        Long id = save(me);
        markCreatedAt(id, LocalDateTime.now().minusDays(31));

        NotificationDeleteResponse response = notificationService.deleteNotification(me.getId(), id);

        assertThat(response.expired()).isTrue();
        assertThat(notificationRepository.findById(id).orElseThrow().isExpired()).isTrue();
    }

    @Test
    @DisplayName("삭제 처리된 알림은 읽음 처리 API에서 NOTIFICATION_NOT_FOUND")
    void deletedNotificationCannotBeRead() {
        Long id = save(me);
        notificationService.deleteNotification(me.getId(), id);

        assertThatThrownBy(() -> notificationService.readNotification(me.getId(), id))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    @Test
    @DisplayName("없는 알림은 NOTIFICATION_NOT_FOUND")
    void deleteNotFound() {
        assertThatThrownBy(() -> notificationService.deleteNotification(me.getId(), 999_999L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    @Test
    @DisplayName("다른 회원의 알림은 FORBIDDEN_NOTIFICATION_RIGHT, 삭제 처리되지 않는다")
    void deleteOtherMembersIsForbidden() {
        Long id = save(other);

        assertThatThrownBy(() -> notificationService.deleteNotification(me.getId(), id))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN_NOTIFICATION_RIGHT);
        assertThat(notificationRepository.findById(id).orElseThrow().isExpired()).isFalse();
    }
}
