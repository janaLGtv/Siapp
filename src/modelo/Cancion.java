package modelo;

/**
 * Una cancion del catalogo de Songs.
 *
 * id:         nombre de su carpeta en src/canciones/ (ahi van portada.png y, despues, el audio y la letra).
 * dificultad: Easy, Medium o Hard (la etiqueta de color de la tarjeta).
 * tiempo:     el tiempo verbal que practica la cancion.
 * destacada:  true si aparece en "Featured songs".
 */
public record Cancion(String id, String titulo, String artista, Dificultad dificultad,
                      TiempoVerbal tiempo, boolean destacada) {

    /**
     * Ruta de la imagen de portada: portada.png, portada.jpg o portada.jpeg (la primera que exista).
     * Si no hay ninguna, la tarjeta muestra un fondo de color.
     */
    public String portada() {
        for (String extension : new String[] {"png", "jpg", "jpeg"}) {
            String ruta = "/canciones/" + id + "/portada." + extension;
            if (Cancion.class.getResource(ruta) != null) {
                return ruta;
            }
        }
        return "/canciones/" + id + "/portada.png";
    }
}
