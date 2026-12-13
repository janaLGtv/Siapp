package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import modelo.Dificultad;
import modelo.Nivel;
import modelo.Niveles;
import modelo.Practica;
import modelo.TiempoVerbal;

/**
 * Elegir el tiempo verbal (ElegirTiempo.fxml). Aparece despues de elegir la dificultad
 * y muestra solo los tiempos de esa dificultad (Easy, Medium o Hard).
 *
 * El FXML tiene 5 botones con el diseño de Scene Builder. Aqui solo se les cambia
 * el texto y lo que hacen, segun la dificultad elegida.
 */
public class ElegirTiempoController {

    @FXML private Label titulo;
    @FXML private VBox listaTiempos;

    @FXML
    private void initialize() {
        Dificultad dificultad = Practica.dificultad();
        titulo.setText(Practica.actividad() + " · " + dificultad.nombre() + " · Choose a verb tense");

        List<TiempoVerbal> tiempos = TiempoVerbal.de(dificultad);
        List<Node> botones = listaTiempos.getChildren();
        for (int i = 0; i < botones.size(); i++) {
            Button boton = (Button) botones.get(i);
            if (i < tiempos.size()) {
                TiempoVerbal tiempo = tiempos.get(i);
                boton.setText(tiempo.nombre());
                boton.setOnAction(evento -> elegir(tiempo));
            } else {
                Ui.visible(boton, false);   // sobra un boton: se oculta
            }
        }
    }

    private void elegir(TiempoVerbal tiempo) {
        Nivel nivel = Niveles.buscar(Practica.dificultad().idNivel());
        if (!tiempo.listo() || nivel == null) {
            Ui.info("Coming soon", tiempo.nombre() + " is coming soon. Try another verb tense!");
            return;
        }
        Practica.elegirTiempo(tiempo);
        Niveles.elegir(nivel);
        App.mostrar(Pantalla.NIVEL);
    }

    @FXML
    void volver() {
        App.mostrar(Pantalla.ELEGIR_NIVEL);
    }
}
