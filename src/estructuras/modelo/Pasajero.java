package estructuras.modelo;

/**
 * Un pasajero del vuelo. Es el dato que recorre todas las etapas del simulador.
 */
public class Pasajero {

    private final String nombre;
    private final String pasaporte;
    private final String nacionalidad;
    private final Clase clase;
    private final boolean asistenciaEspecial; // movilidad reducida, niños pequeños, etc.
    private final Figura figura;              // el dibujo que lo representa
    private Asiento asiento;                  // null hasta que se le asigne uno

    /**
     * Crea un pasajero sin asiento asignado.
     *
     * @param nombre             nombre completo, tal como sale en el tiquete
     * @param pasaporte          número de pasaporte
     * @param nacionalidad       país de nacionalidad
     * @param clase              clase del tiquete
     * @param asistenciaEspecial true si necesita asistencia (movilidad reducida, niños pequeños...)
     * @param figura             el dibujo que lo representa (su sexo y el número de figura), o null si no tiene
     */
    public Pasajero(String nombre, String pasaporte, String nacionalidad, Clase clase, boolean asistenciaEspecial,
            Figura figura) {
        this.nombre = nombre;
        this.pasaporte = pasaporte;
        this.nacionalidad = nacionalidad;
        this.clase = clase;
        this.asistenciaEspecial = asistenciaEspecial;
        this.figura = figura;
    }

    /**
     * Devuelve el nombre completo del pasajero.
     *
     * @return el nombre completo del pasajero
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Devuelve el número de pasaporte.
     *
     * @return el número de pasaporte
     */
    public String getPasaporte() {
        return pasaporte;
    }

    /**
     * Devuelve el país de nacionalidad.
     *
     * @return el país de nacionalidad
     */
    public String getNacionalidad() {
        return nacionalidad;
    }

    /**
     * Devuelve la clase del tiquete.
     *
     * @return la clase del tiquete
     */
    public Clase getClase() {
        return clase;
    }

    /**
     * Devuelve true si el pasajero necesita asistencia especial.
     *
     * @return true si el pasajero necesita asistencia especial
     */
    public boolean isAsistenciaEspecial() {
        return asistenciaEspecial;
    }

    /**
     * Devuelve el dibujo que lo representa: su sexo y el número de figura.
     *
     * @return el dibujo que lo representa
     */
    public Figura getFigura() {
        return figura;
    }

    /**
     * Devuelve el asiento asignado, o null si todavía no tiene.
     *
     * @return el asiento asignado, o null si todavía no tiene
     */
    public Asiento getAsiento() {
        return asiento;
    }

    /**
     * Cambia el asiento del pasajero.
     *
     * @param asiento el asiento que se le asigna (null para quitárselo)
     */
    public void setAsiento(Asiento asiento) {
        this.asiento = asiento;
    }

    /**
     * Devuelve el nombre y el pasaporte, por ejemplo "Ana Gómez (PA1234567)".
     *
     * @return el nombre y el pasaporte, por ejemplo "Ana Gómez (PA1234567)"
     */
    @Override
    public String toString() {
        return nombre + " (" + pasaporte + ")";
    }
}
