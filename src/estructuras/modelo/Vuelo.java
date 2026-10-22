package estructuras.modelo;

/**
 * Datos generales del vuelo que se está simulando.
 */
public class Vuelo {

    private final String codigo;
    private final String origen;
    private final String destino;

    /**
     * Crea un vuelo.
     *
     * @param codigo  código del vuelo, por ejemplo "ED2026"
     * @param origen  ciudad de origen
     * @param destino ciudad de destino
     */
    public Vuelo(String codigo, String origen, String destino) {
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
     * Devuelve la ciudad de destino.
     *
     * @return la ciudad de destino
     */
    public String getDestino() {
        return destino;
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
