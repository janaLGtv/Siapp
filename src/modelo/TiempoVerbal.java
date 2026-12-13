package modelo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Tiempos verbales, agrupados por dificultad.
 *
 * Cada tiempo tiene:
 *   - regla:         ayuda para FlashCards. Solo explica como se forma, sin ejemplos,
 *                    para no darle la respuesta a la persona.
 *   - reglaOraciones: ayuda para Sentences (ahi importa el sujeto: am/is/are, has/have).
 *   - marcador:      la expresion de tiempo con la que termina la oracion de Sentences
 *                    ("every day", "yesterday", ...).
 *   - listo:         si ya tiene ejercicios.
 */
public enum TiempoVerbal {
    // ---------- Easy ----------
    PRESENT_SIMPLE("Present Simple", Dificultad.EASY, true, "every day",
        "Use the base form of the verb.",
        "Use the base form. Add -s or -es with he, she or it."),
    PRESENT_CONTINUOUS("Present Continuous", Dificultad.EASY, true, "right now",
        "Use the verb + -ing.",
        "Use am/is/are + the verb + -ing."),
    PAST_SIMPLE("Past Simple", Dificultad.EASY, true, "yesterday",
        "Add -ed, or use the irregular past form."),
    FUTURE_SIMPLE("Future Simple", Dificultad.EASY, true, "tomorrow",
        "Use will + the base form of the verb."),
    FUTURE_GOING_TO("Future (Going to)", Dificultad.EASY, true, "next week",
        "Use going to + the base form of the verb.",
        "Use am/is/are + going to + the base form of the verb."),
    // ---------- Medium ----------
    PAST_CONTINUOUS("Past Continuous", Dificultad.MEDIUM, true, "last night",
        "Use was/were + the verb + -ing."),
    PRESENT_PERFECT("Present Perfect", Dificultad.MEDIUM, true, "many times",
        "Use have/has + the past participle."),
    PAST_PERFECT("Past Perfect", Dificultad.MEDIUM, true, "before dinner",
        "Use had + the past participle."),
    FUTURE_CONTINUOUS("Future Continuous", Dificultad.MEDIUM, true, "at this time tomorrow",
        "Use will be + the verb + -ing."),
    CONDITIONAL_SIMPLE("Conditional Simple", Dificultad.MEDIUM, true, "if it were possible",
        "Use would + the base form of the verb."),
    // ---------- Hard ----------
    PRESENT_PERFECT_CONTINUOUS("Present Perfect Continuous", Dificultad.HARD, true, "for two hours",
        "Use have/has + been + the verb + -ing."),
    PAST_PERFECT_CONTINUOUS("Past Perfect Continuous", Dificultad.HARD, true, "for an hour before dinner",
        "Use had + been + the verb + -ing."),
    FUTURE_PERFECT("Future Perfect", Dificultad.HARD, true, "by tomorrow",
        "Use will have + the past participle."),
    FUTURE_PERFECT_CONTINUOUS("Future Perfect Continuous", Dificultad.HARD, true, "for three hours by noon",
        "Use will have been + the verb + -ing."),
    CONDITIONAL_PERFECT("Conditional Perfect", Dificultad.HARD, true, "if it had been possible",
        "Use would have + the past participle.");

    private final String nombre;
    private final Dificultad dificultad;
    private final boolean listo;
    private final String marcador;
    private final String regla;
    private final String reglaOraciones;

    // Cuando la ayuda es la misma en FlashCards y en Sentences.
    TiempoVerbal(String nombre, Dificultad dificultad, boolean listo, String marcador, String regla) {
        this(nombre, dificultad, listo, marcador, regla, regla);
    }

    TiempoVerbal(String nombre, Dificultad dificultad, boolean listo, String marcador,
            String regla, String reglaOraciones) {
        this.nombre = nombre;
        this.dificultad = dificultad;
        this.listo = listo;
        this.marcador = marcador;
        this.regla = regla;
        this.reglaOraciones = reglaOraciones;
    }

    /** Lo que se muestra en pantalla, por ejemplo "Past Simple". */
    public String nombre() {
        return nombre;
    }

    public Dificultad dificultad() {
        return dificultad;
    }

    public boolean listo() {
        return listo;
    }

    public String marcador() {
        return marcador;
    }

    public String regla() {
        return regla;
    }

    public String reglaOraciones() {
        return reglaOraciones;
    }

    /** Los tiempos de una dificultad, en el orden en que estan escritos arriba. */
    public static List<TiempoVerbal> de(Dificultad dificultad) {
        return Arrays.stream(values()).filter(t -> t.dificultad == dificultad).toList();
    }

    // ================= FlashCards: solo la forma del verbo =================

    /**
     * Respuestas correctas en FlashCards (sin sujeto). La primera es la principal;
     * las demas tambien se aceptan. Ejemplo para "eat" en Present Perfect:
     * ["have eaten", "has eaten"].
     */
    public List<String> respuestas(Ejercicio ejercicio) {
        String verbo = ejercicio.verbo();
        return switch (this) {
            // Easy
            case PRESENT_SIMPLE -> List.of(verbo);
            case PRESENT_CONTINUOUS -> List.of(gerundio(ejercicio));
            case PAST_SIMPLE -> pasados(ejercicio);
            case FUTURE_SIMPLE -> List.of("will " + verbo);
            case FUTURE_GOING_TO -> List.of("going to " + verbo);
            // Medium
            case PAST_CONTINUOUS -> List.of("was " + gerundio(ejercicio), "were " + gerundio(ejercicio));
            case PRESENT_PERFECT -> conAuxiliar(participios(ejercicio), "have ", "has ");
            case PAST_PERFECT -> conAuxiliar(participios(ejercicio), "had ");
            case FUTURE_CONTINUOUS -> List.of("will be " + gerundio(ejercicio));
            case CONDITIONAL_SIMPLE -> List.of("would " + verbo);
            // Hard
            case PRESENT_PERFECT_CONTINUOUS ->
                List.of("have been " + gerundio(ejercicio), "has been " + gerundio(ejercicio));
            case PAST_PERFECT_CONTINUOUS -> List.of("had been " + gerundio(ejercicio));
            case FUTURE_PERFECT -> conAuxiliar(participios(ejercicio), "will have ");
            case FUTURE_PERFECT_CONTINUOUS -> List.of("will have been " + gerundio(ejercicio));
            case CONDITIONAL_PERFECT -> conAuxiliar(participios(ejercicio), "would have ");
        };
    }

    // ================= Sentences: el verbo conjugado con su sujeto =================

    /**
     * Respuestas correctas en Sentences: el verbo que va en el espacio en blanco,
     * de acuerdo con el sujeto. Ejemplo para "play" con She en Present Continuous: ["is playing"].
     */
    public List<String> conjugar(Ejercicio ejercicio, Sujeto sujeto) {
        String verbo = ejercicio.verbo();
        return switch (this) {
            // Easy
            case PRESENT_SIMPLE -> List.of(sujeto.terceraPersona() ? terceraPersona(verbo) : verbo);
            case PRESENT_CONTINUOUS -> List.of(sujeto.bePresente() + " " + gerundio(ejercicio));
            case PAST_SIMPLE -> pasados(ejercicio);
            case FUTURE_SIMPLE -> List.of("will " + verbo);
            case FUTURE_GOING_TO -> List.of(sujeto.bePresente() + " going to " + verbo);
            // Medium
            case PAST_CONTINUOUS -> List.of(sujeto.bePasado() + " " + gerundio(ejercicio));
            case PRESENT_PERFECT -> conAuxiliar(participios(ejercicio), sujeto.have() + " ");
            case PAST_PERFECT -> conAuxiliar(participios(ejercicio), "had ");
            case FUTURE_CONTINUOUS -> List.of("will be " + gerundio(ejercicio));
            case CONDITIONAL_SIMPLE -> List.of("would " + verbo);
            // Hard
            case PRESENT_PERFECT_CONTINUOUS -> List.of(sujeto.have() + " been " + gerundio(ejercicio));
            case PAST_PERFECT_CONTINUOUS -> List.of("had been " + gerundio(ejercicio));
            case FUTURE_PERFECT -> conAuxiliar(participios(ejercicio), "will have ");
            case FUTURE_PERFECT_CONTINUOUS -> List.of("will have been " + gerundio(ejercicio));
            case CONDITIONAL_PERFECT -> conAuxiliar(participios(ejercicio), "would have ");
        };
    }

    // ================= Ayudas =================

    // play -> plays, teach -> teaches, go -> goes, study -> studies
    private static String terceraPersona(String verbo) {
        if (verbo.matches(".*(s|x|z|ch|sh|o)")) {
            return verbo + "es";
        }
        if (verbo.matches(".*[^aeiou]y")) {
            return verbo.substring(0, verbo.length() - 1) + "ies";
        }
        return verbo + "s";
    }

    private static String gerundio(Ejercicio ejercicio) {
        return requerido(ejercicio.gerundio(), "-ing", ejercicio.verbo());
    }

    // "learned/learnt" -> ["learned", "learnt"]
    private static List<String> pasados(Ejercicio ejercicio) {
        return List.of(requerido(ejercicio.pasado(), "past", ejercicio.verbo()).split("/"));
    }

    private static List<String> participios(Ejercicio ejercicio) {
        return List.of(requerido(ejercicio.participio(), "past participle", ejercicio.verbo()).split("/"));
    }

    // Une cada auxiliar con cada forma: ("have ", "has ") + [eaten] -> [have eaten, has eaten]
    private static List<String> conAuxiliar(List<String> formas, String... auxiliares) {
        List<String> resultado = new ArrayList<>();
        for (String auxiliar : auxiliares) {
            for (String forma : formas) {
                resultado.add(auxiliar + forma);
            }
        }
        return resultado;
    }

    private static String requerido(String forma, String cual, String verbo) {
        if (forma == null || forma.isBlank()) {
            throw new IllegalStateException("verbos.txt: missing the " + cual + " form of \""
                + verbo + "\"");
        }
        return forma.strip().toLowerCase(Locale.ROOT);
    }
}
