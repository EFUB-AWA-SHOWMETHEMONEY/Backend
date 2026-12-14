package efub.awa.moamoa.notification.controller;

import efub.awa.moamoa.global.common.response.ApiResponse;
import efub.awa.moamoa.notification.dto.response.NotificationListResponse;
import efub.awa.moamoa.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<ApiResponse<NotificationListResponse>> getNotifications(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(name = "read", required = false) Boolean read) {
        log.info("내 알림 목록 조회 API - memberId: {}, read: {}", memberId, read);

        NotificationListResponse response = notificationService.getNotifications(memberId, read);
        return ResponseEntity.ok(ApiResponse.success("내 알림 목록 조회 요청이 성공했습니다.", response));
    }
}
