package ir.ac.store.workflows.api;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.ordering.api.OrderView;
import java.util.UUID;

public interface CheckoutApi { OrderView checkout(Session session, UUID addressId); }
