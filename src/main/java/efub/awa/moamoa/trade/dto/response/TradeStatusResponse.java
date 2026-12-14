package efub.awa.moamoa.trade.dto.response;

import efub.awa.moamoa.trade.entity.Trade;
import efub.awa.moamoa.trade.enums.TradeStatus;

public record TradeStatusResponse(
        Long tradeId,
        TradeStatus status,
        boolean myConfirmed,
        boolean counterpartyConfirmed
) {
    public static TradeStatusResponse from(Trade trade, boolean myConfirmed, boolean counterpartyConfirmed) {
        return new TradeStatusResponse(
                trade.getId(),
                trade.getStatus(),
                myConfirmed,
                counterpartyConfirmed
        );
    }
}
