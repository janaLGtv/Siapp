package modelo;

/**
 * Una tarjeta: el verbo en ingles, su traduccion, su imagen y sus otras formas.
 *
 * pasado:     forma de Past Simple ("played", "ate"). Si acepta dos, van con "/": "learned/learnt".
 * gerundio:   forma -ing ("playing", "running").
 * participio:  participio pasado ("played", "eaten"), para los tiempos perfectos.
 * complemento: lo que va despues del verbo en Sentences ("video games" -> "She plays video games").
 *
 * Ejemplo: new Ejercicio("eat", "comer", "/niveles/beginner/eat.png", "ate", "eating", "eaten", "lunch")
 */
public record Ejercicio(String verbo, String traduccion, String imagen,
                        String pasado, String gerundio, String participio, String complemento) {
}
