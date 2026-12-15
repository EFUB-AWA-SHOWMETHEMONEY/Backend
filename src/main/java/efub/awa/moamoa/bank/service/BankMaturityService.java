package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.service.BalanceService;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.bank.repository.BankAccountRepository;
import efub.awa.moamoa.bank.support.BankNotificationMessages;
import efub.awa.moamoa.notification.enums.NotificationType;
import efub.awa.moamoa.notification.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankMaturityService {

    private final BankAccountRepository bankAccountRepository;
    private final BalanceService balanceService;
    private final ApplicationEventPublisher eventPublisher;

    //만기 처리 대상 계좌 id: 진행 중(ACTIVE)이고 만기 시각이 now 이전인 계좌. 서버가 꺼져 있던 동안 만기된 계좌도 포함된다.
    @Transactional(readOnly = true)
    public List<Long> getMaturedAccountIds(LocalDateTime now) {
        return bankAccountRepository.findMaturedAccountIds(AccountStatus.ACTIVE, now);
    }

    //계좌 한 건의 만기를 처리한다. 계좌마다 따로 호출해서 한 건이 실패해도 다른 계좌에 영향을 주지 않는다. (호출하는 쪽이 건별로 호출)
    //계좌 행을 잠근 뒤 ACTIVE인지 다시 확인하므로, 같은 계좌를 두 번 지급하지 않는다.
    //지급(원금 + 이자) -> COMPLETED 변경 -> 만기 알림 이벤트 발행이 한 트랜잭션이라, 중간에 실패하면 모두 롤백되고 ACTIVE로 남아 다음 주기에 다시 시도한다.
    @Transactional
    public void settleMaturedAccount(Long accountId) {
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId).orElse(null);
        if (account == null) {
            log.warn("만기 처리할 계좌가 없어 건너뜀 - accountId: {}", accountId);
            return;
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            log.info("이미 처리된 계좌라 건너뜀 - accountId: {}, status: {}", accountId, account.getStatus());
            return;
        }

        Long memberId = account.getMember().getId();
        long payout = account.getStartMoney() + account.getExpectedInterest();

        //잔액 내역은 총액 한 건. 참조 id는 계좌 id다. (가입 때 차감한 내역과 같은 참조)
        balanceService.deposit(memberId, payout, BalanceChangeType.BANK_DEPOSIT,
                ReferenceType.BANK_PRODUCT, account.getId());
        account.updateStatus(AccountStatus.COMPLETED);

        //알림은 트랜잭션이 커밋된 뒤에 저장된다. (알림 OFF여도 생성된다)
        eventPublisher.publishEvent(new NotificationEvent(memberId, NotificationType.DEPOSIT,
                BankNotificationMessages.matured(account.getBankProduct().getName(), payout)));

        log.info("예금 만기 처리 성공 - accountId: {}, memberId: {}, payout: {}", accountId, memberId, payout);
    }
}
