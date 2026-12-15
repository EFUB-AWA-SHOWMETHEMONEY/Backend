package efub.awa.moamoa.auction.scheduler;

import efub.awa.moamoa.auction.service.AuctionTransitionService;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

//경매 상태 전환 스케줄러: READY/OPEN 경매를 주기적으로 확인해서 전환 조건을 만족하면 전환한다.
//(READY -> OPEN/FAILED, PUBLIC OPEN -> CLOSED/FAILED)
@Slf4j
@Component
@RequiredArgsConstructor
public class AuctionTransitionScheduler {

    private final AuctionTransitionService transitionService;

    //앞 작업이 끝난 뒤 1초를 기다렸다가 다시 실행한다. (겹쳐서 실행되지 않는다)
    //경매마다 따로 transition을 호출해서(경매별 트랜잭션) 한 건이 실패해도 나머지에는 영향이 없고, 실패한 건은 다음 주기에 다시 시도한다.
    @Scheduled(fixedDelay = 1000)
    public void transitionAuctions() {
        List<Long> auctionIds;
        try {
            auctionIds = transitionService.getTransitionTargetIds();
        } catch (Exception e) {
            log.error("경매 상태 전환 대상 조회 실패", e);
            return;
        }

        for (Long auctionId : auctionIds) {
            try {
                transitionService.transition(auctionId);
            } catch (CustomException e) {
                //아직 전환 조건을 만족하지 않은 경매는 정상 상황이라 조용히 넘어간다.
                if (e.getErrorCode() != ErrorCode.AUCTION_CONDITION_NOT_MET) {
                    log.warn("경매 상태 전환 실패 - auctionId: {}, errorCode: {}", auctionId, e.getErrorCode());
                }
            } catch (UnsupportedOperationException e) {
                //PRIVATE 경매 마감 처리는 아직 지원하지 않는다. (매초 반복되므로 debug 로그만 남긴다)
                log.debug("지원하지 않는 경매 전환 - auctionId: {}, message: {}", auctionId, e.getMessage());
            } catch (Exception e) {
                log.error("경매 상태 전환 중 오류 - auctionId: {}", auctionId, e);
            }
        }
    }
}
