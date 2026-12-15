package efub.awa.moamoa.bank.dto.request;

import jakarta.validation.constraints.NotNull;

public record SubscribeBankProductRequest(
        @NotNull(message = "예치금이 필요합니다.")
        Long deposit
) {
}
