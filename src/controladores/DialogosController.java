package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import modelo.CatalogoDialogos;
import modelo.Dificultad;
import modelo.EjercicioDialogo;
import modelo.EjercicioDialogo.Turno;
import modelo.Practica;
import modelo.Puntaje;
import modelo.TemaFrases;
import servicios.ProgresoUsuario;
import servicios.Sesion;
import voz.AudioDialogos;
import voz.Pronunciador;
import voz.ServicioAudioDialogos;

/** Coordina los turnos de una escena y los retos de expresiones cotidianas. */
public class DialogosController implements AutoCloseable {
    private static final String FORMATO_PAUSA = "2";
    private static final String ENTRADA_RETOS = "retos";

    @FXML private Label titulo, subtitulo, progreso, puntos, situacion, enunciado, mensaje;
    @FXML private Label turno, instruccion, replica, espanol, ayudaTemas, resumenTemas;
    @FXML private Label ejemplo, estadoVoz, resumen, detalleResultados;
    @FXML private ProgressBar barraProgreso;
    @FXML private ScrollPane desplazamiento;
    @FXML private Button comprobar, pista, escuchar, pronunciar, cancelar, siguiente, omitir;
    @FXML private Button pausar, retomar, limpiarSeleccion;
    @FXML private Button temaTodos, cambiarTema, temaDesdeResultados, repetir;
    @FXML private Button volverCabecera, volverResultados;
    @FXML private VBox panelEjercicio, panelVoz, panelResultados, panelReto;
    @FXML private VBox panelTemas, contextoFrase;
    @FXML private FlowPane opciones, seleccion;
    @FXML private HBox filaPausa, filaProgreso;
    @FXML private ImageView imagenTema;

    private final String actividad = Practica.actividad();
    private final boolean preguntas = Practica.QUESTIONS.equals(actividad);
    private final Dificultad dificultad = preguntas ? Practica.dificultad() : Dificultad.EASY;
    private final List<EjercicioDialogo> catalogo = CatalogoDialogos.cargar(actividad, dificultad);
    private final String claveBase = (preguntas ? "questions-" : "phrases-")
        + dificultad.name().toLowerCase(Locale.ROOT);
    private final Map<TemaFrases, Image> imagenes = new EnumMap<>(TemaFrases.class);
    private List<EjercicioDialogo> ejercicios = catalogo;
    private List<String> frasesVoz = frasesDe(ejercicios);
    private TemaFrases tema;
    private final List<Integer> seleccionadas = new ArrayList<>();
    private final ProgresoUsuario guardado = Sesion.activa() ? Sesion.progreso() : null;
    private final Puntaje puntaje = new Puntaje();
    private final ServicioAudioDialogos audio;
    private final Predicate<String> reproductor;
    private final ExecutorService trabajador = Executors.newSingleThreadExecutor(tarea -> {
        Thread hilo = new Thread(tarea, "dialogos-voz");
        hilo.setDaemon(true);
        return hilo;
    });
    private Future<?> tareaVoz;
    private int indice, indiceTurno, intentos, version;
    private boolean validada, resuelta, ocupado, modeloListo, terminado, cerrado, registroIntentado;
    private String ejemploLegado = "";

    public DialogosController() {
        this(new AudioDialogos(), Pronunciador::decir);
    }

    // Inyección para verificar todos los recorridos sin micrófono ni altavoces.
    public DialogosController(ServicioAudioDialogos audio, Predicate<String> reproductor) {
        this.audio = audio;
        this.reproductor = reproductor;
    }

    @FXML private void initialize() {
        titulo.setText(actividad);
        Ui.visible(ayudaTemas, guardado != null);
        Ui.visible(temaDesdeResultados, !preguntas);
        if (preguntas) {
            volverCabecera.setText("Back to levels");
            volverResultados.setText("Back to levels");
            reiniciar();
        } else {
            repetir.setText("Repeat this round");
            resumenTemas.setText("Practice one topic or mix all " + catalogo.size() + " exercises.");
            mostrarTemas();
        }
        estadoVoz.setText("Preparing speech recognition… You can start the exercise.");
        trabajador.submit(() -> {
            try {
                audio.preparar();
                Platform.runLater(() -> {
                    if (cerrado) return;
                    modeloListo = true;
                    estadoVoz.setText("Microphone ready. It only turns on when you press Speak.");
                    actualizarBotones();
                });
            } catch (Exception | LinkageError error) {
                Platform.runLater(() -> {
                    if (cerrado) return;
                    estadoVoz.setText("Speech recognition could not start. You can still answer and listen; "
                        + "reopen this activity to try again.");
                    actualizarBotones();
                });
            }
        });
    }

    private EjercicioDialogo actual() { return ejercicios.get(indice); }

    private Turno turnoActual() { return actual().turnos().get(indiceTurno); }

    private boolean esPregunta() { return preguntas && indiceTurno == 0; }

    private boolean eligiendoTema() { return !preguntas && tema == null; }

    private static List<String> frasesDe(List<EjercicioDialogo> ejercicios) {
        return ejercicios.stream().flatMap(ejercicio -> ejercicio.turnos().stream())
            .flatMap(turno -> turno.frasesVoz().stream()).distinct().toList();
    }

    private String clave() {
        return tema == null || tema == TemaFrases.TODOS ? claveBase : claveBase + "-" + tema.id();
    }

    private void mostrarTemas() {
        tema = null;
        actualizarNavegacion();
        Ui.visible(panelEjercicio, false);
        Ui.visible(panelResultados, false);
        desplazamiento.setVvalue(0);
        Platform.runLater(temaTodos::requestFocus);
    }

    @FXML void elegirTema(ActionEvent evento) {
        if (!eligiendoTema() || cerrado) return;
        TemaFrases elegido = TemaFrases.valueOf((String) ((Button) evento.getSource()).getUserData());
        ejercicios = elegido == TemaFrases.TODOS ? catalogo : CatalogoDialogos.cargar(actividad, dificultad, elegido);
        frasesVoz = frasesDe(ejercicios);
        tema = elegido;
        reiniciar();
    }

    @FXML void cambiarTema() {
        if (preguntas || eligiendoTema() || cerrado || ocupado || !confirmarSalida()) return;
        cancelarOperacion();
        mostrarTemas();
    }

    private void actualizarNavegacion() {
        boolean elegir = eligiendoTema();
        Ui.visible(panelTemas, elegir);
        Ui.visible(filaProgreso, !elegir);
        Ui.visible(barraProgreso, !elegir);
        Ui.visible(filaPausa, !elegir && guardado != null);
        Ui.visible(cambiarTema, !preguntas && !elegir && !terminado);
        String detalle = elegir ? "Choose a topic"
            : preguntas ? ejercicios.size() + " scenes"
            : tema.nombre() + " · " + ejercicios.size() + " exercises";
        subtitulo.setText(dificultad.nombre() + " · " + detalle);
    }

    @FXML void reiniciar() {
        if (eligiendoTema()) return;
        cancelarOperacion();
        indice = 0;
        indiceTurno = intentos = 0;
        terminado = registroIntentado = false;
        puntaje.reiniciar();
        actualizarNavegacion();
        prepararTurno();
    }

    private void prepararTurno() {
        validada = resuelta = false;
        ejemploLegado = "";
        seleccionadas.clear();
        presentar();
        if (!preguntas) desplazamiento.setVvalue(0);
    }

    private void presentar() {
        Ui.visible(panelEjercicio, !terminado);
        Ui.visible(panelResultados, terminado);
        Turno reto = turnoActual();
        boolean elegir = !reto.opciones().isEmpty();
        boolean ordenar = !reto.palabras().isEmpty();
        situacion.setText(actual().situacion());
        if (!preguntas) presentarContextoFrase();
        enunciado.setText(reto.enunciado());
        turno.setText(preguntas ? (esPregunta() ? "Turn 1 of 2 · Your question" : "Turn 2 of 2 · Your answer")
            : (elegir ? "Choose the expression" : "Put the words in order"));
        String objetivo = preguntas ? (esPregunta() ? "question" : "answer") : "expression";
        String guia = elegir ? "Choose the " + objetivo + " that fits the situation."
            : "Tap words to build the " + objetivo + ". Tap a placed word to remove it.";
        instruccion.setText(guia);
        Ui.visible(seleccion, ordenar);
        presentarOpciones();
        String textoReplica = replicaVisible();
        replica.setText(textoReplica.isEmpty() ? "" : "Reply · “" + textoReplica + "”");
        Ui.visible(replica, !textoReplica.isEmpty());
        String textoEjemplo = validada ? ejemploAceptado(reto, textoSeleccion(reto, seleccionadas)) : reto.respuestaPrincipal();
        ejemplo.setText(ejemploLegado.isEmpty() ? textoEjemplo : ejemploLegado);
        Ui.visible(panelVoz, validada);
        progreso.setText((preguntas ? "Scene " : "Exercise ") + (indice + 1) + " of " + ejercicios.size());
        siguiente.setText(indice == ejercicios.size() - 1 ? "See results" : "Next");
        mostrar("", "mensaje-pista");
        actualizarBotones();
    }

    private void presentarContextoFrase() {
        EjercicioDialogo ejercicio = actual();
        espanol.setText(ejercicio.espanol());
        Ui.visible(contextoFrase, true);
        Image imagen = imagenes.computeIfAbsent(ejercicio.tema(), temaEjercicio -> {
            URL archivo = DialogosController.class.getResource("/imagenes/frases/" + temaEjercicio.id() + ".png");
            return archivo == null ? null : new Image(archivo.toExternalForm());
        });
        imagenTema.setImage(imagen);
        imagenTema.setAccessibleText("Illustration for " + ejercicio.tema().nombre());
        Ui.visible(imagenTema, imagen != null && !imagen.isError());
    }

    private String replicaVisible() {
        if (resuelta && !turnoActual().replica().isEmpty()) return turnoActual().replica();
        return indiceTurno == 0 ? "" : actual().turnos().getFirst().replica();
    }

    private List<String> banco(Turno reto) {
        return reto.opciones().isEmpty() ? reto.palabras() : reto.opciones();
    }

    private String textoSeleccion(Turno reto, List<Integer> elegidas) {
        List<String> banco = banco(reto);
        return elegidas.stream().map(banco::get).collect(Collectors.joining(" "));
    }

    private String ejemploAceptado(Turno reto, String texto) {
        String elegida = EjercicioDialogo.normalizarTexto(texto);
        return reto.respuestas().stream().filter(r -> EjercicioDialogo.normalizarTexto(r).equals(elegida))
            .findFirst().orElse(reto.respuestaPrincipal());
    }

    private void presentarOpciones() {
        opciones.getChildren().clear();
        seleccion.getChildren().clear();
        Turno reto = turnoActual();
        List<String> banco = banco(reto);
        boolean ordenar = !reto.palabras().isEmpty();
        for (int i = 0; i < banco.size(); i++) {
            int posicion = i;
            boolean elegida = seleccionadas.contains(i);
            Button ficha = ficha(banco.get(i), elegida && !ordenar);
            ficha.setDisable(ordenar && elegida);
            ficha.setAccessibleText(ordenar ? "Add “" + banco.get(i) + "”"
                : banco.get(i) + (elegida ? " (selected)" : ""));
            ficha.setOnAction(evento -> elegirFicha(posicion, ordenar));
            opciones.getChildren().add(ficha);
        }
        if (ordenar && seleccionadas.isEmpty()) {
            Label vacia = new Label("Your words will appear here.");
            vacia.getStyleClass().add("nota");
            seleccion.getChildren().add(vacia);
        }
        if (ordenar) {
            for (int posicion : seleccionadas) {
                Button ficha = ficha(banco.get(posicion), true);
                ficha.setAccessibleText("Remove “" + banco.get(posicion) + "”");
                ficha.setOnAction(evento -> quitarFicha(posicion));
                seleccion.getChildren().add(ficha);
            }
        }
    }

    private Button ficha(String texto, boolean elegida) {
        Button ficha = new Button(texto);
        ficha.getStyleClass().add("ficha-dialogo");
        if (elegida) ficha.getStyleClass().add("ficha-seleccionada");
        ficha.setWrapText(true);
        ficha.maxWidthProperty().bind(opciones.widthProperty());
        return ficha;
    }

    private boolean puedeEditar() { return !cerrado && !terminado && !ocupado && !validada; }

    private void elegirFicha(int posicion, boolean ordenar) {
        if (!puedeEditar()) return;
        if (ordenar && seleccionadas.contains(posicion)) return;
        if (!ordenar) seleccionadas.clear();
        seleccionadas.add(posicion);
        cambioSeleccion();
        if (ordenar) {
            opciones.getChildren().stream().filter(nodo -> !nodo.isDisabled()).findFirst()
                .orElse(comprobar).requestFocus();
        } else {
            opciones.getChildren().get(posicion).requestFocus();
        }
    }

    private void quitarFicha(int posicion) {
        if (!puedeEditar()) return;
        seleccionadas.remove(Integer.valueOf(posicion));
        cambioSeleccion();
        opciones.getChildren().get(posicion).requestFocus();
    }

    @FXML void limpiarSeleccion() {
        if (!puedeEditar() || turnoActual().palabras().isEmpty() || seleccionadas.isEmpty()) return;
        seleccionadas.clear();
        cambioSeleccion();
        opciones.getChildren().getFirst().requestFocus();
    }

    private void cambioSeleccion() {
        presentarOpciones();
        mostrar("", "mensaje-pista");
        actualizarBotones();
    }

    @FXML void comprobar() {
        if (!puedeEditar()) return;
        Turno reto = turnoActual();
        String entrada = textoSeleccion(reto, seleccionadas);
        if (entrada.isBlank()) {
            mostrar("Select an expression or words before checking.", "mensaje-pista");
            return;
        }
        if (!reto.palabras().isEmpty() && seleccionadas.size() != reto.palabras().size()) {
            mostrar("Use every word before checking.", "mensaje-pista");
            return;
        }
        intentos++;
        if (!reto.acepta(entrada)) {
            puntaje.fallo();
            mostrar("That does not fit yet. Try again or use Clue.", "mensaje-error");
        } else {
            validada = true;
            ejemplo.setText(ejemploAceptado(reto, entrada));
            Ui.visible(panelVoz, true);
            mostrar("Correct! Now listen to the example and say the full sentence.", "mensaje-correcto");
        }
        actualizarBotones();
    }

    @FXML void mostrarPista() {
        if (puedeEditar()) mostrar(turnoActual().pista(), "mensaje-pista");
    }

    @FXML void escuchar() {
        if (cerrado || eligiendoTema() || escuchar.isDisabled()) return;
        Turno reto = turnoActual();
        String texto = ejemplo.getText();
        String aviso = "Listen to the complete sentence.";
        if (resuelta && !reto.replica().isEmpty()) {
            texto = reto.replica();
            aviso = "Listen to the reply.";
        }
        if (!reproductor.test(texto)) {
            mostrar("The audio could not play. Check your Windows speech settings.", "mensaje-error");
        } else {
            mostrar(aviso, "mensaje-pista");
        }
    }

    private String dialogoDelSegundoTurno() {
        return replicaVisible() + " " + turnoActual().enunciado();
    }

    @FXML void pronunciar() {
        if (cerrado || terminado || ocupado || !validada || resuelta || !modeloListo) return;
        Pronunciador.detener();
        ocupado = true;
        int operacion = ++version;
        Turno reto = turnoActual();
        List<String> gramatica = frasesVoz;
        mostrar("Starting the microphone… Wait for the message before speaking.", "mensaje-pista");
        actualizarBotones();
        tareaVoz = trabajador.submit(() -> {
            try {
                String texto = audio.escuchar(gramatica, 12, () -> Platform.runLater(() -> {
                    if (vigente(operacion)) mostrar("Speak now: say the complete sentence. You have up to 12 seconds.", "mensaje-pista");
                }));
                Platform.runLater(() -> {
                    if (!vigente(operacion)) return;
                    ocupado = false;
                    recibirVoz(reto, texto);
                });
            } catch (InterruptedException | CancellationException cancelacion) {
                Thread.currentThread().interrupt();
            } catch (Exception | LinkageError error) {
                Platform.runLater(() -> {
                    if (!vigente(operacion)) return;
                    ocupado = false;
                    mostrar("Recording failed. Check your microphone and press Speak again.", "mensaje-error");
                    actualizarBotones();
                });
            }
        });
    }

    private boolean vigente(int operacion) { return !cerrado && !terminado && version == operacion; }

    private void recibirVoz(Turno reto, String texto) {
        if (reto.acepta(texto)) {
            if (indiceTurno + 1 < actual().turnos().size()) {
                indiceTurno++;
                prepararTurno();
                reproductor.test(dialogoDelSegundoTurno());
                mostrar("Question recognized! Read the reply and answer the next question.", "mensaje-correcto");
                return;
            }
            resuelta = true;
            // Cada turno anterior ya aportó una comprobación correcta a intentos.
            puntaje.acierto(intentos - indiceTurno);
            puntaje.pronunciada(Puntaje.XP_PRONUNCIACION);
            presentar();
            mostrar(preguntas ? "Scene completed! You can continue."
                : "Expression recognized! Read the reply and continue.", "mensaje-correcto");
        } else if (texto == null || texto.isBlank() || texto.contains("[unk]")) {
            mostrar("The full sentence was not recognized. Listen to the example and try again.", "mensaje-pista");
        } else {
            mostrar("I heard “" + texto + "”. Try saying the complete sentence.", "mensaje-pista");
        }
        actualizarBotones();
    }

    @FXML void cancelarVoz() {
        cancelarOperacion();
        mostrar("Recording canceled. You can try again.", "mensaje-pista");
        actualizarBotones();
    }

    private void cancelarOperacion() {
        version++;
        if (tareaVoz != null) tareaVoz.cancel(true);
        audio.cancelar();
        Pronunciador.detener();
        ocupado = false;
    }

    @FXML void siguiente() {
        if (!cerrado && !terminado && !ocupado && resuelta) avanzar();
    }

    @FXML void omitir() {
        if (cerrado || terminado || ocupado || resuelta) return;
        puntaje.salto();
        avanzar();
    }

    private void avanzar() {
        cancelarOperacion();
        if (indice + 1 == ejercicios.size()) {
            terminar();
        } else {
            indice++;
            indiceTurno = intentos = 0;
            prepararTurno();
        }
    }

    private void terminar() {
        terminado = true;
        actualizarNavegacion();
        Ui.visible(panelEjercicio, false);
        Ui.visible(panelResultados, true);
        barraProgreso.setProgress(1);
        progreso.setText("Practice complete");
        String unidad = preguntas ? "scenes" : "exercises";
        resumen.setText("You completed " + puntaje.pronunciadas() + " of " + ejercicios.size()
            + " " + unidad + " · " + puntaje.xp() + " XP");
        String detalle = "Correct on the first try: " + puntaje.aciertosPrimerIntento()
            + " · Skipped: " + puntaje.saltadas();
        if (guardado != null && !registroIntentado) {
            registroIntentado = true;
            try {
                guardado.registrarPartida(clave(), puntaje, ejercicios.size());
                guardado.borrarPausa(clave());
                retomar.setDisable(true);
                detalle += "\nProgress saved for this activity and level.";
            } catch (IOException error) {
                detalle += "\nSome progress could not be saved. Your results are still shown here.";
            }
        } else if (guardado == null) {
            detalle += "\nGuest progress is not saved.";
        }
        detalleResultados.setText(detalle);
        actualizarBotones();
    }

    private void actualizarBotones() {
        if (eligiendoTema()) return;
        boolean editable = puedeEditar();
        Ui.visible(panelReto, !validada);
        Ui.visible(instruccion, !validada);
        Ui.visible(limpiarSeleccion, !validada && !turnoActual().palabras().isEmpty());
        comprobar.setDisable(!editable || seleccionadas.isEmpty());
        panelReto.setDisable(!editable);
        limpiarSeleccion.setDisable(!editable || seleccionadas.isEmpty());
        pista.setDisable(!editable);
        escuchar.setDisable(cerrado || terminado || ocupado);
        escuchar.setText(resuelta && !turnoActual().replica().isEmpty() ? "Listen to reply" : "Listen to example");
        pronunciar.setDisable(cerrado || terminado || ocupado || !validada || resuelta || !modeloListo);
        Ui.visible(cancelar, ocupado);
        siguiente.setDisable(cerrado || terminado || ocupado || !resuelta);
        omitir.setDisable(cerrado || terminado || ocupado || resuelta);
        pausar.setDisable(cerrado || terminado || ocupado);
        retomar.setDisable(cerrado || terminado || ocupado || guardado == null || !guardado.tienePausa(clave()));
        cambiarTema.setDisable(cerrado || ocupado);
        puntos.setText("XP " + puntaje.xp());
        if (!terminado) {
            double avance = resuelta ? 1 : (indiceTurno + (validada ? 0.5 : 0)) / actual().turnos().size();
            barraProgreso.setProgress((indice + avance) / ejercicios.size());
        }
    }

    private void mostrar(String texto, String estilo) {
        mensaje.setText(texto);
        Ui.visible(mensaje, !texto.isBlank());
        mensaje.getStyleClass().removeAll("mensaje-correcto", "mensaje-error", "mensaje-pista");
        mensaje.getStyleClass().add(estilo);
    }

    Properties estadoPausa() {
        Properties estado = puntaje.aPropiedades();
        estado.setProperty("formato", FORMATO_PAUSA);
        if (preguntas) {
            estado.setProperty("entrada", ENTRADA_RETOS);
            if (!ejemploLegado.isEmpty()) estado.setProperty("ejemplo", ejemploLegado);
        } else {
            estado.setProperty("tema", tema.id());
        }
        estado.setProperty("ejercicio", String.valueOf(indice));
        estado.setProperty("id", actual().id());
        estado.setProperty("turno", String.valueOf(indiceTurno));
        estado.setProperty("intentos", String.valueOf(intentos));
        estado.setProperty("escrita", String.valueOf(validada));
        estado.setProperty("resuelta", String.valueOf(resuelta));
        estado.setProperty("seleccion", seleccionadas.stream().map(String::valueOf).collect(Collectors.joining(",")));
        return estado;
    }

    void restaurarPausa(Properties estado) {
        if (!preguntas && (eligiendoTema() || !tema.id().equals(estado.getProperty("tema", TemaFrases.TODOS.id())))) {
            throw pausaInvalida();
        }
        String formato = estado.getProperty("formato");
        boolean anterior = formato == null;
        String entrada = estado.getProperty("entrada");
        if ((anterior && (estado.containsKey("turno") || estado.containsKey("seleccion") || entrada != null))
                || (!anterior && !FORMATO_PAUSA.equals(formato))
                || (entrada != null && (!preguntas || !ENTRADA_RETOS.equals(entrada)))) {
            throw pausaInvalida();
        }
        int nuevoIndice = Integer.parseInt(estado.getProperty("ejercicio"));
        int nuevosIntentos = Integer.parseInt(estado.getProperty("intentos"));
        boolean nuevaValidada = banderaPausa(estado, "escrita");
        boolean nuevaResuelta = banderaPausa(estado, "resuelta");
        if (nuevoIndice < 0 || nuevoIndice >= ejercicios.size() || nuevosIntentos < 0
                || !ejercicios.get(nuevoIndice).id().equals(estado.getProperty("id"))
                || (nuevaResuelta && !nuevaValidada)) {
            throw pausaInvalida();
        }
        int nuevoTurno = anterior ? 0 : Integer.parseInt(estado.getProperty("turno"));
        List<Turno> turnos = ejercicios.get(nuevoIndice).turnos();
        int turnosContestados = nuevoTurno + (nuevaValidada ? 1 : 0);
        if (nuevoTurno < 0 || nuevoTurno >= turnos.size() || nuevosIntentos < turnosContestados
                || (!anterior && nuevaResuelta && nuevoTurno != turnos.size() - 1)) {
            throw pausaInvalida();
        }
        Puntaje recuperado = new Puntaje();
        recuperado.cargar(estado);
        validarPuntaje(recuperado, nuevoIndice + (nuevaResuelta ? 1 : 0), nuevosIntentos - turnosContestados);

        Turno reto = turnos.get(nuevoTurno);
        String seleccionGuardada = estado.getProperty("seleccion", "");
        List<Integer> nuevaSeleccion = leerSeleccion(seleccionGuardada, reto);
        String nuevoEjemplo = "";
        if (!anterior && preguntas && entrada == null) {
            if (!seleccionGuardada.isEmpty()) throw pausaInvalida();
            String borrador = estado.getProperty("respuesta", "");
            nuevaSeleccion = seleccionParaTexto(reto, borrador);
            if (nuevaValidada && reto.acepta(borrador)) {
                if (!seleccionCorrecta(reto, nuevaSeleccion)) {
                    nuevaSeleccion = seleccionParaTexto(reto, reto.respuestaPrincipal());
                }
                nuevoEjemplo = ejemploAceptado(reto, borrador);
            } else if (nuevaValidada) {
                if (nuevaResuelta) throw pausaInvalida();
                nuevaValidada = false;
                nuevosIntentos--;
                nuevaSeleccion = List.of();
            }
        } else if (entrada != null) {
            String ejemploGuardado = estado.getProperty("ejemplo", "");
            if (!ejemploGuardado.isEmpty()) {
                if (!nuevaValidada || !reto.acepta(ejemploGuardado)) throw pausaInvalida();
                nuevoEjemplo = ejemploAceptado(reto, ejemploGuardado);
            }
        }
        if (!anterior && nuevaValidada && !seleccionCorrecta(reto, nuevaSeleccion)) {
            throw pausaInvalida();
        }

        cancelarOperacion();
        indice = nuevoIndice;
        terminado = registroIntentado = false;
        puntaje.cargar(recuperado.aPropiedades());
        if (anterior) {
            // Los turnos nuevos no equivalen a la respuesta única del formato anterior.
            if (nuevaResuelta && indice == ejercicios.size() - 1) {
                terminar();
            } else {
                if (nuevaResuelta) indice++;
                indiceTurno = intentos = 0;
                prepararTurno();
                mostrar("Saved progress restored. Start this exercise in the new format.", "mensaje-pista");
            }
            return;
        }
        indiceTurno = nuevoTurno;
        intentos = nuevosIntentos;
        validada = nuevaValidada;
        resuelta = nuevaResuelta;
        ejemploLegado = nuevoEjemplo;
        seleccionadas.clear();
        seleccionadas.addAll(nuevaSeleccion);
        presentar();
        if (!preguntas) desplazamiento.setVvalue(0);
        mostrar(resuelta ? "Exercise completed. You can continue."
            : validada ? "Your sentence is ready. Now say it out loud."
            : "Game restored. Continue with this turn.", "mensaje-pista");
    }

    private boolean seleccionCorrecta(Turno reto, List<Integer> indices) {
        return (reto.palabras().isEmpty() || indices.size() == reto.palabras().size())
            && reto.acepta(textoSeleccion(reto, indices));
    }

    private List<Integer> seleccionParaTexto(Turno reto, String texto) {
        if (texto.isBlank()) return List.of();
        List<String> disponibles = banco(reto).stream().map(EjercicioDialogo::normalizarTexto)
            .collect(Collectors.toCollection(ArrayList::new));
        if (!reto.opciones().isEmpty()) {
            int opcion = disponibles.indexOf(EjercicioDialogo.normalizarTexto(texto));
            return opcion < 0 ? List.of() : List.of(opcion);
        }
        List<Integer> indices = new ArrayList<>();
        for (String palabra : texto.strip().split("(?U)\\s+")) {
            int posicion = disponibles.indexOf(EjercicioDialogo.normalizarTexto(palabra));
            if (posicion < 0) return List.of();
            indices.add(posicion);
            disponibles.set(posicion, null); // Cada ficha se usa una sola vez, incluso si se repite la palabra.
        }
        return indices;
    }

    private static boolean banderaPausa(Properties estado, String clave) {
        return switch (estado.getProperty(clave, "")) {
            case "true" -> true;
            case "false" -> false;
            default -> throw pausaInvalida();
        };
    }

    private List<Integer> leerSeleccion(String guardada, Turno reto) {
        if (guardada.isEmpty()) return List.of();
        List<Integer> indices = new ArrayList<>();
        int limite = banco(reto).size();
        for (String parte : guardada.split(",", -1)) {
            int posicion = Integer.parseInt(parte);
            if (posicion < 0 || posicion >= limite || indices.contains(posicion)) throw pausaInvalida();
            indices.add(posicion);
        }
        if (!reto.opciones().isEmpty() && indices.size() > 1) throw pausaInvalida();
        return indices;
    }

    private static void validarPuntaje(Puntaje puntaje, int avanzados, int fallosMinimos) {
        int completas = puntaje.pronunciadas();
        int saltadas = puntaje.saltadas();
        int primeras = puntaje.aciertosPrimerIntento();
        if (completas < 0 || saltadas < 0 || (long) completas + saltadas != avanzados
                || primeras < 0 || primeras > completas || puntaje.intentosIncorrectos() < fallosMinimos
                || puntaje.xp() != completas * (Puntaje.XP_REINTENTO + Puntaje.XP_PRONUNCIACION)
                    + primeras * (Puntaje.XP_PRIMER_INTENTO - Puntaje.XP_REINTENTO)) {
            throw pausaInvalida();
        }
    }

    private static IllegalArgumentException pausaInvalida() {
        return new IllegalArgumentException("The saved game does not match the current exercise or turn.");
    }

    @FXML void pausar() {
        if (eligiendoTema() || guardado == null || terminado || ocupado || cerrado) return;
        try {
            guardado.guardarPausa(clave(), estadoPausa());
            App.mostrar(pantallaAnterior());
        } catch (IOException error) {
            mostrar("The game could not be saved. You can keep practicing here.", "mensaje-error");
        }
    }

    @FXML void retomar() {
        if (eligiendoTema() || guardado == null || terminado || ocupado || cerrado) return;
        try {
            Properties estado = guardado.leerPausa(clave());
            if (estado != null) restaurarPausa(estado);
        } catch (IOException | IllegalArgumentException error) {
            mostrar("The saved game could not be restored. You can keep practicing here.", "mensaje-error");
        }
    }

    @FXML void volver() {
        if (confirmarSalida()) App.mostrar(pantallaAnterior());
    }

    private Pantalla pantallaAnterior() {
        return preguntas ? Pantalla.ELEGIR_NIVEL : Pantalla.ACTIVIDADES;
    }

    private boolean confirmarSalida() {
        if (eligiendoTema() || terminado || (indice == 0 && intentos == 0 && !ocupado
                && seleccionadas.isEmpty())) return true;
        return Ui.confirmar("Leave this practice?", guardado == null
            ? "Guest progress is not saved."
            : "Use Pause to save this game and continue later.", "Leave", "Stay");
    }

    @Override public void close() {
        if (cerrado) return;
        cerrado = true;
        cancelarOperacion();
        trabajador.shutdownNow();
        audio.close();
    }
}
