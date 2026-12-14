package efub.awa.moamoa.notification.service;

import efub.awa.moamoa.notification.dto.response.NotificationListResponse;
import efub.awa.moamoa.notification.entity.Notification;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private static final long MEMBER = 7L;

    private NotificationRepository notificationRepository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        service = new NotificationService(notificationRepository);
    }

    // ---------- 픽스처 ----------

    private Notification notification(long id, NotificationType type, String content, boolean read, LocalDateTime createdAt) {
        Notification notification = Notification.builder()
                .member(null)
                .content(content)
                .type(type)
                .build();
        ReflectionTestUtils.setField(notification, "id", id);
        ReflectionTestUtils.setField(notification, "read", read);
        ReflectionTestUtils.setField(notification, "createdAt", createdAt);
        return notification;
    }

    // ---------- 테스트 ----------

    @Test
    @DisplayName("read를 생략하면 필터 없이 전체 조회하고, 응답 필드가 올바르게 매핑된다")
    void getNotifications_withoutRead() {
        LocalDateTime t1 = LocalDateTime.of(2026, 9, 25, 16, 20);
        LocalDateTime t2 = LocalDateTime.of(2026, 9, 24, 9, 0);
        when(notificationRepository.findActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(List.of(
                        notification(55L, NotificationType.AUCTION, "경매에서 낙찰되었습니다!", false, t1),
                        notification(40L, NotificationType.DEPOSIT, "예금 상품이 만기되었습니다.", true, t2)));
        when(notificationRepository.countUnreadActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(1L);

        NotificationListResponse response = service.getNotifications(MEMBER, null);

        assertThat(response.unreadCount()).isEqualTo(1);
        assertThat(response.notifications()).hasSize(2);
        assertThat(response.notifications().get(0).notificationId()).isEqualTo(55L);
        assertThat(response.notifications().get(0).type()).isEqualTo(NotificationType.AUCTION);
        assertThat(response.notifications().get(0).content()).isEqualTo("경매에서 낙찰되었습니다!");
        assertThat(response.notifications().get(0).isRead()).isFalse();
        assertThat(response.notifications().get(0).createdAt()).isEqualTo(t1);
        assertThat(response.notifications().get(1).notificationId()).isEqualTo(40L);
        assertThat(response.notifications().get(1).isRead()).isTrue();
        verify(notificationRepository, never()).findActiveByMemberIdAndRead(anyLong(), any(), anyBoolean());
    }

    @Test
    @DisplayName("read=false면 안 읽은 알림만 조회하고, unreadCount는 필터와 무관하게 전체 안 읽은 개수다")
    void getNotifications_readFalse() {
        when(notificationRepository.findActiveByMemberIdAndRead(eq(MEMBER), any(LocalDateTime.class), eq(false)))
                .thenReturn(List.of(notification(55L, NotificationType.AUCTION, "안 읽은 알림", false, LocalDateTime.now())));
        when(notificationRepository.countUnreadActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(3L);

        NotificationListResponse response = service.getNotifications(MEMBER, false);

        assertThat(response.notifications()).hasSize(1);
        assertThat(response.unreadCount()).isEqualTo(3);
        verify(notificationRepository, never()).findActiveByMemberId(anyLong(), any());
    }

    @Test
    @DisplayName("read=true면 읽은 알림만 조회한다")
    void getNotifications_readTrue() {
        when(notificationRepository.findActiveByMemberIdAndRead(eq(MEMBER), any(LocalDateTime.class), eq(true)))
                .thenReturn(List.of(notification(40L, NotificationType.DEPOSIT, "읽은 알림", true, LocalDateTime.now())));
        when(notificationRepository.countUnreadActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(2L);

        NotificationListResponse response = service.getNotifications(MEMBER, true);

        assertThat(response.notifications()).hasSize(1);
        assertThat(response.notifications().get(0).isRead()).isTrue();
        assertThat(response.unreadCount()).isEqualTo(2);
        verify(notificationRepository, never()).findActiveByMemberId(anyLong(), any());
    }

    @Test
    @DisplayName("알림이 없으면 빈 배열과 unreadCount 0을 반환한다")
    void getNotifications_empty() {
        when(notificationRepository.findActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(notificationRepository.countUnreadActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(0L);

        NotificationListResponse response = service.getNotifications(MEMBER, null);

        assertThat(response.unreadCount()).isZero();
        assertThat(response.notifications()).isEmpty();
    }

    @Test
    @DisplayName("만료 기준 시각은 현재 시각에서 30일을 뺀 값이고, 목록과 개수 조회에 같은 값을 쓴다")
    void getNotifications_usesSameThreshold() {
        when(notificationRepository.findActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(notificationRepository.countUnreadActiveByMemberId(eq(MEMBER), any(LocalDateTime.class)))
                .thenReturn(0L);

        LocalDateTime before = LocalDateTime.now();
        service.getNotifications(MEMBER, null);
        LocalDateTime after = LocalDateTime.now();

        ArgumentCaptor<LocalDateTime> listThreshold = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> countThreshold = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(notificationRepository).findActiveByMemberId(eq(MEMBER), listThreshold.capture());
        verify(notificationRepository).countUnreadActiveByMemberId(eq(MEMBER), countThreshold.capture());

        assertThat(countThreshold.getValue()).isEqualTo(listThreshold.getValue());
        assertThat(Duration.between(before.minusDays(30), listThreshold.getValue()).abs())
                .isLessThanOrEqualTo(Duration.between(before, after).plusSeconds(1));
    }
}
