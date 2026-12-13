package app;

/**
 * Todas las pantallas de la app (archivos de la carpeta vistas).
 * Usar estas constantes en vez de escribir "Menu.fxml" a mano evita errores de tipeo:
 * si te equivocas, Java avisa al compilar.
 */
public enum Pantalla {
    MENU("Menu.fxml"),               // Login / Register / Guest
    LOGIN("Login.fxml"),
    REGISTRO("Registro.fxml"),
    ACTIVIDADES("Actividades.fxml"), // FlashCards, Sentences, ...
    RANKING("Ranking.fxml"),         // Clasificacion local por XP acumulada
    ELEGIR_NIVEL("ElegirNivel.fxml"),// Easy / Medium / Hard
    ELEGIR_TIEMPO("ElegirTiempo.fxml"),// los 5 tiempos de esa dificultad
    NIVEL("Nivel.fxml"),
    CANCIONES("Canciones.fxml"),     // Songs: tarjetas de canciones
    CANCION("Cancion.fxml"),         // el juego de una cancion (letra con espacios)
    MICROFONO("Microfono.fxml"),
    DIALOGOS("Dialogos.fxml");       // Questions/Answers y Common phrases (la misma pantalla)

    private final String archivo;

    Pantalla(String archivo) {
        this.archivo = archivo;
    }

    String ruta() {
        return "/vistas/" + archivo;
    }
}
