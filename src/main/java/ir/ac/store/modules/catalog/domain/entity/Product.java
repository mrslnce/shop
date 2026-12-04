package ir.ac.store.modules.catalog.domain.entity;

import ir.ac.store.modules.catalog.domain.valueobject.ProductData;
import ir.ac.store.shared.kernel.Rules;
import java.time.Instant;
import java.util.UUID;

/** Product metadata; stock is owned by the inventory module. */
public final class Product {
    private final UUID id;
    private final Instant createdAt;
    private ProductData data;
    private boolean active = true;

    public Product(UUID id, ProductData data, Instant createdAt) {
        this.id = Rules.required(id, "Product ID");
        this.data = Rules.required(data, "Product details");
        this.createdAt = Rules.required(createdAt, "Creation time");
    }

    public UUID id() { return id; }
    public Instant createdAt() { return createdAt; }
    public ProductData data() { return data; }
    public boolean active() { return active; }
    public void edit(ProductData data) { this.data = Rules.required(data, "Product details"); }
    public void deactivate() { active = false; }

    public Product copy() {
        Product copy = new Product(id, data, createdAt);
        if (!active) { copy.deactivate(); }
        return copy;
    }
}
