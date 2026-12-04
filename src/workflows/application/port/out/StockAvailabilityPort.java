package workflows.application.port.out;

import modules.inventory.api.StockRequest;
import java.util.List;

/** Consumer-specific workflow boundary: StockAvailabilityPort. */
public interface StockAvailabilityPort {
    void requireAvailable(List<StockRequest> lines);
}
