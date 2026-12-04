package modules.cart.application.port.out;

import modules.catalog.api.ProductSnapshot;
import java.util.UUID;

public interface ProductLookupPort { ProductSnapshot detail(UUID id); }
