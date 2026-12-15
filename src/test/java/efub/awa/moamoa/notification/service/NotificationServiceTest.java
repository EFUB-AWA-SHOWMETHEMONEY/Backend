package efub.awa.moamoa.notification.service;

import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.notification.dto.response.NotificationDeleteResponse;
import efub.awa.moamoa.notification.dto.response.NotificationListResponse;
import efub.awa.moamoa.notification.dto.response.NotificationReadResponse;
import efub.awa.moamoa.notification.dto.response.NotificationSettingResponse;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private static final long MEMBER = 7L;

    private NotificationRepository notificationRepository;
    private MemberRepository memberRepository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        memberRepository = mock(MemberRepository.class);
        service = new NotificationService(notificationRepository, memberRepository);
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


    // ---------- 알림 생성 ----------

    private Member memberExists() {
        Member member = mock(Member.class);
        when(memberRepository.findById(MEMBER)).thenReturn(Optional.of(member));
        return member;
    }

    private Notification savedNotification() {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("알림 생성: 회원, 종류, 내용으로 알림을 저장한다 (읽지 않음, 만료 아님)")
    void createNotification_saves() {
        Member member = memberExists();

        service.createNotification(MEMBER, NotificationType.AUCTION, "밀짚모자 경매에서 낙찰되었습니다!");

        Notification saved = savedNotification();
        assertThat(saved.getMember()).isSameAs(member);
        assertThat(saved.getType()).isEqualTo(NotificationType.AUCTION);
        assertThat(saved.getContent()).isEqualTo("밀짚모자 경매에서 낙찰되었습니다!");
        assertThat(saved.isRead()).isFalse();
        assertThat(saved.isExpired()).isFalse();
    }

    @Test
    @DisplayName("알림 생성: 100자 이하는 그대로, 100자를 넘으면 100자로 잘라 저장한다")
    void createNotification_truncatesOverHundred() {
        memberExists();
        String exactly100 = "가".repeat(100);

        service.createNotification(MEMBER, NotificationType.AUCTION, exactly100);
        service.createNotification(MEMBER, NotificationType.AUCTION, "나".repeat(150));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(0).getContent()).isEqualTo(exactly100);
        assertThat(captor.getAllValues().get(1).getContent()).isEqualTo("나".repeat(100));
    }

    @Test
    @DisplayName("알림 생성: 2칸짜리 문자(이모지)가 경계에 있어도 반으로 잘리지 않는다")
    void createNotification_truncatesByCodePoint() {
        memberExists();
        String emoji = "\uD83D\uDE00";
        String content = "가".repeat(99) + emoji + "나";   // 101자 (이모지가 100번째 문자)

        service.createNotification(MEMBER, NotificationType.AUCTION, content);

        String saved = savedNotification().getContent();
        assertThat(saved.codePointCount(0, saved.length())).isEqualTo(100);
        assertThat(saved).endsWith(emoji);
    }

    @Test
    @DisplayName("알림 생성: 받는 회원이 없으면 저장하지 않는다")
    void createNotification_memberMissing() {
        when(memberRepository.findById(MEMBER)).thenReturn(Optional.empty());

        service.createNotification(MEMBER, NotificationType.AUCTION, "내용");

        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    @DisplayName("알림 생성: 회원 ID, 종류, 내용이 비어 있으면 저장하지 않는다")
    void createNotification_invalidValues() {
        memberExists();

        service.createNotification(null, NotificationType.AUCTION, "내용");
        service.createNotification(MEMBER, null, "내용");
        service.createNotification(MEMBER, NotificationType.AUCTION, null);
        service.createNotification(MEMBER, NotificationType.AUCTION, "   ");

        verify(notificationRepository, never()).save(any(Notification.class));
    }


    // ---------- 알림 ON/OFF ----------

    //실제 Member로 alarm 값이 바뀌는지 확인한다. (가입 직후 기본값은 true)
    private Member realMember() {
        Member member = Member.builder()
                .name("나").nickname("setting").age(20).type(MemberType.SELF).capital(0L).build();
        ReflectionTestUtils.setField(member, "id", MEMBER);
        when(memberRepository.findById(MEMBER)).thenReturn(Optional.of(member));
        return member;
    }

    @Test
    @DisplayName("알림 ON/OFF: false로 요청하면 alarm이 false로 바뀌고 변경된 값을 반환한다")
    void updateSetting_off() {
        Member member = realMember();
        assertThat(member.isAlarm()).isTrue();

        NotificationSettingResponse response = service.updateSetting(MEMBER, false);

        assertThat(member.isAlarm()).isFalse();
        assertThat(response.memberId()).isEqualTo(MEMBER);
        assertThat(response.enabled()).isFalse();
    }

    @Test
    @DisplayName("알림 ON/OFF: OFF였던 회원이 true로 요청하면 다시 켜진다")
    void updateSetting_on() {
        Member member = realMember();
        member.updateAlarm(false);

        NotificationSettingResponse response = service.updateSetting(MEMBER, true);

        assertThat(member.isAlarm()).isTrue();
        assertThat(response.enabled()).isTrue();
    }

    @Test
    @DisplayName("알림 ON/OFF: 같은 값을 다시 보내도 에러 없이 같은 결과를 반환한다 (멱등)")
    void updateSetting_idempotent() {
        Member member = realMember();

        NotificationSettingResponse first = service.updateSetting(MEMBER, false);
        NotificationSettingResponse second = service.updateSetting(MEMBER, false);

        assertThat(member.isAlarm()).isFalse();
        assertThat(second).isEqualTo(first);
    }

    @Test
    @DisplayName("알림 ON/OFF: 회원이 없으면 MEMBER_NOT_FOUND")
    void updateSetting_memberMissing() {
        when(memberRepository.findById(MEMBER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSetting(MEMBER, false))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
    }

    @Test
    @DisplayName("알림 ON/OFF: 설정을 꺼도 알림 생성은 그대로 저장한다 (alarm 값과 무관)")
    void createNotification_ignoresAlarmSetting() {
        Member member = realMember();
        member.updateAlarm(false);

        service.createNotification(MEMBER, NotificationType.AUCTION, "알림 OFF여도 저장");

        assertThat(savedNotification().getContent()).isEqualTo("알림 OFF여도 저장");
    }


    // ---------- 읽음 처리 ----------

    private static final long OWNER = MEMBER;
    private static final long OTHER = 99L;

    //소유자가 ownerId인 알림을 만들고, findById로 조회되게 한다.
    private Notification ownedNotification(long id, long ownerId, boolean read, boolean expired, LocalDateTime createdAt) {
        Member owner = mock(Member.class);
        when(owner.getId()).thenReturn(ownerId);
        Notification notification = Notification.builder()
                .member(owner)
                .content("내용")
                .type(NotificationType.AUCTION)
                .build();
        ReflectionTestUtils.setField(notification, "id", id);
        ReflectionTestUtils.setField(notification, "read", read);
        ReflectionTestUtils.setField(notification, "expired", expired);
        ReflectionTestUtils.setField(notification, "createdAt", createdAt);
        when(notificationRepository.findById(id)).thenReturn(Optional.of(notification));
        return notification;
    }

    private void assertErrorCode(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run)
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("읽음 처리: 안 읽은 알림을 읽음으로 바꾸고, 갱신된 unreadCount를 반환한다")
    void readNotification_success() {
        Notification notification = ownedNotification(55L, OWNER, false, false, LocalDateTime.now().minusHours(1));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(1L);

        NotificationReadResponse response = service.readNotification(OWNER, 55L);

        assertThat(notification.isRead()).isTrue();
        assertThat(response.notificationId()).isEqualTo(55L);
        assertThat(response.isRead()).isTrue();
        assertThat(response.unreadCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("읽음 처리: 이미 읽은 알림에 다시 호출해도 에러 없이 성공한다 (멱등)")
    void readNotification_idempotent() {
        Notification notification = ownedNotification(55L, OWNER, true, false, LocalDateTime.now().minusHours(1));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(0L);

        NotificationReadResponse response = service.readNotification(OWNER, 55L);

        assertThat(notification.isRead()).isTrue();
        assertThat(response.isRead()).isTrue();
        assertThat(response.unreadCount()).isZero();
    }

    @Test
    @DisplayName("읽음 처리: 없는 알림이면 NOTIFICATION_NOT_FOUND")
    void readNotification_notFound() {
        assertErrorCode(() -> service.readNotification(OWNER, 404L), ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    @Test
    @DisplayName("읽음 처리: 삭제 처리(expired=true)된 알림이면 NOTIFICATION_NOT_FOUND, 상태는 바뀌지 않는다")
    void readNotification_expiredFlag() {
        Notification notification = ownedNotification(55L, OWNER, false, true, LocalDateTime.now().minusHours(1));

        assertErrorCode(() -> service.readNotification(OWNER, 55L), ErrorCode.NOTIFICATION_NOT_FOUND);
        assertThat(notification.isRead()).isFalse();
        verify(notificationRepository, never()).countUnreadActiveByMemberId(anyLong(), any());
    }

    @Test
    @DisplayName("읽음 처리: 생성된 지 30일이 지난 알림이면 NOTIFICATION_NOT_FOUND, 29일 된 알림은 읽음 처리된다")
    void readNotification_thirtyDays() {
        Notification old = ownedNotification(1L, OWNER, false, false, LocalDateTime.now().minusDays(31));
        Notification recent = ownedNotification(2L, OWNER, false, false, LocalDateTime.now().minusDays(29));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(0L);

        assertErrorCode(() -> service.readNotification(OWNER, 1L), ErrorCode.NOTIFICATION_NOT_FOUND);
        service.readNotification(OWNER, 2L);

        assertThat(old.isRead()).isFalse();
        assertThat(recent.isRead()).isTrue();
    }

    @Test
    @DisplayName("읽음 처리: 다른 회원의 알림이면 FORBIDDEN_NOTIFICATION_RIGHT, 읽음 처리되지 않는다")
    void readNotification_forbidden() {
        Notification notification = ownedNotification(55L, OTHER, false, false, LocalDateTime.now().minusHours(1));

        assertErrorCode(() -> service.readNotification(OWNER, 55L), ErrorCode.FORBIDDEN_NOTIFICATION_RIGHT);
        assertThat(notification.isRead()).isFalse();
    }

    @Test
    @DisplayName("읽음 처리: 다른 회원의 만료된 알림은 403이 아니라 404다 (존재 여부를 먼저 본다)")
    void readNotification_otherMembersExpired() {
        ownedNotification(55L, OTHER, false, true, LocalDateTime.now().minusHours(1));

        assertErrorCode(() -> service.readNotification(OWNER, 55L), ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    // ---------- 삭제 처리 ----------

    @Test
    @DisplayName("삭제 처리: 알림을 expired = true로 바꾸고, 갱신된 unreadCount를 반환한다")
    void deleteNotification_success() {
        Notification notification = ownedNotification(55L, OWNER, false, false, LocalDateTime.now().minusHours(1));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(1L);

        NotificationDeleteResponse response = service.deleteNotification(OWNER, 55L);

        assertThat(notification.isExpired()).isTrue();
        assertThat(response.notificationId()).isEqualTo(55L);
        assertThat(response.expired()).isTrue();
        assertThat(response.unreadCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("삭제 처리: 읽은 알림도 삭제 처리되고, 읽음 상태는 바뀌지 않는다")
    void deleteNotification_readNotification() {
        Notification notification = ownedNotification(55L, OWNER, true, false, LocalDateTime.now().minusHours(1));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(0L);

        NotificationDeleteResponse response = service.deleteNotification(OWNER, 55L);

        assertThat(notification.isExpired()).isTrue();
        assertThat(notification.isRead()).isTrue();
        assertThat(response.unreadCount()).isZero();
    }

    @Test
    @DisplayName("삭제 처리: 이미 삭제 처리된 알림에 다시 호출해도 에러 없이 성공한다 (멱등)")
    void deleteNotification_idempotent() {
        Notification notification = ownedNotification(55L, OWNER, false, true, LocalDateTime.now().minusHours(1));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(0L);

        NotificationDeleteResponse response = service.deleteNotification(OWNER, 55L);

        assertThat(notification.isExpired()).isTrue();
        assertThat(response.expired()).isTrue();
    }

    @Test
    @DisplayName("삭제 처리: 생성된 지 30일이 지나 목록에서 사라진 알림도 404가 아니라 성공한다")
    void deleteNotification_olderThanThirtyDays() {
        Notification notification = ownedNotification(55L, OWNER, false, false, LocalDateTime.now().minusDays(31));
        when(notificationRepository.countUnreadActiveByMemberId(eq(OWNER), any(LocalDateTime.class))).thenReturn(0L);

        NotificationDeleteResponse response = service.deleteNotification(OWNER, 55L);

        assertThat(notification.isExpired()).isTrue();
        assertThat(response.expired()).isTrue();
    }

    @Test
    @DisplayName("삭제 처리: 없는 알림이면 NOTIFICATION_NOT_FOUND")
    void deleteNotification_notFound() {
        assertErrorCode(() -> service.deleteNotification(OWNER, 404L), ErrorCode.NOTIFICATION_NOT_FOUND);
        verify(notificationRepository, never()).countUnreadActiveByMemberId(anyLong(), any());
    }

    @Test
    @DisplayName("삭제 처리: 다른 회원의 알림이면 FORBIDDEN_NOTIFICATION_RIGHT, 삭제 처리되지 않는다")
    void deleteNotification_forbidden() {
        Notification notification = ownedNotification(55L, OTHER, false, false, LocalDateTime.now().minusHours(1));

        assertErrorCode(() -> service.deleteNotification(OWNER, 55L), ErrorCode.FORBIDDEN_NOTIFICATION_RIGHT);
        assertThat(notification.isExpired()).isFalse();
    }
}
