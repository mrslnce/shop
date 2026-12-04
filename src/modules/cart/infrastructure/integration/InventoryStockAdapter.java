package modules.cart.infrastructure.integration;

import modules.cart.application.port.out.StockLookupPort;
import modules.inventory.api.InventoryApi;
import modules.inventory.api.StockSnapshot;
import java.util.UUID;

public final class InventoryStockAdapter implements StockLookupPort {
    private final InventoryApi inventory;
    public InventoryStockAdapter(InventoryApi inventory) { this.inventory = inventory; }
    @Override public StockSnapshot stock(UUID id) { return inventory.stock(id); }
}
