package estructuras.simulacion;

import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import estructuras.modelo.Clase;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import java.util.function.DoubleSupplier;

/**
 * Módulo 1: asientos. Estructura principal: arreglo dinámico (una Matriz).
 *
 * Basado en la parte de asientos de Hanna Mesa: se elige un modelo de avión,
 * con eso se arma el mapa de asientos (filas x columnas, con un pasillo cada
 * tres asientos) y se le pueden quitar filas, y volver a ponerlas sin pasar de
 * las que le caben. Cada zona tiene el precio de su tiquete, y el avión, el
 * combustible que se le carga.
 *
 * El avión se divide en zonas por rangos de filas: adelante las de clase de
 * lujo, luego las de quienes necesitan asistencia y el resto de económica.
 * Cada modelo viene con todas las filas que le caben, repartidas entre las
 * zonas. Para darle una fila a una zona hay que quitársela a otra, y de lujo y
 * de asistencia hay un tope, que se ajusta en Configuración (ver filasMaximas).
 */
public class ModuloAsientos {

    /**
     * Un modelo de avión: la distribución de sus asientos y lo que gasta.
     *
     * Las filas que trae son también las que le caben: se pueden quitar, o
     * cambiar de una clase a otra, pero no poner más.
     *
     * @param nombre          el nombre comercial, por ejemplo "Airbus A320neo"
     * @param filas           cuántas filas de asientos tiene (y cuántas le caben)
     * @param columnas        cuántos asientos hay por fila
     * @param filasLujo       cuántas de las primeras filas son de clase de lujo, por defecto
     * @param filasAsistencia cuántas filas, después de las de lujo, son para quienes necesitan asistencia, por defecto
     * @param consumo         litros de combustible por kilómetro, vacío (lleno gasta más, ver Economia)
     * @param tanque          cuántos litros de combustible le caben
     * @param costoHora       lo que cuesta operarlo por hora de vuelo, sin el combustible (en pesos)
     * @param privado         si es un jet privado: puede ir todo de lujo, vuela más rápido
     *                        (Economia.RAPIDEZ_PRIVADO) y sus tiquetes se venden distinto (ver
     *                        Economia.precioReferencia con el avión)
     */
    public record ModeloAvion(String nombre, int filas, int columnas, int filasLujo, int filasAsistencia,
            double consumo, int tanque, int costoHora, boolean privado) {

        /**
         * Crea un avión de pasajeros de los de siempre (no privado).
         *
         * @param nombre          el nombre comercial
         * @param filas           cuántas filas de asientos tiene
         * @param columnas        cuántos asientos hay por fila
         * @param filasLujo       cuántas de las primeras filas son de lujo, por defecto
         * @param filasAsistencia cuántas filas, después de las de lujo, son de asistencia, por defecto
         * @param consumo         litros por kilómetro, vacío
         * @param tanque          cuántos litros le caben
         * @param costoHora       lo que cuesta la hora de vuelo, sin el combustible
         */
        public ModeloAvion(String nombre, int filas, int columnas, int filasLujo, int filasAsistencia,
                double consumo, int tanque, int costoHora) {
            this(nombre, filas, columnas, filasLujo, filasAsistencia, consumo, tanque, costoHora, false);
        }

        /**
         * Devuelve cuántos asientos le caben.
         *
         * @return las filas por los asientos de cada una
         */
        public int capacidad() {
            return filas * columnas;
        }

        /**
         * Devuelve qué tan rápido vuela comparado con la velocidad de crucero
         * de siempre (Destino.VELOCIDAD_KMH).
         *
         * @return 1 para los de pasajeros; Economia.RAPIDEZ_PRIVADO para los privados
         */
        public double rapidez() {
            return privado ? Economia.RAPIDEZ_PRIVADO : 1;
        }

        /**
         * Devuelve cuántas horas tarda en volar una ruta (sin contar las escalas).
         *
         * @param ruta la ruta
         * @return las horas en el aire con este avión
         */
        public double horasDeVuelo(Ruta ruta) {
            return ruta.horasDeVuelo() / rapidez();
        }
    }

    /**
     * Los modelos que se pueden elegir. Los de un pasillo no llegan a Europa;
     * los de dos, sí. El jet privado (8 sillas, todas de lujo) llega hasta
     * Europa sin escalas.
     */
    public static final ModeloAvion[] MODELOS = {
        new ModeloAvion("Boeing 737-800", 27, 6, 3, 2, 3.8, 26_000, 28_000_000),
        new ModeloAvion("Airbus A320neo", 30, 6, 4, 2, 3.3, 26_700, 26_000_000),
        new ModeloAvion("Boeing 787-9 Dreamliner", 49, 6, 7, 3, 7.6, 126_000, 62_000_000),
        new ModeloAvion("Airbus A350-900", 35, 9, 6, 2, 7.2, 141_000, 66_000_000),
        new ModeloAvion("Boeing 777-300ER", 38, 9, 8, 3, 10.2, 181_000, 80_000_000),
        new ModeloAvion("Airbus A380-800", 54, 9, 10, 4, 11.2, 250_000, 90_000_000),
        new ModeloAvion("Gulfstream G650ER", 4, 2, 4, 0, 2.0, 26_000, 14_000_000, true)
    };

    /** El precio más bajo que se puede poner a un tiquete. */
    public static final int PRECIO_MINIMO = 50_000;
    /** El precio más alto que se puede poner a un tiquete (alcanza para el jet privado en vuelos largos). */
    public static final int PRECIO_MAXIMO = 200_000_000;
    /** Los precios que calcula el módulo (ver precioParaLlenar y pasoDePrecio) van en múltiplos de esto. */
    public static final int REDONDEO_PRECIO = 10_000;
    /** Cuánto suben o bajan los botones de precio, como parte del precio de referencia (un 5 %). */
    public static final double PASO_PRECIO = 0.05;

    /** Cada cuántos asientos hay un pasillo. */
    public static final int ASIENTOS_POR_BLOQUE = 3;

    private ModeloAvion modelo;    // null hasta que se elija uno
    private Matriz<Asiento> mapa;  // null hasta que se elija un modelo
    private int filasLujo;         // las filas 0 .. filasLujo - 1
    private int filasAsistencia;   // las siguientes filasAsistencia filas; el resto es económica
    private final int[] precios = new int[Grupo.values().length]; // por zona (índice: grupo.ordinal())
    private int litros;            // combustible cargado
    private DoubleSupplier factorDemanda = () -> 1.0; // por la hora de salida (lo pone Simulador)
    private DoubleSupplier factorConfianza = () -> 1.0; // por la mala prensa de una emergencia (lo pone Historia)
    private final ConfiguracionVentas ventas = new ConfiguracionVentas();
    private final Flota flota = new Flota();

    /** Crea el módulo sin ningún avión elegido, con precios de un millón (y de 3,5 millones en lujo). */
    public ModuloAsientos() {
        for (Grupo zona : Grupo.values()) {
            precios[zona.ordinal()] = zona == Grupo.LUJO ? 3_500_000 : 1_000_000;
        }
    }

    /**
     * Devuelve los topes de cada clase y qué tanto se venden los tiquetes, que se ajustan en Configuración
     * (aplica enseguida; si se bajan los topes, hay que llamar a respetarTopes).
     *
     * @return la configuración de las ventas
     */
    public ConfiguracionVentas getVentas() {
        return ventas;
    }

    /**
     * Devuelve los aviones que se pueden elegir (en el juego, algunos se desbloquean).
     *
     * @return la flota
     */
    public Flota getFlota() {
        return flota;
    }

    /**
     * Elige un modelo de avión y arma su mapa de asientos desde cero, con las zonas por defecto del modelo.
     *
     * @param m el modelo elegido
     */
    public void elegirModelo(ModeloAvion m) {
        modelo = m;
        mapa = new Matriz<>(m.columnas());
        litros = 0; // el tanque del avión nuevo está vacío
        for (int i = 0; i < m.filas(); i++) {
            agregarFila();
        }
        filasLujo = 0;
        filasAsistencia = 0;
        cambiarFilasLujo(m.filasLujo());
        cambiarFilasAsistencia(m.filasAsistencia());
    }

    /**
     * Elige el modelo del avión y, si se pasa de uno de pasajeros al jet
     * privado o al revés, pone los precios de referencia del nuevo: los del
     * otro no le sirven.
     *
     * @param m       el modelo
     * @param destino a dónde va el vuelo
     */
    public void elegirModelo(ModeloAvion m, Destino destino) {
        boolean eraPrivado = modelo != null && modelo.privado();
        elegirModelo(m);
        if (eraPrivado != m.privado()) {
            ponerPreciosDe(destino);
        }
    }

    /**
     * Devuelve cuántas filas de una clase le caben como mucho al avión elegido, con los topes de Configuración.
     *
     * @param zona la clase
     * @return sus filas, como máximo (0 si no hay modelo)
     */
    public int filasMaximas(Grupo zona) {
        return modelo == null ? 0 : ventas.filasMaximas(modelo, zona);
    }

    /** Si al bajar los topes quedaron filas de más en lujo o en asistencia, pasan a económica. */
    public void respetarTopes() {
        if (modelo != null) {
            filasLujo = Math.min(filasLujo, filasMaximas(Grupo.LUJO));
            filasAsistencia = Math.min(filasAsistencia, filasMaximas(Grupo.ASISTENCIA));
        }
    }

    /**
     * Agrega una fila de asientos libres al final del avión.
     *
     * @throws IllegalStateException si todavía no se ha elegido un modelo o ya tiene todas las filas que le caben
     */
    public void agregarFila() {
        verificarModelo();
        if (mapa.filas() >= modelo.filas()) {
            throw new IllegalStateException("Al " + modelo.nombre() + " no le caben más de " + modelo.filas()
                    + " filas: quita una de otra clase para poder agregar");
        }
        mapa.agregarFila();
        int fila = mapa.filas() - 1;
        for (int j = 0; j < mapa.columnas(); j++) {
            mapa.asignar(fila, j, new Asiento(fila, j, Clase.ECONOMICA));
        }
    }

    /**
     * Quita la última fila de asientos. Si ya no quedan filas de económica, la
     * fila que se quita es de asistencia (o de lujo), y esa zona se achica.
     *
     * @throws IllegalStateException si no se ha elegido un modelo o el avión ya no tiene filas
     */
    public void borrarFila() {
        verificarModelo();
        if (mapa.filas() == 0) {
            throw new IllegalStateException("El avión ya no tiene filas para borrar");
        }
        mapa.borrarFila();
        filasAsistencia = Math.min(filasAsistencia, mapa.filas() - filasLujo);
        if (filasAsistencia < 0) {
            filasAsistencia = 0;
            filasLujo = mapa.filas();
        }
    }

    /**
     * Agrega una fila a una zona. La matriz siempre crece por el final, pero
     * las zonas se cuentan desde adelante (primero lujo, luego asistencia y el
     * resto es económica): basta con correr el límite de la zona para que
     * quede con una fila más y las otras con las mismas.
     *
     * @param zona la zona que gana una fila
     * @throws IllegalStateException si todavía no se ha elegido un modelo, ya tiene todas las filas que le
     *                               caben o la zona ya tiene todas las suyas (ver filasMaximas)
     */
    public void agregarFila(Grupo zona) {
        verificarModelo();
        if (filasEn(zona) >= filasMaximas(zona)) {
            throw new IllegalStateException("El " + modelo.nombre() + " lleva como mucho " + filasMaximas(zona)
                    + " filas de " + nombreDe(zona));
        }
        agregarFila();
        switch (zona) {
            case LUJO -> filasLujo++;
            case ASISTENCIA -> filasAsistencia++;
            case ECONOMICA -> { } // la fila nueva, al final, ya es de económica
        }
    }

    /**
     * Quita una fila de una zona: se borra la última fila de la matriz y se
     * corre el límite de la zona, así que las otras zonas no pierden filas.
     *
     * @param zona la zona que pierde una fila
     * @throws IllegalStateException si no se ha elegido un modelo o la zona ya no tiene filas
     */
    public void borrarFila(Grupo zona) {
        verificarModelo();
        if (filasEn(zona) == 0) {
            throw new IllegalStateException("Ya no quedan filas de " + nombreDe(zona) + " para quitar");
        }
        mapa.borrarFila();
        switch (zona) {
            case LUJO -> filasLujo--;
            case ASISTENCIA -> filasAsistencia--;
            case ECONOMICA -> { } // la que se borró, la última, era de económica
        }
    }

    /**
     * Cambia cuántas de las primeras filas son de clase de lujo, sin pasar
     * de las filas que no son de asistencia ni de su tope.
     *
     * @param v las filas que se quieren
     * @return las filas de lujo que quedaron
     * @throws IllegalStateException si todavía no se ha elegido un modelo
     */
    public int cambiarFilasLujo(int v) {
        verificarModelo();
        filasLujo = Math.max(0, Math.min(Math.min(v, filasMaximas(Grupo.LUJO)), filas() - filasAsistencia));
        return filasLujo;
    }

    /**
     * Cambia cuántas filas, justo después de las de lujo, son para quienes
     * necesitan asistencia, sin pasar de las filas que no son de lujo ni de su tope.
     *
     * @param v las filas que se quieren
     * @return las filas de asistencia que quedaron
     * @throws IllegalStateException si todavía no se ha elegido un modelo
     */
    public int cambiarFilasAsistencia(int v) {
        verificarModelo();
        filasAsistencia = Math.max(0, Math.min(Math.min(v, filasMaximas(Grupo.ASISTENCIA)), filas() - filasLujo));
        return filasAsistencia;
    }

    /**
     * Devuelve la zona de una fila: lujo, asistencia o económica.
     *
     * @param fila la fila, desde 0
     * @return el grupo de los asientos de esa fila
     */
    public Grupo zonaDe(int fila) {
        if (fila < filasLujo) {
            return Grupo.LUJO;
        }
        return fila < filasLujo + filasAsistencia ? Grupo.ASISTENCIA : Grupo.ECONOMICA;
    }

    /**
     * Cambia el precio del tiquete de una zona, sin salirse de PRECIO_MINIMO y PRECIO_MAXIMO.
     *
     * @param zona   la zona
     * @param precio el precio que se quiere
     * @return el precio que quedó
     */
    public int cambiarPrecio(Grupo zona, int precio) {
        precios[zona.ordinal()] = Math.max(PRECIO_MINIMO, Math.min(PRECIO_MAXIMO, precio));
        return precios[zona.ordinal()];
    }

    /**
     * Pone en cada zona el precio de referencia de un destino (lo que la gente espera pagar).
     *
     * @param destino el destino del vuelo
     */
    public void ponerPreciosDe(Destino destino) {
        for (Grupo zona : Grupo.values()) {
            cambiarPrecio(zona, Economia.precioReferencia(destino, zona, modelo));
        }
    }

    /**
     * Carga combustible en el avión, sin pasarse de lo que le cabe.
     *
     * @param litros los litros que se quieren tener en el tanque
     * @return los litros que quedaron
     * @throws IllegalStateException si todavía no se ha elegido un modelo
     */
    public int cargarCombustible(int litros) {
        verificarModelo();
        this.litros = Math.max(0, Math.min(modelo.tanque(), litros));
        return this.litros;
    }

    /**
     * Indica si después de este asiento hay un pasillo (uno cada tres asientos, nunca al final).
     *
     * @param columna  la columna del asiento, desde 0
     * @param columnas cuántos asientos tiene la fila
     * @return true si después de esa columna va un pasillo
     */
    public static boolean hayPasilloDespues(int columna, int columnas) {
        return (columna + 1) % ASIENTOS_POR_BLOQUE == 0 && columna < columnas - 1;
    }

    /**
     * Devuelve true si ya se eligió un modelo de avión.
     *
     * @return true si ya se eligió un modelo de avión
     */
    public boolean hayModelo() {
        return modelo != null;
    }

    /**
     * Devuelve el modelo elegido, o null si todavía no hay.
     *
     * @return el modelo elegido, o null si todavía no hay
     */
    public ModeloAvion getModelo() {
        return modelo;
    }

    /**
     * Devuelve cuántas filas tiene ahora el avión (0 si no hay modelo).
     *
     * @return cuántas filas tiene ahora el avión (0 si no hay modelo)
     */
    public int filas() {
        return mapa == null ? 0 : mapa.filas();
    }

    /**
     * Devuelve cuántos asientos hay por fila (0 si no hay modelo).
     *
     * @return cuántos asientos hay por fila (0 si no hay modelo)
     */
    public int columnas() {
        return mapa == null ? 0 : mapa.columnas();
    }

    /**
     * Devuelve el total de asientos del avión (filas x columnas).
     *
     * @return el total de asientos del avión (filas x columnas)
     */
    public int capacidad() {
        return filas() * columnas();
    }

    /**
     * Devuelve cuántas de las primeras filas son de clase de lujo.
     *
     * @return cuántas de las primeras filas son de clase de lujo
     */
    public int getFilasLujo() {
        return filasLujo;
    }

    /**
     * Devuelve cuántas filas, después de las de lujo, son para quienes necesitan asistencia.
     *
     * @return cuántas filas, después de las de lujo, son para quienes necesitan asistencia
     */
    public int getFilasAsistencia() {
        return filasAsistencia;
    }

    /**
     * Devuelve cuántas filas tiene una zona.
     *
     * @param zona la zona
     * @return cuántas filas son de esa zona
     */
    public int filasEn(Grupo zona) {
        return switch (zona) {
            case LUJO -> filasLujo;
            case ASISTENCIA -> filasAsistencia;
            case ECONOMICA -> filas() - filasLujo - filasAsistencia;
        };
    }

    /**
     * Devuelve un asiento del mapa.
     *
     * @param fila    la fila, desde 0
     * @param columna la columna, desde 0
     * @return el asiento
     * @throws IllegalStateException     si todavía no se ha elegido un modelo
     * @throws IndexOutOfBoundsException si el asiento no existe
     */
    public Asiento obtenerAsiento(int fila, int columna) {
        verificarModelo();
        return mapa.obtener(fila, columna);
    }

    /**
     * Devuelve cuántos asientos tiene una zona.
     *
     * @param zona la zona
     * @return sus filas por los asientos de cada fila
     */
    public int asientosEn(Grupo zona) {
        return filasEn(zona) * columnas();
    }

    /**
     * Devuelve el precio del tiquete de una zona.
     *
     * @param zona la zona
     * @return el precio, en pesos
     */
    public int getPrecio(Grupo zona) {
        return precios[zona.ordinal()];
    }

    /**
     * Devuelve cuánto se recibe si se venden todos los asientos, cada zona a su precio (0 si no hay modelo).
     *
     * @return la suma, por zona, de los asientos por el precio
     */
    public long valorVenta() {
        long total = 0;
        for (Grupo zona : Grupo.values()) {
            total += (long) asientosEn(zona) * getPrecio(zona);
        }
        return total;
    }

    /**
     * Devuelve cuántos tiquetes de una zona se venden con su precio actual, para un destino.
     *
     * @param zona    la zona
     * @param destino a dónde va el vuelo (de ahí sale el precio de referencia)
     * @return cuántos se venden (ver Economia.vendidos)
     */
    public int vendidos(Grupo zona, Destino destino) {
        return vendidosA(zona, destino, getPrecio(zona));
    }

    /**
     * Cuántos tiquetes de una zona se venderían a otro precio, con la hora y
     * la confianza de ahora. En un jet privado la hora no importa y la gente
     * paga más sin pensarlo tanto (ver Economia.PRIVADO_AL_REFERENCIA).
     */
    private int vendidosA(Grupo zona, Destino destino, int precio) {
        int referencia = Economia.precioReferencia(destino, zona, modelo);
        if (modelo != null && modelo.privado()) {
            return Economia.vendidos(asientosEn(zona), precio, referencia, factorConfianza(),
                    Economia.PRIVADO_AL_REFERENCIA, Economia.PRIVADO_CAIDA_POR_MITAD);
        }
        return Economia.vendidos(asientosEn(zona), precio, referencia, factorDemanda() * factorConfianza(),
                ventas.getAlReferencia(), ventas.getCaidaPorMitad());
    }

    /**
     * Devuelve lo más que se puede cobrar en una zona sin que le sobren
     * asientos. Sirve cuando hay más gente que asientos (en las horas pico,
     * por ejemplo): hasta ese precio, la zona sigue llena.
     *
     * @param zona    la zona
     * @param destino a dónde va el vuelo
     * @return el precio, en múltiplos de REDONDEO_PRECIO (0 si la zona no
     *         tiene asientos o no se llena ni al precio más bajo)
     */
    public int precioParaLlenar(Grupo zona, Destino destino) {
        int asientos = asientosEn(zona);
        if (asientos == 0 || vendidosA(zona, destino, PRECIO_MINIMO) < asientos) {
            return 0;
        }
        // Búsqueda binaria en pasos de REDONDEO_PRECIO: a más precio, se vende lo mismo o menos
        int lleno = PRECIO_MINIMO / REDONDEO_PRECIO;       // a este precio se llena
        int noLleno = PRECIO_MAXIMO / REDONDEO_PRECIO + 1; // y a este ya no (no se puede poner)
        while (noLleno - lleno > 1) {
            int medio = (lleno + noLleno) >>> 1;
            if (vendidosA(zona, destino, medio * REDONDEO_PRECIO) >= asientos) {
                lleno = medio;
            } else {
                noLleno = medio;
            }
        }
        return lleno * REDONDEO_PRECIO;
    }

    /**
     * Devuelve cuánto suben o bajan los botones de precio de una zona: el 5 %
     * de su precio de referencia (PASO_PRECIO), en múltiplos de REDONDEO_PRECIO.
     * Así, en un vuelo corto el paso es pequeño y en uno largo, grande.
     *
     * @param zona    la zona
     * @param destino a dónde va el vuelo
     * @return el paso, en pesos (al menos REDONDEO_PRECIO)
     */
    public static int pasoDePrecio(Grupo zona, Destino destino) {
        return pasoDePrecio(zona, destino, null);
    }

    /**
     * Devuelve cuánto suben o bajan los botones de precio de una zona en un
     * avión (en el jet privado, el paso sale de su referencia, que es más alta).
     *
     * @param zona    la zona
     * @param destino a dónde va el vuelo
     * @param modelo  el avión, o null para uno de pasajeros
     * @return el paso, en pesos (al menos REDONDEO_PRECIO)
     */
    public static int pasoDePrecio(Grupo zona, Destino destino, ModeloAvion modelo) {
        long paso = Math.round(Economia.precioReferencia(destino, zona, modelo) * PASO_PRECIO / REDONDEO_PRECIO)
                * REDONDEO_PRECIO;
        return (int) Math.max(REDONDEO_PRECIO, paso);
    }

    /**
     * Dice de dónde sale el factor de confianza: después de un aterrizaje de
     * emergencia, la gente compra menos (lo pone Historia). Sin esto, es 1.
     *
     * @param factor de dónde se lee el factor (1 = normal, 0,8 = un 20 % menos)
     */
    public void setFactorConfianza(DoubleSupplier factor) {
        this.factorConfianza = factor;
    }

    /**
     * Devuelve el factor de confianza: menos de 1 si la jornada anterior
     * terminó en un aterrizaje de emergencia (ver Economia.MALA_PRENSA).
     *
     * @return el factor (1 = normal)
     */
    public double factorConfianza() {
        return factorConfianza.getAsDouble();
    }

    /**
     * Dice de dónde sale el factor de demanda por la hora de salida (lo pone
     * Simulador: sale de la pista). Sin esto, el factor es 1.
     *
     * @param factor de dónde se lee el factor (1 = normal, 1,15 = un 15 % más)
     */
    public void setFactorDemanda(DoubleSupplier factor) {
        this.factorDemanda = factor;
    }

    /**
     * Devuelve el factor de demanda por la hora de salida: en las horas pico se
     * venden más tiquetes (ver Economia.factorHorario).
     *
     * @return el factor (1 = normal)
     */
    public double factorDemanda() {
        return factorDemanda.getAsDouble();
    }

    /**
     * Devuelve cuántos tiquetes se venden en todo el avión, con los precios actuales.
     *
     * @param destino a dónde va el vuelo
     * @return la suma de lo vendido en cada zona
     */
    public int vendidos(Destino destino) {
        int total = 0;
        for (Grupo zona : Grupo.values()) {
            total += vendidos(zona, destino);
        }
        return total;
    }

    /**
     * Devuelve los litros de combustible que tiene cargados el avión (0 si no hay modelo).
     *
     * @return los litros cargados
     */
    public int getLitros() {
        return litros;
    }

    private static String nombreDe(Grupo zona) {
        return switch (zona) {
            case LUJO -> "lujo";
            case ASISTENCIA -> "asistencia";
            case ECONOMICA -> "económica";
        };
    }

    private void verificarModelo() {
        if (mapa == null) {
            throw new IllegalStateException("Primero elige un modelo de avión");
        }
    }
}
