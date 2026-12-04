package modules.inventory.application.port.out;

import modules.accounts.api.ActorSnapshot;
import modules.accounts.api.Role;
import modules.accounts.api.Session;

public interface AccessControlPort {
    ActorSnapshot authenticate(Session session, Role requiredRole);
}
