package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.bank.dto.response.BankProductDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

    // ---------- 상세 조회 ----------

    @Test
    @DisplayName("예금 상품 상세: 이자율은 퍼센트 값이고, 최소·최대 예치금과 설명이 함께 내려간다")
    void getBankProduct() {
        when(bankProductRepository.findById(1L)).thenReturn(Optional.of(
                bankProduct(1L, "새싹 예금", "0.0340", "적은 금액으로 시작하는 예금", 7, 100, 1000)));

        BankProductDetailResponse response = service.getBankProduct(1L);

        assertThat(response.bankProductId()).isEqualTo(1L);
        assertThat(response.productName()).isEqualTo("새싹 예금");
        assertThat(response.interestRate().toString()).isEqualTo("3.4");
        assertThat(response.durationDays()).isEqualTo(7);
        assertThat(response.description()).isEqualTo("적은 금액으로 시작하는 예금");
        assertThat(response.minDeposit()).isEqualTo(100L);
        assertThat(response.maxDeposit()).isEqualTo(1000L);
    }

    @Test
    @DisplayName("예금 상품 상세: 없는 상품이면 BANK_PRODUCT_NOT_FOUND")
    void getBankProduct_notFound() {
        when(bankProductRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBankProduct(404L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.BANK_PRODUCT_NOT_FOUND);
    }
}
