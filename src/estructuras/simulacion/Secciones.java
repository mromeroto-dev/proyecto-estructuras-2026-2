package estructuras.simulacion;

import estructuras.datos.Arreglo;

/**
 * Un archivo de recursos/textos/ ya leído: sus secciones en orden y los
 * renglones de cada una (ver ArchivoDeTextos). Lo usan los textos del juego:
 * el guion, el tutorial y los créditos.
 */
public final class Secciones {

    private final Arreglo<String> nombres = new Arreglo<>();
    private final Arreglo<Arreglo<String>> lineas = new Arreglo<>();
    private final boolean leido;

    /**
     * Lee un archivo. Si no existe, queda sin secciones.
     *
     * @param ruta la ruta del archivo, desde la carpeta del proyecto
     */
    public Secciones(String ruta) {
        leido = ArchivoDeTextos.leer(ruta, this::seccion);
    }

    /** Las líneas de la sección con ese nombre (se crea si es la primera vez que sale). */
    private Arreglo<String> seccion(String nombre) {
        int k = posicion(nombre);
        if (k < 0) {
            nombres.agregar(nombre);
            lineas.agregar(new Arreglo<>());
            k = nombres.longitud() - 1;
        }
        return lineas.obtener(k);
    }

    private int posicion(String nombre) {
        for (int k = 0; k < nombres.longitud(); k++) {
            if (nombres.obtener(k).equalsIgnoreCase(nombre)) {
                return k;
            }
        }
        return -1;
    }

    /**
     * Indica si el archivo existía y se pudo leer.
     *
     * @return true si se leyó
     */
    public boolean isLeido() {
        return leido;
    }

    /**
     * Devuelve los nombres de las secciones, en el orden del archivo.
     *
     * @return los nombres, sin los corchetes
     */
    public Arreglo<String> getNombres() {
        return nombres;
    }

    /**
     * Devuelve los renglones de una sección (sin importar mayúsculas).
     *
     * @param nombre el nombre, sin los corchetes
     * @return sus renglones, o una lista vacía si el archivo no la tiene
     */
    public Arreglo<String> lineas(String nombre) {
        int k = posicion(nombre);
        return k < 0 ? new Arreglo<>() : lineas.obtener(k);
    }
}
