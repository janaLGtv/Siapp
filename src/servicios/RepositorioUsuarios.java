package servicios;

import app.Rutas;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import modelo.Usuario;

/**
 * Guarda los usuarios en usuarios.txt y los mantiene en memoria en dos HashMap
 * (por nombre y por correo). Buscar un usuario es O(1): no importa si hay
 * 10 o 10 000 usuarios, la busqueda tarda lo mismo. Con una lista habria que
 * recorrerla completa (O(n)).
 */
public final class RepositorioUsuarios {

    private static final RepositorioUsuarios INSTANCIA = new RepositorioUsuarios();

    private final Path archivo;
    private final Map<String, Usuario> porNombre = new HashMap<>();
    private final Map<String, Usuario> porCorreo = new HashMap<>();
    private boolean cargado;

    private RepositorioUsuarios() {
        this(Rutas.archivo("usuarios.txt"));
    }

    // Permite usar otro archivo (util para pruebas).
    RepositorioUsuarios(Path archivo) {
        this.archivo = archivo;
    }

    public static RepositorioUsuarios get() {
        return INSTANCIA;
    }

    /** Copia de los nombres registrados; no expone correos ni datos de acceso. */
    public synchronized List<String> nombres() throws IOException {
        cargarSiHaceFalta();
        return porNombre.values().stream().map(Usuario::nombre).toList();
    }

    public synchronized boolean existeNombre(String nombre) throws IOException {
        cargarSiHaceFalta();
        return porNombre.containsKey(clave(nombre));
    }

    public synchronized boolean existeCorreo(String correo) throws IOException {
        cargarSiHaceFalta();
        return porCorreo.containsKey(clave(correo));
    }

    /** Busca por nombre de usuario o por correo. Devuelve null si no existe. */
    public synchronized Usuario buscar(String nombreOCorreo) throws IOException {
        cargarSiHaceFalta();
        String clave = clave(nombreOCorreo);
        Usuario usuario = porNombre.get(clave);
        return usuario != null ? usuario : porCorreo.get(clave);
    }

    /** Crea el usuario, lo agrega al final de usuarios.txt y a los HashMap. */
    public synchronized Usuario registrar(String nombre, String correo, char[] contrasena)
            throws IOException {
        cargarSiHaceFalta();
        if (porNombre.containsKey(clave(nombre))) {
            throw new IllegalArgumentException("That username is already taken.");
        }
        if (porCorreo.containsKey(clave(correo))) {
            throw new IllegalArgumentException("That email is already registered.");
        }
        String sal = Seguridad.nuevaSal();
        Usuario usuario = new Usuario(nombre, correo.toLowerCase(Locale.ROOT), sal,
            Seguridad.hash(contrasena, sal));

        // Solo se agrega una linea al final: no hace falta reescribir todo el archivo.
        String linea = (necesitaSaltoAntes() ? System.lineSeparator() : "")
            + usuario.aLinea() + System.lineSeparator();
        Files.writeString(archivo, linea, StandardCharsets.UTF_8,
            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        agregarEnMemoria(usuario);
        return usuario;
    }

    /** Devuelve el usuario si la contraseña es correcta, o null si no. */
    public synchronized Usuario autenticar(String nombreOCorreo, char[] contrasena)
            throws IOException {
        Usuario usuario = buscar(nombreOCorreo);
        if (usuario == null) {
            return null;
        }
        return Seguridad.verificar(contrasena, usuario.sal(), usuario.hash()) ? usuario : null;
    }

    private void cargarSiHaceFalta() throws IOException {
        if (cargado) {
            return;
        }
        if (Files.exists(archivo)) {
            for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
                Usuario usuario = Usuario.desdeLinea(linea);
                if (usuario != null) {
                    agregarEnMemoria(usuario);
                } else if (!linea.isBlank() && !linea.startsWith("#")) {
                    System.err.println("usuarios.txt: line ignored (wrong format): " + linea);
                }
            }
        }
        cargado = true;
    }

    private void agregarEnMemoria(Usuario usuario) {
        porNombre.put(clave(usuario.nombre()), usuario);
        porCorreo.put(clave(usuario.correo()), usuario);
    }

    // Si la ultima linea del archivo no termina en salto de linea, hay que agregarlo.
    private boolean necesitaSaltoAntes() throws IOException {
        if (!Files.exists(archivo) || Files.size(archivo) == 0) {
            return false;
        }
        try (RandomAccessFile lector = new RandomAccessFile(archivo.toFile(), "r")) {
            lector.seek(lector.length() - 1);
            int ultimo = lector.read();
            return ultimo != '\n' && ultimo != '\r';
        }
    }

    // Nombres y correos no distinguen mayusculas: "Ana" y "ana" son el mismo usuario.
    private static String clave(String texto) {
        return texto.strip().toLowerCase(Locale.ROOT);
    }
}
