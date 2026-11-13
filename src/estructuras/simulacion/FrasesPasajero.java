package estructuras.simulacion;

import estructuras.datos.Arreglo;

/**
 * Lo que dicen los pasajeros en la ventanilla de migración: una frase al
 * llegar (unas típicas y serias, otras con humor) y, a veces, un reclamo
 * cuando dejan algo en la mesa.
 *
 * Las frases salen del archivo recursos/textos/pasajeros.txt (ver
 * ArchivoDeTextos), para cambiarlas sin tocar el código: la sección
 * [al llegar] tiene las frases y la sección [reclamos] los reclamos, en los
 * que {objeto} se cambia por lo que quedó en la mesa. Se leen al abrir el
 * programa; si el archivo no existe, o una sección queda vacía, se usan las
 * de respaldo que están aquí.
 *
 * Las frases no dicen el género de quien habla (nada de "estoy nervioso"),
 * porque cualquiera de ellas le puede tocar a cualquier pasajero.
 */
public final class FrasesPasajero {

    /** Dónde está el archivo de las frases, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/pasajeros.txt";

    /** Las frases de respaldo, por si falta el archivo. */
    private static final String[] RESPALDO_FRASES = {
        // Típicas
        "Buenos días.",
        "Buenas tardes, aquí tiene mi pasaporte.",
        "Vengo por turismo.",
        "Voy a visitar a mi familia.",
        "Es un viaje de trabajo, nada más.",
        "Me quedo dos semanas.",
        "Viajo por estudios.",
        "Vengo a un congreso.",
        "¿Necesita ver algo más?",
        "Es mi primera vez saliendo del país.",
        "Llevo un regalo para mi abuela.",
        "¿Dónde queda la puerta de embarque?",
        "Tengo una conexión en una hora, ¿esto demora?",
        "Perdón, es que me dan nervios estas filas.",
        "Todo lo que llevo es ropa, se lo prometo.",
        // No tan típicas, algunas con humor
        "¿Esta fila es para el avión o para el banco?",
        "FIRMES POR LA PATRIA",
        "No traigo nada raro... creo.",
        "Mi gato me ayudó a empacar, así que no garantizo nada.",
        "¿Me puedo quedar con el bolígrafo?",
        "En la foto del pasaporte salí en mi mejor momento.",
        "Llevo tres horas en la fila, pero lo importante es la actitud.",
        "¿Aquí dan millas por esperar?",
        "Empaqué a las cuatro de la mañana, no respondo por la maleta.",
        "Vengo a ver el mar por primera vez.",
        "¿Sabe si en el avión dan comida o solo maní?",
        "Mi mamá me dijo que fuera amable con usted.",
        "Juro que la maleta cerraba cuando salí de la casa.",
        "¿Me puede poner el sello en una página bonita?",
        "Si pierdo el vuelo, mi tía no me lo perdona.",
        "Le traía un dulce, pero creo que eso cuenta como soborno.",
        "¿Usted también odia los lunes?",
        "Esta vez sí revisé que el pasaporte no estuviera vencido. Creo.",
        "Mi horóscopo dijo que hoy era un buen día para viajar.",
        "Le prometo que el de la foto soy yo, solo que con más pelo.",
        "Voy a un concurso de baile, deséeme suerte.",
        "¿Es normal que me suden las manos en migración?",
    };

    /** Los reclamos de respaldo; %s es el nombre del objeto. */
    private static final String[] RESPALDO_RECLAMOS = {
        "¡Espere! Se me quedó algo en la mesa: %s.",
        "¡Oiga, oiga! Eso es mío: %s.",
        "¡Casi me voy sin esto! (%s)",
        "Un momento... ¿%s? Sí, eso es mío.",
        "¡Me matan en mi casa si llego sin esto! (%s)",
        "Perdón, se me olvidaba recoger esto de la mesa: %s.",
        "¡Eh! Lo de la mesa no era un regalo: %s.",
        "¿Me iba a dejar ir sin esto? (%s)",
    };

    /** Frases al llegar a la ventanilla. */
    public static final String[] FRASES;
    /** Reclamos por un objeto que quedó en la mesa, listos para String.format: %1$s es el nombre del objeto. */
    public static final String[] RECLAMOS;
    /** true si las frases se leyeron del archivo. */
    private static final boolean LEIDO_DE_ARCHIVO;

    static {
        Arreglo<String> alLlegar = new Arreglo<>();
        Arreglo<String> reclamos = new Arreglo<>();
        LEIDO_DE_ARCHIVO = ArchivoDeTextos.leer(ARCHIVO, nombre -> nombre.equalsIgnoreCase("al llegar") ? alLlegar
                : nombre.equalsIgnoreCase("reclamos") ? reclamos : null);
        FRASES = alLlegar.esVacio() ? RESPALDO_FRASES : comoArreglo(alLlegar, false);
        RECLAMOS = reclamos.esVacio() ? RESPALDO_RECLAMOS : comoArreglo(reclamos, true);
    }

    private FrasesPasajero() {
    }

    /**
     * Indica si las frases se leyeron del archivo (si no, son las de respaldo).
     *
     * @return true si el archivo existía y se pudo leer
     */
    public static boolean isLeidoDeArchivo() {
        return LEIDO_DE_ARCHIVO;
    }

    /**
     * Pasa las líneas del archivo a un arreglo. Los reclamos se preparan para
     * String.format: un % suelto se escribe %% y {objeto} pasa a ser %1$s (así
     * puede ir varias veces, o ninguna).
     */
    private static String[] comoArreglo(Arreglo<String> lineas, boolean reclamo) {
        String[] arreglo = new String[lineas.longitud()];
        for (int k = 0; k < arreglo.length; k++) {
            String linea = lineas.obtener(k);
            arreglo[k] = reclamo ? linea.replace("%", "%%").replace("{objeto}", "%1$s") : linea;
        }
        return arreglo;
    }
}
