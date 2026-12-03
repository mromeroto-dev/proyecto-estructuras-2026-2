package estructuras.simulacion;

import estructuras.datos.Arreglo;

/**
 * Los copilotos: uno distinto en cada ciclo, con su nombre, su dibujo y sus
 * propias líneas. Salen de recursos/textos/copilotos.txt:
 *
 * <pre>
 * [copilotos]
 * 1 = Yeison | copiloto
 * 5 = Profe Jonatan | profesor
 * </pre>
 *
 * El dibujo es el principio de sus sprites (sprites/copiloto/profesor_normal,
 * profesor_habla...) y el nombre del archivo de sus líneas
 * (recursos/textos/copilotos/profesor.txt, igual a copiloto.txt). Lo que no
 * tenga en su archivo lo dice con las líneas generales, las de copiloto.txt.
 */
public final class Copilotos {

    /** Dónde está el archivo, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/copilotos.txt";
    /** La carpeta de las líneas de cada uno. */
    public static final String CARPETA = "recursos/textos/copilotos/";

    private static final String[][] RESPALDO = {{"Yeison", "copiloto"}, {"Doña Gladys", "gladys"}, {"Capi Bermúdez", "capi"},
        {"CoPilot-IA", "robot"}, {"Profe Jonatan", "profesor"}};

    /**
     * Un copiloto.
     *
     * @param nombre   cómo se llama
     * @param dibujo   el principio de sus sprites, por ejemplo "profesor"
     * @param dialogos lo que dice
     */
    public record Copiloto(String nombre, String dibujo, DialogosCopiloto dialogos) {
    }

    private final Arreglo<Copiloto> todos = new Arreglo<>();   // el de cada ciclo
    private final DialogosCopiloto generales;
    private final boolean leido;

    /** Lee los copilotos de sus archivos. */
    public Copilotos() {
        this(ARCHIVO, CARPETA, new DialogosCopiloto());
    }

    /**
     * Crea los copilotos con unas líneas dadas, las mismas para todos (para probar).
     *
     * @param dialogos lo que dicen
     */
    public Copilotos(DialogosCopiloto dialogos) {
        generales = dialogos;
        leido = false;
        for (String[] r : RESPALDO) {
            todos.agregar(new Copiloto(r[0], r[1], dialogos));
        }
    }

    /**
     * Lee los copilotos de otros archivos.
     *
     * @param archivo   quiénes son
     * @param carpeta   dónde están las líneas de cada uno
     * @param generales las líneas de lo que no tengan en su archivo
     */
    public Copilotos(String archivo, String carpeta, DialogosCopiloto generales) {
        this.generales = generales;
        Secciones secciones = new Secciones(archivo);
        leido = secciones.isLeido();
        Arreglo<String> renglones = secciones.lineas("copilotos");
        for (int c = 1; c <= ModuloVuelo.NIVELES; c++) {
            String[] datos = RESPALDO[(c - 1) % RESPALDO.length];
            for (int k = 0; k < renglones.longitud(); k++) {
                String[] entendido = entender(renglones.obtener(k), c);
                datos = entendido == null ? datos : entendido;
            }
            todos.agregar(new Copiloto(datos[0], datos[1], new DialogosCopiloto(carpeta + datos[1] + ".txt", generales)));
        }
    }

    /** El nombre y el dibujo de un renglón «ciclo = nombre | dibujo», si es de ese ciclo. */
    private static String[] entender(String renglon, int ciclo) {
        int igual = renglon.indexOf('=');
        if (igual < 0 || !renglon.substring(0, igual).trim().equals(String.valueOf(ciclo))) {
            return null;
        }
        String[] p = renglon.substring(igual + 1).split("[|]");
        String nombre = p[0].trim();
        String dibujo = p.length > 1 ? p[1].trim().toLowerCase().replaceAll("[^a-z0-9_]", "") : "";
        return nombre.isEmpty() ? null : new String[] {nombre, dibujo.isEmpty() ? "copiloto" : dibujo};
    }

    /**
     * Devuelve el copiloto de un ciclo.
     *
     * @param ciclo de 1 a ModuloVuelo.NIVELES (fuera de ese rango se usa el más cercano)
     * @return su copiloto
     */
    public Copiloto de(int ciclo) {
        return todos.obtener(Math.max(1, Math.min(todos.longitud(), ciclo)) - 1);
    }

    /**
     * Devuelve las líneas generales (las de copiloto.txt).
     *
     * @return lo que dicen los que no tienen una línea propia
     */
    public DialogosCopiloto getGenerales() {
        return generales;
    }

    /**
     * Indica si los copilotos se leyeron de su archivo.
     *
     * @return true si recursos/textos/copilotos.txt existía
     */
    public boolean isLeido() {
        return leido;
    }
}
