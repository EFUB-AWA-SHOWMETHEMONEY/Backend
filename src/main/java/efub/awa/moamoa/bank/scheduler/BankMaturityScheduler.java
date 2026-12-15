package efub.awa.moamoa.bank.scheduler;

import efub.awa.moamoa.bank.service.BankMaturityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BankMaturityScheduler {

    private final BankMaturityService bankMaturityService;

    //앞 작업이 끝난 뒤 1분을 기다렸다가 다시 실행한다. (겹쳐서 실행되지 않는다)
    //만기가 지난 진행 중 계좌를 찾아 한 건씩 처리한다. 한 건이 실패해도 나머지는 계속 처리하고, 실패한 계좌는 다음 실행 때 다시 시도한다.
    @Scheduled(fixedDelay = 60_000)
    public void settleMaturedAccounts() {
        List<Long> accountIds;
        try {
            accountIds = bankMaturityService.getMaturedAccountIds(LocalDateTime.now());
        } catch (Exception e) {
            log.error("만기 처리 대상 계좌 조회 실패", e);
            return;
        }
        if (accountIds.isEmpty()) {
            return;
        }

        int failed = 0;
        for (Long accountId : accountIds) {
            try {
                bankMaturityService.settleMaturedAccount(accountId);
            } catch (Exception e) {
                failed++;
                log.error("예금 만기 처리 실패 - accountId: {}", accountId, e);
            }
        }
        log.info("예금 만기 처리 완료 - 대상: {}건, 실패: {}건", accountIds.size(), failed);
    }
}
