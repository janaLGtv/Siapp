package app;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Todas las animaciones de la app en un solo lugar.
 *
 *   entrarPantalla  -> al cambiar de pantalla: aparece suave y sube un poco.
 *   entrarTarjeta   -> al pasar a la siguiente pregunta: la imagen entra desde la derecha.
 *   acierto         -> respuesta correcta: "salta" (se agranda y vuelve).
 *   sacudir         -> respuesta incorrecta: se mueve de lado a lado.
 *   pulso           -> llamar la atencion sobre un boton que se acaba de habilitar.
 *   aparecer        -> resultados: crece desde chico, con un pequeño rebote.
 *   alPasarMouse    -> la tarjeta se agranda un poco al pasar el mouse.
 *
 * Si una animacion empieza cuando la anterior del mismo elemento no termino,
 * la anterior se corta y el elemento vuelve a su lugar (asi nunca queda torcido).
 */
public final class Animaciones {

    private static final String CLAVE = "siapp-animacion";

    private Animaciones() {
    }

    public static void entrarPantalla(Node pantalla) {
        detener(pantalla);
        pantalla.setOpacity(0);
        pantalla.setTranslateY(14);
        FadeTransition aparecer = new FadeTransition(Duration.millis(260), pantalla);
        aparecer.setToValue(1);
        TranslateTransition subir = new TranslateTransition(Duration.millis(260), pantalla);
        subir.setToY(0);
        subir.setInterpolator(Interpolator.EASE_OUT);
        reproducir(pantalla, new ParallelTransition(aparecer, subir));
    }

    public static void entrarTarjeta(Node nodo) {
        detener(nodo);
        nodo.setOpacity(0);
        nodo.setTranslateX(40);
        FadeTransition aparecer = new FadeTransition(Duration.millis(280), nodo);
        aparecer.setToValue(1);
        TranslateTransition deslizar = new TranslateTransition(Duration.millis(280), nodo);
        deslizar.setToX(0);
        deslizar.setInterpolator(Interpolator.EASE_OUT);
        reproducir(nodo, new ParallelTransition(aparecer, deslizar));
    }

    public static void acierto(Node nodo) {
        detener(nodo);
        ScaleTransition crecer = new ScaleTransition(Duration.millis(140), nodo);
        crecer.setToX(1.12);
        crecer.setToY(1.12);
        crecer.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition volver = new ScaleTransition(Duration.millis(180), nodo);
        volver.setToX(1);
        volver.setToY(1);
        volver.setInterpolator(Interpolator.EASE_IN);
        reproducir(nodo, new SequentialTransition(crecer, volver));
    }

    public static void sacudir(Node nodo) {
        detener(nodo);
        TranslateTransition sacudida = new TranslateTransition(Duration.millis(55), nodo);
        sacudida.setFromX(0);
        sacudida.setByX(9);
        sacudida.setCycleCount(6);
        sacudida.setAutoReverse(true);
        sacudida.setOnFinished(evento -> nodo.setTranslateX(0));
        reproducir(nodo, sacudida);
    }

    public static void pulso(Node nodo) {
        detener(nodo);
        ScaleTransition pulso = new ScaleTransition(Duration.millis(150), nodo);
        pulso.setToX(1.08);
        pulso.setToY(1.08);
        pulso.setAutoReverse(true);
        pulso.setCycleCount(2);
        reproducir(nodo, pulso);
    }

    /** 'esperaMs' sirve para que varios elementos aparezcan uno tras otro. */
    public static void aparecer(Node nodo, int esperaMs) {
        detener(nodo);
        nodo.setOpacity(0);
        nodo.setScaleX(0.4);
        nodo.setScaleY(0.4);
        FadeTransition visible = new FadeTransition(Duration.millis(300), nodo);
        visible.setToValue(1);
        ScaleTransition crecer = new ScaleTransition(Duration.millis(300), nodo);
        crecer.setToX(1.08);
        crecer.setToY(1.08);
        crecer.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition asentar = new ScaleTransition(Duration.millis(140), nodo);
        asentar.setToX(1);
        asentar.setToY(1);
        SequentialTransition todo = new SequentialTransition(
            new ParallelTransition(visible, crecer), asentar);
        todo.setDelay(Duration.millis(esperaMs));
        reproducir(nodo, todo);
    }

    public static void alPasarMouse(Node nodo) {
        nodo.setOnMouseEntered(evento -> escalar(nodo, 1.04));
        nodo.setOnMouseExited(evento -> escalar(nodo, 1));
    }

    private static void escalar(Node nodo, double tamano) {
        ScaleTransition cambio = new ScaleTransition(Duration.millis(140), nodo);
        cambio.setToX(tamano);
        cambio.setToY(tamano);
        reproducir(nodo, cambio);
    }

    // Corta la animacion anterior del elemento y lo deja en su lugar, tamaño y opacidad normales.
    private static void detener(Node nodo) {
        cortarAnterior(nodo);
        nodo.setTranslateX(0);
        nodo.setTranslateY(0);
        nodo.setScaleX(1);
        nodo.setScaleY(1);
        nodo.setOpacity(1);
    }

    private static void cortarAnterior(Node nodo) {
        if (nodo.getProperties().get(CLAVE) instanceof Animation corriendo) {
            corriendo.stop();
        }
    }

    private static void reproducir(Node nodo, Animation animacion) {
        cortarAnterior(nodo);   // el mouse puede entrar y salir rapido
        nodo.getProperties().put(CLAVE, animacion);
        animacion.play();
    }
}