package controladores;

import app.App;
import app.Ui;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Locale;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import modelo.Cancion;

/**
 * Una tarjeta de cancion (TarjetaCancion.fxml): portada, etiqueta de dificultad,
 * titulo, artista y tiempo verbal. El diseño se cambia en Scene Builder y vale para todas.
 */
public class TarjetaCancionController {

    @FXML private VBox tarjeta;
    @FXML private ImageView portada;
    @FXML private StackPane sinPortada;
    @FXML private Label etiquetaDificultad;
    @FXML private Label titulo;
    @FXML private Label artista;
    @FXML private Label detalle;

    /** Crea la tarjeta de una cancion. 'alElegir' se ejecuta cuando la persona hace clic. */
    public static Node crear(Cancion cancion, Consumer<Cancion> alElegir) {
        try {
            FXMLLoader cargador = new FXMLLoader(App.class.getResource("/vistas/TarjetaCancion.fxml"));
            Node nodo = cargador.load();
            TarjetaCancionController controlador = cargador.getController();
            controlador.mostrar(cancion, alElegir);
            return nodo;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private void mostrar(Cancion cancion, Consumer<Cancion> alElegir) {
        String dificultad = cancion.dificultad().name().toLowerCase(Locale.ROOT);   // "easy"
        titulo.setText(cancion.titulo());
        artista.setText(cancion.artista());
        detalle.setText("Practice: " + cancion.tiempo().nombre());
        etiquetaDificultad.setText(cancion.dificultad().nombre());
        etiquetaDificultad.getStyleClass().add("dificultad-" + dificultad);

        URL imagen = App.class.getResource(cancion.portada());
        if (imagen != null) {
            portada.setImage(new Image(imagen.toExternalForm()));
            Ui.visible(sinPortada, false);
        } else {
            // Sin portada: fondo de color segun la dificultad, con una nota musical.
            Ui.visible(portada, false);
            sinPortada.getStyleClass().add("portada-" + dificultad);
        }
        tarjeta.setOnMouseClicked(evento -> alElegir.accept(cancion));
    }
}
