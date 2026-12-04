package modules.inventory.api;

import modules.accounts.api.Session;
import java.util.List;
import java.util.UUID;

public interface InventoryApi {
    void initialize(Session session, UUID productId, int quantity);
    StockSnapshot stock(UUID productId);
    StockSnapshot adjust(Session session, UUID productId, int delta);
    void requireAvailable(List<StockRequest> lines);
    void deduct(Session session, UUID orderId, List<StockRequest> lines);
    List<StockMovementResult> history(Session session);
}
