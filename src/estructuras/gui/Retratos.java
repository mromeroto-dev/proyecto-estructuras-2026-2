package estructuras.gui;

import estructuras.datos.Arreglo;
import estructuras.modelo.Figura;
import estructuras.modelo.Sexo;
import java.awt.image.BufferedImage;

/**
 * Los retratos de los pasajeros: los sprites de recursos/sprites/pasajeros/,
 * de mujer_01.png a mujer_30.png y de hombre_01.png a hombre_30.png (ver
 * recursos/LEEME.md).
 *
 * Se cargan una sola vez (ver cargar). Si faltan algunos,
 * las figuras se reparten entre los que sí están; si no hay ninguno de ese
 * sexo, de() devuelve null y los lienzos dibujan el ícono de siempre. Así la
 * aplicación funciona mientras se hace el arte.
 */
public final class Retratos {

    private static Arreglo<BufferedImage> mujeres;   // null hasta que se cargan
    private static Arreglo<BufferedImage> hombres;

    private Retratos() {
    }

    /**
     * Devuelve el retrato de una figura.
     *
     * @param figura la figura del pasajero (puede ser null)
     * @return el sprite que le corresponde, o null si no hay retratos de su sexo
     */
    public static BufferedImage de(Figura figura) {
        if (figura == null) {
            return null;
        }
        cargar();
        Arreglo<BufferedImage> disponibles = figura.sexo() == Sexo.FEMENINO ? mujeres : hombres;
        if (disponibles.longitud() == 0) {
            return null;
        }
        return disponibles.obtener((figura.numero() - 1) % disponibles.longitud());
    }

    /**
     * Carga los retratos si todavía no se cargaron. Los lienzos lo llaman en su
     * constructor para no cargarlos en medio del primer dibujo.
     */
    public static void cargar() {
        if (mujeres == null) {
            mujeres = cargar("mujer");
            hombres = cargar("hombre");
        }
    }

    /**
     * Olvida los retratos leídos: la próxima vez se vuelven a buscar (por
     * ejemplo, después de guardar uno con el programa abierto). Se llama desde
     * el hilo de la interfaz, como de.
     */
    public static void olvidar() {
        mujeres = null;
        hombres = null;
    }

    private static Arreglo<BufferedImage> cargar(String prefijo) {
        Arreglo<BufferedImage> retratos = new Arreglo<>();
        for (int i = 1; i <= Figura.POR_SEXO; i++) {
            BufferedImage sprite = Recursos.cargarSprite(String.format("pasajeros/%s_%02d", prefijo, i));
            if (sprite != null) {
                retratos.agregar(sprite);
            }
        }
        return retratos;
    }
}
