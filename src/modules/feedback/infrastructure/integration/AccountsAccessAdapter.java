package modules.feedback.infrastructure.integration;

import modules.accounts.api.ActorSnapshot;
import modules.accounts.api.AuthenticationApi;
import modules.accounts.api.Role;
import modules.accounts.api.Session;
import modules.feedback.application.port.out.AccessControlPort;

public final class AccountsAccessAdapter implements AccessControlPort {
    private final AuthenticationApi authentication;
    public AccountsAccessAdapter(AuthenticationApi authentication) { this.authentication = authentication; }
    @Override public ActorSnapshot authenticate(Session session, Role requiredRole) {
        return authentication.authenticate(session, requiredRole);
    }
}
