package efub.awa.moamoa.bank.controller;

import efub.awa.moamoa.bank.dto.response.BankAccountListResponse;
import efub.awa.moamoa.bank.service.BankAccountService;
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
@RequestMapping("/api/banks/accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<BankAccountListResponse>> getMyBankAccounts(@AuthenticationPrincipal Long memberId) {
        log.info("내 은행 계좌 목록 조회 API - memberId: {}", memberId);

        BankAccountListResponse response = bankAccountService.getMyBankAccounts(memberId);
        return ResponseEntity.ok(ApiResponse.success("은행 계좌 목록 조회 요청이 성공했습니다.", response));
    }
}
