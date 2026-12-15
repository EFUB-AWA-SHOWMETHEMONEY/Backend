package efub.awa.moamoa.notification.controller;

import efub.awa.moamoa.global.common.response.ApiResponse;
import efub.awa.moamoa.notification.dto.request.NotificationSettingRequest;
import efub.awa.moamoa.notification.dto.response.NotificationDeleteResponse;
import efub.awa.moamoa.notification.dto.response.NotificationListResponse;
import efub.awa.moamoa.notification.dto.response.NotificationReadResponse;
import efub.awa.moamoa.notification.dto.response.NotificationSettingResponse;
import efub.awa.moamoa.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<NotificationReadResponse>> readNotification(
            @AuthenticationPrincipal Long memberId,
            @PathVariable("notificationId") Long notificationId) {
        log.info("알림 읽음 처리 API - memberId: {}, notificationId: {}", memberId, notificationId);

        NotificationReadResponse response = notificationService.readNotification(memberId, notificationId);
        return ResponseEntity.ok(ApiResponse.success("알림 읽음 처리에 성공했습니다.", response));
    }

    @PatchMapping("/{notificationId}/delete")
    public ResponseEntity<ApiResponse<NotificationDeleteResponse>> deleteNotification(
            @AuthenticationPrincipal Long memberId,
            @PathVariable("notificationId") Long notificationId) {
        log.info("알림 삭제 처리 API - memberId: {}, notificationId: {}", memberId, notificationId);

        NotificationDeleteResponse response = notificationService.deleteNotification(memberId, notificationId);
        return ResponseEntity.ok(ApiResponse.success("알림 삭제 처리에 성공했습니다.", response));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> updateSetting(
            @AuthenticationPrincipal Long memberId,
            @Valid @RequestBody NotificationSettingRequest request) {
        log.info("알림 ON/OFF API - memberId: {}, enabled: {}", memberId, request.enabled());

        NotificationSettingResponse response = notificationService.updateSetting(memberId, request.enabled());
        return ResponseEntity.ok(ApiResponse.success("알림 설정이 변경되었습니다.", response));
    }
}
