package ir.ac.store.modules.cart.infrastructure.integration;

import ir.ac.store.modules.cart.application.port.out.StockLookupPort;
import ir.ac.store.modules.inventory.api.InventoryApi;
import ir.ac.store.modules.inventory.api.StockSnapshot;
import java.util.UUID;

public final class InventoryStockAdapter implements StockLookupPort {
    private final InventoryApi inventory;
    public InventoryStockAdapter(InventoryApi inventory) { this.inventory = inventory; }
    @Override public StockSnapshot stock(UUID id) { return inventory.stock(id); }
}
