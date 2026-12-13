package modelo;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Una linea de la letra de una cancion.
 *
 * inicio: segundo en el que empieza a sonar (sale de [mm:ss.xx] en letra.lrc).
 * texto:  la linea tal como esta en el archivo, con los espacios marcados entre llaves.
 * huecos: los espacios en blanco de esta linea, en orden.
 */
public record LineaLetra(double inicio, String texto, List<Hueco> huecos) {

    static final Pattern LLAVES = Pattern.compile("\\{([^}]*)\\}");
    private static final String ESPACIO = "_____";

    /**
     * El texto para mostrar en pantalla. Los espacios ya resueltos muestran la respuesta;
     * los demas, una raya. 'resueltos' = cuantos espacios de toda la cancion ya se completaron.
     */
    public String mostrar(int resueltos) {
        Matcher llave = LLAVES.matcher(texto);
        StringBuilder resultado = new StringBuilder();
        int i = 0;
        while (llave.find()) {
            Hueco hueco = huecos.get(i++);
            String reemplazo = hueco.numero() < resueltos ? hueco.respuesta() : ESPACIO;
            llave.appendReplacement(resultado, Matcher.quoteReplacement(reemplazo));
        }
        llave.appendTail(resultado);
        return resultado.toString();
    }
}
