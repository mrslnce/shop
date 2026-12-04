package ir.ac.store.modules.feedback.application.port.out;

import ir.ac.store.modules.catalog.api.ProductSnapshot;
import java.util.UUID;

public interface ProductLookupPort { ProductSnapshot detail(UUID id); }
