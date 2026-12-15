package efub.awa.moamoa.trade.dto.request;

import efub.awa.moamoa.trade.enums.TradeStatus;
import jakarta.validation.constraints.NotNull;

public record TradeStatusUpdateRequest(
        @NotNull
        TradeStatus action
) {
}
