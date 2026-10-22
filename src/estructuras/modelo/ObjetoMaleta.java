package estructuras.modelo;

/**
 * Un objeto dentro de una maleta.
 */
public class ObjetoMaleta {

    /** Qué tan permitido es un objeto según el manual del oficial. */
    public enum Tipo {
        /** Se puede llevar. */
        PERMITIDO,
        /** Prohibido leve: se decomisa y el pasajero sigue. */
        PROHIBIDO_LEVE,
        /** Prohibido grave: el pasajero debe ser rechazado. */
        PROHIBIDO_GRAVE
    }

    private final String nombre;
    private final Tipo tipo;
    private boolean revisado; // true cuando el oficial ya lo sacó de la maleta al menos una vez

    /**
     * Crea un objeto sin revisar.
     *
     * @param nombre nombre del objeto, por ejemplo "tijeras"
     * @param tipo   si es permitido o prohibido (leve o grave)
     */
    public ObjetoMaleta(String nombre, Tipo tipo) {
        this.nombre = nombre;
        this.tipo = tipo;
    }

    /**
     * Devuelve true si el oficial ya lo sacó de la maleta al menos una vez.
     *
     * @return true si el oficial ya lo sacó de la maleta al menos una vez
     */
    public boolean isRevisado() {
        return revisado;
    }

    /** Marca el objeto como revisado (el oficial ya lo vio). */
    public void marcarRevisado() {
        revisado = true;
    }

    /**
     * Devuelve el nombre del objeto.
     *
     * @return el nombre del objeto
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Devuelve si es permitido o prohibido (leve o grave).
     *
     * @return si es permitido o prohibido (leve o grave)
     */
    public Tipo getTipo() {
        return tipo;
    }

    /**
     * Devuelve el nombre del objeto.
     *
     * @return el nombre del objeto
     */
    @Override
    public String toString() {
        return nombre;
    }
}
