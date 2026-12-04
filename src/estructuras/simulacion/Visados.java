package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Destino;
import java.util.function.Supplier;

/**
 * Las visas: a quién se le pide en el vuelo que se está atendiendo. Depende de
 * las reglas que rijan (en la historia las da el noticiero de cada ciclo, ver
 * Noticiero) y del país al que va el vuelo:
 *
 * - En los vuelos nacionales no se le pide a nadie.
 * - A nadie se le pide para entrar a su propio país.
 * - Las demás reglas dicen qué nacionalidades la necesitan, para cualquier
 *   vuelo internacional o solo para los que van a un país.
 */
public final class Visados {

    /** El país de donde salen los vuelos: un vuelo a él es nacional. */
    public static final String PAIS = ModuloRutas.ORIGEN.pais();

    /**
     * Una regla: quiénes necesitan visa, y para ir a dónde.
     *
     * @param pais    el país al que va el vuelo, o "" si es para cualquier vuelo internacional
     * @param todos   true si la necesitan todos (menos los de ese país)
     * @param quienes las nacionalidades que la necesitan, si no son todos (vacío si no la necesita nadie)
     */
    public record Regla(String pais, boolean todos, Arreglo<String> quienes) {

        /**
         * Entiende un renglón «visa = Ecuador, Perú» o «visa para España = todos» (o «= nadie»).
         *
         * @param renglon el renglón
         * @return la regla, o null si el renglón no es una
         */
        static Regla leer(String renglon) {
            int igual = renglon.indexOf('=');
            if (igual < 0) {
                return null;
            }
            String clave = renglon.substring(0, igual).trim();
            String pais;
            if (clave.equalsIgnoreCase("visa")) {
                pais = "";
            } else if (clave.toLowerCase().startsWith("visa para ")) {
                pais = clave.substring("visa para ".length()).trim();
            } else {
                return null;
            }
            boolean todos = false;
            Arreglo<String> quienes = new Arreglo<>();
            for (String parte : renglon.substring(igual + 1).split(",")) {
                String n = parte.trim();
                todos |= n.equalsIgnoreCase("todos");
                if (!n.isEmpty() && !n.equalsIgnoreCase("todos") && !n.equalsIgnoreCase("nadie")) {
                    quienes.agregar(n);
                }
            }
            return new Regla(pais, todos, quienes);
        }

        private boolean vale(String destino) {
            return pais.isEmpty() || mismo(pais, destino);
        }

        private boolean nombra(String nacionalidad) {
            for (int k = 0; k < quienes.longitud(); k++) {
                if (mismo(quienes.obtener(k), nacionalidad)) {
                    return true;
                }
            }
            return false;
        }
    }

    private Arreglo<Regla> reglas = porDefecto();
    private Supplier<String> destino = () -> "";

    /** Crea las visas con las reglas de siempre (solo la necesitan los de Ecuador) y sin saber a dónde va el vuelo. */
    public Visados() {
    }

    /** Las reglas cuando nadie ha dicho otra cosa. */
    static Arreglo<Regla> porDefecto() {
        Arreglo<Regla> siempre = new Arreglo<>();
        siempre.agregar(Regla.leer("visa = Ecuador"));
        return siempre;
    }

    /**
     * Cambia las reglas.
     *
     * @param reglas las que rigen desde ahora
     */
    public void poner(Arreglo<Regla> reglas) {
        this.reglas = reglas;
    }

    /**
     * Dice de dónde sale el país al que va el vuelo.
     *
     * @param pais de dónde se lee ("" si no se sabe: entonces cuenta como internacional)
     */
    public void setDestino(Supplier<String> pais) {
        destino = pais;
    }

    /**
     * Indica si el vuelo es nacional: en él no se piden visas.
     *
     * @return true si va a una ciudad del país
     */
    public boolean esNacional() {
        return mismo(destino.get(), PAIS);
    }

    /**
     * Indica si alguien necesita visa para el vuelo que se está atendiendo.
     *
     * @param nacionalidad su nacionalidad
     * @return true si la necesita
     */
    public boolean necesita(String nacionalidad) {
        String pais = destino.get();
        if (esNacional() || mismo(nacionalidad, pais)) {
            return false;
        }
        for (int k = 0; k < reglas.longitud(); k++) {
            Regla r = reglas.obtener(k);
            if (r.vale(pais) && (r.todos() || r.nombra(nacionalidad))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve las nacionalidades que necesitan visa para el vuelo que se está atendiendo.
     *
     * @return las de los pasajeros que puede haber y las que nombran las reglas, sin repetir
     */
    public Arreglo<String> necesitan() {
        Arreglo<String> lista = new Arreglo<>();
        for (int k = 0; k < reglas.longitud(); k++) {
            for (int j = 0; j < reglas.obtener(k).quienes().longitud(); j++) {
                agregarSiNecesita(lista, reglas.obtener(k).quienes().obtener(j));
            }
        }
        for (String n : GeneradorPasajeros.NACIONALIDADES) {
            agregarSiNecesita(lista, n);
        }
        return lista;
    }

    /**
     * Devuelve las nacionalidades que necesitan visa por el país al que va el
     * vuelo: para otros países no se les pediría.
     *
     * @return esas nacionalidades (vacío si ninguna regla es de ese país)
     */
    public Arreglo<String> necesitanPorDestino() {
        Arreglo<String> lista = new Arreglo<>();
        Arreglo<String> todas = necesitan();
        for (int k = 0; k < todas.longitud(); k++) {
            boolean siempre = false;
            for (int j = 0; j < reglas.longitud() && !siempre; j++) {
                Regla r = reglas.obtener(j);
                siempre = r.pais().isEmpty() && (r.todos() || r.nombra(todas.obtener(k)));
            }
            if (!siempre) {
                lista.agregar(todas.obtener(k));
            }
        }
        return lista;
    }

    private void agregarSiNecesita(Arreglo<String> lista, String nacionalidad) {
        for (int k = 0; k < lista.longitud(); k++) {
            if (mismo(lista.obtener(k), nacionalidad)) {
                return;
            }
        }
        if (necesita(nacionalidad)) {
            lista.agregar(nacionalidad);
        }
    }

    /**
     * Devuelve lo que dice el manual sobre las visas del vuelo que se está atendiendo.
     *
     * @return por ejemplo "la necesitan los de Ecuador y Perú", o por qué no se pide
     */
    public String enElManual() {
        if (esNacional()) {
            return "no se pide, es un vuelo nacional";
        }
        String pais = destino.get();
        for (int k = 0; k < reglas.longitud(); k++) {
            if (reglas.obtener(k).todos() && reglas.obtener(k).vale(pais)) {
                return "la necesitan todos" + (pais.isEmpty() ? "" : ", menos los de " + pais);
            }
        }
        Arreglo<String> lista = necesitan();
        return lista.esVacio() ? "hoy no la necesita nadie" : "la necesitan los de " + enFila(lista);
    }

    // --- Escribir reglas ---

    /**
     * Escribe unas reglas en palabras.
     *
     * @param reglas las reglas
     * @return por ejemplo "Ecuador y Perú; para España, todos" ("nadie" si no se le pide a ninguno)
     */
    public static String enPalabras(Arreglo<Regla> reglas) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < reglas.longitud(); k++) {
            Regla r = reglas.obtener(k);
            if (!r.todos() && r.quienes().esVacio()) {
                continue;
            }
            sb.append(sb.length() == 0 ? "" : "; ").append(r.pais().isEmpty() ? "" : "para " + r.pais() + ", ")
                    .append(r.todos() ? "todos" : enFila(r.quienes()));
        }
        return sb.length() == 0 ? "nadie" : sb.toString();
    }

    /** "Ecuador", "Ecuador y Perú", "Ecuador, Perú y Chile"... ("nadie" si no hay). */
    static String enFila(Arreglo<String> nombres) {
        int n = nombres.longitud();
        StringBuilder sb = new StringBuilder(n == 0 ? "nadie" : "");
        for (int k = 0; k < n; k++) {
            sb.append(k == 0 ? "" : k < n - 1 ? ", " : nombres.obtener(k).startsWith("I") ? " e " : " y ").append(nombres.obtener(k));
        }
        return sb.toString();
    }

    /**
     * Devuelve las nacionalidades que están en las reglas para cualquier vuelo y no estaban en otras.
     *
     * @param reglas las reglas
     * @param otras  con cuáles se comparan
     * @return las que son nuevas
     */
    static Arreglo<String> nuevas(Arreglo<Regla> reglas, Arreglo<Regla> otras) {
        Arreglo<String> lista = new Arreglo<>();
        for (int k = 0; k < reglas.longitud(); k++) {
            for (int j = 0; reglas.obtener(k).pais().isEmpty() && j < reglas.obtener(k).quienes().longitud(); j++) {
                String n = reglas.obtener(k).quienes().obtener(j);
                boolean estaba = false;
                for (int i = 0; i < otras.longitud(); i++) {
                    estaba |= otras.obtener(i).pais().isEmpty() && otras.obtener(i).nombra(n);
                }
                if (!estaba) {
                    lista.agregar(n);
                }
            }
        }
        return lista;
    }

    private static boolean mismo(String a, String b) {
        return Destino.normalizar(a).equals(Destino.normalizar(b));
    }
}
