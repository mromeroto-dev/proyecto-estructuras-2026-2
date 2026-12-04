package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.ArbolNario;
import estructuras.modelo.Especial;

/**
 * Una visita de la DIAN: una conversación en forma de árbol n-ario. La raíz es
 * lo primero que pregunta; los hijos de cada nodo son las respuestas posibles,
 * y responder es bajar por una rama. Al llegar a una hoja, la visita termina.
 *
 * Las conversaciones están en recursos/textos/dian.txt, con una sección por
 * ciclo. Cada respuesta es un renglón que empieza con tantos «>» como su nivel
 * en el árbol:
 *
 * <pre>
 * [ciclo 3]
 * quien = Inspectora Rubiela
 * empieza = Buenas. ¿Quién responde por esta aerolínea?
 * &gt; Yo. Aquí están los libros. | Todo en orden. | sospecha -20, paga 8.000.000
 * &gt; Un amigo. | ¿Y el amigo quién es?
 * &gt;&gt; No me acuerdo. | Qué casualidad. | sospecha +10
 * &gt;&gt; [&lt;50] ¿Un tintico? | Con dos de azúcar. | soborno, sospecha -20, paga 15.000.000
 * </pre>
 *
 * Cada renglón tiene lo que se responde, lo que contesta la DIAN y lo que pasa
 * (ver Efecto). Con [&lt;50] o [&gt;=50] la respuesta solo aparece si la sospecha
 * es menor, o es igual o mayor, que eso; y con [sucia] o [limpia], si hay o no
 * plata de los encargos sin declarar.
 */
public final class Interrogatorio {

    /** Dónde están las conversaciones, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/dian.txt";

    /** Qué puede pasar al dar una respuesta. */
    public enum Tipo {
        /** Sube (o baja) la sospecha. */
        SOSPECHA,
        /** Se paga algo, en pesos. */
        PAGA,
        /** Se declara la plata de los encargos: se paga ese porcentaje de ella, y queda limpia. */
        DECLARA,
        /** Fue un intento de soborno (para los logros). */
        SOBORNO
    }

    /**
     * Algo que pasa al dar una respuesta.
     *
     * @param tipo  qué
     * @param valor cuánto
     */
    public record Efecto(Tipo tipo, long valor) {
    }

    /** Un nodo de la conversación. Dos nodos son iguales solo si son el mismo, aunque digan lo mismo. */
    public static final class Paso {

        private final String respuesta;
        private final String replica;
        private final Arreglo<Efecto> efectos;
        private final int desde;
        private final int hasta;
        private boolean soloSucia;
        private boolean soloLimpia;

        private Paso(String respuesta, String replica, Arreglo<Efecto> efectos, int desde, int hasta) {
            this.respuesta = respuesta;
            this.replica = replica;
            this.efectos = efectos;
            this.desde = desde;
            this.hasta = hasta;
        }

        /**
         * Devuelve lo que responde el jugador ("" en la raíz).
         *
         * @return la respuesta
         */
        public String getRespuesta() {
            return respuesta;
        }

        /**
         * Devuelve lo que contesta la DIAN.
         *
         * @return la réplica
         */
        public String getReplica() {
            return replica;
        }

        /**
         * Devuelve lo que pasa al dar esta respuesta.
         *
         * @return los efectos, en orden
         */
        public Arreglo<Efecto> getEfectos() {
            return efectos;
        }

        /**
         * Devuelve cuándo sale esta respuesta.
         *
         * @return por ejemplo "sospecha menor que 50 %", o "" si sale siempre
         */
        public String getCondicion() {
            String texto = soloSucia ? "con plata sin declarar" : soloLimpia ? "sin plata por declarar" : "";
            if (desde > 0) {
                texto += (texto.isEmpty() ? "" : " y ") + "sospecha del " + desde + " % o más";
            }
            if (hasta <= Encargos.LIMITE) {
                texto += (texto.isEmpty() ? "" : " y ") + "sospecha menor que " + hasta + " %";
            }
            return texto;
        }

        private boolean sale(int sospecha, boolean haySucia) {
            return sospecha >= desde && sospecha < hasta && !(soloSucia && !haySucia) && !(soloLimpia && haySucia);
        }

        @Override
        public String toString() {
            return respuesta;
        }
    }

    private final Especial quien;
    private final ArbolNario<Paso> arbol;
    private Paso actual;

    private Interrogatorio(Especial quien, ArbolNario<Paso> arbol) {
        this.quien = quien;
        this.arbol = arbol;
        this.actual = arbol.getRaiz();
    }

    // --- Leer ---

    /**
     * Lee la visita de un ciclo.
     *
     * @param secciones el archivo de las conversaciones, ya leído
     * @param ciclo     el ciclo
     * @return la visita, sin empezar, o null si en ese ciclo no hay
     */
    static Interrogatorio leer(Secciones secciones, int ciclo) {
        Arreglo<String> renglones = secciones.lineas("ciclo " + ciclo);
        if (renglones.esVacio()) {
            return null;
        }
        Especial quien = new Especial(Especial.Tipo.DIAN, Encargo.valor(renglones, "quien", "La DIAN"),
                Encargo.valor(renglones, "dibujo", "dian"), Encargo.valor(renglones, "frase", "Buenas. Inspección de la DIAN."));
        ArbolNario<Paso> arbol = new ArbolNario<>(new Paso("", Encargo.valor(renglones, "empieza", "Buenas. Inspección de la DIAN."),
                new Arreglo<>(), 0, Encargos.LIMITE + 1));
        Arreglo<Paso> rama = new Arreglo<>(); // el último de cada nivel: de ahí cuelga el que sigue
        rama.agregar(arbol.getRaiz());
        for (int k = 0; k < renglones.longitud(); k++) {
            String r = renglones.obtener(k);
            int nivel = 0;
            while (nivel < r.length() && r.charAt(nivel) == '>') {
                nivel++;
            }
            if (nivel == 0) {
                continue;
            }
            nivel = Math.min(nivel, rama.longitud()); // si se saltó un nivel, cuelga del más profundo que haya
            Paso p = entender(r.replaceFirst("^>+", "").trim());
            arbol.agregar(rama.obtener(nivel - 1), p);
            while (rama.longitud() > nivel) {
                rama.borrar();
            }
            rama.agregar(p);
        }
        return new Interrogatorio(quien, arbol);
    }

    /** «[condición] respuesta | réplica | efectos». */
    private static Paso entender(String texto) {
        int desde = 0;
        int hasta = Encargos.LIMITE + 1;
        boolean sucia = false;
        boolean limpia = false;
        while (texto.startsWith("[") && texto.indexOf(']') > 0) {
            int cierra = texto.indexOf(']');
            String condicion = texto.substring(1, cierra).replace(" ", "").toLowerCase();
            int valor = (int) Encargo.numero(condicion);
            if (condicion.startsWith("<")) {
                hasta = valor;
            } else if (condicion.startsWith(">")) {
                desde = valor;
            }
            sucia |= condicion.equals("sucia");
            limpia |= condicion.equals("limpia");
            texto = texto.substring(cierra + 1).trim();
        }
        String[] p = texto.split("[|]");
        Arreglo<Efecto> efectos = new Arreglo<>();
        if (p.length > 2) {
            for (String e : p[2].split(",")) {
                String escrito = e.trim().toLowerCase();
                for (Tipo t : Tipo.values()) {
                    if (escrito.startsWith(t.name().toLowerCase())) {
                        efectos.agregar(new Efecto(t, Encargo.numero(escrito)));
                    }
                }
            }
        }
        Paso paso = new Paso(p[0].trim(), p.length > 1 ? p[1].trim() : "", efectos, desde, hasta);
        paso.soloSucia = sucia;
        paso.soloLimpia = limpia;
        return paso;
    }

    // --- La conversación ---

    /**
     * Devuelve quién hace la visita.
     *
     * @return su nombre, su dibujo y su frase
     */
    public Especial getQuien() {
        return quien;
    }

    /**
     * Devuelve todas las respuestas que cuelgan de un nodo, se cumpla o no su condición.
     *
     * @param paso un nodo de la conversación
     * @return sus hijos, en orden
     */
    public Arreglo<Paso> hijos(Paso paso) {
        return arbol.hijos(paso);
    }

    /**
     * Devuelve dónde va la conversación (al principio, la raíz).
     *
     * @return el nodo actual
     */
    public Paso getActual() {
        return actual;
    }

    /**
     * Devuelve las respuestas posibles ahora: los hijos del nodo actual cuya
     * condición se cumple.
     *
     * @param sospecha la sospecha de la DIAN
     * @param haySucia true si hay plata de los encargos sin declarar
     * @return las respuestas (vacío si ya se terminó)
     */
    public Arreglo<Paso> opciones(int sospecha, boolean haySucia) {
        Arreglo<Paso> posibles = new Arreglo<>();
        Arreglo<Paso> hijos = arbol.hijos(actual);
        for (int k = 0; k < hijos.longitud(); k++) {
            if (hijos.obtener(k).sale(sospecha, haySucia)) {
                posibles.agregar(hijos.obtener(k));
            }
        }
        return posibles;
    }

    /** Baja por una respuesta (la llama Encargos, que aplica sus efectos). */
    void bajar(Paso respuesta) {
        Paso padre = arbol.padre(respuesta);
        if (padre != actual) {
            throw new IllegalStateException("Esa respuesta no es de esta pregunta");
        }
        actual = respuesta;
    }

    /** El camino desde la raíz hasta donde va la conversación (para las pruebas). */
    Arreglo<Paso> camino() {
        return arbol.camino(actual);
    }
}
