package estructuras.modelo;

/**
 * Datos generales del vuelo que se está simulando.
 */
public class Vuelo {

    private final String codigo;
    private final String origen;
    private final String destino;

    public Vuelo(String codigo, String origen, String destino) {
        this.codigo = codigo;
        this.origen = origen;
        this.destino = destino;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    @Override
    public String toString() {
        return codigo + " · " + origen + " → " + destino;
    }
}
