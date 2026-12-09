package estructuras.simulacion;

import estructuras.datos.Arreglo;

/**
 * Los copilotos: uno distinto en cada ciclo, con su nombre, su dibujo, su
 * habilidad y sus propias líneas. Salen de recursos/textos/copilotos.txt:
 *
 * <pre>
 * [copilotos]
 * 1 = Mayari Aquino | mayari | prueba
 * 5 = Profe Jonatan | profesor | recuperacion
 *
 * [habilidades]
 * prueba = Período de prueba | Por {segundos} s, si tiene que esquivar por usted, no se lo cobra.
 * </pre>
 *
 * El dibujo es el principio de sus sprites (sprites/copiloto/profesor, el
 * retrato del vuelo, y profesor_presentacion, el de la contratación) y el
 * nombre del archivo de sus líneas (recursos/textos/copilotos/profesor.txt,
 * igual a copiloto.txt). Lo que no tenga en su archivo lo dice con las líneas
 * generales, las de copiloto.txt. Si un renglón no dice el dibujo o la
 * habilidad, se usan los de su ciclo por defecto (los del respaldo y los de
 * Habilidad, en orden).
 */
public final class Copilotos {

    /** Dónde está el archivo, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/copilotos.txt";
    /** La carpeta de las líneas de cada uno. */
    public static final String CARPETA = "recursos/textos/copilotos/";

    private static final String[][] RESPALDO = {{"Mayari Aquino", "mayari"}, {"Don Luis", "luis"},
        {"Juan Pablo", "juanpablo"}, {"CoPilot-IA", "copilot"}, {"Profe Jonatan", "profesor"}};

    /**
     * Un copiloto.
     *
     * @param nombre      cómo se llama
     * @param dibujo      el principio de sus sprites, por ejemplo "profesor"
     * @param dialogos    lo que dice
     * @param habilidad   la ayuda que da una vez en cada vuelo
     * @param poder       el nombre de su habilidad, por ejemplo "Atajo"
     * @param queHace     lo que hace su habilidad, en una frase (ya con los segundos)
     */
    public record Copiloto(String nombre, String dibujo, DialogosCopiloto dialogos, Habilidad habilidad, String poder,
            String queHace) {
    }

    private final Arreglo<Copiloto> todos = new Arreglo<>();   // el de cada ciclo
    private final DialogosCopiloto generales;
    private final boolean leido;
    private final String[] nombres = new String[Habilidad.values().length];       // el de cada habilidad
    private final String[] descripciones = new String[Habilidad.values().length];
    private Arreglo<String> letreros = new Arreglo<>();   // los renglones «clave = texto» de [contratacion]

    /** Los letreros de la pantalla de contratación y lo que dicen si el archivo no los tiene. */
    private static final String[][] LETREROS = {{"titulo", "Copiloto del ciclo {ciclo}"}, {"sello", "¡Contratado!"},
        {"habilidad", "Habilidad"}, {"seguir", "A volar →"}};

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
        leerHabilidades(new Arreglo<>());
        for (int c = 1; c <= RESPALDO.length; c++) {
            todos.agregar(crear(RESPALDO[c - 1][0], RESPALDO[c - 1][1], porDefecto(c), dialogos));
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
        leerHabilidades(secciones.lineas("habilidades"));
        letreros = secciones.lineas("contratacion");
        Arreglo<String> renglones = secciones.lineas("copilotos");
        for (int c = 1; c <= ModuloVuelo.NIVELES; c++) {
            String[] datos = RESPALDO[(c - 1) % RESPALDO.length];
            Habilidad habilidad = porDefecto(c);
            for (int k = 0; k < renglones.longitud(); k++) {
                String[] entendido = entender(renglones.obtener(k), c);
                if (entendido != null) {
                    if (entendido[1].isEmpty()) { // sin dibujo: el de siempre de ese ciclo
                        entendido[1] = RESPALDO[(c - 1) % RESPALDO.length][1];
                    }
                    datos = entendido;
                    Habilidad suya = Habilidad.deClave(entendido[2]);
                    habilidad = suya == null ? porDefecto(c) : suya;
                }
            }
            todos.agregar(crear(datos[0], datos[1], habilidad, new DialogosCopiloto(carpeta + datos[1] + ".txt", generales)));
        }
    }

    /** La habilidad de un ciclo si su renglón no dice cuál: en el orden de Habilidad. */
    private static Habilidad porDefecto(int ciclo) {
        Habilidad[] todas = Habilidad.values();
        return todas[(ciclo - 1) % todas.length];
    }

    /** El nombre y la descripción de cada habilidad: los de «clave = nombre | descripción» o los de siempre. */
    private void leerHabilidades(Arreglo<String> renglones) {
        for (Habilidad h : Habilidad.values()) {
            nombres[h.ordinal()] = h.nombre();
            descripciones[h.ordinal()] = h.descripcion();
        }
        for (int k = 0; k < renglones.longitud(); k++) {
            String renglon = renglones.obtener(k);
            int igual = renglon.indexOf('=');
            Habilidad h = igual < 0 ? null : Habilidad.deClave(renglon.substring(0, igual));
            if (h == null) {
                continue;
            }
            String[] p = renglon.substring(igual + 1).split("[|]", 2);
            if (!p[0].isBlank()) {
                nombres[h.ordinal()] = p[0].trim();
            }
            if (p.length > 1 && !p[1].isBlank()) {
                descripciones[h.ordinal()] = p[1].trim();
            }
        }
    }

    private Copiloto crear(String nombre, String dibujo, Habilidad habilidad, DialogosCopiloto dialogos) {
        String segundos = String.valueOf((int) Math.round(habilidad.segundos()));
        return new Copiloto(nombre, dibujo, dialogos, habilidad, nombres[habilidad.ordinal()],
                descripciones[habilidad.ordinal()].replace("{segundos}", segundos));
    }

    /**
     * El nombre, el dibujo y la habilidad de un renglón «ciclo = nombre | dibujo | habilidad», si es de ese ciclo
     * (lo que no diga queda vacío; sin nombre, el renglón no cuenta).
     */
    private static String[] entender(String renglon, int ciclo) {
        int igual = renglon.indexOf('=');
        if (igual < 0 || !renglon.substring(0, igual).trim().equals(String.valueOf(ciclo))) {
            return null;
        }
        String[] p = renglon.substring(igual + 1).split("[|]");
        String nombre = p[0].trim();
        String dibujo = p.length > 1 ? p[1].trim().toLowerCase().replaceAll("[^a-z0-9_]", "") : "";
        String habilidad = p.length > 2 ? p[2].trim() : "";
        return nombre.isEmpty() ? null : new String[] {nombre, dibujo, habilidad};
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
     * Devuelve un letrero de la pantalla de contratación, de la sección
     * [contratacion] de copilotos.txt («clave = texto»).
     *
     * @param clave «titulo», «sello», «habilidad» o «seguir»
     * @param ciclo el número del ciclo, para el comodín {ciclo}
     * @return el texto (el de siempre si el archivo no lo tiene)
     */
    public String letrero(String clave, int ciclo) {
        String texto = "";
        for (String[] l : LETREROS) {
            texto = l[0].equals(clave) ? l[1] : texto;
        }
        for (int k = 0; k < letreros.longitud(); k++) {
            String renglon = letreros.obtener(k);
            int igual = renglon.indexOf('=');
            if (igual > 0 && renglon.substring(0, igual).trim().equalsIgnoreCase(clave) && !renglon.substring(igual + 1).isBlank()) {
                texto = renglon.substring(igual + 1).trim();
            }
        }
        return texto.replace("{ciclo}", String.valueOf(ciclo));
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
