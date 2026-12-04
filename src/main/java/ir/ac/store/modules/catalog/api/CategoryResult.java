package ir.ac.store.modules.catalog.api;

import java.util.UUID;

public record CategoryResult(UUID id, String name, boolean active) { }
