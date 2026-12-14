package efub.awa.moamoa.bank.dto.response;

import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;

import java.time.LocalDateTime;

public record BankAccountResponse(
        Long bankAccountId,
        Long bankProductId,
        String bankProductName,
        Long startMoney,
        Long expectedInterest,
        LocalDateTime endDate,
        AccountStatus status
) {
    //endDate는 계좌의 만기 시각(maturityDate)이다.
    public static BankAccountResponse from(BankAccount account) {
        return new BankAccountResponse(
                account.getId(),
                account.getBankProduct().getId(),
                account.getBankProduct().getName(),
                account.getStartMoney(),
                account.getExpectedInterest(),
                account.getMaturityDate(),
                account.getStatus());
    }
}
