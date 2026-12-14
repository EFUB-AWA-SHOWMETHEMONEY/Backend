package efub.awa.moamoa.bank.controller;

import efub.awa.moamoa.bank.dto.request.SubscribeBankProductRequest;
import efub.awa.moamoa.bank.dto.response.BankProductDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.dto.response.SubscribeBankProductResponse;
import efub.awa.moamoa.bank.service.BankAccountService;
import efub.awa.moamoa.bank.service.BankProductService;
import efub.awa.moamoa.global.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/banks/products")
public class BankProductController {

    private final BankProductService bankProductService;
    private final BankAccountService bankAccountService;

    @GetMapping
    public ResponseEntity<ApiResponse<BankProductListResponse>> getBankProductList(@AuthenticationPrincipal Long memberId) {
        log.info("은행 예금 상품 목록 조회 API - memberId: {}", memberId);

        BankProductListResponse response = bankProductService.getBankProductList();
        return ResponseEntity.ok(ApiResponse.success("은행 예금 상품 목록 조회 요청이 성공했습니다.", response));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<BankProductDetailResponse>> getBankProduct(@AuthenticationPrincipal Long memberId,
                                                                                 @PathVariable("productId") Long productId) {
        log.info("은행 예금 상품 상세 조회 API - memberId: {}, productId: {}", memberId, productId);

        BankProductDetailResponse response = bankProductService.getBankProduct(productId);
        return ResponseEntity.ok(ApiResponse.success("은행 예금 상품 상세 조회 요청이 성공했습니다.", response));
    }

    @PostMapping("/{productId}/subscribe")
    public ResponseEntity<ApiResponse<SubscribeBankProductResponse>> subscribeBankProduct(@AuthenticationPrincipal Long memberId,
                                                                                          @PathVariable("productId") Long productId,
                                                                                          @Valid @RequestBody SubscribeBankProductRequest request) {
        log.info("은행 예금 상품 가입 API - memberId: {}, productId: {}, deposit: {}", memberId, productId, request.deposit());

        SubscribeBankProductResponse response = bankAccountService.subscribe(memberId, productId, request.deposit());
        return ResponseEntity.ok(ApiResponse.success("예금 상품 가입이 완료되었습니다.", response));
    }
}
