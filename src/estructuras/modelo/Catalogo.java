package estructuras.modelo;

/**
 * La raíz del catálogo de destinos: de ella cuelgan los países disponibles,
 * y de cada país sus aeropuertos. En pantalla se llama «Destinos».
 */
public record Catalogo() implements Lugar {

    /**
     * Devuelve "Destinos".
     *
     * @return "Destinos"
     */
    @Override
    public String nombre() {
        return "Destinos";
    }

    /**
     * Devuelve "Destinos".
     *
     * @return "Destinos"
     */
    @Override
    public String toString() {
        return nombre();
    }
}
