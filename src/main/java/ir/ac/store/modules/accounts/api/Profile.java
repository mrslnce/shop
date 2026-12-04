package ir.ac.store.modules.accounts.api;

import java.util.UUID;

public record Profile(UUID id, String fullName, String identity, Role role) { }
