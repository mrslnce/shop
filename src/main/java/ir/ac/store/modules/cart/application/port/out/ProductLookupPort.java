package ir.ac.store.modules.cart.application.port.out;

import ir.ac.store.modules.catalog.api.ProductSnapshot;
import java.util.UUID;

public interface ProductLookupPort { ProductSnapshot detail(UUID id); }
