package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.inventory.api.StockRequest;
import modules.inventory.api.StockSnapshot;
import java.util.List;
import java.util.UUID;

public interface InventoryPort {
    void initialize(Session session, UUID productId, int quantity);
    StockSnapshot stock(UUID id);
    void requireAvailable(List<StockRequest> lines);
    void deduct(Session session, UUID orderId, List<StockRequest> lines);
}
