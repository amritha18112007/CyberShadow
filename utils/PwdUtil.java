package utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PwdUtil {

    private static final int SALT_BYTES = 16;       
    private static final int ITERATIONS = 600_000;  
    private static final int KEY_BITS   = 256;    

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String salt) {
        byte[] hash = pbkdf2(password, Base64.getDecoder().decode(salt));
        return Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verify(String password, String salt, String storedHash) {
        byte[] newHash = pbkdf2(password, Base64.getDecoder().decode(salt));
        byte[] oldHash = Base64.getDecoder().decode(storedHash);
        return MessageDigest.isEqual(newHash, oldHash);
    }

    private static byte[] pbkdf2(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing is not available", e);
        } finally {
            spec.clearPassword();
        }
    }
}