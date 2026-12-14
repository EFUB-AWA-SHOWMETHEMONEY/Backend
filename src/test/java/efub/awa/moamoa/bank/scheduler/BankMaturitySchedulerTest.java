package efub.awa.moamoa.bank.scheduler;

import efub.awa.moamoa.bank.service.BankMaturityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BankMaturitySchedulerTest {

    private BankMaturityService bankMaturityService;
    private BankMaturityScheduler scheduler;

    @BeforeEach
    void setUp() {
        bankMaturityService = mock(BankMaturityService.class);
        scheduler = new BankMaturityScheduler(bankMaturityService);
    }

    @Test
    @DisplayName("만기 대상 계좌를 모두 한 건씩 처리한다")
    void settlesAll() {
        when(bankMaturityService.getMaturedAccountIds(any(LocalDateTime.class))).thenReturn(List.of(1L, 2L, 3L));

        scheduler.settleMaturedAccounts();

        verify(bankMaturityService).settleMaturedAccount(1L);
        verify(bankMaturityService).settleMaturedAccount(2L);
        verify(bankMaturityService).settleMaturedAccount(3L);
    }

    @Test
    @DisplayName("한 건이 실패해도 나머지는 계속 처리하고, 예외를 밖으로 던지지 않는다")
    void failureDoesNotStopOthers() {
        when(bankMaturityService.getMaturedAccountIds(any(LocalDateTime.class))).thenReturn(List.of(1L, 2L, 3L));
        doThrow(new IllegalStateException("지급 실패")).when(bankMaturityService).settleMaturedAccount(2L);

        assertThatCode(() -> scheduler.settleMaturedAccounts()).doesNotThrowAnyException();

        verify(bankMaturityService).settleMaturedAccount(1L);
        verify(bankMaturityService).settleMaturedAccount(2L);
        verify(bankMaturityService).settleMaturedAccount(3L);
    }

    @Test
    @DisplayName("만기 대상이 없으면 아무것도 처리하지 않는다")
    void nothingDue() {
        when(bankMaturityService.getMaturedAccountIds(any(LocalDateTime.class))).thenReturn(List.of());

        scheduler.settleMaturedAccounts();

        verify(bankMaturityService, never()).settleMaturedAccount(anyLong());
    }

    @Test
    @DisplayName("대상 조회가 실패해도 예외를 던지지 않고 이번 실행만 건너뛴다")
    void fetchFailure() {
        when(bankMaturityService.getMaturedAccountIds(any(LocalDateTime.class)))
                .thenThrow(new IllegalStateException("조회 실패"));

        assertThatCode(() -> scheduler.settleMaturedAccounts()).doesNotThrowAnyException();

        verify(bankMaturityService, never()).settleMaturedAccount(anyLong());
    }

    @Test
    @DisplayName("현재 시각을 기준으로 만기 대상을 조회한다")
    void usesCurrentTime() {
        when(bankMaturityService.getMaturedAccountIds(any(LocalDateTime.class))).thenReturn(List.of());
        LocalDateTime before = LocalDateTime.now();

        scheduler.settleMaturedAccounts();

        LocalDateTime after = LocalDateTime.now();
        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(bankMaturityService).getMaturedAccountIds(captor.capture());
        assertThat(captor.getValue()).isBetween(before, after);
    }
}
