package estructuras.modelo;

/**
 * Un país del catálogo de destinos: de él cuelgan sus aeropuertos.
 *
 * @param nombre   el nombre del país, por ejemplo "Colombia"
 * @param latitud  la latitud donde va su nodo en el mapa, en grados (positiva al norte)
 * @param longitud la longitud donde va su nodo en el mapa, en grados (negativa al oeste)
 */
public record Pais(String nombre, double latitud, double longitud) implements Lugar {

    /**
     * Devuelve el nombre del país.
     *
     * @return el nombre del país
     */
    @Override
    public String toString() {
        return nombre;
    }
}
