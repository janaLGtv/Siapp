package modelo;

import app.Archivos;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Catalogo de canciones. Se lee de src/canciones/canciones.txt:
 * para agregar una cancion solo se agrega una linea ahi (y su carpeta con la portada).
 */
public final class Canciones {

    private static final List<Cancion> TODAS = cargar();

    private Canciones() {
    }

    public static List<Cancion> todas() {
        return TODAS;
    }

    /** Las que van en "Featured songs". */
    public static List<Cancion> destacadas() {
        return TODAS.stream().filter(Cancion::destacada).toList();
    }

    /** Las de una dificultad (Easy, Medium o Hard). */
    public static List<Cancion> de(Dificultad dificultad) {
        return TODAS.stream().filter(c -> c.dificultad() == dificultad).toList();
    }

    // Cada linea: id;titulo;artista;dificultad;tiempo verbal;destacada
    private static List<Cancion> cargar() {
        List<Cancion> canciones = new ArrayList<>();
        for (String[] fila : Archivos.leerTabla("/canciones/canciones.txt", 6, 6)) {
            canciones.add(new Cancion(fila[0], fila[1], fila[2],
                Dificultad.valueOf(fila[3].toUpperCase(Locale.ROOT)),
                TiempoVerbal.valueOf(fila[4].toUpperCase(Locale.ROOT)),
                fila[5].equalsIgnoreCase("yes")));
        }
        return List.copyOf(canciones);
    }
}
