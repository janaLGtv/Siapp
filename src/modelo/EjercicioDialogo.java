package modelo;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** Una situacion de conversacion con uno o mas turnos conectados. */
public record EjercicioDialogo(String id, String situacion, List<Turno> turnos,
                              TemaFrases tema, String espanol) {

    private static final Pattern DESCONOCIDO = Pattern.compile("\\[\\s*unk\\s*]", Pattern.CASE_INSENSITIVE);
    private static final Map<String, String> CONTRACCIONES = crearContracciones();

    public EjercicioDialogo(String id, String situacion, List<Turno> turnos) {
        this(id, situacion, turnos, null, "");
    }

    public EjercicioDialogo {
        id = textoObligatorio(id, "id");
        situacion = textoObligatorio(situacion, "situacion");
        turnos = List.copyOf(turnos);
        if (turnos.isEmpty()) {
            throw new IllegalArgumentException("El ejercicio " + id + " necesita al menos un turno.");
        }
        if (tema == TemaFrases.TODOS) {
            throw new IllegalArgumentException("Una frase necesita un tema específico.");
        }
        espanol = tema == null ? "" : textoObligatorio(espanol, "texto en español");
    }

    /** Lo que pide la app, las frases que acepta y su siguiente intervención. */
    public record Turno(String enunciado, List<String> respuestas, String pista, String replica,
                        List<String> opciones, List<String> palabras) {

        public Turno {
            enunciado = textoObligatorio(enunciado, "enunciado");
            pista = textoObligatorio(pista, "pista");
            replica = Objects.requireNonNull(replica, "replica").strip();
            respuestas = frasesValidas(respuestas, "respuesta");
            opciones = frasesValidas(opciones, "opcion");
            palabras = frasesValidas(palabras, "palabra");
            if (respuestas.isEmpty()) {
                throw new IllegalArgumentException("El turno necesita al menos una respuesta.");
            }
            if (!opciones.isEmpty() && !palabras.isEmpty()) {
                throw new IllegalArgumentException("El turno puede ofrecer opciones o palabras para ordenar.");
            }
            if (!opciones.isEmpty()) {
                List<String> opcionesNormalizadas = opciones.stream().map(EjercicioDialogo::normalizarTexto).toList();
                List<String> respuestasNormalizadas = respuestas.stream().map(EjercicioDialogo::normalizarTexto).toList();
                if (opciones.size() < 2 || opcionesNormalizadas.stream().distinct().count() != opciones.size()
                        || opcionesNormalizadas.stream().filter(respuestasNormalizadas::contains).count() != 1) {
                    throw new IllegalArgumentException("El reto de elección necesita opciones distintas y una correcta.");
                }
            }
            if (!palabras.isEmpty()) {
                String banco = normalizarTexto(String.join(" ", palabras));
                String esperada = normalizarTexto(respuestas.getFirst());
                if (palabras.size() < 2 || palabras.stream().anyMatch(palabra -> palabra.matches("(?U).*\\s.*"))
                        || !palabrasOrdenadas(banco).equals(palabrasOrdenadas(esperada))
                        || respuestas.stream().map(EjercicioDialogo::normalizarTexto).anyMatch(banco::equals)) {
                    throw new IllegalArgumentException("El banco debe contener las palabras de la frase principal desordenadas.");
                }
            }
        }

        /** Ejemplo que se muestra y se reproduce al escuchar la respuesta. */
        public String respuestaPrincipal() {
            return respuestas.getFirst();
        }

        /** Valida toda la respuesta; una palabra aislada nunca sustituye a la frase. */
        public boolean acepta(String respuesta) {
            String texto = normalizarTexto(respuesta);
            if (texto.isEmpty() || DESCONOCIDO.matcher(texto).find()) {
                return false;
            }
            return respuestas.stream().map(EjercicioDialogo::normalizarTexto).anyMatch(texto::equals);
        }

        /**
         * Frases para la gramatica de voz: originales, expandidas y contraidas.
         * Conserva las variantes explicitas y evita duplicados.
         * La evaluacion final sigue usando acepta().
         */
        public List<String> frasesVoz() {
            LinkedHashSet<String> frases = new LinkedHashSet<>();
            for (String respuesta : respuestas) {
                String expandida = normalizarTexto(respuesta);
                frases.add(prepararTexto(respuesta));
                frases.add(expandida);
                String contraida = expandida;
                for (Map.Entry<String, String> contraccion : CONTRACCIONES.entrySet()) {
                    contraida = reemplazarPalabras(contraida, contraccion.getValue(), contraccion.getKey());
                }
                frases.add(contraida);
            }
            return List.copyOf(frases);
        }
    }

    private static List<String> frasesValidas(List<String> frases, String campo) {
        List<String> copia = new ArrayList<>();
        for (String frase : frases) {
            String valida = textoObligatorio(frase, campo);
            if (normalizarTexto(valida).isBlank() || DESCONOCIDO.matcher(valida).find()) {
                throw new IllegalArgumentException("Texto invalido en el campo " + campo + ".");
            }
            copia.add(valida);
        }
        return List.copyOf(copia);
    }

    /**
     * Unifica mayusculas, espacios, puntuacion y contracciones negativas.
     * No elimina palabras ni negaciones. Conserva [unk] para que se rechace.
     * Las contracciones afirmativas requieren variantes explicitas: "Yes, I am"
     * es una respuesta completa y "Yes, I'm" no lo es.
     */
    public static String normalizarTexto(String texto) {
        String resultado = prepararTexto(texto);
        if (DESCONOCIDO.matcher(resultado).find()) {
            return resultado;
        }
        for (Map.Entry<String, String> contraccion : CONTRACCIONES.entrySet()) {
            resultado = reemplazarPalabras(resultado, contraccion.getKey(), contraccion.getValue());
        }
        return reemplazarPalabras(resultado, "cannot", "can not");
    }

    private static List<String> palabrasOrdenadas(String texto) {
        return Arrays.stream(texto.split(" ")).sorted().toList();
    }

    private static String prepararTexto(String texto) {
        if (texto == null) {
            return "";
        }
        String resultado = Normalizer.normalize(texto, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('\u2018', '\'').replace('\u2019', '\'')
                .replace('\u02bc', '\'').replace('`', '\'')
                .replaceAll("(?U)\\s+", " ").strip();
        if (DESCONOCIDO.matcher(resultado).find()) {
            return resultado;
        }
        // Vosk no entrega comas ni puntos. Se mantienen los apostrofes internos.
        return resultado.replaceAll("[\\p{P}&&[^']]+", " ")
                .replaceAll("(?U)\\s+", " ").strip()
                .replaceAll("^'+|'+$", "").strip();
    }

    private static String reemplazarPalabras(String texto, String origen, String destino) {
        return texto.replaceAll("(?<![\\p{L}\\p{N}'])" + Pattern.quote(origen)
                + "(?![\\p{L}\\p{N}'])", destino);
    }

    private static String textoObligatorio(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El campo " + campo + " no puede estar vacio.");
        }
        return texto.strip();
    }

    private static Map<String, String> crearContracciones() {
        Map<String, String> formas = new LinkedHashMap<>();
        formas.put("won't", "will not");
        formas.put("can't", "can not");
        formas.put("shan't", "shall not");
        for (String verbo : List.of("do", "does", "did", "is", "are", "was", "were",
                "have", "has", "had", "would", "should", "could", "must", "need")) {
            formas.put(verbo + "n't", verbo + " not");
        }
        return java.util.Collections.unmodifiableMap(formas);
    }
}
