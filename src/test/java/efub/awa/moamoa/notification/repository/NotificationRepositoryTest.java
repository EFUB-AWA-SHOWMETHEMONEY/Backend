package efub.awa.moamoa.notification.repository;

import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.notification.entity.Notification;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.policy.NotificationPolicy;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

//목록 조회 쿼리(JPQL)가 실제로 의도한 대로 걸러내고 정렬하는지 H2로 확인한다.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationRepositoryTest {

    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private EntityManager em;

    private Member me;
    private Member other;
    private LocalDateTime threshold;

    @BeforeEach
    void setUp() {
        me = memberRepository.save(Member.builder()
                .name("나").nickname("noti-me").age(20).type(MemberType.SELF).capital(0L).build());
        other = memberRepository.save(Member.builder()
                .name("남").nickname("noti-other").age(21).type(MemberType.SELF).capital(0L).build());
        threshold = LocalDateTime.now().minusDays(NotificationPolicy.EXPIRE_DAYS);
    }

    // ---------- 픽스처 ----------

    private Long save(Member member, String content) {
        Notification notification = notificationRepository.saveAndFlush(Notification.builder()
                .member(member)
                .content(content)
                .type(NotificationType.AUCTION)
                .build());
        return notification.getId();
    }

    //createdAt은 저장 시 자동으로 채워지므로, 시각이 필요한 테스트는 네이티브 쿼리로 직접 바꾼다.
    private void setCreatedAt(Long id, LocalDateTime time) {
        em.createNativeQuery("update notification set created_at = :time where id = :id")
                .setParameter("time", time)
                .setParameter("id", id)
                .executeUpdate();
    }

    private void markExpired(Long id) {
        em.createNativeQuery("update notification set expired = true where id = :id")
                .setParameter("id", id)
                .executeUpdate();
    }

    private void markRead(Long id) {
        em.createNativeQuery("update notification set is_read = true where id = :id")
                .setParameter("id", id)
                .executeUpdate();
    }

    //네이티브 쿼리로 바꾼 값이 조회에 반영되도록 영속성 컨텍스트를 비운다.
    private void clear() {
        em.flush();
        em.clear();
    }

    // ---------- 테스트 ----------

    @Test
    @DisplayName("생성 시각 내림차순으로 정렬하고, 시각이 같으면 id 내림차순이다")
    void sortedByCreatedAtDescThenIdDesc() {
        LocalDateTime base = LocalDateTime.now().minusHours(1).withNano(0);
        Long oldest = save(me, "가장 오래됨");
        Long sameTimeFirst = save(me, "같은 시각 1");
        Long sameTimeSecond = save(me, "같은 시각 2");
        Long newest = save(me, "가장 최신");
        setCreatedAt(oldest, base.minusHours(2));
        setCreatedAt(sameTimeFirst, base);
        setCreatedAt(sameTimeSecond, base);
        setCreatedAt(newest, base.plusMinutes(30));
        clear();

        assertThat(notificationRepository.findActiveByMemberId(me.getId(), threshold))
                .extracting(Notification::getId)
                .containsExactly(newest, sameTimeSecond, sameTimeFirst, oldest);
    }

    @Test
    @DisplayName("expired=true인 알림과 30일이 지난 알림은 제외한다")
    void excludesExpiredAndOlderThanThirtyDays() {
        Long active = save(me, "정상");
        Long justInside = save(me, "29일 전");
        Long deleted = save(me, "삭제 처리됨");
        Long tooOld = save(me, "31일 전");
        setCreatedAt(justInside, LocalDateTime.now().minusDays(29));
        markExpired(deleted);
        setCreatedAt(tooOld, LocalDateTime.now().minusDays(31));
        clear();

        assertThat(notificationRepository.findActiveByMemberId(me.getId(), threshold))
                .extracting(Notification::getId)
                .containsExactlyInAnyOrder(active, justInside);
    }

    @Test
    @DisplayName("다른 회원의 알림은 조회되지 않는다")
    void excludesOtherMembersNotifications() {
        Long mine = save(me, "내 알림");
        save(other, "남의 알림");
        clear();

        assertThat(notificationRepository.findActiveByMemberId(me.getId(), threshold))
                .extracting(Notification::getId)
                .containsExactly(mine);
    }

    @Test
    @DisplayName("read 필터로 읽음/안읽음 알림만 조회한다")
    void filtersByRead() {
        Long unread = save(me, "안 읽음");
        Long read = save(me, "읽음");
        markRead(read);
        clear();

        assertThat(notificationRepository.findActiveByMemberIdAndRead(me.getId(), threshold, false))
                .extracting(Notification::getId)
                .containsExactly(unread);
        assertThat(notificationRepository.findActiveByMemberIdAndRead(me.getId(), threshold, true))
                .extracting(Notification::getId)
                .containsExactly(read);
    }

    @Test
    @DisplayName("read 필터에서도 만료된 알림은 제외한다")
    void readFilterAlsoExcludesExpired() {
        Long unread = save(me, "안 읽음");
        Long unreadButDeleted = save(me, "안 읽었지만 삭제됨");
        markExpired(unreadButDeleted);
        clear();

        assertThat(notificationRepository.findActiveByMemberIdAndRead(me.getId(), threshold, false))
                .extracting(Notification::getId)
                .containsExactly(unread);
    }

    @Test
    @DisplayName("안 읽은 알림 개수는 읽은 알림, 만료된 알림, 다른 회원의 알림을 제외하고 센다")
    void countsOnlyMyActiveUnread() {
        save(me, "안 읽음 1");
        save(me, "안 읽음 2");
        Long read = save(me, "읽음");
        Long deleted = save(me, "안 읽었지만 삭제됨");
        Long tooOld = save(me, "안 읽었지만 31일 전");
        save(other, "남의 안 읽음");
        markRead(read);
        markExpired(deleted);
        setCreatedAt(tooOld, LocalDateTime.now().minusDays(31));
        clear();

        assertThat(notificationRepository.countUnreadActiveByMemberId(me.getId(), threshold)).isEqualTo(2L);
    }

    @Test
    @DisplayName("알림이 없으면 빈 목록과 0을 반환한다")
    void emptyWhenNoNotifications() {
        assertThat(notificationRepository.findActiveByMemberId(me.getId(), threshold)).isEmpty();
        assertThat(notificationRepository.countUnreadActiveByMemberId(me.getId(), threshold)).isZero();
    }
}
