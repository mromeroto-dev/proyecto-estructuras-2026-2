package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.simulacion.Historia.Etapa;

/**
 * Lo que queda de un ciclo ya terminado: es lo que se guarda en la casilla de
 * la partida (el ciclo en sí, con sus pasajeros y su vuelo, no se guarda). Con
 * los resúmenes se sabe la caja, los aciertos, la mala prensa y los negativos
 * acumulados de la partida.
 */
public final class ResumenCiclo {

    private static final int ETAPAS = Etapa.values().length;

    private final int numero;
    private final String destino;
    private final String avion;
    private final int viajaron;
    private final int capacidad;
    private final int aciertos;
    private final int errores;
    private final long ganancia;
    private final boolean emergencia;
    private final int[] cuantos = new int[ETAPAS];   // los negativos de cada puesto (por etapa.ordinal())
    private final long[] costos = new long[ETAPAS];

    /**
     * Resume una jornada terminada.
     *
     * @param j         la jornada
     * @param negativos lo malo que pasó en ella
     */
    ResumenCiclo(Jornada j, Arreglo<Negativo> negativos) {
        this(j.getNumero(), j.getDestino().ciudad(), j.getModelo(), j.totalABordo(), j.capacidad(), j.getAciertos(),
                j.getErrores(), j.ganancia(), j.getLlegada() == Jornada.Llegada.EMERGENCIA);
        for (int k = 0; k < negativos.longitud(); k++) {
            Negativo n = negativos.obtener(k);
            cuantos[n.etapa().ordinal()] += n.cuantos();
            costos[n.etapa().ordinal()] += n.costo();
        }
    }

    private ResumenCiclo(int numero, String destino, String avion, int viajaron, int capacidad, int aciertos, int errores,
            long ganancia, boolean emergencia) {
        this.numero = numero;
        this.destino = destino;
        this.avion = avion;
        this.viajaron = viajaron;
        this.capacidad = capacidad;
        this.aciertos = aciertos;
        this.errores = errores;
        this.ganancia = ganancia;
        this.emergencia = emergencia;
    }

    // --- Guardar y leer ---

    /**
     * Escribe el resumen en un renglón, para el archivo de la casilla (ver Partida).
     *
     * @return los datos separados por «|»
     */
    String escribir() {
        StringBuilder sb = new StringBuilder();
        sb.append(numero).append('|').append(limpio(destino)).append('|').append(limpio(avion)).append('|').append(viajaron)
                .append('|').append(capacidad).append('|').append(aciertos).append('|').append(errores).append('|')
                .append(ganancia).append('|').append(emergencia ? 1 : 0);
        for (int e = 0; e < ETAPAS; e++) {
            sb.append('|').append(cuantos[e]).append(',').append(costos[e]);
        }
        return sb.toString();
    }

    /**
     * Lee un resumen como lo escribe escribir.
     *
     * @param renglon los datos separados por «|»
     * @return el resumen
     * @throws IllegalArgumentException si el renglón no está completo o tiene algo que no es un número
     */
    static ResumenCiclo leer(String renglon) {
        String[] p = renglon.split("[|]");
        if (p.length < 9) {
            throw new IllegalArgumentException("Al ciclo guardado le faltan datos: " + renglon);
        }
        ResumenCiclo r = new ResumenCiclo(Integer.parseInt(p[0].trim()), p[1], p[2], Integer.parseInt(p[3].trim()),
                Integer.parseInt(p[4].trim()), Integer.parseInt(p[5].trim()), Integer.parseInt(p[6].trim()),
                Long.parseLong(p[7].trim()), p[8].trim().equals("1"));
        for (int e = 0; e < ETAPAS && 9 + e < p.length; e++) {
            String[] par = p[9 + e].split(",");
            r.cuantos[e] = Integer.parseInt(par[0].trim());
            r.costos[e] = par.length > 1 ? Long.parseLong(par[1].trim()) : 0;
        }
        return r;
    }

    private static String limpio(String texto) {
        return texto.replace('|', ' ').replace('\n', ' ');
    }

    // --- Consultas ---

    /**
     * Devuelve el número del ciclo.
     *
     * @return desde 1
     */
    public int getNumero() {
        return numero;
    }

    /**
     * Devuelve la ciudad a la que fue el vuelo.
     *
     * @return la ciudad del destino
     */
    public String getDestino() {
        return destino;
    }

    /**
     * Devuelve el modelo del avión.
     *
     * @return el nombre del modelo
     */
    public String getAvion() {
        return avion;
    }

    /**
     * Devuelve cuántos pasajeros viajaron.
     *
     * @return los que viajaron
     */
    public int getViajaron() {
        return viajaron;
    }

    /**
     * Devuelve cuántos asientos tenía el avión.
     *
     * @return la capacidad
     */
    public int getCapacidad() {
        return capacidad;
    }

    /**
     * Devuelve cuántas decisiones de migración fueron correctas.
     *
     * @return los aciertos
     */
    public int getAciertos() {
        return aciertos;
    }

    /**
     * Devuelve cuántas decisiones de migración fueron un error.
     *
     * @return los errores
     */
    public int getErrores() {
        return errores;
    }

    /**
     * Devuelve lo que se ganó (o, si es negativo, lo que se perdió).
     *
     * @return en pesos
     */
    public long getGanancia() {
        return ganancia;
    }

    /**
     * Indica si el vuelo terminó en un aterrizaje de emergencia (al ciclo siguiente se vende menos).
     *
     * @return true si hubo emergencia
     */
    public boolean isEmergencia() {
        return emergencia;
    }

    /**
     * Devuelve cuántos negativos hubo en un puesto.
     *
     * @param e el puesto
     * @return cuántas veces pasó algo malo
     */
    public int negativos(Etapa e) {
        return cuantos[e.ordinal()];
    }

    /**
     * Devuelve lo que costaron los negativos de un puesto.
     *
     * @param e el puesto
     * @return en pesos
     */
    public long costoNegativos(Etapa e) {
        return costos[e.ordinal()];
    }
}
