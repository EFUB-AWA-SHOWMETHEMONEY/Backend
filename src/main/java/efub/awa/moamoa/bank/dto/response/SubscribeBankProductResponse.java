package efub.awa.moamoa.bank.dto.response;

import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;

import java.time.LocalDateTime;

public record SubscribeBankProductResponse(
        Long memberId,
        Long money,
        Long bankAccountId,
        Long bankProductId,
        String bankProductName,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Long startMoney,
        Long expectedInterest,
        AccountStatus status
) {
    //money는 예치금을 낸 뒤의 회원 잔액이다.
    public static SubscribeBankProductResponse of(Long memberId, Long money, BankAccount account) {
        return new SubscribeBankProductResponse(
                memberId,
                money,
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
