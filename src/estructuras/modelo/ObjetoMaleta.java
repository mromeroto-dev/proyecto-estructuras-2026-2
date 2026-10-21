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

    public ObjetoMaleta(String nombre, Tipo tipo) {
        this.nombre = nombre;
        this.tipo = tipo;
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
