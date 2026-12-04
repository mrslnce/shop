package ir.ac.store.modules.accounts.api;

import java.util.List;
import java.util.UUID;

public interface AccountsApi {
    Profile profile(Session session);
    Profile editProfile(Session session, String name, String identifier);
    List<AddressSnapshot> addresses(Session session);
    AddressSnapshot address(Session session, UUID addressId);
    AddressSnapshot addAddress(Session session, AddressData data);
    AddressSnapshot editAddress(Session session, UUID id, AddressData data);
    void deleteAddress(Session session, UUID id);
    String authorName(UUID userId);
}
