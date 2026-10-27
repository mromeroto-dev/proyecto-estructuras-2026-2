package estructuras.simulacion;

/**
 * Probabilidades (en porcentaje) que usa GeneradorExpedientes.
 * Se pueden cambiar mientras la simulación corre: aplican a los
 * pasajeros que lleguen después.
 *
 * Los métodos cambiar... ajustan el valor para que siempre tenga sentido
 * (por ejemplo, que los tres problemas del pasaporte no pasen de 100 %)
 * y devuelven el valor que quedó.
 */
public class ConfiguracionMigracion {

    /** Por defecto: probabilidad de pasaporte vencido. */
    public static final int VENCIDO = 9;
    /** Por defecto: probabilidad de nombre distinto al del tiquete. */
    public static final int NOMBRE_DISTINTO = 8;
    /** Por defecto: probabilidad de no traer la visa que se necesita. */
    public static final int SIN_VISA = 8;
    /** Por defecto: probabilidad de llevar maleta. */
    public static final int MALETA = 50;
    /** Por defecto: probabilidad de que una maleta traiga un objeto leve. */
    public static final int OBJETO_LEVE = 20;
    /** Por defecto: probabilidad de que una maleta traiga un objeto grave. */
    public static final int OBJETO_GRAVE = 7;
    /** Por defecto: mínimo de objetos por maleta. */
    public static final int MIN_OBJETOS = 3;
    /** Por defecto: máximo de objetos por maleta. */
    public static final int MAX_OBJETOS = 7;
    /** Por defecto: probabilidad de que el pasajero reclame lo que quedó en la mesa. */
    public static final int RECLAMO = 25;

    /** Máximo de objetos que se puede configurar por maleta. */
    public static final int LIMITE_OBJETOS = 10;

    // Cada pasaporte trae como mucho un problema, así que estos tres suman máximo 100
    private int probVencido;
    private int probNombreDistinto;
    private int probSinVisa;

    private int probMaleta;
    private int probObjetoLeve;  // probabilidad de que una maleta traiga un objeto leve
    private int probObjetoGrave; // probabilidad de que una maleta traiga un objeto grave
    private int minObjetos;
    private int maxObjetos;
    private int probReclamo;     // si al decidir quedaron objetos en la mesa

    /** Crea una configuración con los valores por defecto. */
    public ConfiguracionMigracion() {
        restaurar();
    }

    /** Vuelve a los valores por defecto. */
    public void restaurar() {
        probVencido = VENCIDO;
        probNombreDistinto = NOMBRE_DISTINTO;
        probSinVisa = SIN_VISA;
        probMaleta = MALETA;
        probObjetoLeve = OBJETO_LEVE;
        probObjetoGrave = OBJETO_GRAVE;
        minObjetos = MIN_OBJETOS;
        maxObjetos = MAX_OBJETOS;
        probReclamo = RECLAMO;
    }

    /**
     * Cambia la probabilidad de pasaporte vencido, sin dejar que los tres problemas pasen de 100 %.
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbVencido(int v) {
        probVencido = limitar(v, 0, 100 - probNombreDistinto - probSinVisa);
        return probVencido;
    }

    /**
     * Cambia la probabilidad de nombre distinto, sin dejar que los tres problemas pasen de 100 %.
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbNombreDistinto(int v) {
        probNombreDistinto = limitar(v, 0, 100 - probVencido - probSinVisa);
        return probNombreDistinto;
    }

    /**
     * Cambia la probabilidad de no traer visa, sin dejar que los tres problemas pasen de 100 %.
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbSinVisa(int v) {
        probSinVisa = limitar(v, 0, 100 - probVencido - probNombreDistinto);
        return probSinVisa;
    }

    /**
     * Cambia la probabilidad de llevar maleta (entre 0 y 100).
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbMaleta(int v) {
        probMaleta = limitar(v, 0, 100);
        return probMaleta;
    }

    /**
     * Cambia la probabilidad de que una maleta traiga un objeto leve (entre 0 y 100).
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbObjetoLeve(int v) {
        probObjetoLeve = limitar(v, 0, 100);
        return probObjetoLeve;
    }

    /**
     * Cambia la probabilidad de que una maleta traiga un objeto grave (entre 0 y 100).
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbObjetoGrave(int v) {
        probObjetoGrave = limitar(v, 0, 100);
        return probObjetoGrave;
    }

    /**
     * Cambia el mínimo de objetos por maleta (entre 1 y el máximo actual).
     *
     * @param v el mínimo que se quiere
     * @return el mínimo que quedó
     */
    public int cambiarMinObjetos(int v) {
        minObjetos = limitar(v, 1, maxObjetos);
        return minObjetos;
    }

    /**
     * Cambia el máximo de objetos por maleta (entre el mínimo actual y LIMITE_OBJETOS).
     *
     * @param v el máximo que se quiere
     * @return el máximo que quedó
     */
    public int cambiarMaxObjetos(int v) {
        maxObjetos = limitar(v, minObjetos, LIMITE_OBJETOS);
        return maxObjetos;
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

    /**
     * Devuelve la probabilidad de pasaporte vencido.
     *
     * @return la probabilidad de pasaporte vencido
     */
    public int getProbVencido() {
        return probVencido;
    }

    /**
     * Devuelve la probabilidad de nombre distinto al del tiquete.
     *
     * @return la probabilidad de nombre distinto al del tiquete
     */
    public int getProbNombreDistinto() {
        return probNombreDistinto;
    }

    /**
     * Devuelve la probabilidad de no traer la visa que se necesita.
     *
     * @return la probabilidad de no traer la visa que se necesita
     */
    public int getProbSinVisa() {
        return probSinVisa;
    }

    /**
     * Devuelve la probabilidad de llevar maleta.
     *
     * @return la probabilidad de llevar maleta
     */
    public int getProbMaleta() {
        return probMaleta;
    }

    /**
     * Devuelve la probabilidad de que una maleta traiga un objeto leve.
     *
     * @return la probabilidad de que una maleta traiga un objeto leve
     */
    public int getProbObjetoLeve() {
        return probObjetoLeve;
    }

    /**
     * Devuelve la probabilidad de que una maleta traiga un objeto grave.
     *
     * @return la probabilidad de que una maleta traiga un objeto grave
     */
    public int getProbObjetoGrave() {
        return probObjetoGrave;
    }

    /**
     * Devuelve el mínimo de objetos por maleta.
     *
     * @return el mínimo de objetos por maleta
     */
    public int getMinObjetos() {
        return minObjetos;
    }

    /**
     * Devuelve el máximo de objetos por maleta.
     *
     * @return el máximo de objetos por maleta
     */
    public int getMaxObjetos() {
        return maxObjetos;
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
     * @return la probabilidad de que el pasaporte traiga algún problema (suma de los tres casos)
     */
    public int probProblemaPasaporte() {
        return probVencido + probNombreDistinto + probSinVisa;
    }

    /**
     * Devuelve el porcentaje aproximado de pasajeros que deberían ser rechazados con esta configuración.
     *
     * @return el porcentaje aproximado de pasajeros que deberían ser rechazados con esta configuración
     */
    public double porcentajeRechazoEsperado() {
        double pasaporteEnRegla = 1 - probProblemaPasaporte() / 100.0;
        double maletaSinGrave = 1 - (probMaleta / 100.0) * (probObjetoGrave / 100.0);
        return 100 * (1 - pasaporteEnRegla * maletaSinGrave);
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
