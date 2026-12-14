package efub.awa.moamoa.notification.event;

import efub.awa.moamoa.notification.enums.NotificationType;

//알림 생성 이벤트. 다른 도메인이 발행하면 알림 도메인이 트랜잭션 커밋 후 알림으로 저장한다.
//content(문구)는 발행하는 쪽이 만든다.
public record NotificationEvent(
        Long memberId,
        NotificationType type,
        String content) {}
