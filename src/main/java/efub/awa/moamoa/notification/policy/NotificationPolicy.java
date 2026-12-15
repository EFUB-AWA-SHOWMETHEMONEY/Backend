package efub.awa.moamoa.notification.policy;

//알림 확정값. 목록 조회뿐 아니라 읽음·삭제 처리, 알림 생성에서도 같은 값을 쓰도록 한 곳에 둔다.
public final class NotificationPolicy {

    private NotificationPolicy() {}

    //알림 만료 기준(일): 생성된 지 이 기간이 지난 알림은 만료된 알림으로 본다 (expired = true인 알림도 만료)
    public static final long EXPIRE_DAYS = 30;

    //알림 내용 최대 길이 (DB 컬럼 길이). 넘으면 잘라서 저장한다.
    public static final int MAX_CONTENT_LENGTH = 100;
}
