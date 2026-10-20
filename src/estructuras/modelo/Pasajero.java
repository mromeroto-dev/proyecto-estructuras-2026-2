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
    private Asiento asiento;                  // null hasta que se le asigne uno

    public Pasajero(String nombre, String pasaporte, String nacionalidad, Clase clase, boolean asistenciaEspecial) {
        this.nombre = nombre;
        this.pasaporte = pasaporte;
        this.nacionalidad = nacionalidad;
        this.clase = clase;
        this.asistenciaEspecial = asistenciaEspecial;
    }

    public String getNombre() {
        return nombre;
    }

    public String getPasaporte() {
        return pasaporte;
    }

    public String getNacionalidad() {
        return nacionalidad;
    }

    public Clase getClase() {
        return clase;
    }

    public boolean isAsistenciaEspecial() {
        return asistenciaEspecial;
    }

    public Asiento getAsiento() {
        return asiento;
    }

    public void setAsiento(Asiento asiento) {
        this.asiento = asiento;
    }

    @Override
    public String toString() {
        return nombre + " (" + pasaporte + ")";
    }
}
