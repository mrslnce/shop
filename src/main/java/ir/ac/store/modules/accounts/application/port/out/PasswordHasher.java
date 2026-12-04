package ir.ac.store.modules.accounts.application.port.out;

import ir.ac.store.modules.accounts.domain.valueobject.PasswordHash;

public interface PasswordHasher {
    PasswordHash hash(String password);
    boolean matches(String password, PasswordHash stored);
}
