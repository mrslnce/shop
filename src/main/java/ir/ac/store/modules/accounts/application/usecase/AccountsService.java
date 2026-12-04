package ir.ac.store.modules.accounts.application.usecase;

import ir.ac.store.modules.accounts.api.AccountsApi;
import ir.ac.store.modules.accounts.api.ActorSnapshot;
import ir.ac.store.modules.accounts.api.AddressData;
import ir.ac.store.modules.accounts.api.AddressSnapshot;
import ir.ac.store.modules.accounts.api.AuthenticationApi;
import ir.ac.store.modules.accounts.api.Profile;
import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.accounts.application.port.out.PasswordHasher;
import ir.ac.store.modules.accounts.application.port.out.RecoveryChannel;
import ir.ac.store.modules.accounts.domain.entity.Address;
import ir.ac.store.modules.accounts.domain.entity.User;
import ir.ac.store.modules.accounts.domain.repository.RecoveryRepository;
import ir.ac.store.modules.accounts.domain.repository.SessionRepository;
import ir.ac.store.modules.accounts.domain.repository.UserRepository;
import ir.ac.store.modules.accounts.domain.valueobject.Identity;
import ir.ac.store.modules.accounts.domain.valueobject.PasswordHash;
import ir.ac.store.modules.accounts.domain.valueobject.RecoveryChallenge;
import ir.ac.store.modules.accounts.domain.valueobject.SessionRecord;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class AccountsService implements AuthenticationApi, AccountsApi {
    private final UserRepository users;
    private final SessionRepository sessions;
    private final RecoveryRepository recoveryCodes;
    private final PasswordHasher hasher;
    private final RecoveryChannel recoveryChannel;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public AccountsService(UserRepository users, SessionRepository sessions, RecoveryRepository recoveryCodes,
                           PasswordHasher hasher, RecoveryChannel recoveryChannel, Clock clock) {
        this.users = users; this.sessions = sessions; this.recoveryCodes = recoveryCodes;
        this.hasher = Rules.required(hasher, "Password hasher");
        this.recoveryChannel = Rules.required(recoveryChannel, "Recovery channel");
        this.clock = Rules.required(clock, "Clock");
    }
    @Override public Profile register(String identifier, String password) {
        return create(identifier, password, User.Role.CUSTOMER);
    }
    @Override public Profile bootstrapAdmin(String identifier, String password) {
        if (!users.findAll().isEmpty()) { throw new ShopException(ShopException.Code.FORBIDDEN, "Administrator setup has already been completed."); }
        return create(identifier, password, User.Role.ADMIN);
    }
    private Profile create(String identifier, String password, User.Role role) {
        Identity identity = new Identity(identifier);
        requireUnique(identity, null);
        User user = new User(UUID.randomUUID(), identity, hasher.hash(password), role);
        users.save(user);
        return profile(user);
    }
    @Override public Session login(String identifier, String password) {
        Identity identity = new Identity(identifier);
        User user = users.findAll().stream().filter(u -> u.identity().equals(identity)).findFirst().orElse(null);
        Rules.check(password != null && !password.isBlank(), "Password must not be blank.");
        if (user == null || !hasher.matches(password, user.password())) {
            throw new ShopException(ShopException.Code.UNAUTHENTICATED, "Identifier or password is incorrect.");
        }
        Session session = new Session(UUID.randomUUID());
        sessions.save(new SessionRecord(session.token(), user.id()));
        return session;
    }
    @Override public void logout(Session session) { account(session); sessions.deleteById(session.token()); }
    @Override public Profile current(Session session) { return profile(account(session)); }
    @Override public Profile profile(Session session) { return current(session); }
    @Override public ActorSnapshot authenticate(Session session, Role requiredRole) {
        User user = account(session);
        Role role = Role.valueOf(user.role().name());
        if (requiredRole != null && role != requiredRole) {
            throw new ShopException(ShopException.Code.FORBIDDEN, "You are not allowed to perform this operation.");
        }
        return new ActorSnapshot(user.id(), role);
    }
    @Override public void requestRecovery(String identifier) {
        Identity identity = new Identity(identifier);
        User user = users.findAll().stream().filter(u -> u.identity().equals(identity)).findFirst()
                .orElseThrow(() -> new ShopException(ShopException.Code.NOT_FOUND, "This identifier is not registered."));
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        recoveryCodes.save(new RecoveryChallenge(identity.value(), user.id(), code, clock.instant().plus(Duration.ofMinutes(5))));
        recoveryChannel.deliver(identity.value(), code);
    }
    @Override public void resetPassword(String identifier, String code, String newPassword) {
        Identity identity = new Identity(identifier);
        RecoveryChallenge recovery = recoveryCodes.findById(identity.value()).orElse(null);
        Rules.check(recovery != null && recovery.accepts(code, clock.instant()), "Recovery code is invalid or expired.");
        PasswordHash password = hasher.hash(newPassword);
        User user = users.findById(recovery.userId()).orElseThrow();
        user.changePassword(password); users.save(user);
        recoveryCodes.deleteById(identity.value());
        sessions.findAll().stream().filter(s -> s.userId().equals(user.id())).forEach(s -> sessions.deleteById(s.token()));
    }
    @Override public Profile editProfile(Session session, String name, String identifier) {
        User user = account(session);
        Identity identity = new Identity(identifier);
        requireUnique(identity, user.id());
        String previous = user.identity().value();
        user.updateProfile(name, identity);
        users.save(user); recoveryCodes.deleteById(previous);
        return profile(user);
    }
    @Override public List<AddressSnapshot> addresses(Session session) {
        return customer(session).addresses().stream().map(this::address).toList();
    }
    @Override public AddressSnapshot address(Session session, UUID id) { return address(customer(session).address(id)); }
    @Override public AddressSnapshot addAddress(Session session, AddressData data) { return saveAddress(session, null, data); }
    @Override public AddressSnapshot editAddress(Session session, UUID id, AddressData data) {
        return saveAddress(session, Rules.required(id, "Address ID for editing"), data);
    }
    private AddressSnapshot saveAddress(Session session, UUID id, AddressData data) {
        User user = customer(session);
        Rules.required(data, "Address");
        var value = new ir.ac.store.modules.accounts.domain.valueobject.AddressData(data.recipient(), data.phone(),
                data.country(), data.city(), data.street(), data.postalCode(), data.label(), data.defaultAddress());
        Address result = user.saveAddress(id, value); users.save(user);
        return address(result);
    }
    @Override public void deleteAddress(Session session, UUID id) {
        User user = customer(session); user.removeAddress(id); users.save(user);
    }
    @Override public String authorName(UUID id) {
        return users.findById(id).orElseThrow(() -> new ShopException(ShopException.Code.NOT_FOUND, "User was not found.")).fullName();
    }
    private User account(Session session) {
        SessionRecord record = session == null || session.token() == null ? null : sessions.findById(session.token()).orElse(null);
        if (record == null) { throw new ShopException(ShopException.Code.UNAUTHENTICATED, "Please log in first."); }
        return users.findById(record.userId()).orElseThrow(() -> new ShopException(ShopException.Code.UNAUTHENTICATED, "Please log in first."));
    }
    private User customer(Session session) { authenticate(session, Role.CUSTOMER); return account(session); }
    private void requireUnique(Identity identity, UUID except) {
        if (users.findAll().stream().anyMatch(u -> u.identity().equals(identity) && !u.id().equals(except))) {
            throw new ShopException(ShopException.Code.DUPLICATE, "Email or mobile number is already registered.");
        }
    }
    private Profile profile(User user) {
        return new Profile(user.id(), user.fullName(), user.identity().value(), Role.valueOf(user.role().name()));
    }
    private AddressSnapshot address(Address address) {
        var a = address.data();
        return new AddressSnapshot(address.id(), new AddressData(a.recipient(), a.phone(), a.country(), a.city(),
                a.street(), a.postalCode(), a.label(), a.defaultAddress()));
    }
}
