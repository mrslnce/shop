package ir.ac.store;

import ir.ac.store.modules.accounts.api.AddressSnapshot;
import ir.ac.store.modules.accounts.api.Profile;
import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.shared.kernel.ShopException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccountServiceTest {
    private Fixture f;
    @BeforeEach void setup() { f = new Fixture(); }

    @Test @DisplayName("US-01 DS-01: email/mobile registration and uniqueness")
    void registrationAndUniqueness() {
        f.shop.auth.register("New@Example.com", "pass");
        assertNotNull(f.shop.auth.login("new@example.com", "pass"));
        assertNotNull(f.shop.auth.login("09123456789", "bob-pass"));
        assertEquals(ShopException.Code.DUPLICATE, assertThrows(ShopException.class,
                () -> f.shop.auth.register("NEW@example.com", "other")).code());
        assertThrows(ShopException.class, () -> f.shop.auth.register("bad@", "pass"));
        assertThrows(ShopException.class, () -> f.shop.auth.register("other@example.com", " "));
    }

    @Test @DisplayName("US-02 DS-02 DS-27: successful and failed login")
    void loginValidation() {
        assertEquals("alice@example.com", f.shop.auth.current(f.alice).identity());
        assertThrows(ShopException.class, () -> f.shop.auth.login("alice@example.com", "wrong"));
        assertThrows(ShopException.class, () -> f.shop.auth.login("", ""));
        assertThrows(ShopException.class, () -> f.shop.auth.login("missing@example.com", ""));
        assertThrows(ShopException.class, () -> f.shop.auth.current(new Session(UUID.randomUUID())));
    }

    @Test @DisplayName("US-03 DS-03: logout revokes the old session")
    void logoutRevokesAccess() {
        f.shop.auth.logout(f.alice);
        assertThrows(ShopException.class, () -> f.shop.users.profile(f.alice));
        assertThrows(ShopException.class, () -> f.shop.carts.view(f.alice));
        assertThrows(ShopException.class, () -> f.shop.orders.mine(f.alice));
    }

    @Test @DisplayName("US-04 DS-04: verified, expiring, one-use password recovery")
    void recoveryAndSessionRevocation() {
        assertThrows(ShopException.class, () -> f.shop.auth.requestRecovery("missing@example.com"));
        f.shop.auth.requestRecovery("alice@example.com");
        String code = f.recoveryCode[0];
        assertThrows(ShopException.class, () -> f.shop.auth.resetPassword("alice@example.com", "bad", "fresh"));
        f.shop.auth.resetPassword("alice@example.com", code, "fresh");
        assertThrows(ShopException.class, () -> f.shop.auth.current(f.alice));
        assertThrows(ShopException.class, () -> f.shop.auth.login("alice@example.com", "alice-pass"));
        assertNotNull(f.shop.auth.login("alice@example.com", "fresh"));
        assertThrows(ShopException.class, () -> f.shop.auth.resetPassword("alice@example.com", code, "other"));
    }

    @Test void recoveryCodeExpiresAtFiveMinutes() {
        f.shop.auth.requestRecovery("alice@example.com");
        f.clock.advanceSeconds(300);
        assertThrows(ShopException.class, () -> f.shop.auth.resetPassword("alice@example.com", f.recoveryCode[0], "fresh"));
    }

    @Test @DisplayName("US-05 US-06 DS-05: safe profile output and validated editing")
    void profileAndEditing() {
        assertFalse(f.shop.users.profile(f.alice).toString().contains("alice-pass"));
        assertTrue(java.util.Arrays.stream(Profile.class.getRecordComponents())
                .noneMatch(c -> c.getName().toLowerCase().contains("password")));
        assertThrows(ShopException.class, () -> f.shop.users.editProfile(f.alice, " ", "new@example.com"));
        assertThrows(ShopException.class, () -> f.shop.users.editProfile(f.alice, "New", "09123456789"));
        assertEquals("Alice", f.shop.users.profile(f.alice).fullName());
        f.shop.users.editProfile(f.alice, "New Name", "new@example.com");
        assertThrows(ShopException.class, () -> f.shop.auth.login("alice@example.com", "alice-pass"));
        assertNotNull(f.shop.auth.login("new@example.com", "alice-pass"));
    }

    @Test @DisplayName("US-07 DS-06 DS-07 DS-08: address CRUD and ownership")
    void addressesAndOwnership() {
        AddressSnapshot second = f.shop.users.addAddress(f.alice, f.addressData("Work"));
        assertEquals(1, f.shop.users.addresses(f.alice).stream().filter(a -> a.data().defaultAddress()).count());
        assertThrows(ShopException.class, () -> f.shop.users.editAddress(f.bob, second.id(), f.addressData("Other")));
        assertThrows(ShopException.class, () -> f.shop.users.deleteAddress(f.bob, second.id()));
        assertThrows(ShopException.class, () -> f.shop.users.editAddress(f.alice, null, f.addressData("Other")));
        f.shop.users.editAddress(f.alice, second.id(), f.addressData("Office"));
        f.shop.users.deleteAddress(f.alice, second.id());
        assertEquals(1, f.shop.users.addresses(f.alice).size());
        assertTrue(f.shop.users.addresses(f.alice).getFirst().data().defaultAddress());
    }

    @Test void passwordsUseDifferentSaltsAndDoNotExposeMaterial() {
        var hasher = new ir.ac.store.modules.accounts.infrastructure.security.Pbkdf2PasswordHasher();
        ir.ac.store.modules.accounts.domain.valueobject.PasswordHash first = hasher.hash("same-password");
        ir.ac.store.modules.accounts.domain.valueobject.PasswordHash second = hasher.hash("same-password");
        assertNotEquals(first.salt(), second.salt());
        assertTrue(hasher.matches("same-password", first));
        assertFalse(hasher.matches("different", first));
        assertEquals("[protected]", first.toString());
    }

    @Test void customersCannotBecomeAdministrators() {
        assertEquals(Role.CUSTOMER, f.shop.auth.current(f.alice).role());
        assertThrows(ShopException.class, () -> f.shop.auth.bootstrapAdmin("evil@example.com", "pass"));
    }
}
