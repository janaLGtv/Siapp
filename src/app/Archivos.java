package app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Leer y guardar archivos:
 *   - .properties (clave=valor): el progreso y la pausa de cada usuario.
 *   - tablas de texto con columnas separadas por ";": verbos.txt y canciones.txt.
 */
public final class Archivos {

    // Marca invisible que algunos editores ponen al principio de un archivo de texto.
    private static final String MARCA_INVISIBLE = String.valueOf((char) 0xFEFF);

    private Archivos() {
    }

    /** Lee el archivo. Si no existe, devuelve uno vacio. */
    public static Properties leer(Path archivo) throws IOException {
        Properties datos = new Properties();
        if (Files.exists(archivo)) {
            try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
                datos.load(lector);
            }
        }
        return datos;
    }

    /**
     * Guarda primero en un archivo temporal y luego lo reemplaza:
     * si la app se cierra a mitad de camino, el archivo anterior no se daña.
     */
    public static void guardar(Path archivo, Properties datos) throws IOException {
        Files.createDirectories(archivo.getParent());
        Path temporal = archivo.resolveSibling(archivo.getFileName() + ".tmp");
        try (Writer escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
            datos.store(escritor, "SiaPP");
        }
        Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Lee una tabla de texto que esta dentro de src (por ejemplo "/canciones/canciones.txt").
     * Cada linea es una fila con columnas separadas por ";". Las lineas vacias y las que
     * empiezan con # se ignoran. Si una fila no tiene entre 'minimo' y 'maximo' columnas,
     * avisa en que linea esta el error.
     */
    public static List<String[]> leerTabla(String recurso, int minimo, int maximo) {
        InputStream entrada = Archivos.class.getResourceAsStream(recurso);
        if (entrada == null) {
            throw new IllegalStateException("File not found: " + recurso);
        }
        List<String[]> filas = new ArrayList<>();
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            String linea;
            int numero = 0;
            while ((linea = lector.readLine()) != null) {
                numero++;
                linea = linea.replace(MARCA_INVISIBLE, "").strip();
                if (linea.isEmpty() || linea.startsWith("#")) {
                    continue;   // lineas vacias y comentarios
                }
                String[] columnas = linea.split(";", -1);
                if (columnas.length < minimo || columnas.length > maximo) {
                    throw new IllegalStateException(recurso + ", line " + numero + ": expected "
                        + minimo + " to " + maximo + " columns separated by ;");
                }
                for (int i = 0; i < columnas.length; i++) {
                    columnas[i] = columnas[i].strip();
                }
                filas.add(columnas);
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return filas;
    }

    /** Lee un numero entero. Si falta o esta mal escrito, devuelve 0. */
    public static int entero(Properties datos, String clave) {
        try {
            return Integer.parseInt(datos.getProperty(clave, "0").strip());
        } catch (NumberFormatException error) {
            return 0;
        }
    }
}
