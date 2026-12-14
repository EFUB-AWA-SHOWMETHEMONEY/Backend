package efub.awa.moamoa.notification.dto.response;

public record NotificationReadResponse(
        Long notificationId,
        Boolean isRead,
        int unreadCount
) {
    //읽음 처리가 끝난 응답이므로 isRead는 항상 true
    public static NotificationReadResponse of(Long notificationId, int unreadCount) {
        return new NotificationReadResponse(notificationId, true, unreadCount);
    }
}
