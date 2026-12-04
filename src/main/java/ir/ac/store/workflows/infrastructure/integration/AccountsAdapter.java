package ir.ac.store.workflows.infrastructure.integration;

import ir.ac.store.modules.accounts.api.AccountsApi;
import ir.ac.store.modules.accounts.api.AddressSnapshot;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.workflows.application.port.out.AccountsPort;
import java.util.UUID;

public final class AccountsAdapter implements AccountsPort {
    private final AccountsApi provider;
    public AccountsAdapter(AccountsApi provider) { this.provider = provider; }
    @Override public AddressSnapshot address(Session session, UUID id) { return provider.address(session, id); }
}
