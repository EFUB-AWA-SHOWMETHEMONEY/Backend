package efub.awa.moamoa.bank.dto.response;

import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.support.InterestRateConverter;

import java.math.BigDecimal;

public record BankProductResponse(
        Long bankProductId,
        String productName,
        BigDecimal interestRate,
        String description,
        int durationDays
) {
    //interestRate는 퍼센트 값(3.4 = 3.4%)으로 내려준다.
    public static BankProductResponse from(BankProduct product) {
        return new BankProductResponse(
                product.getId(),
                product.getName(),
                InterestRateConverter.toPercent(product.getInterestRate()),
                product.getDescription(),
                product.getDurationDays());
    }
}
