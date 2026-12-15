package efub.awa.moamoa.bank.dto.response;

import java.util.List;

public record BankAccountListResponse(
        List<BankAccountResponse> bankAccounts,
        int totalCount
) {
    public static BankAccountListResponse of(List<BankAccountResponse> bankAccounts, int totalCount) {
        return new BankAccountListResponse(bankAccounts, totalCount);
    }
}
