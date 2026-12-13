package app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Unico lugar que sabe donde esta la carpeta del proyecto (Aplicacion).
 * Todos los archivos de datos (usuarios.txt, datos/, modelos/) se piden aqui.
 */
public final class Rutas {

    private static final Path PROYECTO = buscarProyecto();

    private Rutas() {
    }

    /** Ejemplo: Rutas.archivo("datos", "usuarios") -> Aplicacion/datos/usuarios */
    public static Path archivo(String... partes) {
        return PROYECTO.resolve(Paths.get("", partes));
    }

    private static Path buscarProyecto() {
        // 1. Al ejecutar desde VS Code las clases estan en Aplicacion/bin.
        try {
            Path clases = Paths.get(App.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
            if (Files.isDirectory(clases) && clases.getFileName() != null
                    && clases.getFileName().toString().equalsIgnoreCase("bin")) {
                return clases.getParent();
            }
        } catch (Exception ignorado) {
            // Si no se puede saber, se prueban las otras opciones.
        }
        // 2. Si se ejecuta desde la carpeta de arriba (JavaProjectApp).
        Path actual = Paths.get("").toAbsolutePath();
        Path aplicacion = actual.resolve("Aplicacion");
        return Files.isDirectory(aplicacion) ? aplicacion : actual;
    }
}
