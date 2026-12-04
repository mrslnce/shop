package modules.ordering.api;

import shared.kernel.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderView(UUID id, UUID customerId, List<OrderLineSnapshot> lines,
    ShippingAddressSnapshot shippingAddress, Money total, OrderStatus status, Instant createdAt) {
    public OrderView { lines = List.copyOf(lines); }
}
