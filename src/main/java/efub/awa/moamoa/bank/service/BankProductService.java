package efub.awa.moamoa.bank.service;

import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.dto.response.BankProductResponse;
import efub.awa.moamoa.bank.repository.BankProductRepository;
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
}
