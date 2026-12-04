package ir.ac.store.modules.ordering.api;

import ir.ac.store.modules.accounts.api.Session;
import java.util.List;
import java.util.UUID;

/** Trusted in-process contract. Order lines are supplied by the checkout workflow. */
public interface OrderingApi {
    OrderView create(Session session, CreateOrderCommand command);
    List<OrderView> mine(Session session);
    OrderView detail(Session session, UUID id);
    List<OrderView> all(Session session, OrderStatus status);
    OrderView adminDetail(Session session, UUID id);
    void markPaid(Session session, UUID id);
    boolean purchased(UUID customerId, UUID productId);
    long unitsSold(UUID productId);
}
