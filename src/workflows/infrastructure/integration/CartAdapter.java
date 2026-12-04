package workflows.infrastructure.integration;

import modules.accounts.api.Session;
import modules.cart.api.CartApi;
import modules.cart.api.CartSnapshot;
import workflows.application.port.out.CartPort;

public final class CartAdapter implements CartPort {
    private final CartApi provider;
    public CartAdapter(CartApi provider) { this.provider = provider; }
    @Override public CartSnapshot snapshot(Session session) { return provider.snapshot(session); }
    @Override public void clear(Session session) { provider.clear(session); }
}
