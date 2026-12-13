package voz;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.TargetDataLine;
import org.vosk.Recognizer;

/**
 * Captura de voz de una pantalla de dialogos. Llamar preparar y escuchar fuera
 * del hilo de JavaFX. Cada instancia cancela solamente su propia grabacion;
 * el modelo de Vosk se comparte con las otras actividades y no se cierra aqui.
 */
public final class AudioDialogos implements ServicioAudioDialogos {

    private static final float FRECUENCIA = 16000f;
    private static final double MAX_SEGUNDOS = 12;
    private static final int BYTES_BLOQUE = 3200; // 100 ms, mono, PCM de 16 bits
    private static final double MIN_RMS = 0.01;
    private static final Pattern TEXTO = Pattern.compile(
        "\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final Object cerrojo = new Object();
    private Operacion activa;
    private boolean cerrado;

    private static final class Operacion {
        final Thread hilo = Thread.currentThread();
        volatile boolean cancelada;
        volatile TargetDataLine microfono;
    }

    @Override
    public void preparar() throws IOException {
        synchronized (cerrojo) {
            comprobarAbierto();
        }
        ReconocedorVoz.modelo();
        synchronized (cerrojo) {
            comprobarAbierto();
        }
    }

    /**
     * Devuelve texto reconocido, incluido cualquier [unk], o vacio si no hubo
     * suficiente energia. alEscuchar se ejecuta en este mismo hilo despues
     * de iniciar el microfono; una interfaz JavaFX debe usar Platform.runLater.
     * cancelar interrumpe esta llamada con InterruptedException. La instancia
     * puede volver a usarse cuando la llamada anterior haya terminado.
     */
    @Override
    public String escuchar(List<String> frases, double segundos, Runnable alEscuchar)
            throws Exception {
        Objects.requireNonNull(alEscuchar, "alEscuchar");
        if (!Double.isFinite(segundos) || segundos <= 0) {
            throw new IllegalArgumentException("La duracion debe ser positiva y finita.");
        }
        String vocabulario = gramatica(frases);
        double duracion = Math.min(segundos, MAX_SEGUNDOS);
        Operacion operacion;
        synchronized (cerrojo) {
            comprobarAbierto();
            if (activa != null) {
                throw new IllegalStateException("Ya hay una grabacion en curso.");
            }
            activa = operacion = new Operacion();
        }

        try {
            comprobarCancelacion(operacion);
            var modelo = ReconocedorVoz.modelo();
            comprobarCancelacion(operacion);
            try (Recognizer reconocedor = new Recognizer(modelo, FRECUENCIA, vocabulario)) {
                AudioFormat formato = new AudioFormat(FRECUENCIA, 16, 1, true, false);
                TargetDataLine microfono = AudioSystem.getTargetDataLine(formato);
                // Publicar antes de abrir permite que cancelar cierre una lectura
                // bloqueada. Si la apertura termina despues de cancelar, la
                // comprobacion siguiente evita arrancar y finally vuelve a cerrar.
                operacion.microfono = microfono;
                comprobarCancelacion(operacion);
                microfono.open(formato);
                comprobarCancelacion(operacion);
                microfono.start();
                long limite = System.nanoTime() + (long) (duracion * 1_000_000_000L);
                comprobarCancelacion(operacion);
                alEscuchar.run();

                byte[] buffer = new byte[BYTES_BLOQUE];
                int bloquesConVoz = 0;
                int bytesRestantes = Math.max(2, (int) (duracion * FRECUENCIA) * 2);
                while (bytesRestantes > 0 && System.nanoTime() < limite) {
                    comprobarCancelacion(operacion);
                    int cantidad = Math.min(buffer.length, bytesRestantes);
                    int leidos = microfono.read(buffer, 0, cantidad);
                    comprobarCancelacion(operacion);
                    if (leidos <= 0) {
                        break;
                    }
                    bytesRestantes -= leidos;
                    if (rms(buffer, leidos) >= MIN_RMS) {
                        bloquesConVoz++;
                    }
                    if (reconocedor.acceptWaveForm(buffer, leidos)) {
                        String texto = extraerTexto(reconocedor.getResult());
                        if (!texto.isBlank()) {
                            comprobarCancelacion(operacion);
                            return bloquesConVoz >= 2 ? texto : "";
                        }
                    }
                }
                comprobarCancelacion(operacion);
                String texto = extraerTexto(reconocedor.getFinalResult());
                comprobarCancelacion(operacion);
                return bloquesConVoz >= 2 ? texto : "";
            }
        } catch (Exception error) {
            if (operacion.cancelada || Thread.currentThread().isInterrupted()) {
                if (error instanceof InterruptedException interrupcion) {
                    throw interrupcion;
                }
                InterruptedException interrupcion = new InterruptedException("Grabacion cancelada.");
                interrupcion.initCause(error);
                throw interrupcion;
            }
            throw error;
        } finally {
            cerrarLinea(operacion.microfono);
            synchronized (cerrojo) {
                if (activa == operacion) {
                    activa = null;
                }
            }
        }
    }

    @Override
    public void cancelar() {
        TargetDataLine microfono;
        synchronized (cerrojo) {
            microfono = cancelarActiva();
        }
        cerrarLinea(microfono);
    }

    /** Cierre definitivo e idempotente; no libera el modelo compartido. */
    @Override
    public void close() {
        TargetDataLine microfono;
        synchronized (cerrojo) {
            cerrado = true;
            microfono = cancelarActiva();
        }
        cerrarLinea(microfono);
    }

    // Se llama con cerrojo tomado. Interrumpir aqui evita alcanzar por error
    // la siguiente tarea si el executor reutiliza el mismo hilo.
    private TargetDataLine cancelarActiva() {
        if (activa == null) {
            return null;
        }
        activa.cancelada = true;
        activa.hilo.interrupt();
        return activa.microfono;
    }

    private void comprobarAbierto() {
        if (cerrado) {
            throw new IllegalStateException("El servicio de audio esta cerrado.");
        }
    }

    private static void comprobarCancelacion(Operacion operacion) throws InterruptedException {
        if (operacion.cancelada || Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Grabacion cancelada.");
        }
    }

    private static void cerrarLinea(TargetDataLine microfono) {
        if (microfono != null) {
            try {
                microfono.close(); // tambien detiene la linea y desbloquea read
            } catch (RuntimeException ignorado) {
                // Puede haber sido cerrada simultaneamente por cancelar/finally.
            }
        }
    }

    private static double rms(byte[] audio, int longitud) {
        int muestras = longitud / 2;
        if (muestras == 0) {
            return 0;
        }
        double suma = 0;
        for (int i = 0; i + 1 < longitud; i += 2) {
            short muestra = (short) ((audio[i] & 0xff) | (audio[i + 1] << 8));
            double normalizada = muestra / 32768.0;
            suma += normalizada * normalizada;
        }
        return Math.sqrt(suma / muestras);
    }

    private static String gramatica(List<String> frases) {
        Objects.requireNonNull(frases, "frases");
        LinkedHashSet<String> unicas = new LinkedHashSet<>();
        for (String frase : List.copyOf(frases)) {
            String texto = frase.strip().toLowerCase(Locale.ROOT);
            if (!texto.isEmpty()) {
                unicas.add(texto);
            }
        }
        unicas.add("[unk]");
        return unicas.stream().map(AudioDialogos::cadenaJson)
            .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    }

    private static String cadenaJson(String texto) {
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            switch (caracter) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (caracter < 0x20) {
                        json.append(String.format(Locale.ROOT, "\\u%04x", (int) caracter));
                    } else {
                        json.append(caracter);
                    }
                }
            }
        }
        return json.append('"').toString();
    }

    private static String extraerTexto(String resultadoJson) throws IOException {
        Matcher coincidencia = TEXTO.matcher(resultadoJson);
        if (!coincidencia.find()) {
            return "";
        }
        String escapado = coincidencia.group(1);
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < escapado.length(); i++) {
            char caracter = escapado.charAt(i);
            if (caracter != '\\') {
                texto.append(caracter);
                continue;
            }
            if (++i >= escapado.length()) {
                throw new IOException("Respuesta JSON de voz incompleta.");
            }
            switch (escapado.charAt(i)) {
                case '"' -> texto.append('"');
                case '\\' -> texto.append('\\');
                case '/' -> texto.append('/');
                case 'b' -> texto.append('\b');
                case 'f' -> texto.append('\f');
                case 'n' -> texto.append('\n');
                case 'r' -> texto.append('\r');
                case 't' -> texto.append('\t');
                case 'u' -> {
                    if (i + 4 >= escapado.length()) {
                        throw new IOException("Escape Unicode incompleto en respuesta de voz.");
                    }
                    try {
                        texto.append((char) Integer.parseInt(escapado.substring(i + 1, i + 5), 16));
                    } catch (NumberFormatException error) {
                        throw new IOException("Escape Unicode invalido en respuesta de voz.", error);
                    }
                    i += 4;
                }
                default -> throw new IOException("Escape JSON invalido en respuesta de voz.");
            }
        }
        return texto.toString().strip().toLowerCase(Locale.ROOT);
    }
}
