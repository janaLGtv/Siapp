package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import java.util.List;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import modelo.Cancion;
import modelo.Canciones;
import modelo.Dificultad;
import modelo.Letra;

/**
 * Pantalla Songs (Canciones.fxml): filas de tarjetas que se desplazan de lado,
 * una por seccion: Featured songs, Easy songs, Medium songs y Hard songs.
 */
public class CancionesController {

    @FXML private VBox secciones;

    @FXML
    private void initialize() {
        secciones.getChildren().clear();   // quita la vista previa de Scene Builder
        agregarSeccion("Featured songs", Canciones.destacadas());
        for (Dificultad dificultad : Dificultad.values()) {
            agregarSeccion(dificultad.nombre() + " songs", Canciones.de(dificultad));
        }
    }

    // Titulo de la seccion y debajo una fila de tarjetas con barra de desplazamiento horizontal.
    private void agregarSeccion(String nombre, List<Cancion> canciones) {
        if (canciones.isEmpty()) {
            return;
        }
        Label titulo = new Label(nombre.toUpperCase(Locale.ROOT));
        titulo.getStyleClass().add("seccion-canciones");

        HBox fila = new HBox(18);
        for (Cancion cancion : canciones) {
            fila.getChildren().add(TarjetaCancionController.crear(cancion, this::abrir));
        }
        ScrollPane desplazamiento = new ScrollPane(fila);
        desplazamiento.setFitToHeight(true);
        desplazamiento.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        desplazamiento.getStyleClass().add("fila-canciones");

        secciones.getChildren().addAll(titulo, desplazamiento);
    }

    // Si la cancion ya tiene su letra.lrc se abre el juego; si no, todavia no se puede jugar.
    private void abrir(Cancion cancion) {
        if (Letra.existe(cancion)) {
            CancionController.abrir(cancion);
        } else {
            Ui.info("Coming soon", "\"" + cancion.titulo() + "\" is coming soon."
                + "\n\nTo play it, add its lyrics in src/canciones/" + cancion.id() + "/letra.lrc");
        }
    }

    @FXML
    void volver() {
        App.mostrar(Pantalla.ACTIVIDADES);
    }
}
