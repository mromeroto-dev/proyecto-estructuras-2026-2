package estructuras.gui.paneles;

import estructuras.datos.ArbolSegmentos;
import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.Economia;
import estructuras.simulacion.ModuloPista;
import estructuras.simulacion.ModuloPista.Despegue;
import estructuras.simulacion.ModuloPista.Lluvia;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import javax.swing.Timer;

/**
 * Dibujo de la pista: arriba, una barra por franja de media hora con las
 * operaciones de las demás aerolíneas (en rojo las franjas llenas; a rayas, lo
 * que cancelaron por el pronóstico de lluvia), la capacidad de la pista y una
 * raya en cada hora; abajo, el árbol de segmentos
 * alineado con las barras: cada nodo es una caja tan ancha como su rango y
 * guarda el mayor cupo libre del rango. A la izquierda de cada fila del árbol
 * va cuánto tiempo cubre cada nodo de esa fila (16 h la raíz, media hora las hojas).
 *
 * Un clic en una barra pide esa hora de salida: el árbol busca la primera
 * franja con cupo desde ahí, y su camino de la raíz a esa hoja se ilumina.
 * Arrastrando sobre las barras se consulta un rango: se marcan los pocos
 * nodos que lo cubren completos (sin bajar a las hojas).
 *
 * @serial exclude
 */
public class LienzoPista extends PanelLienzo {

    private static final int MARGEN = 24;
    private static final int X_GRAFICA = 70;        // a la izquierda van los números del eje y el tiempo de cada fila del árbol
    private static final int Y_GRAFICA = 204;       // borde de arriba de la gráfica
    private static final int ALTO_GRAFICA = 150;    // con el árbol debajo; sin él, crece con la pantalla
    private static final int ALTO_GRAFICA_MAXIMO = 420;
    private static final int ALTO_CAJA = 18;        // de cada nodo del árbol
    private static final int SEPARACION_NIVELES = 4;
    private static final int PASO_CAMINO = 140;     // cada nivel del camino que se ilumina
    private static final int ANCHO_MINIMO = 560;

    private final ModuloPista pista;
    private final boolean conArbol;
    private final Timer reloj = new Timer(30, e -> avanzar());

    private int marcaDesde = -1;         // el rango marcado al arrastrar, o -1
    private int marcaHasta = -1;
    private int arrastreDesde = -1;
    private long inicioCamino;

    private IntConsumer alElegirFranja = f -> { };
    private BiConsumer<Integer, Integer> alConsultar = (i, j) -> { };

    /**
     * Crea el dibujo de la pista.
     *
     * @param pista    el módulo que se dibuja
     * @param conArbol true para dibujar el árbol de segmentos debajo de la gráfica y poder consultarle un
     *                 rango (la consola); false para ver solo la gráfica, más grande (el juego)
     */
    public LienzoPista(ModuloPista pista, boolean conArbol) {
        super("");
        this.pista = pista;
        this.conArbol = conArbol;
        setToolTipText("");
        pista.alCambiar(() -> {
            inicioCamino = ahora();
            reloj.start();
        });
        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                arrastreDesde = franjaEn(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int f = franjaEnX(e.getX());
                if (conArbol && arrastreDesde >= 0 && f != arrastreDesde) {
                    marcaDesde = Math.min(arrastreDesde, f);
                    marcaHasta = Math.max(arrastreDesde, f);
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                int f = franjaEnX(e.getX());
                if (arrastreDesde < 0) {
                    return;
                }
                if (f == arrastreDesde || !conArbol) {
                    alElegirFranja.accept(f);
                } else if (marcaDesde >= 0) {
                    alConsultar.accept(marcaDesde, marcaHasta);
                }
                arrastreDesde = -1;
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
    }

    // --- Lo que llaman PanelPista y EstacionPista ---

    /**
     * Dónde está la gráfica de las franjas, en coordenadas del lienzo: el tutorial la señala.
     *
     * @return su lugar
     */
    public Rectangle lugarDeLaGrafica() {
        return new Rectangle(X_GRAFICA - 30, Y_GRAFICA - 24, anchoGrafica() + 40, altoGrafica() + 60);
    }

    /**
     * Qué hacer al hacer clic en una franja y al arrastrar sobre un rango.
     *
     * @param alElegirFranja qué hacer con la franja
     * @param alConsultar    qué hacer con la primera y la última franja del rango
     */
    public void alHacerClic(IntConsumer alElegirFranja, BiConsumer<Integer, Integer> alConsultar) {
        this.alElegirFranja = alElegirFranja;
        this.alConsultar = alConsultar;
    }

    /** Marca un rango (para consultarlo o para hacer llover en él). */
    void marcar(int desde, int hasta) {
        marcaDesde = desde;
        marcaHasta = hasta;
        repaint();
    }

    /**
     * El rango marcado: {desde, hasta}, o null si no hay.
     *
     * @return la primera y la última franja, o null
     */
    public int[] getMarca() {
        return marcaDesde < 0 ? null : new int[] {marcaDesde, marcaHasta};
    }

    /** Quita el rango marcado. */
    public void quitarMarca() {
        marcaDesde = -1;
        marcaHasta = -1;
        repaint();
    }

    private void avanzar() {
        if (ahora() - inicioCamino > 8L * PASO_CAMINO) {
            reloj.stop();
        }
        repaint();
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    // --- Geometría ---

    private int anchoGrafica() {
        return Math.max(ANCHO_MINIMO, getWidth()) - X_GRAFICA - MARGEN;
    }

    /** x del borde izquierdo de la barra de una franja (FRANJAS: el borde derecho de la última). */
    private int xFranja(int f) {
        return X_GRAFICA + (int) Math.round(f * anchoGrafica() / (double) ModuloPista.FRANJAS);
    }

    /** El alto de la gráfica: fijo si va el árbol debajo; si no, lo que quepa. */
    private int altoGrafica() {
        return conArbol ? ALTO_GRAFICA
                : Math.max(ALTO_GRAFICA, Math.min(ALTO_GRAFICA_MAXIMO, getHeight() - Y_GRAFICA - 60));
    }

    private int yBase() {
        return Y_GRAFICA + altoGrafica();
    }

    private int yArbol() {
        return yBase() + 74;
    }

    private int franjaEnX(int x) {
        int f = (int) Math.floor((x - X_GRAFICA) * ModuloPista.FRANJAS / (double) anchoGrafica());
        return Math.max(0, Math.min(ModuloPista.FRANJAS - 1, f));
    }

    /** La franja de la barra (o de la columna de la gráfica) en (x, y), o -1 si no es sobre la gráfica. */
    private int franjaEn(int x, int y) {
        if (x < X_GRAFICA || x > X_GRAFICA + anchoGrafica() || y < Y_GRAFICA - 20 || y > yBase() + 40) {
            return -1;
        }
        return franjaEnX(x);
    }

    private static int nivelDe(int nodo) {
        return 31 - Integer.numberOfLeadingZeros(nodo);
    }

    @Override
    public Dimension getPreferredSize() {
        if (!conArbol) {
            return new Dimension(ANCHO_MINIMO, Y_GRAFICA + ALTO_GRAFICA + 60);
        }
        ArbolSegmentos arbol = pista.getCupos();
        return new Dimension(ANCHO_MINIMO, yArbol() + 26 + arbol.altura() * (ALTO_CAJA + SEPARACION_NIVELES) + 24);
    }

    // --- Dibujo ---

    @Override
    protected void dibujar(Graphics2D g2) {
        dibujarEncabezado(g2);
        dibujarResumen(g2);
        dibujarGrafica(g2);
        if (conArbol) {
            dibujarArbol(g2);
        }
    }

    private void dibujarEncabezado(Graphics2D g2) {
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Pista de El Dorado · ciclo " + pista.getJornada(), MARGEN, 30);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(ModuloPista.FRANJAS + " franjas de " + ModuloPista.MINUTOS_FRANJA + " min, de "
                + ModuloPista.HORA_APERTURA + ":00 a " + ModuloPista.HORA_CIERRE + ":00 · la pista aguanta "
                + ModuloPista.CAPACIDAD + " operaciones por franja (" + ModuloPista.CAPACIDAD_CON_LLUVIA
                + " con lluvia)", MARGEN, 52);

        // La leyenda de los colores de las barras
        int x = MARGEN;
        int y = 148;
        Object[][] leyenda = {{Tema.PRIMARIO, "con cupo"}, {Tema.ADVERTENCIA, "queda 1"}, {Tema.PELIGRO, "llena"},
            {Tema.TEXTO, "capacidad"}, {Tema.MAPA_AGUA, "pronóstico"}, {null, "cancelado"}};
        g2.setFont(Tema.PEQUENA);
        for (Object[] l : leyenda) {
            if (l[0] == null) {
                if (pista.getPronostico() == null) {
                    continue;
                }
                dibujarCancelado(g2, x, y - 9, 10, 10);
            } else {
                g2.setColor((Color) l[0]);
                g2.fillRect(x, y - 9, 10, 10);
            }
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString((String) l[1], x + 14, y);
            x += 14 + g2.getFontMetrics().stringWidth((String) l[1]) + 18;
        }
        g2.drawString("· clic: pedir esa hora" + (conArbol ? " · arrastrar: rango" : ""), x - 8, y);
    }

    /** La franja de color: a qué hora se pide salir, a qué hora se sale y cuánto se espera. */
    private void dibujarResumen(Graphics2D g2) {
        int pedida = pista.getPedida();
        int salida = pista.franjaDeSalida();
        int retraso = (salida - pedida) * ModuloPista.MINUTOS_FRANJA;
        Despegue d = pista.getDespegue();
        String linea1;
        Color color;
        String salidaTexto = salida >= ModuloPista.FRANJAS ? "después del cierre" : "a las " + ModuloPista.hora(salida);
        if (d != null) {
            color = d.retraso() == 0 ? Tema.EXITO : Tema.ADVERTENCIA;
            linea1 = "El vuelo despegó " + salidaTexto + (d.retraso() == 0 ? ", a tiempo" : ", con " + d.retraso()
                    + " min de retraso") + (d.llovio() ? ". Llovió: la pista aguantó la mitad." : ".");
        } else if (retraso == 0) {
            color = Tema.EXITO;
            linea1 = "Pides las " + ModuloPista.hora(pedida) + ": esa franja tiene cupo, sales a tiempo.";
        } else {
            color = Tema.ADVERTENCIA;
            linea1 = "Pides las " + ModuloPista.hora(pedida) + ", pero la franja está llena: el primer cupo es "
                    + salidaTexto + " (" + retraso + " min de espera"
                    + (retraso >= Economia.RETRASO_CON_COMPENSACION ? ", con compensación a los pasajeros)." : ").");
        }
        Lluvia lluvia = pista.getPronostico();
        String linea2 = enPalabras(pista.factorDemanda()) + (pista.efectoDeLaLluvia(pedida) > 0
                ? ": un " + Math.round(100 * pista.efectoDeLaLluvia(pedida)) + " % es gente de vuelos cancelados." : ".");
        String linea3;
        if (lluvia == null) {
            linea3 = "Sin riesgo de lluvia.";
        } else {
            linea3 = "Pronóstico: " + lluvia.probabilidad() + " % de lluvia de " + ModuloPista.hora(lluvia.desde()) + " a "
                    + ModuloPista.hora(lluvia.hasta() + 1) + (d != null ? "." : ". Si llueve, " + siLlueve(pista) + ".");
        }
        int ancho = Math.max(ANCHO_MINIMO, getWidth()) - 2 * MARGEN;
        int y = 66;
        g2.setColor(color);
        g2.fillRoundRect(MARGEN, y, ancho, 62, 10, 10);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        g2.drawString(linea1, MARGEN + 12, y + 18);
        g2.setFont(Tema.PEQUENA);
        g2.drawString(linea2, MARGEN + 12, y + 35);
        g2.drawString(linea3, MARGEN + 12, y + 52);
    }

    /**
     * Qué pasaría con la salida si llueve lo que dice el pronóstico.
     *
     * @param pista la pista
     * @return por ejemplo "saldrías a las 20:00 (90 min de espera)"
     */
    public static String siLlueve(ModuloPista pista) {
        int salida = pista.franjaDeSalidaSiLlueve();
        int espera = (salida - pista.getPedida()) * ModuloPista.MINUTOS_FRANJA;
        return espera == 0 ? "igual sales a tiempo" : "saldrías " + (salida >= ModuloPista.FRANJAS ? "después del cierre"
                : "a las " + ModuloPista.hora(salida)) + " (" + espera + " min de espera)";
    }

    private void dibujarGrafica(Graphics2D g2) {
        int base = yBase();
        double porOperacion = altoGrafica() / (double) ModuloPista.CAPACIDAD;

        // La lluvia del pronóstico (o la que cayó), detrás de las barras
        Lluvia lluvia = pista.getPronostico();
        if (lluvia != null) {
            int x1 = xFranja(lluvia.desde());
            int x2 = xFranja(lluvia.hasta() + 1);
            if (!Sprites.mosaico(g2, "pista/lluvia", x1, Y_GRAFICA - 16, x2 - x1, altoGrafica() + 16)) {
                g2.setColor(Tema.MAPA_AGUA);
                g2.fillRect(x1, Y_GRAFICA - 16, x2 - x1, altoGrafica() + 16);
            }
            g2.setFont(Tema.DIMINUTA);
            g2.setColor(Tema.PRIMARIO);
            g2.drawString(pista.isLloviendo() ? "llovió" : pista.getDespegue() != null ? "no llovió"
                    : "lluvia " + lluvia.probabilidad() + " %", x1 + 3, Y_GRAFICA - 5);
        }

        // El rango marcado
        if (marcaDesde >= 0) {
            g2.setColor(Tema.CUADRICULA);
            g2.fillRect(xFranja(marcaDesde), Y_GRAFICA - 16, xFranja(marcaHasta + 1) - xFranja(marcaDesde),
                    altoGrafica() + 16);
        }

        // Las líneas de 0 a CAPACIDAD operaciones
        g2.setFont(Tema.DIMINUTA);
        FontMetrics fm = g2.getFontMetrics();
        for (int k = 0; k <= ModuloPista.CAPACIDAD; k += 2) {
            int y = base - (int) Math.round(k * porOperacion);
            g2.setColor(Tema.BORDE);
            g2.drawLine(X_GRAFICA, y, X_GRAFICA + anchoGrafica(), y);
            g2.setColor(Tema.TEXTO_SUAVE);
            String n = String.valueOf(k);
            g2.drawString(n, X_GRAFICA - 8 - fm.stringWidth(n), y + 4);
        }

        // Una barra por franja: roja si está llena, naranja si le queda un cupo
        for (int f = 0; f < ModuloPista.FRANJAS; f++) {
            int x = xFranja(f) + 1;
            int ancho = Math.max(1, xFranja(f + 1) - xFranja(f) - 2);
            int alto = (int) Math.round(pista.operaciones(f) * porOperacion);
            int libres = pista.libres(f);
            String barra = libres == 0 ? "pista/barra_llena" : libres == 1 ? "pista/barra_casi_llena" : "pista/barra";
            if (alto > 0 && !Sprites.marco(g2, barra, x, base - alto, ancho, alto)) {
                g2.setColor(libres == 0 ? Tema.PELIGRO : libres == 1 ? Tema.ADVERTENCIA : Tema.PRIMARIO);
                g2.fillRect(x, base - alto, ancho, alto);
            }
            int altoCancelados = (int) Math.round(pista.cancelados(f) * porOperacion);
            if (altoCancelados > 0) {
                dibujarCancelado(g2, x, base - alto - altoCancelados, ancho, altoCancelados);
            }
        }

        // La capacidad: una raya por franja (más abajo donde llueve)
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Tema.TEXTO);
        for (int f = 0; f < ModuloPista.FRANJAS; f++) {
            int y = base - (int) Math.round(pista.capacidad(f) * porOperacion);
            g2.drawLine(xFranja(f), y, xFranja(f + 1), y);
        }
        g2.setStroke(anterior);

        // El eje: una raya en cada hora (de arriba de la gráfica hasta la demanda), la hora y su demanda
        g2.setColor(Tema.TEXTO);
        g2.drawLine(X_GRAFICA, base, X_GRAFICA + anchoGrafica(), base);
        for (int h = ModuloPista.HORA_APERTURA; h <= ModuloPista.HORA_CIERRE; h++) {
            int f = ModuloPista.franjaDe(h, 0);
            int x = xFranja(f);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawLine(x, Y_GRAFICA - 8, x, base + 36);
            if (h == ModuloPista.HORA_CIERRE) {
                break; // la última raya cierra el día
            }
            int centro = (xFranja(f) + xFranja(f + 60 / ModuloPista.MINUTOS_FRANJA)) / 2;
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO);
            dibujarTextoCentrado(g2, h + ":00", centro, base + 14);
            // Lo que se vende en la media hora mejor de las dos (con el pronóstico pueden ser distintas)
            double factor = Math.max(pista.factorDe(f), pista.factorDe(f + 1));
            g2.setFont(Tema.DIMINUTA);
            g2.setColor(factor > 1.0001 ? Tema.EXITO : factor < 0.9999 ? Tema.PELIGRO : Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, porcentaje(factor), centro, base + 29);
        }
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("demanda", 4, base + 33);

        // La hora pedida y la de salida
        int pedida = pista.getPedida();
        int salida = pista.franjaDeSalida();
        dibujarMarcador(g2, pedida, Tema.ADVERTENCIA, "pides " + ModuloPista.hora(pedida), true);
        if (salida != pedida) {
            dibujarMarcador(g2, Math.min(salida, ModuloPista.FRANJAS - 1), Tema.EXITO,
                    "sales " + (salida >= ModuloPista.FRANJAS ? "al cierre" : ModuloPista.hora(salida)), false);
            int y = Y_GRAFICA - 24;
            int x1 = (xFranja(pedida) + xFranja(pedida + 1)) / 2;
            int x2 = (xFranja(Math.min(salida, ModuloPista.FRANJAS - 1)) + xFranja(Math.min(salida + 1, ModuloPista.FRANJAS))) / 2;
            dibujarFlecha(g2, x1, y, x2, y, Tema.EXITO);
        }
    }

    /** El hueco de los vuelos que se cancelaron por el pronóstico: solo el borde, a rayas. */
    private void dibujarCancelado(Graphics2D g2, int x, int y, int ancho, int alto) {
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {3f, 3f}, 0f));
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawRect(x, y, ancho - 1, alto - 1);
        g2.setStroke(anterior);
    }

    /** Una raya vertical sobre una franja, con su texto arriba (a la izquierda o a la derecha de la raya). */
    private void dibujarMarcador(Graphics2D g2, int f, Color color, String texto, boolean aLaIzquierda) {
        int x = (xFranja(f) + xFranja(f + 1)) / 2;
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(color);
        g2.drawLine(x, Y_GRAFICA - 30, x, yBase());
        g2.setStroke(anterior);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        int ancho = g2.getFontMetrics().stringWidth(texto);
        g2.drawString(texto, aLaIzquierda ? x - ancho - 4 : x + 4, Y_GRAFICA - 32);
    }

    /**
     * El árbol alineado con las barras: cada nodo, una caja del ancho de su
     * rango, un nivel por fila; a la izquierda de cada fila, cuánto tiempo cubre
     * cada nodo de ella.
     */
    private void dibujarArbol(Graphics2D g2) {
        ArbolSegmentos arbol = pista.getCupos();
        int y0 = yArbol();
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Árbol de los cupos libres: cada nodo guarda el mayor cupo de su rango (0 = todo lleno)",
                MARGEN, y0 - 10);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        for (int nivel = 0; nivel < arbol.altura(); nivel++) {
            int k = 1 << nivel; // el primero de la fila: todos los de la fila cubren lo mismo
            String tiempo = duracion((arbol.hastaDe(k) - arbol.desdeDe(k) + 1) * ModuloPista.MINUTOS_FRANJA);
            int y = y0 + nivel * (ALTO_CAJA + SEPARACION_NIVELES) + ALTO_CAJA / 2;
            g2.drawString(tiempo, X_GRAFICA - 8 - g2.getFontMetrics().stringWidth(tiempo), y + 4);
        }

        // Lo que se ilumina: los nodos que cubren el rango marcado, o el camino hasta la franja de salida
        Arreglo<Integer> cubren = marcaDesde >= 0 ? arbol.nodosDeConsulta(marcaDesde, marcaHasta) : null;
        int salida = pista.franjaDeSalida();
        Arreglo<Integer> camino = cubren == null && salida < ModuloPista.FRANJAS ? arbol.caminoDe(salida) : null;
        int vistos = camino == null ? 0 : (int) Math.min(camino.longitud(), (ahora() - inicioCamino) / PASO_CAMINO + 1);
        dibujarNodo(g2, arbol, arbol.raiz(), y0, cubren, camino, vistos);
    }

    private void dibujarNodo(Graphics2D g2, ArbolSegmentos arbol, int k, int y0, Arreglo<Integer> cubren,
            Arreglo<Integer> camino, int vistos) {
        int x1 = xFranja(arbol.desdeDe(k));
        int x2 = xFranja(arbol.hastaDe(k) + 1);
        int y = y0 + nivelDe(k) * (ALTO_CAJA + SEPARACION_NIVELES);
        int pos = camino == null ? -1 : posicion(camino, k);
        boolean cubre = cubren != null && posicion(cubren, k) >= 0;
        boolean enCamino = pos >= 0 && pos < vistos;
        int valor = arbol.valorDe(k);
        boolean vacio = valor == 0;
        Color fondo = cubre ? Tema.PRIMARIO : enCamino ? Tema.EXITO : vacio ? Tema.PELIGRO : Tema.PANEL;
        String celda = fondo == Tema.PANEL ? "pista/celda" : Sprites.cajaDe(fondo);
        if (celda == null || !Sprites.marco(g2, celda, x1 + 1, y, x2 - x1 - 2, ALTO_CAJA)) {
            g2.setColor(fondo);
            g2.fillRoundRect(x1 + 1, y, x2 - x1 - 2, ALTO_CAJA, 6, 6);
            g2.setColor(cubre ? Tema.PRIMARIO_PRESIONADO : enCamino ? Tema.EXITO : Tema.BORDE);
            g2.drawRoundRect(x1 + 1, y, x2 - x1 - 2, ALTO_CAJA, 6, 6);
        }
        String texto = String.valueOf(valor);
        g2.setFont(Tema.DIMINUTA);
        if (g2.getFontMetrics().stringWidth(texto) + 2 <= x2 - x1) {
            g2.setColor(fondo == Tema.PANEL ? Tema.TEXTO : Tema.TEXTO_SOBRE_COLOR);
            dibujarTextoCentrado(g2, texto, (x1 + x2) / 2, y + ALTO_CAJA / 2);
        }
        if (!arbol.esHoja(k)) {
            dibujarNodo(g2, arbol, 2 * k, y0, cubren, camino, vistos);
            dibujarNodo(g2, arbol, 2 * k + 1, y0, cubren, camino, vistos);
        }
    }

    // --- Tooltips ---

    /** Sobre una barra: la hora, sus operaciones y su demanda; sobre un nodo del árbol: su rango y su valor. */
    @Override
    public String getToolTipText(MouseEvent e) {
        int f = franjaEn(e.getX(), e.getY());
        if (f >= 0) {
            return ModuloPista.hora(f) + " a " + ModuloPista.hora(f + 1) + " · " + pista.operaciones(f) + " de "
                    + pista.capacidad(f) + " operaciones" + (pista.libres(f) == 0 ? " (llena)" : "")
                    + (pista.cancelados(f) == 0 ? "" : " · " + pista.cancelados(f) + (pista.cancelados(f) == 1
                            ? " cancelado" : " cancelados") + " por el pronóstico") + " · demanda " + porcentaje(pista.factorDe(f));
        }
        ArbolSegmentos arbol = pista.getCupos();
        int nivel = (e.getY() - yArbol()) / (ALTO_CAJA + SEPARACION_NIVELES);
        if (e.getY() < yArbol() || nivel >= arbol.altura()) {
            return null;
        }
        int g = franjaEnX(e.getX());
        // Se baja desde la raíz hacia la franja g hasta el nivel de la fila
        int k = arbol.raiz();
        for (int n = 0; n < nivel && !arbol.esHoja(k); n++) {
            k = g <= arbol.hastaDe(2 * k) ? 2 * k : 2 * k + 1;
        }
        if (nivelDe(k) != nivel) {
            return null;
        }
        return "Nodo " + k + " (hijos " + 2 * k + " y " + (2 * k + 1) + " en el arreglo) · franjas de "
                + ModuloPista.hora(arbol.desdeDe(k)) + " a " + ModuloPista.hora(arbol.hastaDe(k) + 1) + " · "
                + "mayor cupo libre: " + arbol.valorDe(k);
    }

    /** Unos minutos escritos para la fila del árbol: "16 h", "1 h", "30 min". */
    private static String duracion(int minutos) {
        if (minutos < 60) {
            return minutos + " min";
        }
        return minutos % 60 == 0 ? minutos / 60 + " h" : minutos / 60 + " h " + minutos % 60;
    }

    // --- Ayudantes ---

    /** Un factor de demanda en una frase: "A esa hora se venden un 15 % más de tiquetes". */
    static String enPalabras(double factor) {
        long p = Math.round((factor - 1) * 100);
        return p == 0 ? "A esa hora se venden los tiquetes de siempre"
                : "A esa hora se venden un " + Math.abs(p) + " % " + (p > 0 ? "más" : "menos") + " de tiquetes";
    }

    /**
     * Un factor de demanda como porcentaje: "+15 %", "−10 %" o "±0 %".
     *
     * @param factor el factor (1 = lo normal)
     * @return el porcentaje, con su signo
     */
    public static String porcentaje(double factor) {
        long p = Math.round((factor - 1) * 100);
        return p == 0 ? "±0 %" : (p > 0 ? "+" : "−") + Math.abs(p) + " %";
    }

    private static int posicion(Arreglo<Integer> lista, int k) {
        for (int i = 0; i < lista.longitud(); i++) {
            if (lista.obtener(i) == k) {
                return i;
            }
        }
        return -1;
    }
}
