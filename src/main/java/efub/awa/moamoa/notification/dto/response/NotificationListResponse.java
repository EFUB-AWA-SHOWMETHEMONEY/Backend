package efub.awa.moamoa.notification.dto.response;

import java.util.List;

public record NotificationListResponse(
        int unreadCount,
        List<NotificationResponse> notifications
) {
    public static NotificationListResponse of(int unreadCount, List<NotificationResponse> notifications) {
        return new NotificationListResponse(unreadCount, notifications);
    }
}
