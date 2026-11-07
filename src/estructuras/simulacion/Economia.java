package estructuras.simulacion;

import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;

/**
 * Las cuentas de la aerolínea, todas en un solo lugar para que sea fácil
 * ajustarlas: precios de referencia, cuántos tiquetes se venden según el
 * precio, cuánto combustible se gasta y cuánto cuesta cada cosa. Los valores
 * son en pesos colombianos y aproximados: sirven para el juego, no son reales.
 *
 * - Precio de referencia: económica cuesta 120.000 más 400 por kilómetro;
 *   lujo, 3,5 veces eso; asistencia, lo mismo que económica (es el mismo
 *   asiento, solo que sube primero).
 * - Demanda: al precio de referencia se vende el 75 % de una zona. Cada vez
 *   que el precio sube la mitad de la referencia, se vende un 25 % menos (y
 *   al revés), entre el 10 % y el 100 %.
 * - Combustible: cada avión gasta unos litros por kilómetro vacío, y lleno
 *   gasta un 25 % más. Hay que llegar con una reserva de media hora de vuelo.
 */
public final class Economia {

    /** Lo que cuesta un litro de combustible de avión. */
    public static final int PRECIO_LITRO = 3_500;
    /** Con el avión lleno se gasta este tanto más que vacío (0,25 = 25 %). */
    public static final double AUMENTO_LLENO = 0.25;
    /** La reserva: lo que se recorre en media hora más de vuelo, en km. */
    public static final int RESERVA_KM = Destino.VELOCIDAD_KMH / 2;
    /** Con cuánta plata empieza la aerolínea la historia. */
    public static final long CAPITAL_INICIAL = 300_000_000L;
    /** Por cada pasajero que no debía pasar migración, una multa de tantos tiquetes suyos. */
    public static final double TIQUETES_DE_MULTA = 2.0;
    /** Multa por un error de procedimiento (no decomisar algo leve, o decomisar algo permitido). */
    public static final int MULTA_PROCEDIMIENTO = 300_000;
    /** Multa por aterrizar sin la reserva mínima de combustible. */
    public static final int MULTA_SIN_RESERVA = 20_000_000;
    /** Lo fijo de un aterrizaje de emergencia (aterrizar en otro aeropuerto y volver a cargar). */
    public static final int EMERGENCIA_FIJA = 60_000_000;
    /** Lo que se le paga a cada pasajero en un aterrizaje de emergencia (hotel y comida). */
    public static final int EMERGENCIA_POR_PASAJERO = 400_000;

    private Economia() {
    }

    /**
     * Devuelve el precio de referencia de un tiquete: lo que la gente espera pagar.
     *
     * @param destino a dónde va
     * @param zona    la clase del tiquete
     * @return el precio de referencia, redondeado a diez mil pesos
     */
    public static int precioReferencia(Destino destino, Grupo zona) {
        double economica = 120_000 + 400.0 * destino.distanciaKm();
        double precio = zona == Grupo.LUJO ? 3.5 * economica : economica;
        return (int) (Math.round(precio / 10_000) * 10_000);
    }

    /**
     * Devuelve qué fracción de una zona se vende a un precio.
     *
     * @param precio     el precio del tiquete
     * @param referencia el precio de referencia de esa zona
     * @return la fracción vendida, del 0,1 al 1
     */
    public static double demanda(int precio, int referencia) {
        double r = precio / (double) referencia;
        return Math.max(0.10, Math.min(1.0, 1.25 - 0.5 * r));
    }

    /**
     * Devuelve cuántos tiquetes de una zona se venden a un precio.
     *
     * @param asientos   cuántos asientos tiene la zona
     * @param precio     el precio del tiquete
     * @param referencia el precio de referencia de esa zona
     * @return cuántos se venden (0 si la zona no tiene asientos)
     */
    public static int vendidos(int asientos, int precio, int referencia) {
        return (int) Math.round(asientos * demanda(precio, referencia));
    }

    /**
     * Devuelve los litros que gasta un avión en un trayecto.
     *
     * @param modelo     el avión
     * @param km         los kilómetros que recorre
     * @param pasajeros  cuántos van a bordo
     * @param capacidad  cuántos asientos tiene el avión
     * @return los litros que gasta, redondeados hacia arriba
     */
    public static int litrosQueSeGastan(ModeloAvion modelo, int km, int pasajeros, int capacidad) {
        double carga = capacidad == 0 ? 0 : pasajeros / (double) capacidad;
        return (int) Math.ceil(km * modelo.consumo() * (1 + AUMENTO_LLENO * carga));
    }

    /**
     * Devuelve los litros que hay que cargar para llegar con la reserva de media hora.
     *
     * @param modelo    el avión
     * @param destino   a dónde va
     * @param pasajeros cuántos van a bordo
     * @param capacidad cuántos asientos tiene el avión
     * @return los litros del viaje más los de la reserva
     */
    public static int litrosNecesarios(ModeloAvion modelo, Destino destino, int pasajeros, int capacidad) {
        return litrosQueSeGastan(modelo, destino.distanciaKm() + RESERVA_KM, pasajeros, capacidad);
    }

    /**
     * Devuelve hasta dónde llega un avión lleno con el tanque lleno, guardando la reserva.
     *
     * @param modelo el avión
     * @return el alcance en kilómetros
     */
    public static int alcanceKm(ModeloAvion modelo) {
        return (int) (modelo.tanque() / (modelo.consumo() * (1 + AUMENTO_LLENO))) - RESERVA_KM;
    }

    /**
     * Devuelve lo que cuesta operar el vuelo sin el combustible: tripulación,
     * mantenimiento y tasas, por hora de vuelo.
     *
     * @param modelo  el avión
     * @param destino a dónde va
     * @return el costo de operación del vuelo
     */
    public static long costoOperacion(ModeloAvion modelo, Destino destino) {
        return Math.round(modelo.costoHora() * destino.horasDeVuelo());
    }

    /**
     * Devuelve lo que cuesta un aterrizaje de emergencia.
     *
     * @param pasajeros cuántos iban a bordo
     * @return lo fijo más lo que se le paga a cada pasajero
     */
    public static long costoEmergencia(int pasajeros) {
        return EMERGENCIA_FIJA + (long) EMERGENCIA_POR_PASAJERO * pasajeros;
    }
}
