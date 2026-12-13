package servicios;

import java.io.IOException;
import modelo.Usuario;

/** Guarda quien inicio sesion mientras la app esta abierta. Sin sesion = invitado. */
public final class Sesion {

    private static Usuario usuario;
    private static ProgresoUsuario progreso;

    private Sesion() {
    }

    public static void iniciar(Usuario nuevoUsuario) throws IOException {
        progreso = ProgresoUsuario.cargar(nuevoUsuario.nombre());
        usuario = nuevoUsuario;
    }

    public static void cerrar() {
        usuario = null;
        progreso = null;
    }

    public static boolean activa() {
        return usuario != null;
    }

    public static Usuario usuario() {
        return usuario;
    }

    public static ProgresoUsuario progreso() {
        return progreso;
    }
}
