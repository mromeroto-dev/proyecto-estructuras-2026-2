package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.modelo.Asiento;
import estructuras.modelo.Destino;
import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Ruta;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloDestinos.Averia;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import estructuras.simulacion.ModuloPista.Despegue;
import java.time.LocalDate;
import java.util.Random;

/**
 * Una jornada del modo historia: un vuelo de principio a fin, con el destino
 * y el avión que se eligieron (ver Historia). Las cuentas salen de Economia.
 *
 * - Venta: en cada zona se venden más o menos tiquetes según su precio,
 *   comparado con el de referencia del destino. Los asientos no vendidos van
 *   vacíos.
 * - Muestra: no pasan por migración todos los que compraron, sino un
 *   porcentaje de ellos (con un tope, si se pone), repartido entre las zonas
 *   según lo vendido en cada una (y al menos uno por zona). Cada pasajero de
 *   la muestra trae su asiento y la clase de su zona. Llegan a la fila en
 *   desorden.
 * - Manifiesto: lo que el oficial decide con la muestra se extiende a todo el
 *   vuelo. Si aprobó a 9 de 10, viaja el 90 % de los que compraron, sin
 *   importar la clase: los aprobados de la muestra, en sus asientos, y los
 *   demás al azar entre los otros vendidos, de cualquier clase (así, rechazar
 *   al único de lujo de la muestra no deja vacía la clase de lujo). Los
 *   asientos de los rechazados quedan vacíos (y se les devuelve el tiquete).
 * - Vuelo y dinero: con los que viajan se sabe cuánto combustible se gastó y
 *   si alcanzó. Al despegar se sabe cuánto esperó en la pista. Con eso (y lo
 *   que cobró el técnico del índice, si se le llamó), cuánto se ganó o se perdió.
 * - Ruta: el vuelo sigue la ruta que se eligió (ver Ruta y ModuloRutas). En
 *   cada escala se vuelve a llenar el tanque (y esa recarga se paga), así que
 *   el combustible se revisa tramo por tramo: si en uno no alcanza, el avión
 *   no llega a la parada siguiente y hay aterrizaje de emergencia.
 */
public class Jornada {

    /** Cómo llegó el vuelo, según el combustible que sobró. */
    public enum Llegada {
        /** Sobró al menos la reserva de media hora. */
        CON_RESERVA("Llegó con la reserva de combustible"),
        /** Llegó, pero gastando parte de la reserva: hay multa. */
        SIN_RESERVA("Llegó sin la reserva mínima de combustible"),
        /** No alcanzó: aterrizó en otro aeropuerto. */
        EMERGENCIA("No alcanzó el combustible: aterrizaje de emergencia");

        private final String descripcion;

        Llegada(String descripcion) {
            this.descripcion = descripcion;
        }

        /**
         * Devuelve qué pasó, para mostrarlo en pantalla.
         *
         * @return qué pasó
         */
        @Override
        public String toString() {
            return descripcion;
        }
    }

    private static final int ZONAS = Grupo.values().length;

    /** Un asiento vendido que no es de la muestra, con su zona. */
    private record Libre(Asiento asiento, Grupo zona) {
    }

    private final int numero;
    private final LocalDate fecha;
    private final Ruta ruta;
    private final Destino destino;
    private final ModeloAvion modelo;
    private final int capacidad;
    private final int litros;
    private final int porcentaje;
    private final GeneradorPasajeros generador;    // los que viajan sin haber pasado por la muestra

    // Por zona (el índice es grupo.ordinal())
    private final int[] asientos = new int[ZONAS];
    private final int[] precios = new int[ZONAS];
    private final int[] vendidos = new int[ZONAS];
    private final int[] enMuestra = new int[ZONAS];
    private final int[] aprobados = new int[ZONAS];
    private final int[] rechazados = new int[ZONAS];
    private final int[] indebidos = new int[ZONAS];   // aprobados que no debían pasar
    private final int[] aBordo = new int[ZONAS];
    private final Arreglo<Libre> libres = new Arreglo<>(); // vendidos que no son de la muestra, de todas las zonas, al azar

    private final Arreglo<Expediente> muestra = new Arreglo<>();  // en el orden en que llegan a la fila
    private Cola<Expediente> porLlegar = new Cola<>();
    private int especiales;        // los que llegan a migración sin ser de la muestra (ver Encargos)
    private Arreglo<Pasajero> manifiesto;  // null hasta que termina la migración
    private int aciertos;
    private int errores;
    private int decomisados;
    private int erroresDeProcedimiento;    // aprobados que sí debían pasar, pero con un error al decomisar
    private int rechazosIndebidos;          // rechazados que sí debían pasar
    private boolean terminada;

    // Lo que sale al cerrar la migración (ya se sabe quiénes viajan)
    private long ingresos;
    private double tiquetesDeMulta = Economia.TIQUETES_DE_MULTA;
    private long multas;
    private int litrosGastados;    // en cada tramo, nunca más de lo cargado
    private int litrosRecargados;  // lo que se volvió a cargar en las escalas a las que llegó
    private int litrosFaltantes;   // lo que faltó para llegar (0 si alcanzó)
    private int litrosReserva;     // la del tramo más largo
    private int tramoEmergencia = -1; // en qué tramo se vació el tanque (-1 si alcanzó)
    private int tramoSinReserva = -1; // el primer tramo al que se llegó sin la reserva (-1 si ninguno)
    private int sobraronSinReserva;   // lo que sobró al llegar en ese tramo
    private int reservaSinReserva;    // y la reserva que pedía ese tramo
    private int litrosAlLlegar;       // lo que sobró al llegar al destino (0 si no llegó)
    private Llegada llegada;
    private long costoLlegada;   // la multa sin reserva o el aterrizaje de emergencia

    // La pista: la hora pedida y, al terminar el abordaje, el despegue
    private int franjaPedida = ModuloPista.FRANJA_INICIAL;
    private double factorDemanda = 1.0;
    private Despegue despegue;   // null hasta que despega
    private long costoRetraso;

    // El vuelo (el minijuego): se sabe al aterrizar
    private boolean volo;
    private int obstaculos;
    private int esquivados;
    private int intervenciones;
    private int litrosManiobras;
    private int[] maniobrasPorTramo;   // los litros de las maniobras sin alerta en cada tramo
    private int[] ahorroPorTramo;      // los litros que no se gastaron en cada tramo por la habilidad del copiloto
    private int litrosDevueltos;       // lo que se ahorró en el último tramo: no se usó y se devuelve
    private double mejorReaccion;
    private int maniobrasSinAlerta;
    private long cobroCopiloto;
    private int kmQueFaltaron;     // en un aterrizaje de emergencia, a cuántos km de la parada a la que iba bajó
    private double confianza = 1.0; // lo que se vendió por la confianza de la gente (menos de 1 tras una emergencia)

    // El índice, si la jornada empezó con él averiado (averia null si no)
    private Averia averiaIndice;
    private int rotacionesAMano;
    private int rotacionesDelTecnico;
    private int nivelesCobrados;
    private long costoIndice;

    // Los encargos de Atigrardo y la DIAN (0 si no hubo)
    private long ingresosEncargos;
    private long descuentosEncargos;
    private long pagosDian;

    /**
     * Crea la jornada: vende los tiquetes y arma la muestra de pasajeros para migración.
     *
     * @param numero      el número de la jornada, desde 1
     * @param fecha       la fecha del día (define qué pasaportes están vencidos)
     * @param asientos    el módulo de asientos, con el avión, sus zonas, los precios y el combustible
     * @param destino     a dónde va el vuelo
     * @param porcentaje  qué porcentaje de los tiquetes vendidos pasa por migración
     * @param expedientes de dónde salen los pasajeros de la muestra
     * @param generador   de dónde salen los demás pasajeros que viajan
     * @param azar        para elegir los asientos y el orden de llegada
     * @throws IllegalStateException si no hay un modelo elegido o el avión no tiene asientos
     */
    public Jornada(int numero, LocalDate fecha, ModuloAsientos asientos, Destino destino, int porcentaje,
            GeneradorExpedientes expedientes, GeneradorPasajeros generador, Random azar) {
        this(numero, fecha, asientos, Ruta.directa(ModuloRutas.ORIGEN, destino), porcentaje, expedientes, generador, azar);
    }

    /**
     * Crea la jornada con una ruta que puede tener escalas: vende los tiquetes
     * (con el precio de referencia de su destino) y arma la muestra de pasajeros para migración.
     *
     * @param numero      el número de la jornada, desde 1
     * @param fecha       la fecha del día (define qué pasaportes están vencidos)
     * @param asientos    el módulo de asientos, con el avión, sus zonas, los precios y el combustible
     * @param ruta        por dónde va el vuelo, de Bogotá a su destino
     * @param porcentaje  qué porcentaje de los tiquetes vendidos pasa por migración
     * @param expedientes de dónde salen los pasajeros de la muestra
     * @param generador   de dónde salen los demás pasajeros que viajan
     * @param azar        para elegir los asientos y el orden de llegada
     * @throws IllegalStateException si no hay un modelo elegido o el avión no tiene asientos
     */
    public Jornada(int numero, LocalDate fecha, ModuloAsientos asientos, Ruta ruta, int porcentaje,
            GeneradorExpedientes expedientes, GeneradorPasajeros generador, Random azar) {
        this(numero, fecha, asientos, ruta, porcentaje, Integer.MAX_VALUE, expedientes, generador, azar);
    }

    /**
     * Crea la jornada con una ruta y un tope para la muestra: vende los
     * tiquetes y arma la muestra de pasajeros para migración, que no pasa de
     * ese tope (salvo por el que va en cada zona con tiquetes vendidos).
     *
     * @param numero      el número de la jornada, desde 1
     * @param fecha       la fecha del día (define qué pasaportes están vencidos)
     * @param asientos    el módulo de asientos, con el avión, sus zonas, los precios y el combustible
     * @param ruta        por dónde va el vuelo, de Bogotá a su destino
     * @param porcentaje  qué porcentaje de los tiquetes vendidos pasa por migración
     * @param tope        cuántos pasan como mucho
     * @param expedientes de dónde salen los pasajeros de la muestra
     * @param generador   de dónde salen los demás pasajeros que viajan
     * @param azar        para elegir los asientos y el orden de llegada
     * @throws IllegalStateException si no hay un modelo elegido o el avión no tiene asientos
     */
    public Jornada(int numero, LocalDate fecha, ModuloAsientos asientos, Ruta ruta, int porcentaje, int tope,
            GeneradorExpedientes expedientes, GeneradorPasajeros generador, Random azar) {
        if (!asientos.hayModelo() || asientos.capacidad() == 0) {
            throw new IllegalStateException("La jornada necesita un avión con asientos");
        }
        this.numero = numero;
        this.fecha = fecha;
        this.ruta = ruta;
        this.destino = ruta.destino();
        this.maniobrasPorTramo = new int[ruta.tramos()];
        this.ahorroPorTramo = new int[ruta.tramos()];
        this.modelo = asientos.getModelo();
        this.capacidad = asientos.capacidad();
        this.litros = asientos.getLitros();
        this.porcentaje = porcentaje;
        this.generador = generador;

        // Los asientos de cada zona
        Arreglo<Arreglo<Asiento>> asientosZona = new Arreglo<>();
        for (int z = 0; z < ZONAS; z++) {
            asientosZona.agregar(new Arreglo<>());
        }
        for (int i = 0; i < asientos.filas(); i++) {
            Arreglo<Asiento> zona = asientosZona.obtener(asientos.zonaDe(i).ordinal());
            for (int j = 0; j < asientos.columnas(); j++) {
                zona.agregar(asientos.obtenerAsiento(i, j));
            }
        }
        int totalVendidos = 0;
        for (Grupo g : Grupo.values()) {
            int z = g.ordinal();
            this.asientos[z] = asientosZona.obtener(z).longitud();
            precios[z] = asientos.getPrecio(g);
            vendidos[z] = asientos.vendidos(g, destino);
            totalVendidos += vendidos[z];
        }
        // En el jet privado pasan todos (son pocos): si no, uno solo representaría a todo el avión y un error
        // se cobraría como si fueran todos
        int cuantos = modelo.privado() ? totalVendidos : Math.round(totalVendidos * porcentaje / 100f);
        repartirMuestra(Math.max(1, Math.min(tope, cuantos)), totalVendidos);

        // En cada zona se barajan sus asientos: los primeros se vendieron, y de esos, los primeros son la muestra
        for (Grupo g : Grupo.values()) {
            int z = g.ordinal();
            Arreglo<Asiento> barajados = copiar(asientosZona.obtener(z));
            barajar(barajados, azar);
            for (int k = 0; k < vendidos[z]; k++) {
                if (k < enMuestra[z]) {
                    Expediente e = expedientes.generar(fecha, g);
                    e.getPasajero().setAsiento(barajados.obtener(k));
                    muestra.agregar(e);
                } else {
                    libres.agregar(new Libre(barajados.obtener(k), g));
                }
            }
        }
        barajar(muestra, azar); // llegan mezclados, no por zonas
        for (int k = 0; k < muestra.longitud(); k++) {
            porLlegar.encolar(muestra.obtener(k));
        }
        barajar(libres, azar);  // los demás que viajan salen de aquí, en este orden, sin mirar la clase
    }

    /**
     * Reparte el tamaño de la muestra entre las zonas, en proporción a lo
     * vendido en cada una (método del mayor residuo): cada zona recibe la
     * parte entera de su cuota, lo que falta va a las de mayor fracción y, al
     * final, cada zona con tiquetes vendidos recibe al menos un pasajero.
     */
    private void repartirMuestra(int tamano, int totalVendidos) {
        if (totalVendidos == 0) {
            return;
        }
        tamano = Math.min(tamano, totalVendidos);
        int repartidos = 0;
        for (int z = 0; z < ZONAS; z++) {
            enMuestra[z] = vendidos[z] * tamano / totalVendidos;
            repartidos += enMuestra[z];
        }
        while (repartidos < tamano) {
            int mejor = -1;
            long mejorResiduo = Long.MIN_VALUE;
            for (int z = 0; z < ZONAS; z++) {
                // La fracción que le falta a la zona, multiplicada por el total para no usar decimales
                long residuo = (long) vendidos[z] * tamano - (long) enMuestra[z] * totalVendidos;
                if (enMuestra[z] < vendidos[z] && residuo > mejorResiduo) {
                    mejor = z;
                    mejorResiduo = residuo;
                }
            }
            enMuestra[mejor]++;
            repartidos++;
        }
        for (int z = 0; z < ZONAS; z++) {
            if (vendidos[z] > 0 && enMuestra[z] == 0) {
                enMuestra[z] = 1;
            }
        }
    }

    /**
     * Mete en la fila de llegada a alguien que no es de la muestra, en un
     * puesto al azar (nunca el primero, para que no llegue de una).
     *
     * @param e    el que llega
     * @param azar de dónde sale su puesto
     */
    void colar(Expediente e, Random azar) {
        int n = porLlegar.longitud();
        int puesto = n == 0 ? 0 : 1 + azar.nextInt(n);
        Cola<Expediente> nueva = new Cola<>();
        for (int k = 0; k < n; k++) {
            if (k == puesto) {
                nueva.encolar(e);
            }
            nueva.encolar(porLlegar.desencolar());
        }
        if (puesto == n) {
            nueva.encolar(e);
        }
        porLlegar = nueva;
        especiales++;
    }

    /**
     * Cambia la multa por cada pasajero que representa el que no debía pasar
     * (cada ciclo tiene la suya, ver ConfiguracionMigracion).
     *
     * @param porcentaje en porcentaje de un tiquete suyo
     */
    void ponerMulta(int porcentaje) {
        tiquetesDeMulta = porcentaje / 100.0;
    }

    /**
     * Saca de la fila de llegada al siguiente pasajero de la muestra (o a
     * alguien especial que se metió en ella).
     *
     * @return el expediente del pasajero que llega a migración
     * @throws IllegalStateException si ya llegaron todos
     */
    public Expediente siguienteLlegada() {
        if (porLlegar.esVacia()) {
            throw new IllegalStateException("Ya llegaron todos los pasajeros de la jornada: atiende a los que quedan en la fila");
        }
        return porLlegar.desencolar();
    }

    /**
     * Cierra la migración: cuenta las decisiones del oficial por zona, arma el
     * manifiesto extendiendo a todo el vuelo la proporción de aprobados de la
     * muestra (los demás que viajan se eligen al azar, de cualquier clase), y
     * con los que viajan hace las cuentas del vuelo.
     *
     * @param migracion el módulo de migración, con las decisiones de esta jornada
     * @throws IllegalStateException si la migración ya se cerró
     */
    public void cerrarMigracion(ModuloMigracion migracion) {
        if (manifiesto != null) {
            throw new IllegalStateException("La migración de esta jornada ya se cerró");
        }
        manifiesto = new Arreglo<>();
        for (int k = 0; k < migracion.cantidadDecisiones(); k++) {
            ResultadoDecision r = migracion.decision(k);
            Pasajero p = r.expediente().getPasajero();
            int z = Grupo.de(p).ordinal();
            if (r.aprobado()) {
                aprobados[z]++;
                manifiesto.agregar(p);
                if (!r.debiaPasar()) {
                    indebidos[z]++;
                } else if (!r.acierto()) {
                    erroresDeProcedimiento++;
                }
            } else {
                rechazados[z]++;
                if (r.debiaPasar()) {
                    rechazosIndebidos++;
                }
            }
        }
        aciertos = migracion.getAciertos();
        errores = migracion.getErrores();
        decomisados = migracion.cantidadDecomisados();

        // Si de 10 aprobó 9, viaja el 90 % de los que compraron (redondeado): los aprobados, en sus
        // asientos, y los demás, los primeros de los otros vendidos (que están barajados, sin mirar la clase)
        for (int z = 0; z < ZONAS; z++) {
            aBordo[z] = aprobados[z];
        }
        int otros = Math.max(0, Math.min(extender(totalAprobados()) - totalAprobados(), libres.longitud()));
        for (int k = 0; k < otros; k++) {
            Libre l = libres.obtener(k);
            Pasajero p = generador.generar(l.zona());
            p.setAsiento(l.asiento());
            manifiesto.agregar(p);
            aBordo[l.zona().ordinal()]++;
        }

        multas = (long) erroresDeProcedimiento * Economia.MULTA_PROCEDIMIENTO;
        for (int z = 0; z < ZONAS; z++) {
            ingresos += (long) aBordo[z] * precios[z];
            // Los que no debían pasar también se extienden al vuelo: por cada uno, la multa es de
            // tantos tiquetes suyos por cada pasajero que representa
            multas += Math.round(Math.min(extender(indebidos[z]), totalABordo()) * tiquetesDeMulta * precios[z]);
        }
        calcularVuelo();
    }

    /** Cuántos de los que compraron corresponden a {@code deLaMuestra} pasajeros de la muestra. */
    private int extender(int deLaMuestra) {
        return muestra.longitud() == 0 ? 0 : Math.round((float) totalVendidos() * deLaMuestra / muestra.longitud());
    }

    /**
     * El combustible que se gasta con los que viajan (más el de las maniobras
     * sin alerta, cuando ya se voló), tramo por tramo: cada tramo sale con el
     * tanque como se cargó en Bogotá (en cada escala se recarga lo que gastó
     * el anterior). Si en un tramo no alcanza, ahí hay aterrizaje de
     * emergencia y los que siguen no se vuelan; si en alguno se llega con
     * menos que su reserva, hay multa (una sola).
     */
    private void calcularVuelo() {
        int viajan = totalABordo();
        litrosGastados = 0;
        litrosRecargados = 0;
        litrosFaltantes = 0;
        tramoEmergencia = -1;
        tramoSinReserva = -1;
        litrosAlLlegar = 0;
        litrosDevueltos = 0;
        llegada = Llegada.CON_RESERVA;
        costoLlegada = 0;
        int largo = ruta.tramoMasLargo();
        litrosReserva = Economia.litrosQueSeGastan(modelo, ruta.kmTramo(largo) + Economia.RESERVA_KM, viajan)
                - Economia.litrosQueSeGastan(modelo, ruta.kmTramo(largo), viajan);
        for (int i = 0; i < ruta.tramos(); i++) {
            int delTramo = Economia.litrosQueSeGastan(modelo, ruta.kmTramo(i), viajan);
            int reserva = Economia.litrosQueSeGastan(modelo, ruta.kmTramo(i) + Economia.RESERVA_KM, viajan)
                    - delTramo;
            int gasta = delTramo + maniobrasPorTramo[i] - ahorroPorTramo[i];
            int sobran = litros - gasta;
            litrosGastados += Math.min(litros, gasta); // no se puede gastar más de lo que había
            if (sobran < 0) {
                tramoEmergencia = i;
                litrosFaltantes = -sobran;
                llegada = Llegada.EMERGENCIA;
                costoLlegada = Economia.costoEmergencia(viajan);
                return;
            }
            if (sobran < reserva && llegada == Llegada.CON_RESERVA) {
                llegada = Llegada.SIN_RESERVA;
                costoLlegada = Economia.MULTA_SIN_RESERVA;
                tramoSinReserva = i;
                sobraronSinReserva = sobran;
                reservaSinReserva = reserva;
            }
            if (i < ruta.tramos() - 1) {
                litrosRecargados += gasta; // en la escala se llena otra vez
            } else {
                litrosAlLlegar = sobran;
                litrosDevueltos = ahorroPorTramo[i]; // en los otros tramos, lo ahorrado ya se dejó de recargar
            }
        }
    }

    /** Marca la jornada como terminada (ya abordaron todos los del manifiesto). */
    void terminar() {
        terminada = true;
    }

    /** Anota la hora de salida pedida y su factor de demanda (con él se vendió). */
    void anotarHorario(int franja, double factor) {
        franjaPedida = franja;
        factorDemanda = factor;
    }

    /** Anota con qué confianza de la gente se vendió (menos de 1 si la jornada anterior tuvo una emergencia). */
    void anotarConfianza(double factor) {
        confianza = factor;
    }

    /** Anota lo que pagó y lo que descontó Atigrardo por sus encargos, y lo que se le pagó a la DIAN. */
    void anotarEncargos(long ingresos, long descuentos, long dian) {
        ingresosEncargos = ingresos;
        descuentosEncargos = descuentos;
        pagosDian = dian;
    }

    /** Anota cómo se arregló el índice averiado y lo que cobró el técnico. */
    void anotarIndice(Averia averia, int aMano, int delTecnico, int niveles, long costo) {
        averiaIndice = averia;
        rotacionesAMano = aMano;
        rotacionesDelTecnico = delTecnico;
        nivelesCobrados = niveles;
        costoIndice = costo;
    }

    /**
     * El avión despega: sale en la primera franja con cupo desde la pedida
     * (si llueve, la pista aguanta la mitad), y el retraso se cobra.
     *
     * @param pista la pista del día
     * @param azar  de dónde sale si llueve o no
     */
    void despegar(ModuloPista pista, Random azar) {
        despegue = pista.despegar(azar);
        costoRetraso = Economia.costoRetraso(modelo, despegue.retraso(), ingresos);
    }

    /**
     * Empieza el vuelo de la jornada (el minijuego) con su avión, su destino,
     * los que viajan y el combustible cargado. La dificultad es el número de la jornada.
     *
     * @param vuelo el módulo del vuelo
     * @param azar  de dónde salen los obstáculos
     */
    void volar(ModuloVuelo vuelo, Random azar) {
        vuelo.empezar(numero, ruta, modelo, totalABordo(), capacidad, litros, azar);
    }

    /**
     * El vuelo llegó: anota los obstáculos esquivados, las intervenciones del
     * copiloto (y lo que cobró) y las maniobras sin alerta, y vuelve a hacer
     * las cuentas del combustible con lo que gastaron esas maniobras (pueden
     * comerse la reserva, o no alcanzar: entonces el tanque se vació antes de
     * llegar y hubo un aterrizaje de emergencia).
     *
     * @param vuelo el módulo del vuelo, ya terminado
     */
    void aterrizar(ModuloVuelo vuelo) {
        volo = true;
        kmQueFaltaron = vuelo.isEmergencia() ? vuelo.getKmQueFaltaron() : 0;
        obstaculos = vuelo.getResueltos();
        esquivados = vuelo.getEsquivados();
        intervenciones = vuelo.getIntervenciones();
        litrosManiobras = vuelo.getLitrosDeManiobras();
        for (int i = 0; i < maniobrasPorTramo.length; i++) {
            maniobrasPorTramo[i] = vuelo.getLitrosDeManiobrasEnTramo(i);
            ahorroPorTramo[i] = vuelo.getLitrosAhorradosEnTramo(i);
        }
        mejorReaccion = vuelo.getMejorReaccion();
        maniobrasSinAlerta = vuelo.getManiobrasSinAlerta();
        cobroCopiloto = vuelo.getCobrado();
        calcularVuelo();
    }

    // --- Consultas: el vuelo ---

    /**
     * Devuelve el número de la jornada, desde 1.
     *
     * @return el número de la jornada, desde 1
     */
    public int getNumero() {
        return numero;
    }

    /**
     * Devuelve la fecha del día.
     *
     * @return la fecha del día
     */
    public LocalDate getFecha() {
        return fecha;
    }

    /**
     * Devuelve a dónde va el vuelo.
     *
     * @return el destino
     */
    public Destino getDestino() {
        return destino;
    }

    /**
     * Devuelve por dónde va el vuelo: de Bogotá al destino, con sus escalas.
     *
     * @return la ruta
     */
    public Ruta getRuta() {
        return ruta;
    }

    /**
     * Devuelve el nombre del avión de la jornada.
     *
     * @return el nombre del avión de la jornada
     */
    public String getModelo() {
        return modelo.nombre();
    }

    /**
     * Devuelve el avión de la jornada.
     *
     * @return el avión de la jornada
     */
    public ModeloAvion getAvion() {
        return modelo;
    }

    /**
     * Devuelve qué porcentaje de los tiquetes vendidos se pidió que pasara por
     * migración (con el tope, pueden haber pasado menos: ver tamanoMuestra).
     *
     * @return el porcentaje de la muestra que se pidió
     */
    public int getPorcentaje() {
        return porcentaje;
    }

    /**
     * Devuelve los litros de combustible que se cargaron.
     *
     * @return los litros cargados
     */
    public int getLitros() {
        return litros;
    }

    // --- Consultas: la migración ---

    /**
     * Devuelve cuántos pasajeros tiene la muestra de migración.
     *
     * @return cuántos pasajeros tiene la muestra de migración
     */
    public int tamanoMuestra() {
        return muestra.longitud();
    }

    /**
     * Devuelve cuántos pasajeros de la muestra todavía no llegan a la fila.
     *
     * @return cuántos pasajeros de la muestra todavía no llegan a la fila
     */
    public int porLlegar() {
        return porLlegar.longitud();
    }

    /**
     * Devuelve true si la migración ya se cerró y el manifiesto está listo.
     *
     * @return true si la migración ya se cerró y el manifiesto está listo
     */
    public boolean migracionCerrada() {
        return manifiesto != null;
    }

    /**
     * Devuelve true si ya abordaron todos los del manifiesto.
     *
     * @return true si ya abordaron todos los del manifiesto
     */
    public boolean isTerminada() {
        return terminada;
    }

    /**
     * Devuelve los pasajeros que viajan, cada uno con su asiento.
     *
     * @return los pasajeros que viajan, cada uno con su asiento
     * @throws IllegalStateException si la migración todavía no se ha cerrado
     */
    public Arreglo<Pasajero> getManifiesto() {
        if (manifiesto == null) {
            throw new IllegalStateException("El manifiesto se arma al terminar la migración");
        }
        return manifiesto;
    }

    /**
     * Devuelve cuántos asientos tiene una zona.
     *
     * @param g la zona
     * @return cuántos asientos tiene esa zona
     */
    public int asientos(Grupo g) {
        return asientos[g.ordinal()];
    }

    /**
     * Devuelve el precio del tiquete de una zona en este vuelo.
     *
     * @param g la zona
     * @return el precio, en pesos
     */
    public int precio(Grupo g) {
        return precios[g.ordinal()];
    }

    /**
     * Devuelve cuántos tiquetes de una zona se vendieron.
     *
     * @param g la zona
     * @return cuántos se vendieron en esa zona
     */
    public int vendidos(Grupo g) {
        return vendidos[g.ordinal()];
    }

    /**
     * Devuelve cuántos pasajeros de una zona pasaron por migración.
     *
     * @param g la zona
     * @return cuántos de la muestra son de esa zona
     */
    public int enMuestra(Grupo g) {
        return enMuestra[g.ordinal()];
    }

    /**
     * Devuelve cuántos pasajeros de una zona aprobó el oficial (0 mientras no se cierre la migración).
     *
     * @param g la zona
     * @return cuántos aprobó de esa zona
     */
    public int aprobados(Grupo g) {
        return aprobados[g.ordinal()];
    }

    /**
     * Devuelve cuántos pasajeros de una zona rechazó el oficial (0 mientras no se cierre la migración).
     *
     * @param g la zona
     * @return cuántos rechazó de esa zona
     */
    public int rechazados(Grupo g) {
        return rechazados[g.ordinal()];
    }

    /**
     * Devuelve cuántos de la muestra aprobó el oficial aunque no debían pasar.
     *
     * @return los aprobados indebidos de la muestra (0 mientras no se cierre la migración)
     */
    public int totalIndebidos() {
        int t = 0;
        for (int z = 0; z < ZONAS; z++) {
            t += indebidos[z];
        }
        return t;
    }

    /**
     * Devuelve cuántos de la muestra rechazó el oficial aunque sí podían pasar.
     *
     * @return los rechazos indebidos (0 mientras no se cierre la migración)
     */
    public int getRechazosIndebidos() {
        return rechazosIndebidos;
    }

    /**
     * Devuelve cuántos aprobados debían pasar, pero con un error al decomisar.
     *
     * @return los errores de procedimiento (0 mientras no se cierre la migración)
     */
    public int getErroresDeProcedimiento() {
        return erroresDeProcedimiento;
    }

    /**
     * Devuelve cuántos pasajeros de una zona viajan (0 mientras no se cierre la migración).
     *
     * @param g la zona
     * @return cuántos viajan en esa zona
     */
    public int aBordo(Grupo g) {
        return aBordo[g.ordinal()];
    }

    /**
     * Devuelve el total de asientos del avión.
     *
     * @return el total de asientos del avión
     */
    public int capacidad() {
        return capacidad;
    }

    /**
     * Devuelve cuántos tiquetes se vendieron en total.
     *
     * @return cuántos tiquetes se vendieron
     */
    public int totalVendidos() {
        int t = 0;
        for (int z = 0; z < ZONAS; z++) {
            t += vendidos[z];
        }
        return t;
    }

    /**
     * Devuelve cuántos pasajeros de la muestra aprobó el oficial (0 mientras no se cierre la migración).
     *
     * @return cuántos aprobó en total
     */
    public int totalAprobados() {
        int a = 0;
        for (int z = 0; z < ZONAS; z++) {
            a += aprobados[z];
        }
        return a;
    }

    /**
     * Devuelve cuántos pasajeros viajan en total (0 mientras no se cierre la migración).
     *
     * @return cuántos pasajeros viajan en total
     */
    public int totalABordo() {
        return manifiesto == null ? 0 : manifiesto.longitud();
    }

    /**
     * Devuelve qué porcentaje de los asientos va ocupado.
     *
     * @return el porcentaje de asientos ocupados, de 0 a 100
     */
    public int ocupacion() {
        return Math.round(100f * totalABordo() / capacidad());
    }

    /**
     * Devuelve cuántas decisiones correctas tomó el oficial en la jornada.
     *
     * @return cuántas decisiones correctas tomó el oficial en la jornada
     */
    public int getAciertos() {
        return aciertos;
    }

    /**
     * Devuelve cuántas decisiones incorrectas tomó el oficial en la jornada.
     *
     * @return cuántas decisiones incorrectas tomó el oficial en la jornada
     */
    public int getErrores() {
        return errores;
    }

    /**
     * Devuelve cuántos objetos decomisó el oficial en la jornada.
     *
     * @return cuántos objetos decomisó el oficial en la jornada
     */
    public int getDecomisados() {
        return decomisados;
    }

    // --- Consultas: combustible y dinero (se saben al cerrar la migración) ---

    /**
     * Devuelve los litros que se gastaron en el viaje, en todos sus tramos.
     *
     * @return los litros gastados (en el tramo donde no alcanzó, todos los que llevaba)
     */
    public int getLitrosGastados() {
        return litrosGastados;
    }

    /**
     * Devuelve lo que se volvió a cargar en las escalas a las que llegó el avión.
     *
     * @return los litros recargados (0 si el vuelo es directo)
     */
    public int getLitrosRecargados() {
        return litrosRecargados;
    }

    /**
     * Devuelve lo que sobró en el tanque al llegar al destino.
     *
     * @return los litros que sobraron (0 si no llegó)
     */
    public int getLitrosAlLlegar() {
        return litrosAlLlegar;
    }

    /**
     * Devuelve el primer tramo al que se llegó sin la reserva mínima.
     *
     * @return el tramo, desde 0 (-1 si en todos se llegó con la reserva, o si no alcanzó)
     */
    public int getTramoSinReserva() {
        return tramoSinReserva;
    }

    /**
     * Devuelve lo que sobró al llegar en el tramo sin reserva.
     *
     * @return los litros que sobraron en ese tramo (0 si no hubo)
     */
    public int getSobraronSinReserva() {
        return tramoSinReserva < 0 ? 0 : sobraronSinReserva;
    }

    /**
     * Devuelve la reserva que pedía el tramo sin reserva.
     *
     * @return los litros de su reserva (0 si no hubo)
     */
    public int getReservaSinReserva() {
        return tramoSinReserva < 0 ? 0 : reservaSinReserva;
    }

    /**
     * Devuelve en qué tramo se vació el tanque.
     *
     * @return el tramo, desde 0 (-1 si alcanzó)
     */
    public int getTramoEmergencia() {
        return tramoEmergencia;
    }

    /**
     * Devuelve a qué parada iba el avión cuando se vació el tanque.
     *
     * @return la escala o el destino al que no llegó (null si alcanzó)
     */
    public Destino getParadaQueNoAlcanzo() {
        return tramoEmergencia < 0 ? null : ruta.parada(tramoEmergencia + 1);
    }

    /**
     * Devuelve los litros que faltaron para llegar.
     *
     * @return lo que faltó (0 si alcanzó)
     */
    public int getLitrosFaltantes() {
        return litrosFaltantes;
    }

    /**
     * Devuelve a cuántos kilómetros de la parada a la que iba (la escala o el
     * destino, ver getParadaQueNoAlcanzo) bajó el avión en el aterrizaje de emergencia.
     *
     * @return los km que faltaban (0 si llegó, o si todavía no vuela)
     */
    public int getKmQueFaltaron() {
        return kmQueFaltaron;
    }

    /**
     * Devuelve con qué confianza de la gente se vendieron los tiquetes: 1 normalmente, y menos si la
     * jornada anterior terminó en un aterrizaje de emergencia (ver Economia.MALA_PRENSA).
     *
     * @return el factor (0,8 = se vendió un 20 % menos)
     */
    public double getConfianza() {
        return confianza;
    }

    /**
     * Devuelve los litros de la reserva de media hora del tramo más largo, con la carga que llevó el avión.
     *
     * @return los litros de la reserva
     */
    public int getLitrosReserva() {
        return litrosReserva;
    }

    /**
     * Devuelve cómo llegó el vuelo, o null si la migración no se ha cerrado.
     *
     * @return cómo llegó el vuelo
     */
    public Llegada getLlegada() {
        return llegada;
    }

    /**
     * Devuelve lo que se recibió por los tiquetes de los que viajaron (a los rechazados se les devuelve).
     *
     * @return los ingresos, en pesos
     */
    public long getIngresos() {
        return ingresos;
    }

    /**
     * Devuelve lo que costó el combustible que se cargó en Bogotá y en las
     * escalas, menos lo que la habilidad del copiloto ahorró en el último
     * tramo (ver getLitrosDevueltos).
     *
     * @return el costo del combustible, en pesos
     */
    public long costoCombustible() {
        return (long) (litros + litrosRecargados - litrosDevueltos) * Economia.PRECIO_LITRO;
    }

    /**
     * Devuelve los litros que la habilidad del copiloto (el atajo o el
     * planeo) ahorró en el último tramo: no se usaron, así que no se cobran
     * (los de los otros tramos ya no se recargaron en la escala).
     *
     * @return los litros devueltos
     */
    public int getLitrosDevueltos() {
        return litrosDevueltos;
    }

    /**
     * Devuelve lo que costó operar el vuelo (tripulación, mantenimiento y
     * tasas, por hora de vuelo, y el tiempo en tierra de las escalas).
     *
     * @return el costo de operación, en pesos
     */
    public long costoOperacion() {
        return Economia.costoOperacion(modelo, ruta);
    }

    /**
     * Devuelve las multas de migración: por los que no debían pasar (extendidos a su zona) y por los errores de procedimiento.
     *
     * @return las multas, en pesos
     */
    public long getMultas() {
        return multas;
    }

    /**
     * Devuelve lo que costó la llegada: la multa por llegar sin reserva o el aterrizaje de emergencia.
     *
     * @return ese costo, en pesos (0 si llegó con la reserva)
     */
    public long getCostoLlegada() {
        return costoLlegada;
    }

    /**
     * Devuelve lo que se ganó (o, si es negativo, lo que se perdió) en la jornada.
     *
     * @return los ingresos menos todos los costos, en pesos
     */
    public long ganancia() {
        return ingresos - costoCombustible() - costoOperacion() - multas - costoLlegada - costoRetraso - costoIndice
                - cobroCopiloto + ingresosEncargos - descuentosEncargos - pagosDian;
    }

    // --- Consultas: los encargos ---

    /**
     * Devuelve cuántos llegan a migración sin ser de la muestra.
     *
     * @return los recomendados de Atigrardo y la DIAN
     */
    public int getEspeciales() {
        return especiales;
    }

    /**
     * Devuelve lo que pagó Atigrardo por sus encargos.
     *
     * @return en pesos
     */
    public long getIngresosEncargos() {
        return ingresosEncargos;
    }

    /**
     * Devuelve lo que descontó Atigrardo por rechazar a su gente.
     *
     * @return en pesos
     */
    public long getDescuentosEncargos() {
        return descuentosEncargos;
    }

    /**
     * Devuelve lo que se le pagó a la DIAN.
     *
     * @return en pesos
     */
    public long getPagosDian() {
        return pagosDian;
    }

    // --- Consultas: la pista ---

    /**
     * Devuelve la franja de salida que se pidió.
     *
     * @return la franja pedida (ver ModuloPista.hora)
     */
    public int getFranjaPedida() {
        return franjaPedida;
    }

    /**
     * Devuelve el factor de demanda de la hora pedida, con el que se vendieron los tiquetes.
     *
     * @return el factor (1 = normal)
     */
    public double getFactorDemanda() {
        return factorDemanda;
    }

    /**
     * Devuelve cómo despegó el vuelo, o null si todavía no despega.
     *
     * @return el despegue, o null
     */
    public Despegue getDespegue() {
        return despegue;
    }

    /**
     * Devuelve lo que costó el retraso en la pista.
     *
     * @return el costo, en pesos (0 si salió a tiempo o no ha despegado)
     */
    public long getCostoRetraso() {
        return costoRetraso;
    }

    // --- Consultas: el vuelo (el minijuego) ---

    /**
     * Indica si el vuelo ya llegó (ya se jugó el minijuego).
     *
     * @return true si ya aterrizó
     */
    public boolean yaVolo() {
        return volo;
    }

    /**
     * Devuelve cuántos obstáculos hubo en el vuelo.
     *
     * @return los obstáculos del vuelo (0 si no ha volado)
     */
    public int getObstaculos() {
        return obstaculos;
    }

    /**
     * Devuelve cuántos obstáculos esquivó el capitán.
     *
     * @return los esquivados
     */
    public int getEsquivados() {
        return esquivados;
    }

    /**
     * Devuelve cuántas veces tuvo que intervenir el copiloto.
     *
     * @return las intervenciones
     */
    public int getIntervenciones() {
        return intervenciones;
    }

    /**
     * Devuelve los litros que gastaron las maniobras sin alerta.
     *
     * @return los litros de más (ya están contados en getLitrosGastados)
     */
    public int getLitrosManiobras() {
        return litrosManiobras;
    }

    /**
     * Devuelve la reacción más rápida del capitán en el vuelo.
     *
     * @return los segundos de la mejor reacción (0 si no esquivó ninguno)
     */
    public double getMejorReaccion() {
        return mejorReaccion;
    }

    /**
     * Devuelve cuántas veces maniobró el capitán sin alerta en el vuelo.
     *
     * @return las maniobras sin alerta (cada una gastó combustible)
     */
    public int getManiobrasSinAlerta() {
        return maniobrasSinAlerta;
    }

    /**
     * Devuelve lo que cobró el copiloto por sus intervenciones en el vuelo.
     *
     * @return lo cobrado, en pesos (0 si no intervino)
     */
    public long getCobroCopiloto() {
        return cobroCopiloto;
    }

    // --- Consultas: el índice ---

    /**
     * Devuelve en qué mal orden quedó la rama averiada del índice al empezar la jornada.
     *
     * @return la avería, o null si la jornada empezó con el índice bien
     */
    public Averia getAveriaIndice() {
        return averiaIndice;
    }

    /**
     * Devuelve cuántas rotaciones se hicieron a mano para arreglar el índice.
     *
     * @return las rotaciones a mano
     */
    public int getRotacionesAMano() {
        return rotacionesAMano;
    }

    /**
     * Devuelve cuántas rotaciones simples hizo el técnico (una doble cuenta dos).
     *
     * @return las rotaciones del técnico (0 si no se le llamó)
     */
    public int getRotacionesDelTecnico() {
        return rotacionesDelTecnico;
    }

    /**
     * Devuelve cuántos niveles de más tenía el índice cuando se llamó al técnico.
     *
     * @return los niveles que cobró el técnico
     */
    public int getNivelesCobrados() {
        return nivelesCobrados;
    }

    /**
     * Devuelve lo que cobró el técnico del índice.
     *
     * @return el costo, en pesos (0 si se arregló a mano)
     */
    public long getCostoIndice() {
        return costoIndice;
    }

    // --- Ayudantes ---

    private static <T> Arreglo<T> copiar(Arreglo<T> a) {
        Arreglo<T> copia = new Arreglo<>();
        for (int k = 0; k < a.longitud(); k++) {
            copia.agregar(a.obtener(k));
        }
        return copia;
    }

    /** Fisher-Yates: de atrás hacia adelante, cada uno se intercambia con uno de los anteriores o consigo mismo. */
    private static <T> void barajar(Arreglo<T> a, Random azar) {
        for (int i = a.longitud() - 1; i > 0; i--) {
            int j = azar.nextInt(i + 1);
            T aux = a.obtener(i);
            a.asignar(i, a.obtener(j));
            a.asignar(j, aux);
        }
    }
}
