package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.cart.api.CartSnapshot;

public interface CartPort {
    CartSnapshot snapshot(Session session);
    void clear(Session session);
}
