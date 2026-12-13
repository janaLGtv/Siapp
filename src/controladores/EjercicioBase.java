package controladores;

import app.App;
import app.Pantalla;
import app.Ui;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javax.sound.sampled.LineUnavailableException;
import modelo.Ejercicio;
import modelo.Escena;
import modelo.Nivel;
import modelo.Niveles;
import modelo.Practica;
import modelo.Pregunta;
import modelo.Preguntas;
import modelo.Puntaje;
import modelo.TiempoVerbal;
import servicios.Sesion;
import voz.Pronunciador;
import voz.ReconocedorVoz;

/**
 * Base de las dos pantallas de ejercicios: Nivel.fxml y Microfono.fxml.
 *
 * Aqui esta todo lo que comparten: la imagen, los puntos, la barra de progreso,
 * los resultados, la grabacion del microfono y el boton de salir.
 * Cada pantalla (NivelController, MicrofonoController) solo escribe lo que la hace distinta.
 */
public abstract class EjercicioBase {

    private static final double SEGUNDOS_GRABACION = 4;

    // ---------- Elementos que tienen las dos pantallas ----------
    @FXML protected Label tituloNivel;
    @FXML protected Label progreso;
    @FXML protected Label puntos;
    @FXML protected ProgressBar barraProgreso;
    @FXML protected VBox panelEjercicio;
    @FXML protected ImageView imagenVerbo;
    @FXML protected Label mensaje;
    @FXML protected VBox panelResultados;
    @FXML protected Label estrellas;
    @FXML protected Label resumen;
    @FXML protected Label totalCompletados;
    @FXML protected Label aciertosIniciales;
    @FXML protected Label recompensa;
    @FXML protected Label detalleResultados;

    // ---------- Estado de la partida ----------
    protected final Nivel nivel = Niveles.actual();
    protected final List<Ejercicio> ejercicios = nivel.ejercicios();
    protected final Puntaje puntaje = new Puntaje();
    protected int ejercicioActual;
    protected boolean terminado;   // true = se muestran los resultados
    protected boolean grabando;    // true = el microfono esta escuchando

    // ---------- Lo que cada pantalla define ----------

    /** Prepara los botones y textos de una pregunta nueva. */
    protected abstract void prepararPregunta();

    /** Se llama al abrir la pantalla, despues de cargar la primera pregunta. Opcional. */
    protected void alIniciar() {
    }

    /** Se llama cuando termina de cargar el modelo de voz. Opcional. */
    protected void alCargarModeloVoz(boolean cargo) {
    }

    /** Sobre cuantos verbos se calcula la nota. Por defecto, todos. */
    protected int verbosCalificados() {
        return ejercicios.size();
    }

    /** Se llama al mostrar los resultados (por ejemplo, para guardar la partida). Opcional. */
    protected void alTerminar(int porcentaje) {
    }

    /** true si la pantalla ofrece "Pause" (cambia el aviso al salir). */
    protected boolean puedePausar() {
        return false;
    }

    // ================= Ciclo del nivel =================

    // JavaFX llama a este metodo solo, al cargar el FXML.
    @FXML
    public final void initialize() {
        tituloNivel.setText(titulo());
        precargarModeloVoz();
        reiniciarNivel();
        alIniciar();
    }

    @FXML
    protected void reiniciarNivel() {
        ejercicioActual = 0;
        puntaje.reiniciar();
        terminado = false;
        Ui.visible(panelResultados, false);
        Ui.visible(panelEjercicio, true);
        cargarEjercicio();
    }

    protected void cargarEjercicio() {
        detenerAudio();
        imagenVerbo.setImage(cargarImagen(imagenActual()));
        progreso.setText("Question " + (ejercicioActual + 1) + " of " + ejercicios.size());
        actualizarPuntos();
        actualizarProgreso(0);
        mostrarMensaje("", "");
        prepararPregunta();
    }

    protected void avanzar() {
        if (esUltimaPregunta()) {
            mostrarResultados();
        } else {
            ejercicioActual++;
            cargarEjercicio();
        }
    }

    // ================= Resultados =================

    protected void mostrarResultados() {
        terminado = true;
        detenerAudio();
        Ui.visible(panelEjercicio, false);
        Ui.visible(panelResultados, true);
        barraProgreso.setProgress(1);

        int total = ejercicios.size();
        int completados = total - puntaje.saltadas();
        int base = verbosCalificados();
        int porcentaje = puntaje.porcentaje(base);

        progreso.setText("Level complete · " + completados + "/" + total);
        estrellas.setText(Puntaje.estrellas(porcentaje));
        resumen.setText("You practiced " + total + " verbs. Great job!");
        totalCompletados.setText(completados + "/" + total);
        aciertosIniciales.setText(puntaje.aciertosPrimerIntento() + "/" + base);
        recompensa.setText("+" + puntaje.xp() + " XP");
        detalleResultados.setText("First-try accuracy: " + porcentaje
            + "% · Said out loud: " + puntaje.pronunciadas() + "/" + total
            + " · Wrong attempts: " + puntaje.intentosIncorrectos()
            + " · Skipped: " + puntaje.saltadas());
        alTerminar(porcentaje);
    }

    // ================= Microfono =================

    /**
     * Graba en segundo plano (la ventana no se congela) y despues llama a
     * 'alTerminar' con lo que oyo, o con un mensaje de error.
     */
    protected void grabar(BiConsumer<String, String> alTerminar) {
        Pronunciador.detener();
        grabando = true;
        int preguntaGrabada = ejercicioActual;
        enSegundoPlano("grabar-voz", () -> {
            String oido = "";
            String error = null;
            try {
                oido = ReconocedorVoz.escuchar(frasesPosibles(), SEGUNDOS_GRABACION);
            } catch (Throwable problema) {
                problema.printStackTrace();
                error = describirError(problema);
            }
            String resultado = oido;
            String mensajeError = error;
            Platform.runLater(() -> {
                grabando = false;
                // Si mientras grababa cambio de pregunta o termino, ya no sirve el resultado.
                if (!terminado && preguntaGrabada == ejercicioActual) {
                    alTerminar.accept(resultado, mensajeError);
                }
            });
        });
    }

    /** true si en lo que oyo esta la respuesta de la pregunta (por ejemplo "is playing"). */
    protected boolean dijoLaRespuesta(String oido) {
        String frase = " " + soloPalabras(oido) + " ";
        return pregunta().respuestas().stream()
            .anyMatch(respuesta -> frase.contains(" " + respuesta + " "));
    }

    // Lo que el microfono puede reconocer: lo que se dice en cada tarjeta del nivel
    // ("played" o "she plays video games every day") y sus respuestas. Asi Vosk se equivoca menos.
    private List<String> frasesPosibles() {
        List<String> frases = new ArrayList<>();
        for (int i = 0; i < ejercicios.size(); i++) {
            Pregunta tarjeta = Preguntas.crear(ejercicios.get(i), i);
            frases.add(soloPalabras(tarjeta.paraDecir()));
            frases.addAll(tarjeta.respuestas());
        }
        return frases;
    }

    // "She plays video games every day." -> "she plays video games every day"
    private static String soloPalabras(String texto) {
        return texto.toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ").strip().replaceAll("\\s+", " ");
    }

    private String describirError(Throwable problema) {
        if (problema instanceof LineUnavailableException) {
            return "The microphone is not available. Check that it is connected.";
        }
        if (problema instanceof IOException) {
            return "The speech model could not be loaded.";
        }
        if (problema instanceof LinkageError) {
            return "The Vosk library could not be loaded. Check the lib folder.";
        }
        return "Something went wrong with the microphone.";
    }

    // Carga Vosk en segundo plano para que el primer intento responda rapido.
    private void precargarModeloVoz() {
        enSegundoPlano("cargar-vosk", () -> {
            boolean cargo;
            try {
                ReconocedorVoz.modelo();
                cargo = true;
            } catch (Throwable error) {
                error.printStackTrace();
                cargo = false;
            }
            boolean resultado = cargo;
            Platform.runLater(() -> alCargarModeloVoz(resultado));
        });
    }

    // ================= Salir =================

    // "Back to home", "Back to main menu" y el boton de los resultados.
    // Vuelve a la pantalla de actividades. La sesion sigue abierta.
    @FXML
    protected void volverInicio() {
        if (terminado && Sesion.activa()) {
            salir();   // la partida ya se guardo: no hace falta preguntar
            return;
        }
        String texto = !Sesion.activa()
            ? "You are playing as a guest, so you will lose your progress "
              + "(XP and answers) if you leave."
            : "The game in progress will not be saved. Your previous games are safe."
              + (puedePausar() ? " Press Pause instead if you want to continue later." : "");
        if (Ui.confirmar("Are you sure?", texto, "Yes, leave", "Stay")) {
            salir();
        }
    }

    protected void salir() {
        detenerAudio();
        App.mostrar(Pantalla.ACTIVIDADES);
    }

    // ================= Ayudas pequeñas =================

    /** Texto de la cabecera, por ejemplo "Sentences · Past Continuous · Medium". */
    protected String titulo() {
        return Practica.actividad() + " · " + tiempo().nombre() + " · " + Practica.dificultad().nombre();
    }

    protected void mostrarMensaje(String texto, String estilo) {
        mensaje.setText(texto);
        mensaje.getStyleClass().removeAll("mensaje-error", "mensaje-correcto", "mensaje-pista");
        if (!estilo.isEmpty()) {
            mensaje.getStyleClass().add(estilo);
        }
    }

    protected void actualizarPuntos() {
        puntos.setText("XP " + puntaje.xp());
    }

    // avance: 0 = pregunta nueva, 0.5 = a mitad, 1 = pregunta terminada.
    protected void actualizarProgreso(double avance) {
        barraProgreso.setProgress((ejercicioActual + avance) / ejercicios.size());
    }

    protected Ejercicio ejercicioActual() {
        return ejercicios.get(ejercicioActual);
    }

    protected String verboActual() {
        return ejercicioActual().verbo();
    }

    protected TiempoVerbal tiempo() {
        return Practica.tiempo();
    }

    /** La pregunta de la tarjeta actual (FlashCards o Sentences). */
    protected Pregunta pregunta() {
        return Preguntas.crear(ejercicioActual(), ejercicioActual);
    }

    /** true si la actividad es Sentences (oraciones completas). */
    protected boolean esSentences() {
        return Practica.SENTENCES.equals(Practica.actividad());
    }

    protected boolean esUltimaPregunta() {
        return ejercicioActual == ejercicios.size() - 1;
    }

    protected void detenerAudio() {
        Pronunciador.detener();
        ReconocedorVoz.detener();
    }

    // En Sentences, con We / They se muestra la imagen de dos personas (dosUser).
    private String imagenActual() {
        Escena escena = esSentences() ? Preguntas.escena(ejercicioActual(), ejercicioActual) : null;
        return escena != null ? escena.imagen() : ejercicioActual().imagen();
    }

    private static Image cargarImagen(String ruta) {
        URL recurso = App.class.getResource(ruta);
        if (recurso == null) {
            throw new IllegalStateException("Image not found: " + ruta);
        }
        Image imagen = new Image(recurso.toExternalForm());
        if (imagen.isError()) {
            throw new IllegalStateException("Could not open the image: " + ruta,
                imagen.getException());
        }
        return imagen;
    }

    private static void enSegundoPlano(String nombre, Runnable tarea) {
        Thread hilo = new Thread(tarea, nombre);
        hilo.setDaemon(true);   // no impide cerrar la app
        hilo.start();
    }
}
