package estructuras.simulacion;

/**
 * La dificultad de migración en cada ciclo (en porcentaje casi todo), que usa
 * GeneradorExpedientes: qué problemas traen los pasajeros, qué llevan en las
 * maletas, qué tan difíciles de ver son las trampas y cuánto cuesta dejar
 * pasar a quien no debía. Se puede cambiar mientras la simulación corre:
 * aplica a los pasajeros que lleguen después.
 *
 * De un ciclo a otro, los que hay que rechazar son más o menos los mismos; lo
 * que sube es lo que cuesta verlos: hay más maletas, con más cosas, y más
 * trampas finas (ver GeneradorExpedientes).
 *
 * Los métodos cambiar... ajustan el valor para que siempre tenga sentido
 * (por ejemplo, que los tres problemas del pasaporte no pasen de 100 %)
 * y devuelven el valor que quedó.
 */
public class ConfiguracionMigracion {

    /** Cuántos ciclos tienen su propia dificultad. */
    public static final int JORNADAS = ConfiguracionHistoria.JORNADAS;
    /** El ciclo cuya dificultad se usa en la consola, por fuera de la historia. */
    public static final int LIBRE = 3;
    /** Máximo de objetos que se puede configurar por maleta. */
    public static final int LIMITE_OBJETOS = 10;
    /** Lo más que se puede pedir de multa, en porcentaje de un tiquete. */
    public static final int MULTA_MAXIMA = 300;
    /** Por defecto: probabilidad de que el pasajero reclame lo que quedó en la mesa. */
    public static final int RECLAMO = 25;

    // Cada pasaporte trae como mucho un problema, así que en cada ciclo estos tres suman máximo 100
    private final int[] probVencido = new int[JORNADAS];
    private final int[] probNombreDistinto = new int[JORNADAS];
    private final int[] probSinVisa = new int[JORNADAS];

    private final int[] probTrampaFina = new int[JORNADAS];
    private final int[] probMaleta = new int[JORNADAS];
    private final int[] probObjetoLeve = new int[JORNADAS];
    private final int[] probObjetoGrave = new int[JORNADAS];
    private final int[] minObjetos = new int[JORNADAS];
    private final int[] maxObjetos = new int[JORNADAS];
    private final int[] multa = new int[JORNADAS];
    private int probReclamo;     // si al decidir quedaron objetos en la mesa (igual en todos los ciclos)

    /** Crea una configuración con los valores por defecto. */
    public ConfiguracionMigracion() {
        restaurar();
    }

    /**
     * Vuelve a los valores por defecto: en todos los ciclos hay que rechazar a
     * un poco más de 1 de cada 4 (si fueran más, los aviones irían vacíos y no
     * se podría ganar plata), pero del 1 al 5 las maletas pasan del 35 al 65 %
     * y las trampas finas de ninguna a 3 de cada 4.
     */
    public final void restaurar() {
        int[] vencido = {9, 9, 8, 8, 8};
        int[] nombre = {8, 8, 8, 8, 8};
        int[] visa = {8, 8, 8, 8, 8};
        int[] fina = {0, 20, 40, 60, 75};
        int[] maleta = {35, 42, 50, 58, 65};
        int[] leve = {20, 20, 22, 25, 25};
        int[] grave = {6, 6, 6, 6, 6};
        int[] minimo = {2, 3, 3, 4, 4};
        int[] maximo = {5, 6, 7, 8, 9};
        int[] porTiquete = {100, 115, 130, 145, 160};
        for (int k = 0; k < JORNADAS; k++) {
            probVencido[k] = vencido[k];
            probNombreDistinto[k] = nombre[k];
            probSinVisa[k] = visa[k];
            probTrampaFina[k] = fina[k];
            probMaleta[k] = maleta[k];
            probObjetoLeve[k] = leve[k];
            probObjetoGrave[k] = grave[k];
            minObjetos[k] = minimo[k];
            maxObjetos[k] = maximo[k];
            multa[k] = porTiquete[k];
        }
        probReclamo = RECLAMO;
    }

    // --- Cambiar ---

    /**
     * Cambia la probabilidad de pasaporte vencido, sin dejar que los tres problemas pasen de 100 %.
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbVencido(int ciclo, int v) {
        int k = indice(ciclo);
        probVencido[k] = limitar(v, 0, 100 - probNombreDistinto[k] - probSinVisa[k]);
        return probVencido[k];
    }

    /**
     * Cambia la probabilidad de nombre distinto, sin dejar que los tres problemas pasen de 100 %.
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbNombreDistinto(int ciclo, int v) {
        int k = indice(ciclo);
        probNombreDistinto[k] = limitar(v, 0, 100 - probVencido[k] - probSinVisa[k]);
        return probNombreDistinto[k];
    }

    /**
     * Cambia la probabilidad de no traer visa, sin dejar que los tres problemas pasen de 100 %.
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbSinVisa(int ciclo, int v) {
        int k = indice(ciclo);
        probSinVisa[k] = limitar(v, 0, 100 - probVencido[k] - probNombreDistinto[k]);
        return probSinVisa[k];
    }

    /**
     * Cambia qué tantos problemas son trampas finas, difíciles de ver (entre 0 y 100).
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbTrampaFina(int ciclo, int v) {
        return probTrampaFina[indice(ciclo)] = limitar(v, 0, 100);
    }

    /**
     * Cambia la probabilidad de llevar maleta (entre 0 y 100).
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbMaleta(int ciclo, int v) {
        return probMaleta[indice(ciclo)] = limitar(v, 0, 100);
    }

    /**
     * Cambia la probabilidad de que una maleta traiga un objeto leve (entre 0 y 100).
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbObjetoLeve(int ciclo, int v) {
        return probObjetoLeve[indice(ciclo)] = limitar(v, 0, 100);
    }

    /**
     * Cambia la probabilidad de que una maleta traiga un objeto grave (entre 0 y 100).
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbObjetoGrave(int ciclo, int v) {
        return probObjetoGrave[indice(ciclo)] = limitar(v, 0, 100);
    }

    /**
     * Cambia el mínimo de objetos por maleta (entre 1 y el máximo actual).
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el mínimo que se quiere
     * @return el mínimo que quedó
     */
    public int cambiarMinObjetos(int ciclo, int v) {
        int k = indice(ciclo);
        return minObjetos[k] = limitar(v, 1, maxObjetos[k]);
    }

    /**
     * Cambia el máximo de objetos por maleta (entre el mínimo actual y LIMITE_OBJETOS).
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     el máximo que se quiere
     * @return el máximo que quedó
     */
    public int cambiarMaxObjetos(int ciclo, int v) {
        int k = indice(ciclo);
        return maxObjetos[k] = limitar(v, minObjetos[k], LIMITE_OBJETOS);
    }

    /**
     * Cambia la multa por cada pasajero que representa el que no debía pasar.
     *
     * @param ciclo de 1 a JORNADAS
     * @param v     en porcentaje de un tiquete suyo, de 0 a MULTA_MAXIMA
     * @return el porcentaje que quedó
     */
    public int cambiarMulta(int ciclo, int v) {
        return multa[indice(ciclo)] = limitar(v, 0, MULTA_MAXIMA);
    }

    /**
     * Cambia la probabilidad de que el pasajero reclame lo que quedó en la mesa (entre 0 y 100).
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbReclamo(int v) {
        probReclamo = limitar(v, 0, 100);
        return probReclamo;
    }

    // --- Consultar ---

    /**
     * Devuelve la probabilidad de pasaporte vencido.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbVencido(int ciclo) {
        return probVencido[indice(ciclo)];
    }

    /**
     * Devuelve la probabilidad de nombre distinto al del tiquete.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbNombreDistinto(int ciclo) {
        return probNombreDistinto[indice(ciclo)];
    }

    /**
     * Devuelve la probabilidad de no traer la visa que se necesita.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbSinVisa(int ciclo) {
        return probSinVisa[indice(ciclo)];
    }

    /**
     * Devuelve qué tantos problemas son trampas finas.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbTrampaFina(int ciclo) {
        return probTrampaFina[indice(ciclo)];
    }

    /**
     * Devuelve la probabilidad de llevar maleta.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbMaleta(int ciclo) {
        return probMaleta[indice(ciclo)];
    }

    /**
     * Devuelve la probabilidad de que una maleta traiga un objeto leve.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbObjetoLeve(int ciclo) {
        return probObjetoLeve[indice(ciclo)];
    }

    /**
     * Devuelve la probabilidad de que una maleta traiga un objeto grave.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getProbObjetoGrave(int ciclo) {
        return probObjetoGrave[indice(ciclo)];
    }

    /**
     * Devuelve el mínimo de objetos por maleta.
     *
     * @param ciclo de 1 a JORNADAS
     * @return cuántos
     */
    public int getMinObjetos(int ciclo) {
        return minObjetos[indice(ciclo)];
    }

    /**
     * Devuelve el máximo de objetos por maleta.
     *
     * @param ciclo de 1 a JORNADAS
     * @return cuántos
     */
    public int getMaxObjetos(int ciclo) {
        return maxObjetos[indice(ciclo)];
    }

    /**
     * Devuelve la multa por cada pasajero que representa el que no debía pasar.
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje de un tiquete suyo
     */
    public int getMulta(int ciclo) {
        return multa[indice(ciclo)];
    }

    /**
     * Devuelve la probabilidad de que el pasajero reclame lo que quedó en la mesa.
     *
     * @return la probabilidad de que el pasajero reclame lo que quedó en la mesa
     */
    public int getProbReclamo() {
        return probReclamo;
    }

    /**
     * Devuelve la probabilidad de que el pasaporte traiga algún problema (suma de los tres casos).
     *
     * @param ciclo de 1 a JORNADAS
     * @return en porcentaje
     */
    public int probProblemaPasaporte(int ciclo) {
        int k = indice(ciclo);
        return probVencido[k] + probNombreDistinto[k] + probSinVisa[k];
    }

    /**
     * Devuelve qué porcentaje de los pasajeros de un vuelo internacional se
     * debería rechazar, más o menos, en un ciclo. (En uno nacional son menos,
     * porque no se pide visa.)
     *
     * @param ciclo de 1 a JORNADAS
     * @return el porcentaje aproximado
     */
    public double porcentajeRechazoEsperado(int ciclo) {
        int k = indice(ciclo);
        double pasaporteEnRegla = 1 - probProblemaPasaporte(ciclo) / 100.0;
        double maletaSinGrave = 1 - (probMaleta[k] / 100.0) * (probObjetoGrave[k] / 100.0);
        return 100 * (1 - pasaporteEnRegla * maletaSinGrave);
    }

    private static int indice(int ciclo) {
        return Math.max(1, Math.min(JORNADAS, ciclo)) - 1;
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
