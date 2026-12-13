package modelo;

import java.util.List;

/**
 * Un espacio en blanco de la letra: la palabra que el estudiante debe escribir.
 * En letra.lrc se marca con llaves: {was}  o con varias respuestas validas: {learned|learnt}
 *
 * numero:     orden del espacio en toda la cancion (0, 1, 2...).
 * linea:      en que linea de la letra esta.
 * respuestas: las formas aceptadas; la primera es la que se muestra.
 */
public record Hueco(int numero, int linea, List<String> respuestas) {

    public String respuesta() {
        return respuestas.get(0);
    }

    /** Compara sin importar mayusculas, espacios de mas ni el punto final. */
    public boolean acepta(String escrito) {
        String limpio = Pregunta.normalizar(escrito);
        return respuestas.stream().anyMatch(r -> Pregunta.normalizar(r).equals(limpio));
    }
}
