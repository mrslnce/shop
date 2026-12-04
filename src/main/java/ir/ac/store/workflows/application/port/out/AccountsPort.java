package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.accounts.api.AddressSnapshot;
import ir.ac.store.modules.accounts.api.Session;
import java.util.UUID;

public interface AccountsPort {
    AddressSnapshot address(Session session, UUID id);
}
