package efub.awa.moamoa.notification.service;

import efub.awa.moamoa.notification.dto.response.NotificationListResponse;
import efub.awa.moamoa.notification.dto.response.NotificationResponse;
import efub.awa.moamoa.notification.entity.Notification;
import efub.awa.moamoa.notification.policy.NotificationPolicy;
import efub.awa.moamoa.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    //내 알림 목록을 최신순으로 조회한다. read가 null이면 전체, 아니면 읽음/안읽음만 조회한다.
    //unreadCount는 read 필터와 알림 설정(member.alarm)에 상관없이 항상 "만료되지 않은 안 읽은 알림 전체 개수"다.
    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(Long memberId, Boolean read) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(NotificationPolicy.EXPIRE_DAYS);

        List<Notification> notifications = (read == null)
                ? notificationRepository.findActiveByMemberId(memberId, threshold)
                : notificationRepository.findActiveByMemberIdAndRead(memberId, threshold, read);

        int unreadCount = (int) notificationRepository.countUnreadActiveByMemberId(memberId, threshold);

        log.info("내 알림 목록 조회 성공 - memberId: {}, read: {}, count: {}, unreadCount: {}",
                memberId, read, notifications.size(), unreadCount);
        return NotificationListResponse.of(unreadCount, notifications.stream()
                .map(NotificationResponse::from)
                .toList());
    }
}
