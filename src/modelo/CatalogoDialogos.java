package modelo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import modelo.EjercicioDialogo.Turno;

/** Carga los ejercicios de conversacion desde recursos TSV incluidos en la app. */
public final class CatalogoDialogos {
    private static final int ESCENAS_POR_NIVEL = 10;

    private CatalogoDialogos() {
    }

    public static List<EjercicioDialogo> cargar(String actividad, Dificultad dificultad) {
        return cargar(actividad, dificultad, TemaFrases.TODOS);
    }

    public static List<EjercicioDialogo> cargar(String actividad, Dificultad dificultad, TemaFrases temaSeleccionado) {
        Objects.requireNonNull(actividad, "actividad");
        Objects.requireNonNull(dificultad, "dificultad");
        Objects.requireNonNull(temaSeleccionado, "tema seleccionado");
        String prefijo = switch (actividad) {
            case "Questions/Answers" -> "questions";
            case "Common phrases" -> "phrases";
            default -> throw new IllegalArgumentException("Actividad de conversacion desconocida: " + actividad);
        };
        boolean preguntas = prefijo.equals("questions");
        if (!preguntas && dificultad != Dificultad.EASY) {
            throw new IllegalArgumentException("Common phrases solo ofrece Easy.");
        }
        if (preguntas && temaSeleccionado != TemaFrases.TODOS) {
            throw new IllegalArgumentException("Solo Common phrases ofrece temas.");
        }
        String recurso = "/actividades/" + prefijo + "_" + dificultad.name().toLowerCase(Locale.ROOT) + ".tsv";
        InputStream entrada = CatalogoDialogos.class.getResourceAsStream(recurso);
        if (entrada == null) {
            throw new IllegalStateException("No se encontro el catalogo " + recurso + ".");
        }
        List<EjercicioDialogo> ejercicios = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            String linea;
            int numero = 0;
            while ((linea = lector.readLine()) != null) {
                numero++;
                if (numero == 1 && linea.startsWith("\uFEFF")) {
                    linea = linea.substring(1);
                }
                if (linea.isBlank() || linea.stripLeading().startsWith("#")) {
                    continue;
                }
                String[] campos = linea.split("\\t", -1);
                boolean columnasValidas = preguntas ? campos.length == 14 : campos.length == 10 || campos.length == 11;
                if (!columnasValidas) {
                    String columnas = preguntas ? "14" : "10 u 11";
                    throw error(recurso, numero, "Se esperaban " + columnas + " columnas separadas por tabulaciones.");
                }
                EjercicioDialogo ejercicio;
                try {
                    ejercicio = preguntas
                            ? new EjercicioDialogo(campos[0], campos[1], leerPreguntas(campos))
                            : leerFrase(campos, temaSeleccionado);
                } catch (IllegalArgumentException | NullPointerException ex) {
                    throw error(recurso, numero, ex.getMessage());
                }
                if (!ids.add(ejercicio.id())) {
                    throw error(recurso, numero, "Id repetido: " + ejercicio.id());
                }
                if (temaSeleccionado == TemaFrases.TODOS || temaSeleccionado == ejercicio.tema()) {
                    ejercicios.add(ejercicio);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer el catalogo " + recurso + ".", ex);
        }
        if (ejercicios.isEmpty()) {
            throw new IllegalStateException("El catalogo " + recurso + " no contiene ejercicios.");
        }
        if (preguntas && ejercicios.size() != ESCENAS_POR_NIVEL) {
            throw new IllegalStateException("El catalogo " + recurso + " debe contener " + ESCENAS_POR_NIVEL + " escenas.");
        }
        return List.copyOf(ejercicios);
    }

    private static List<Turno> leerPreguntas(String[] campos) {
        if (campos[10].equals(campos[12])) {
            throw new IllegalArgumentException("La escena necesita un reto de elección y uno de orden.");
        }
        return List.of(
                leerReto(campos[10], campos[2], separar(campos[3]), campos[4],
                        replicaObligatoria(campos[5]), separar(campos[11])),
                leerReto(campos[12], campos[6], separar(campos[7]), campos[8], campos[9], separar(campos[13])));
    }

    private static EjercicioDialogo leerFrase(String[] campos, TemaFrases temaSeleccionado) {
        List<String> piezas = separar(campos[7]);
        List<String> respuestas = separar(campos[4]);
        String replica = replicaObligatoria(campos[6]);
        TemaFrases tema = TemaFrases.desdeId(campos[8]);
        Turno mixto = leerReto(campos[2], campos[3], respuestas, campos[5], replica, piezas);
        Turno turno = mixto;
        if (campos.length == 11 && !campos[10].isBlank()) {
            if (mixto.opciones().isEmpty()) {
                throw new IllegalArgumentException("El banco por tema solo se usa con un reto de elección en All topics.");
            }
            Turno porTema = new Turno(campos[3], respuestas, campos[5], replica, List.of(), separar(campos[10]));
            if (temaSeleccionado == tema) {
                turno = porTema;
            }
        }
        return new EjercicioDialogo(campos[0], campos[1], List.of(turno), tema, campos[9]);
    }

    private static Turno leerReto(String tipo, String enunciado, List<String> respuestas, String pista,
                                 String replica, List<String> piezas) {
        return switch (tipo) {
            case "choice" -> new Turno(enunciado, respuestas, pista, replica, piezas, List.of());
            case "order" -> new Turno(enunciado, respuestas, pista, replica, List.of(), piezas);
            default -> throw new IllegalArgumentException("Tipo de reto desconocido: " + tipo);
        };
    }

    private static String replicaObligatoria(String replica) {
        if (replica.isBlank()) {
            throw new IllegalArgumentException("Falta la réplica de la app.");
        }
        return replica;
    }

    private static List<String> separar(String texto) {
        return List.of(texto.split("\\|\\|", -1));
    }

    private static IllegalStateException error(String recurso, int linea, String detalle) {
        return new IllegalStateException("Catalogo invalido " + recurso + ", linea " + linea + ": " + detalle);
    }
}
