package efub.awa.moamoa.notification.dto.request;

import jakarta.validation.constraints.NotNull;

public record NotificationSettingRequest(

        //true: 알림 ON, false: 알림 OFF
        @NotNull(message = "알림 수신 여부는 필수입니다.")
        Boolean enabled
) {
}
