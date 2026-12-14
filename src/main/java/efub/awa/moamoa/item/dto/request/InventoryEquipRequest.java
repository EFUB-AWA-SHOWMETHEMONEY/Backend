package efub.awa.moamoa.item.dto.request;

import jakarta.validation.constraints.NotNull;

public record InventoryEquipRequest(
        @NotNull Boolean isEquipped
) {
}
