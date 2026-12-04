package estructuras.gui.paneles;

import estructuras.datos.ArbolNario;
import estructuras.datos.Arreglo;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.ArbolFinales;
import estructuras.simulacion.ArbolFinales.Cuentas;
import estructuras.simulacion.Flota;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.Progreso;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import javax.swing.JViewport;

/**
 * Dibuja la historia en la consola, de dos maneras: el árbol de decisión con
 * que se escoge el final (las preguntas bajan por la izquierda y los finales
 * salen a la derecha, cada uno con lo que se necesita para llegar a él; en
 * verde, el camino de las cuentas que se pongan) y el árbol de las decisiones
 * de cada ciclo (ver MapaHistoria), con sangría según el nivel.
 */
public class LienzoHistoria extends PanelLienzo {

    private static final int MARGEN = 22;
    private static final int ANCHO_MINIMO = 520;
    private static final int ENTRE_FILAS = 22;
    private static final int SANGRIA = 34;
    private static final int FRANJA = 28;     // el alto del título de un final

    /** Un nodo del árbol de los finales, con su lugar. */
    private static final class Puesto {

        private final ArbolFinales.Nodo nodo;
        private final Puesto padre;
        private final boolean respuesta;  // con cuál se llega desde el padre
        private final int fila;
        private int x;
        private int y;
        private int ancho;
        private int alto;

        private Puesto(ArbolFinales.Nodo nodo, Puesto padre, boolean respuesta, int fila) {
            this.nodo = nodo;
            this.padre = padre;
            this.respuesta = respuesta;
            this.fila = fila;
        }
    }

    private final Progreso progreso;
    private MapaHistoria mapa = new MapaHistoria(0);
    private ArbolFinales finales = new ArbolFinales(mapa.getParaSocio());
    private Cuentas cuentas = new Cuentas(0, 0, 0, 0, 0);
    private boolean verFinales = true;
    private int y;            // por dónde va el dibujo de las decisiones

    /**
     * Crea el lienzo, con los finales.
     *
     * @param progreso para marcar los finales a los que ya se llegó
     */
    public LienzoHistoria(Progreso progreso) {
        super("");
        this.progreso = progreso;
    }

    /**
     * Devuelve el color de un final.
     *
     * @param f el final
     * @return su color
     */
    public static Color colorDe(Final f) {
        return switch (f) {
            case GERENCIA -> Tema.PUESTO_VUELO;
            case ASCENSO -> Tema.EXITO;
            case SIGUES -> Tema.ADVERTENCIA;
            case DESPIDO -> Tema.PELIGRO;
            case QUIEBRA -> Tema.DIALOGO_BORDE;
            case SOCIO -> Tema.PUESTO_INDICE;
            case DIAN -> Tema.TORMENTA;
        };
    }

    // --- Qué se ve ---

    /** Muestra el árbol de los finales. */
    void verFinales() {
        verFinales = true;
    }

    /** Muestra las decisiones de un ciclo (0 = de todos). */
    void verDecisiones(int ciclo) {
        verFinales = false;
        mapa = new MapaHistoria(ciclo);
    }

    /** Vuelve a leer los archivos de la historia. */
    void recargar(int ciclo) {
        mapa = new MapaHistoria(ciclo);
        finales = new ArbolFinales(mapa.getParaSocio());
    }

    /** Con qué cuentas se marca el camino. */
    void setCuentas(Cuentas cuentas) {
        this.cuentas = cuentas;
    }

    Final decidir() {
        return finales.decidir(cuentas);
    }

    int cuantosEncargos() {
        return mapa.cuantosEncargos();
    }

    boolean isVerFinales() {
        return verFinales;
    }

    // --- El tamaño ---

    private int ancho() {
        int vista = getParent() instanceof JViewport ? getParent().getWidth() : getWidth();
        return Math.max(ANCHO_MINIMO, vista);
    }

    @Override
    public Dimension getPreferredSize() {
        int alto;
        if (verFinales) {
            Arreglo<Puesto> puestos = acomodar();
            alto = 0;
            for (int k = 0; k < puestos.longitud(); k++) {
                alto = Math.max(alto, puestos.obtener(k).y + puestos.obtener(k).alto);
            }
        } else {
            alto = decisiones(null);
        }
        return new Dimension(ANCHO_MINIMO, alto + MARGEN);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        if (verFinales) {
            finales(g2);
        } else {
            decisiones(g2);
        }
    }

    // --- Los finales ---

    /** Le da su lugar a cada nodo: las preguntas, una debajo de otra; los finales, a la derecha, centrados en su fila. */
    private Arreglo<Puesto> acomodar() {
        Arreglo<Puesto> puestos = new Arreglo<>();
        colocar(puestos, finales.getRaiz(), null, false, 0);
        FontMetrics fn = getFontMetrics(Tema.NEGRITA);
        int anchoPregunta = Math.min(270, ancho() / 3);
        int xFinales = MARGEN + anchoPregunta + 74;
        int filas = 0;
        for (int k = 0; k < puestos.longitud(); k++) {
            Puesto p = puestos.obtener(k);
            boolean hoja = p.nodo.getFinal() != null;
            p.x = hoja ? xFinales : MARGEN;
            p.ancho = hoja ? ancho() - xFinales - MARGEN : anchoPregunta;
            p.alto = hoja ? altoFinal(p) : 26 + partir(fn, p.nodo.getPregunta(), anchoPregunta - 32).longitud() * fn.getHeight();
            filas = Math.max(filas, p.fila + 1);
        }
        int arriba = MARGEN + 26;
        for (int f = 0; f < filas; f++) {
            int alto = 0;
            for (int k = 0; k < puestos.longitud(); k++) {
                alto = puestos.obtener(k).fila == f ? Math.max(alto, puestos.obtener(k).alto) : alto;
            }
            for (int k = 0; k < puestos.longitud(); k++) {
                if (puestos.obtener(k).fila == f) {
                    puestos.obtener(k).y = arriba + (alto - puestos.obtener(k).alto) / 2;
                }
            }
            arriba += alto + ENTRE_FILAS;
        }
        return puestos;
    }

    /** Coloca un nodo en una fila y, desde ahí, lo que cuelga de él. Devuelve la primera fila que queda libre. */
    private int colocar(Arreglo<Puesto> puestos, ArbolFinales.Nodo nodo, Puesto padre, boolean respuesta, int fila) {
        Puesto p = new Puesto(nodo, padre, respuesta, fila);
        puestos.agregar(p);
        if (nodo.getFinal() != null) {
            return fila + 1;
        }
        int libre = fila;
        // Primero los finales (uno en la misma fila de la pregunta) y después las otras preguntas, debajo
        for (boolean r : new boolean[] {true, false}) {
            if (finales.hijo(nodo, r).getFinal() != null) {
                libre = colocar(puestos, finales.hijo(nodo, r), p, r, libre);
            }
        }
        libre = Math.max(libre, fila + 1);
        for (boolean r : new boolean[] {true, false}) {
            if (finales.hijo(nodo, r).getFinal() == null) {
                libre = colocar(puestos, finales.hijo(nodo, r), p, r, libre);
            }
        }
        return libre;
    }

    /** Los renglones de la tarjeta de un final: lo que se necesita y el avión que se gana. */
    private Arreglo<String> renglones(Final f, FontMetrics fm, int ancho) {
        Arreglo<String> requisitos = finales.requisitos(f);
        StringBuilder sb = new StringBuilder("Se necesita: ");
        for (int k = 0; k < requisitos.longitud(); k++) {
            sb.append(k == 0 ? "" : k < requisitos.longitud() - 1 ? ", " : " y ").append(requisitos.obtener(k));
        }
        Arreglo<String> lineas = partir(fm, sb.append('.').toString(), ancho);
        Arreglo<ModeloAvion> aviones = Flota.desbloquea(f);
        if (!aviones.esVacio()) {
            lineas.agregar("Desbloquea: " + aviones.obtener(0).nombre());
        }
        return lineas;
    }

    private int altoFinal(Puesto p) {
        FontMetrics fm = getFontMetrics(Tema.PEQUENA);
        return FRANJA + 14 + renglones(p.nodo.getFinal(), fm, p.ancho - 28).longitud() * fm.getHeight();
    }

    private void finales(Graphics2D g2) {
        Arreglo<Puesto> puestos = acomodar();
        Arreglo<ArbolFinales.Nodo> camino = finales.camino(cuentas);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("Se pregunta de arriba abajo. En verde, el camino con las cuentas de la izquierda.", MARGEN, MARGEN + 6);
        // Primero las ramas (las del camino, encima de las otras) y después los nodos
        for (boolean marcadas : new boolean[] {false, true}) {
            for (int k = 0; k < puestos.longitud(); k++) {
                if (puestos.obtener(k).padre != null && esta(camino, puestos.obtener(k).nodo) == marcadas) {
                    rama(g2, puestos.obtener(k), marcadas);
                }
            }
        }
        for (int k = 0; k < puestos.longitud(); k++) {
            Puesto p = puestos.obtener(k);
            if (p.nodo.getFinal() == null) {
                pregunta(g2, p, esta(camino, p.nodo));
            } else {
                fin(g2, p, esta(camino, p.nodo));
            }
        }
    }

    private static boolean esta(Arreglo<ArbolFinales.Nodo> camino, ArbolFinales.Nodo nodo) {
        for (int k = 0; k < camino.longitud(); k++) {
            if (camino.obtener(k) == nodo) {
                return true;
            }
        }
        return false;
    }

    /** La flecha del padre al nodo, con la respuesta. */
    private void rama(Graphics2D g2, Puesto p, boolean marcada) {
        Stroke antes = g2.getStroke();
        g2.setStroke(new BasicStroke(marcada ? 4f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(marcada ? Tema.EXITO : Tema.BORDE);
        int medioPadre = p.padre.x + p.padre.ancho / 2;
        int bajoPadre = p.padre.y + p.padre.alto;
        int medio = p.y + p.alto / 2;
        int xLetra = p.x - 37;
        int yLetra = medio - 13;
        if (p.nodo.getFinal() == null) {
            g2.drawLine(medioPadre, bajoPadre, medioPadre, p.y - 8);
            g2.fillPolygon(new int[] {medioPadre, medioPadre - 7, medioPadre + 7}, new int[] {p.y, p.y - 10, p.y - 10}, 3);
            xLetra = medioPadre + 18;
            yLetra = (bajoPadre + p.y) / 2;
        } else {
            if (p.fila == p.padre.fila) {
                g2.drawLine(p.padre.x + p.padre.ancho, medio, p.x - 8, medio);
            } else {
                g2.drawLine(medioPadre, bajoPadre, medioPadre, medio);
                g2.drawLine(medioPadre, medio, p.x - 8, medio);
            }
            g2.fillPolygon(new int[] {p.x, p.x - 10, p.x - 10}, new int[] {medio, medio - 7, medio + 7}, 3);
        }
        g2.setStroke(antes);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(marcada ? Tema.EXITO : Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, p.respuesta ? "sí" : "no", xLetra, yLetra);
    }

    private void pregunta(Graphics2D g2, Puesto p, boolean marcada) {
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(p.x, p.y, p.ancho, p.alto, 24, 24);
        Stroke antes = g2.getStroke();
        g2.setStroke(new BasicStroke(marcada ? 3f : 1.5f));
        g2.setColor(marcada ? Tema.EXITO : Tema.PRIMARIO);
        g2.drawRoundRect(p.x, p.y, p.ancho, p.alto, 24, 24);
        g2.setStroke(antes);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<String> lineas = partir(fm, p.nodo.getPregunta(), p.ancho - 32);
        for (int k = 0; k < lineas.longitud(); k++) {
            g2.drawString(lineas.obtener(k), p.x + (p.ancho - fm.stringWidth(lineas.obtener(k))) / 2,
                    p.y + 13 + fm.getAscent() + k * fm.getHeight());
        }
    }

    private void fin(Graphics2D g2, Puesto p, boolean marcado) {
        Final f = p.nodo.getFinal();
        Stroke antes = g2.getStroke();
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(p.x, p.y, p.ancho, p.alto, 12, 12);
        g2.setColor(colorDe(f));
        g2.fillRoundRect(p.x, p.y, p.ancho, FRANJA, 12, 12);
        g2.fillRect(p.x, p.y + FRANJA / 2, p.ancho, FRANJA / 2);
        g2.setStroke(new BasicStroke(marcado ? 4f : 1f));
        g2.setColor(marcado ? Tema.EXITO : Tema.BORDE);
        g2.drawRoundRect(p.x, p.y, p.ancho, p.alto, 12, 12);
        g2.setStroke(antes);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO_SOBRE_COLOR);
        g2.drawString(f.getTitulo(), p.x + 14, p.y + 19);
        g2.setFont(Tema.PEQUENA);
        FontMetrics fm = g2.getFontMetrics();
        if (progreso.hay(f)) {
            String ya = "ya llegaste";
            g2.drawString(ya, p.x + p.ancho - 14 - fm.stringWidth(ya), p.y + 18);
        }
        escribir(g2, renglones(f, fm, p.ancho - 28), Tema.PEQUENA, Tema.TEXTO, p.x + 14, p.y + FRANJA + 7);
    }

    // --- Las decisiones ---

    /** Dibuja el árbol con sangría (o, sin lápiz, solo lo mide). Devuelve hasta dónde baja. */
    private int decisiones(Graphics2D g2) {
        y = MARGEN;
        ArbolNario<MapaHistoria.Nodo> arbol = mapa.getArbol();
        rama(g2, arbol, arbol.getRaiz(), 0);
        return y;
    }

    /** Dibuja un nodo y todo lo que cuelga de él (preorden). Devuelve la y por donde se engancha a su padre. */
    private int rama(Graphics2D g2, ArbolNario<MapaHistoria.Nodo> arbol, MapaHistoria.Nodo nodo, int nivel) {
        int x = MARGEN + nivel * SANGRIA;
        int enganche = y + 16;
        tarjeta(g2, nodo, x, ancho() - x - MARGEN);
        Arreglo<MapaHistoria.Nodo> hijos = arbol.hijos(nodo);
        int xLinea = x + 14;
        int desde = y - 8;
        for (int k = 0; k < hijos.longitud(); k++) {
            int hasta = rama(g2, arbol, hijos.obtener(k), nivel + 1);
            if (g2 != null) {
                Stroke antes = g2.getStroke();
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(nodo.getColor());
                g2.drawLine(xLinea, desde, xLinea, hasta);
                g2.drawLine(xLinea, hasta, x + SANGRIA - 1, hasta);
                g2.setStroke(antes);
            }
            desde = hasta;
        }
        return enganche;
    }

    private void tarjeta(Graphics2D g2, MapaHistoria.Nodo nodo, int x, int ancho) {
        FontMetrics fn = getFontMetrics(Tema.NEGRITA);
        FontMetrics fp = getFontMetrics(Tema.PEQUENA);
        Arreglo<String> titulo = partir(fn, nodo.getTitulo(), ancho - 30);
        Arreglo<String> texto = nodo.getTexto().isEmpty() ? new Arreglo<>() : partir(fp, nodo.getTexto(), ancho - 30);
        // Si caben, las etiquetas van al lado del título; si no, debajo del texto
        int anchoEfectos = anchoEfectos(nodo);
        boolean alLado = titulo.longitud() == 1 && fn.stringWidth(nodo.getTitulo()) + anchoEfectos + 50 <= ancho;
        int altoEfectos = nodo.getEfectos().esVacio() || alLado ? 0 : efectos(null, nodo, x + 18, 0, ancho - 30);
        int alto = 14 + titulo.longitud() * fn.getHeight() + texto.longitud() * fp.getHeight() + altoEfectos;
        if (g2 != null) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, ancho, alto, 10, 10);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, y, ancho, alto, 10, 10);
            g2.setColor(nodo.getColor());
            g2.fillRoundRect(x, y, 8, alto, 8, 8);
            int arriba = y + 7;
            escribir(g2, titulo, Tema.NEGRITA, Tema.TEXTO, x + 18, arriba);
            arriba += titulo.longitud() * fn.getHeight();
            escribir(g2, texto, Tema.PEQUENA, Tema.TEXTO_SUAVE, x + 18, arriba);
            arriba += texto.longitud() * fp.getHeight();
            if (altoEfectos > 0) {
                efectos(g2, nodo, x + 18, arriba, ancho - 30);
            } else if (alLado) {
                efectos(g2, nodo, x + ancho - 12 - anchoEfectos, y + 1, anchoEfectos);
            }
        }
        y += alto + 8;
    }

    private static void escribir(Graphics2D g2, Arreglo<String> lineas, Font letra, Color color, int x, int arriba) {
        g2.setFont(letra);
        g2.setColor(color);
        FontMetrics fm = g2.getFontMetrics();
        for (int k = 0; k < lineas.longitud(); k++) {
            g2.drawString(lineas.obtener(k), x, arriba + fm.getAscent() + k * fm.getHeight());
        }
    }

    /** Lo que miden las etiquetas de un nodo en un solo renglón (0 si no tiene). */
    private int anchoEfectos(MapaHistoria.Nodo nodo) {
        FontMetrics fm = getFontMetrics(Tema.PEQUENA_NEGRITA);
        int ancho = 0;
        for (int k = 0; k < nodo.getEfectos().longitud(); k++) {
            ancho += fm.stringWidth(nodo.getEfectos().obtener(k).texto()) + 16 + (k == 0 ? 0 : 6);
        }
        return ancho;
    }

    /** Las etiquetas de lo que pasa, en los renglones que hagan falta (o, sin lápiz, solo las mide). Devuelve su alto. */
    private int efectos(Graphics2D g2, MapaHistoria.Nodo nodo, int x, int arriba, int ancho) {
        FontMetrics fm = getFontMetrics(Tema.PEQUENA_NEGRITA);
        int alto = fm.getHeight() + 4;
        int xe = x;
        int ye = arriba + 4;
        for (int k = 0; k < nodo.getEfectos().longitud(); k++) {
            MapaHistoria.Efecto e = nodo.getEfectos().obtener(k);
            int an = fm.stringWidth(e.texto()) + 16;
            if (xe > x && xe + an > x + ancho) {
                xe = x;
                ye += alto + 4;
            }
            if (g2 != null) {
                g2.setColor(e.color());
                g2.fillRoundRect(xe, ye, an, alto, alto, alto);
                g2.setFont(Tema.PEQUENA_NEGRITA);
                g2.setColor(Tema.TEXTO_SOBRE_COLOR);
                g2.drawString(e.texto(), xe + 8, ye + 2 + fm.getAscent());
            }
            xe += an + 6;
        }
        return ye + alto + 2 - arriba;
    }

    /** Parte el texto en líneas que quepan en el ancho, sin cortar palabras. */
    private static Arreglo<String> partir(FontMetrics fm, String texto, int ancho) {
        Arreglo<String> lineas = new Arreglo<>();
        String linea = "";
        for (String palabra : texto.split(" ")) {
            String prueba = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (fm.stringWidth(prueba) > ancho && !linea.isEmpty()) {
                lineas.agregar(linea);
                linea = palabra;
            } else {
                linea = prueba;
            }
        }
        lineas.agregar(linea);
        return lineas;
    }
}
