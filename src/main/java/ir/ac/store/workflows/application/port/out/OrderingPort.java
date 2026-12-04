package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.ordering.api.CreateOrderCommand;
import ir.ac.store.modules.ordering.api.OrderView;
import java.util.UUID;

public interface OrderingPort {
    OrderView create(Session session, CreateOrderCommand command);
    OrderView detail(Session session, UUID id);
    void markPaid(Session session, UUID id);
    long unitsSold(UUID id);
}
