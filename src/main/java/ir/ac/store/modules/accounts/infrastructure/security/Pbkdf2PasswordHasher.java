package ir.ac.store.modules.accounts.infrastructure.security;

import ir.ac.store.modules.accounts.application.port.out.PasswordHasher;
import ir.ac.store.modules.accounts.domain.valueobject.PasswordHash;
import ir.ac.store.shared.kernel.Rules;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** PBKDF2 uses an independent random salt for every new password. */
public final class Pbkdf2PasswordHasher implements PasswordHasher {
    private static final int ITERATIONS = 210_000;
    private final SecureRandom random = new SecureRandom();

    public PasswordHash hash(String password) {
        requirePassword(password);
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        byte[] digest = derive(password, salt, ITERATIONS);
        return new PasswordHash(Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(digest), ITERATIONS);
    }

    public boolean matches(String password, PasswordHash stored) {
        requirePassword(password);
        byte[] actual = derive(password, Base64.getDecoder().decode(stored.salt()), stored.iterations());
        byte[] expected = Base64.getDecoder().decode(stored.digest());
        try { return MessageDigest.isEqual(actual, expected); }
        finally { Arrays.fill(actual, (byte) 0); Arrays.fill(expected, (byte) 0); }
    }

    private static void requirePassword(String value) {
        Rules.check(value != null && !value.isBlank(), "Password must not be blank.");
    }

    private byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException ex) { throw new IllegalStateException("PBKDF2 unavailable", ex); }
        finally { spec.clearPassword(); }
    }
}
