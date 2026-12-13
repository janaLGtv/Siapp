package modelo;

import java.util.List;
import java.util.Locale;

/**
 * Lo que se le pregunta a la persona en una tarjeta (FlashCards o Sentences).
 *
 * enunciado:  el texto de arriba ("Look at the picture and write the verb in Past Simple."
 *             o "Write the whole sentence: She ___ video games every day.").
 * respuestas: la forma del verbo ("plays", "is playing"); la primera es la principal.
 *             La usa el microfono para saber si la persona la dijo.
 * aceptadas:  lo que se acepta al escribir. En FlashCards es la forma del verbo; en Sentences,
 *             la oracion completa (con y sin contracciones: "she is eating" / "she's eating").
 * paraDecir:  lo que se escucha con Listen y se dice con Speak ("played" o
 *             "She plays video games every day.").
 * regla:      la ayuda que aparece al pulsar Clue (como se forma el tiempo, sin ejemplos).
 * pedidoVoz:  lo que se pide en la pantalla de solo voz.
 */
public record Pregunta(String enunciado, List<String> respuestas, List<String> aceptadas,
                       String paraDecir, String regla, String pedidoVoz) {

    /** La respuesta principal, por ejemplo "is playing". */
    public String respuesta() {
        return respuestas.get(0);
    }

    /**
     * true si lo que escribio la persona es correcto. No importan las mayusculas,
     * los espacios de mas ni el punto final: "She eats lunch every day" = "she eats lunch every day.".
     */
    public boolean acepta(String escrito) {
        return aceptadas.contains(normalizar(escrito));
    }

    /** Minusculas, apostrofo normal ('), un solo espacio entre palabras y sin punto final. */
    public static String normalizar(String texto) {
        return texto.toLowerCase(Locale.ROOT).replace('’', '\'')
            .replaceAll("[.!]+$", "").strip().replaceAll("\\s+", " ");
    }
}
