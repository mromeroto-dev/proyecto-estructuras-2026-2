package estructuras.modelo;

/**
 * Un objeto dentro de una maleta.
 */
public class ObjetoMaleta {

    public enum Tipo {
        PERMITIDO,
        PROHIBIDO_LEVE,  // se decomisa y el pasajero sigue
        PROHIBIDO_GRAVE  // el pasajero debe ser rechazado
    }

    private final String nombre;
    private final Tipo tipo;
    private boolean revisado; // true cuando el oficial ya lo sacó de la maleta al menos una vez

    public ObjetoMaleta(String nombre, Tipo tipo) {
        this.nombre = nombre;
        this.tipo = tipo;
    }

    public boolean isRevisado() {
        return revisado;
    }

    public void marcarRevisado() {
        revisado = true;
    }

    public String getNombre() {
        return nombre;
    }

    public Tipo getTipo() {
        return tipo;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
