package app;

import java.io.IOException;
import java.net.URL;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import voz.Pronunciador;
import voz.ReconocedorVoz;

/** Punto de entrada. Abre la ventana y cambia de pantalla cuando un controlador lo pide. */
public class App extends Application {

    private static Stage ventanaPrincipal;
    private static AutoCloseable controladorActivo;

    @Override
    public void start(Stage ventana) {
        ventanaPrincipal = ventana;
        ventana.setTitle("SiaPP - Learn English");
        ventana.setResizable(false);
        // Al cerrar la ventana se corta cualquier audio o grabacion en curso.
        ventana.setOnCloseRequest(evento -> {
            cerrarControlador();
            Pronunciador.detener();
            ReconocedorVoz.detener();
        });
        mostrar(Pantalla.MENU);
        ventana.show();
    }

    /** La ventana de la app (la usa Ui para centrar las alertas). */
    public static Stage ventana() {
        return ventanaPrincipal;
    }

    /** Cambia a otra pantalla. Ejemplo: App.mostrar(Pantalla.LOGIN) */
    public static void mostrar(Pantalla pantalla) {
        try {
            URL recurso = App.class.getResource(pantalla.ruta());
            if (recurso == null) {
                throw new IOException("Screen not found: " + pantalla.ruta());
            }
            FXMLLoader cargador = new FXMLLoader(recurso);
            Parent contenido = cargador.load();
            cerrarControlador();
            Object controlador = cargador.getController();
            controladorActivo = controlador instanceof AutoCloseable cerrable ? cerrable : null;
            ventanaPrincipal.setScene(new Scene(contenido));
            ventanaPrincipal.sizeToScene();
            ventanaPrincipal.centerOnScreen();
        } catch (IOException error) {
            error.printStackTrace();
            Ui.error("Could not open the screen",
                "Could not open " + pantalla.ruta() + ". Check the terminal for details.");
        }
    }

    private static void cerrarControlador() {
        if (controladorActivo != null) {
            try {
                controladorActivo.close();
            } catch (Exception error) {
                error.printStackTrace();
            }
            controladorActivo = null;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
