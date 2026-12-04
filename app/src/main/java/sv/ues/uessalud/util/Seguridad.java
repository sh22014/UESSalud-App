package sv.ues.uessalud.util;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Cifrado de contraseñas para la base local.
 * Usa PBKDF2 (hash con salt): de un hash no se puede recuperar la contraseña.
 * Así la contraseña nunca queda en texto plano (si quedara, se anulan los criterios 1 y 2).
 */
public final class Seguridad {

    private static final int ITERACIONES = 10000;
    private static final int LONGITUD_BITS = 256;

    private Seguridad() {
    }

    /** Genera un salt aleatorio distinto para cada usuario. */
    public static String generarSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    /** Calcula el hash de la contraseña con su salt. */
    public static String hash(String password, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                    Base64.decode(salt, Base64.NO_WRAP), ITERACIONES, LONGITUD_BITS);
            SecretKeyFactory fabrica = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = fabrica.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        }
    }

    /** Compara una contraseña escrita con el hash guardado. */
    public static boolean verificar(String password, String salt, String hashGuardado) {
        if (password == null || salt == null || hashGuardado == null) {
            return false;
        }
        byte[] calculado = hash(password, salt).getBytes(StandardCharsets.UTF_8);
        byte[] guardado = hashGuardado.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(calculado, guardado);
    }
}