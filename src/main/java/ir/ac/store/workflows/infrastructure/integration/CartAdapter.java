package ir.ac.store.workflows.infrastructure.integration;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.cart.api.CartApi;
import ir.ac.store.modules.cart.api.CartSnapshot;
import ir.ac.store.workflows.application.port.out.CartPort;

public final class CartAdapter implements CartPort {
    private final CartApi provider;
    public CartAdapter(CartApi provider) { this.provider = provider; }
    @Override public CartSnapshot snapshot(Session session) { return provider.snapshot(session); }
    @Override public void clear(Session session) { provider.clear(session); }
}
