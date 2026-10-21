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

    public Pasaporte(String numero, String nombre, String nacionalidad, LocalDate vencimiento, boolean tieneVisa) {
        this.numero = numero;
        this.nombre = nombre;
        this.nacionalidad = nacionalidad;
        this.vencimiento = vencimiento;
        this.tieneVisa = tieneVisa;
    }

    public String getNumero() {
        return numero;
    }

    public String getNombre() {
        return nombre;
    }

    public String getNacionalidad() {
        return nacionalidad;
    }

    public LocalDate getVencimiento() {
        return vencimiento;
    }

    public boolean isTieneVisa() {
        return tieneVisa;
    }
}
