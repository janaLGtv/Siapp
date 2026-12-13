package modelo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Arma la pregunta de cada tarjeta segun lo que eligio la persona (Practica):
 *
 *   FlashCards -> solo la forma del verbo:       "eat" en Past Simple -> ate
 *   Sentences  -> se escribe la oracion completa, con un sujeto distinto en cada tarjeta:
 *                 "She ___ lunch yesterday."           -> She ate lunch yesterday.        (imagen de beginner)
 *                 "They ___ fruit and cake right now." -> They are eating fruit and cake right now.
 *                 Con We / They se usa la imagen de dos personas (dosUser) y su complemento.
 */
public final class Preguntas {

    // Contracciones que tambien se aceptan al escribir la oracion: "she is" -> "she's".
    private static final Map<String, String> CONTRACCIONES = Map.of(
        "am", "'m", "are", "'re", "is", "'s", "has", "'s",
        "have", "'ve", "will", "'ll", "would", "'d", "had", "'d");

    private Preguntas() {
    }

    /** La pregunta de la tarjeta numero 'indice' (0, 1, 2...) para ese verbo. */
    public static Pregunta crear(Ejercicio ejercicio, int indice) {
        TiempoVerbal tiempo = Practica.tiempo();
        if (Practica.SENTENCES.equals(Practica.actividad())) {
            return oracion(ejercicio, indice, tiempo);
        }
        List<String> respuestas = tiempo.respuestas(ejercicio);
        return new Pregunta(
            "Look at the picture and write the verb in " + tiempo.nombre() + ".",
            respuestas,
            respuestas,
            respuestas.get(0),
            tiempo.regla(),
            "Tap the microphone and say the verb in " + tiempo.nombre() + ".");
    }

    private static Pregunta oracion(Ejercicio ejercicio, int indice, TiempoVerbal tiempo) {
        Sujeto sujeto = sujeto(indice, tiempo);
        Escena escena = escena(ejercicio, indice);
        String complemento = escena != null ? escena.complemento() : ejercicio.complemento();
        List<String> respuestas = tiempo.conjugar(ejercicio, sujeto);
        // Lo que va despues del verbo: "video games" + "every day"
        String resto = (complemento + " " + tiempo.marcador()).strip();
        String conEspacio = sujeto.texto() + " ___ " + resto + ".";

        // Oraciones completas que se aceptan al escribir (una por cada forma correcta del verbo).
        List<String> aceptadas = new ArrayList<>();
        for (String respuesta : respuestas) {
            String completa = Pregunta.normalizar(sujeto.texto() + " " + respuesta + " " + resto);
            aceptadas.add(completa);
            aceptadas.add(contraer(completa));
        }
        return new Pregunta(
            "Write the whole sentence: " + conEspacio,
            respuestas,
            aceptadas,
            sujeto.texto() + " " + respuestas.get(0) + " " + resto + ".",
            tiempo.reglaOraciones(),
            "Tap the microphone and say: " + conEspacio);
    }

    // El sujeto va rotando (I, She, They, He, We, You). Se corre segun el tiempo verbal
    // para que en cada tiempo les toque We / They a verbos distintos.
    private static Sujeto sujeto(int indice, TiempoVerbal tiempo) {
        return Sujeto.paraPregunta(indice + tiempo.ordinal());
    }

    /**
     * La escena de dos personas (dosUser) si en esta tarjeta de Sentences el sujeto es We / They;
     * null si el sujeto es singular (I, You, He, She) o el verbo no tiene escena.
     */
    public static Escena escena(Ejercicio ejercicio, int indice) {
        boolean plural = sujeto(indice, Practica.tiempo()).plural();
        return plural ? Escenas.de(ejercicio.verbo()) : null;
    }

    // "she is eating lunch" -> "she's eating lunch". Si no hay auxiliar que contraer, la deja igual.
    private static String contraer(String oracion) {
        String[] palabras = oracion.split(" ", 3);
        if (palabras.length == 3 && CONTRACCIONES.containsKey(palabras[1])) {
            return palabras[0] + CONTRACCIONES.get(palabras[1]) + " " + palabras[2];
        }
        return oracion;
    }
}
