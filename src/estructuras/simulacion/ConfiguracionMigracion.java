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

    // Valores por defecto
    public static final int VENCIDO = 9;
    public static final int NOMBRE_DISTINTO = 8;
    public static final int SIN_VISA = 8;
    public static final int MALETA = 50;
    public static final int OBJETO_LEVE = 20;
    public static final int OBJETO_GRAVE = 7;
    public static final int MIN_OBJETOS = 3;
    public static final int MAX_OBJETOS = 7;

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
    }

    public int cambiarProbVencido(int v) {
        probVencido = limitar(v, 0, 100 - probNombreDistinto - probSinVisa);
        return probVencido;
    }

    public int cambiarProbNombreDistinto(int v) {
        probNombreDistinto = limitar(v, 0, 100 - probVencido - probSinVisa);
        return probNombreDistinto;
    }

    public int cambiarProbSinVisa(int v) {
        probSinVisa = limitar(v, 0, 100 - probVencido - probNombreDistinto);
        return probSinVisa;
    }

    public int cambiarProbMaleta(int v) {
        probMaleta = limitar(v, 0, 100);
        return probMaleta;
    }

    public int cambiarProbObjetoLeve(int v) {
        probObjetoLeve = limitar(v, 0, 100);
        return probObjetoLeve;
    }

    public int cambiarProbObjetoGrave(int v) {
        probObjetoGrave = limitar(v, 0, 100);
        return probObjetoGrave;
    }

    public int cambiarMinObjetos(int v) {
        minObjetos = limitar(v, 1, maxObjetos);
        return minObjetos;
    }

    public int cambiarMaxObjetos(int v) {
        maxObjetos = limitar(v, minObjetos, LIMITE_OBJETOS);
        return maxObjetos;
    }

    public int getProbVencido() {
        return probVencido;
    }

    public int getProbNombreDistinto() {
        return probNombreDistinto;
    }

    public int getProbSinVisa() {
        return probSinVisa;
    }

    public int getProbMaleta() {
        return probMaleta;
    }

    public int getProbObjetoLeve() {
        return probObjetoLeve;
    }

    public int getProbObjetoGrave() {
        return probObjetoGrave;
    }

    public int getMinObjetos() {
        return minObjetos;
    }

    public int getMaxObjetos() {
        return maxObjetos;
    }

    /** Probabilidad de que el pasaporte traiga algún problema. */
    public int probProblemaPasaporte() {
        return probVencido + probNombreDistinto + probSinVisa;
    }

    /** Porcentaje aproximado de pasajeros que deberían ser rechazados con esta configuración. */
    public double porcentajeRechazoEsperado() {
        double pasaporteEnRegla = 1 - probProblemaPasaporte() / 100.0;
        double maletaSinGrave = 1 - (probMaleta / 100.0) * (probObjetoGrave / 100.0);
        return 100 * (1 - pasaporteEnRegla * maletaSinGrave);
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
