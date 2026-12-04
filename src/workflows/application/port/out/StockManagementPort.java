package workflows.application.port.out;

import modules.accounts.api.Session;
import java.util.UUID;

/** Consumer-specific workflow boundary: StockManagementPort. */
public interface StockManagementPort extends StockReadPort {
    void initialize(Session session, UUID productId, int quantity);
}
