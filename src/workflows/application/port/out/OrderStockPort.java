package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.inventory.api.StockRequest;
import java.util.List;
import java.util.UUID;

/** Consumer-specific workflow boundary: OrderStockPort. */
public interface OrderStockPort extends StockAvailabilityPort {
    void deduct(Session session, UUID orderId, List<StockRequest> lines);
}
