package servicios;

import app.Archivos;
import app.Rutas;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Properties;
import modelo.Puntaje;

/**
 * Progreso personal de cada usuario. Cada uno tiene su propia carpeta:
 *
 *   datos/usuarios/<usuario>/progreso.properties     -> resumen (XP total, records por nivel)
 *   datos/usuarios/<usuario>/partidas.csv            -> historial, una linea por partida
 *   datos/usuarios/<usuario>/pausa-<nivel>.properties -> partida en pausa (si hay)
 *
 * Asi solo se lee el archivo del usuario que inicio sesion, no los de todos.
 */
public final class ProgresoUsuario {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String CABECERA_PARTIDAS =
        "fecha;nivel;xp;primer_intento;pronunciadas;saltadas;total";

    private final Path carpeta;
    private final Path archivoProgreso;
    private final Properties datos;

    private ProgresoUsuario(Path carpeta, Properties datos) {
        this.carpeta = carpeta;
        this.archivoProgreso = carpeta.resolve("progreso.properties");
        this.datos = datos;
    }

    public static Path carpetaDe(String usuario) {
        return Rutas.archivo("datos", "usuarios", usuario.toLowerCase(Locale.ROOT));
    }

    /** Lee el progreso del usuario. Si es nuevo, crea su carpeta y su archivo. */
    public static ProgresoUsuario cargar(String usuario) throws IOException {
        Path carpeta = carpetaDe(usuario);
        Path archivo = carpeta.resolve("progreso.properties");
        boolean esNuevo = !Files.exists(archivo);
        ProgresoUsuario progreso = new ProgresoUsuario(carpeta, Archivos.leer(archivo));
        if (esNuevo) {
            progreso.datos.setProperty("usuario", usuario);
            progreso.datos.setProperty("creado", ahora());
            Archivos.guardar(archivo, progreso.datos);
        }
        return progreso;
    }

    public int xpTotal() {
        return Archivos.entero(datos, "xpTotal");
    }

    public int partidasJugadas() {
        return Archivos.entero(datos, "partidas");
    }

    public int mejorXp(String nivel) {
        return Archivos.entero(datos, "mejorXp." + nivel);
    }

    public String ultimaPartida() {
        return datos.getProperty("ultimaPartida", "");
    }

    /** Suma la partida al resumen y la agrega al historial. */
    public synchronized void registrarPartida(String nivel, Puntaje puntaje, int total)
            throws IOException {
        String fecha = ahora();
        datos.setProperty("xpTotal", String.valueOf(xpTotal() + puntaje.xp()));
        datos.setProperty("partidas", String.valueOf(partidasJugadas() + 1));
        if (puntaje.xp() > mejorXp(nivel)) {
            datos.setProperty("mejorXp." + nivel, String.valueOf(puntaje.xp()));
        }
        datos.setProperty("ultimaPartida", fecha);
        Archivos.guardar(archivoProgreso, datos);

        Path historial = carpeta.resolve("partidas.csv");
        String linea = String.join(";", fecha, nivel, String.valueOf(puntaje.xp()),
            String.valueOf(puntaje.aciertosPrimerIntento()), String.valueOf(puntaje.pronunciadas()),
            String.valueOf(puntaje.saltadas()), String.valueOf(total)) + System.lineSeparator();
        String cabecera = Files.exists(historial) ? "" : CABECERA_PARTIDAS + System.lineSeparator();
        Files.writeString(historial, cabecera + linea, StandardCharsets.UTF_8,
            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    // ---------- Partida en pausa (una por nivel) ----------

    public boolean tienePausa(String nivel) {
        return Files.exists(archivoPausa(nivel));
    }

    public void guardarPausa(String nivel, Properties estado) throws IOException {
        Archivos.guardar(archivoPausa(nivel), estado);
    }

    /** Devuelve la partida en pausa, o null si no hay. */
    public Properties leerPausa(String nivel) throws IOException {
        return tienePausa(nivel) ? Archivos.leer(archivoPausa(nivel)) : null;
    }

    public void borrarPausa(String nivel) throws IOException {
        Files.deleteIfExists(archivoPausa(nivel));
    }

    private Path archivoPausa(String nivel) {
        return carpeta.resolve("pausa-" + nivel + ".properties");
    }

    private static String ahora() {
        return LocalDateTime.now().format(FECHA);
    }
}
