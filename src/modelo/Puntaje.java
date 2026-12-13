package modelo;

import app.Archivos;
import java.util.Properties;

/** Lleva la cuenta de una partida: XP, aciertos, fallos, verbos saltados y pronunciados. */
public class Puntaje {

    public static final int XP_PRIMER_INTENTO = 10;
    public static final int XP_REINTENTO = 5;
    public static final int XP_PRONUNCIACION = 5;

    private int xp;
    private int aciertosPrimerIntento;
    private int intentosIncorrectos;
    private int saltadas;
    private int pronunciadas;

    public void reiniciar() {
        xp = 0;
        aciertosPrimerIntento = 0;
        intentosIncorrectos = 0;
        saltadas = 0;
        pronunciadas = 0;
    }

    /** Respuesta correcta. 'intentos' = cuantas veces lo intento (1 = a la primera). */
    public void acierto(int intentos) {
        if (intentos == 1) {
            aciertosPrimerIntento++;
            xp += XP_PRIMER_INTENTO;
        } else {
            xp += XP_REINTENTO;
        }
    }

    public void fallo() {
        intentosIncorrectos++;
    }

    public void salto() {
        saltadas++;
    }

    /** Dijo bien el verbo por microfono. 'xpExtra' puede ser 0. */
    public void pronunciada(int xpExtra) {
        pronunciadas++;
        xp += xpExtra;
    }

    public int xp() {
        return xp;
    }

    public int aciertosPrimerIntento() {
        return aciertosPrimerIntento;
    }

    public int intentosIncorrectos() {
        return intentosIncorrectos;
    }

    public int saltadas() {
        return saltadas;
    }

    public int pronunciadas() {
        return pronunciadas;
    }

    /** Porcentaje de aciertos al primer intento sobre 'base' verbos (de 0 a 100). */
    public int porcentaje(int base) {
        return base == 0 ? 0 : (int) Math.round(100.0 * aciertosPrimerIntento / base);
    }

    /** 90% o mas = 3 estrellas, 60% o mas = 2, menos = 1. */
    public static String estrellas(int porcentaje) {
        int llenas = porcentaje >= 90 ? 3 : porcentaje >= 60 ? 2 : 1;
        return "★".repeat(llenas) + "☆".repeat(3 - llenas);
    }

    // ---------- Para guardar y retomar una partida en pausa ----------

    public Properties aPropiedades() {
        Properties datos = new Properties();
        datos.setProperty("xp", String.valueOf(xp));
        datos.setProperty("aciertosPrimerIntento", String.valueOf(aciertosPrimerIntento));
        datos.setProperty("intentosIncorrectos", String.valueOf(intentosIncorrectos));
        datos.setProperty("saltadas", String.valueOf(saltadas));
        datos.setProperty("pronunciadas", String.valueOf(pronunciadas));
        return datos;
    }

    public void cargar(Properties datos) {
        xp = Archivos.entero(datos, "xp");
        aciertosPrimerIntento = Archivos.entero(datos, "aciertosPrimerIntento");
        intentosIncorrectos = Archivos.entero(datos, "intentosIncorrectos");
        saltadas = Archivos.entero(datos, "saltadas");
        pronunciadas = Archivos.entero(datos, "pronunciadas");
    }
}
