package modules.feedback.infrastructure.integration;

import modules.accounts.api.AccountsApi;
import modules.feedback.application.port.out.AuthorLookupPort;
import java.util.UUID;

public final class AccountsAuthorAdapter implements AuthorLookupPort {
    private final AccountsApi accounts;
    public AccountsAuthorAdapter(AccountsApi accounts) { this.accounts = accounts; }
    @Override public String authorName(UUID id) { return accounts.authorName(id); }
}
