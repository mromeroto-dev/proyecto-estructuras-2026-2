package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Pila;
import estructuras.modelo.Clase;
import estructuras.modelo.Especial;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Pasaporte;
import java.time.LocalDate;
import java.util.Random;

/**
 * Alguien a quien Atigrardo pide dejar pasar, como está en una sección de
 * recursos/textos/encargos.txt (ahí se explica cada dato).
 */
public final class Encargo {

    private final int ciclo;
    private final Especial especial;
    private final String nacionalidad;
    private final Clase clase;
    private final String papeles;
    private final String nombre;
    private final String otroNombre;
    private final String[] maleta;    // de abajo hacia arriba; los que terminan en * son los ilegales
    private final Arreglo<String> pide;
    private final long paga;
    private final int sospecha;
    private final String siPasa;
    private final String siFalta;
    private final String siNoPasa;

    /**
     * Entiende una sección del archivo.
     *
     * @param nombre   el nombre de la sección: cómo le dicen
     * @param renglones sus renglones, «clave = valor»
     */
    Encargo(String nombre, Arreglo<String> renglones) {
        ciclo = (int) numero(valor(renglones, "ciclo", "0"));
        especial = new Especial(Especial.Tipo.RECOMENDADO, nombre, valor(renglones, "dibujo", "recomendado"),
                valor(renglones, "frase", "Vengo de parte de Atigrardo."));
        nacionalidad = valor(renglones, "nacionalidad", "Colombia");
        clase = valor(renglones, "clase", "lujo").toLowerCase().startsWith("eco") ? Clase.ECONOMICA : Clase.PRIMERA;
        papeles = valor(renglones, "papeles", "bien").toLowerCase();
        this.nombre = valor(renglones, "tiquete a nombre de", nombre);
        otroNombre = valor(renglones, "pasaporte a nombre de", "Juan Pérez");
        String objetos = valor(renglones, "maleta", "");
        maleta = objetos.isEmpty() ? new String[0] : objetos.split("\\s*,\\s*");
        pide = valores(renglones, "pide");
        paga = numero(valor(renglones, "paga", "0"));
        sospecha = (int) numero(valor(renglones, "sospecha", "0"));
        siPasa = valor(renglones, "si pasa", "");
        siFalta = valor(renglones, "si le falta algo", "");
        siNoPasa = valor(renglones, "si no pasa", "");
    }

    /** El valor de una clave (sin importar mayúsculas), o el de respaldo si no está. */
    static String valor(Arreglo<String> renglones, String clave, String respaldo) {
        Arreglo<String> todos = valores(renglones, clave);
        return todos.esVacio() ? respaldo : todos.obtener(todos.longitud() - 1);
    }

    /** Todos los valores de una clave que se puede repetir. */
    static Arreglo<String> valores(Arreglo<String> renglones, String clave) {
        Arreglo<String> hay = new Arreglo<>();
        for (int k = 0; k < renglones.longitud(); k++) {
            int igual = renglones.obtener(k).indexOf('=');
            if (igual > 0 && !renglones.obtener(k).startsWith(">")
                    && renglones.obtener(k).substring(0, igual).trim().equalsIgnoreCase(clave)) {
                hay.agregar(renglones.obtener(k).substring(igual + 1).trim());
            }
        }
        return hay;
    }

    /** Un número escrito en el archivo, con puntos o sin ellos (0 si no se entiende). */
    static long numero(String texto) {
        String limpio = texto.replaceAll("[^0-9-]", "");
        try {
            return limpio.isEmpty() ? 0 : Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Arma el expediente con que se presenta en la ventanilla.
     *
     * @param fecha   la fecha del simulador
     * @param azar    de dónde salen el número y la fecha del pasaporte
     * @param visados quiénes necesitan visa en su vuelo
     * @return el expediente, marcado como especial
     */
    Expediente expediente(LocalDate fecha, Random azar, Visados visados) {
        String numero = String.format("PA%07d", azar.nextInt(10_000_000));
        LocalDate vence = papeles.startsWith("venc") ? fecha.minusDays(30 + azar.nextInt(900)) : fecha.plusDays(200 + azar.nextInt(2000));
        boolean visa = visados.necesita(nacionalidad) && !papeles.startsWith("visa");
        Pila<ObjetoMaleta> pila = null;
        if (maleta.length > 0) {
            pila = new Pila<>();
            for (String objeto : maleta) {
                boolean ilegal = objeto.endsWith("*");
                pila.apilar(new ObjetoMaleta(ilegal ? objeto.substring(0, objeto.length() - 1).trim() : objeto,
                        ilegal ? ObjetoMaleta.Tipo.PROHIBIDO_GRAVE : ObjetoMaleta.Tipo.PERMITIDO));
            }
        }
        return new Expediente(new Pasajero(nombre, numero, nacionalidad, clase, false, null),
                new Pasaporte(numero, papeles.startsWith("nombre") ? otroNombre : nombre, nacionalidad, vence, visa), pila, especial);
    }

    // --- Consultas ---

    /**
     * Devuelve qué tienen de malo sus papeles.
     *
     * @return por ejemplo "el pasaporte vencido", o "" si están bien
     */
    public String getProblema() {
        return papeles.startsWith("venc") ? "el pasaporte vencido" : papeles.startsWith("nombre") ? "otro nombre en el pasaporte"
                : papeles.startsWith("visa") ? "sin visa" : "";
    }

    /**
     * Devuelve en qué ciclo llega.
     *
     * @return el ciclo, desde 1
     */
    public int getCiclo() {
        return ciclo;
    }

    /**
     * Devuelve quién es.
     *
     * @return su nombre, su dibujo y su frase
     */
    public Especial getEspecial() {
        return especial;
    }

    /**
     * Devuelve los objetos ilegales que lleva (para el catálogo de sprites).
     *
     * @return sus nombres
     */
    public Arreglo<String> getIlegales() {
        Arreglo<String> ilegales = new Arreglo<>();
        for (String objeto : maleta) {
            if (objeto.endsWith("*")) {
                ilegales.agregar(objeto.substring(0, objeto.length() - 1).trim());
            }
        }
        return ilegales;
    }

    /**
     * Devuelve lo que dice Atigrardo para pedir el favor, un renglón por cosa que
     * dice (como en el guion: «Atigrardo (telefono): texto»).
     *
     * @return los renglones
     */
    public Arreglo<String> getPide() {
        return pide;
    }

    /**
     * Devuelve lo que paga Atigrardo si pasa con todo lo que lleva.
     *
     * @return en pesos
     */
    public long getPaga() {
        return paga;
    }

    /**
     * Devuelve cuánto sube la sospecha de la DIAN si pasa.
     *
     * @return en puntos (la sospecha llega hasta Encargos.LIMITE)
     */
    public int getSospecha() {
        return sospecha;
    }

    /** Lo que dice Atigrardo si pasó con todo. */
    String getSiPasa() {
        return siPasa;
    }

    /** Lo que dice Atigrardo si pasó, pero le decomisaron algo. */
    String getSiFalta() {
        return siFalta;
    }

    /** Lo que dice Atigrardo si se rechazó. */
    String getSiNoPasa() {
        return siNoPasa;
    }
}
