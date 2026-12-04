package ir.ac.store.modules.ordering.domain.entity;

import ir.ac.store.modules.ordering.domain.valueobject.OrderLine;
import ir.ac.store.modules.ordering.domain.valueobject.ShippingAddressSnapshot;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Order contents are immutable. Only its payment lifecycle changes. */
public final class Order {
    public enum Status { UNPAID, PAID }

    private final UUID id;
    private final UUID customerId;
    private final List<OrderLine> lines;
    private final ShippingAddressSnapshot shippingAddress;
    private final Money total;
    private final Instant createdAt;
    private Status status = Status.UNPAID;

    public Order(UUID id, UUID customerId, List<OrderLine> lines, ShippingAddressSnapshot address, Instant createdAt) {
        this.id = Rules.required(id, "Order ID");
        this.customerId = Rules.required(customerId, "Customer");
        Rules.required(lines, "Order lines");
        Rules.check(!lines.isEmpty() && lines.stream().allMatch(l -> l != null), "Order must contain valid lines.");
        Rules.check(lines.stream().map(OrderLine::productId).distinct().count() == lines.size(), "Duplicate order lines are not allowed.");
        this.lines = List.copyOf(lines);
        this.shippingAddress = Rules.required(address, "Shipping address");
        this.createdAt = Rules.required(createdAt, "Order time");
        this.total = lines.stream().map(OrderLine::total).reduce(Money.ZERO, Money::add);
    }

    public UUID id() { return id; }
    public UUID customerId() { return customerId; }
    public List<OrderLine> lines() { return lines; }
    public ShippingAddressSnapshot shippingAddress() { return shippingAddress; }
    public Money total() { return total; }
    public Instant createdAt() { return createdAt; }
    public Status status() { return status; }

    public Order copy() {
        Order copy = new Order(id, customerId, lines, shippingAddress, createdAt);
        copy.status = status;
        return copy;
    }

    public void requireUnpaid() {
        if (status != Status.UNPAID) {
            throw new ShopException(ShopException.Code.NOT_PAYABLE, "An order that is already paid cannot be paid again.");
        }
    }

    public void markPaid() { requireUnpaid(); status = Status.PAID; }
}
