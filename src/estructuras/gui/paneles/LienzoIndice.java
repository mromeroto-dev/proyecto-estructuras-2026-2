package estructuras.gui.paneles;

import estructuras.datos.ArbolAVL;
import estructuras.datos.ArbolAVL.Rotacion;
import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Destino;
import estructuras.simulacion.ModuloDestinos;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.Timer;

/**
 * Dibujo del índice de destinos: el árbol AVL por nombre de ciudad.
 *
 * Cada nodo va en la columna de su lugar en el inorden (el orden alfabético)
 * y en la fila de su nivel. Como una rotación no cambia el inorden, al rotar
 * los nodos solo suben o bajan: se ve que el orden se conserva. Junto a cada
 * nodo va su factor de equilibrio (altura izquierda − altura derecha); en
 * rojo, los desequilibrados (2 o más, o −2 o menos).
 *
 * Una cámara decide qué parte del árbol se ve. Cuando el índice se avería,
 * primero se ve todo el árbol y, al rato, la cámara se acerca a la rama
 * dañada (sus nodos y los rojos), donde los nodos se ven grandes y con el
 * nombre de su ciudad. Solo entonces se puede rotar: un clic en un nodo lo
 * elige, y debajo de él aparecen dos botones para rotarlo a la izquierda (sube
 * su hijo derecho) o a la derecha (sube el izquierdo). Cuando el índice queda
 * equilibrado, la cámara se aleja otra vez.
 *
 * @serial exclude
 */
public class LienzoIndice extends PanelLienzo {

    private static final int MARGEN = 24;
    private static final int Y_AREA = 160;              // donde empieza el árbol (arriba van el título y el estado)
    private static final int MAXIMO_POR_COLUMNA = 110;  // píxeles, con la cámara muy cerca
    private static final int MAXIMO_POR_NIVEL = 92;
    private static final int DURACION_NODOS = 320;      // lo que tarda un nodo en llegar a su nuevo lugar, en ms
    private static final int DURACION_CAMARA = 800;
    private static final int ESPERA_ANTES_DE_ACERCAR = 1400; // lo que se ve todo el árbol al averiarse
    private static final int PASO_CAMINO = 260;         // cada nivel del camino de una búsqueda
    private static final int DURACION_DESTELLO = 1000;  // el aro del nodo donde se rotó
    private static final int ANCHO_BOTON = 64;
    private static final int ALTO_BOTON = 24;

    /** Un nodo ya ubicado: su dato, su columna (lugar en el inorden), su nivel, su factor y dónde están sus hijos. */
    private static final class Nodo {
        final Destino dato;
        final int columna;
        final int nivel;
        final int factor;
        Destino datoIzq;
        Destino datoDer;
        int izq = -1;   // posición del hijo en la lista de nodos, o -1
        int der = -1;

        Nodo(Destino dato, int columna, int nivel, int factor) {
            this.dato = dato;
            this.columna = columna;
            this.nivel = nivel;
            this.factor = factor;
        }
    }

    /** Qué parte del árbol se ve: de la columna u0 a la u1 y del nivel v0 al v1 (en unidades del árbol). */
    private record Vista(double u0, double v0, double u1, double v1) {
    }

    private final ModuloDestinos destinos;
    private final Timer reloj = new Timer(30, e -> avanzar());

    private Arreglo<Nodo> nodos = new Arreglo<>();
    // Dónde estaba cada nodo antes del último cambio y dónde está ahora (en unidades: columna y nivel)
    private double[] uAntes = new double[0];
    private double[] vAntes = new double[0];
    private double[] uAhora = new double[0];
    private double[] vAhora = new double[0];
    // Dónde se dibujó cada nodo en el último cuadro, en píxeles (para los clics)
    private double[] xDibujado = new double[0];
    private double[] yDibujado = new double[0];
    private long inicioNodos;

    private Vista camaraDesde = new Vista(0, 0, 1, 1);
    private Vista camaraHasta = new Vista(0, 0, 1, 1);
    private long inicioCamara;
    private boolean enfocado;                // la cámara apunta a la rama dañada
    private boolean presentacionPendiente;   // hay que mostrar la avería apenas se vea la pantalla
    private long acercarEn;                  // cuándo se acerca solo (0: no hay que hacerlo)

    private Destino elegido;
    private Rotacion<Destino> destello;      // la última rotación, para marcar su nodo
    private long inicioDestello;
    private Arreglo<Destino> camino;         // el de la última búsqueda, o null
    private long inicioCamino;

    private Consumer<Destino> alElegir = d -> { };
    private BiConsumer<Destino, Boolean> alRotar = (d, aLaIzquierda) -> { };
    private BooleanSupplier puedeRotar = () -> true;
    private Supplier<String> ayuda = () -> null;

    /**
     * Crea el dibujo del índice.
     *
     * @param destinos de dónde sale el índice
     */
    public LienzoIndice(ModuloDestinos destinos) {
        super("");
        this.destinos = destinos;
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
        recalcular();
        camaraDesde = objetivo();
        camaraHasta = camaraDesde;
        inicioCamara = 0; // al abrir, la cámara ya está en su lugar
        destinos.alCambiar(this::recalcular);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                clic(e.getX(), e.getY());
            }
        });
    }

    // --- Lo que llaman PanelIndice y EstacionIndice ---

    /**
     * Qué hacer con un nodo, en palabras: hacia dónde rotarlo para quitarle
     * peso del lado que le sobra (y si es un zigzag, que primero va el hijo).
     *
     * @param indice el índice
     * @param d      el nodo
     * @return el consejo, para ponerlo después del nombre del nodo
     */
    public static String consejo(ArbolAVL<Destino> indice, Destino d) {
        int f = indice.factorEquilibrio(d);
        if (Math.abs(f) <= 1) {
            return "está equilibrado: no hace falta rotarlo.";
        }
        boolean pesaDerecha = f < 0;
        Destino hijo = pesaDerecha ? indice.derecho(d) : indice.izquierdo(d);
        int fHijo = indice.factorEquilibrio(hijo);
        boolean zigzag = pesaDerecha ? fHijo > 0 : fHijo < 0;
        if (zigzag) {
            return "pesa a la " + (pesaDerecha ? "derecha" : "izquierda") + " y su hijo " + hijo.ciudad() + " pesa al otro"
                    + " lado (un zigzag): primero rota " + hijo.ciudad() + " a la " + (pesaDerecha ? "derecha" : "izquierda")
                    + " y después este a la " + (pesaDerecha ? "izquierda" : "derecha") + ".";
        }
        return "pesa a la " + (pesaDerecha ? "derecha" : "izquierda") + ": rótalo a la "
                + (pesaDerecha ? "izquierda" : "derecha") + " para que suba " + hijo.ciudad() + ".";
    }

    /**
     * De dónde sale la segunda línea del estado mientras hay nodos desequilibrados y ya se puede
     * rotar (null: la de siempre).
     *
     * @param ayuda de dónde sale el texto
     */
    public void setAyuda(Supplier<String> ayuda) {
        this.ayuda = ayuda;
    }

    /**
     * Dónde se dibujó un nodo en el último cuadro, en coordenadas del lienzo (o null): el tutorial
     * lo señala.
     *
     * @param d el destino del nodo
     * @return su lugar, o null si no está
     */
    public Rectangle lugarDe(Destino d) {
        int k = posicion(nodos, d);
        if (k < 0 || k >= xDibujado.length) {
            return null;
        }
        int r = radio(camaraActual(ahora())) + 4;
        return new Rectangle((int) xDibujado[k] - r, (int) yDibujado[k] - r, 2 * r, 2 * r);
    }

    /**
     * Qué hacer al elegir un nodo y al pulsar uno de sus botones de rotar (true: a la izquierda).
     *
     * @param alElegir qué hacer con el nodo elegido (null si se quitó)
     * @param alRotar  qué hacer con el nodo y el lado (true: a la izquierda)
     */
    public void alHacerClic(Consumer<Destino> alElegir, BiConsumer<Destino, Boolean> alRotar) {
        this.alElegir = alElegir;
        this.alRotar = alRotar;
    }

    /**
     * Cuándo se pueden mostrar los botones de rotar (además de que la cámara esté quieta).
     *
     * @param puedeRotar de dónde se sabe si se puede
     */
    public void setPuedeRotar(BooleanSupplier puedeRotar) {
        this.puedeRotar = puedeRotar;
    }

    /**
     * El nodo elegido, o null.
     *
     * @return el nodo elegido, o null
     */
    public Destino getElegido() {
        return elegido;
    }

    /**
     * Marca el nodo donde se acaba de rotar (un aro que se apaga).
     *
     * @param r la rotación que se hizo
     */
    public void rotado(Rotacion<Destino> r) {
        destello = r;
        inicioDestello = ahora();
        reloj.start();
    }

    /** Ilumina, nivel por nivel, el camino de la búsqueda de una ciudad (y aleja la cámara para verlo). */
    void iluminarCamino(String ciudad) {
        camino = destinos.getIndice().camino(Destino.buscado(ciudad));
        inicioCamino = ahora();
        verTodo();
    }

    /** Quita el nodo elegido y lo iluminado. */
    public void limpiar() {
        elegido = null;
        camino = null;
        destello = null;
        repaint();
    }

    /**
     * El índice se acaba de averiar: apenas se vea la pantalla, se muestra
     * todo el árbol un momento y luego la cámara se acerca a la rama dañada.
     */
    public void presentarAveria() {
        limpiar();
        enfocado = false;
        presentacionPendiente = true;
        acercarEn = 0;
        apuntar();
    }

    /** Acerca la cámara a la rama dañada (si hay nodos desequilibrados). */
    public void acercar() {
        presentacionPendiente = false;
        acercarEn = 0;
        enfocado = hayProblema();
        apuntar();
    }

    /** Aleja la cámara para ver todo el árbol. */
    public void verTodo() {
        presentacionPendiente = false;
        acercarEn = 0;
        enfocado = false;
        apuntar();
    }

    /**
     * Indica si ya se puede rotar: la cámara está quieta y, si hay nodos
     * desequilibrados, está cerca de ellos.
     *
     * @return true si ya se puede
     */
    public boolean listoParaEditar() {
        return !camaraMoviendose() && acercarEn == 0 && !presentacionPendiente && (enfocado || !hayProblema());
    }

    /**
     * true si la cámara muestra todo el árbol, hay un problema por ver de cerca y no se va a
     * acercar sola.
     *
     * @return true si falta acercarse
     */
    public boolean estaLejos() {
        return hayProblema() && !enfocado && acercarEn == 0 && !presentacionPendiente;
    }

    // --- Ubicar los nodos y animarlos ---

    /** Vuelve a ubicar los nodos (cambió el índice): cada uno sale de donde estaba hacia su nuevo lugar. */
    private void recalcular() {
        ArbolAVL<Destino> indice = destinos.getIndice();
        Arreglo<Nodo> nuevos = new Arreglo<>();
        ubicar(indice, indice.getRaiz(), 0, new int[1], nuevos);
        int n = nuevos.longitud();
        for (int k = 0; k < n; k++) {
            Nodo nodo = nuevos.obtener(k);
            nodo.izq = posicion(nuevos, nodo.datoIzq);
            nodo.der = posicion(nuevos, nodo.datoDer);
        }
        double[] ua = new double[n];
        double[] va = new double[n];
        for (int k = 0; k < n; k++) {
            int antes = posicion(nodos, nuevos.obtener(k).dato);
            boolean estaba = antes >= 0 && antes < uAhora.length;
            ua[k] = estaba ? uAhora[antes] : Double.NaN;
            va[k] = estaba ? vAhora[antes] : Double.NaN;
        }
        nodos = nuevos;
        uAntes = ua;
        vAntes = va;
        uAhora = new double[n];
        vAhora = new double[n];
        for (int k = 0; k < n; k++) {
            uAhora[k] = Double.isNaN(ua[k]) ? destinoU(k) : ua[k];
            vAhora[k] = Double.isNaN(va[k]) ? destinoV(k) : va[k];
        }
        xDibujado = new double[n];
        yDibujado = new double[n];
        inicioNodos = ahora();
        if (elegido != null && posicion(nodos, elegido) < 0) {
            elegido = null; // lo borraron del catálogo
        }
        if (enfocado && !hayProblema()) {
            enfocado = false; // quedó equilibrado: la cámara se aleja para verlo entero
        }
        apuntar();
    }

    /** Recorre el árbol en inorden: así cada nodo recibe su columna, de izquierda a derecha. */
    private static void ubicar(ArbolAVL<Destino> indice, Destino d, int nivel, int[] columna, Arreglo<Nodo> salida) {
        if (d == null) {
            return;
        }
        Destino izq = indice.izquierdo(d);
        Destino der = indice.derecho(d);
        ubicar(indice, izq, nivel + 1, columna, salida);
        Nodo nodo = new Nodo(d, columna[0]++, nivel, indice.factorEquilibrio(d));
        nodo.datoIzq = izq;
        nodo.datoDer = der;
        salida.agregar(nodo);
        ubicar(indice, der, nivel + 1, columna, salida);
    }

    private double destinoU(int k) {
        return nodos.obtener(k).columna + 0.5;
    }

    private double destinoV(int k) {
        return nodos.obtener(k).nivel;
    }

    private void avanzar() {
        long t = ahora();
        if (acercarEn > 0 && t >= acercarEn) {
            acercar();
        }
        boolean moviendo = t - inicioNodos < DURACION_NODOS;
        boolean brilla = destello != null && t - inicioDestello < DURACION_DESTELLO;
        boolean subeCamino = camino != null && t - inicioCamino < (long) camino.longitud() * PASO_CAMINO;
        if (!moviendo && !brilla && !subeCamino && !camaraMoviendose() && acercarEn == 0 && !presentacionPendiente) {
            reloj.stop();
        }
        repaint();
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    // --- La cámara ---

    private boolean hayProblema() {
        for (int k = 0; k < nodos.longitud(); k++) {
            if (Math.abs(nodos.obtener(k).factor) > 1) {
                return true;
            }
        }
        return false;
    }

    /** La cámara sale de donde está hacia lo que hay que ver ahora. */
    private void apuntar() {
        camaraDesde = camaraActual(ahora());
        camaraHasta = objetivo();
        inicioCamara = ahora();
        reloj.start();
    }

    /**
     * Lo que hay que ver: si está enfocada, la rama dañada y su padre (con
     * margen para el nombre de arriba y los botones de abajo); si no, todo el
     * árbol. Los de más arriba también quedan en rojo, pero se arreglan solos
     * al arreglar la rama. Si no hay rama (o ya no tiene rojos), los rojos.
     */
    private Vista objetivo() {
        int n = Math.max(1, nodos.longitud());
        int altura = 0;
        for (int k = 0; k < nodos.longitud(); k++) {
            altura = Math.max(altura, nodos.obtener(k).nivel + 1);
        }
        Vista todo = new Vista(0, -0.7, n, Math.max(1, altura - 1) + 0.9);
        if (!enfocado) {
            return todo;
        }
        // Los nodos que se enfocan: los de la rama y el padre del de más arriba
        boolean[] enfocar = new boolean[nodos.longitud()];
        Arreglo<Destino> zona = destinos.getZonaAveriada();
        int arriba = -1;
        boolean rojoEnLaRama = false;
        for (int k = 0; k < nodos.longitud(); k++) {
            Nodo nodo = nodos.obtener(k);
            if (posicionDato(zona, nodo.dato) >= 0) {
                enfocar[k] = true;
                rojoEnLaRama |= Math.abs(nodo.factor) > 1;
                if (arriba < 0 || nodo.nivel < nodos.obtener(arriba).nivel) {
                    arriba = k;
                }
            }
        }
        for (int k = 0; k < nodos.longitud() && arriba >= 0; k++) {
            if (nodos.obtener(k).izq == arriba || nodos.obtener(k).der == arriba) {
                enfocar[k] = true;
            }
        }
        if (!rojoEnLaRama) {
            for (int k = 0; k < nodos.longitud(); k++) {
                enfocar[k] = Math.abs(nodos.obtener(k).factor) > 1;
            }
        }
        double u0 = Double.MAX_VALUE;
        double u1 = -Double.MAX_VALUE;
        double v0 = Double.MAX_VALUE;
        double v1 = -Double.MAX_VALUE;
        for (int k = 0; k < nodos.longitud(); k++) {
            if (enfocar[k]) {
                u0 = Math.min(u0, destinoU(k));
                u1 = Math.max(u1, destinoU(k));
                v0 = Math.min(v0, destinoV(k));
                v1 = Math.max(v1, destinoV(k));
            }
        }
        if (u0 == Double.MAX_VALUE) {
            return todo;
        }
        u0 -= 1.2;
        u1 += 1.2;
        v0 -= 1.0;
        v1 += 1.4;
        // Ni tan cerca que solo quepan dos nodos
        double anchoMinimo = 6;
        if (u1 - u0 < anchoMinimo) {
            double centro = (u0 + u1) / 2;
            u0 = centro - anchoMinimo / 2;
            u1 = centro + anchoMinimo / 2;
        }
        if (v1 - v0 < 3.5) {
            v1 = v0 + 3.5;
        }
        return new Vista(u0, v0, u1, v1);
    }

    private Vista camaraActual(long t) {
        double u = suave(Math.max(0, Math.min(1, (t - inicioCamara) / (double) DURACION_CAMARA)));
        return new Vista(camaraDesde.u0() + u * (camaraHasta.u0() - camaraDesde.u0()),
                camaraDesde.v0() + u * (camaraHasta.v0() - camaraDesde.v0()),
                camaraDesde.u1() + u * (camaraHasta.u1() - camaraDesde.u1()),
                camaraDesde.v1() + u * (camaraHasta.v1() - camaraDesde.v1()));
    }

    private boolean camaraMoviendose() {
        return ahora() - inicioCamara < DURACION_CAMARA;
    }

    private int anchoArea() {
        return Math.max(100, getWidth() - 2 * MARGEN);
    }

    private int altoArea() {
        return Math.max(100, getHeight() - Y_AREA - 24);
    }

    /** Píxeles por columna con esta vista (sin pasar del máximo: si sobra, el árbol se centra). */
    private double porColumna(Vista c) {
        return Math.min(MAXIMO_POR_COLUMNA, anchoArea() / (c.u1() - c.u0()));
    }

    private double porNivel(Vista c) {
        return Math.min(MAXIMO_POR_NIVEL, altoArea() / (c.v1() - c.v0()));
    }

    private double x(Vista c, double u) {
        double pu = porColumna(c);
        return MARGEN + (anchoArea() - pu * (c.u1() - c.u0())) / 2 + (u - c.u0()) * pu;
    }

    private double y(Vista c, double v) {
        return Y_AREA + (v - c.v0()) * porNivel(c);
    }

    private int radio(Vista c) {
        return (int) Math.max(8, Math.min(26, Math.min(porColumna(c) * 0.42, porNivel(c) * 0.34)));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(480, Y_AREA + 260);
    }

    // --- Dibujo ---

    @Override
    protected void dibujar(Graphics2D g2) {
        long t = ahora();
        if (presentacionPendiente && isShowing()) {
            // La pantalla ya se ve: un momento con todo el árbol y luego se acerca
            presentacionPendiente = false;
            acercarEn = t + ESPERA_ANTES_DE_ACERCAR;
            reloj.start();
        }
        dibujarEncabezado(g2);
        dibujarEstado(g2);
        if (nodos.esVacio()) {
            return;
        }

        // Dónde va cada nodo en este cuadro (en unidades): de donde estaba hacia su lugar, con una curva suave
        double avance = suave(Math.max(0, Math.min(1, (t - inicioNodos) / (double) DURACION_NODOS)));
        for (int k = 0; k < nodos.longitud(); k++) {
            uAhora[k] = Double.isNaN(uAntes[k]) ? destinoU(k) : uAntes[k] + (destinoU(k) - uAntes[k]) * avance;
            vAhora[k] = Double.isNaN(vAntes[k]) ? destinoV(k) : vAntes[k] + (destinoV(k) - vAntes[k]) * avance;
        }
        Vista c = camaraActual(t);
        for (int k = 0; k < nodos.longitud(); k++) {
            xDibujado[k] = x(c, uAhora[k]);
            yDibujado[k] = y(c, vAhora[k]);
        }
        int r = radio(c);
        boolean grande = r >= 16;

        Shape recorte = g2.getClip();
        g2.clipRect(0, Y_AREA - 46, getWidth(), getHeight());

        // Las ramas
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(grande ? 2.2f : 1.6f));
        g2.setColor(Tema.TEXTO_SUAVE);
        for (int k = 0; k < nodos.longitud(); k++) {
            Nodo nodo = nodos.obtener(k);
            for (int hijo : new int[] {nodo.izq, nodo.der}) {
                if (hijo >= 0) {
                    g2.drawLine((int) xDibujado[k], (int) yDibujado[k], (int) xDibujado[hijo], (int) yDibujado[hijo]);
                }
            }
        }
        g2.setStroke(anterior);

        // Los nodos
        int vistos = camino == null ? 0 : (int) Math.min(camino.longitud(), (t - inicioCamino) / PASO_CAMINO + 1);
        Destino delVuelo = destinos.getDestino();
        Arreglo<Destino> zona = destinos.getZonaAveriada();
        for (int k = 0; k < nodos.longitud(); k++) {
            Nodo nodo = nodos.obtener(k);
            int cx = (int) Math.round(xDibujado[k]);
            int cy = (int) Math.round(yDibujado[k]);
            boolean desequilibrado = Math.abs(nodo.factor) > 1;
            int paso = camino == null ? -1 : posicionDato(camino, nodo.dato);
            boolean enCamino = paso >= 0 && paso < vistos;
            Color fondo = desequilibrado ? Tema.PELIGRO : enCamino ? Tema.ADVERTENCIA
                    : nodo.dato.equals(delVuelo) ? Tema.PRIMARIO : Tema.PANEL;
            boolean deLaRama = posicionDato(zona, nodo.dato) >= 0 && !destinos.indiceEquilibrado();
            String sprite = desequilibrado ? "indice/nodo_rojo" : enCamino ? "indice/nodo_camino"
                    : nodo.dato.equals(delVuelo) ? "indice/nodo_elegido" : "indice/nodo";
            boolean conSprite = Sprites.centrado(g2, sprite, cx, cy, 2 * r, 2 * r);
            if (!conSprite) {
                g2.setColor(fondo);
                g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            }
            if (!conSprite || deLaRama && !desequilibrado) {
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(desequilibrado ? Tema.PELIGRO : enCamino ? Tema.ADVERTENCIA
                        : deLaRama ? Tema.ADVERTENCIA : Tema.PRIMARIO);
                g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                g2.setStroke(anterior);
            }
            g2.setFont(r >= 18 ? Tema.NEGRITA : r >= 12 ? Tema.PEQUENA_NEGRITA : Tema.DIMINUTA);
            g2.setColor(fondo == Tema.PANEL ? Tema.TEXTO : Tema.TEXTO_SOBRE_COLOR);
            dibujarTextoCentrado(g2, nodo.dato.codigo(), cx, cy);

            // El factor de equilibrio, arriba a la derecha
            g2.setFont(grande ? Tema.PEQUENA_NEGRITA : Tema.DIMINUTA);
            g2.setColor(desequilibrado ? Tema.PELIGRO : Tema.TEXTO_SUAVE);
            g2.drawString(nodo.factor > 0 ? "+" + nodo.factor : String.valueOf(nodo.factor), cx + r - 2, cy - r + 4);

            // De cerca, el nombre de la ciudad debajo (el del elegido va arriba, en su caja)
            if (grande && !nodo.dato.equals(elegido)) {
                g2.setFont(Tema.PEQUENA);
                g2.setColor(Tema.TEXTO_SUAVE);
                dibujarTextoCentrado(g2, nodo.dato.ciudad(), cx, cy + r + 10);
            }

            if (destello != null && nodo.dato.equals(destello.dato()) && t - inicioDestello < DURACION_DESTELLO) {
                double fase = (t - inicioDestello) / (double) DURACION_DESTELLO;
                int rr = r + 4 + (int) Math.round(fase * 12);
                conAlfa(g2, 1 - fase, () -> {
                    g2.setStroke(new BasicStroke(3f));
                    g2.setColor(Tema.ADVERTENCIA);
                    g2.drawOval(cx - rr, cy - rr, 2 * rr, 2 * rr);
                });
                g2.setStroke(anterior);
            }
        }

        // El elegido: un aro, su nombre y los botones para rotarlo
        int k = elegido == null ? -1 : posicion(nodos, elegido);
        if (k >= 0) {
            int cx = (int) Math.round(xDibujado[k]);
            int cy = (int) Math.round(yDibujado[k]);
            g2.setStroke(new BasicStroke(3f));
            g2.setColor(Tema.ADVERTENCIA);
            g2.drawOval(cx - r - 4, cy - r - 4, 2 * r + 8, 2 * r + 8);
            g2.setStroke(anterior);
            g2.setFont(Tema.PEQUENA_NEGRITA);
            String nombre = elegido.ciudad();
            int ancho = g2.getFontMetrics().stringWidth(nombre) + 12;
            dibujarCaja(g2, cx - ancho / 2, cy - r - 30, ancho, 20, nombre, Tema.MENU_FONDO, Tema.PEQUENA_NEGRITA);
            if (botonesVisibles()) {
                Nodo nodo = nodos.obtener(k);
                dibujarBoton(g2, botonIzquierda(cx, cy, r), "← Izq.", nodo.der >= 0);
                dibujarBoton(g2, botonDerecha(cx, cy, r), "Der. →", nodo.izq >= 0);
            }
        }
        g2.setClip(recorte);
    }

    private boolean botonesVisibles() {
        return listoParaEditar() && puedeRotar.getAsBoolean();
    }

    private void dibujarEncabezado(Graphics2D g2) {
        ArbolAVL<Destino> indice = destinos.getIndice();
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Índice de destinos", MARGEN, 30);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(indice.tamano() + " destinos por nombre de ciudad · altura " + indice.altura() + " (lo mínimo con "
                + indice.tamano() + " es " + destinos.alturaMinima() + ") · una búsqueda revisa hasta " + indice.altura()
                + " nodos", MARGEN, 52);
        if (destello != null) {
            g2.drawString("Última rotación: " + destello.tipo() + " en " + destello.dato().ciudad(), MARGEN, 70);
        }
    }

    /** Una franja de color con el estado del índice y qué hacer. */
    private void dibujarEstado(Graphics2D g2) {
        ArbolAVL<Destino> indice = destinos.getIndice();
        int rojos = 0;
        for (int k = 0; k < nodos.longitud(); k++) {
            if (Math.abs(nodos.obtener(k).factor) > 1) {
                rojos++;
            }
        }
        String linea1;
        String linea2;
        Color color;

        if (rojos == 0 && indice.isAutomatico()) {
            color = Tema.EXITO;
            linea1 = "Equilibrado: en cada nodo, las alturas de sus dos lados difieren a lo más en 1.";
            linea2 = "El equilibrio automático está encendido: al insertar o borrar, el AVL rota solo.";
        } else if (rojos == 0) {
            color = Tema.ADVERTENCIA;
            linea1 = "Equilibrado, pero con el equilibrio automático apagado (insertar y borrar no rotan).";
            linea2 = "El equilibrio automático se enciende cuando termina el técnico.";
        } else {
            color = Tema.PELIGRO;
            String rama = destinos.getAveria() == null ? "" : "Una rama se cargó " + destinos.getAveria() + ": ";
            linea1 = rama + rojos + (rojos == 1 ? " nodo quedó desequilibrado" : " nodos quedaron desequilibrados")
                    + " (en rojo).";
            String propia = ayuda.get();
            if (acercarEn > 0 || presentacionPendiente || camaraMoviendose()) {
                linea2 = "Así se ve todo el índice. Ahora la cámara se acerca a la rama dañada...";
            } else if (!enfocado) {
                linea2 = "Pulsa «Acercar al problema» para ver la rama de cerca y rotarla.";
            } else {
                linea2 = propia != null ? propia
                        : "Empieza por el rojo más bajo y rótalo hacia el lado contrario al que pesa (a la izquierda te dice cómo).";
            }
        }
        int ancho = getWidth() - 2 * MARGEN;
        int y = 84;
        g2.setColor(color);
        g2.fillRoundRect(MARGEN, y, ancho, 44, 10, 10);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        g2.drawString(linea1, MARGEN + 12, y + 18);
        g2.setFont(Tema.PEQUENA);
        g2.drawString(linea2, MARGEN + 12, y + 35);
    }

    private void dibujarBoton(Graphics2D g2, Rectangle r, String texto, boolean activo) {
        Font fuente = Tema.PEQUENA_NEGRITA;
        dibujarCaja(g2, r.x, r.y, r.width, r.height, texto, activo ? Tema.MENU_FONDO : Tema.BORDE, fuente);
    }

    private Rectangle botonIzquierda(int cx, int cy, int r) {
        return new Rectangle(xBotones(cx), cy + r + 8, ANCHO_BOTON, ALTO_BOTON);
    }

    private Rectangle botonDerecha(int cx, int cy, int r) {
        return new Rectangle(xBotones(cx) + ANCHO_BOTON + 6, cy + r + 8, ANCHO_BOTON, ALTO_BOTON);
    }

    /** x del primer botón: centrados bajo el nodo, sin salirse del lienzo. */
    private int xBotones(int cx) {
        int ancho = 2 * ANCHO_BOTON + 6;
        return Math.max(4, Math.min(getWidth() - ancho - 4, cx - ancho / 2));
    }

    // --- Clics y tooltips ---

    private void clic(int x, int y) {
        int k = elegido == null ? -1 : posicion(nodos, elegido);
        int r = radio(camaraActual(ahora()));
        if (k >= 0 && k < xDibujado.length && botonesVisibles()) {
            int cx = (int) Math.round(xDibujado[k]);
            int cy = (int) Math.round(yDibujado[k]);
            if (botonIzquierda(cx, cy, r).contains(x, y)) {
                alRotar.accept(elegido, true);
                return;
            }
            if (botonDerecha(cx, cy, r).contains(x, y)) {
                alRotar.accept(elegido, false);
                return;
            }
        }
        int tocado = nodoEn(x, y);
        elegido = tocado < 0 ? null : nodos.obtener(tocado).dato;
        alElegir.accept(elegido);
        repaint();
    }

    private int nodoEn(int x, int y) {
        if (y < Y_AREA - 46) {
            return -1; // ahí van el título y el estado
        }
        int r = radio(camaraActual(ahora())) + 3;
        for (int k = 0; k < nodos.longitud() && k < xDibujado.length; k++) {
            if (Math.hypot(x - xDibujado[k], y - yDibujado[k]) <= r) {
                return k;
            }
        }
        return -1;
    }

    /** Al pasar el mouse por un nodo: la ciudad, su nivel y su factor. */
    @Override
    public String getToolTipText(MouseEvent e) {
        int k = nodoEn(e.getX(), e.getY());
        if (k < 0) {
            return null;
        }
        Nodo nodo = nodos.obtener(k);
        return nodo.dato + " · " + nodo.dato.pais() + " · nivel " + nodo.nivel + " · factor de equilibrio "
                + nodo.factor + (Math.abs(nodo.factor) > 1 ? " (desequilibrado)" : "");
    }

    // --- Ayudantes ---

    /** Arranca y termina despacio (de 0 a 1). */
    private static double suave(double u) {
        return 0.5 - 0.5 * Math.cos(Math.PI * u);
    }

    private static int posicion(Arreglo<Nodo> lista, Destino d) {
        if (d == null) {
            return -1;
        }
        for (int i = 0; i < lista.longitud(); i++) {
            if (lista.obtener(i).dato.equals(d)) {
                return i;
            }
        }
        return -1;
    }

    private static int posicionDato(Arreglo<Destino> lista, Destino d) {
        for (int i = 0; i < lista.longitud(); i++) {
            if (lista.obtener(i).equals(d)) {
                return i;
            }
        }
        return -1;
    }

    /** Dibuja con transparencia y deja el lápiz como estaba. */
    private static void conAlfa(Graphics2D g2, double alfa, Runnable dibujo) {
        Composite anterior = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, alfa))));
        dibujo.run();
        g2.setComposite(anterior);
    }
}
