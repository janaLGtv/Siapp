package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import modelo.Usuario;
import servicios.ProgresoUsuario;
import servicios.RepositorioUsuarios;
import servicios.Validaciones;

/** Registro de usuarios (Registro.fxml). */
public class RegistroController {

    @FXML private TextField campoUsuario;
    @FXML private TextField campoCorreo;
    @FXML private PasswordField campoContrasena;

    @FXML
    void registrar() {
        String nombre = campoUsuario.getText().strip();
        String correo = campoCorreo.getText().strip();
        String contrasena = campoContrasena.getText();

        // 1. Validar el formato de cada campo, en orden.
        if (!esValido(Validaciones.nombreUsuario(nombre), campoUsuario)
                || !esValido(Validaciones.correo(correo), campoCorreo)
                || !esValido(Validaciones.contrasena(contrasena), campoContrasena)) {
            return;
        }

        RepositorioUsuarios repositorio = RepositorioUsuarios.get();
        try {
            // 2. Revisar que no exista (busqueda O(1) en el HashMap).
            if (repositorio.existeNombre(nombre)) {
                esValido("That username is already taken. Try another one.", campoUsuario);
                return;
            }
            if (repositorio.existeCorreo(correo)) {
                esValido("That email already has an account. Log in instead.", campoCorreo);
                return;
            }

            // 3. Guardar el usuario y crear su carpeta personal de progreso.
            Usuario usuario = repositorio.registrar(nombre, correo, contrasena.toCharArray());
            ProgresoUsuario.cargar(usuario.nombre());
            Ui.info("Account created", "Welcome, " + usuario.nombre()
                + "! Your account was created. You can log in now.");
            App.mostrar(Pantalla.LOGIN);
        } catch (IOException error) {
            error.printStackTrace();
            Ui.error("Could not register",
                "The account could not be saved. Check the terminal for details.");
        } finally {
            campoContrasena.clear();
        }
    }

    @FXML
    void volverALogin() {
        App.mostrar(Pantalla.LOGIN);
    }

    // Si hay un error, lo muestra y deja el cursor en el campo. Devuelve true si no hay error.
    private boolean esValido(String error, TextField campo) {
        if (error == null) {
            return true;
        }
        Ui.aviso("Check your data", error);
        campo.selectAll();
        campo.requestFocus();
        return false;
    }
}
