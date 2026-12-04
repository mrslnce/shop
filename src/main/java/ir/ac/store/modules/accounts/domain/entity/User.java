package ir.ac.store.modules.accounts.domain.entity;

import ir.ac.store.modules.accounts.domain.valueobject.AddressData;
import ir.ac.store.modules.accounts.domain.valueobject.Identity;
import ir.ac.store.modules.accounts.domain.valueobject.PasswordHash;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** RI: identity/password are valid; address keys match IDs; at most one default. */
public final class User {
    public enum Role { CUSTOMER, ADMIN }

    private final UUID id;
    private final Role role;
    private Identity identity;
    private String fullName;
    private PasswordHash password;
    private final Map<UUID, Address> addresses = new LinkedHashMap<>();

    public User(UUID id, Identity identity, PasswordHash password, Role role) {
        this.id = Rules.required(id, "Identifier");
        this.identity = Rules.required(identity, "Login identifier");
        this.password = Rules.required(password, "Password");
        this.role = Rules.required(role, "Role");
        this.fullName = role == Role.ADMIN ? "Store administrator" : "Customer";
    }

    public UUID id() { return id; }
    public Role role() { return role; }
    public Identity identity() { return identity; }
    public String fullName() { return fullName; }
    public PasswordHash password() { return password; }
    public List<Address> addresses() { return List.copyOf(addresses.values()); }

    public void updateProfile(String name, Identity identity) {
        String checkedName = Rules.text(name, "Name");
        Identity checkedIdentity = Rules.required(identity, "Login identifier");
        this.fullName = checkedName;
        this.identity = checkedIdentity;
    }

    public void changePassword(PasswordHash password) {
        this.password = Rules.required(password, "Password");
    }

    public Address address(UUID addressId) {
        Address address = addresses.get(addressId);
        if (address == null) {
            throw new ShopException(ShopException.Code.NOT_FOUND, "Address was not found in your address book.");
        }
        return address;
    }

    public Address saveAddress(UUID addressId, AddressData data) {
        Rules.required(data, "Address");
        boolean creating = addressId == null;
        UUID target = creating ? UUID.randomUUID() : address(addressId).id();
        AddressData checked = data.withDefault(data.defaultAddress() || addresses.isEmpty());
        if (checked.defaultAddress()) {
            addresses.replaceAll((key, old) -> new Address(key, old.data().withDefault(false)));
        }
        Address result = new Address(target, checked);
        addresses.put(target, result);
        ensureDefault();
        return addresses.get(target);
    }

    public void removeAddress(UUID addressId) {
        address(addressId);
        addresses.remove(addressId);
        ensureDefault();
    }

    public User copy() {
        User copy = new User(id, identity, password, role);
        copy.fullName = fullName;
        copy.addresses.putAll(addresses);
        return copy;
    }

    private void ensureDefault() {
        if (!addresses.isEmpty() && addresses.values().stream().noneMatch(a -> a.data().defaultAddress())) {
            Address first = addresses.values().iterator().next();
            addresses.put(first.id(), new Address(first.id(), first.data().withDefault(true)));
        }
    }
}
