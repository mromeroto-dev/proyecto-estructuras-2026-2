package estructuras.modelo;

/**
 * Clase del tiquete.
 */
public enum Clase {

    PRIMERA("Primera"),
    EJECUTIVA("Ejecutiva"),
    ECONOMICA("Económica");

    private final String nombre;

    Clase(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
