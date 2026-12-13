package modelo;

/** Temas de Common phrases y la selección que mezcla todos los temas. */
public enum TemaFrases {
    TODOS("all", "All topics"),
    SALUDOS("greetings", "Greetings & farewells"),
    AGRADECIMIENTOS("thanks", "Thanks & apologies"),
    AYUDA("help", "Asking for help & clarification"),
    COTIDIANAS("everyday", "Everyday situations"),
    BASICA("basic", "Basic conversation");

    private final String id;
    private final String nombre;

    TemaFrases(String id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public String id() {
        return id;
    }

    public String nombre() {
        return nombre;
    }

    public static TemaFrases desdeId(String id) {
        for (TemaFrases tema : values()) {
            if (tema.id.equals(id)) {
                return tema;
            }
        }
        throw new IllegalArgumentException("Tema desconocido: " + id);
    }
}
