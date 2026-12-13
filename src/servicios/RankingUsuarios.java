package servicios;

import app.Rutas;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import modelo.EntradaRanking;

/** Consulta los resumenes de usuarios registrados sin crear ni cambiar archivos. */
public final class RankingUsuarios {

    private RankingUsuarios() {
    }

    public static List<EntradaRanking> cargar() throws IOException {
        return cargar(Rutas.archivo("datos", "usuarios"), RepositorioUsuarios.get().nombres());
    }

    // Permite verificar el ranking con carpetas temporales, sin usar datos reales.
    static List<EntradaRanking> cargar(Path carpetaUsuarios, Collection<String> usuarios)
            throws IOException {
        Path base = carpetaUsuarios.toAbsolutePath().normalize();
        List<EntradaRanking> entradas = new ArrayList<>();
        for (String usuario : usuarios) {
            Path carpeta = base.resolve(usuario.toLowerCase(Locale.ROOT)).normalize();
            if (!base.equals(carpeta.getParent())) {
                throw new IOException("Invalid username in the ranking: " + usuario);
            }
            Path archivo = carpeta.resolve("progreso.properties");
            Properties datos = leerProgreso(archivo, usuario);
            entradas.add(new EntradaRanking(0, usuario,
                enteroNoNegativo(datos, "xpTotal", usuario),
                enteroNoNegativo(datos, "partidas", usuario)));
        }
        entradas.sort(Comparator.comparingInt(EntradaRanking::xpTotal).reversed()
            .thenComparing(EntradaRanking::usuario, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(EntradaRanking::usuario));

        List<EntradaRanking> ranking = new ArrayList<>();
        int posicion = 0;
        int xpAnterior = -1;
        for (int indice = 0; indice < entradas.size(); indice++) {
            EntradaRanking entrada = entradas.get(indice);
            if (entrada.xpTotal() != xpAnterior) {
                posicion = indice + 1;
                xpAnterior = entrada.xpTotal();
            }
            ranking.add(new EntradaRanking(posicion, entrada.usuario(),
                entrada.xpTotal(), entrada.partidas()));
        }
        return List.copyOf(ranking);
    }

    private static Properties leerProgreso(Path archivo, String usuario) throws IOException {
        Properties datos = new Properties();
        try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            datos.load(lector);
        } catch (NoSuchFileException nuevoUsuario) {
            // Quien aun no inicio una partida participa con cero XP.
        } catch (IllegalArgumentException error) {
            throw new IOException("Invalid progress file for " + usuario + ".", error);
        } catch (IOException error) {
            throw new IOException("Could not read progress for " + usuario + ".", error);
        }
        return datos;
    }

    private static int enteroNoNegativo(Properties datos, String clave, String usuario)
            throws IOException {
        try {
            int valor = Integer.parseInt(datos.getProperty(clave, "0").strip());
            if (valor < 0) {
                throw new NumberFormatException("Negative value");
            }
            return valor;
        } catch (NumberFormatException error) {
            throw new IOException("Invalid " + clave + " in the progress for " + usuario + ".", error);
        }
    }
}
