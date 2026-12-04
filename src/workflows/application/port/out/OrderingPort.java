package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.ordering.api.CreateOrderCommand;
import modules.ordering.api.OrderView;
import java.util.UUID;

public interface OrderingPort {
    OrderView create(Session session, CreateOrderCommand command);
    OrderView detail(Session session, UUID id);
    void markPaid(Session session, UUID id);
    long unitsSold(UUID id);
}
