package ir.ac.store.modules.accounts.api;


public interface AuthenticationApi {
    Profile register(String identifier, String password);
    Profile bootstrapAdmin(String identifier, String password);
    Session login(String identifier, String password);
    void logout(Session session);
    Profile current(Session session);
    ActorSnapshot authenticate(Session session, Role requiredRole);
    void requestRecovery(String identifier);
    void resetPassword(String identifier, String code, String newPassword);
}
