package efub.awa.moamoa.bank.dto.response;

import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;

import java.time.LocalDateTime;

public record BankAccountDetailResponse(
        Long memberId,
        Long bankAccountId,
        Long bankProductId,
        String bankProductName,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Long startMoney,
        Long expectedInterest,
        AccountStatus status
) {
    //endDate는 계좌의 만기 시각(maturityDate)이다.
    public static BankAccountDetailResponse from(BankAccount account) {
        return new BankAccountDetailResponse(
                account.getMember().getId(),
                account.getId(),
                account.getBankProduct().getId(),
                account.getBankProduct().getName(),
                account.getStartDate(),
                account.getMaturityDate(),
                account.getStartMoney(),
                account.getExpectedInterest(),
                account.getStatus());
    }
}
