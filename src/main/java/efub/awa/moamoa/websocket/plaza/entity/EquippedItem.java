package efub.awa.moamoa.websocket.plaza.entity;

import efub.awa.moamoa.item.entity.Item;

public record EquippedItem(
        Long itemId,
        String itemCode,
        String itemImageUrl
) {
    public static EquippedItem from (Item item) {
        return new EquippedItem(item.getId(), item.getItemCode(), item.getImageUrl());
    }
}
