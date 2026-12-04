package ir.ac.store.modules.ordering.api;

import ir.ac.store.shared.kernel.Rules;
import java.util.List;

public record CreateOrderCommand(List<OrderLineSnapshot> lines, ShippingAddressSnapshot shippingAddress) {
    public CreateOrderCommand { lines = List.copyOf(lines); Rules.required(shippingAddress, "Address"); }
}
