package voz;

import app.Rutas;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

/**
 * Escucha el microfono y reconoce una palabra en ingles con Vosk.
 * Usa la carpeta modelos/vosk-model-small-en-us-0.15 del proyecto.
 */
public final class ReconocedorVoz {

    private static final float FRECUENCIA = 16000f;
    private static final Path CARPETA_MODELO =
        Rutas.archivo("modelos", "vosk-model-small-en-us-0.15");
    private static final Pattern TEXTO = Pattern.compile("\"text\"\\s*:\\s*\"([^\"]*)\"");

    private static volatile Model modelo;
    private static volatile boolean grabando;

    private ReconocedorVoz() {
    }

    /** true si el modelo ya esta cargado y se puede grabar sin esperar. */
    public static boolean listo() {
        return modelo != null;
    }

    /** Carga el modelo una sola vez (tarda 1-2 segundos la primera vez). */
    public static synchronized Model modelo() throws IOException {
        if (modelo == null) {
            if (!Files.isDirectory(CARPETA_MODELO)) {
                throw new IOException("Speech model not found: " + CARPETA_MODELO);
            }
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            modelo = new Model(CARPETA_MODELO.toString());
        }
        return modelo;
    }

    /**
     * Graba como maximo 'segundos' y devuelve lo que entendio, en minusculas.
     * Se detiene antes si la persona termina de hablar.
     * Bloquea el hilo: llamarlo siempre fuera del hilo de JavaFX.
     */
    public static String escuchar(List<String> palabrasPosibles, double segundos)
            throws IOException, LineUnavailableException {
        AudioFormat formato = new AudioFormat(FRECUENCIA, 16, 1, true, false);
        grabando = true;
        try (Recognizer reconocedor = new Recognizer(modelo(), FRECUENCIA,
                 gramatica(palabrasPosibles));
             TargetDataLine microfono = AudioSystem.getTargetDataLine(formato)) {
            microfono.open(formato);
            microfono.start();
            byte[] buffer = new byte[4096];
            long limite = System.currentTimeMillis() + (long) (segundos * 1000);
            String texto = "";
            while (grabando && texto.isEmpty() && System.currentTimeMillis() < limite) {
                int leidos = microfono.read(buffer, 0, buffer.length);
                if (leidos > 0 && reconocedor.acceptWaveForm(buffer, leidos)) {
                    texto = extraerTexto(reconocedor.getResult());
                }
            }
            microfono.stop();
            return texto.isEmpty() ? extraerTexto(reconocedor.getFinalResult()) : texto;
        } finally {
            grabando = false;
        }
    }

    /** Corta una grabacion en curso (por ejemplo, al salir de la pantalla). */
    public static void detener() {
        grabando = false;
    }

    // Limita el reconocimiento a los verbos del nivel; "[unk]" = cualquier otra cosa.
    private static String gramatica(List<String> palabras) {
        StringBuilder json = new StringBuilder("[");
        for (String palabra : palabras) {
            json.append('"').append(palabra.toLowerCase(Locale.ROOT)).append("\", ");
        }
        return json.append("\"[unk]\"]").toString();
    }

    private static String extraerTexto(String resultadoJson) {
        Matcher m = TEXTO.matcher(resultadoJson);
        String texto = m.find() ? m.group(1) : "";
        return texto.replace("[unk]", "").strip().toLowerCase(Locale.ROOT);
    }
}
