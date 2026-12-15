package efub.awa.moamoa.bank.dto;

import efub.awa.moamoa.bank.dto.response.BankAccountDetailResponse;
import efub.awa.moamoa.bank.dto.response.BankAccountListResponse;
import efub.awa.moamoa.bank.dto.response.BankAccountResponse;
import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.member.entity.Member;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BankAccountResponseTest {

    private BankAccount account(Long id) {
        BankProduct product = bankProduct(2L, "튼튼 예금", "0.0360", "설명", 14, 1000, 10000);
        LocalDateTime start = LocalDateTime.of(2026, 9, 10, 10, 30, 0);
        BankAccount account = BankAccount.builder()
                .member(mock(Member.class))
                .bankProduct(product)
                .startDate(start)
                .maturityDate(start.plusDays(14))
                .startMoney(1000L)
                .expectedInterest(36L)
                .build();
        ReflectionTestUtils.setField(account, "id", id);
        return account;
    }

    @Test
    @DisplayName("계좌를 응답으로 바꾸면 endDate에는 만기 시각이 담긴다")
    void from() {
        BankAccountResponse response = BankAccountResponse.from(account(15L));

        assertThat(response.bankAccountId()).isEqualTo(15L);
        assertThat(response.bankProductId()).isEqualTo(2L);
        assertThat(response.bankProductName()).isEqualTo("튼튼 예금");
        assertThat(response.startMoney()).isEqualTo(1000L);
        assertThat(response.expectedInterest()).isEqualTo(36L);
        assertThat(response.endDate()).isEqualTo(LocalDateTime.of(2026, 9, 24, 10, 30, 0));
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("종료된 계좌는 status가 COMPLETED로 내려간다")
    void fromCompleted() {
        BankAccount account = account(15L);
        account.updateStatus(AccountStatus.COMPLETED);

        assertThat(BankAccountResponse.from(account).status()).isEqualTo(AccountStatus.COMPLETED);
    }

    @Test
    @DisplayName("목록 응답에는 계좌 목록과 총 개수가 담긴다")
    void listOf() {
        BankAccountResponse response = BankAccountResponse.from(account(15L));

        BankAccountListResponse list = BankAccountListResponse.of(List.of(response), 1);

        assertThat(list.bankAccounts()).containsExactly(response);
        assertThat(list.totalCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("상세 응답에는 회원 id, 시작·만기 시각이 함께 담긴다")
    void detailFrom() {
        BankAccount account = account(15L);
        when(account.getMember().getId()).thenReturn(1L);

        BankAccountDetailResponse response = BankAccountDetailResponse.from(account);

        assertThat(response.memberId()).isEqualTo(1L);
        assertThat(response.bankAccountId()).isEqualTo(15L);
        assertThat(response.bankProductId()).isEqualTo(2L);
        assertThat(response.bankProductName()).isEqualTo("튼튼 예금");
        assertThat(response.startDate()).isEqualTo(LocalDateTime.of(2026, 9, 10, 10, 30, 0));
        assertThat(response.endDate()).isEqualTo(LocalDateTime.of(2026, 9, 24, 10, 30, 0));
        assertThat(response.startMoney()).isEqualTo(1000L);
        assertThat(response.expectedInterest()).isEqualTo(36L);
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
    }
}
