package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.simulacion.ModuloVuelo.Tipo;
import java.text.Normalizer;
import java.util.Random;

/**
 * Los obstáculos que pueden venir en el vuelo. Salen del archivo
 * recursos/textos/obstaculos.txt (ver ArchivoDeTextos), para cambiarlos sin
 * tocar el código: en la sección [obstaculos], uno por renglón, con hasta tres
 * partes separadas por |: cómo lo nombra el copiloto, su dibujo y qué tan
 * seguido sale.
 *
 * <pre>
 * una bandada de aves | aves | 2
 * un dron | dron
 * </pre>
 *
 * El dibujo es el nombre de su sprite (sprites/obstaculos/aves.png), en
 * minúsculas, sin tildes y con _ en vez de espacios; si falta, se saca del
 * nombre sin el artículo ("un dron" → "dron"). Sin sprite, el vuelo dibuja
 * solos los de DIBUJOS_PROPIOS, y a los demás les pone una señal de peligro.
 * Qué tan seguido sale es un entero de 0 a FRECUENCIA_MAXIMA (por defecto 1):
 * uno con 2 sale el doble que uno con 1, y uno con 0 no sale. Se lee al abrir
 * el programa; si el archivo no existe, o no deja ningún obstáculo que salga,
 * se usan los cinco de respaldo.
 */
public final class ObstaculosDelVuelo {

    /** Dónde está el archivo de los obstáculos, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/obstaculos.txt";
    /** Los dibujos que el vuelo sabe hacer solo, sin sprite. */
    public static final String[] DIBUJOS_PROPIOS = {"aves", "tormenta", "turbulencia", "otro_avion", "globo"};
    /** Lo más que puede valer "qué tan seguido sale". */
    public static final int FRECUENCIA_MAXIMA = 100;

    private static final Tipo[] RESPALDO = {
        new Tipo("una bandada de aves", "aves", 1),
        new Tipo("una tormenta", "tormenta", 1),
        new Tipo("turbulencia", "turbulencia", 1),
        new Tipo("otro avión", "otro_avion", 1),
        new Tipo("un globo", "globo", 1)
    };
    private static final String[] ARTICULOS = {"un ", "una ", "unos ", "unas ", "el ", "la ", "los ", "las "};

    /** Los obstáculos que se usan: los del archivo o, si no sirven, los de respaldo. */
    private static final Arreglo<Tipo> TIPOS;
    /** La suma de las frecuencias: para sortear. */
    private static final int TOTAL;
    /** true si los obstáculos salieron del archivo. */
    private static final boolean DEL_ARCHIVO;

    static {
        Arreglo<String> renglones = new Arreglo<>();
        boolean leido = ArchivoDeTextos.leer(ARCHIVO, seccion -> seccion.equalsIgnoreCase("obstaculos")
                || seccion.equalsIgnoreCase("obstáculos") ? renglones : null);
        Arreglo<Tipo> leidos = new Arreglo<>();
        int total = 0;
        for (int k = 0; k < renglones.longitud(); k++) {
            Tipo t = leer(renglones.obtener(k));
            if (t != null) {
                leidos.agregar(t);
                total += t.frecuencia();
            }
        }
        if (total == 0) {
            leidos = new Arreglo<>();
            total = 0;
            for (Tipo t : RESPALDO) {
                leidos.agregar(t);
                total += t.frecuencia();
            }
            leido = false;
        }
        TIPOS = leidos;
        TOTAL = total;
        DEL_ARCHIVO = leido;
    }

    private ObstaculosDelVuelo() {
    }

    /**
     * Lee un renglón del archivo: "nombre | dibujo | frecuencia" (el dibujo y
     * la frecuencia se pueden omitir).
     *
     * @param renglon el renglón, sin el salto de línea
     * @return el obstáculo, o null si el renglón no trae nombre
     */
    static Tipo leer(String renglon) {
        String[] partes = renglon.split("\\|");
        String nombre = partes[0].trim();
        if (nombre.isEmpty()) {
            return null;
        }
        String dibujo = partes.length > 1 && !partes[1].isBlank() ? limpiar(partes[1]) : limpiar(sinArticulo(nombre));
        if (dibujo.isEmpty()) {
            return null;
        }
        int frecuencia = 1;
        if (partes.length > 2) {
            try {
                frecuencia = Math.max(0, Math.min(FRECUENCIA_MAXIMA, Integer.parseInt(partes[2].trim())));
            } catch (NumberFormatException e) {
                frecuencia = 1; // si no es un número, como si no lo hubiera puesto
            }
        }
        return new Tipo(nombre, dibujo, frecuencia);
    }

    /**
     * Deja un texto como nombre de archivo: minúsculas, sin tildes y con _ en
     * vez de espacios ("Otro avión" → "otro_avion").
     *
     * @param texto el texto
     * @return el nombre limpio (vacío si no queda ninguna letra)
     */
    public static String limpiar(String texto) {
        String sinTildes = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    private static String sinArticulo(String nombre) {
        String minusculas = nombre.toLowerCase();
        for (String articulo : ARTICULOS) {
            if (minusculas.startsWith(articulo) && nombre.length() > articulo.length()) {
                return nombre.substring(articulo.length());
            }
        }
        return nombre;
    }

    // --- Consultas ---

    /**
     * Devuelve cuántos obstáculos distintos hay.
     *
     * @return la cantidad
     */
    public static int cantidad() {
        return TIPOS.longitud();
    }

    /**
     * Devuelve el obstáculo k, en el orden del archivo.
     *
     * @param k de 0 a cantidad() - 1
     * @return el obstáculo
     */
    public static Tipo obtener(int k) {
        return TIPOS.obtener(k);
    }

    /**
     * Indica si los obstáculos se leyeron del archivo (si no, son los de respaldo).
     *
     * @return true si recursos/textos/obstaculos.txt existía y dejó al menos uno que sale
     */
    public static boolean isDelArchivo() {
        return DEL_ARCHIVO;
    }

    /**
     * Indica si el vuelo sabe dibujar ese obstáculo sin sprite.
     *
     * @param tipo el obstáculo
     * @return true si su dibujo es uno de DIBUJOS_PROPIOS
     */
    public static boolean tieneDibujoPropio(Tipo tipo) {
        for (String dibujo : DIBUJOS_PROPIOS) {
            if (dibujo.equals(tipo.dibujo())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sortea un obstáculo según su frecuencia (con la misma semilla, el mismo).
     * Con los cinco de respaldo, todos tienen la misma probabilidad.
     *
     * @param azar de dónde sale el número al azar
     * @return el obstáculo que viene
     */
    static Tipo alAzar(Random azar) {
        int r = azar.nextInt(TOTAL);
        for (int k = 0; k < TIPOS.longitud(); k++) {
            r -= TIPOS.obtener(k).frecuencia();
            if (r < 0) {
                return TIPOS.obtener(k);
            }
        }
        return TIPOS.obtener(TIPOS.longitud() - 1);
    }
}
