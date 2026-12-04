package workflows.application.port.out;

import modules.inventory.api.StockSnapshot;
import java.util.UUID;

/** Consumer-specific workflow boundary: StockReadPort. */
public interface StockReadPort {
    StockSnapshot stock(UUID id);
}
