package ir.ac.store.modules.inventory.infrastructure.integration;

import ir.ac.store.modules.accounts.api.ActorSnapshot;
import ir.ac.store.modules.accounts.api.AuthenticationApi;
import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.inventory.application.port.out.AccessControlPort;

public final class AccountsAccessAdapter implements AccessControlPort {
    private final AuthenticationApi authentication;
    public AccountsAccessAdapter(AuthenticationApi authentication) { this.authentication = authentication; }
    @Override public ActorSnapshot authenticate(Session session, Role requiredRole) {
        return authentication.authenticate(session, requiredRole);
    }
}
