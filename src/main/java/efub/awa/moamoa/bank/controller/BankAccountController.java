package efub.awa.moamoa.bank.controller;

import efub.awa.moamoa.bank.dto.response.BankAccountDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankAccountListResponse;
import efub.awa.moamoa.bank.service.BankAccountService;
import efub.awa.moamoa.global.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    //"/me"처럼 고정된 경로가 먼저 매칭되므로, 위의 내 계좌 목록 조회와 겹치지 않는다.
    @GetMapping("/{accountId}")
    public ResponseEntity<ApiResponse<BankAccountDetailResponse>> getBankAccount(@AuthenticationPrincipal Long memberId,
                                                                                 @PathVariable("accountId") Long accountId) {
        log.info("은행 계좌 상세 조회 API - memberId: {}, accountId: {}", memberId, accountId);

        BankAccountDetailResponse response = bankAccountService.getBankAccount(memberId, accountId);
        return ResponseEntity.ok(ApiResponse.success("예금 계좌 상세 조회가 완료되었습니다.", response));
    }
}
