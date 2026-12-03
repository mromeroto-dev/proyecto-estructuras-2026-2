package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Lugar;
import estructuras.modelo.Pais;
import estructuras.simulacion.Economia;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloDestinos;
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
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import javax.swing.Timer;

/**
 * Dibujo del catálogo de destinos: el árbol n-ario sobre un mapa del mundo.
 *
 * Desde lejos se ve el mapa con la raíz («Destinos») y un nodo por país (sus hijos), que
 * lleva cuántos aeropuertos tiene. Al hacer clic en un país, el mapa se
 * acerca hasta él y aparecen sus aeropuertos (los hijos del país), unidos a
 * él. Al hacer clic en un aeropuerto, se ven sus datos (el destino del vuelo
 * se elige en Rutas). «← Países», o un clic en el mar, vuelve a alejarse.
 *
 * A la derecha está el mismo árbol como lista con sangría (la raíz, los
 * países y, abiertos, los aeropuertos del país que se ve), y abajo los datos
 * del destino del vuelo. Al buscar un destino, el camino de la raíz hasta él
 * se ilumina en la lista, un nivel a la vez.
 *
 * El mapa usa la proyección más simple (la longitud es la x y la latitud la
 * y); los contornos salen de Mapa.
 */
class LienzoDestinos extends PanelLienzo {

    private static final int MARGEN = 20;
    private static final int ANCHO_ARBOL = 230;     // la lista del árbol, a la derecha
    private static final int Y_MAPA = 64;
    private static final int ALTO_DATOS = 96;       // los datos del destino, debajo del mapa
    private static final int ALTO_FILA = 16;        // de la lista del árbol
    private static final int DURACION_ZOOM = 800;
    private static final int PASO_CAMINO = 320;     // cada nivel del camino de una búsqueda
    private static final int DURACION_RESALTADO = 2600;
    private static final double ASPECTO = 152.0 / 120.0;  // ancho / alto para el que están pensadas las vistas
    private static final double ASPECTO_MINIMO = 1.0;     // el marco del mapa no se deja más angosto que esto
    private static final double ASPECTO_MAXIMO = 2.1;     // ni más ancho (en una pantalla muy ancha, se centra)
    private static final int ALTO_MAPA_MINIMO = 300;
    private static final int RADIO_PAIS = 11;
    private static final int RADIO_AEROPUERTO = 15;

    /**
     * Qué parte del mapa tiene que verse: su centro y su ancho, en grados; el
     * alto es ancho / ASPECTO. Si el marco tiene otra forma, se ve un poco más
     * a los lados o arriba y abajo, nunca menos.
     */
    private record Vista(double lon, double lat, double ancho) {
    }

    /** Desde lejos se ve de Alaska a Europa y de la Patagonia a Groenlandia: ahí están los destinos. */
    private static final Vista MAPA_ENTERO = new Vista(-54, 3, 152);

    private final ModuloDestinos destinos;
    private final Timer reloj = new Timer(30, e -> avanzar());

    private Pais abierto;           // el país que se ve de cerca, o null si se ven todos
    private Pais capa;              // el país cuyos aeropuertos se dibujan (el abierto, o el que se está dejando)
    private Vista desde = MAPA_ENTERO;
    private Vista hasta = MAPA_ENTERO;
    private long inicioZoom;
    private Destino resaltado;      // el que encontró la última búsqueda, o null
    private long inicioResaltado;
    private Arreglo<Lugar> camino;  // el camino de la última búsqueda en el árbol, o null
    private long inicioCamino;

    private Consumer<Pais> alAbrirPais = p -> { };
    private Consumer<Destino> alTocarAeropuerto = d -> { };
    private Runnable alVolverATodos = () -> { };

    LienzoDestinos(ModuloDestinos destinos) {
        super("");
        this.destinos = destinos;
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                clic(e.getX(), e.getY());
            }
        });
    }

    // --- Lo que llama PanelDestinos ---

    /** Qué hacer cuando el usuario abre un país, elige un aeropuerto o vuelve a ver todos los países. */
    void alHacerClic(Consumer<Pais> alAbrirPais, Consumer<Destino> alTocarAeropuerto, Runnable alVolverATodos) {
        this.alAbrirPais = alAbrirPais;
        this.alTocarAeropuerto = alTocarAeropuerto;
        this.alVolverATodos = alVolverATodos;
    }

    /** Se acerca al país de un destino, lo resalta e ilumina su camino en el árbol (para una búsqueda). */
    void resaltar(Destino d) {
        Pais pais = destinos.paisDe(d);
        long t = ahora();
        boolean hayQueMoverse = !pais.equals(abierto);
        if (hayQueMoverse) {
            acercar(pais);
        }
        resaltado = d;
        inicioResaltado = t + (hayQueMoverse ? DURACION_ZOOM : 0);
        camino = destinos.camino(d);
        inicioCamino = t;
        reloj.start();
    }

    /** Vuelve a ver todos los países (el mapa entero). */
    void volverATodos() {
        if (abierto == null) {
            return;
        }
        desde = vistaActual(ahora());
        hasta = MAPA_ENTERO;
        capa = abierto;
        abierto = null;
        inicioZoom = ahora();
        reloj.start();
    }

    /** Quita lo resaltado (por ejemplo, al empezar una jornada). */
    void limpiar() {
        resaltado = null;
        camino = null;
        repaint();
    }

    // --- Animación ---

    private void acercar(Pais p) {
        desde = vistaActual(ahora());
        hasta = vistaDe(p);
        abierto = p;
        capa = p;
        inicioZoom = ahora();
        reloj.start();
    }

    private void avanzar() {
        long t = ahora();
        boolean zoom = t - inicioZoom < DURACION_ZOOM;
        if (!zoom && abierto == null) {
            capa = null; // ya se alejó del todo
        }
        boolean pulso = resaltado != null && t - inicioResaltado < DURACION_RESALTADO;
        boolean subeCamino = camino != null && t - inicioCamino < (long) camino.longitud() * PASO_CAMINO;
        if (!zoom && !pulso && !subeCamino) {
            reloj.stop();
        }
        repaint();
    }

    /** De 0 a 1: cuánto va el zoom. */
    private double progreso(long t) {
        double u = Math.max(0, Math.min(1, (t - inicioZoom) / (double) DURACION_ZOOM));
        return 0.5 - 0.5 * Math.cos(Math.PI * u);
    }

    /** La vista en este momento: el centro se mueve parejo y el ancho cambia como un zoom (en escala logarítmica). */
    private Vista vistaActual(long t) {
        double u = progreso(t);
        double ancho = Math.exp(Math.log(desde.ancho()) + u * (Math.log(hasta.ancho()) - Math.log(desde.ancho())));
        return new Vista(desde.lon() + u * (hasta.lon() - desde.lon()), desde.lat() + u * (hasta.lat() - desde.lat()), ancho);
    }

    /** La vista que encuadra un país: su contorno y sus aeropuertos, con un margen. */
    private Vista vistaDe(Pais p) {
        double minLon = p.longitud();
        double maxLon = p.longitud();
        double minLat = p.latitud();
        double maxLat = p.latitud();
        double[] contorno = Mapa.contornoDe(p.nombre());
        if (contorno != null) {
            for (int i = 0; i < contorno.length; i += 2) {
                minLon = Math.min(minLon, contorno[i]);
                maxLon = Math.max(maxLon, contorno[i]);
                minLat = Math.min(minLat, contorno[i + 1]);
                maxLat = Math.max(maxLat, contorno[i + 1]);
            }
        }
        Arreglo<Destino> aeropuertos = destinos.aeropuertosDe(p);
        for (int i = 0; i < aeropuertos.longitud(); i++) {
            minLon = Math.min(minLon, aeropuertos.obtener(i).longitud());
            maxLon = Math.max(maxLon, aeropuertos.obtener(i).longitud());
            minLat = Math.min(minLat, aeropuertos.obtener(i).latitud());
            maxLat = Math.max(maxLat, aeropuertos.obtener(i).latitud());
        }
        // Un poco de cielo arriba, para la caja del país de la que cuelgan sus aeropuertos
        maxLat += (maxLat - minLat) * 0.3 + 1.5;
        double ancho = Math.max(12, Math.max(maxLon - minLon, (maxLat - minLat) * ASPECTO) * 1.3);
        return new Vista((minLon + maxLon) / 2, (minLat + maxLat) / 2, ancho);
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    // --- Geometría del mapa ---

    // El marco del mapa llena lo que deja el lienzo (a lo ancho, sin la lista del árbol; a lo alto,
    // sin el encabezado ni los datos de abajo), pero sin salirse de ASPECTO_MINIMO y ASPECTO_MAXIMO.

    private int anchoDisponible() {
        return getWidth() - ANCHO_ARBOL - 3 * MARGEN;
    }

    private int altoDisponible() {
        return Math.max(ALTO_MAPA_MINIMO, getHeight() - Y_MAPA - ALTO_DATOS - MARGEN);
    }

    private int anchoMapa() {
        return (int) Math.min(anchoDisponible(), Math.round(altoDisponible() * ASPECTO_MAXIMO));
    }

    private int altoMapa() {
        return (int) Math.min(altoDisponible(), Math.round(anchoMapa() / ASPECTO_MINIMO));
    }

    /** x del borde izquierdo del mapa: si sobra ancho, el mapa y la lista del árbol se centran juntos. */
    private int xMapa() {
        return MARGEN + (anchoDisponible() - anchoMapa()) / 2;
    }

    private int xArbol() {
        return xMapa() + anchoMapa() + MARGEN;
    }

    /** Grados por píxel: los que hagan falta para que la vista se vea completa a lo ancho y a lo alto. */
    private double gradosPorPixel(Vista v) {
        return Math.max(v.ancho() / anchoMapa(), v.ancho() / ASPECTO / altoMapa());
    }

    /** Dónde cae un punto del mapa en la pantalla, con una vista (su centro queda en el centro del marco). */
    private Point2D.Double punto(Vista v, double lon, double lat) {
        double escala = gradosPorPixel(v);
        double x = xMapa() + anchoMapa() / 2.0 + (lon - v.lon()) / escala;
        double y = Y_MAPA + altoMapa() / 2.0 - (lat - v.lat()) / escala;
        return new Point2D.Double(x, y);
    }

    private Path2D contorno(Vista v, double[] puntos) {
        Path2D camino = new Path2D.Double();
        for (int i = 0; i < puntos.length; i += 2) {
            Point2D.Double p = punto(v, puntos[i], puntos[i + 1]);
            if (i == 0) {
                camino.moveTo(p.x, p.y);
            } else {
                camino.lineTo(p.x, p.y);
            }
        }
        camino.closePath();
        return camino;
    }

    // --- Dibujo ---

    @Override
    public Dimension getPreferredSize() {
        int ancho = 540; // cabe en la ventana más pequeña (1100 de ancho) sin barra horizontal
        int alto = (int) Math.round((ancho - ANCHO_ARBOL - 3 * MARGEN) / ASPECTO);
        return new Dimension(ancho, Y_MAPA + alto + ALTO_DATOS + MARGEN);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        long t = ahora();
        Vista v = vistaActual(t);
        double u = progreso(t);
        double alfaPaises = abierto != null ? 1 - u : capa != null ? u : 1;
        double alfaPais = abierto != null ? u : capa != null ? 1 - u : 0;

        dibujarEncabezado(g2);

        RoundRectangle2D marco = new RoundRectangle2D.Double(xMapa(), Y_MAPA, anchoMapa(), altoMapa(), 14, 14);
        Shape recorte = g2.getClip();
        g2.setColor(Tema.MAPA_AGUA);
        g2.fill(marco);
        g2.clip(marco);
        // Con pixel art: el mapa del mundo (equirectangular) en vez de los continentes; los países solo con su borde
        Point2D.Double noroeste = punto(v, -180, 90);
        Point2D.Double sureste = punto(v, 180, -90);
        boolean mapaPropio = Sprites.imagen(g2, "destinos/mapa", (int) Math.round(noroeste.x), (int) Math.round(noroeste.y),
                (int) Math.round(sureste.x - noroeste.x), (int) Math.round(sureste.y - noroeste.y));
        for (double[] continente : mapaPropio ? new double[0][] : Mapa.CONTINENTES) {
            Path2D forma = contorno(v, continente);
            g2.setColor(Tema.MAPA_TIERRA);
            g2.fill(forma);
            g2.setColor(Tema.MAPA_BORDE);
            g2.draw(forma);
        }
        for (int i = 0; i < Mapa.PAISES.length; i++) {
            Path2D forma = contorno(v, Mapa.CONTORNOS[i]);
            if (!mapaPropio) {
                g2.setColor(Tema.MAPA_PAIS);
                g2.fill(forma);
            }
            if (capa != null && capa.nombre().equals(Mapa.PAISES[i])) {
                conAlfa(g2, 0.22 * alfaPais, () -> {
                    g2.setColor(Tema.PRIMARIO);
                    g2.fill(forma);
                });
            }
            g2.setColor(Tema.MAPA_BORDE);
            g2.draw(forma);
        }
        if (alfaPaises > 0.01) {
            conAlfa(g2, alfaPaises, () -> dibujarPaises(g2, v));
        }
        if (capa != null && alfaPais > 0.01) {
            conAlfa(g2, alfaPais, () -> dibujarAeropuertos(g2, v, capa, t));
        }
        g2.setClip(recorte);
        g2.setColor(Tema.BORDE);
        g2.draw(marco);
        if (abierto != null) {
            dibujarCaja(g2, xMapa() + 10, Y_MAPA + 10, 86, 26, "← Países", Tema.MENU_FONDO, Tema.PEQUENA_NEGRITA);
        }

        dibujarArbol(g2, t);
        dibujarDatos(g2, Y_MAPA + altoMapa() + 24);
    }

    private void dibujarEncabezado(Graphics2D g2) {
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Catálogo de destinos", xMapa(), 30);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        String texto = abierto == null
                ? "Destinos: " + destinos.paises().longitud() + " países disponibles (nivel 1). Haz clic en uno para acercarte."
                : "Destinos › " + abierto.nombre() + ": " + destinos.aeropuertosDe(abierto).longitud()
                        + " aeropuertos (nivel 2). Haz clic en uno para ver sus datos.";
        g2.drawString(texto, xMapa(), 50);
    }

    /** Desde lejos: la raíz («Destinos»), unida a cada país, y cada país con cuántos aeropuertos tiene. */
    private void dibujarPaises(Graphics2D g2, Vista v) {
        Arreglo<Pais> paises = destinos.paises();
        Point2D.Double[] posiciones = posicionesPaises(v);
        Point2D.Double raiz = punto(v, -112, -45);
        g2.setColor(Tema.TEXTO_SUAVE);
        conAlfa(g2, 0.3, () -> {
            for (Point2D.Double p : posiciones) {
                g2.drawLine((int) raiz.x, (int) raiz.y, (int) p.x, (int) p.y);
            }
        });
        dibujarCaja(g2, (int) raiz.x - 38, (int) raiz.y - 13, 76, 26, destinos.getRaiz().nombre(), Tema.MENU_FONDO,
                Tema.PEQUENA_NEGRITA);

        Pais delVuelo = destinos.paisDe(destinos.getDestino());
        Stroke anterior = g2.getStroke();
        String[] nombres = new String[paises.longitud()];
        for (int i = 0; i < paises.longitud(); i++) {
            Pais pais = paises.obtener(i);
            nombres[i] = pais.nombre();
            int cx = (int) Math.round(posiciones[i].x);
            int cy = (int) Math.round(posiciones[i].y);
            if (!Sprites.centrado(g2, "destinos/pais", cx, cy, 2 * RADIO_PAIS, 2 * RADIO_PAIS)) {
                g2.setColor(Tema.PRIMARIO);
                g2.fillOval(cx - RADIO_PAIS, cy - RADIO_PAIS, 2 * RADIO_PAIS, 2 * RADIO_PAIS);
            }
            if (pais.equals(delVuelo)) {
                g2.setStroke(new BasicStroke(3f));
                g2.setColor(Tema.ADVERTENCIA);
                g2.drawOval(cx - RADIO_PAIS - 2, cy - RADIO_PAIS - 2, 2 * RADIO_PAIS + 4, 2 * RADIO_PAIS + 4);
                g2.setStroke(anterior);
            }
            g2.setFont(Tema.PEQUENA_NEGRITA);
            g2.setColor(Color.WHITE);
            dibujarTextoCentrado(g2, String.valueOf(destinos.aeropuertosDe(pais).longitud()), cx, cy);
        }
        dibujarEtiquetas(g2, nombres, posiciones, RADIO_PAIS + 2, null);
    }

    /** Dónde va el nodo de cada país desde lejos (separados si quedaron muy juntos). */
    private Point2D.Double[] posicionesPaises(Vista v) {
        Arreglo<Pais> paises = destinos.paises();
        Point2D.Double[] posiciones = new Point2D.Double[paises.longitud()];
        for (int i = 0; i < posiciones.length; i++) {
            posiciones[i] = punto(v, paises.obtener(i).longitud(), paises.obtener(i).latitud());
        }
        separar(posiciones, 2 * RADIO_PAIS + 8);
        return posiciones;
    }

    /** Dónde va el nodo de cada aeropuerto de un país, de cerca (separados si quedaron muy juntos). */
    private Point2D.Double[] posicionesAeropuertos(Vista v, Pais pais) {
        Arreglo<Destino> aeropuertos = destinos.aeropuertosDe(pais);
        Point2D.Double[] posiciones = new Point2D.Double[aeropuertos.longitud()];
        for (int i = 0; i < posiciones.length; i++) {
            posiciones[i] = punto(v, aeropuertos.obtener(i).longitud(), aeropuertos.obtener(i).latitud());
        }
        separar(posiciones, 2 * RADIO_AEROPUERTO + 10);
        return posiciones;
    }

    /** Dónde va la caja del país abierto: arriba, en el centro del mapa, para que sus aeropuertos cuelguen de ella. */
    private Point2D.Double posicionDelPais() {
        return new Point2D.Double(xMapa() + anchoMapa() / 2.0, Y_MAPA + 24);
    }

    /** De cerca: el país arriba, como en un dibujo de árbol, unido a cada uno de sus aeropuertos. */
    private void dibujarAeropuertos(Graphics2D g2, Vista v, Pais pais, long t) {
        Arreglo<Destino> aeropuertos = destinos.aeropuertosDe(pais);
        Point2D.Double[] posiciones = posicionesAeropuertos(v, pais);
        Point2D.Double p = posicionDelPais();
        g2.setColor(Tema.MENU_SELECCION);
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(2f));
        // Las ramas salen de la caja en abanico (cada una con su curva), para que no se monten entre ellas
        Point2D.Double[] porX = posiciones.clone();
        for (int i = 1; i < porX.length; i++) {
            for (int j = i; j > 0 && porX[j].x < porX[j - 1].x; j--) {
                Point2D.Double aux = porX[j];
                porX[j] = porX[j - 1];
                porX[j - 1] = aux;
            }
        }
        for (int k = 0; k < porX.length; k++) {
            double abanico = (k - (porX.length - 1) / 2.0) * 46;
            g2.draw(new QuadCurve2D.Double(p.x, p.y + 12, p.x + abanico, p.y + 60, porX[k].x, porX[k].y));
        }
        g2.setStroke(anterior);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        int anchoPais = g2.getFontMetrics().stringWidth(pais.nombre()) + 20;
        dibujarCaja(g2, (int) p.x - anchoPais / 2, (int) p.y - 12, anchoPais, 24, pais.nombre(), Tema.MENU_SELECCION,
                Tema.PEQUENA_NEGRITA);

        Destino delVuelo = destinos.getDestino();
        String[] nombres = new String[aeropuertos.longitud()];
        for (int i = 0; i < aeropuertos.longitud(); i++) {
            Destino d = aeropuertos.obtener(i);
            nombres[i] = d.ciudad();
            int cx = (int) Math.round(posiciones[i].x);
            int cy = (int) Math.round(posiciones[i].y);
            if (d.equals(resaltado) && t >= inicioResaltado && t - inicioResaltado < DURACION_RESALTADO) {
                // Un aro que late alrededor del que se encontró
                double fase = ((t - inicioResaltado) % 900) / 900.0;
                int r = 16 + (int) Math.round(fase * 14);
                conAlfa(g2, 1 - fase, () -> {
                    g2.setStroke(new BasicStroke(3f));
                    g2.setColor(Tema.ADVERTENCIA);
                    g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                });
                g2.setStroke(anterior);
            }
            boolean esDelVuelo = d.equals(delVuelo);
            int r = RADIO_AEROPUERTO;
            boolean conSprite = Sprites.centrado(g2, esDelVuelo ? "destinos/aeropuerto_elegido" : "destinos/aeropuerto", cx, cy,
                    2 * r, 2 * r);
            if (!conSprite) {
                g2.setColor(esDelVuelo ? Tema.PRIMARIO : Tema.PANEL);
                g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(esDelVuelo ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO);
                g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                g2.setStroke(anterior);
            }
            g2.setFont(Tema.PEQUENA_NEGRITA);
            g2.setColor(esDelVuelo || conSprite ? Tema.TEXTO_SOBRE_COLOR : Tema.TEXTO);
            dibujarTextoCentrado(g2, d.codigo(), cx, cy);
        }
        g2.setFont(Tema.PEQUENA_NEGRITA);
        int anchoCaja = g2.getFontMetrics().stringWidth(pais.nombre()) + 20;
        Rectangle caja = new Rectangle((int) p.x - anchoCaja / 2, (int) p.y - 12, anchoCaja, 24);
        dibujarEtiquetas(g2, nombres, posiciones, RADIO_AEROPUERTO + 2, caja);
    }

    /**
     * Los nombres de los nodos, con un fondo claro para que se lean encima de
     * la tierra y el mar. Cada uno va debajo de su nodo, o arriba, a la derecha
     * o a la izquierda: donde no tape otro nodo ni otro nombre.
     */
    private void dibujarEtiquetas(Graphics2D g2, String[] textos, Point2D.Double[] nodos, int radio, Rectangle otraCosa) {
        g2.setFont(Tema.PEQUENA);
        FontMetrics fm = g2.getFontMetrics();
        int alto = fm.getHeight();
        Arreglo<Rectangle> ocupado = new Arreglo<>();
        for (Point2D.Double n : nodos) {
            ocupado.agregar(new Rectangle((int) n.x - radio, (int) n.y - radio, 2 * radio, 2 * radio));
        }
        if (otraCosa != null) {
            ocupado.agregar(otraCosa);
        }
        for (int i = 0; i < textos.length; i++) {
            int ancho = fm.stringWidth(textos[i]) + 8;
            int cx = (int) Math.round(nodos[i].x);
            int cy = (int) Math.round(nodos[i].y);
            Rectangle[] opciones = {
                new Rectangle(cx - ancho / 2, cy + radio + 1, ancho, alto),          // abajo
                new Rectangle(cx - ancho / 2, cy - radio - 1 - alto, ancho, alto),   // arriba
                new Rectangle(cx + radio + 2, cy - alto / 2, ancho, alto),           // a la derecha
                new Rectangle(cx - radio - 2 - ancho, cy - alto / 2, ancho, alto)    // a la izquierda
            };
            Rectangle elegida = opciones[0];
            for (Rectangle opcion : opciones) {
                if (!tapa(opcion, ocupado)) {
                    elegida = opcion;
                    break;
                }
            }
            ocupado.agregar(elegida);
            Rectangle r = elegida;
            conAlfa(g2, 0.82, () -> {
                g2.setColor(Tema.PANEL);
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
            });
            g2.setColor(Tema.TEXTO);
            dibujarTextoCentrado(g2, textos[i], r.x + r.width / 2, r.y + r.height / 2);
        }
    }

    private static boolean tapa(Rectangle r, Arreglo<Rectangle> ocupado) {
        for (int i = 0; i < ocupado.longitud(); i++) {
            if (r.intersects(ocupado.obtener(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Separa los nodos que quedaron más juntos que {@code minimo} píxeles: los
     * empuja de a poco, cada uno hacia su lado, hasta que todos caben.
     */
    private static void separar(Point2D.Double[] nodos, double minimo) {
        for (int vuelta = 0; vuelta < 40; vuelta++) {
            boolean movio = false;
            for (int i = 0; i < nodos.length; i++) {
                for (int j = i + 1; j < nodos.length; j++) {
                    double dx = nodos[j].x - nodos[i].x;
                    double dy = nodos[j].y - nodos[i].y;
                    double d = Math.hypot(dx, dy);
                    if (d >= minimo) {
                        continue;
                    }
                    if (d < 0.01) {
                        dx = 1;
                        dy = 0;
                        d = 1;
                    }
                    double empuje = (minimo - d) / 2 + 0.5;
                    nodos[i].x -= dx / d * empuje;
                    nodos[i].y -= dy / d * empuje;
                    nodos[j].x += dx / d * empuje;
                    nodos[j].y += dy / d * empuje;
                    movio = true;
                }
            }
            if (!movio) {
                return;
            }
        }
    }

    // --- El árbol como lista, a la derecha ---

    /** Una fila de la lista del árbol: el lugar y su nivel. */
    private record Fila(Lugar lugar, int nivel) {
    }

    /** Las filas que se ven: la raíz, los países y, si hay uno abierto, sus aeropuertos. */
    private Arreglo<Fila> filas() {
        Arreglo<Fila> filas = new Arreglo<>();
        filas.agregar(new Fila(destinos.getRaiz(), 0));
        Arreglo<Pais> paises = destinos.paises();
        for (int i = 0; i < paises.longitud(); i++) {
            filas.agregar(new Fila(paises.obtener(i), 1));
            if (paises.obtener(i).equals(abierto)) {
                Arreglo<Destino> aeropuertos = destinos.aeropuertosDe(abierto);
                for (int k = 0; k < aeropuertos.longitud(); k++) {
                    filas.agregar(new Fila(aeropuertos.obtener(k), 2));
                }
            }
        }
        return filas;
    }

    private int yFila(int k) {
        return Y_MAPA + 52 + k * ALTO_FILA;
    }

    private void dibujarArbol(Graphics2D g2, long t) {
        int x = xArbol();
        Arreglo<Fila> filas = filas();
        int alto = Math.max(altoMapa(), yFila(filas.longitud()) - Y_MAPA + 10);
        g2.setColor(Tema.MENU_FONDO);
        g2.fillRoundRect(x, Y_MAPA, ANCHO_ARBOL, alto, 12, 12);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.MENU_TEXTO_SUAVE);
        g2.drawString("destinos → países → aeropuertos", x + 14, Y_MAPA + 28);

        // Cuántos niveles del camino de la búsqueda ya se iluminaron
        int vistos = camino == null ? 0 : (int) Math.min(camino.longitud(), (t - inicioCamino) / PASO_CAMINO + 1);
        Destino delVuelo = destinos.getDestino();

        // Las ramas: una línea vertical por nivel y una rayita a cada hijo
        int ultimoPais = -1;
        int filaAbierto = -1;
        int ultimoAeropuerto = -1;
        for (int k = 0; k < filas.longitud(); k++) {
            if (filas.obtener(k).nivel() == 1) {
                ultimoPais = k;
                if (filas.obtener(k).lugar().equals(abierto)) {
                    filaAbierto = k;
                }
            } else if (filas.obtener(k).nivel() == 2) {
                ultimoAeropuerto = k;
            }
        }
        g2.setColor(Tema.MENU_SELECCION);
        g2.drawLine(x + 18, yFila(0) + 4, x + 18, yFila(ultimoPais) - 4);
        if (filaAbierto >= 0 && ultimoAeropuerto > filaAbierto) {
            g2.drawLine(x + 34, yFila(filaAbierto) + 4, x + 34, yFila(ultimoAeropuerto) - 4);
        }

        for (int k = 0; k < filas.longitud(); k++) {
            Fila f = filas.obtener(k);
            int y = yFila(k);
            int sangria = 12 + f.nivel() * 16;
            int paso = camino == null ? -1 : posicion(camino, f.lugar());
            boolean iluminado = paso >= 0 && paso < vistos;
            if (f.lugar().equals(abierto) || f.lugar().equals(delVuelo)) {
                g2.setColor(f.lugar().equals(delVuelo) ? Tema.PRIMARIO : Tema.MENU_SELECCION);
                g2.fillRoundRect(x + 6, y - 12, ANCHO_ARBOL - 12, ALTO_FILA, 6, 6);
            }
            if (f.nivel() > 0) {
                g2.setColor(Tema.MENU_SELECCION);
                g2.drawLine(x + sangria - 10, y - 4, x + sangria - 3, y - 4);
            }
            g2.setColor(iluminado ? Tema.ADVERTENCIA : f.nivel() == 0 ? Tema.ADVERTENCIA : Color.WHITE);
            g2.setFont(iluminado || f.nivel() == 0 ? Tema.PEQUENA_NEGRITA : Tema.PEQUENA);
            String texto = f.lugar() instanceof Destino d ? d.codigo() + "  " + d.ciudad() : f.lugar().nombre();
            g2.drawString(texto, x + sangria, y);
            String detalle = switch (f.nivel()) {
                case 0 -> destinos.paises().longitud() + " países";
                case 1 -> String.valueOf(destinos.aeropuertosDe((Pais) f.lugar()).longitud());
                default -> Dinero.numero(((Destino) f.lugar()).distanciaKm()) + " km";
            };
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.MENU_TEXTO_SUAVE);
            g2.drawString(detalle, x + ANCHO_ARBOL - 14 - g2.getFontMetrics().stringWidth(detalle), y);
        }
    }

    /** Debajo del mapa: el destino del vuelo, su camino en el árbol, sus precios y qué aviones llegan sin escalas. */
    private void dibujarDatos(Graphics2D g2, int y) {
        Destino d = destinos.getDestino();
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.PRIMARIO);
        g2.drawString("Destino del vuelo: " + d + " (se elige en Rutas)", xMapa(), y);
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        g2.drawString(d.pais() + " · " + Dinero.numero(d.distanciaKm()) + " km · " + Dinero.decimal(d.horasDeVuelo())
                + " h de vuelo · en el árbol: Destinos → " + d.pais() + " → " + d.ciudad(), xMapa(), y + 22);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("Tiquete de referencia: económica " + Dinero.pesos(Economia.precioReferencia(d, Grupo.ECONOMICA))
                + " · lujo " + Dinero.pesos(Economia.precioReferencia(d, Grupo.LUJO)), xMapa(), y + 42);
        StringBuilder llegan = new StringBuilder();
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (Economia.alcanceKm(m) >= d.distanciaKm()) {
                llegan.append(llegan.length() == 0 ? "" : ", ").append(m.nombre());
            }
        }
        g2.drawString("Sin escalas llegan: " + (llegan.length() == 0 ? "ningún avión lleno" : llegan), xMapa(), y + 62);
    }

    // --- Clics y tooltips ---

    private void clic(int x, int y) {
        // En la lista del árbol
        if (x >= xArbol()) {
            Arreglo<Fila> filas = filas();
            for (int k = 0; k < filas.longitud(); k++) {
                if (y >= yFila(k) - 12 && y < yFila(k) - 12 + ALTO_FILA) {
                    Lugar l = filas.obtener(k).lugar();
                    if (l instanceof Pais p) {
                        abrir(p);
                    } else if (l instanceof Destino d) {
                        alTocarAeropuerto.accept(d);
                    } else {
                        irATodos();
                    }
                    return;
                }
            }
            return;
        }
        if (x < xMapa() || x > xMapa() + anchoMapa() || y < Y_MAPA || y > Y_MAPA + altoMapa()) {
            return; // fuera del mapa
        }
        if (abierto != null && x <= xMapa() + 96 && y <= Y_MAPA + 36) {
            irATodos(); // «← Países»
            return;
        }
        Lugar l = lugarEn(x, y);
        if (l instanceof Destino d) {
            alTocarAeropuerto.accept(d);
        } else if (l instanceof Pais p && !p.equals(abierto)) {
            abrir(p);
        } else if (l == null && abierto != null) {
            irATodos(); // clic en el mar
        }
    }

    private void abrir(Pais p) {
        camino = null; // lo de la última búsqueda ya no aplica
        resaltado = null;
        acercar(p);
        alAbrirPais.accept(p);
    }

    private void irATodos() {
        if (abierto != null) {
            camino = null;
            resaltado = null;
            volverATodos();
            alVolverATodos.run();
        }
    }

    /** El lugar que hay en (x, y) del mapa: un aeropuerto (si hay un país abierto), un país o null. */
    private Lugar lugarEn(int x, int y) {
        Vista v = vistaActual(ahora());
        if (abierto != null) {
            Arreglo<Destino> aeropuertos = destinos.aeropuertosDe(abierto);
            Point2D.Double[] posiciones = posicionesAeropuertos(v, abierto);
            for (int i = 0; i < posiciones.length; i++) {
                if (posiciones[i].distance(x, y) <= RADIO_AEROPUERTO + 2) {
                    return aeropuertos.obtener(i);
                }
            }
        } else {
            Arreglo<Pais> paises = destinos.paises();
            Point2D.Double[] posiciones = posicionesPaises(v);
            for (int i = 0; i < posiciones.length; i++) {
                if (posiciones[i].distance(x, y) <= RADIO_PAIS + 3) {
                    return paises.obtener(i);
                }
            }
        }
        // Si no, el país cuyo contorno se tocó
        for (int i = 0; i < Mapa.PAISES.length; i++) {
            if (contorno(v, Mapa.CONTORNOS[i]).contains(x, y)) {
                return destinos.buscarPais(Mapa.PAISES[i]);
            }
        }
        return null;
    }

    /** Al pasar el mouse por un país o un aeropuerto: su nombre y sus datos. */
    @Override
    public String getToolTipText(MouseEvent e) {
        if (e.getX() >= xArbol()) {
            return null;
        }
        Lugar l = lugarEn(e.getX(), e.getY());
        if (l instanceof Destino d) {
            return d + " · " + d.pais() + " · " + Dinero.numero(d.distanciaKm()) + " km";
        }
        if (l instanceof Pais p) {
            return p.nombre() + " · " + destinos.aeropuertosDe(p).longitud() + " aeropuertos";
        }
        return null;
    }

    // --- Ayudantes ---

    /** Dibuja con transparencia (alfa de 0 a 1, multiplicado por la que ya había) y deja el lápiz como estaba. */
    private static void conAlfa(Graphics2D g2, double alfa, Runnable dibujo) {
        Composite anterior = g2.getComposite();
        float base = anterior instanceof AlphaComposite ac ? ac.getAlpha() : 1f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, base * (float) Math.max(0, Math.min(1, alfa))));
        dibujo.run();
        g2.setComposite(anterior);
    }

    private static int posicion(Arreglo<Lugar> lista, Lugar l) {
        for (int i = 0; i < lista.longitud(); i++) {
            if (lista.obtener(i).equals(l)) {
                return i;
            }
        }
        return -1;
    }
}
