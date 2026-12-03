package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.datos.Grafo;
import estructuras.datos.Grafo.Arista;
import estructuras.datos.Grafo.Caminos;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Flota;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloRutas;
import estructuras.simulacion.ModuloRutas.Cierre;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import javax.swing.Timer;

/**
 * Dibujo del grafo de rutas sobre el mapa: cada aeropuerto es un vértice y
 * cada ruta directa una arista, dibujada como el camino más corto sobre la
 * Tierra (un arco de círculo máximo, que en el mapa plano se ve curvo).
 *
 * - Bogotá, el origen, va en azul; el destino del vuelo, en naranja, y los
 *   aeropuertos a los que no hay cómo llegar, en gris.
 * - Las rutas cerradas van en rojo, punteadas y con una ×.
 * - La ruta del vuelo va gruesa, en naranja, con las horas de cada tramo.
 *
 * Al elegir un destino se anima Dijkstra: los aeropuertos van quedando
 * listos de a uno, del más cercano en horas al más lejano, cada uno con la
 * arista por la que se llegó a él (el árbol de caminos más cortos), y al
 * final se marca la ruta. A la derecha va la tabla de Dijkstra en ese mismo
 * orden: las horas desde Bogotá y de dónde se llega.
 *
 * Con la rueda del mouse se acerca y se aleja, y arrastrando se mueve el mapa.
 *
 * @serial exclude
 */
public class LienzoRutas extends PanelLienzo {

    private static final int MARGEN = 20;
    private static final int ANCHO_TABLA = 230;
    private static final int Y_MAPA = 64;
    private static final int ALTO_DATOS = 104;
    private static final int ALTO_FILA = 16;
    private static final int ALTO_MAPA_MINIMO = 300;
    private static final double ASPECTO_MAXIMO = 2.2;
    private static final double ZOOM_MAXIMO = 10;
    private static final int RADIO = 5;
    private static final int RADIO_ORIGEN = 8;
    private static final int PASO_DIJKSTRA = 110;   // ms entre un vértice listo y el siguiente
    private static final int DURACION_RUTA = 900;   // ms en que se dibuja la ruta al final
    private static final int PUNTOS_ARCO = 24;

    private final ModuloRutas rutas;
    private Flota flota = new Flota();
    private final Timer reloj = new Timer(30, e -> avanzar());

    // La vista: centro y zoom (1 = todo el mapa de rutas)
    private double centroLon = Double.NaN;
    private double centroLat;
    private double zoom = 1;
    private Point2D.Double arrastre;    // dónde se apretó el mouse, mientras se arrastra
    private boolean arrastro;           // si el último apretón movió el mapa (entonces no es un clic)

    // La animación de Dijkstra (foto de los caminos cuando empezó)
    private Caminos<Destino> foto;
    private long inicioAnimacion;

    private Consumer<Destino> alElegir = d -> { };
    private Consumer<Arista<Destino>> alTocarRuta = a -> { };

    /**
     * Cambia los aviones que se muestran debajo del mapa (los que hacen la ruta).
     *
     * @param flota los aviones disponibles
     */
    public void setFlota(Flota flota) {
        this.flota = flota;
    }

    /**
     * Crea el dibujo de las rutas.
     *
     * @param rutas el módulo que se dibuja
     */
    public LienzoRutas(ModuloRutas rutas) {
        super("");
        this.rutas = rutas;
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                arrastre = new Point2D.Double(e.getX(), e.getY());
                arrastro = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (arrastre == null || !dentroDelMapa(arrastre.x, arrastre.y)) {
                    return;
                }
                double dx = e.getX() - arrastre.x;
                double dy = e.getY() - arrastre.y;
                if (!arrastro && Math.hypot(dx, dy) < 4) {
                    return; // un temblor de la mano no es arrastrar
                }
                arrastro = true;
                centroLon -= dx * escala();
                centroLat += dy * escala();
                limitarCentro();
                arrastre = new Point2D.Double(e.getX(), e.getY());
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                arrastre = null;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (!arrastro) {
                    clic(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (dentroDelMapa(e.getX(), e.getY())) {
                    acercar(e.getX(), e.getY(), Math.pow(1.18, -e.getPreciseWheelRotation()));
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    // --- Lo que llaman PanelRutas y EstacionRutas ---

    /**
     * Dónde está el mapa, en coordenadas del lienzo: el tutorial lo señala.
     *
     * @return su lugar
     */
    public Rectangle lugarDelMapa() {
        return new Rectangle(xMapa(), Y_MAPA, anchoMapa(), altoMapa());
    }

    /**
     * Dónde está la tabla de Dijkstra, en coordenadas del lienzo: el tutorial la señala.
     *
     * @return su lugar
     */
    public Rectangle lugarDeLaTabla() {
        return new Rectangle(xTabla(), Y_MAPA, ANCHO_TABLA, altoMapa());
    }

    /**
     * Qué hacer cuando el usuario hace clic en un aeropuerto o en una ruta.
     *
     * @param alElegir    qué hacer con el aeropuerto
     * @param alTocarRuta qué hacer con la ruta
     */
    public void alHacerClic(Consumer<Destino> alElegir, Consumer<Arista<Destino>> alTocarRuta) {
        this.alElegir = alElegir;
        this.alTocarRuta = alTocarRuta;
    }

    /** Anima Dijkstra desde Bogotá con el grafo como está ahora, y al final marca la ruta del vuelo. */
    public void animarDijkstra() {
        foto = rutas.caminos();
        inicioAnimacion = System.currentTimeMillis();
        reloj.start();
        repaint();
    }

    /** Vuelve a ver todo el mapa de rutas. */
    public void verTodo() {
        zoom = 1;
        centroLon = Double.NaN;
        repaint();
    }

    /**
     * Se acerca a un aeropuerto (sin pasar del zoom que ya había, si era más).
     *
     * @param d el aeropuerto
     */
    public void mostrar(Destino d) {
        zoom = Math.max(zoom, 3);
        centroLon = d.longitud();
        centroLat = d.latitud();
        limitarCentro();
        repaint();
    }

    // --- Animación ---

    private void avanzar() {
        if (!animando()) {
            reloj.stop();
            foto = null;
        }
        repaint();
    }

    private boolean animando() {
        return foto != null && System.currentTimeMillis() - inicioAnimacion < duracionAnimacion();
    }

    private long duracionAnimacion() {
        return foto == null ? 0 : (long) foto.orden().longitud() * PASO_DIJKSTRA + DURACION_RUTA;
    }

    /** Cuántos vértices de la foto ya quedaron listos en la animación (todos si no se anima). */
    private int listos() {
        if (!animando()) {
            return Integer.MAX_VALUE;
        }
        return (int) Math.min(foto.orden().longitud(), (System.currentTimeMillis() - inicioAnimacion) / PASO_DIJKSTRA + 1);
    }

    /** Qué parte de la ruta ya se dibujó: 0 mientras Dijkstra no termina, 1 al final o sin animación. */
    private double avanceRuta() {
        if (!animando()) {
            return 1;
        }
        long t = System.currentTimeMillis() - inicioAnimacion - (long) foto.orden().longitud() * PASO_DIJKSTRA;
        return Math.max(0, Math.min(1, t / (double) DURACION_RUTA));
    }

    // --- Geometría ---

    private int anchoDisponible() {
        return Math.max(200, getWidth() - ANCHO_TABLA - 3 * MARGEN);
    }

    private int altoDisponible() {
        return Math.max(ALTO_MAPA_MINIMO, getHeight() - Y_MAPA - ALTO_DATOS - 2 * MARGEN);
    }

    private int anchoMapa() {
        return (int) Math.min(anchoDisponible(), Math.round(altoDisponible() * ASPECTO_MAXIMO));
    }

    /** En una ventana angosta, el mapa no es más alto que ancho (si no, se vería más allá de los polos). */
    private int altoMapa() {
        return Math.min(altoDisponible(), anchoMapa());
    }

    private int xMapa() {
        return MARGEN + (anchoDisponible() - anchoMapa()) / 2;
    }

    private int xTabla() {
        return xMapa() + anchoMapa() + MARGEN;
    }

    private boolean dentroDelMapa(double x, double y) {
        return x >= xMapa() && x <= xMapa() + anchoMapa() && y >= Y_MAPA && y <= Y_MAPA + altoMapa();
    }

    /** Los límites de los aeropuertos, con un margen: {oeste, este, sur, norte}. */
    private double[] limites() {
        Arreglo<Destino> todos = rutas.getGrafo().vertices();
        double oeste = 180;
        double este = -180;
        double sur = 90;
        double norte = -90;
        for (int k = 0; k < todos.longitud(); k++) {
            Destino d = todos.obtener(k);
            oeste = Math.min(oeste, d.longitud());
            este = Math.max(este, d.longitud());
            sur = Math.min(sur, d.latitud());
            norte = Math.max(norte, d.latitud());
        }
        return new double[] {oeste - 7, este + 7, sur - 6, norte + 6};
    }

    /** Grados por píxel: con zoom 1 cabe todo; con más zoom, menos grados en cada píxel. */
    private double escala() {
        double[] l = limites();
        double todo = Math.max((l[1] - l[0]) / anchoMapa(), (l[3] - l[2]) / altoMapa());
        return todo / zoom;
    }

    private void limitarCentro() {
        double[] l = limites();
        if (Double.isNaN(centroLon) || zoom <= 1.0001) {
            centroLon = (l[0] + l[1]) / 2;
            centroLat = (l[2] + l[3]) / 2;
            return;
        }
        centroLon = Math.max(l[0], Math.min(l[1], centroLon));
        centroLat = Math.max(l[2], Math.min(l[3], centroLat));
    }

    private void acercar(int x, int y, double factor) {
        limitarCentro();
        double lon = centroLon + (x - xMapa() - anchoMapa() / 2.0) * escala();
        double lat = centroLat - (y - Y_MAPA - altoMapa() / 2.0) * escala();
        zoom = Math.max(1, Math.min(ZOOM_MAXIMO, zoom * factor));
        // Que el punto bajo el mouse se quede bajo el mouse
        centroLon = lon - (x - xMapa() - anchoMapa() / 2.0) * escala();
        centroLat = lat + (y - Y_MAPA - altoMapa() / 2.0) * escala();
        limitarCentro();
        repaint();
    }

    private Point2D.Double punto(double lon, double lat) {
        double e = escala();
        return new Point2D.Double(xMapa() + anchoMapa() / 2.0 + (lon - centroLon) / e,
                Y_MAPA + altoMapa() / 2.0 - (lat - centroLat) / e);
    }

    private Point2D.Double punto(Destino d) {
        return punto(d.longitud(), d.latitud());
    }

    /**
     * El camino más corto sobre la Tierra entre dos aeropuertos (el arco de
     * círculo máximo), en puntos del mapa: se pasa cada punta a un vector en
     * 3D, se interpola sobre la esfera y se vuelve a latitud y longitud.
     */
    private Point2D.Double[] arco(Destino a, Destino b) {
        double[] p = vector(a);
        double[] q = vector(b);
        double angulo = Math.acos(Math.max(-1, Math.min(1, p[0] * q[0] + p[1] * q[1] + p[2] * q[2])));
        Point2D.Double[] puntos = new Point2D.Double[PUNTOS_ARCO + 1];
        for (int i = 0; i <= PUNTOS_ARCO; i++) {
            double t = i / (double) PUNTOS_ARCO;
            double wa = angulo < 1e-6 ? 1 - t : Math.sin((1 - t) * angulo) / Math.sin(angulo);
            double wb = angulo < 1e-6 ? t : Math.sin(t * angulo) / Math.sin(angulo);
            double x = wa * p[0] + wb * q[0];
            double y = wa * p[1] + wb * q[1];
            double z = wa * p[2] + wb * q[2];
            double lat = Math.toDegrees(Math.atan2(z, Math.hypot(x, y)));
            double lon = Math.toDegrees(Math.atan2(y, x));
            puntos[i] = punto(lon, lat);
        }
        return puntos;
    }

    private static double[] vector(Destino d) {
        double la = Math.toRadians(d.latitud());
        double lo = Math.toRadians(d.longitud());
        return new double[] {Math.cos(la) * Math.cos(lo), Math.cos(la) * Math.sin(lo), Math.sin(la)};
    }

    private static Path2D linea(Point2D.Double[] puntos, double hasta) {
        Path2D camino = new Path2D.Double();
        int ultimo = (int) Math.ceil(hasta * (puntos.length - 1));
        camino.moveTo(puntos[0].x, puntos[0].y);
        for (int i = 1; i <= ultimo && i < puntos.length; i++) {
            double f = Math.min(1, hasta * (puntos.length - 1) - (i - 1));
            camino.lineTo(puntos[i - 1].x + (puntos[i].x - puntos[i - 1].x) * f,
                    puntos[i - 1].y + (puntos[i].y - puntos[i - 1].y) * f);
        }
        return camino;
    }

    // --- Dibujo ---

    @Override
    public Dimension getPreferredSize() {
        int tabla = 74 + rutas.getGrafo().cantidadVertices() * ALTO_FILA;
        return new Dimension(520, Y_MAPA + Math.max(ALTO_MAPA_MINIMO + MARGEN + ALTO_DATOS, tabla) + MARGEN);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        limitarCentro();
        Grafo<Destino> grafo = rutas.getGrafo();
        Destino destino = rutas.getDestinos().getDestino();
        Ruta ruta = rutas.getRuta();
        Caminos<Destino> caminos = foto != null ? foto : rutas.caminos();
        Arreglo<Destino> orden = caminos.orden();
        int listos = Math.min(orden.longitud(), listos());

        dibujarEncabezado(g2, grafo);

        RoundRectangle2D marco = new RoundRectangle2D.Double(xMapa(), Y_MAPA, anchoMapa(), altoMapa(), 14, 14);
        Shape recorte = g2.getClip();
        g2.setColor(Tema.MAPA_AGUA);
        g2.fill(marco);
        g2.clip(marco);
        dibujarFondo(g2);

        // Las aristas: abiertas en gris, cerradas en rojo punteado
        Arreglo<Arista<Destino>> aristas = grafo.aristas();
        Stroke antes = g2.getStroke();
        for (int k = 0; k < aristas.longitud(); k++) {
            Arista<Destino> a = aristas.obtener(k);
            Path2D l = linea(arco(a.getA(), a.getB()), 1);
            if (a.isCerrada()) {
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[] {5, 4}, 0));
                g2.setColor(Tema.PELIGRO);
                g2.draw(l);
            } else {
                // Primero un halo claro y encima la línea oscura: así se ve sobre la tierra y sobre el mar
                conAlfa(g2, 0.35, () -> {
                    g2.setStroke(new BasicStroke(3f));
                    g2.setColor(Tema.PANEL);
                    g2.draw(l);
                });
                conAlfa(g2, 0.6, () -> {
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.setColor(Tema.TEXTO);
                    g2.draw(l);
                });
            }
        }
        // Mientras se anima: el árbol de caminos más cortos de los que ya están listos
        if (animando()) {
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int k = 1; k < listos; k++) {
                Destino v = orden.obtener(k);
                Destino previo = caminos.previo(v);
                if (previo != null) {
                    Path2D l = linea(arco(previo, v), 1);
                    conAlfa(g2, 0.8, () -> {
                        g2.setColor(Tema.PRIMARIO);
                        g2.draw(l);
                    });
                }
            }
        }
        // La ruta del vuelo, gruesa, con las horas de cada tramo
        if (ruta != null && (!animando() || avanceRuta() > 0)) {
            g2.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double avance = avanceRuta() * ruta.tramos();
            for (int i = 0; i < ruta.tramos() && i < avance; i++) {
                g2.setColor(Tema.ACENTO);
                g2.draw(linea(arco(ruta.parada(i), ruta.parada(i + 1)), Math.min(1, avance - i)));
            }
        }
        g2.setStroke(antes);
        // Las × de las cerradas, encima de las líneas
        for (int k = 0; k < aristas.longitud(); k++) {
            Arista<Destino> a = aristas.obtener(k);
            if (a.isCerrada()) {
                Point2D.Double m = arco(a.getA(), a.getB())[PUNTOS_ARCO / 2];
                g2.setColor(Tema.PANEL);
                g2.fillOval((int) m.x - 6, (int) m.y - 6, 12, 12);
                g2.setColor(Tema.PELIGRO);
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine((int) m.x - 3, (int) m.y - 3, (int) m.x + 3, (int) m.y + 3);
                g2.drawLine((int) m.x - 3, (int) m.y + 3, (int) m.x + 3, (int) m.y - 3);
                g2.setStroke(antes);
            }
        }
        if (ruta != null && avanceRuta() >= 1) {
            g2.setFont(Tema.DIMINUTA);
            for (int i = 0; i < ruta.tramos(); i++) {
                if (punto(ruta.parada(i)).distance(punto(ruta.parada(i + 1))) < 60) {
                    continue; // un tramo tan corto en pantalla no tiene dónde poner sus horas (están en la tabla)
                }
                Point2D.Double m = arco(ruta.parada(i), ruta.parada(i + 1))[PUNTOS_ARCO / 2];
                String horas = Dinero.decimal(ruta.horasTramo(i)) + " h";
                int ancho = g2.getFontMetrics().stringWidth(horas) + 8;
                g2.setColor(Tema.ACENTO);
                g2.fillRoundRect((int) m.x - ancho / 2, (int) m.y - 8, ancho, 16, 8, 8);
                g2.setColor(Tema.TEXTO_SOBRE_COLOR);
                dibujarTextoCentrado(g2, horas, (int) m.x, (int) m.y);
            }
        }

        dibujarVertices(g2, grafo, caminos, orden, listos, destino, ruta);
        g2.setClip(recorte);
        g2.setColor(Tema.BORDE);
        g2.draw(marco);
        if (zoom > 1.0001) {
            dibujarCaja(g2, xMapa() + 10, Y_MAPA + 10, 96, 24, "Ver todo", Tema.MENU_FONDO, Tema.PEQUENA_NEGRITA);
        }

        dibujarTabla(g2, caminos, orden, listos, ruta);
        dibujarDatos(g2, Y_MAPA + altoMapa() + MARGEN, ruta);
    }

    /** Arriba, en una tarjeta (para que se lea sobre cualquier fondo): el título y el tamaño del grafo. */
    private void dibujarEncabezado(Graphics2D g2, Grafo<Destino> grafo) {
        int ancho = xTabla() + ANCHO_TABLA - xMapa();
        tarjeta(g2, xMapa(), 8, ancho, Y_MAPA - 16);
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Mapa de rutas", xMapa() + 14, 30);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        recortado(g2, grafo.cantidadVertices() + " aeropuertos (vértices) y " + grafo.cantidadAristas() + " rutas directas"
                + " (aristas), cada una con sus horas de vuelo. Haz clic en un aeropuerto para volar allá; la rueda acerca.",
                xMapa() + 14, 48, ancho - 28);
    }

    /** El mapa del mundo detrás del grafo: el sprite destinos/mapa o los continentes de Mapa. */
    private void dibujarFondo(Graphics2D g2) {
        Point2D.Double noroeste = punto(-180, 90);
        Point2D.Double sureste = punto(180, -90);
        boolean mapaPropio = Sprites.imagen(g2, "destinos/mapa", (int) Math.round(noroeste.x), (int) Math.round(noroeste.y),
                (int) Math.round(sureste.x - noroeste.x), (int) Math.round(sureste.y - noroeste.y));
        if (mapaPropio) {
            return;
        }
        for (double[] continente : Mapa.CONTINENTES) {
            Path2D forma = contorno(continente);
            g2.setColor(Tema.MAPA_TIERRA);
            g2.fill(forma);
            g2.setColor(Tema.MAPA_BORDE);
            g2.draw(forma);
        }
        for (int i = 0; i < Mapa.PAISES.length; i++) {
            Path2D forma = contorno(Mapa.CONTORNOS[i]);
            g2.setColor(Tema.MAPA_PAIS);
            g2.fill(forma);
            g2.setColor(Tema.MAPA_BORDE);
            g2.draw(forma);
        }
    }

    private Path2D contorno(double[] puntos) {
        Path2D camino = new Path2D.Double();
        for (int i = 0; i < puntos.length; i += 2) {
            Point2D.Double p = punto(puntos[i], puntos[i + 1]);
            if (i == 0) {
                camino.moveTo(p.x, p.y);
            } else {
                camino.lineTo(p.x, p.y);
            }
        }
        camino.closePath();
        return camino;
    }

    /** Los aeropuertos, con su código (los de la ruta, con su ciudad), sin que los nombres se tapen. */
    private void dibujarVertices(Graphics2D g2, Grafo<Destino> grafo, Caminos<Destino> caminos, Arreglo<Destino> orden,
            int listos, Destino destino, Ruta ruta) {
        Arreglo<Destino> vertices = grafo.vertices();
        Point2D.Double[] posiciones = new Point2D.Double[vertices.longitud()];
        for (int k = 0; k < vertices.longitud(); k++) {
            posiciones[k] = punto(vertices.obtener(k));
        }
        long ahora = System.currentTimeMillis();
        for (int k = 0; k < vertices.longitud(); k++) {
            Destino d = vertices.obtener(k);
            Point2D.Double p = posiciones[k];
            boolean origen = d.equals(ModuloRutas.ORIGEN);
            boolean esDestino = d.equals(destino);
            int r = origen || esDestino ? RADIO_ORIGEN : RADIO;
            boolean alcanzable = caminos.alcanzable(d);
            int posicion = posicionEn(orden, d);
            boolean listo = posicion >= 0 && posicion < listos;
            Color relleno = origen ? Tema.PRIMARIO : esDestino ? Tema.ACENTO
                    : !alcanzable ? Tema.BORDE : animando() && listo ? Tema.EXITO : Tema.PANEL;
            // El que acaba de quedar listo late un momento
            if (animando() && posicion == listos - 1) {
                double fase = ((ahora - inicioAnimacion) % PASO_DIJKSTRA) / (double) PASO_DIJKSTRA;
                int halo = (int) Math.round(r + 4 + 6 * fase);
                conAlfa(g2, 0.5 * (1 - fase), () -> {
                    g2.setColor(Tema.EXITO);
                    g2.fillOval((int) p.x - halo, (int) p.y - halo, 2 * halo, 2 * halo);
                });
            }
            g2.setColor(relleno);
            g2.fillOval((int) Math.round(p.x) - r, (int) Math.round(p.y) - r, 2 * r, 2 * r);
            g2.setColor(alcanzable ? Tema.PRIMARIO_PRESIONADO : Tema.TEXTO_SUAVE);
            g2.drawOval((int) Math.round(p.x) - r, (int) Math.round(p.y) - r, 2 * r, 2 * r);
        }
        // Los nombres: primero los de la ruta (con la ciudad), después los códigos de los demás
        g2.setFont(Tema.DIMINUTA);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<Rectangle> ocupado = new Arreglo<>();
        for (Point2D.Double p : posiciones) {
            ocupado.agregar(new Rectangle((int) p.x - RADIO, (int) p.y - RADIO, 2 * RADIO, 2 * RADIO));
        }
        for (int vez = 0; vez < 2; vez++) {
            for (int k = 0; k < vertices.longitud(); k++) {
                Destino d = vertices.obtener(k);
                boolean enRuta = ruta != null && ruta.pasaPor(d);
                if (enRuta != (vez == 0)) {
                    continue;
                }
                String texto = enRuta ? d.ciudad() : d.codigo();
                etiqueta(g2, fm, texto, posiciones[k], enRuta ? RADIO_ORIGEN : RADIO, ocupado, enRuta || zoom >= 1.6);
            }
        }
    }

    /**
     * El nombre de un aeropuerto, debajo, arriba, a la derecha o a la
     * izquierda: donde no tape otro. Si no cabe en ningún lado y no es obligatorio, no va.
     */
    private void etiqueta(Graphics2D g2, FontMetrics fm, String texto, Point2D.Double p, int radio, Arreglo<Rectangle> ocupado,
            boolean siempre) {
        int ancho = fm.stringWidth(texto) + 6;
        int alto = fm.getHeight();
        int cx = (int) Math.round(p.x);
        int cy = (int) Math.round(p.y);
        Rectangle[] opciones = {
            new Rectangle(cx - ancho / 2, cy + radio + 1, ancho, alto),
            new Rectangle(cx - ancho / 2, cy - radio - 1 - alto, ancho, alto),
            new Rectangle(cx + radio + 2, cy - alto / 2, ancho, alto),
            new Rectangle(cx - radio - 2 - ancho, cy - alto / 2, ancho, alto)
        };
        Rectangle elegida = null;
        for (Rectangle opcion : opciones) {
            if (!tapa(opcion, ocupado)) {
                elegida = opcion;
                break;
            }
        }
        if (elegida == null) {
            if (!siempre) {
                return;
            }
            elegida = opciones[0];
        }
        ocupado.agregar(elegida);
        Rectangle r = elegida;
        conAlfa(g2, 0.82, () -> {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
        });
        g2.setColor(Tema.TEXTO);
        dibujarTextoCentrado(g2, texto, r.x + r.width / 2, r.y + r.height / 2);
    }

    private static boolean tapa(Rectangle r, Arreglo<Rectangle> ocupado) {
        for (int i = 0; i < ocupado.longitud(); i++) {
            if (r.intersects(ocupado.obtener(i))) {
                return true;
            }
        }
        return false;
    }

    /** A la derecha: la tabla de Dijkstra, en el orden en que los aeropuertos quedaron listos. */
    private void dibujarTabla(Graphics2D g2, Caminos<Destino> caminos, Arreglo<Destino> orden, int listos, Ruta ruta) {
        int x = xTabla();
        int alto = Math.max(altoMapa() + MARGEN + ALTO_DATOS, 74 + rutas.getGrafo().cantidadVertices() * ALTO_FILA);
        tarjeta(g2, x, Y_MAPA, ANCHO_TABLA, alto);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Dijkstra desde Bogotá", x + 12, Y_MAPA + 20);
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("#   AEROPUERTO", x + 12, Y_MAPA + 38);
        g2.drawString("HORAS", x + 120, Y_MAPA + 38);
        g2.drawString("VIENE DE", x + 168, Y_MAPA + 38);
        for (int k = 0; k < orden.longitud() && k < listos; k++) {
            Destino d = orden.obtener(k);
            int y = Y_MAPA + 56 + k * ALTO_FILA;
            boolean enRuta = ruta != null && ruta.pasaPor(d) && avanceRuta() >= 1;
            if (enRuta) {
                conAlfa(g2, 0.18, () -> {
                    g2.setColor(Tema.ACENTO);
                    g2.fillRect(x + 6, y - 12, ANCHO_TABLA - 12, ALTO_FILA);
                });
            }
            Destino previo = caminos.previo(d);
            g2.setFont(enRuta ? Tema.PEQUENA_NEGRITA : Tema.PEQUENA);
            g2.setColor(Tema.TEXTO);
            g2.drawString((k + 1) + ".", x + 12, y);
            g2.drawString(d.codigo(), x + 36, y);
            g2.drawString(Dinero.decimal(caminos.distancia(d)), x + 120, y);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString(previo == null ? "—" : previo.codigo(), x + 168, y);
        }
        int sinCamino = rutas.getGrafo().cantidadVertices() - orden.longitud();
        if (sinCamino > 0 && listos >= orden.longitud()) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.PELIGRO);
            g2.drawString(sinCamino + (sinCamino == 1 ? " aeropuerto sin camino" : " aeropuertos sin camino"), x + 12,
                    Y_MAPA + 60 + orden.longitud() * ALTO_FILA);
        }
    }

    /** Debajo del mapa: la ruta del vuelo, sus tramos y horas, qué aviones la hacen y las rutas cerradas. */
    private void dibujarDatos(Graphics2D g2, int y, Ruta ruta) {
        int x = xMapa();
        int ancho = anchoMapa();
        tarjeta(g2, x, y, ancho, ALTO_DATOS);
        x += 14;
        y += 22;
        Destino destino = rutas.getDestinos().getDestino();
        if (ruta == null) {
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.PELIGRO);
            g2.drawString(rutas.sinCamino(destino) + ".", x, y);
            return;
        }
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        recortado(g2, "Ruta: " + ruta, x, y, ancho - 28);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        String escalas = ruta.esDirecta() ? "directo"
                : ruta.escalas() + (ruta.escalas() == 1 ? " escala" : " escalas");
        recortado(g2, ruta.tramos() + (ruta.tramos() == 1 ? " tramo" : " tramos") + " · " + escalas + " · "
                + Dinero.numero(ruta.kmTotal()) + " km · " + Dinero.decimal(ruta.horasDeVuelo()) + " h de vuelo"
                + (ruta.esDirecta() ? "" : " + " + Dinero.decimal(ruta.escalas() * Ruta.HORAS_DE_ESCALA) + " h en tierra = "
                        + Dinero.decimal(ruta.horasTotales()) + " h"), x, y + 20, ancho - 28);
        int largo = ruta.tramoMasLargo();
        StringBuilder llegan = new StringBuilder();
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (flota.disponible(m) && Economia.alcanceKm(m) >= ruta.kmTramoMasLargo()) {
                llegan.append(llegan.length() == 0 ? "" : ", ").append(m.nombre());
            }
        }
        recortado(g2, (ruta.esDirecta() ? "Distancia" : "Tramo más largo: " + ruta.parada(largo).codigo() + " → "
                + ruta.parada(largo + 1).codigo()) + ", " + Dinero.numero(ruta.kmTramoMasLargo()) + " km. Lo hacen lleno: "
                + (llegan.length() == 0 ? "ningún avión" : llegan), x, y + 38, ancho - 28);
        Arreglo<Cierre> cierres = rutas.getCierres();
        StringBuilder cerradas = new StringBuilder();
        for (int k = 0; k < cierres.longitud(); k++) {
            cerradas.append(k == 0 ? "" : "; ").append(cierres.obtener(k));
        }
        g2.setColor(cierres.esVacio() ? Tema.TEXTO_SUAVE : Tema.PELIGRO);
        recortado(g2, cierres.esVacio() ? "Todas las rutas están abiertas." : "Cerradas: " + cerradas + ".", x, y + 60,
                ancho - 28);
    }

    /** Escribe un texto y, si no cabe, lo corta con «…». */
    private static void recortado(Graphics2D g2, String texto, int x, int y, int ancho) {
        FontMetrics fm = g2.getFontMetrics();
        String t = texto;
        if (fm.stringWidth(t) > ancho) {
            while (t.length() > 1 && fm.stringWidth(t + "…") > ancho) {
                t = t.substring(0, t.length() - 1);
            }
            t = t + "…";
        }
        g2.drawString(t, x, y);
    }

    private void tarjeta(Graphics2D g2, int x, int y, int ancho, int alto) {
        if (!Sprites.marco(g2, "ui/tarjeta", x, y, ancho, alto)) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, ancho, alto, 12, 12);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, y, ancho, alto, 12, 12);
        }
    }

    // --- Clics y tooltips ---

    private void clic(int x, int y) {
        if (!dentroDelMapa(x, y)) {
            return;
        }
        if (zoom > 1.0001 && x <= xMapa() + 106 && y <= Y_MAPA + 34) {
            verTodo(); // «Ver todo»
            return;
        }
        Destino d = verticeEn(x, y);
        if (d != null) {
            alElegir.accept(d);
            return;
        }
        Arista<Destino> a = aristaEn(x, y);
        if (a != null) {
            alTocarRuta.accept(a);
        }
    }

    /** El aeropuerto que hay en (x, y), o null. */
    private Destino verticeEn(int x, int y) {
        Arreglo<Destino> vertices = rutas.getGrafo().vertices();
        Destino mejor = null;
        double cerca = RADIO_ORIGEN + 4;
        for (int k = 0; k < vertices.longitud(); k++) {
            double d = punto(vertices.obtener(k)).distance(x, y);
            if (d <= cerca) {
                cerca = d;
                mejor = vertices.obtener(k);
            }
        }
        return mejor;
    }

    /** La ruta (arista) que pasa más cerca de (x, y), si pasa a menos de 6 píxeles. */
    private Arista<Destino> aristaEn(int x, int y) {
        Arreglo<Arista<Destino>> aristas = rutas.getGrafo().aristas();
        Arista<Destino> mejor = null;
        double cerca = 6;
        for (int k = 0; k < aristas.longitud(); k++) {
            Point2D.Double[] puntos = arco(aristas.obtener(k).getA(), aristas.obtener(k).getB());
            for (int i = 1; i < puntos.length; i++) {
                double d = java.awt.geom.Line2D.ptSegDist(puntos[i - 1].x, puntos[i - 1].y, puntos[i].x, puntos[i].y, x, y);
                if (d < cerca) {
                    cerca = d;
                    mejor = aristas.obtener(k);
                }
            }
        }
        return mejor;
    }

    /** Al pasar el mouse por un aeropuerto o una ruta: sus datos. */
    @Override
    public String getToolTipText(MouseEvent e) {
        if (!dentroDelMapa(e.getX(), e.getY())) {
            return null;
        }
        Destino d = verticeEn(e.getX(), e.getY());
        if (d != null) {
            if (d.equals(ModuloRutas.ORIGEN)) {
                return d + " · de aquí salen todos los vuelos";
            }
            Ruta r = rutas.rutaA(d);
            return d + " · " + d.pais() + " · " + (r == null ? "sin camino: sus rutas están cerradas"
                    : Dinero.decimal(r.horasTotales()) + " h desde Bogotá · " + r.codigos());
        }
        Arista<Destino> a = aristaEn(e.getX(), e.getY());
        if (a != null) {
            Cierre c = rutas.cierreDe(a.getA(), a.getB());
            return a.getA().ciudad() + " – " + a.getB().ciudad() + " · " + Dinero.numero(ModuloRutas.kmEntre(a.getA(), a.getB()))
                    + " km · " + Dinero.decimal(a.getPeso()) + " h · " + (c == null ? "abierta" : "cerrada"
                    + (c.motivo().isEmpty() ? "" : " " + c.motivo()));
        }
        return null;
    }

    // --- Ayudantes ---

    private static int posicionEn(Arreglo<Destino> lista, Destino d) {
        for (int k = 0; k < lista.longitud(); k++) {
            if (lista.obtener(k).equals(d)) {
                return k;
            }
        }
        return -1;
    }

    /** Dibuja con transparencia (alfa de 0 a 1, multiplicado por la que ya había) y deja el lápiz como estaba. */
    private static void conAlfa(Graphics2D g2, double alfa, Runnable dibujo) {
        Composite anterior = g2.getComposite();
        float base = anterior instanceof AlphaComposite ac ? ac.getAlpha() : 1f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, base * (float) Math.max(0, Math.min(1, alfa))));
        dibujo.run();
        g2.setComposite(anterior);
    }
}
