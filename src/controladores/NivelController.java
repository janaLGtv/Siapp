package controladores;

import app.App;
import app.Archivos;
import app.Pantalla;
import app.Ui;
import java.io.IOException;
import java.util.Locale;
import java.util.Properties;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import modelo.Practica;
import modelo.Puntaje;
import modelo.TiempoVerbal;
import servicios.ProgresoUsuario;
import servicios.Sesion;
import voz.Pronunciador;

/**
 * Pantalla del nivel (Nivel.fxml), para invitados y usuarios. Cada pregunta tiene dos fases:
 *   1. Escribir el verbo que muestra la imagen.
 *   2. Decirlo en voz alta por el microfono.
 *
 * Diferencias segun quien juega:
 *   - Invitado: Skip y Listen se habilitan despues de 3 fallos. No se guarda nada.
 *   - Usuario:  Skip libre (los saltados no cuentan en su nota), Pause/Return y se guarda la partida.
 */
public class NivelController extends EjercicioBase {

    private static final int INTENTOS_PARA_AYUDA = 3;   // fallos para habilitar Skip y Listen

    // Fase 1: escribir
    @FXML private Label instruccion;
    @FXML private Label nota;
    @FXML private VBox panelEscribir;
    @FXML private TextField textoValidar;
    @FXML private Button Comprobar;
    @FXML private Button Pista;
    @FXML private Button Escuchar;
    // Fase 2: hablar
    @FXML private VBox panelHablar;
    @FXML private Label palabraHablar;
    @FXML private Button Hablar;
    @FXML private Button EscucharHablar;
    // Avanzar
    @FXML private Button Saltar;
    @FXML private Button Siguiente;
    // Solo usuarios
    @FXML private HBox filaPausa;
    @FXML private Button Pausar;
    @FXML private Button Regresar;

    // true si hay un usuario con sesion iniciada (se decide al abrir la pantalla).
    private final boolean modoUsuario = Sesion.activa();

    private int intentosEscribir;
    private int intentosHablar;
    private boolean faseHablar;    // true = se muestra la parte del microfono
    private boolean pronunciada;   // ya dijo bien el verbo

    @Override
    protected void alIniciar() {
        palabraHablar.setWrapText(true);   // las oraciones de Sentences ocupan varias lineas
        if (esSentences()) {
            palabraHablar.setStyle("-fx-font-size: 22px;");   // mas chica para que entre la oracion
            textoValidar.setPromptText("Write the whole sentence");
        }
        Ui.visible(filaPausa, modoUsuario);
        if (!modoUsuario) {
            return;
        }
        tituloNivel.setText(titulo() + " · " + Sesion.usuario().nombre());
        if (Sesion.progreso().tienePausa(clave())) {
            Regresar.setDisable(false);
            Ui.animar(Regresar);
            mostrarMensaje("You have a paused game. Press Return to continue where you left off.",
                "mensaje-pista");
        }
    }

    @Override
    protected void prepararPregunta() {
        intentosEscribir = 0;
        intentosHablar = 0;
        pronunciada = false;
        textoValidar.clear();
        mostrarFase(false);
        Siguiente.setDisable(true);
        Siguiente.setText(esUltimaPregunta() ? "See results" : "Next");
        Platform.runLater(textoValidar::requestFocus);
    }

    // ================= Fase 1: escribir el verbo =================

    @FXML
    void comprobarRespuesta() {
        if (faseHablar || terminado) {
            return;
        }
        String respuesta = textoValidar.getText().strip();
        if (respuesta.isEmpty()) {
            mostrarMensaje(esSentences() ? "Write the sentence before checking."
                : "Write the verb before checking.", "mensaje-error");
            textoValidar.requestFocus();
            return;
        }

        intentosEscribir++;
        if (!pregunta().acepta(respuesta)) {
            puntaje.fallo();
            if (intentosEscribir >= INTENTOS_PARA_AYUDA) {
                habilitarConAnimacion(Saltar, Escuchar);
                mostrarMensaje("Not yet. Press Listen to hear the word, keep trying or press Skip.",
                    "mensaje-error");
            } else if (modoUsuario) {
                mostrarMensaje("Not yet. Look at the picture and try again.", "mensaje-error");
            } else {
                int faltan = INTENTOS_PARA_AYUDA - intentosEscribir;
                mostrarMensaje("Not yet. Look at the picture and try again. (" + faltan
                    + (faltan == 1 ? " more try" : " more tries") + " before you can skip)",
                    "mensaje-error");
            }
            textoValidar.selectAll();
            textoValidar.requestFocus();
            return;
        }

        puntaje.acierto(intentosEscribir);
        actualizarPuntos();
        actualizarProgreso(0.5);
        mostrarFase(true);
        mostrarMensaje("Correct! Now press Speak and say it.", "mensaje-correcto");
    }

    @FXML
    void mostrarPista() {
        if (faseHablar || terminado) {
            return;
        }
        String verbo = verboActual();
        mostrarMensaje("The verb starts with \"" + verbo.substring(0, 1).toUpperCase(Locale.ROOT)
            + "\" and has " + verbo.length() + " letters. " + pregunta().regla(), "mensaje-pista");
        textoValidar.requestFocus();
    }

    // Lo usan los dos botones Listen (el de escribir y el de hablar).
    @FXML
    void escucharPalabra() {
        if (grabando || terminado) {
            return;
        }
        if (!Pronunciador.decir(pregunta().paraDecir())) {
            mostrarMensaje("The word could not be played (it only works on Windows).",
                "mensaje-error");
        }
    }

    // ================= Fase 2: decir el verbo =================

    @FXML
    void hablarMicrofono() {
        if (!faseHablar || pronunciada || grabando || terminado) {
            return;
        }
        ponerModoGrabando(true);
        mostrarMensaje("Say it now...", "mensaje-pista");
        grabar(this::terminarGrabacion);
    }

    private void terminarGrabacion(String oido, String error) {
        ponerModoGrabando(false);
        if (error == null && dijoLaRespuesta(oido)) {
            pronunciada = true;
            puntaje.pronunciada(Puntaje.XP_PRONUNCIACION);
            actualizarPuntos();
            actualizarProgreso(1);
            mostrarMensaje("Great pronunciation! +" + Puntaje.XP_PRONUNCIACION + " XP",
                "mensaje-correcto");
            Hablar.setDisable(true);
            Saltar.setDisable(true);
            Siguiente.setDisable(false);
            Siguiente.requestFocus();
            return;
        }

        intentosHablar++;
        String texto = error != null ? error
            : oido.isBlank() ? "I didn't hear anything. Press Speak and try again."
            : "I heard \"" + oido + "\". Press Listen and try again.";
        if (!modoUsuario && intentosHablar >= INTENTOS_PARA_AYUDA) {
            habilitarConAnimacion(Saltar);
            texto += " You can also press Skip.";
        }
        mostrarMensaje(texto, "mensaje-error");
        Hablar.requestFocus();
    }

    // ================= Avanzar =================

    // Next: solo despues de escribir y decir bien el verbo.
    @FXML
    void sigBTN() {
        if (pronunciada && !terminado) {
            avanzar();
        }
    }

    // Skip: el usuario puede saltar siempre; el invitado, despues de 3 fallos.
    @FXML
    void saltarPregunta() {
        if (terminado || grabando || pronunciada) {
            return;
        }
        boolean puedeSaltar = modoUsuario
            || (!faseHablar && intentosEscribir >= INTENTOS_PARA_AYUDA)
            || (faseHablar && intentosHablar >= INTENTOS_PARA_AYUDA);
        if (!puedeSaltar) {
            return;
        }
        if (!faseHablar) {
            puntaje.salto();   // no escribio el verbo: cuenta como saltado
        }
        avanzar();
    }

    // ================= Resultados =================

    // El usuario se califica solo sobre los verbos que respondio.
    @Override
    protected int verbosCalificados() {
        return modoUsuario ? ejercicios.size() - puntaje.saltadas() : ejercicios.size();
    }

    // Si hay sesion, guarda la partida en el archivo personal del usuario.
    @Override
    protected void alTerminar(int porcentaje) {
        if (!modoUsuario) {
            return;   // invitado: no se guarda nada
        }
        ProgresoUsuario progresoUsuario = Sesion.progreso();
        try {
            progresoUsuario.borrarPausa(clave());   // la partida ya termino
            Regresar.setDisable(true);
            progresoUsuario.registrarPartida(clave(), puntaje, ejercicios.size());
            int respondidos = verbosCalificados();
            resumen.setText(Sesion.usuario().nombre() + ", your grade is " + porcentaje
                + "/100 over the " + respondidos + (respondidos == 1 ? " verb" : " verbs")
                + " you answered. Progress saved · Total XP: " + progresoUsuario.xpTotal()
                + " · Best: " + progresoUsuario.mejorXp(clave()) + " XP");
        } catch (IOException error) {
            error.printStackTrace();
            resumen.setText("You finished the level, but your progress could not be saved.");
        }
    }

    @FXML
    void continuarConMicrofono() {
        detenerAudio();
        App.mostrar(Pantalla.MICROFONO);
    }

    // ================= Pause y Return (solo usuarios) =================

    @Override
    protected boolean puedePausar() {
        return modoUsuario && !terminado;
    }

    // Pause: guarda en que verbo va y sus puntos, y vuelve a la pantalla de actividades.
    @FXML
    void pausarPartida() {
        if (!puedePausar() || grabando) {
            return;
        }
        // Si ya escribio bien el verbo actual, sus XP ya se sumaron: se retoma en el siguiente.
        int siguiente = faseHablar ? ejercicioActual + 1 : ejercicioActual;
        Properties estado = puntaje.aPropiedades();
        estado.setProperty("ejercicio", String.valueOf(siguiente));
        try {
            Sesion.progreso().guardarPausa(clave(), estado);
        } catch (IOException error) {
            error.printStackTrace();
            mostrarMensaje("The game could not be saved.", "mensaje-error");
            return;
        }
        Ui.info("Game paused", "Your game was saved at question "
            + Math.min(siguiente + 1, ejercicios.size()) + " of " + ejercicios.size()
            + ". Open FlashCards › " + Practica.dificultad().nombre() + " › " + tiempo().nombre()
            + " and press Return to continue.");
        salir();
    }

    // Return: retoma la partida guardada con Pause.
    @FXML
    void retomarPartida() {
        if (!modoUsuario || grabando) {
            return;
        }
        Properties estado;
        try {
            estado = Sesion.progreso().leerPausa(clave());
        } catch (IOException error) {
            error.printStackTrace();
            mostrarMensaje("The saved game could not be read.", "mensaje-error");
            return;
        }
        Regresar.setDisable(true);
        if (estado == null) {
            mostrarMensaje("You don't have a paused game.", "mensaje-error");
            return;
        }
        reiniciarNivel();
        puntaje.cargar(estado);
        int guardado = Archivos.entero(estado, "ejercicio");
        if (guardado >= ejercicios.size()) {
            mostrarResultados();
            return;
        }
        ejercicioActual = Math.max(0, guardado);
        cargarEjercicio();
        mostrarMensaje("Welcome back! You continue at question " + (ejercicioActual + 1) + ".",
            "mensaje-correcto");
    }

    // ================= Ayudas pequeñas =================

    /**
     * Nombre con el que se guarda el progreso y la pausa de esta partida.
     * Cada actividad y tiempo verbal tiene su propio progreso:
     * "beginner-past_perfect", "sentences-beginner-past_simple", etc.
     * FlashCards · Present Simple conserva "beginner" para no perder lo que ya estaba guardado.
     */
    private String clave() {
        String base = tiempo() == TiempoVerbal.PRESENT_SIMPLE
            ? nivel.id()
            : nivel.id() + "-" + tiempo().name().toLowerCase(Locale.ROOT);
        return esSentences() ? "sentences-" + base : base;
    }

    // Cambia la columna derecha entre "escribir" (false) y "hablar" (true).
    private void mostrarFase(boolean hablar) {
        faseHablar = hablar;
        Ui.visible(panelEscribir, !hablar);
        Ui.visible(panelHablar, hablar);
        textoValidar.setDisable(hablar);
        Comprobar.setDisable(hablar);
        Pista.setDisable(hablar);
        Escuchar.setDisable(true);         // se habilita al 3er fallo
        Saltar.setDisable(!modoUsuario);   // el usuario puede saltar siempre
        ponerModoGrabando(false);
        Hablar.setDisable(!hablar);
        EscucharHablar.setDisable(!hablar);

        if (hablar) {
            palabraHablar.setText(pregunta().paraDecir());
            instruccion.setText("Great! Now say it out loud.");
            nota.setText("Press Speak and say it clearly."
                + (modoUsuario ? "" : " After 3 tries you can skip this step."));
            Ui.animar(Hablar);
            Platform.runLater(Hablar::requestFocus);
        } else {
            instruccion.setText(pregunta().enunciado());
            // La regla de como se forma el tiempo NO va aqui: solo aparece al pulsar Clue.
            nota.setText("Press Clue if you need help. " + (modoUsuario
                ? "You can skip any verb: your grade only counts the verbs you answer."
                : "After 3 wrong tries you can listen to the answer or skip the question."));
        }
    }

    private void ponerModoGrabando(boolean activo) {
        Hablar.setDisable(activo);
        Hablar.setText(activo ? "Listening..." : "Speak");
        EscucharHablar.setDisable(activo);
        Hablar.getStyleClass().remove("grabando");
        if (activo) {
            Hablar.getStyleClass().add("grabando");
        }
    }

    // Habilita botones que estaban apagados y los hace "rebotar" una vez.
    private void habilitarConAnimacion(Button... botones) {
        for (Button boton : botones) {
            if (boton.isDisable()) {
                boton.setDisable(false);
                Ui.animar(boton);
            }
        }
    }
}
