package estructuras.simulacion;

/**
 * La habilidad de un copiloto: una ayuda que se activa sola una vez en cada
 * vuelo, en un momento al azar, y dura unos segundos (ver ModuloVuelo). Cuál
 * tiene cada copiloto se elige en recursos/textos/copilotos.txt, y su nombre
 * y lo que hace, en la sección [habilidades] del mismo archivo.
 */
public enum Habilidad {

    /** Sus intervenciones no se cobran mientras dura. */
    PRUEBA("prueba", 10, "Período de prueba",
            "Por {segundos} s, si tiene que esquivar por usted, no se lo cobra."),
    /** Se va por un atajo: el vuelo se acorta (vienen menos obstáculos) y ese pedazo no gasta combustible. */
    ATAJO("atajo", 8, "Atajo",
            "Por {segundos} s, el avión avanza al doble por un atajo: el vuelo se acorta y lo que se salta no gasta combustible."),
    /** Apaga los motores y planea: mientras dura no se gasta combustible (ni con las maniobras sin alerta). */
    PLANEO("planeo", 10, "Planeo",
            "Por {segundos} s apaga los motores y planea: no se gasta combustible, ni con las maniobras sin alerta."),
    /** Despeja el radar: se van los obstáculos que había y no llega ninguno mientras dura. */
    DESPEJE("despeje", 8, "Ruta despejada",
            "Vacía el radar y, por {segundos} s, no llega ningún obstáculo."),
    /** El obstáculo que se falla no se cobra: vuelve al final del radar para intentarlo otra vez. */
    RECUPERACION("recuperacion", 12, "Recuperación",
            "Por {segundos} s, el obstáculo que falle no se cobra: vuelve al final del radar para intentarlo otra vez.");

    private final String clave;
    private final double segundos;
    private final String nombre;
    private final String descripcion;

    Habilidad(String clave, double segundos, String nombre, String descripcion) {
        this.clave = clave;
        this.segundos = segundos;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    /**
     * Devuelve cómo se escribe en copilotos.txt.
     *
     * @return por ejemplo "atajo"
     */
    public String clave() {
        return clave;
    }

    /**
     * Devuelve cuántos segundos dura.
     *
     * @return los segundos
     */
    public double segundos() {
        return segundos;
    }

    /**
     * Devuelve el nombre por defecto (el de copilotos.txt va primero).
     *
     * @return por ejemplo "Atajo"
     */
    public String nombre() {
        return nombre;
    }

    /**
     * Devuelve lo que hace, por defecto, con el comodín {segundos} sin cambiar.
     *
     * @return la descripción
     */
    public String descripcion() {
        return descripcion;
    }

    /**
     * Busca una habilidad por su clave (sin importar mayúsculas ni tildes).
     *
     * @param clave por ejemplo "atajo" o "Recuperación"
     * @return la habilidad, o null si no hay ninguna con esa clave
     */
    public static Habilidad deClave(String clave) {
        String limpia = java.text.Normalizer.normalize(clave.trim().toLowerCase(), java.text.Normalizer.Form.NFD)
                .replaceAll("[^a-z]", "");
        for (Habilidad h : values()) {
            if (h.clave.equals(limpia)) {
                return h;
            }
        }
        return null;
    }
}
