package controladores;

import app.Animaciones;
import app.App;
import app.Pantalla;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;
import modelo.Cancion;
import modelo.Hueco;
import modelo.Letra;
import modelo.LineaLetra;
import modelo.Puntaje;
import servicios.Sesion;
import voz.ReconocedorVoz;

/**
 * Juego de una cancion (Cancion.fxml), linea por linea:
 *
 *   1. Suena la cancion y se pausa al terminar CADA linea con letra.
 *   2. Si la linea tiene espacios en blanco, primero hay que escribir los verbos (Check).
 *   3. Cuando la linea esta completa (o si no tenia espacios), se habilita Sing:
 *      el microfono escucha al estudiante cantando la linea.
 *   4. Next line sigue con la cancion. Skip line salta la linea sin completarla.
 *
 * Archivos de la cancion, en src/canciones/<id>/:
 *   letra.lrc  (obligatorio)  la letra con tiempos y los verbos entre {llaves}
 *   audio.mp3  (opcional)     sin audio se juega igual, linea por linea
 */
public class CancionController {
   
    private static final int INTENTOS_PARA_VER_RESPUESTA = 3;
    private static final double PARTE_PARA_APROBAR_CANTO = 0.6;   // 60 % de las palabras de la linea

    /** La cancion que se toco en la pantalla Songs. */
    private static Cancion elegida;

    @FXML private Label titulo, artista, tiempoVerbal, progreso, puntos, mensaje;
    @FXML private Label resumen, detalleResultados;
    @FXML private ProgressBar barraProgreso;
    @FXML private ScrollPane desplazamiento;
    @FXML private VBox lineas, panelJuego, panelResultados;
    @FXML private TextField respuesta;
    @FXML private Button reproducir, repetir, comprobar, pista, verRespuesta, saltar, cantar;

    private final Puntaje puntaje = new Puntaje();
    private final Set<Integer> lineasCantadas = new HashSet<>();
    private Cancion cancion;
    private Letra letra;
    private List<Integer> cantables;    // lineas con letra (las vacias de la musica se saltan)
    private MediaPlayer reproductor;    // null si la cancion no tiene audio.mp3
    private String problemaAudio;       // por que no suena el mp3 (null si no hubo problema)

    private int posicion;               // en que linea cantable vamos (0, 1, 2...)
    private int actual;                 // numero del siguiente espacio por responder
    private int intentos;
    private int lineasLogradas;         // lineas con espacios completadas sin ayuda (la nota)
    private int lineasSaltadas;
    private boolean lineaConAyuda;      // en la linea actual se uso Show answer
    private int lineaResaltada = -1;
    private boolean sonando, esperando, terminado, grabando;
    private boolean respondiendo;       // true mientras el micrófono escucha un verbo
    private double buscando = -1;       // segundo al que se salto con seek (-1 = ninguno)

    /** Lo llama la pantalla Songs al tocar una tarjeta. */
    public static void abrir(Cancion cancion) {
        elegida = cancion;
        App.mostrar(Pantalla.CANCION);
    }

    @FXML
    private void initialize() {
        respuesta.setVisible(false);     // <-- agrega estas 2 líneas
        respuesta.setManaged(false);     //     antes de cancion = elegida;
        cancion = elegida;
        titulo.setText(cancion.titulo());
        artista.setText(cancion.artista());
        tiempoVerbal.setText("Practice: " + cancion.tiempo().nombre());
        try {
            letra = Letra.cargar(cancion);
        } catch (IOException error) {
            mostrar("The lyrics could not be loaded. " + error.getMessage(), "mensaje-error");
            panelJuego.setDisable(true);
            return;
        }
        cantables = new ArrayList<>();
        for (int i = 0; i < letra.lineas().size(); i++) {
            if (!palabras(letra.lineas().get(i).mostrar(Integer.MAX_VALUE)).isEmpty()) {
                cantables.add(i);
            }
        }
        prepararAudio();
        reiniciar();
    }

    // ---------- La linea actual ----------

    /** Indice (en la letra) de la linea en la que estamos. */
    private int linea() {
        return cantables.get(posicion);
    }

    /** true si a la linea actual todavia le falta algun verbo por escribir. */
    private boolean faltanEspacios() {
        return actual < letra.huecos().size() && letra.huecos().get(actual).linea() == linea();
    }

    private boolean esUltimaLinea() {
        return posicion == cantables.size() - 1;
    }

    /** Lo que se muestra cuando la cancion se detiene en la linea. */
    private void presentarLinea() {
        resaltar(linea());
        if (faltanEspacios()) {
            mostrar("What did you hear? Write the missing verb.", "mensaje-pista");
            Platform.runLater(respuesta::requestFocus);
        } else {
            mostrar("Your turn! Press Sing and sing this line. Then press "
                + (esUltimaLinea() ? "See results." : "Next line."), "mensaje-pista");
        }
        actualizarBotones();
    }

    // ---------- Audio ----------

    private void prepararAudio() {
        URL audio = getClass().getResource("/canciones/" + cancion.id() + "/audio.mp3");
        if (audio == null) {
            return;
        }
        try {
            reproductor = new MediaPlayer(new Media(audio.toExternalForm()));
            reproductor.currentTimeProperty().addListener((propiedad, antes, ahora) -> alAvanzar(ahora.toSeconds()));
            reproductor.setOnEndOfMedia(() -> {
                sonando = false;
                if (!terminado) {
                    esperando = true;
                    presentarLinea();
                }
                actualizarBotones();
            });
            reproductor.setOnError(() -> sinAudio("The audio could not play: " + reproductor.getError()));
        } catch (RuntimeException | LinkageError error) {   // LinkageError: falta javafx.media en --add-modules
            sinAudio("The audio could not play (check javafx.media in launch.json)");
        }
    }

    private void sinAudio(String motivo) {
        detenerAudio();
        reproductor = null;
        sonando = false;
        esperando = true;
        problemaAudio = motivo + ". You can still practice the lyrics.";
        mostrar(problemaAudio, "mensaje-error");
        if (cantables != null && lineas.getChildren().size() > 0) {
            resaltar(linea());
        }
        actualizarBotones();
    }

    /** Cada vez que avanza la cancion: resalta la linea que suena y pausa al terminar la linea actual. */
    private void alAvanzar(double segundos) {
        if (terminado) {
            return;
        }
        double fin = letra.fin(linea());
        if (buscando >= 0) {
            // Despues de un salto (seek) el audio tarda un instante: hasta llegar, se ignora el tiempo viejo.
            if (segundos < buscando - 0.5 || segundos > fin) {
                return;
            }
            buscando = -1;
        }
        int antes = lineaResaltada;
        // Nunca se resalta una linea anterior a la actual (al saltar, el audio empieza un poquito antes).
        resaltar(Math.max(letra.lineaEn(segundos), linea()));
        if (lineaResaltada != antes) {
            actualizarBotones();         // Sing depende de la linea resaltada
        }
        if (!esperando && segundos >= fin) {
            reproductor.pause();
            sonando = false;
            esperando = true;
            presentarLinea();
        }
    }

    @FXML
    void reproducir() {
        if (reproductor == null || terminado || grabando) {
            return;
        }
        if (sonando) {
            reproductor.pause();
            sonando = false;
        } else if (esperando) {
            repetir();
            return;
        } else {
            reproductor.play();
            sonando = true;
            mostrar("Listen carefully. The song stops after each line.", "mensaje-pista");
        }
        actualizarBotones();
    }

    /** Vuelve al inicio de la linea actual para escucharla otra vez. */
    @FXML
    void repetir() {
        if (reproductor == null || terminado || grabando) {
            return;
        }
        irAlInicioDeLinea();
        mostrar("Listen to the line again.", "mensaje-pista");
        actualizarBotones();
    }

    /** Lleva la cancion al inicio de la linea actual y la hace sonar. */
    private void irAlInicioDeLinea() {
        double destino = Math.max(0, letra.lineas().get(linea()).inicio() - 0.3);
        esperando = false;
        buscando = destino;
        reproductor.seek(Duration.seconds(destino));
        reproductor.play();
        sonando = true;
        resaltar(linea());
    }

    private void detenerAudio() {
        if (reproductor != null) {
            reproductor.stop();
            reproductor.dispose();
        }
    }

    // ---------- Escribir los verbos ----------

   @FXML
    void comprobar() {
        if (terminado || grabando || !faltanEspacios()) {
            return;
        }
        if (sonando) {                      // para que el micrófono no escuche la canción
            reproductor.pause();
            sonando = false;
            esperando = true;
        }
        int numero = actual;
        Hueco hueco = letra.huecos().get(numero);

        // Vosk elige entre todas las palabras de la canción, no solo la correcta.
        Set<String> vocabulario = new LinkedHashSet<>();
        for (LineaLetra l : letra.lineas()) {
            vocabulario.addAll(palabras(l.mostrar(Integer.MAX_VALUE)));
        }
        vocabulario.add(hueco.respuesta().toLowerCase(Locale.ROOT));
        List<String> posibles = new ArrayList<>(vocabulario);

        grabando = true;
        respondiendo = true;
        mostrar("Say the missing verb now.", "mensaje-pista");
        actualizarBotones();

        Thread hilo = new Thread(() -> {
            try {
                String oido = ReconocedorVoz.escuchar(posibles, 5);   // escucha 5 segundos
                Platform.runLater(() -> alTerminarRespuesta(numero, oido));
            } catch (Exception | LinkageError error) {
                Platform.runLater(() -> {
                    grabando = false;
                    respondiendo = false;
                    mostrar("The microphone could not start. Check it and try again.", "mensaje-error");
                    actualizarBotones();
                });
            }
        }, "decir-verbo");
        hilo.setDaemon(true);
        hilo.start();
    }

/** Revisa lo que se escuchó y, si es correcto, completa el espacio. */
private void alTerminarRespuesta(int numero, String oido) {
    grabando = false;
    respondiendo = false;
    if (terminado || actual != numero) {
        return;
    }
    List<String> dichas = palabras(oido.replace("[unk]", " "));
    if (dichas.isEmpty()) {             // no se oyó nada: no cuenta como intento
        mostrar("I couldn't hear you. Press Say it and try again.", "mensaje-error");
        actualizarBotones();
        return;
    }
    intentos++;
    if (!contieneRespuesta(letra.huecos().get(numero), dichas)) {
        puntaje.fallo();
        mostrar("I heard \"" + String.join(" ", dichas) + "\". "
            + (intentos >= INTENTOS_PARA_VER_RESPUESTA
                ? "Listen again or press Show answer."
                : "Listen again and retry."), "mensaje-error");
        Animaciones.sacudir(comprobar);
        actualizarBotones();
        return;
    }
    puntaje.acierto(intentos);
    actual++;
    intentos = 0;
    dibujarLetra();
    if (faltanEspacios()) {
        mostrar("Correct! Now say the next missing verb.", "mensaje-correcto");
    } else {
        if (!lineaConAyuda) {
            lineasLogradas++;
        }
        lineaConAyuda = false;
        mostrar("Correct! Now press Sing and sing the whole line.", "mensaje-correcto");
    }
    actualizarBotones();
}

/** Sirve si dices solo el verbo o una frase que lo contenga. */
private boolean contieneRespuesta(Hueco hueco, List<String> dichas) {
    for (int i = 0; i < dichas.size(); i++) {
        for (int j = i + 1; j <= dichas.size(); j++) {
            if (hueco.acepta(String.join(" ", dichas.subList(i, j)))) {
                return true;
            }
        }
    }
    return false;
}
    @FXML
    void mostrarPista() {
        if (terminado || !faltanEspacios()) {
            return;
        }
        String palabra = letra.huecos().get(actual).respuesta();
        mostrar("It starts with \"" + palabra.charAt(0) + "\" and has " + palabra.length() + " letters. "
            + cancion.tiempo().regla(), "mensaje-pista");
    }

    /** Muestra la respuesta pero no avanza: hay que escribirla (o usar Skip line). */
    @FXML
    void verRespuesta() {
        if (terminado || !faltanEspacios() || intentos < INTENTOS_PARA_VER_RESPUESTA) {
            return;
        }
        lineaConAyuda = true;            // esta linea ya no cuenta como lograda
        mostrar("The answer is \"" + letra.huecos().get(actual).respuesta() + "\". Write it to continue.",
            "mensaje-pista");
        Platform.runLater(respuesta::requestFocus);
    }

    // ---------- Pasar de linea ----------

    /**
     * Unico boton para pasar a la siguiente linea:
     *   - linea con verbos sin escribir -> "Skip line": muestra las respuestas y no cuenta para la nota.
     *   - linea lista                   -> "Next line" (o "See results" en la ultima).
     */
    @FXML
    void saltarLinea() {
        if (terminado || grabando) {
            return;
        }
        if (faltanEspacios()) {
            while (faltanEspacios()) {
                actual++;
            }
            puntaje.salto();
            lineasSaltadas++;
            lineaConAyuda = false;
        }
        intentos = 0;
        respuesta.clear();
        dibujarLetra();
        if (esUltimaLinea()) {
            terminar();
            return;
        }
        posicion++;
        if (reproductor != null) {
            irAlInicioDeLinea();         // la cancion salta a la nueva linea, no hay que esperar
            mostrar("Keep listening!", "mensaje-pista");
            actualizarBotones();
        } else {
            presentarLinea();
        }
    }

    // ---------- Cantar ----------

    /** Al hacer clic en una linea ya terminada (con la cancion en pausa) se puede cantar otra vez. */
    private void elegirLinea(int indice) {
        if (terminado || grabando || sonando) {
            return;
        }
        if (!cantables.contains(indice) || indice > linea() || (indice == linea() && faltanEspacios())) {
            mostrar("You can only sing lines you have already reached and completed.", "mensaje-pista");
            return;
        }
        resaltar(indice);
        mostrar("Press Sing and sing it!", "mensaje-pista");
        actualizarBotones();
    }

    /**
     * Graba al estudiante cantando la linea resaltada y cuenta cuantas palabras reconocio.
     * Se aprueba con el 60 % de las palabras (cantando se entiende menos que hablando).
     */
    @FXML
    void cantar() {
        int indice = lineaResaltada;
        if (terminado || grabando || !puedeCantar(indice)) {
            return;
        }
        if (sonando) {
            reproductor.pause();
            sonando = false;
        }
        LineaLetra linea = letra.lineas().get(indice);
        String texto = linea.mostrar(Integer.MAX_VALUE);         // la linea con todos los verbos
        List<String> palabras = palabras(texto);
        // Solo las palabras de esta linea: asi Vosk entiende mejor aunque se cante.
        List<String> posibles = new ArrayList<>(new LinkedHashSet<>(palabras));
        posibles.add(0, String.join(" ", palabras));
        double segundos = Math.min(12, Math.max(4, letra.fin(indice) - linea.inicio() + 3));

        grabando = true;
        mostrar("Sing now: \"" + texto + "\"", "mensaje-pista");
        actualizarBotones();
        Thread hilo = new Thread(() -> {
            try {
                String oido = ReconocedorVoz.escuchar(posibles, segundos);
                Platform.runLater(() -> alTerminarCanto(indice, palabras, oido));
            } catch (Exception | LinkageError error) {
                Platform.runLater(() -> {
                    grabando = false;
                    mostrar("The microphone could not start. Check it and try again.", "mensaje-error");
                    actualizarBotones();
                });
            }
        }, "cantar-linea");
        hilo.setDaemon(true);
        hilo.start();
    }

    /** Se puede cantar una linea ya alcanzada que no tenga verbos pendientes. */
    private boolean puedeCantar(int indice) {
        if (indice < 0 || !cantables.contains(indice) || indice > linea()) {
            return false;
        }
        return indice < linea() || !faltanEspacios();
    }

    private void alTerminarCanto(int indice, List<String> esperadas, String oido) {
        grabando = false;
        if (terminado) {
            return;
        }
        List<String> quedan = new ArrayList<>(palabras(oido));
        int acertadas = 0;
        for (String palabra : esperadas) {
            if (quedan.remove(palabra)) {
                acertadas++;
            }
        }
        String seguir = indice == linea() ? (esUltimaLinea() ? " Press See results." : " Press Next line.") : "";
        if (acertadas >= Math.ceil(esperadas.size() * PARTE_PARA_APROBAR_CANTO)) {
            boolean primeraVez = lineasCantadas.add(indice);
            if (primeraVez) {
                puntaje.pronunciada(Puntaje.XP_PRONUNCIACION);
            }
            lineas.getChildren().get(indice).getStyleClass().add("linea-cantada");
            mostrar("Great singing! " + acertadas + " of " + esperadas.size() + " words"
                + (primeraVez ? " +" + Puntaje.XP_PRONUNCIACION + " XP." : ".") + seguir, "mensaje-correcto");
        } else if (oido.isBlank()) {
            mostrar("I couldn't hear you. Sing a little louder and press Sing again.", "mensaje-error");
        } else {
            mostrar("I understood " + acertadas + " of " + esperadas.size()
                + " words. Try again, a little slower.", "mensaje-error");
        }
        actualizarBotones();
    }

    /** "I'm not half the man" -> [i'm, not, half, the, man] */
    private static List<String> palabras(String texto) {
        List<String> lista = new ArrayList<>();
        for (String parte : texto.toLowerCase(Locale.ROOT).replace('’', '\'').split("[^a-z']+")) {
            String limpia = parte.replaceAll("^'+|'+$", "");
            if (!limpia.isEmpty()) {
                lista.add(limpia);
            }
        }
        return lista;
    }

    // ---------- Pantalla ----------

    @FXML
    void reiniciar() {
        if (reproductor != null) {
            reproductor.stop();
        }
        puntaje.reiniciar();
        lineasCantadas.clear();
        posicion = 0;
        actual = 0;
        intentos = 0;
        lineasLogradas = 0;
        lineasSaltadas = 0;
        lineaConAyuda = false;
        terminado = false;
        sonando = false;
        grabando = false;
        respondiendo = false;     // <-- agrégala aquí
        buscando = -1;
        esperando = reproductor == null;   // sin audio se trabaja de una
        lineaResaltada = -1;
        respuesta.clear();
        panelJuego.setVisible(true);
        panelJuego.setManaged(true);
        panelResultados.setVisible(false);
        panelResultados.setManaged(false);
        dibujarLetra();
        if (reproductor == null) {
            presentarLinea();
            if (problemaAudio != null) {
                mostrar(problemaAudio, "mensaje-error");
            }
        } else {
            resaltar(0);
            mostrar("Press Play. The song stops after each line so you can write and sing it.", "mensaje-pista");
            actualizarBotones();
        }
    }

    private void dibujarLetra() {
        lineas.getChildren().clear();
        for (int i = 0; i < letra.lineas().size(); i++) {
            Label etiqueta = new Label(letra.lineas().get(i).mostrar(actual));
            etiqueta.setWrapText(true);
            etiqueta.getStyleClass().add("linea-letra");
            if (lineasCantadas.contains(i)) {
                etiqueta.getStyleClass().add("linea-cantada");
            }
            int numero = i;
            etiqueta.setOnMouseClicked(evento -> elegirLinea(numero));
            lineas.getChildren().add(etiqueta);
        }
        int resaltada = lineaResaltada;
        lineaResaltada = -1;
        resaltar(resaltada);
    }

    private void resaltar(int indice) {
        if (indice == lineaResaltada || indice < 0 || indice >= lineas.getChildren().size()) {
            return;
        }
        if (lineaResaltada >= 0) {
            lineas.getChildren().get(lineaResaltada).getStyleClass().remove("linea-actual");
        }
        lineas.getChildren().get(indice).getStyleClass().add("linea-actual");
        Animaciones.acierto(lineas.getChildren().get(indice));
        lineaResaltada = indice;
        int total = lineas.getChildren().size();
        desplazamiento.setVvalue(total <= 1 ? 0 : (double) indice / (total - 1));
    }

    private void actualizarBotones() {
        int total = cantables.size();
        progreso.setText(terminado ? "Song complete" : "Line " + (posicion + 1) + " of " + total);
        puntos.setText("XP " + puntaje.xp());
        barraProgreso.setProgress(terminado ? 1 : (double) posicion / total);

        boolean conAudio = reproductor != null;
        reproducir.setVisible(conAudio);
        reproducir.setManaged(conAudio);
        repetir.setVisible(conAudio);
        repetir.setManaged(conAudio);
        reproducir.setText(sonando ? "Pause" : "Play");

        boolean escribir = !terminado && !grabando && faltanEspacios();
        respuesta.setDisable(!escribir);
        comprobar.setDisable(!escribir);
        comprobar.setText(respondiendo ? "Listening..." : "Say it");   // <-- línea nueva
        pista.setDisable(!escribir);
        verRespuesta.setDisable(!escribir || intentos < INTENTOS_PARA_VER_RESPUESTA);

        cantar.setDisable(terminado || grabando || !puedeCantar(lineaResaltada));
        cantar.setText(grabando && !respondiendo ? "Listening..." : "Sing");   // <-- reemplaza la que tenías

        saltar.setDisable(terminado || grabando);
        saltar.setText(faltanEspacios() ? "Skip line" : esUltimaLinea() ? "See results" : "Next line");

        reproducir.setDisable(terminado || grabando);
        repetir.setDisable(terminado || grabando);
    }

    /** Cuantas lineas de la letra tienen al menos un espacio (sobre eso se califica). */
    private int lineasConEspacios() {
        return (int) letra.huecos().stream().map(Hueco::linea).distinct().count();
    }

    private void terminar() {
        terminado = true;
        panelJuego.setVisible(false);
        panelJuego.setManaged(false);
        panelResultados.setVisible(true);
        panelResultados.setManaged(true);
        // La nota es: lineas con espacios completadas sin ayuda / lineas con espacios.
        int total = lineasConEspacios();
        int porcentaje = (int) Math.round(100.0 * lineasLogradas / total);
        resumen.setText(Puntaje.estrellas(porcentaje) + "   " + lineasLogradas + " of " + total
            + " lines (" + porcentaje + "%)");
        String detalle = "Lines completed: " + lineasLogradas
            + "  ·  Skipped: " + lineasSaltadas
            + "  ·  With answer shown: " + (total - lineasLogradas - lineasSaltadas)
            + "  ·  Lines sung: " + lineasCantadas.size() + " of " + cantables.size()
            + "  ·  " + puntaje.xp() + " XP";
        if (Sesion.activa()) {
            try {
                Sesion.progreso().registrarPartida("song-" + cancion.id(), puntaje, total);
                detalle += "\nProgress saved.";
            } catch (IOException error) {
                detalle += "\nYour progress could not be saved.";
            }
        } else {
            detalle += "\nGuest progress is not saved.";
        }
        detalleResultados.setText(detalle);
        actualizarBotones();
        Animaciones.aparecer(resumen, 150);
        if (reproductor != null) {
            esperando = false;           // la cancion sigue sonando hasta el final
            reproductor.play();
            sonando = true;
        }
    }

    private void mostrar(String texto, String estilo) {
        mensaje.setText(texto);
        mensaje.getStyleClass().removeAll("mensaje-correcto", "mensaje-error", "mensaje-pista");
        mensaje.getStyleClass().add(estilo);
        if (estilo.equals("mensaje-correcto")) {
            Animaciones.acierto(mensaje);
        }
    }

    @FXML
    void volver() {
        ReconocedorVoz.detener();
        detenerAudio();
        App.mostrar(Pantalla.CANCIONES);
    }
}
