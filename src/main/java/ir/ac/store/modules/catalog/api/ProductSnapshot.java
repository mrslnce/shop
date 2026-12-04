package ir.ac.store.modules.catalog.api;

import java.time.Instant;
import java.util.UUID;

public record ProductSnapshot(UUID id, ProductData data, String categoryName, boolean active, Instant createdAt) { }
