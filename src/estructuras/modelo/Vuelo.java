package estructuras.modelo;

/**
 * Datos generales del vuelo que se está simulando: su código, la ciudad de
 * donde sale y el destino, que se elige en el catálogo de destinos.
 */
public class Vuelo {

    private final String codigo;
    private final String origen;
    private Destino destino;

    /**
     * Crea un vuelo.
     *
     * @param codigo  código del vuelo, por ejemplo "ED2026"
     * @param origen  ciudad de origen
     * @param destino a dónde va
     */
    public Vuelo(String codigo, String origen, Destino destino) {
        this.codigo = codigo;
        this.origen = origen;
        this.destino = destino;
    }

    /**
     * Devuelve el código del vuelo.
     *
     * @return el código del vuelo
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Devuelve la ciudad de origen.
     *
     * @return la ciudad de origen
     */
    public String getOrigen() {
        return origen;
    }

    /**
     * Devuelve a dónde va el vuelo.
     *
     * @return el destino
     */
    public Destino getDestino() {
        return destino;
    }

    /**
     * Cambia el destino del vuelo.
     *
     * @param destino el destino nuevo
     */
    public void setDestino(Destino destino) {
        this.destino = destino;
    }

    /**
     * Devuelve el código y la ruta, por ejemplo "ED2026 · Bogotá (BOG) → Madrid (MAD)".
     *
     * @return el código y la ruta, por ejemplo "ED2026 · Bogotá (BOG) → Madrid (MAD)"
     */
    @Override
    public String toString() {
        return codigo + " · " + origen + " → " + destino;
    }
}
