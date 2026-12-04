package estructuras.simulacion;

import estructuras.datos.Arreglo;
import java.util.Random;

/**
 * El noticiero con que empieza cada ciclo: lo que dice y a quiénes se les pide
 * visa desde ese día (ver Visados). Sale de recursos/textos/noticiero.txt, con
 * una sección por ciclo:
 *
 * <pre>
 * [ciclo 2]
 * visa = Ecuador, Perú
 * visa para España = todos
 * {@literal @}escena noticiero
 * {@literal @}titular ÚLTIMA HORA: visa para {nuevas}
 * Estela Nodo: Buenos días. Desde hoy, {nuevas} necesita visa.
 * </pre>
 *
 * Los renglones «visa...» son las reglas de ese ciclo; los demás son la
 * escena, como en el guion (ver Guion). Un ciclo puede tener varias emisiones
 * ([ciclo 2], [ciclo 2 otra]...): cada partida ve una, siempre la misma. Si la
 * de un ciclo no trae reglas, siguen las del anterior.
 */
public final class Noticiero {

    /** Dónde está el archivo, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/noticiero.txt";

    /**
     * Una emisión del noticiero.
     *
     * @param ciclo     de qué ciclo es
     * @param reglas    las visas que rigen desde ella
     * @param renglones lo que se muestra, como en el guion
     * @param nuevas    las nacionalidades que desde hoy necesitan visa
     * @param libres    las que ya no la necesitan
     */
    public record Emision(int ciclo, Arreglo<Visados.Regla> reglas, Arreglo<String> renglones, Arreglo<String> nuevas,
            Arreglo<String> libres) {

        /**
         * Devuelve los comodines de la emisión y sus valores, para el guion.
         *
         * @return de a pares: "visas", "Ecuador y Perú", "nuevas", "Perú"...
         */
        public String[] comodines() {
            return new String[] {"visas", Visados.enPalabras(reglas), "nuevas", Visados.enFila(nuevas), "libres",
                Visados.enFila(libres)};
        }
    }

    private final Secciones secciones;

    /** Lee el noticiero de siempre (ARCHIVO). */
    public Noticiero() {
        this(ARCHIVO);
    }

    /**
     * Lee el noticiero de otro archivo.
     *
     * @param ruta la ruta del archivo
     */
    public Noticiero(String ruta) {
        secciones = new Secciones(ruta);
    }

    /**
     * Devuelve la emisión que se ve en un ciclo de una partida.
     *
     * @param ciclo   el ciclo, desde 1
     * @param semilla la semilla de la partida: si hay varias emisiones, de ella sale cuál
     * @return la emisión (sin renglones si en ese ciclo no hay noticiero)
     */
    public Emision emision(int ciclo, long semilla) {
        Arreglo<Visados.Regla> antes = ciclo <= 1 ? Visados.porDefecto() : emision(ciclo - 1, semilla).reglas();
        Arreglo<String> suyas = secciones(ciclo);
        if (suyas.esVacio()) {
            return new Emision(ciclo, antes, new Arreglo<>(), new Arreglo<>(), new Arreglo<>());
        }
        int cual = new Random(semilla + 7919L * ciclo + 13).nextInt(suyas.longitud());
        return entender(ciclo, secciones.lineas(suyas.obtener(cual)), antes);
    }

    /**
     * Devuelve todas las emisiones que puede haber en un ciclo.
     *
     * @param ciclo el ciclo, desde 1
     * @return las emisiones, en el orden del archivo
     */
    public Arreglo<Emision> emisiones(int ciclo) {
        Arreglo<Emision> todas = new Arreglo<>();
        Arreglo<String> suyas = secciones(ciclo);
        for (int k = 0; k < suyas.longitud(); k++) {
            todas.agregar(entender(ciclo, secciones.lineas(suyas.obtener(k)), ciclo <= 1 ? Visados.porDefecto()
                    : new Arreglo<>()));
        }
        return todas;
    }

    /**
     * Indica si el archivo existía y se pudo leer.
     *
     * @return true si se leyó
     */
    public boolean isLeido() {
        return secciones.isLeido();
    }

    /** Las secciones de un ciclo: «ciclo 2», «ciclo 2 otra»... */
    private Arreglo<String> secciones(int ciclo) {
        Arreglo<String> suyas = new Arreglo<>();
        Arreglo<String> nombres = secciones.getNombres();
        for (int k = 0; k < nombres.longitud(); k++) {
            String n = nombres.obtener(k).toLowerCase();
            if (n.equals("ciclo " + ciclo) || n.startsWith("ciclo " + ciclo + " ")) {
                suyas.agregar(nombres.obtener(k));
            }
        }
        return suyas;
    }

    private static Emision entender(int ciclo, Arreglo<String> lineas, Arreglo<Visados.Regla> antes) {
        Arreglo<Visados.Regla> reglas = new Arreglo<>();
        Arreglo<String> renglones = new Arreglo<>();
        for (int k = 0; k < lineas.longitud(); k++) {
            Visados.Regla r = Visados.Regla.leer(lineas.obtener(k));
            if (r != null) {
                reglas.agregar(r);
            } else {
                renglones.agregar(lineas.obtener(k));
            }
        }
        if (reglas.esVacio()) {
            reglas = antes; // no dice nada de visas: todo sigue igual
        }
        return new Emision(ciclo, reglas, renglones, Visados.nuevas(reglas, antes), Visados.nuevas(antes, reglas));
    }
}
