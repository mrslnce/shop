package modules.cart.api;

import shared.kernel.Quantity;
import java.util.UUID;

public record CartLineSnapshot(UUID productId, Quantity quantity) { }
