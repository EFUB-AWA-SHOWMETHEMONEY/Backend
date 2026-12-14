package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.bank.dto.response.BankProductDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.dto.response.BankProductResponse;
import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.repository.BankProductRepository;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankProductService {

    private final BankProductRepository bankProductRepository;

    //예금 상품 전체를 id 오름차순으로 조회한다. 페이징은 없고, 상품이 없으면 빈 목록을 돌려준다.
    @Transactional(readOnly = true)
    public BankProductListResponse getBankProductList() {
        List<BankProductResponse> bankProducts = bankProductRepository.findAllByOrderByIdAsc().stream()
                .map(BankProductResponse::from)
                .toList();

        log.info("은행 예금 상품 목록 조회 성공 - count: {}", bankProducts.size());
        return BankProductListResponse.of(bankProducts, bankProducts.size());
    }

    //예금 상품 한 건을 상세 조회한다. 없는 상품이면 BANK_PRODUCT_NOT_FOUND(404)다.
    @Transactional(readOnly = true)
    public BankProductDetailResponse getBankProduct(Long productId) {
        BankProduct product = bankProductRepository.findById(productId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 은행 상품 조회 - productId: {}", productId);
                    return new CustomException(ErrorCode.BANK_PRODUCT_NOT_FOUND);
                });

        log.info("은행 예금 상품 상세 조회 성공 - productId: {}", productId);
        return BankProductDetailResponse.from(product);
    }
}
