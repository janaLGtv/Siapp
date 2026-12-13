package modelo;

/**
 * La escena de Sentences para un verbo cuando el sujeto es plural (We / They).
 * Sale de niveles/beginner/oraciones.txt: la imagen de dosUser (dos personas)
 * y lo que va despues del verbo.
 *
 * Ejemplo: new Escena("/niveles/dosUser/play2.jpg", "video games")
 *          -> "They ___ video games every day."
 */
public record Escena(String imagen, String complemento) {
}
