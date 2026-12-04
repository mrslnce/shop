package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.cart.api.CartSnapshot;

public interface CartPort {
    CartSnapshot snapshot(Session session);
    void clear(Session session);
}
