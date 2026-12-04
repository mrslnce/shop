package ir.ac.store.modules.inventory.application.port.out;

import ir.ac.store.modules.accounts.api.ActorSnapshot;
import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;

public interface AccessControlPort {
    ActorSnapshot authenticate(Session session, Role requiredRole);
}
