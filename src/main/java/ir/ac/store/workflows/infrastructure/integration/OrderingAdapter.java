package ir.ac.store.workflows.infrastructure.integration;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.ordering.api.CreateOrderCommand;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.ordering.api.OrderingApi;
import ir.ac.store.workflows.application.port.out.OrderingPort;
import java.util.UUID;

public final class OrderingAdapter implements OrderingPort {
    private final OrderingApi provider;
    public OrderingAdapter(OrderingApi provider) { this.provider = provider; }
    @Override public OrderView create(Session session, CreateOrderCommand command) { return provider.create(session, command); }
    @Override public OrderView detail(Session session, UUID id) { return provider.detail(session, id); }
    @Override public void markPaid(Session session, UUID id) { provider.markPaid(session, id); }
    @Override public long unitsSold(UUID id) { return provider.unitsSold(id); }
}
