package efub.awa.moamoa.notification.service;

import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.notification.dto.response.NotificationDeleteResponse;
import efub.awa.moamoa.notification.dto.response.NotificationListResponse;
import efub.awa.moamoa.notification.dto.response.NotificationReadResponse;
import efub.awa.moamoa.notification.dto.response.NotificationResponse;
import efub.awa.moamoa.notification.dto.response.NotificationSettingResponse;
import efub.awa.moamoa.notification.entity.Notification;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.policy.NotificationPolicy;
import efub.awa.moamoa.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final MemberRepository memberRepository;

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

    //알림 한 건을 읽음 처리한다. 이미 읽은 알림이어도 에러 없이 성공한다. (멱등)
    //만료된 알림(삭제 처리되었거나 30일이 지난 알림)은 목록에 보이지 않으므로 없는 알림으로 본다. (404)
    //검사 순서: 존재 여부(404) -> 본인 알림 여부(403)
    @Transactional
    public NotificationReadResponse readNotification(Long memberId, Long notificationId) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(NotificationPolicy.EXPIRE_DAYS);

        Notification notification = notificationRepository.findById(notificationId)
                .filter(n -> !n.isExpired() && !n.getCreatedAt().isBefore(threshold))
                .orElseThrow(() -> {
                    log.warn("존재하지 않거나 만료된 알림 읽음 처리 - memberId: {}, notificationId: {}", memberId, notificationId);
                    return new CustomException(ErrorCode.NOTIFICATION_NOT_FOUND);
                });

        if (!notification.getMember().getId().equals(memberId)) {
            log.warn("다른 회원의 알림 읽음 처리 시도 - memberId: {}, notificationId: {}", memberId, notificationId);
            throw new CustomException(ErrorCode.FORBIDDEN_NOTIFICATION_RIGHT);
        }

        notification.markAsRead();

        //개수 조회 쿼리를 실행하기 전에 변경이 DB에 반영(flush)되므로, 방금 읽은 알림은 안 읽은 개수에서 빠진다.
        int unreadCount = (int) notificationRepository.countUnreadActiveByMemberId(memberId, threshold);

        log.info("알림 읽음 처리 성공 - memberId: {}, notificationId: {}, unreadCount: {}", memberId, notificationId, unreadCount);
        return NotificationReadResponse.of(notification.getId(), unreadCount);
    }

    //알림 한 건을 삭제 처리한다. 행을 지우지 않고 expired = true로 바꾸는 소프트 삭제다.
    //행이 존재하고 본인 알림이면 이미 삭제 처리되었거나 30일이 지난 알림이어도 에러 없이 성공한다. (멱등)
    //검사 순서: 존재 여부(404) -> 본인 알림 여부(403)
    @Transactional
    public NotificationDeleteResponse deleteNotification(Long memberId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 알림 삭제 처리 - memberId: {}, notificationId: {}", memberId, notificationId);
                    return new CustomException(ErrorCode.NOTIFICATION_NOT_FOUND);
                });

        if (!notification.getMember().getId().equals(memberId)) {
            log.warn("다른 회원의 알림 삭제 처리 시도 - memberId: {}, notificationId: {}", memberId, notificationId);
            throw new CustomException(ErrorCode.FORBIDDEN_NOTIFICATION_RIGHT);
        }

        notification.markAsExpired();

        //개수 조회 쿼리를 실행하기 전에 변경이 DB에 반영(flush)되므로, 방금 삭제한 알림은 안 읽은 개수에서 빠진다.
        LocalDateTime threshold = LocalDateTime.now().minusDays(NotificationPolicy.EXPIRE_DAYS);
        int unreadCount = (int) notificationRepository.countUnreadActiveByMemberId(memberId, threshold);

        log.info("알림 삭제 처리 성공 - memberId: {}, notificationId: {}, unreadCount: {}", memberId, notificationId, unreadCount);
        return NotificationDeleteResponse.of(notification.getId(), unreadCount);
    }

    //알림 수신 여부(헤더 배지 표시 여부)를 변경한다. 값만 저장하며, 알림 생성·목록 조회에는 쓰이지 않는다.
    //같은 값으로 다시 요청해도 에러 없이 성공한다. (멱등)
    @Transactional
    public NotificationSettingResponse updateSetting(Long memberId, boolean enabled) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 회원의 알림 설정 변경 - memberId: {}", memberId);
                    return new CustomException(ErrorCode.MEMBER_NOT_FOUND);
                });

        member.updateAlarm(enabled);

        log.info("알림 설정 변경 성공 - memberId: {}, enabled: {}", memberId, enabled);
        return NotificationSettingResponse.of(member.getId(), member.isAlarm());
    }

    //알림을 저장한다. 알림 이벤트 리스너가 원래 작업의 트랜잭션이 커밋된 뒤에 호출하므로 별도 트랜잭션(REQUIRES_NEW)으로 저장한다.
    //알림 설정(member.alarm)과 상관없이 항상 저장한다. (OFF일 때 배지를 숨기는 것은 프론트가 한다)
    //받는 회원이 없거나 값이 올바르지 않으면 저장하지 않고 로그만 남긴다.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createNotification(Long memberId, NotificationType type, String content) {
        if (memberId == null || type == null || content == null || content.isBlank()) {
            log.warn("알림 생성 값이 올바르지 않아 건너뜀 - memberId: {}, type: {}", memberId, type);
            return;
        }

        Member member = memberRepository.findById(memberId).orElse(null);
        if (member == null) {
            log.warn("알림 받을 회원이 없어 건너뜀 - memberId: {}, type: {}", memberId, type);
            return;
        }

        notificationRepository.save(Notification.builder()
                .member(member)
                .content(truncate(content))
                .type(type)
                .build());
        log.info("알림 생성 - memberId: {}, type: {}", memberId, type);
    }

    //DB 컬럼 길이(100자)를 넘으면 100자로 자른다. 이모지 같은 2칸짜리 문자가 반으로 잘리지 않도록 문자 단위(코드포인트)로 센다.
    private String truncate(String content) {
        int max = NotificationPolicy.MAX_CONTENT_LENGTH;
        if (content.codePointCount(0, content.length()) <= max) {
            return content;
        }
        log.warn("알림 내용이 {}자를 넘어 잘라서 저장함", max);
        return content.substring(0, content.offsetByCodePoints(0, max));
    }
}
