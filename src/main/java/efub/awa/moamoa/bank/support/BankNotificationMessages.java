package efub.awa.moamoa.bank.support;

import java.text.NumberFormat;
import java.util.Locale;

//은행 알림 문구. 금액은 천 단위 쉼표를 붙여 표시한다. (예: 1,034원)
public final class BankNotificationMessages {

    private BankNotificationMessages() {}

    //예금 만기: 계좌 주인에게 알린다. payout은 입금된 총액(원금 + 이자)이다.
    public static String matured(String productName, long payout) {
        return productName + "이(가) 만기되어 " + money(payout) + "원이 입금되었습니다.";
    }

    private static String money(long amount) {
        return NumberFormat.getIntegerInstance(Locale.KOREA).format(amount);
    }
}
