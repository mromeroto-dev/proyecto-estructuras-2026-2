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
    private final Especial especial;         // null si es un pasajero cualquiera

    /**
     * Crea un expediente.
     *
     * @param pasajero  el pasajero (sus datos hacen de tiquete)
     * @param pasaporte el pasaporte que presenta
     * @param maleta    su maleta como pila de objetos (la cima es lo último empacado), o null si no lleva
     */
    public Expediente(Pasajero pasajero, Pasaporte pasaporte, Pila<ObjetoMaleta> maleta) {
        this(pasajero, pasaporte, maleta, null);
    }

    /**
     * Crea el expediente de alguien especial (solo en la historia).
     *
     * @param pasajero  el pasajero
     * @param pasaporte el pasaporte que presenta
     * @param maleta    su maleta, o null si no lleva
     * @param especial  lo que lo distingue, o null si es un pasajero cualquiera
     */
    public Expediente(Pasajero pasajero, Pasaporte pasaporte, Pila<ObjetoMaleta> maleta, Especial especial) {
        this.pasajero = pasajero;
        this.pasaporte = pasaporte;
        this.maleta = maleta;
        this.especial = especial;
    }

    /**
     * Devuelve lo que distingue a alguien que no es un pasajero cualquiera.
     *
     * @return lo que lo distingue, o null si es un pasajero cualquiera
     */
    public Especial getEspecial() {
        return especial;
    }

    /**
     * Devuelve el pasajero (sus datos hacen de tiquete).
     *
     * @return el pasajero (sus datos hacen de tiquete)
     */
    public Pasajero getPasajero() {
        return pasajero;
    }

    /**
     * Devuelve el pasaporte que presenta.
     *
     * @return el pasaporte que presenta
     */
    public Pasaporte getPasaporte() {
        return pasaporte;
    }

    /**
     * Devuelve la maleta como pila de objetos, o null si no lleva.
     *
     * @return la maleta como pila de objetos, o null si no lleva
     */
    public Pila<ObjetoMaleta> getMaleta() {
        return maleta;
    }

    /**
     * Devuelve true si el pasajero lleva maleta.
     *
     * @return true si el pasajero lleva maleta
     */
    public boolean tieneMaleta() {
        return maleta != null;
    }

    /**
     * Devuelve el nombre del pasajero.
     *
     * @return el nombre del pasajero
     */
    @Override
    public String toString() {
        return pasajero.getNombre();
    }
}
