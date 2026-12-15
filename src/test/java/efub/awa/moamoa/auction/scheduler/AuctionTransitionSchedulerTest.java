package efub.awa.moamoa.auction.scheduler;

import efub.awa.moamoa.auction.service.AuctionTransitionService;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuctionTransitionSchedulerTest {

    private AuctionTransitionService transitionService;
    private AuctionTransitionScheduler scheduler;

    @BeforeEach
    void setUp() {
        transitionService = mock(AuctionTransitionService.class);
        scheduler = new AuctionTransitionScheduler(transitionService);
    }

    @Test
    @DisplayName("전환 대상 경매를 모두 한 건씩 전환한다")
    void transitionsAll() {
        when(transitionService.getTransitionTargetIds()).thenReturn(List.of(1L, 2L, 3L));

        scheduler.transitionAuctions();

        verify(transitionService).transition(1L);
        verify(transitionService).transition(2L);
        verify(transitionService).transition(3L);
    }

    @Test
    @DisplayName("전환 조건을 아직 만족하지 않는 경매(AUCTION_CONDITION_NOT_MET)가 있어도 나머지를 계속 처리한다")
    void conditionNotMetDoesNotStopOthers() {
        when(transitionService.getTransitionTargetIds()).thenReturn(List.of(1L, 2L));
        doThrow(new CustomException(ErrorCode.AUCTION_CONDITION_NOT_MET)).when(transitionService).transition(1L);

        assertThatCode(() -> scheduler.transitionAuctions()).doesNotThrowAnyException();

        verify(transitionService).transition(2L);
    }

    @Test
    @DisplayName("한 건이 예외로 실패하거나 지원하지 않는 전환(PRIVATE 마감)이어도 나머지를 계속 처리하고 예외를 던지지 않는다")
    void failureDoesNotStopOthers() {
        when(transitionService.getTransitionTargetIds()).thenReturn(List.of(1L, 2L, 3L));
        doThrow(new IllegalStateException("정산 실패")).when(transitionService).transition(1L);
        doThrow(new UnsupportedOperationException("PRIVATE")).when(transitionService).transition(2L);
        doThrow(new CustomException(ErrorCode.RESOURCE_BUSY)).when(transitionService).transition(3L);

        assertThatCode(() -> scheduler.transitionAuctions()).doesNotThrowAnyException();

        verify(transitionService).transition(1L);
        verify(transitionService).transition(2L);
        verify(transitionService).transition(3L);
    }

    @Test
    @DisplayName("전환 대상이 없으면 아무것도 처리하지 않는다")
    void nothingToTransition() {
        when(transitionService.getTransitionTargetIds()).thenReturn(List.of());

        scheduler.transitionAuctions();

        verify(transitionService, never()).transition(anyLong());
    }

    @Test
    @DisplayName("대상 조회가 실패해도 예외를 던지지 않고 이번 실행만 건너뛴다")
    void fetchFailure() {
        when(transitionService.getTransitionTargetIds()).thenThrow(new IllegalStateException("조회 실패"));

        assertThatCode(() -> scheduler.transitionAuctions()).doesNotThrowAnyException();

        verify(transitionService, never()).transition(anyLong());
    }
}
