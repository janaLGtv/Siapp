package voz;

import java.io.IOException;
import java.util.Locale;

/**
 * Pronuncia palabras en ingles con la voz Zira de Windows (System.Speech),
 * llamada a traves de PowerShell. No necesita librerias externas.
 */
public final class Pronunciador {

    private static final String VOZ = "Microsoft Zira Desktop";
    // Velocidad: -10 (muy lento) a 10 (muy rapido). -2 es un poco lento, bueno para aprender.
    private static final int VELOCIDAD = -2;

    private static Process procesoActual;

    private Pronunciador() {
    }

    /**
     * Dice el texto sin bloquear la ventana.
     * Devuelve false si no se pudo (por ejemplo, si no es Windows).
     */
    public static synchronized boolean decir(String texto) {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            return false;
        }
        detener();
        String comando = "Add-Type -AssemblyName System.Speech; "
            + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
            // Si Zira no existe, usa la voz predeterminada de Windows en vez de fallar.
            + "try { $s.SelectVoice('" + VOZ + "') } catch { }; "
            + "$s.Rate = " + VELOCIDAD + "; "
            + "$s.Speak('" + texto.replace("'", "''") + "')";
        try {
            procesoActual = new ProcessBuilder("powershell.exe", "-NoProfile",
                "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", comando)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
            return true;
        } catch (IOException error) {
            error.printStackTrace();
            return false;
        }
    }

    /** Corta la pronunciacion que este sonando. */
    public static synchronized void detener() {
        if (procesoActual != null && procesoActual.isAlive()) {
            procesoActual.destroy();
        }
        procesoActual = null;
    }
}
