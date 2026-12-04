package ir.ac.store.modules.ordering.application.usecase;

import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.ordering.api.CreateOrderCommand;
import ir.ac.store.modules.ordering.api.OrderLineSnapshot;
import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.ordering.api.OrderingApi;
import ir.ac.store.modules.ordering.api.ShippingAddressSnapshot;
import ir.ac.store.modules.ordering.application.port.out.AccessControlPort;
import ir.ac.store.modules.ordering.domain.entity.Order;
import ir.ac.store.modules.ordering.domain.repository.OrderRepository;
import ir.ac.store.modules.ordering.domain.valueobject.OrderLine;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class OrderService implements OrderingApi {
    private final OrderRepository orders;
    private final AccessControlPort access;
    private final Clock clock;
    public OrderService(OrderRepository orders, AccessControlPort access, Clock clock) {
        this.orders = orders; this.access = access; this.clock = clock;
    }
    @Override public OrderView create(Session session, CreateOrderCommand command) {
        UUID customer = access.authenticate(session, Role.CUSTOMER).id(); Rules.required(command, "Order");
        var a = command.shippingAddress();
        var address = new ir.ac.store.modules.ordering.domain.valueobject.ShippingAddressSnapshot(a.recipient(), a.phone(), a.country(), a.city(), a.street(), a.postalCode(), a.label(), a.defaultAddress());
        var lines = command.lines().stream().map(l -> new OrderLine(l.productId(), l.productName(), l.unitPrice(), l.quantity())).toList();
        Order order = new Order(UUID.randomUUID(), customer, lines, address, clock.instant());
        orders.save(order); return view(order);
    }
    @Override public List<OrderView> mine(Session session) {
        UUID customer = access.authenticate(session, Role.CUSTOMER).id();
        return orders.findAll().stream().filter(o -> o.customerId().equals(customer)).map(this::view).toList();
    }
    @Override public OrderView detail(Session session, UUID id) { return view(ownedOrder(session, id)); }
    @Override public List<OrderView> all(Session session, OrderStatus status) {
        access.authenticate(session, Role.ADMIN);
        return orders.findAll().stream().filter(o -> status == null || o.status().name().equals(status.name())).map(this::view).toList();
    }
    @Override public OrderView adminDetail(Session session, UUID id) { access.authenticate(session, Role.ADMIN); return view(order(id)); }
    @Override public void markPaid(Session session, UUID id) { Order order = ownedOrder(session, id); order.markPaid(); orders.save(order); }
    @Override public boolean purchased(UUID customerId, UUID productId) {
        return orders.findAll().stream().anyMatch(o -> o.customerId().equals(customerId) && o.status() == Order.Status.PAID
                && o.lines().stream().anyMatch(l -> l.productId().equals(productId)));
    }
    @Override public long unitsSold(UUID productId) {
        return orders.findAll().stream().filter(o -> o.status() == Order.Status.PAID).flatMap(o -> o.lines().stream())
                .filter(l -> l.productId().equals(productId)).mapToLong(l -> l.quantity().value()).sum();
    }
    private Order ownedOrder(Session session, UUID id) {
        UUID customer = access.authenticate(session, Role.CUSTOMER).id(); Order order = order(id);
        Rules.owns(order.customerId(), customer); return order;
    }
    private Order order(UUID id) { return orders.findById(id).orElseThrow(() -> new ShopException(ShopException.Code.NOT_FOUND, "Order was not found.")); }
    private OrderView view(Order order) {
        var a = order.shippingAddress();
        return new OrderView(order.id(), order.customerId(), order.lines().stream().map(l -> new OrderLineSnapshot(l.productId(), l.productName(), l.unitPrice(), l.quantity())).toList(),
                new ShippingAddressSnapshot(a.recipient(), a.phone(), a.country(), a.city(), a.street(), a.postalCode(), a.label(), a.defaultAddress()),
                order.total(), OrderStatus.valueOf(order.status().name()), order.createdAt());
    }
}
