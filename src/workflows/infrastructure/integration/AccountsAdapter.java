package workflows.infrastructure.integration;

import modules.accounts.api.AccountsApi;
import modules.accounts.api.AddressSnapshot;
import modules.accounts.api.Session;
import workflows.application.port.out.AccountsPort;
import java.util.UUID;

public final class AccountsAdapter implements AccountsPort {
    private final AccountsApi provider;
    public AccountsAdapter(AccountsApi provider) { this.provider = provider; }
    @Override public AddressSnapshot address(Session session, UUID id) { return provider.address(session, id); }
}
