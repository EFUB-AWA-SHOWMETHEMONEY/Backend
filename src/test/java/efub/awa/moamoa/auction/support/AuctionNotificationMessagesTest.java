package efub.awa.moamoa.auction.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuctionNotificationMessagesTest {

    @Test
    @DisplayName("낙찰자 문구")
    void won() {
        assertThat(AuctionNotificationMessages.won("밀짚모자")).isEqualTo("밀짚모자 경매에서 낙찰되었습니다!");
    }

    @Test
    @DisplayName("판매자(판매 완료) 문구: 금액에 천 단위 쉼표를 붙인다")
    void sold() {
        assertThat(AuctionNotificationMessages.sold("밀짚모자", 15000L))
                .isEqualTo("밀짚모자이(가) 15,000원에 낙찰되었습니다.");
        assertThat(AuctionNotificationMessages.sold("왕관", 1234567L))
                .isEqualTo("왕관이(가) 1,234,567원에 낙찰되었습니다.");
        assertThat(AuctionNotificationMessages.sold("왕관", 500L))
                .isEqualTo("왕관이(가) 500원에 낙찰되었습니다.");
    }

    @Test
    @DisplayName("판매자(유찰) 문구")
    void failed() {
        assertThat(AuctionNotificationMessages.failed("밀짚모자"))
                .isEqualTo("밀짚모자 경매가 유찰되어 아이템이 반환되었습니다.");
    }

    @Test
    @DisplayName("이전 최고 입찰자(입찰가 밀림) 문구: 반환 금액에 천 단위 쉼표를 붙인다")
    void outbid() {
        assertThat(AuctionNotificationMessages.outbid("밀짚모자", 2000L))
                .isEqualTo("밀짚모자 경매에 더 높은 입찰이 들어와 입찰금 2,000원이 반환되었습니다.");
    }
}
