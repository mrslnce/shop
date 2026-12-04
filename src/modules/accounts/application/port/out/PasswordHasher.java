package modules.accounts.application.port.out;

import modules.accounts.domain.valueobject.PasswordHash;

public interface PasswordHasher {
    PasswordHash hash(String password);
    boolean matches(String password, PasswordHash stored);
}
