package ir.ac.store.modules.cart.api;

import java.util.List;
import java.util.UUID;

public record CartSnapshot(UUID ownerId, List<CartLineSnapshot> lines) {
    public CartSnapshot { lines = List.copyOf(lines); }
}
