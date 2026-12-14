package efub.awa.moamoa.bank.dto.response;

import java.util.List;

public record BankProductListResponse(
        List<BankProductResponse> bankProducts,
        int totalCount
) {
    public static BankProductListResponse of(List<BankProductResponse> bankProducts, int totalCount) {
        return new BankProductListResponse(bankProducts, totalCount);
    }
}
