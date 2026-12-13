package modelo;

/**
 * Lo que el estudiante eligio antes de empezar a jugar:
 * la actividad (FlashCards, Sentences, Questions/Answers, Common phrases), la dificultad y el tiempo verbal.
 * Las pantallas siguientes lo leen de aqui.
 */
public final class Practica {

    public static final String FLASHCARDS = "FlashCards";
    public static final String SENTENCES = "Sentences";
    public static final String QUESTIONS = "Questions/Answers";
    public static final String PHRASES = "Common phrases";

    /** true en Questions/Answers y Common phrases (usan la pantalla Dialogos). */
    public static boolean esDialogo() {
        return QUESTIONS.equals(actividad) || PHRASES.equals(actividad);
    }

    private static String actividad = FLASHCARDS;
    private static Dificultad dificultad = Dificultad.EASY;
    private static TiempoVerbal tiempo = TiempoVerbal.PRESENT_SIMPLE;

    private Practica() {
    }

    public static String actividad() {
        return actividad;
    }

    public static void elegirActividad(String nuevaActividad) {
        actividad = nuevaActividad;
    }

    public static Dificultad dificultad() {
        return dificultad;
    }

    public static void elegirDificultad(Dificultad nuevaDificultad) {
        dificultad = nuevaDificultad;
    }

    public static TiempoVerbal tiempo() {
        return tiempo;
    }

    public static void elegirTiempo(TiempoVerbal nuevoTiempo) {
        tiempo = nuevoTiempo;
    }
}
