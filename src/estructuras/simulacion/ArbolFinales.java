package estructuras.simulacion;

import estructuras.datos.ArbolNario;
import estructuras.datos.Arreglo;
import estructuras.simulacion.Historia.Final;
import java.util.function.Predicate;

/**
 * El árbol de decisión con que se escoge el final de la historia. Cada nodo
 * interno es una pregunta con dos hijos, el del sí y el del no, y las hojas
 * son los finales: para saber cuál toca se baja desde la raíz respondiendo
 * (ver camino). Es el mismo árbol que se ve en la consola, en Historia.
 */
public final class ArbolFinales {

    /**
     * Con lo que se responde a las preguntas.
     *
     * @param aciertos   cuántas decisiones de migración fueron correctas
     * @param decisiones cuántas se tomaron
     * @param libros     lo que hay en los libros, en pesos
     * @param favores    cuántos favores se le hicieron a Atigrardo
     * @param sospecha   cuánto sospecha la DIAN
     */
    public record Cuentas(int aciertos, int decisiones, long libros, int favores, int sospecha) {

        /**
         * Devuelve el porcentaje de aciertos.
         *
         * @return de 0 a 100 (0 si no se ha decidido nada)
         */
        public int porcentaje() {
            return decisiones == 0 ? 0 : Math.round(100f * aciertos / decisiones);
        }
    }

    /** Un nodo: una pregunta o, en las hojas, un final. Dos nodos son iguales solo si son el mismo. */
    public static final class Nodo {

        private final String pregunta;
        private final String si;
        private final String no;
        private final Predicate<Cuentas> condicion;   // null en las hojas
        private final Final fin;                      // null en las preguntas
        private Nodo implicada;                       // una pregunta que, si aquí es sí, ya no hay que mencionar

        private Nodo(String pregunta, String si, String no, Predicate<Cuentas> condicion, Final fin) {
            this.pregunta = pregunta;
            this.si = si;
            this.no = no;
            this.condicion = condicion;
            this.fin = fin;
        }

        /**
         * Devuelve la pregunta.
         *
         * @return la pregunta, o "" si es una hoja
         */
        public String getPregunta() {
            return pregunta;
        }

        /**
         * Devuelve lo que significa una respuesta, para escribir lo que se necesita para llegar a un final.
         *
         * @param respuesta true para el sí
         * @return por ejemplo "sospecha por debajo del 100 %"
         */
        public String requisito(boolean respuesta) {
            return respuesta ? si : no;
        }

        /**
         * Devuelve el final de una hoja.
         *
         * @return el final, o null si es una pregunta
         */
        public Final getFinal() {
            return fin;
        }

        @Override
        public String toString() {
            return fin == null ? pregunta : fin.getTitulo();
        }
    }

    private final ArbolNario<Nodo> arbol;

    /**
     * Arma el árbol.
     *
     * @param paraSocio cuántos favores hacen falta para el final del socio
     */
    public ArbolFinales(int paraSocio) {
        Nodo sospecha = pregunta("¿La sospecha de la DIAN llegó al " + Encargos.LIMITE + " %?",
                "sospecha al " + Encargos.LIMITE + " %", "sospecha por debajo del " + Encargos.LIMITE + " %",
                c -> c.sospecha() >= Encargos.LIMITE);
        Nodo favores = pregunta("¿Le hiciste a Atigrardo " + paraSocio + " favores o más?",
                paraSocio + " favores o más", "menos de " + paraSocio + " favores",
                c -> c.favores() >= paraSocio && c.favores() > 0);
        int sigues = Final.SIGUES.getMinimo();
        Nodo errores = pregunta("¿Menos del " + sigues + " % de aciertos en migración?",
                "menos del " + sigues + " % en migración", sigues + " % o más en migración", c -> c.porcentaje() < sigues);
        Nodo rojo = pregunta("¿Los libros están en rojo?", "los libros en rojo", "los libros sin números rojos",
                c -> c.libros() < 0);
        int ascenso = Final.ASCENSO.getMinimo();
        Nodo aciertos = pregunta("¿" + ascenso + " % de aciertos o más?", ascenso + " % o más en migración",
                "menos del " + ascenso + " % en migración", c -> c.porcentaje() >= ascenso);
        String capital = "$" + Economia.CAPITAL_INICIAL / 1_000_000 + " M";
        Nodo ganancia = pregunta("¿Hay más de " + capital + " en los libros?", "más de " + capital + " en los libros",
                capital + " o menos en los libros", c -> c.libros() > Economia.CAPITAL_INICIAL);

        aciertos.implicada = errores;
        ganancia.implicada = rojo;

        arbol = new ArbolNario<>(sospecha);
        // Los hijos van siempre en este orden: el del sí y el del no
        arbol.agregar(sospecha, hoja(Final.DIAN));
        arbol.agregar(sospecha, favores);
        arbol.agregar(favores, hoja(Final.SOCIO));
        arbol.agregar(favores, errores);
        arbol.agregar(errores, hoja(Final.DESPIDO));
        arbol.agregar(errores, rojo);
        arbol.agregar(rojo, hoja(Final.QUIEBRA));
        arbol.agregar(rojo, aciertos);
        arbol.agregar(aciertos, ganancia);
        arbol.agregar(aciertos, hoja(Final.SIGUES));
        arbol.agregar(ganancia, hoja(Final.GERENCIA));
        arbol.agregar(ganancia, hoja(Final.ASCENSO));
    }

    private static Nodo pregunta(String texto, String si, String no, Predicate<Cuentas> condicion) {
        return new Nodo(texto, si, no, condicion, null);
    }

    private static Nodo hoja(Final fin) {
        return new Nodo("", "", "", null, fin);
    }

    /**
     * Devuelve la primera pregunta.
     *
     * @return la raíz
     */
    public Nodo getRaiz() {
        return arbol.getRaiz();
    }

    /**
     * Devuelve a dónde se baja desde una pregunta según la respuesta.
     *
     * @param pregunta  un nodo que no es una hoja
     * @param respuesta true para el sí
     * @return el hijo
     */
    public Nodo hijo(Nodo pregunta, boolean respuesta) {
        return arbol.hijos(pregunta).obtener(respuesta ? 0 : 1);
    }

    /**
     * Baja desde la raíz respondiendo cada pregunta.
     *
     * @param c con lo que se responde
     * @return el camino, de la raíz al final que toca
     */
    public Arreglo<Nodo> camino(Cuentas c) {
        Arreglo<Nodo> camino = new Arreglo<>();
        Nodo n = arbol.getRaiz();
        camino.agregar(n);
        while (n.fin == null) {
            n = hijo(n, n.condicion.test(c));
            camino.agregar(n);
        }
        return camino;
    }

    /**
     * Devuelve el final que toca.
     *
     * @param c con lo que se responde
     * @return el final de la hoja a la que se llega
     */
    public Final decidir(Cuentas c) {
        Arreglo<Nodo> camino = camino(c);
        return camino.obtener(camino.longitud() - 1).fin;
    }

    /**
     * Devuelve todo lo que hace falta para llegar a un final: una cosa por
     * cada pregunta que hay en su camino desde la raíz, sin las que sobran
     * (con «85 % o más» no hace falta decir «60 % o más»).
     *
     * @param fin el final
     * @return lo que se necesita, en orden (vacío si no está en el árbol)
     */
    public Arreglo<String> requisitos(Final fin) {
        Arreglo<String> lista = new Arreglo<>();
        Arreglo<Nodo> hojas = arbol.hojas();
        for (int k = 0; k < hojas.longitud(); k++) {
            if (hojas.obtener(k).fin != fin) {
                continue;
            }
            Arreglo<Nodo> camino = arbol.camino(hojas.obtener(k));
            for (int j = 0; j + 1 < camino.longitud(); j++) {
                Nodo n = camino.obtener(j);
                boolean sobra = false;
                for (int i = j + 1; i + 1 < camino.longitud(); i++) {
                    sobra |= camino.obtener(i).implicada == n && hijo(camino.obtener(i), true) == camino.obtener(i + 1);
                }
                if (!sobra) {
                    lista.agregar(n.requisito(hijo(n, true) == camino.obtener(j + 1)));
                }
            }
        }
        return lista;
    }
}
