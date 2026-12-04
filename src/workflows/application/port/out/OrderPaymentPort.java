package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.ordering.api.OrderView;
import java.util.UUID;

/** Consumer-specific workflow boundary: OrderPaymentPort. */
public interface OrderPaymentPort {
    OrderView detail(Session session, UUID id);
    void markPaid(Session session, UUID id);
}
