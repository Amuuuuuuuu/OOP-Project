package service.authentification;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Implémentation PBKDF2-HMAC-SHA-256 sans dépendance externe.
 *
 * Le format stocké est :
 * $pbkdf2-sha256$iterations$salt$derivedKey
 */
public final class HacheurMotDePassePbkdf2 implements HacheurMotDePasse {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "$pbkdf2-sha256$";
    private static final int ITERATIONS = 600_000;
    private static final int MIN_ITERATIONS = 100_000;
    private static final int MAX_ITERATIONS = 1_000_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private final SecureRandom random;

    public HacheurMotDePassePbkdf2() {
        this(new SecureRandom());
    }

    HacheurMotDePassePbkdf2(SecureRandom random) {
        if (random == null) throw new IllegalArgumentException("SecureRandom obligatoire.");
        this.random = random;
    }

    @Override
    public String hacher(char[] motDePasse) {
        if (motDePasse == null || motDePasse.length == 0) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        }

        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] derived = derive(motDePasse, salt, ITERATIONS);

        return PREFIX + ITERATIONS + "$"
                + Base64.getUrlEncoder().withoutPadding().encodeToString(salt) + "$"
                + Base64.getUrlEncoder().withoutPadding().encodeToString(derived);
    }

    @Override
    public boolean verifier(char[] motDePasse, String empreinte) {
        if (motDePasse == null || motDePasse.length == 0 || empreinte == null) return false;

        try {
            if (!empreinte.startsWith(PREFIX)) return false;
            String[] parts = empreinte.substring(PREFIX.length()).split("\\$", -1);
            if (parts.length != 3) return false;

            int iterations = Integer.parseInt(parts[0]);
            if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) return false;

            byte[] salt = Base64.getUrlDecoder().decode(parts[1]);
            byte[] expected = Base64.getUrlDecoder().decode(parts[2]);
            if (salt.length != SALT_BYTES || expected.length != KEY_BITS / 8) return false;

            byte[] actual = derive(motDePasse, salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] derive(char[] motDePasse, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse, salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM)
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("PBKDF2-HMAC-SHA-256 indisponible.", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
