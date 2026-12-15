package efub.awa.moamoa.notification.listener;

import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.event.NotificationEvent;
import efub.awa.moamoa.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationEventListenerTest {

    private NotificationService notificationService;
    private NotificationEventListener listener;

    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        listener = new NotificationEventListener(notificationService);
    }

    @Test
    @DisplayName("이벤트 값 그대로 알림 저장을 요청한다")
    void delegatesToService() {
        listener.onNotification(new NotificationEvent(7L, NotificationType.AUCTION, "내용"));

        verify(notificationService).createNotification(7L, NotificationType.AUCTION, "내용");
    }

    @Test
    @DisplayName("알림 저장이 실패해도 예외를 밖으로 던지지 않는다 (원래 작업에 영향 없음)")
    void swallowsFailure() {
        doThrow(new IllegalStateException("db down"))
                .when(notificationService).createNotification(7L, NotificationType.AUCTION, "내용");

        assertThatCode(() -> listener.onNotification(new NotificationEvent(7L, NotificationType.AUCTION, "내용")))
                .doesNotThrowAnyException();
    }
}
