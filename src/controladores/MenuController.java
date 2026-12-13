package controladores;

import app.App;
import app.Pantalla;
import javafx.fxml.FXML;
import servicios.Sesion;

/** Menu principal (Menu.fxml). */
public class MenuController {

    @FXML
    void irALogin() {
        App.mostrar(Pantalla.LOGIN);
    }

    @FXML
    void irARegistro() {
        App.mostrar(Pantalla.REGISTRO);
    }

    @FXML
    void entrarComoInvitado() {
        Sesion.cerrar();   // por si quedo una sesion abierta
        App.mostrar(Pantalla.ACTIVIDADES);
    }
}
