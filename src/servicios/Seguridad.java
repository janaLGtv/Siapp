package servicios;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Cifra contraseñas con PBKDF2 (viene con Java, no necesita librerias).
 * Cada usuario tiene su propia "sal" aleatoria, asi dos contraseñas iguales
 * producen hashes distintos.
 */
public final class Seguridad {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 120_000;
    private static final int BITS = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Seguridad() {
    }

    public static String nuevaSal() {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    public static String hash(char[] contrasena, String salBase64) {
        byte[] sal = Base64.getDecoder().decode(salBase64);
        PBEKeySpec especificacion = new PBEKeySpec(contrasena, sal, ITERACIONES, BITS);
        try {
            byte[] resultado = SecretKeyFactory.getInstance(ALGORITMO)
                .generateSecret(especificacion).getEncoded();
            return Base64.getEncoder().encodeToString(resultado);
        } catch (Exception error) {
            throw new IllegalStateException("Could not hash the password.", error);
        } finally {
            especificacion.clearPassword();
        }
    }

    /** Compara en tiempo constante para no dar pistas a un atacante. */
    public static boolean verificar(char[] contrasena, String salBase64, String hashGuardado) {
        byte[] calculado = Base64.getDecoder().decode(hash(contrasena, salBase64));
        byte[] guardado = Base64.getDecoder().decode(hashGuardado);
        return MessageDigest.isEqual(calculado, guardado);
    }
}
