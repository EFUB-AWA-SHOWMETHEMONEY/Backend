package efub.awa.moamoa.notification.dto.response;

public record NotificationSettingResponse(
        Long memberId,
        boolean enabled
) {
    public static NotificationSettingResponse of(Long memberId, boolean enabled) {
        return new NotificationSettingResponse(memberId, enabled);
    }
}
