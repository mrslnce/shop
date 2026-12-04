package ir.ac.store.workflows.infrastructure.integration;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.inventory.api.InventoryApi;
import ir.ac.store.modules.inventory.api.StockRequest;
import ir.ac.store.modules.inventory.api.StockSnapshot;
import ir.ac.store.workflows.application.port.out.InventoryPort;
import java.util.List;
import java.util.UUID;

public final class InventoryAdapter implements InventoryPort {
    private final InventoryApi provider;
    public InventoryAdapter(InventoryApi provider) { this.provider = provider; }
    @Override public void initialize(Session session, UUID productId, int quantity) { provider.initialize(session, productId, quantity); }
    @Override public StockSnapshot stock(UUID id) { return provider.stock(id); }
    @Override public void requireAvailable(List<StockRequest> lines) { provider.requireAvailable(lines); }
    @Override public void deduct(Session session, UUID orderId, List<StockRequest> lines) { provider.deduct(session, orderId, lines); }
}
