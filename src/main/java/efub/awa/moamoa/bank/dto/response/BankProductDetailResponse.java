package efub.awa.moamoa.bank.dto.response;

import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.support.InterestRateConverter;

import java.math.BigDecimal;

public record BankProductDetailResponse(
        Long bankProductId,
        String productName,
        BigDecimal interestRate,
        int durationDays,
        String description,
        Long minDeposit,
        Long maxDeposit
) {
    //interestRate는 목록과 같이 퍼센트 값(3.4 = 3.4%)으로 내려준다.
    public static BankProductDetailResponse from(BankProduct product) {
        return new BankProductDetailResponse(
                product.getId(),
                product.getName(),
                InterestRateConverter.toPercent(product.getInterestRate()),
                product.getDurationDays(),
                product.getDescription(),
                product.getMinDeposit(),
                product.getMaxDeposit());
    }
}
