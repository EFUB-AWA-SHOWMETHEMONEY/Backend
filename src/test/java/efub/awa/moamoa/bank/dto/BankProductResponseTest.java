package efub.awa.moamoa.bank.dto;

import efub.awa.moamoa.bank.dto.response.BankProductDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.dto.response.BankProductResponse;
import efub.awa.moamoa.bank.entity.BankProduct;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;

class BankProductResponseTest {

    @Test
    @DisplayName("상품을 응답으로 바꾸면 이자율은 퍼센트 값이고, 설명과 기간이 그대로 담긴다")
    void from() {
        BankProduct product = bankProduct(1L, "새싹 예금", "0.0340", "가볍게 시작하는 예금", 7, 100, 1000);

        BankProductResponse response = BankProductResponse.from(product);

        assertThat(response.bankProductId()).isEqualTo(1L);
        assertThat(response.productName()).isEqualTo("새싹 예금");
        assertThat(response.interestRate().toString()).isEqualTo("3.4");
        assertThat(response.description()).isEqualTo("가볍게 시작하는 예금");
        assertThat(response.durationDays()).isEqualTo(7);
    }

    @Test
    @DisplayName("목록 응답에는 상품 목록과 총 개수가 담긴다")
    void listOf() {
        BankProductResponse response = BankProductResponse.from(
                bankProduct(1L, "새싹 예금", "0.0340", "설명", 7, 100, 1000));

        BankProductListResponse list = BankProductListResponse.of(List.of(response), 1);

        assertThat(list.bankProducts()).containsExactly(response);
        assertThat(list.totalCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("상세 응답에는 이자율(퍼센트 값), 기간, 설명, 최소·최대 예치금이 담긴다")
    void detailFrom() {
        BankProduct product = bankProduct(2L, "튼튼 예금", "0.0500", "목돈을 모으는 예금", 14, 1000, 10000);

        BankProductDetailResponse response = BankProductDetailResponse.from(product);

        assertThat(response.bankProductId()).isEqualTo(2L);
        assertThat(response.productName()).isEqualTo("튼튼 예금");
        assertThat(response.interestRate().toString()).isEqualTo("5");
        assertThat(response.durationDays()).isEqualTo(14);
        assertThat(response.description()).isEqualTo("목돈을 모으는 예금");
        assertThat(response.minDeposit()).isEqualTo(1000L);
        assertThat(response.maxDeposit()).isEqualTo(10000L);
    }
}
