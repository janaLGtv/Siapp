package modelo;

import app.Archivos;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Las escenas de Sentences para We / They, leidas de src/niveles/beginner/oraciones.txt.
 * Si un verbo no tiene escena, usa siempre la imagen y el complemento de verbos.txt.
 */
public final class Escenas {

    private static final String ARCHIVO = "/niveles/beginner/oraciones.txt";
    private static final Map<String, Escena> POR_VERBO = cargar();

    private Escenas() {
    }

    /** La escena de ese verbo, o null si no tiene. */
    public static Escena de(String verbo) {
        return POR_VERBO.get(verbo.toLowerCase(Locale.ROOT));
    }

    // Cada linea: verbo;imagen;complemento
    private static Map<String, Escena> cargar() {
        Map<String, Escena> escenas = new HashMap<>();
        if (Escenas.class.getResource(ARCHIVO) == null) {
            return escenas;
        }
        for (String[] fila : Archivos.leerTabla(ARCHIVO, 3, 3)) {
            String imagen = "/niveles/" + fila[1];
            if (Escenas.class.getResource(imagen) == null) {
                throw new IllegalStateException(ARCHIVO + ": image not found: src" + imagen);
            }
            escenas.put(fila[0].toLowerCase(Locale.ROOT), new Escena(imagen, fila[2]));
        }
        return escenas;
    }
}
