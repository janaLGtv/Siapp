package modelo;

/** Una fila del ranking local. Usuarios con los mismos XP comparten posicion. */
public record EntradaRanking(int posicion, String usuario, int xpTotal, int partidas) {
}
