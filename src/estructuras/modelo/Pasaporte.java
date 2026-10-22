package estructuras.modelo;

import java.time.LocalDate;

/**
 * El pasaporte que el pasajero entrega en migración. Puede traer
 * problemas (vencido, nombre distinto al del tiquete, sin visa).
 */
public class Pasaporte {

    private final String numero;
    private final String nombre;
    private final String nacionalidad;
    private final LocalDate vencimiento;
    private final boolean tieneVisa;

    /**
     * Crea un pasaporte.
     *
     * @param numero       número del pasaporte
     * @param nombre       nombre impreso en el pasaporte (puede no coincidir con el del tiquete)
     * @param nacionalidad país de nacionalidad
     * @param vencimiento  fecha de vencimiento
     * @param tieneVisa    true si trae visa para el destino
     */
    public Pasaporte(String numero, String nombre, String nacionalidad, LocalDate vencimiento, boolean tieneVisa) {
        this.numero = numero;
        this.nombre = nombre;
        this.nacionalidad = nacionalidad;
        this.vencimiento = vencimiento;
        this.tieneVisa = tieneVisa;
    }

    /**
     * Devuelve el número del pasaporte.
     *
     * @return el número del pasaporte
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Devuelve el nombre impreso en el pasaporte.
     *
     * @return el nombre impreso en el pasaporte
     */
    public String getNombre() {
        return nombre;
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
     * Devuelve la fecha de vencimiento.
     *
     * @return la fecha de vencimiento
     */
    public LocalDate getVencimiento() {
        return vencimiento;
    }

    /**
     * Devuelve true si trae visa para el destino.
     *
     * @return true si trae visa para el destino
     */
    public boolean isTieneVisa() {
        return tieneVisa;
    }
}
