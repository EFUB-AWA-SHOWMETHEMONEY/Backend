package efub.awa.moamoa.notification.repository;

import efub.awa.moamoa.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    //만료되지 않은 알림 전체를 최신순으로 조회 (생성 시각 내림차순, 같으면 id 내림차순)
    //만료 기준: expired = true 이거나, 생성 시각이 threshold(현재 시각 - 만료 기간)보다 이전인 알림
    @Query("""
            select n from Notification n
            where n.member.id = :memberId
                and n.expired = false
                and n.createdAt >= :threshold
            order by n.createdAt desc, n.id desc
            """)
    List<Notification> findActiveByMemberId(@Param("memberId") Long memberId,
                                            @Param("threshold") LocalDateTime threshold);

    //만료되지 않은 알림 중 읽음 여부가 일치하는 알림만 최신순으로 조회
    @Query("""
            select n from Notification n
            where n.member.id = :memberId
                and n.expired = false
                and n.createdAt >= :threshold
                and n.read = :read
            order by n.createdAt desc, n.id desc
            """)
    List<Notification> findActiveByMemberIdAndRead(@Param("memberId") Long memberId,
                                                   @Param("threshold") LocalDateTime threshold,
                                                   @Param("read") boolean read);

    //만료되지 않은 안 읽은 알림 전체 개수 (상단바 배지용)
    @Query("""
            select count(n) from Notification n
            where n.member.id = :memberId
                and n.expired = false
                and n.createdAt >= :threshold
                and n.read = false
            """)
    long countUnreadActiveByMemberId(@Param("memberId") Long memberId,
                                     @Param("threshold") LocalDateTime threshold);
}
