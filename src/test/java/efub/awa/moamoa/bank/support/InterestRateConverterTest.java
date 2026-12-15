package efub.awa.moamoa.bank.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InterestRateConverterTest {

    //Jackson은 BigDecimal을 toString() 값 그대로 JSON 숫자로 내보내므로, 화면에 나가는 값은 toString()으로 확인한다.
    private String percent(String rate) {
        return InterestRateConverter.toPercent(new BigDecimal(rate)).toString();
    }

    @Test
    @DisplayName("소수 이자율을 퍼센트 값으로 바꾸고 뒤의 0을 정리한다")
    void toPercent() {
        assertThat(percent("0.0340")).isEqualTo("3.4");
        assertThat(percent("0.0360")).isEqualTo("3.6");
        assertThat(percent("0.0345")).isEqualTo("3.45");
        assertThat(percent("0.0001")).isEqualTo("0.01");
    }

    @Test
    @DisplayName("정수 퍼센트는 소수점 없이, 지수 표기(1E+1) 없이 나온다")
    void toPercent_wholeNumber() {
        assertThat(percent("0.0500")).isEqualTo("5");
        assertThat(percent("0.1000")).isEqualTo("10");
        assertThat(percent("1.0000")).isEqualTo("100");
    }

    @Test
    @DisplayName("0%는 0으로 나온다")
    void toPercent_zero() {
        assertThat(percent("0.0000")).isEqualTo("0");
    }
}
