package ir.ac.store.modules.catalog.domain.entity;

import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

public record Category(UUID id, String name, boolean active) {
    public Category { Rules.required(id, "Category ID"); name = Rules.text(name, "Category name"); }
}
