package estructuras.modelo;

/**
 * El mundo: la raíz del catálogo de destinos. De él cuelgan los países.
 */
public record Mundo() implements Lugar {

    /**
     * Devuelve "Mundo".
     *
     * @return "Mundo"
     */
    @Override
    public String nombre() {
        return "Mundo";
    }

    /**
     * Devuelve "Mundo".
     *
     * @return "Mundo"
     */
    @Override
    public String toString() {
        return nombre();
    }
}
