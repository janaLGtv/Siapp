package app;

import java.util.Optional;
import javafx.animation.ScaleTransition;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.util.Duration;

/**
 * Herramientas de interfaz que usan varias pantallas.
 * Antes cada controlador tenia su propia copia de "mostrarAlerta";
 * ahora todos llaman a estos metodos.
 */
public final class Ui {

    private Ui() {
    }

    // ---------- Alertas ----------

    public static void aviso(String titulo, String texto) {
        mostrar(Alert.AlertType.WARNING, titulo, texto);
    }

    public static void error(String titulo, String texto) {
        mostrar(Alert.AlertType.ERROR, titulo, texto);
    }

    public static void info(String titulo, String texto) {
        mostrar(Alert.AlertType.INFORMATION, titulo, texto);
    }

    /**
     * Pregunta si/no. Devuelve true solo si la persona pulsa el boton de aceptar.
     * El boton de cancelar queda por defecto, para evitar aceptar con Enter por accidente.
     */
    public static boolean confirmar(String titulo, String texto, String aceptar, String cancelar) {
        ButtonType si = new ButtonType(aceptar, ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType(cancelar, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = crear(Alert.AlertType.WARNING, titulo, texto, no, si);
        ((Button) alerta.getDialogPane().lookupButton(si)).setDefaultButton(false);
        ((Button) alerta.getDialogPane().lookupButton(no)).setDefaultButton(true);
        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == si;
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String texto) {
        crear(tipo, titulo, texto).showAndWait();
    }

    private static Alert crear(Alert.AlertType tipo, String titulo, String texto,
            ButtonType... botones) {
        Alert alerta = new Alert(tipo, texto, botones);
        if (App.ventana() != null) {
            alerta.initOwner(App.ventana());   // la alerta sale centrada sobre la app
        }
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        return alerta;
    }

    // ---------- Ayudas para nodos ----------

    /** Muestra u oculta un nodo y hace que deje (o no) espacio en la pantalla. */
    public static void visible(Node nodo, boolean mostrar) {
        nodo.setVisible(mostrar);
        nodo.setManaged(mostrar);
    }

    /** Pequeño "rebote" para llamar la atencion sobre un boton. */
    public static void animar(Node nodo) {
        ScaleTransition pulso = new ScaleTransition(Duration.millis(150), nodo);
        pulso.setToX(1.08);
        pulso.setToY(1.08);
        pulso.setAutoReverse(true);
        pulso.setCycleCount(2);
        pulso.play();
    }
}
