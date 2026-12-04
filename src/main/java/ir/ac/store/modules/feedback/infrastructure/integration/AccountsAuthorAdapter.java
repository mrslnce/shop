package ir.ac.store.modules.feedback.infrastructure.integration;

import ir.ac.store.modules.accounts.api.AccountsApi;
import ir.ac.store.modules.feedback.application.port.out.AuthorLookupPort;
import java.util.UUID;

public final class AccountsAuthorAdapter implements AuthorLookupPort {
    private final AccountsApi accounts;
    public AccountsAuthorAdapter(AccountsApi accounts) { this.accounts = accounts; }
    @Override public String authorName(UUID id) { return accounts.authorName(id); }
}
