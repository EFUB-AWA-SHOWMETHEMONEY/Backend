package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BankProductServiceTest {

    private BankProductRepository bankProductRepository;
    private BankProductService service;

    @BeforeEach
    void setUp() {
        bankProductRepository = mock(BankProductRepository.class);
        service = new BankProductService(bankProductRepository);
    }

    @Test
    @DisplayName("예금 상품 목록: 리포지토리가 준 순서(id 오름차순) 그대로, 이자율은 퍼센트 값으로 내려간다")
    void getBankProductList() {
        when(bankProductRepository.findAllByOrderByIdAsc()).thenReturn(List.of(
                bankProduct(1L, "새싹 예금", "0.0340", "적은 금액으로 시작하는 예금", 7, 100, 1000),
                bankProduct(2L, "튼튼 예금", "0.0360", "목돈을 모으는 예금", 14, 1000, 10000)));

        BankProductListResponse response = service.getBankProductList();

        assertThat(response.totalCount()).isEqualTo(2);
        assertThat(response.bankProducts()).extracting("bankProductId").containsExactly(1L, 2L);
        assertThat(response.bankProducts()).extracting("productName").containsExactly("새싹 예금", "튼튼 예금");
        assertThat(response.bankProducts()).extracting(p -> p.interestRate().toString()).containsExactly("3.4", "3.6");
        assertThat(response.bankProducts()).extracting("description")
                .containsExactly("적은 금액으로 시작하는 예금", "목돈을 모으는 예금");
        assertThat(response.bankProducts()).extracting("durationDays").containsExactly(7, 14);
    }

    @Test
    @DisplayName("예금 상품 목록: 상품이 없으면 에러 없이 빈 목록과 totalCount 0을 돌려준다")
    void getBankProductList_empty() {
        when(bankProductRepository.findAllByOrderByIdAsc()).thenReturn(List.of());

        BankProductListResponse response = service.getBankProductList();

        assertThat(response.bankProducts()).isEmpty();
        assertThat(response.totalCount()).isZero();
    }
}
