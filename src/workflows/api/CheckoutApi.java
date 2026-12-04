package workflows.api;

import modules.accounts.api.Session;
import modules.ordering.api.OrderView;
import java.util.UUID;

public interface CheckoutApi { OrderView checkout(Session session, UUID addressId); }
