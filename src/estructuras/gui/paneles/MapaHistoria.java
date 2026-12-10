package estructuras.gui.paneles;

import estructuras.datos.ArbolNario;
import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.simulacion.Encargo;
import estructuras.simulacion.Encargos;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Interrogatorio;
import estructuras.simulacion.Noticiero;
import estructuras.simulacion.Simulador;
import estructuras.simulacion.Visados;
import java.awt.Color;

/**
 * Las decisiones de la historia, en un árbol n-ario: de la raíz cuelgan los
 * ciclos; de cada uno, su noticiero, los encargos de Atigrardo y la visita de la
 * DIAN, y de cada cosa, lo que se puede hacer y lo que pasa. Se arma con los
 * mismos archivos que usa el juego (encargos.txt, dian.txt y noticiero.txt),
 * así que si cambian, cambia el árbol.
 */
final class MapaHistoria {

    /**
     * Una consecuencia, que se dibuja como una etiqueta de color.
     *
     * @param texto por ejemplo "sospecha +20"
     * @param color bueno, malo o de qué se trata
     */
    record Efecto(String texto, Color color) {
    }

    /** Un nodo del árbol. Dos nodos son iguales solo si son el mismo, aunque digan lo mismo. */
    static final class Nodo {

        private final String titulo;
        private final String texto;
        private final Color color;
        private final Arreglo<Efecto> efectos = new Arreglo<>();

        private Nodo(String titulo, String texto, Color color) {
            this.titulo = titulo;
            this.texto = texto;
            this.color = color;
        }

        String getTitulo() {
            return titulo;
        }

        String getTexto() {
            return texto;
        }

        Color getColor() {
            return color;
        }

        Arreglo<Efecto> getEfectos() {
            return efectos;
        }

        private Nodo con(String efecto, Color color) {
            efectos.agregar(new Efecto(efecto, color));
            return this;
        }

        @Override
        public String toString() {
            return titulo;
        }
    }

    private final Encargos encargos = new Encargos();
    private final Noticiero noticiero = new Noticiero();
    private final ArbolNario<Nodo> arbol;

    /**
     * Arma el árbol leyendo otra vez los archivos.
     *
     * @param ciclo el único ciclo que se quiere ver, o 0 para verlos todos (con lo que se repite en cada uno)
     */
    MapaHistoria(int ciclo) {
        arbol = new ArbolNario<>(new Nodo("La historia", ciclo == 0 ? Historia.JORNADAS + " ciclos, uno detrás de otro"
                : "Solo el ciclo " + ciclo, Tema.MENU_SELECCION));
        if (ciclo == 0) {
            siempre();
        }
        for (int c = 1; c <= Historia.JORNADAS; c++) {
            if (ciclo == 0 || ciclo == c) {
                ciclo(c);
            }
        }
    }

    ArbolNario<Nodo> getArbol() {
        return arbol;
    }

    int getParaSocio() {
        return encargos.getParaSocio();
    }

    int cuantosEncargos() {
        return encargos.getTodos().longitud();
    }

    // --- Lo de todos los ciclos ---

    private void siempre() {
        Nodo raiz = colgar(arbol.getRaiz(), new Nodo("En todos los ciclos", "Lo que se decide cada día", Tema.PUESTO_RUTAS));
        Nodo indice = colgar(raiz, new Nodo("El índice", "Amanece con una rama sin equilibrio", Tema.PUESTO_INDICE));
        colgar(indice, new Nodo("Rotar a mano", "Es gratis.", Tema.EXITO));
        colgar(indice, new Nodo("Llamar al técnico", "Cobra por cada nivel de altura que sobre.", Tema.PELIGRO)
                .con("libros −", Tema.PELIGRO));
        Nodo pista = colgar(raiz, new Nodo("La pista", "Cuándo salir, si el pronóstico anuncia lluvia", Tema.PUESTO_PISTA));
        colgar(pista, new Nodo("Salir a otra hora", "Se vende lo de esa hora.", Tema.EXITO));
        colgar(pista, new Nodo("Meterse bajo la lluvia", "Hay cupos y te compran los de los vuelos cancelados. Si llueve, a esperar.",
                Tema.ADVERTENCIA).con("ventas +", Tema.EXITO).con("libros −, si llueve", Tema.PELIGRO));
        Nodo migracion = colgar(raiz, new Nodo("Migración", "Cada pasajero de la muestra vale por varios del vuelo",
                Tema.PUESTO_MIGRACION));
        colgar(migracion, new Nodo("Decidir bien", "Sube el porcentaje de aciertos.", Tema.EXITO).con("migración +", Tema.EXITO));
        colgar(migracion, new Nodo("Dejar pasar a quien no debía", "Multa por cada pasajero que representa, más cara en cada ciclo.",
                Tema.PELIGRO)
                .con("migración −", Tema.PELIGRO).con("libros −", Tema.PELIGRO));
        colgar(migracion, new Nodo("Devolver a quien sí podía", "No viaja, y se le devuelve el tiquete.", Tema.PELIGRO)
                .con("migración −", Tema.PELIGRO).con("libros −", Tema.PELIGRO));
        Nodo vuelo = colgar(raiz, new Nodo("El vuelo", "Hay que esquivar los obstáculos", Tema.PUESTO_VUELO));
        colgar(vuelo, new Nodo("Esquivar a tiempo", "No cuesta nada más.", Tema.EXITO));
        colgar(vuelo, new Nodo("Dejárselo al copiloto", "Cobra por cada obstáculo.", Tema.PELIGRO).con("libros −", Tema.PELIGRO));
        colgar(vuelo, new Nodo("Quedarse sin combustible", "Aterrizaje de emergencia: en el ciclo siguiente se vende menos.",
                Tema.PELIGRO).con("libros −", Tema.PELIGRO));
    }

    // --- Un ciclo ---

    private void ciclo(int c) {
        Nodo raiz = colgar(arbol.getRaiz(), new Nodo("Ciclo " + c, c == 1 ? "Con el tutorial del técnico" : "", Tema.PUESTO_RUTAS));
        Arreglo<Noticiero.Emision> emisiones = noticiero.emisiones(c);
        Nodo noticias = emisiones.longitud() < 2 ? raiz : colgar(raiz, new Nodo("El noticiero",
                "Cada partida ve una de estas " + emisiones.longitud() + " emisiones", Tema.TORMENTA));
        for (int k = 0; k < emisiones.longitud(); k++) {
            Arreglo<Visados.Regla> reglas = emisiones.obtener(k).reglas();
            colgar(noticias, new Nodo(emisiones.longitud() < 2 ? "El noticiero" : "Emisión " + (k + 1), reglas.esVacio()
                    ? "Las visas siguen como en el ciclo anterior." : "Se les pide visa a: " + Visados.enPalabras(reglas) + ".",
                    Tema.TORMENTA));
        }
        for (int k = 0; k < encargos.getTodos().longitud(); k++) {
            if (encargos.getTodos().obtener(k).getCiclo() == c) {
                encargo(raiz, encargos.getTodos().obtener(k));
            }
        }
        Interrogatorio visita = encargos.visita(c);
        if (visita != null) {
            Nodo dian = colgar(raiz, new Nodo("DIAN: " + visita.getQuien().nombre(), "«" + limpio(visita.getActual().getReplica())
                    + "»", Tema.ESPECIAL_DIAN));
            respuestas(dian, visita, visita.getActual());
        }
    }

    private void encargo(Nodo raiz, Encargo e) {
        Nodo quien = colgar(raiz, new Nodo("Encargo: " + e.getEspecial().nombre(), "Atigrardo pide dejar pasar a esta persona con todo"
                + (e.getProblema().isEmpty() ? "." : "; trae " + e.getProblema() + "."), Tema.ESPECIAL_RECOMENDADO));
        colgar(quien, new Nodo("Pasa con todo", "", Tema.ESPECIAL_RECOMENDADO).con("+" + Dinero.corto(e.getPaga()) + " de Atigrardo",
                Tema.ADVERTENCIA).con("+1 favor", Tema.PUESTO_INDICE).con(puntos(e.getSospecha()), color(e.getSospecha())));
        colgar(quien, new Nodo("Pasa, pero le decomisas algo", "Atigrardo no paga.", Tema.ESPECIAL_RECOMENDADO)
                .con(puntos(e.getSospecha() / 2), color(e.getSospecha())));
        colgar(quien, new Nodo("No pasa", "Atigrardo descuenta una parte.", Tema.ESPECIAL_RECOMENDADO)
                .con(Dinero.corto(-encargos.descuentoPor(e)), Tema.PELIGRO)
                .con(puntos(-encargos.getBajaPorRechazar()), color(-encargos.getBajaPorRechazar())));
    }

    /** Las respuestas que cuelgan de un punto de la conversación, con lo que cuelga de cada una. */
    private void respuestas(Nodo padre, Interrogatorio visita, Interrogatorio.Paso paso) {
        Arreglo<Interrogatorio.Paso> hijos = visita.hijos(paso);
        for (int k = 0; k < hijos.longitud(); k++) {
            Interrogatorio.Paso p = hijos.obtener(k);
            Nodo n = colgar(padre, new Nodo(limpio(p.getRespuesta()), p.getReplica().isEmpty() ? "" : "«" + limpio(p.getReplica())
                    + "»", Tema.ESPECIAL_DIAN));
            if (!p.getCondicion().isEmpty()) {
                n.con("solo " + p.getCondicion(), Tema.TORMENTA);
            }
            for (int j = 0; j < p.getEfectos().longitud(); j++) {
                long valor = p.getEfectos().obtener(j).valor();
                switch (p.getEfectos().obtener(j).tipo()) {
                    case SOSPECHA -> n.con(puntos(valor), color(valor));
                    case PAGA -> n.con(Dinero.corto(-valor), Tema.PELIGRO);
                    case DECLARA -> n.con("pagas el " + valor + " % de lo de Atigrardo y queda limpio", Tema.PRIMARIO);
                    case SOBORNO -> n.con("soborno", Tema.TORMENTA);
                }
            }
            respuestas(n, visita, p);
        }
    }

    private Nodo colgar(Nodo padre, Nodo hijo) {
        arbol.agregar(padre, hijo);
        return hijo;
    }

    private static String puntos(long valor) {
        return "sospecha " + (valor < 0 ? "−" + -valor : "+" + valor);
    }

    private static Color color(long sospecha) {
        return sospecha > 0 ? Tema.PELIGRO : Tema.EXITO;
    }

    /** El texto de los archivos, con los comodines como se entienden por fuera de una partida. */
    private static String limpio(String texto) {
        return texto.replace("{aerolinea}", Simulador.AEROLINEA).replace("{sucia}", "$X").replace("{sospecha}", "X %")
                .replace("{", "").replace("}", "");
    }
}
