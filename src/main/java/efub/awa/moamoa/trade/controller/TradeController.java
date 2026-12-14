package efub.awa.moamoa.trade.controller;

import efub.awa.moamoa.global.common.response.ApiResponse;
import efub.awa.moamoa.trade.dto.request.TradeCreateRequest;
import efub.awa.moamoa.trade.dto.request.TradeStatusUpdateRequest;
import efub.awa.moamoa.trade.dto.response.TradeCreateResponse;
import efub.awa.moamoa.trade.dto.response.TradeStatusResponse;
import efub.awa.moamoa.trade.enums.TradeStatus;
import efub.awa.moamoa.trade.service.TradeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/trades")
@RequiredArgsConstructor
public class TradeController {

    private final TradeService tradeService;

    @PostMapping
    public ResponseEntity<ApiResponse<TradeCreateResponse>> createTrade(@AuthenticationPrincipal Long memberId,
                                                                        @Valid @RequestBody TradeCreateRequest request){

        log.info("거래 생성 요청 - memberId: {}", memberId);
        TradeCreateResponse response = tradeService.createTrade(memberId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("거래 요청 생성에 성공했습니다.", response));
    }

    @PatchMapping("/{tradeId}")
    public ResponseEntity<ApiResponse<TradeStatusResponse>> updateTradeStatus(@AuthenticationPrincipal Long memberId,
                                                                              @PathVariable("tradeId") Long tradeId,
                                                                              @Valid @RequestBody TradeStatusUpdateRequest request) {
        log.info("거래 상태 수정 요청 - memberId: {}", memberId);
        TradeStatusResponse response = tradeService.updateTradeStatus(memberId, tradeId, request);
        return ResponseEntity.ok(ApiResponse.success(messageOf(response.status()), response));
    }

    private String messageOf(TradeStatus status) {
        return switch (status) {
            case SUCCESS  -> "거래가 완료되었습니다.";
            case FAILED   -> "거래 거절에 성공했습니다.";
            case ACCEPTED -> "거래 확정을 요청했습니다. 상대방의 확정을 기다리는 중입니다.";
            default       -> "거래 처리에 성공했습니다.";
        };
    }
}
