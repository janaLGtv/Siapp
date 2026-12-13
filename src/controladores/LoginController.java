package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import modelo.Usuario;
import servicios.RepositorioUsuarios;
import servicios.Sesion;

/** Inicio de sesion (Login.fxml). */
public class LoginController {

    // Despues de 5 intentos fallidos se bloquea el login 30 segundos.
    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS = 30_000;

    private static int intentosFallidos;
    private static long bloqueadoHasta;

    @FXML private TextField campoUsuario;
    @FXML private PasswordField campoContrasena;

    @FXML
    void iniciarSesion() {
        long ahora = System.currentTimeMillis();
        if (ahora < bloqueadoHasta) {
            long segundos = (bloqueadoHasta - ahora + 999) / 1000;
            Ui.aviso("Too many attempts", "Please wait " + segundos
                + " seconds before trying again.");
            return;
        }

        String usuarioOCorreo = campoUsuario.getText().strip();
        String contrasena = campoContrasena.getText();
        if (usuarioOCorreo.isEmpty()) {
            pedirDato(campoUsuario, "Write your username or email.");
            return;
        }
        if (contrasena.isEmpty()) {
            pedirDato(campoContrasena, "Write your password.");
            return;
        }

        try {
            Usuario usuario = RepositorioUsuarios.get()
                .autenticar(usuarioOCorreo, contrasena.toCharArray());
            campoContrasena.clear();
            if (usuario == null) {
                registrarFallo();
                return;
            }
            intentosFallidos = 0;
            Sesion.iniciar(usuario);   // carga su archivo personal de progreso
            App.mostrar(Pantalla.ACTIVIDADES);
        } catch (IOException error) {
            error.printStackTrace();
            Ui.error("Could not log in",
                "The user data could not be read. Check the terminal for details.");
        }
    }

    private void registrarFallo() {
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            intentosFallidos = 0;
            bloqueadoHasta = System.currentTimeMillis() + BLOQUEO_MS;
            Ui.aviso("Too many attempts",
                "Login is blocked for " + BLOQUEO_MS / 1000 + " seconds.");
        } else {
            // No se dice cual de los dos esta mal, por seguridad.
            Ui.aviso("Could not log in", "Incorrect username or password.");
        }
        campoContrasena.requestFocus();
    }

    private void pedirDato(TextField campo, String texto) {
        Ui.aviso("Check your data", texto);
        campo.requestFocus();
    }

    @FXML
    void irARecuperar() {
        // Pendiente: recuperar contraseña.
    }

    @FXML
    void irARegistro() {
        App.mostrar(Pantalla.REGISTRO);
    }

    @FXML
    void volverAlMenu() {
        App.mostrar(Pantalla.MENU);
    }
}
