package estructuras.simulacion;

import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;

/**
 * Las cuentas de la aerolínea, todas en un solo lugar para que sea fácil
 * ajustarlas: precios de referencia, cuántos tiquetes se venden según el
 * precio, cuánto combustible se gasta y cuánto cuesta cada cosa. Los valores
 * son en pesos colombianos y aproximados: sirven para el juego, no son reales.
 *
 * - Precio de referencia: económica cuesta 105.000 más 350 por kilómetro;
 *   lujo, 3,5 veces eso; asistencia, lo mismo que económica (es el mismo
 *   asiento, solo que sube primero).
 * - Demanda: al precio de referencia se vende el 85 % de una zona. Cada vez
 *   que el precio sube la mitad de la referencia, se vende un 45 % menos (y
 *   al revés): un poco más barato se llena, y a menos del doble ya no compra
 *   nadie. Y nadie paga más del triple (TOPE_DE_PRECIO), se configure como se
 *   configure la demanda.
 * - Hora de salida: en las horas pico (de 7 a 9 y de 17 a 20) se vende hasta
 *   un 15 % más, y al mediodía hasta un 15 % menos (ver factorHorario). Con
 *   pronóstico de lluvia, un poco más (ver ModuloPista.efectoDeLaLluvia). La
 *   hora cuenta antes del tope del 100 %: si sobra gente, el avión va lleno y
 *   se puede subir el precio sin perder pasajeros (ver ModuloAsientos.precioParaLlenar);
 *   y al mediodía también se llena, si se baja bastante el precio.
 * - Combustible: cada avión gasta unos litros por kilómetro vacío, y lleno
 *   gasta un 25 % más. Hay que llegar con una reserva de media hora de vuelo.
 * - Escalas (ver Ruta): en cada una el avión vuelve a llenar el tanque con lo
 *   que se cargó en Bogotá (y esa recarga también se paga), así que tiene que
 *   alcanzar para el tramo más largo, con su reserva. Cada escala es una hora
 *   en tierra, que cuesta la mitad de una hora de vuelo (como el retraso).
 * - Retraso: si la pista está llena a la hora pedida, el avión espera en
 *   tierra; cada minuto cuesta la mitad de lo que cuesta un minuto de vuelo y,
 *   por cada hora completa de espera, a cada pasajero se le devuelve parte de
 *   su tiquete (COMPENSACION_POR_HORA).
 * - Técnico del índice: si el índice de destinos se degenera y no se arregla
 *   a mano, el técnico cobra por cada nivel de altura que le sobre.
 * - Vuelo: el copiloto cobra por cada intervención y cada maniobra sin alerta
 *   gasta combustible; cuánto, depende de la jornada (ver ModuloVuelo.Dificultad).
 * - Aterrizaje de emergencia: si el tanque se vacía antes de llegar, se paga
 *   aterrizar en otro aeropuerto y atender a los pasajeros y, en la jornada
 *   siguiente, se vende menos (MALA_PRENSA).
 * - Jet privado (ver ModeloAvion.privado): vuela un 25 % más rápido
 *   (RAPIDEZ_PRIVADO), así que cuesta menos horas y el vuelo dura menos; sus
 *   tiquetes valen PRECIO_PRIVADO veces los normales; a la gente no le importa
 *   la hora de salida, y al precio de referencia se llena (PRIVADO_AL_REFERENCIA)
 *   y subirlo espanta a menos gente (PRIVADO_CAIDA_POR_MITAD): con pocas
 *   sillas, sale a cuenta cobrar caro.
 */
public final class Economia {

    /** Lo que cuesta un litro de combustible de avión. */
    public static final int PRECIO_LITRO = 3_500;
    /** Con el avión lleno se gasta este tanto más que vacío (0,25 = 25 %). */
    public static final double AUMENTO_LLENO = 0.25;
    /** La reserva: lo que se recorre en media hora más de vuelo, en km. */
    public static final int RESERVA_KM = Destino.VELOCIDAD_KMH / 2;
    /** Con cuánta plata empieza la aerolínea la historia. */
    public static final long CAPITAL_INICIAL = 500_000_000L;
    /** Por cada pasajero que no debía pasar, una multa de tantos tiquetes suyos (cada ciclo tiene la suya: ConfiguracionMigracion). */
    public static final double TIQUETES_DE_MULTA = 1.0;
    /** Multa por un error de procedimiento (no decomisar algo leve, o decomisar algo permitido). */
    public static final int MULTA_PROCEDIMIENTO = 300_000;
    /** Multa por aterrizar sin la reserva mínima de combustible. */
    public static final int MULTA_SIN_RESERVA = 20_000_000;
    /** Lo fijo de un aterrizaje de emergencia (aterrizar en otro aeropuerto y volver a cargar). */
    public static final int EMERGENCIA_FIJA = 60_000_000;
    /** Lo que se le paga a cada pasajero en un aterrizaje de emergencia (hotel y comida). */
    public static final int EMERGENCIA_POR_PASAJERO = 400_000;
    /**
     * Mala prensa: después de un aterrizaje de emergencia, en la jornada
     * siguiente se vende este tanto menos (0,20 = un 20 %), porque la noticia
     * espanta a los clientes.
     */
    public static final double MALA_PRENSA = 0.20;
    /** Cada cuántos minutos de retraso se compensa a los pasajeros. */
    public static final int RETRASO_CON_COMPENSACION = 60;
    /** Qué parte de su tiquete se le devuelve a cada pasajero por cada hora completa de retraso. */
    public static final double COMPENSACION_POR_HORA = 0.15;
    /** Desde qué factor de demanda una hora es pico. */
    private static final double FACTOR_PICO = 1.10;
    /** Lo que cobra el técnico del índice por cada nivel de altura de más (cada ciclo tiene su tarifa, ver ConfiguracionHistoria). */
    public static final int TECNICO_POR_NIVEL = 5_000_000;
    /** Por defecto: el porcentaje de una zona que se vende al precio de referencia. */
    public static final int VENTA_A_REFERENCIA = 85;
    /** Por defecto: cuántos puntos menos se venden cada vez que el precio sube la mitad de la referencia. */
    public static final int CAIDA_POR_MITAD = 45;
    /** Nadie compra un tiquete que cuesta más que estas veces el precio de referencia. */
    public static final double TOPE_DE_PRECIO = 3.0;
    /** Qué tan rápido vuela un jet privado comparado con los de pasajeros (1,25 = un 25 % más). */
    public static final double RAPIDEZ_PRIVADO = 1.25;
    /** Cuántas veces vale un tiquete del jet privado lo que vale el de la misma clase en uno de pasajeros. */
    public static final double PRECIO_PRIVADO = 4.0;
    /** En el jet privado: el porcentaje que se vende al precio de referencia (todo). */
    public static final int PRIVADO_AL_REFERENCIA = 100;
    /** En el jet privado: cuántos puntos menos se venden cada vez que el precio sube la mitad (menos que en los demás). */
    public static final int PRIVADO_CAIDA_POR_MITAD = 20;

    /** Cuánto se vende en cada hora de salida comparado con lo normal, de las 6 a las 21. */
    private static final double[] FACTOR_HORA = {
        1.05, 1.15, 1.15, 1.05, 1.00, 0.95, 0.90, 0.85, 0.90, 0.95, 1.00, 1.10, 1.15, 1.10, 1.00, 0.90
    };
    /** La primera hora de FACTOR_HORA. */
    private static final int PRIMERA_HORA = 6;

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
        return precioReferencia(destino, zona, null);
    }

    /**
     * Devuelve el precio de referencia de un tiquete en un avión: en el jet
     * privado vale PRECIO_PRIVADO veces lo normal.
     *
     * @param destino a dónde va
     * @param zona    la clase del tiquete
     * @param modelo  el avión, o null para uno de pasajeros
     * @return el precio de referencia, redondeado a diez mil pesos
     */
    public static int precioReferencia(Destino destino, Grupo zona, ModeloAvion modelo) {
        double economica = 105_000 + 350.0 * destino.distanciaKm();
        double precio = zona == Grupo.LUJO ? 3.5 * economica : economica;
        if (modelo != null && modelo.privado()) {
            precio *= PRECIO_PRIVADO;
        }
        return (int) (Math.round(precio / 10_000) * 10_000);
    }

    /**
     * Devuelve qué fracción de una zona se vende a un precio, con la demanda
     * por defecto (VENTA_A_REFERENCIA y CAIDA_POR_MITAD).
     *
     * @param precio     el precio del tiquete
     * @param referencia el precio de referencia de esa zona
     * @return la fracción vendida, del 0 al 1
     */
    public static double demanda(int precio, int referencia) {
        return demanda(precio, referencia, VENTA_A_REFERENCIA, CAIDA_POR_MITAD);
    }

    /**
     * Devuelve qué fracción de una zona se vende a un precio: al precio de
     * referencia se vende alReferencia, y cada vez que el precio sube la
     * mitad de la referencia se vende caidaPorMitad menos (y al bajar, más).
     *
     * @param precio        el precio del tiquete
     * @param referencia    el precio de referencia de esa zona
     * @param alReferencia  el porcentaje que se vende al precio de referencia
     * @param caidaPorMitad cuántos puntos menos se venden cada vez que el precio sube la mitad
     * @return la fracción vendida, del 0 al 1 (0 si el precio pasa de TOPE_DE_PRECIO veces la referencia)
     */
    public static double demanda(int precio, int referencia, int alReferencia, int caidaPorMitad) {
        return Math.min(1.0, interesados(precio, referencia, alReferencia, caidaPorMitad));
    }

    /**
     * Como demanda, pero sin el tope del 100 %: cuánta gente quiere el tiquete
     * a ese precio, comparada con los asientos de la zona (1,3 = un 30 % más
     * de gente que asientos).
     */
    private static double interesados(int precio, int referencia, int alReferencia, int caidaPorMitad) {
        double r = precio / (double) referencia;
        if (r > TOPE_DE_PRECIO) {
            return 0; // nadie paga eso
        }
        return Math.max(0, alReferencia / 100.0 - 2 * (caidaPorMitad / 100.0) * (r - 1));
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
        return vendidos(asientos, precio, referencia, 1.0);
    }

    /**
     * Devuelve cuántos tiquetes de una zona se venden a un precio, con la
     * demanda de la hora de salida (nunca más que los asientos).
     *
     * @param asientos   cuántos asientos tiene la zona
     * @param precio     el precio del tiquete
     * @param referencia el precio de referencia de esa zona
     * @param factorHora el factor de la hora de salida (ver factorHorario)
     * @return cuántos se venden (0 si la zona no tiene asientos)
     */
    public static int vendidos(int asientos, int precio, int referencia, double factorHora) {
        return vendidos(asientos, precio, referencia, factorHora, VENTA_A_REFERENCIA, CAIDA_POR_MITAD);
    }

    /**
     * Devuelve cuántos tiquetes de una zona se venden a un precio, con la
     * demanda de la hora de salida y la de una configuración de ventas. La
     * hora cuenta antes del tope: en una hora pico, a un precio en el que
     * normalmente se vende el 90 %, ya se llena; y al mediodía se llena si el
     * precio es tan bajo que querrían comprar más de los que caben.
     *
     * @param asientos      cuántos asientos tiene la zona
     * @param precio        el precio del tiquete
     * @param referencia    el precio de referencia de esa zona
     * @param factorHora    el factor de la hora de salida (ver factorHorario)
     * @param alReferencia  el porcentaje que se vende al precio de referencia
     * @param caidaPorMitad cuántos puntos menos se venden cada vez que el precio sube la mitad
     * @return cuántos se venden (0 si la zona no tiene asientos)
     */
    public static int vendidos(int asientos, int precio, int referencia, double factorHora, int alReferencia,
            int caidaPorMitad) {
        return (int) Math.round(asientos * Math.min(1.0, interesados(precio, referencia, alReferencia, caidaPorMitad) * factorHora));
    }

    /**
     * Devuelve cuánto se vende saliendo a una hora, comparado con lo normal:
     * 1,15 en las horas pico (un 15 % más), 0,85 a las 13 (un 15 % menos).
     *
     * @param hora la hora de salida, de 0 a 23 (fuera de 6 a 21 se usa la más cercana)
     * @return el factor de demanda
     */
    public static double factorHorario(int hora) {
        return factorHorario(hora, 100);
    }

    /**
     * Devuelve cuánto se vende saliendo a una hora, con más o menos peso de
     * la hora: con 100 % es factorHorario(hora); con 0 %, siempre 1; con
     * 200 %, el doble de diferencia (1,30 en las horas pico).
     *
     * @param hora   la hora de salida, de 0 a 23 (fuera de 6 a 21 se usa la más cercana)
     * @param efecto cuánto pesa la hora, en porcentaje
     * @return el factor de demanda (nunca negativo)
     */
    public static double factorHorario(int hora, int efecto) {
        int i = Math.max(0, Math.min(FACTOR_HORA.length - 1, hora - PRIMERA_HORA));
        return Math.max(0, 1 + (FACTOR_HORA[i] - 1) * efecto / 100.0);
    }

    /**
     * Indica si una hora es pico (de 7 a 9 y de 17 a 20): en ellas se vende más.
     *
     * @param hora la hora de salida, de 6 a 21
     * @return true si es hora pico
     */
    public static boolean esHoraPico(int hora) {
        return factorHorario(hora) >= FACTOR_PICO;
    }

    /**
     * Devuelve lo que cuesta salir tarde: la espera en tierra (la mitad de lo
     * que cuesta el mismo tiempo en el aire) y, por cada hora completa de
     * retraso, una parte de lo que pagaron los pasajeros (nunca más que todo).
     *
     * @param modelo   el avión
     * @param minutos  cuántos minutos esperó
     * @param tiquetes lo que pagaron por sus tiquetes los que iban a bordo
     * @return el costo del retraso (0 si salió a tiempo)
     */
    public static long costoRetraso(ModeloAvion modelo, int minutos, long tiquetes) {
        if (minutos <= 0) {
            return 0;
        }
        long espera = Math.round(modelo.costoHora() * (minutos / 60.0) * 0.5);
        double parte = Math.min(1, COMPENSACION_POR_HORA * (minutos / RETRASO_CON_COMPENSACION));
        long compensacion = Math.round(tiquetes * parte);
        return espera + compensacion;
    }


    /**
     * Devuelve lo que cobra el técnico por equilibrar el índice de destinos, con una tarifa dada.
     *
     * @param nivelesDeMas cuántos niveles de altura le sobran al índice (ver ModuloDestinos.nivelesDeMas)
     * @param porNivel     lo que cobra por cada nivel de más, en pesos
     * @return lo que cobra, en pesos
     */
    public static long costoTecnicoConTarifa(int nivelesDeMas, long porNivel) {
        return Math.max(0, nivelesDeMas) * porNivel;
    }

    /**
     * Devuelve los litros que gasta un avión en un trayecto: lo que gasta
     * vacío y, por cada pasajero, un poco más (con todos los que le caben al
     * modelo, un 25 % más). Depende de cuántos van, no de qué tan lleno va: con
     * menos asientos, o con menos tiquetes vendidos, se gasta menos.
     *
     * @param modelo    el avión
     * @param km        los kilómetros que recorre
     * @param pasajeros cuántos van a bordo
     * @return los litros que gasta, redondeados hacia arriba
     */
    public static int litrosQueSeGastan(ModeloAvion modelo, int km, int pasajeros) {
        double carga = pasajeros / (double) modelo.capacidad();
        return (int) Math.ceil(km * modelo.consumo() * (1 + AUMENTO_LLENO * carga));
    }

    /**
     * Devuelve los litros de más que gasta cada pasajero en un trayecto.
     *
     * @param modelo el avión
     * @param km     los kilómetros que recorre
     * @return los litros por pasajero
     */
    public static double litrosPorPasajero(ModeloAvion modelo, int km) {
        return km * modelo.consumo() * AUMENTO_LLENO / modelo.capacidad();
    }

    /**
     * Devuelve los litros que hay que cargar para llegar con la reserva de media hora.
     *
     * @param modelo    el avión
     * @param destino   a dónde va
     * @param pasajeros cuántos van a bordo
     * @return los litros del viaje más los de la reserva
     */
    public static int litrosNecesarios(ModeloAvion modelo, Destino destino, int pasajeros) {
        return litrosQueSeGastan(modelo, destino.distanciaKm() + RESERVA_KM, pasajeros);
    }

    /**
     * Devuelve los litros que hay que cargar para hacer una ruta: como en cada
     * escala se vuelve a llenar el tanque, los del tramo más largo con su reserva.
     *
     * @param modelo    el avión
     * @param ruta      la ruta, con sus tramos
     * @param pasajeros cuántos van a bordo
     * @return los litros del tramo más largo más los de su reserva
     */
    public static int litrosNecesarios(ModeloAvion modelo, Ruta ruta, int pasajeros) {
        return litrosQueSeGastan(modelo, ruta.kmTramoMasLargo() + RESERVA_KM, pasajeros);
    }

    /**
     * Cuenta en qué se diferencia el jet privado de los aviones de pasajeros.
     *
     * @return la explicación, como una frase
     */
    public static String comoEsElPrivado() {
        return "Es un jet privado: vuela un " + Math.round((RAPIDEZ_PRIVADO - 1) * 100) + " % más rápido, cada silla vale "
                + Math.round(PRECIO_PRIVADO) + " veces la de un avión de pasajeros, a sus clientes no les importa la hora"
                + " y, aunque se suba el precio, siguen comprando.";
    }

    /**
     * Qué se puede hacer con un avión que no llega: si con menos pasajeros
     * llegaría, vender menos; si no llega ni vacío, cambiar de avión o de ruta.
     *
     * @param modelo el avión
     * @param ruta   la ruta
     * @return el consejo, como una frase
     */
    public static String consejoNoLlega(ModeloAvion modelo, Ruta ruta) {
        return litrosNecesarios(modelo, ruta, 1) <= modelo.tanque()
                ? "Elige otro avión, quita asientos o sube los precios."
                : "Ni casi vacío llega: elige otro avión o una ruta con tramos más cortos.";
    }

    /**
     * Devuelve lo que cuesta cada escala: una hora en tierra (Ruta.HORAS_DE_ESCALA)
     * a la mitad de lo que cuesta una hora de vuelo de ese avión.
     *
     * @param modelo el avión
     * @return el costo de una escala, en pesos
     */
    public static long costoEscala(ModeloAvion modelo) {
        return Math.round(modelo.costoHora() * Ruta.HORAS_DE_ESCALA * 0.5);
    }

    /**
     * Devuelve lo que cuesta operar una ruta sin el combustible: las horas de
     * vuelo de todos los tramos y el tiempo en tierra de las escalas.
     *
     * @param modelo el avión
     * @param ruta   la ruta
     * @return el costo de operación del vuelo
     */
    public static long costoOperacion(ModeloAvion modelo, Ruta ruta) {
        return Math.round(modelo.costoHora() * modelo.horasDeVuelo(ruta)) + ruta.escalas() * costoEscala(modelo);
    }

    /**
     * Devuelve hasta dónde llega un avión lleno con el tanque lleno, guardando la reserva.
     *
     * @param modelo el avión
     * @return el alcance en kilómetros
     */
    public static int alcanceKm(ModeloAvion modelo) {
        return alcanceKm(modelo, modelo.capacidad());
    }

    /**
     * Devuelve hasta dónde llega un avión con unos pasajeros y el tanque lleno, guardando la reserva.
     *
     * @param modelo    el avión
     * @param pasajeros cuántos van a bordo
     * @return el alcance en kilómetros
     */
    public static int alcanceKm(ModeloAvion modelo, int pasajeros) {
        double carga = pasajeros / (double) modelo.capacidad();
        return (int) (modelo.tanque() / (modelo.consumo() * (1 + AUMENTO_LLENO * carga))) - RESERVA_KM;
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
        return Math.round(modelo.costoHora() * destino.horasDeVuelo() / modelo.rapidez());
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
