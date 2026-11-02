package estructuras.modelo;

/**
 * Grupo de abordaje, de mayor a menor prioridad. Es a la vez la zona del
 * avión donde queda el asiento (asientos), el orden en que se sube (abordaje)
 * y la prioridad que aparece en el tiquete (migración).
 */
public enum Grupo {
    /** Necesita asistencia: sube primero. */
    ASISTENCIA("Necesita asistencia"),
    /** Clase de lujo: sube segundo. */
    LUJO("Clase de lujo"),
    /** Clase económica: sube de último. */
    ECONOMICA("Clase económica");

    private final String nombre;

    Grupo(String nombre) {
        this.nombre = nombre;
    }

    /**
     * Devuelve la prioridad para la ColaPrioridad (1 sale primero).
     *
     * @return 1 para asistencia, 2 para lujo y 3 para económica
     */
    public int prioridad() {
        return ordinal() + 1;
    }

    /**
     * Devuelve el grupo que le toca a un pasajero según su tiquete (migración lo muestra).
     *
     * @param p el pasajero
     * @return asistencia si la necesita, lujo si viaja en primera o ejecutiva, y si no, económica
     */
    public static Grupo de(Pasajero p) {
        if (p.isAsistenciaEspecial()) {
            return ASISTENCIA;
        }
        return p.getClase() == Clase.ECONOMICA ? ECONOMICA : LUJO;
    }

    /**
     * Devuelve el nombre para mostrar en pantalla.
     *
     * @return el nombre para mostrar en pantalla
     */
    @Override
    public String toString() {
        return nombre;
    }
}
