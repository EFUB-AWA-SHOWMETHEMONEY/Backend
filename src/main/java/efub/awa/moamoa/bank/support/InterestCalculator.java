package efub.awa.moamoa.bank.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class InterestCalculator {

    private InterestCalculator() {
    }

    //만기 때 받을 예상 이자 = 예치금 x 이자율(상품 기간 전체에 대한 이율). 소수점 이하는 버리고, 원금은 포함하지 않는다.
    //interestRate는 DB 저장값(소수) 기준이다. 예: 0.0340 = 3.4%
    public static long calculateExpectedInterest(long deposit, BigDecimal interestRate) {
        return BigDecimal.valueOf(deposit)
                .multiply(interestRate)
                .setScale(0, RoundingMode.DOWN)
                .longValueExact();
    }
}
