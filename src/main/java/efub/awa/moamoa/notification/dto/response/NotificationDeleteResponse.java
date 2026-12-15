package efub.awa.moamoa.notification.dto.response;

public record NotificationDeleteResponse(
        Long notificationId,
        Boolean expired,
        int unreadCount
) {
    //삭제 처리가 끝난 응답이므로 expired는 항상 true
    public static NotificationDeleteResponse of(Long notificationId, int unreadCount) {
        return new NotificationDeleteResponse(notificationId, true, unreadCount);
    }
}
