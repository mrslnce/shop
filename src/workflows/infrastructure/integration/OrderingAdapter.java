package workflows.infrastructure.integration;

import modules.accounts.api.Session;
import modules.ordering.api.CreateOrderCommand;
import modules.ordering.api.OrderView;
import modules.ordering.api.OrderingApi;
import workflows.application.port.out.OrderCreationPort;
import workflows.application.port.out.OrderPaymentPort;
import workflows.application.port.out.SalesReadPort;
import java.util.UUID;

public final class OrderingAdapter implements OrderCreationPort, OrderPaymentPort, SalesReadPort {
    private final OrderingApi provider;
    public OrderingAdapter(OrderingApi provider) { this.provider = provider; }
    @Override public OrderView create(Session session, CreateOrderCommand command) { return provider.create(session, command); }
    @Override public OrderView detail(Session session, UUID id) { return provider.detail(session, id); }
    @Override public void markPaid(Session session, UUID id) { provider.markPaid(session, id); }
    @Override public long unitsSold(UUID id) { return provider.unitsSold(id); }
}
