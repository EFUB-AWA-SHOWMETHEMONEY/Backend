package efub.awa.moamoa.bank.controller;

import efub.awa.moamoa.bank.dto.response.BankProductListResponse;
import efub.awa.moamoa.bank.service.BankProductService;
import efub.awa.moamoa.global.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/banks/products")
public class BankProductController {

    private final BankProductService bankProductService;

    @GetMapping
    public ResponseEntity<ApiResponse<BankProductListResponse>> getBankProductList(@AuthenticationPrincipal Long memberId) {
        log.info("은행 예금 상품 목록 조회 API - memberId: {}", memberId);

        BankProductListResponse response = bankProductService.getBankProductList();
        return ResponseEntity.ok(ApiResponse.success("은행 예금 상품 목록 조회 요청이 성공했습니다.", response));
    }
}
