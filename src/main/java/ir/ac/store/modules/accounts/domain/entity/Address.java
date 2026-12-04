package ir.ac.store.modules.accounts.domain.entity;

import ir.ac.store.modules.accounts.domain.valueobject.AddressData;
import ir.ac.store.modules.accounts.domain.valueobject.Identity;
import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

/** Identity is retained when the address book entry is edited. */
public record Address(UUID id, AddressData data) {
    public Address { Rules.required(id, "Identifier"); Rules.required(data, "Address"); }
}
