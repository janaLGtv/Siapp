package controladores;

import app.App;
import app.Pantalla;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import modelo.Dificultad;
import modelo.Practica;

/**
 * Elegir la dificultad antes de practicar. FlashCards y Sentences también eligen tiempo verbal.
 */
public class ElegirNivelController {

    @FXML private Label titulo;

    @FXML
    private void initialize() {
        titulo.setText(Practica.actividad() + " · Choose your level");
    }

    @FXML
    void facil() {
        elegir(Dificultad.EASY);
    }

    @FXML
    void medio() {
        elegir(Dificultad.MEDIUM);
    }

    @FXML
    void dificil() {
        elegir(Dificultad.HARD);
    }

    @FXML
    void volver() {
        App.mostrar(Pantalla.ACTIVIDADES);
    }

    private void elegir(Dificultad dificultad) {
        Practica.elegirDificultad(dificultad);
        App.mostrar(Practica.QUESTIONS.equals(Practica.actividad()) ? Pantalla.DIALOGOS : Pantalla.ELEGIR_TIEMPO);
    }
}
