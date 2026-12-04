package workflows.infrastructure.integration;

import modules.accounts.api.Session;
import modules.inventory.api.InventoryApi;
import modules.inventory.api.StockRequest;
import modules.inventory.api.StockSnapshot;
import workflows.application.port.out.StockManagementPort;
import workflows.application.port.out.OrderStockPort;
import java.util.List;
import java.util.UUID;

public final class InventoryAdapter implements StockManagementPort, OrderStockPort {
    private final InventoryApi provider;
    public InventoryAdapter(InventoryApi provider) { this.provider = provider; }
    @Override public void initialize(Session session, UUID productId, int quantity) { provider.initialize(session, productId, quantity); }
    @Override public StockSnapshot stock(UUID id) { return provider.stock(id); }
    @Override public void requireAvailable(List<StockRequest> lines) { provider.requireAvailable(lines); }
    @Override public void deduct(Session session, UUID orderId, List<StockRequest> lines) { provider.deduct(session, orderId, lines); }
}
