package modules.cart.application.port.out;

import modules.inventory.api.StockSnapshot;
import java.util.UUID;

public interface StockLookupPort { StockSnapshot stock(UUID id); }
