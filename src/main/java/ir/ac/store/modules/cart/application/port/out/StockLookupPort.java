package ir.ac.store.modules.cart.application.port.out;

import ir.ac.store.modules.inventory.api.StockSnapshot;
import java.util.UUID;

public interface StockLookupPort { StockSnapshot stock(UUID id); }
