package servicios;

import java.util.regex.Pattern;

/**
 * Reglas de los datos de registro. Cada metodo devuelve null si el dato es valido,
 * o el mensaje de error para mostrar al usuario.
 */
public final class Validaciones {

    private static final Pattern NOMBRE = Pattern.compile("^[A-Za-z0-9_]{3,20}$");
    private static final Pattern CORREO =
        Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validaciones() {
    }

    public static String nombreUsuario(String nombre) {
        if (nombre.isEmpty()) {
            return "Write a username.";
        }
        if (!NOMBRE.matcher(nombre).matches()) {
            return "The username must have 3 to 20 characters: letters, numbers or _ (no spaces).";
        }
        return null;
    }

    public static String correo(String correo) {
        if (correo.isEmpty()) {
            return "Write your email.";
        }
        if (correo.length() > 100 || !CORREO.matcher(correo).matches()) {
            return "Write a valid email, for example name@gmail.com.";
        }
        return null;
    }

    public static String contrasena(String contrasena) {
        if (contrasena.isEmpty()) {
            return "Write a password.";
        }
        if (contrasena.length() < 8 || contrasena.length() > 64) {
            return "The password must have 8 to 64 characters.";
        }
        if (contrasena.chars().anyMatch(Character::isWhitespace)) {
            return "The password cannot have spaces.";
        }
        boolean tieneLetra = contrasena.chars().anyMatch(Character::isLetter);
        boolean tieneNumero = contrasena.chars().anyMatch(Character::isDigit);
        if (!tieneLetra || !tieneNumero) {
            return "The password must have at least one letter and one number.";
        }
        return null;
    }
}
