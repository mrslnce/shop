package workflows.application.port.out;

import modules.accounts.api.AddressSnapshot;
import modules.accounts.api.Session;
import java.util.UUID;

public interface AccountsPort {
    AddressSnapshot address(Session session, UUID id);
}
