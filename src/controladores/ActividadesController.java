package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import modelo.Dificultad;
import modelo.Practica;
import servicios.Sesion;

/** Pantalla de actividades (Actividades.fxml): lo primero que se ve al entrar. */
public class ActividadesController {

    @FXML private Button botonSalir;

    @FXML
    private void initialize() {
        // Con sesion el boton cierra la sesion; como invitado solo vuelve al inicio.
        botonSalir.setText(Sesion.activa() ? "Log out" : "Back");
    }

    @FXML
    void abrirFlashcards() {
        elegirNivelPara(Practica.FLASHCARDS);
    }

    @FXML
    void abrirSentences() {
        elegirNivelPara(Practica.SENTENCES);
    }

    @FXML
    void abrirSongs() {
        App.mostrar(Pantalla.CANCIONES);
    }

    @FXML
    void abrirRanking() {
        App.mostrar(Pantalla.RANKING);
    }

    @FXML
    void abrirPreguntas() {
        elegirNivelPara(Practica.QUESTIONS);
    }

    @FXML
    void abrirFrases() {
        Practica.elegirActividad(Practica.PHRASES);
        Practica.elegirDificultad(Dificultad.EASY);
        App.mostrar(Pantalla.DIALOGOS);
    }

    private void elegirNivelPara(String actividad) {
        Practica.elegirActividad(actividad);
        App.mostrar(Pantalla.ELEGIR_NIVEL);
    }

    // Lo usan todos los botones que todavia no tienen pantalla.
    // Lee el texto del boton que se pulso, asi no hace falta un metodo por boton.
    @FXML
    void proximamente(ActionEvent evento) {
        String actividad = ((Button) evento.getSource()).getText();
        Ui.info("Coming soon", actividad + " is coming soon. For now, try FlashCards!");
    }

    @FXML
    void salir() {
        Sesion.cerrar();
        App.mostrar(Pantalla.MENU);
    }
}
