package modelo;

import app.Archivos;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Catalogo de niveles. Los verbos de cada nivel NO estan escritos en Java:
 * se leen de src/niveles/<id>/verbos.txt, junto a sus imagenes.
 *
 * Para agregar un nivel nuevo:
 *   1. Crea la carpeta src/niveles/intermediate/ con sus imagenes y su verbos.txt.
 *   2. Agrega aqui:  public static final Nivel INTERMEDIATE = cargar("intermediate", "Intermediate Level");
 *   3. Agregalo a la lista TODOS.
 */
public final class Niveles {

    // El id ("beginner") se usa en carpetas y en el progreso guardado; el nombre es lo que se ve.
    public static final Nivel BEGINNER = cargar("beginner", "Easy");

    private static final List<Nivel> TODOS = List.of(BEGINNER);

    // Nivel que se juega al abrir la pantalla Nivel.fxml.
    private static Nivel actual = BEGINNER;

    private Niveles() {
    }

    public static List<Nivel> todos() {
        return TODOS;
    }

    public static Nivel actual() {
        return actual;
    }

    /** Lo usa la pantalla ElegirNivel antes de abrir Nivel.fxml. */
    public static void elegir(Nivel nivel) {
        actual = nivel;
    }

    /** Busca un nivel por su id. Devuelve null si todavia no existe. */
    public static Nivel buscar(String id) {
        for (Nivel nivel : TODOS) {
            if (nivel.id().equals(id)) {
                return nivel;
            }
        }
        return null;
    }

    /**
     * Lee niveles/<id>/verbos.txt.
     * Cada linea: verbo;traduccion;imagen.png;pasado;forma-ing;participio;complemento
     * Las ultimas cuatro columnas son opcionales, pero sin ellas no funcionan los tiempos
     * que las usan (Past Simple, continuos, perfectos) ni las oraciones completas.
     */
    private static Nivel cargar(String id, String nombre) {
        String carpeta = "/niveles/" + id + "/";
        List<Ejercicio> ejercicios = new ArrayList<>();
        for (String[] fila : Archivos.leerTabla(carpeta + "verbos.txt", 3, 7)) {
            ejercicios.add(new Ejercicio(fila[0].toLowerCase(Locale.ROOT), fila[1], carpeta + fila[2],
                columna(fila, 3), columna(fila, 4), columna(fila, 5), columna(fila, 6)));
        }
        if (ejercicios.isEmpty()) {
            throw new IllegalStateException(carpeta + "verbos.txt has no verbs.");
        }
        return new Nivel(id, nombre, List.copyOf(ejercicios));
    }

    // Columna opcional: si la linea no la tiene, queda vacia.
    private static String columna(String[] partes, int indice) {
        return indice < partes.length ? partes[indice] : "";
    }
}
