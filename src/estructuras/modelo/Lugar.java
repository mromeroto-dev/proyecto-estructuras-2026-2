package estructuras.modelo;

/**
 * Un lugar del catálogo de destinos: la raíz (Catalogo, «Destinos»), un país o un
 * aeropuerto. Así los tres caben en el mismo árbol n-ario.
 */
public interface Lugar {

    /**
     * Devuelve el nombre para mostrar en pantalla.
     *
     * @return el nombre, por ejemplo "Colombia" o "Medellín"
     */
    String nombre();
}
