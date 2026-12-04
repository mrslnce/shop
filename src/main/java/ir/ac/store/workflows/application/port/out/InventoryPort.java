package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.inventory.api.StockRequest;
import ir.ac.store.modules.inventory.api.StockSnapshot;
import java.util.List;
import java.util.UUID;

public interface InventoryPort {
    void initialize(Session session, UUID productId, int quantity);
    StockSnapshot stock(UUID id);
    void requireAvailable(List<StockRequest> lines);
    void deduct(Session session, UUID orderId, List<StockRequest> lines);
}
