package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Pila;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasaporte;
import java.time.LocalDate;

/**
 * Las reglas de migración: con ellas se calcula la respuesta correcta para
 * cada pasajero. Las listas son también el "manual del oficial" que se
 * muestra en pantalla.
 *
 * Los objetos que pueden venir en las maletas salen del archivo
 * recursos/textos/objetos.txt (ver ArchivoDeTextos), para cambiarlos sin
 * tocar el código: la sección [permitidos] (los normales), [leves] (se
 * decomisan y el pasajero pasa) y [graves] (el pasajero se rechaza). Se leen
 * al abrir el programa; si el archivo no existe, o una sección queda vacía,
 * se usan las listas de respaldo de aquí.
 */
public final class ReglasMigracion {

    /** Dónde está el archivo de los objetos, desde la carpeta del proyecto. */
    public static final String ARCHIVO_OBJETOS = "recursos/textos/objetos.txt";

    /** Nacionalidades que necesitan visa para entrar al destino. */
    public static final String[] NECESITAN_VISA = {"Ecuador"};

    private static final String[] RESPALDO_PERMITIDOS = {
        "ropa", "zapatos", "cepillo de dientes", "libro", "cargador", "portátil",
        "sombrero vueltiao", "gafas de sol"
    };
    private static final String[] RESPALDO_LEVES = {
        "botella de agua grande", "tijeras", "encendedor", "fruta fresca", "queso", "vino"
    };
    private static final String[] RESPALDO_GRAVES = {
        "fuegos artificiales", "navaja grande", "gas pimienta", "bengala"
    };

    /** Objetos permitidos: no pasa nada si van en la maleta. */
    public static final String[] OBJETOS_PERMITIDOS;
    /** Objetos prohibidos leves: se decomisan y el pasajero puede pasar. */
    public static final String[] OBJETOS_LEVES;
    /** Objetos prohibidos graves: el pasajero debe ser rechazado. */
    public static final String[] OBJETOS_GRAVES;
    /** true si los objetos se leyeron de su archivo. */
    private static final boolean OBJETOS_DEL_ARCHIVO;

    static {
        Arreglo<String> permitidos = new Arreglo<>();
        Arreglo<String> leves = new Arreglo<>();
        Arreglo<String> graves = new Arreglo<>();
        OBJETOS_DEL_ARCHIVO = ArchivoDeTextos.leer(ARCHIVO_OBJETOS, nombre -> nombre.equalsIgnoreCase("permitidos") ? permitidos
                : nombre.equalsIgnoreCase("leves") ? leves : nombre.equalsIgnoreCase("graves") ? graves : null);
        OBJETOS_PERMITIDOS = permitidos.esVacio() ? RESPALDO_PERMITIDOS : comoArreglo(permitidos);
        OBJETOS_LEVES = leves.esVacio() ? RESPALDO_LEVES : comoArreglo(leves);
        OBJETOS_GRAVES = graves.esVacio() ? RESPALDO_GRAVES : comoArreglo(graves);
    }

    /**
     * Indica si los objetos se leyeron de su archivo (si no, son los de respaldo).
     *
     * @return true si recursos/textos/objetos.txt existía y se pudo leer
     */
    public static boolean isObjetosDelArchivo() {
        return OBJETOS_DEL_ARCHIVO;
    }

    private static String[] comoArreglo(Arreglo<String> lineas) {
        String[] arreglo = new String[lineas.longitud()];
        for (int k = 0; k < arreglo.length; k++) {
            arreglo[k] = lineas.obtener(k);
        }
        return arreglo;
    }

    /**
     * La respuesta correcta para un pasajero y por qué.
     *
     * @param aprobar true si el pasajero debe pasar
     * @param motivo  la razón, para explicársela al jugador
     */
    public record Evaluacion(boolean aprobar, String motivo) {
    }

    private ReglasMigracion() {
    }

    /**
     * Indica si una nacionalidad necesita visa.
     *
     * @param nacionalidad el país de nacionalidad
     * @return true si esa nacionalidad necesita visa (está en NECESITAN_VISA)
     */
    public static boolean necesitaVisa(String nacionalidad) {
        for (String n : NECESITAN_VISA) {
            if (n.equals(nacionalidad)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Calcula si el pasajero debe pasar. Se llama antes de desempacar,
     * con la maleta completa. Los objetos leves no son motivo de rechazo
     * (se decomisan); eso lo revisa ModuloMigracion al decidir.
     *
     * @param e     el expediente del pasajero, con la maleta completa
     * @param fecha la fecha del simulador
     * @return si debe aprobarse o rechazarse, y por qué
     */
    public static Evaluacion evaluar(Expediente e, LocalDate fecha) {
        Pasaporte p = e.getPasaporte();
        if (p.getVencimiento().isBefore(fecha)) {
            return new Evaluacion(false, "el pasaporte estaba vencido");
        }
        if (!p.getNombre().equals(e.getPasajero().getNombre())) {
            return new Evaluacion(false, "el nombre del pasaporte no coincidía con el del tiquete");
        }
        if (necesitaVisa(p.getNacionalidad()) && !p.isTieneVisa()) {
            return new Evaluacion(false, "necesitaba visa y no la tenía");
        }
        if (e.tieneMaleta()) {
            Pila<ObjetoMaleta> maleta = e.getMaleta();
            for (int k = 0; k < maleta.longitud(); k++) {
                ObjetoMaleta objeto = maleta.obtener(k);
                if (objeto.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_GRAVE) {
                    return new Evaluacion(false, "llevaba un objeto prohibido grave: " + objeto);
                }
            }
        }
        return new Evaluacion(true, "estaba todo en regla");
    }
}
