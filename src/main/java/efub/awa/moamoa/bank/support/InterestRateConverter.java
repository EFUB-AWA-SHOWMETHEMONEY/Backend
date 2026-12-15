package efub.awa.moamoa.bank.support;

import java.math.BigDecimal;

public final class InterestRateConverter {

    private InterestRateConverter() {
    }

    //DB에는 이자율을 소수로 저장(0.0340 = 3.4%)하므로, 응답에서는 100을 곱한 퍼센트 값(3.4)으로 바꾼다.
    //뒤의 0은 정리하고(3.4000 -> 3.4), 10 같은 값이 지수 표기(1E+1)로 나오지 않게 한다.
    public static BigDecimal toPercent(BigDecimal rate) {
        BigDecimal percent = rate.movePointRight(2).stripTrailingZeros();
        return percent.scale() < 0 ? percent.setScale(0) : percent;
    }
}
