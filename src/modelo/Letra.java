package modelo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La letra de una cancion, leida de src/canciones/<id>/letra.lrc
 *
 * Formato de cada linea:   [mm:ss.xx] texto de la linea con el {verbo} entre llaves
 *   [00:12.50] Yesterday I {walked} to school and {learned|learnt} a lot
 * Las lineas vacias, las que empiezan con # y las etiquetas como [ar:Artista] se ignoran.
 */
public record Letra(List<LineaLetra> lineas, List<Hueco> huecos) {

    private static final Pattern TIEMPO = Pattern.compile("^\\[(\\d+):(\\d+(?:[.:]\\d+)?)\\]\\s*(.*)$");
    private static final String MARCA_INVISIBLE = String.valueOf((char) 0xFEFF);

    public static String ruta(Cancion cancion) {
        return "/canciones/" + cancion.id() + "/letra.lrc";
    }

    /** true si la cancion ya tiene su letra.lrc (si no, la tarjeta dice "coming soon"). */
    public static boolean existe(Cancion cancion) {
        return Letra.class.getResource(ruta(cancion)) != null;
    }

    public static Letra cargar(Cancion cancion) throws IOException {
        InputStream entrada = Letra.class.getResourceAsStream(ruta(cancion));
        if (entrada == null) {
            throw new IOException("File not found: src" + ruta(cancion));
        }
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            return leer(lector.lines().toList(), ruta(cancion));
        }
    }

    /** Separado de cargar() para poder probarlo con texto directo. */
    static Letra leer(List<String> renglones, String nombreArchivo) throws IOException {
        List<LineaLetra> lineas = new ArrayList<>();
        List<Hueco> huecos = new ArrayList<>();
        for (int n = 0; n < renglones.size(); n++) {
            String renglon = renglones.get(n).replace(MARCA_INVISIBLE, "").strip();
            if (renglon.isEmpty() || renglon.startsWith("#")) {
                continue;
            }
            Matcher partes = TIEMPO.matcher(renglon);
            if (!partes.matches()) {
                if (renglon.startsWith("[")) {
                    continue;   // etiqueta como [ar:Artista] o [ti:Titulo]
                }
                throw new IOException(nombreArchivo + ", line " + (n + 1)
                    + ": it must start with the time, like [00:12.50]");
            }
            double inicio = Integer.parseInt(partes.group(1)) * 60
                + Double.parseDouble(partes.group(2).replace(':', '.'));
            String texto = partes.group(3);

            List<Hueco> deEstaLinea = new ArrayList<>();
            Matcher llave = LineaLetra.LLAVES.matcher(texto);
            while (llave.find()) {
                List<String> respuestas = Arrays.stream(llave.group(1).split("\\|"))
                    .map(String::strip).filter(r -> !r.isEmpty()).toList();
                if (respuestas.isEmpty()) {
                    throw new IOException(nombreArchivo + ", line " + (n + 1) + ": empty {} without an answer");
                }
                Hueco hueco = new Hueco(huecos.size(), lineas.size(), respuestas);
                huecos.add(hueco);
                deEstaLinea.add(hueco);
            }
            lineas.add(new LineaLetra(inicio, texto, List.copyOf(deEstaLinea)));
        }
        if (huecos.isEmpty()) {
            throw new IOException(nombreArchivo + ": mark at least one verb with {braces}");
        }
        for (int i = 1; i < lineas.size(); i++) {
            if (lineas.get(i).inicio() < lineas.get(i - 1).inicio()) {
                throw new IOException(nombreArchivo + ": the times must go in order (check \""
                    + lineas.get(i).texto() + "\")");
            }
        }
        return new Letra(List.copyOf(lineas), List.copyOf(huecos));
    }

    /** Segundo en el que termina la linea: cuando empieza la siguiente (o 4 s despues si es la ultima). */
    public double fin(int linea) {
        return linea + 1 < lineas.size() ? lineas.get(linea + 1).inicio() : lineas.get(linea).inicio() + 4;
    }

    /** La linea que suena en ese segundo (-1 antes de la primera). */
    public int lineaEn(double segundos) {
        int actual = -1;
        for (int i = 0; i < lineas.size() && lineas.get(i).inicio() <= segundos; i++) {
            actual = i;
        }
        return actual;
    }
}
