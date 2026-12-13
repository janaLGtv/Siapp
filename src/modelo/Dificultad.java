package modelo;

/**
 * Las tres dificultades. Cada una apunta a la carpeta de su nivel en src/niveles/
 * (por ejemplo, EASY usa src/niveles/beginner/).
 */
public enum Dificultad {
    EASY("Easy", "beginner"),
    // Medium y Hard usan los mismos 15 verbos que Easy (con otros tiempos verbales).
    // Para darles verbos propios, crea src/niveles/intermediate/ o src/niveles/advanced/
    // y cambia aqui "beginner" por el nombre de esa carpeta.
    MEDIUM("Medium", "beginner"),
    HARD("Hard", "beginner");

    private final String nombre;
    private final String idNivel;

    Dificultad(String nombre, String idNivel) {
        this.nombre = nombre;
        this.idNivel = idNivel;
    }

    /** Lo que se muestra en pantalla: "Easy", "Medium" o "Hard". */
    public String nombre() {
        return nombre;
    }

    /** Id del nivel en Niveles.java y nombre de su carpeta en src/niveles/. */
    public String idNivel() {
        return idNivel;
    }
}
