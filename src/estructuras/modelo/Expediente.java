package estructuras.modelo;

import estructuras.datos.Pila;

/**
 * Lo que un pasajero presenta en migración: su tiquete (los datos del
 * Pasajero), su pasaporte y, si lleva, su maleta.
 *
 * Envuelve al Pasajero sin modificarlo, para que migración funcione
 * separada de los demás módulos.
 */
public class Expediente {

    private final Pasajero pasajero;
    private final Pasaporte pasaporte;
    private final Pila<ObjetoMaleta> maleta; // null si no lleva maleta

    public Expediente(Pasajero pasajero, Pasaporte pasaporte, Pila<ObjetoMaleta> maleta) {
        this.pasajero = pasajero;
        this.pasaporte = pasaporte;
        this.maleta = maleta;
    }

    public Pasajero getPasajero() {
        return pasajero;
    }

    public Pasaporte getPasaporte() {
        return pasaporte;
    }

    public Pila<ObjetoMaleta> getMaleta() {
        return maleta;
    }

    public boolean tieneMaleta() {
        return maleta != null;
    }

    @Override
    public String toString() {
        return pasajero.getNombre();
    }
}
