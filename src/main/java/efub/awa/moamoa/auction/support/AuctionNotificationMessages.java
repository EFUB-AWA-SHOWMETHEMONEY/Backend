package efub.awa.moamoa.auction.support;

import java.text.NumberFormat;
import java.util.Locale;

//경매 알림 문구. 금액은 천 단위 쉼표를 붙여 표시한다. (예: 15,000원)
public final class AuctionNotificationMessages {

    private AuctionNotificationMessages() {}

    //낙찰자
    public static String won(String itemName) {
        return itemName + " 경매에서 낙찰되었습니다!";
    }

    //판매자 (판매 완료)
    public static String sold(String itemName, long price) {
        return itemName + "이(가) " + money(price) + "원에 낙찰되었습니다.";
    }

    //판매자 (인원 미달, 낙찰자 없음 모두)
    public static String failed(String itemName) {
        return itemName + " 경매가 유찰되어 아이템이 반환되었습니다.";
    }

    //이전 최고 입찰자 (PUBLIC, 더 높은 입찰에 밀려 입찰금이 반환됨)
    public static String outbid(String itemName, long refundedAmount) {
        return itemName + " 경매에 더 높은 입찰이 들어와 입찰금 " + money(refundedAmount) + "원이 반환되었습니다.";
    }

    private static String money(long amount) {
        return NumberFormat.getIntegerInstance(Locale.KOREA).format(amount);
    }
}
