package ir.ac.store.workflows.api;

import ir.ac.store.modules.catalog.api.ProductData;
import java.util.UUID;

public record ProductView(UUID id, ProductData data, String categoryName, int stock, boolean active, java.time.Instant createdAt) { }
