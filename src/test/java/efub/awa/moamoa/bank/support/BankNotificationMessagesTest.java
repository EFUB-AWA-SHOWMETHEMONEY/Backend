package efub.awa.moamoa.bank.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BankNotificationMessagesTest {

    @Test
    @DisplayName("만기 알림: 상품명과 입금 총액(천 단위 쉼표)이 들어간다")
    void matured() {
        assertThat(BankNotificationMessages.matured("일반정기", 1034))
                .isEqualTo("일반정기이(가) 만기되어 1,034원이 입금되었습니다.");
    }

    @Test
    @DisplayName("만기 알림: 금액이 크거나 작아도 쉼표가 올바르게 붙는다")
    void maturedAmounts() {
        assertThat(BankNotificationMessages.matured("일반정기", 10360)).contains("10,360원");
        assertThat(BankNotificationMessages.matured("일반정기", 103)).contains("103원");
        assertThat(BankNotificationMessages.matured("일반정기", 1234567)).contains("1,234,567원");
    }

    @Test
    @DisplayName("만기 알림은 알림 내용 최대 길이(100자) 안에 들어온다")
    void maturedWithinLimit() {
        assertThat(BankNotificationMessages.matured("가".repeat(50), 9_999_999_999L).length()).isLessThanOrEqualTo(100);
    }
}
