package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.modelo.Asiento;
import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.modelo.Pasajero;
import java.time.LocalDate;
import java.util.Random;

/**
 * Una jornada del modo historia: un vuelo de principio a fin, con el avión
 * que se eligió en Asientos (ver Historia).
 *
 * - Muestra: no pasan por migración todos los pasajeros del avión, sino un
 *   porcentaje de los asientos, repartido entre las zonas según cuántos
 *   asientos tiene cada una (y al menos uno por zona). Cada pasajero de la
 *   muestra ya trae su asiento, y su tiquete es de la clase de esa zona.
 *   Llegan a la fila en desorden.
 * - Manifiesto: lo que el oficial decide con la muestra se extiende a toda
 *   su zona. Si en económica aprobó a 9 de 10, viaja el 90 % de los asientos
 *   de económica: los 9 aprobados en sus asientos y otros pasajeros en
 *   asientos al azar. Los asientos de los rechazados quedan vacíos.
 * - Balance: cuántos viajaron en cada zona y cómo le fue al oficial.
 */
public class Jornada {

    private static final int ZONAS = Grupo.values().length;

    private final int numero;
    private final LocalDate fecha;
    private final String modelo;
    private final int porcentaje;
    private final GeneradorPasajeros generador;    // los que viajan sin haber pasado por la muestra

    // Por zona, en el orden de Grupo (el índice es grupo.ordinal())
    private final Arreglo<Arreglo<Asiento>> asientosZona = new Arreglo<>();
    private final Arreglo<Arreglo<Asiento>> libresZona = new Arreglo<>(); // los que no son de la muestra, en orden al azar
    private final int[] enMuestra = new int[ZONAS];
    private final int[] aprobados = new int[ZONAS];
    private final int[] rechazados = new int[ZONAS];
    private final int[] aBordo = new int[ZONAS];

    private final Arreglo<Expediente> muestra = new Arreglo<>();  // en el orden en que llegan a la fila
    private final Cola<Expediente> porLlegar = new Cola<>();
    private Arreglo<Pasajero> manifiesto;  // null hasta que termina la migración
    private int aciertos;
    private int errores;
    private int decomisados;
    private boolean terminada;

    /**
     * Crea la jornada y su muestra de pasajeros para migración.
     *
     * @param numero      el número de la jornada, desde 1
     * @param fecha       la fecha del día (define qué pasaportes están vencidos)
     * @param asientos    el módulo de asientos, con el avión y las zonas de la jornada
     * @param porcentaje  qué porcentaje de los asientos pasa por migración
     * @param expedientes de dónde salen los pasajeros de la muestra
     * @param generador   de dónde salen los demás pasajeros que viajan
     * @param azar        para elegir los asientos y el orden de llegada
     * @throws IllegalStateException si no hay un modelo elegido o el avión no tiene asientos
     */
    public Jornada(int numero, LocalDate fecha, ModuloAsientos asientos, int porcentaje,
            GeneradorExpedientes expedientes, GeneradorPasajeros generador, Random azar) {
        if (!asientos.hayModelo() || asientos.capacidad() == 0) {
            throw new IllegalStateException("La jornada necesita un avión con asientos");
        }
        this.numero = numero;
        this.fecha = fecha;
        this.modelo = asientos.getModelo().nombre();
        this.porcentaje = porcentaje;
        this.generador = generador;

        for (int z = 0; z < ZONAS; z++) {
            asientosZona.agregar(new Arreglo<>());
        }
        for (int i = 0; i < asientos.filas(); i++) {
            Arreglo<Asiento> zona = asientosZona.obtener(asientos.zonaDe(i).ordinal());
            for (int j = 0; j < asientos.columnas(); j++) {
                zona.agregar(asientos.obtenerAsiento(i, j));
            }
        }
        repartirMuestra(Math.max(1, Math.round(asientos.capacidad() * porcentaje / 100f)));

        // En cada zona se barajan sus asientos: los primeros son los de la muestra y el resto queda libre
        for (Grupo g : Grupo.values()) {
            Arreglo<Asiento> barajados = copiar(asientosZona.obtener(g.ordinal()));
            barajar(barajados, azar);
            Arreglo<Asiento> libres = new Arreglo<>();
            for (int k = 0; k < barajados.longitud(); k++) {
                if (k < enMuestra[g.ordinal()]) {
                    Expediente e = expedientes.generar(fecha, g);
                    e.getPasajero().setAsiento(barajados.obtener(k));
                    muestra.agregar(e);
                } else {
                    libres.agregar(barajados.obtener(k));
                }
            }
            libresZona.agregar(libres);
        }
        barajar(muestra, azar); // llegan mezclados, no por zonas
        for (int k = 0; k < muestra.longitud(); k++) {
            porLlegar.encolar(muestra.obtener(k));
        }
    }

    /**
     * Reparte el tamaño de la muestra entre las zonas, en proporción a sus
     * asientos (método del mayor residuo): cada zona recibe la parte entera de
     * su cuota, lo que falta va a las de mayor fracción y, al final, cada zona
     * con asientos recibe al menos un pasajero.
     */
    private void repartirMuestra(int tamano) {
        int capacidad = capacidad();
        int repartidos = 0;
        for (int z = 0; z < ZONAS; z++) {
            enMuestra[z] = asientos(z) * tamano / capacidad;
            repartidos += enMuestra[z];
        }
        while (repartidos < tamano) {
            int mejor = -1;
            long mejorResiduo = Long.MIN_VALUE;
            for (int z = 0; z < ZONAS; z++) {
                // La fracción que le falta a la zona, multiplicada por la capacidad para no usar decimales
                long residuo = (long) asientos(z) * tamano - (long) enMuestra[z] * capacidad;
                if (enMuestra[z] < asientos(z) && residuo > mejorResiduo) {
                    mejor = z;
                    mejorResiduo = residuo;
                }
            }
            enMuestra[mejor]++;
            repartidos++;
        }
        for (int z = 0; z < ZONAS; z++) {
            if (asientos(z) > 0 && enMuestra[z] == 0) {
                enMuestra[z] = 1;
            }
        }
    }

    /**
     * Saca de la fila de llegada al siguiente pasajero de la muestra.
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
     * Cierra la migración: cuenta las decisiones del oficial por zona y arma
     * el manifiesto, extendiendo a cada zona la proporción de aprobados de su
     * muestra. Los aprobados viajan en sus asientos y los demás se reparten en
     * asientos libres al azar.
     *
     * @param migracion el módulo de migración, con las decisiones de esta jornada
     * @throws IllegalStateException si la migración ya se cerró
     */
    public void cerrarMigracion(ModuloMigracion migracion) {
        if (manifiesto != null) {
            throw new IllegalStateException("La migración de esta jornada ya se cerró");
        }
        manifiesto = new Arreglo<>();
        for (int k = 0; k < migracion.cantidadAprobados(); k++) {
            Pasajero p = migracion.aprobado(k).getPasajero();
            aprobados[Grupo.de(p).ordinal()]++;
            manifiesto.agregar(p);
        }
        for (int k = 0; k < migracion.cantidadRechazados(); k++) {
            rechazados[Grupo.de(migracion.rechazado(k).getPasajero()).ordinal()]++;
        }
        aciertos = migracion.getAciertos();
        errores = migracion.getErrores();
        decomisados = migracion.cantidadDecomisados();

        for (Grupo g : Grupo.values()) {
            int z = g.ordinal();
            // Si de 10 aprobó 9, viaja el 90 % de la zona (redondeado)
            aBordo[z] = enMuestra[z] == 0 ? 0 : Math.round((float) asientos(z) * aprobados[z] / enMuestra[z]);
            Arreglo<Asiento> libres = libresZona.obtener(z);
            int otros = Math.min(aBordo[z] - aprobados[z], libres.longitud());
            for (int k = 0; k < otros; k++) {
                Pasajero p = generador.generar(g);
                p.setAsiento(libres.obtener(k));
                manifiesto.agregar(p);
            }
            aBordo[z] = aprobados[z] + otros;
        }
    }

    /** Marca la jornada como terminada (ya abordaron todos los del manifiesto). */
    void terminar() {
        terminada = true;
    }

    // --- Consultas ---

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
     * Devuelve el nombre del avión de la jornada.
     *
     * @return el nombre del avión de la jornada
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Devuelve qué porcentaje de los asientos pasó por migración.
     *
     * @return qué porcentaje de los asientos pasó por migración
     */
    public int getPorcentaje() {
        return porcentaje;
    }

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
        return asientos(g.ordinal());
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
        int c = 0;
        for (int z = 0; z < ZONAS; z++) {
            c += asientos(z);
        }
        return c;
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

    // --- Ayudantes ---

    private int asientos(int zona) {
        return asientosZona.obtener(zona).longitud();
    }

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
