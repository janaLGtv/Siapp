package modelo;

import java.util.List;

/**
 * Un nivel del juego.
 * id: nombre corto que se usa en carpetas y archivos ("beginner").
 * nombre: lo que se muestra en pantalla ("Easy").
 */
public record Nivel(String id, String nombre, List<Ejercicio> ejercicios) {
}
