package modelo;

/**
 * Un usuario registrado. En usuarios.txt se guarda una linea por usuario:
 * nombre;correo;sal;hash
 * La contraseña nunca se guarda: solo su hash (ver Seguridad).
 */
public record Usuario(String nombre, String correo, String sal, String hash) {

    private static final String SEPARADOR = ";";

    public String aLinea() {
        return String.join(SEPARADOR, nombre, correo, sal, hash);
    }

    /** Devuelve null si la linea esta vacia, es un comentario o no tiene el formato correcto. */
    public static Usuario desdeLinea(String linea) {
        if (linea == null || linea.isBlank() || linea.startsWith("#")) {
            return null;
        }
        String[] partes = linea.strip().split(SEPARADOR, -1);
        if (partes.length != 4) {
            return null;
        }
        for (String parte : partes) {
            if (parte.isBlank()) {
                return null;
            }
        }
        return new Usuario(partes[0], partes[1], partes[2], partes[3]);
    }
}
