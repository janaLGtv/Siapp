package modelo;

/**
 * Sujetos de las oraciones de Sentences. Cada uno sabe que auxiliar le corresponde:
 * I am / she is / they are, I was / they were, she has / they have.
 */
public enum Sujeto {
    I("I"), YOU("You"), HE("He"), SHE("She"), WE("We"), THEY("They");

    // Orden en que aparecen en las preguntas, para que haya variedad.
    private static final Sujeto[] ORDEN = {I, SHE, THEY, HE, WE, YOU};

    private final String texto;

    Sujeto(String texto) {
        this.texto = texto;
    }

    public String texto() {
        return texto;
    }

    /** He y She: llevan "plays", "is", "has". */
    public boolean terceraPersona() {
        return this == HE || this == SHE;
    }

    /** We y They: se muestran con las imagenes de dos personas (dosUser). */
    public boolean plural() {
        return this == WE || this == THEY;
    }

    /** am / is / are */
    public String bePresente() {
        return this == I ? "am" : terceraPersona() ? "is" : "are";
    }

    /** was / were */
    public String bePasado() {
        return this == I || terceraPersona() ? "was" : "were";
    }

    /** have / has */
    public String have() {
        return terceraPersona() ? "has" : "have";
    }

    /** El sujeto de la pregunta numero 'indice' (0, 1, 2...). */
    public static Sujeto paraPregunta(int indice) {
        return ORDEN[indice % ORDEN.length];
    }
}
