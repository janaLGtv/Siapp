package controladores;

import app.App;
import app.Pantalla;
import java.io.IOException;
import java.util.List;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import modelo.EntradaRanking;
import servicios.RankingUsuarios;
import servicios.Sesion;

/** Ranking local: consulta el progreso existente cada vez que se abre o actualiza. */
public class RankingController {

    private static final PseudoClass USUARIO_ACTUAL = PseudoClass.getPseudoClass("usuario-actual");

    @FXML private TableView<EntradaRanking> tablaRanking;
    @FXML private TableColumn<EntradaRanking, Number> columnaPosicion;
    @FXML private TableColumn<EntradaRanking, String> columnaUsuario;
    @FXML private TableColumn<EntradaRanking, Number> columnaXp;
    @FXML private TableColumn<EntradaRanking, Number> columnaPartidas;
    @FXML private Label resumenPersonal;
    @FXML private Label cantidadJugadores;
    @FXML private Label mensajeEstado;

    @FXML
    private void initialize() {
        columnaPosicion.setCellValueFactory(celda ->
            new ReadOnlyIntegerWrapper(celda.getValue().posicion()));
        columnaUsuario.setCellValueFactory(celda ->
            new ReadOnlyStringWrapper(celda.getValue().usuario()));
        columnaXp.setCellValueFactory(celda ->
            new ReadOnlyIntegerWrapper(celda.getValue().xpTotal()));
        columnaPartidas.setCellValueFactory(celda ->
            new ReadOnlyIntegerWrapper(celda.getValue().partidas()));
        tablaRanking.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaRanking.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(EntradaRanking entrada, boolean vacia) {
                super.updateItem(entrada, vacia);
                pseudoClassStateChanged(USUARIO_ACTUAL, !vacia && entrada != null
                    && esUsuarioActual(entrada));
            }
        });
        actualizar();
    }

    @FXML
    void actualizar() {
        mensajeEstado.getStyleClass().remove("mensaje-error");
        try {
            List<EntradaRanking> entradas = RankingUsuarios.cargar();
            tablaRanking.getItems().setAll(entradas);
            tablaRanking.setPlaceholder(new Label("No registered players yet."));
            cantidadJugadores.setText(entradas.size() + (entradas.size() == 1 ? " player" : " players"));
            resumenPersonal.setText("Log in to appear in the ranking. Guest progress is not saved.");
            if (Sesion.activa()) {
                resumenPersonal.setText("Complete activities to earn XP and join the ranking.");
                entradas.stream().filter(this::esUsuarioActual).findFirst().ifPresent(entrada -> {
                    resumenPersonal.setText("Your position: #" + entrada.posicion()
                        + "  ·  " + entrada.xpTotal() + " XP  ·  " + entrada.partidas() + " games");
                    tablaRanking.scrollTo(entrada);
                });
            }
            mensajeEstado.setText("Complete activities while logged in to earn XP and climb the ranking.");
        } catch (IOException error) {
            tablaRanking.getItems().clear();
            tablaRanking.setPlaceholder(new Label("Ranking unavailable"));
            cantidadJugadores.setText("Players unavailable");
            resumenPersonal.setText("Your ranking could not be loaded.");
            mensajeEstado.getStyleClass().add("mensaje-error");
            mensajeEstado.setText("Could not read the saved progress. Press Refresh to try again.");
            error.printStackTrace();
        }
    }

    private boolean esUsuarioActual(EntradaRanking entrada) {
        return Sesion.activa() && Sesion.usuario().nombre().equalsIgnoreCase(entrada.usuario());
    }

    @FXML
    void volver() {
        App.mostrar(Pantalla.ACTIVIDADES);
    }
}
