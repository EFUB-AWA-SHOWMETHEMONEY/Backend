package efub.awa.moamoa.notification.listener;

import efub.awa.moamoa.notification.event.NotificationEvent;
import efub.awa.moamoa.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    //원래 작업의 트랜잭션이 커밋된 뒤에 알림을 저장한다. (롤백되면 이 메서드는 호출되지 않아 알림도 만들어지지 않는다)
    //fallbackExecution: 트랜잭션 밖에서 발행된 이벤트도 버리지 않고 바로 처리한다.
    //알림 저장이 실패해도 원래 작업은 이미 끝났으므로 예외를 밖으로 던지지 않고 로그만 남긴다.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotification(NotificationEvent event) {
        try {
            notificationService.createNotification(event.memberId(), event.type(), event.content());
        } catch (Exception e) {
            log.error("알림 저장 실패 - memberId: {}, type: {}", event.memberId(), event.type(), e);
        }
    }
}
