package ir.ac.store.modules.cart.api;

import ir.ac.store.shared.kernel.Quantity;
import java.util.UUID;

public record CartLineSnapshot(UUID productId, Quantity quantity) { }
