package voz;

import java.io.IOException;
import java.util.List;

/** Captura de voz que permite probar las actividades sin abrir el micrófono. */
public interface ServicioAudioDialogos extends AutoCloseable {
    void preparar() throws IOException;
    String escuchar(List<String> frases, double segundos, Runnable alEscuchar) throws Exception;
    void cancelar();
    @Override void close();
}
