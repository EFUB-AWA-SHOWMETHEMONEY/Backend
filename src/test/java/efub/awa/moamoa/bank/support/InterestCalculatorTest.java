package efub.awa.moamoa.bank.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InterestCalculatorTest {

    private long interest(long deposit, String rate) {
        return InterestCalculator.calculateExpectedInterest(deposit, new BigDecimal(rate));
    }

    @Test
    @DisplayName("예상 이자 = 예치금 x 이자율. 3.4%에 1,000이면 34")
    void calculate() {
        assertThat(interest(1000, "0.0340")).isEqualTo(34);
        assertThat(interest(1000, "0.0360")).isEqualTo(36);
        assertThat(interest(10000, "0.0360")).isEqualTo(360);
    }

    @Test
    @DisplayName("소수점 이하는 버린다 (반올림하지 않는다)")
    void roundsDown() {
        assertThat(interest(100, "0.0340")).isEqualTo(3);     // 3.4 -> 3
        assertThat(interest(999, "0.0360")).isEqualTo(35);    // 35.964 -> 35
        assertThat(interest(100, "0.0360")).isEqualTo(3);     // 3.6 -> 3 (반올림이면 4)
    }

    @Test
    @DisplayName("이자가 1코인보다 작으면 0이다")
    void lessThanOne() {
        assertThat(interest(10, "0.0340")).isZero();
    }
}
