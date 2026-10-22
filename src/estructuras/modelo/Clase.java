package estructuras.modelo;

/**
 * Clase del tiquete.
 */
public enum Clase {

    /** Primera clase. */
    PRIMERA("Primera"),
    /** Clase ejecutiva. */
    EJECUTIVA("Ejecutiva"),
    /** Clase económica. */
    ECONOMICA("Económica");

    private final String nombre;

    Clase(String nombre) {
        this.nombre = nombre;
    }

    /**
     * Devuelve el nombre de la clase para mostrar en pantalla (por ejemplo "Económica").
     *
     * @return el nombre de la clase para mostrar en pantalla (por ejemplo "Económica")
     */
    @Override
    public String toString() {
        return nombre;
    }
}
