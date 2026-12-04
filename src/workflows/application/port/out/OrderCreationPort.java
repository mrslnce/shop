package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.ordering.api.CreateOrderCommand;
import modules.ordering.api.OrderView;

/** Consumer-specific workflow boundary: OrderCreationPort. */
public interface OrderCreationPort {
    OrderView create(Session session, CreateOrderCommand command);
}
