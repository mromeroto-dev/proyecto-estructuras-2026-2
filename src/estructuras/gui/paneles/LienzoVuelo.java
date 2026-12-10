package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.datos.ColaCircular;
import estructuras.gui.Aviones;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Copilotos.Copiloto;
import estructuras.simulacion.Habilidad;
import estructuras.simulacion.ModuloVuelo;
import estructuras.simulacion.ModuloVuelo.Carril;
import estructuras.simulacion.ModuloVuelo.Estado;
import estructuras.simulacion.ModuloVuelo.Gesto;
import estructuras.simulacion.ModuloVuelo.Maniobra;
import estructuras.simulacion.ModuloVuelo.Obstaculo;
import estructuras.simulacion.ModuloVuelo.Resultado;
import estructuras.simulacion.ModuloVuelo.Suceso;
import estructuras.simulacion.ModuloVuelo.Tipo;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * Dibujo del vuelo: el minijuego, visto desde la cabina en falso 3D.
 *
 * Arriba, la ventana: el cielo, la tierra con líneas que se acercan (para que
 * se sienta la velocidad) y los obstáculos del radar, que salen del horizonte
 * y crecen al acercarse por su carril. Al maniobrar, el horizonte se ladea o
 * baja. Sobre la ventana, las tres flechas (izquierda, subir, derecha), que se
 * encienden cuando el obstáculo del frente entra en la distancia de reacción,
 * con una barra que se acaba con el tiempo.
 *
 * Abajo, el tablero: el copiloto con lo que dice; el radar, que es la cola
 * circular dibujada como un anillo de casillas con el frente y el final; la
 * barra de progreso del vuelo; la del combustible, con la reserva marcada, y
 * las luces de alerta (obstáculo, radar lleno, reserva y sin combustible).
 *
 * El lienzo es el que hace pasar el tiempo del vuelo, y solo mientras se ve:
 * si se cambia de sección (o se pone en pausa), el vuelo se detiene. Se maniobra con las
 * flechas del teclado (o A, W y D) o con un clic en las flechas dibujadas.
 *
 * @serial exclude
 */
public class LienzoVuelo extends PanelLienzo {

    private static final int ALTO_TABLERO = 184;
    private static final int ANCHO_MINIMO = 760;
    private static final int ALTO_MINIMO = 455;
    private static final int ANCHO_BOTON = 96;
    private static final int ALTO_BOTON = 50;
    private static final int ENTRE_BOTONES = 14;
    private static final int RETRATO = RetratoCopiloto.LADO;
    private static final int ANCHO_AVION = 45;       // el del progreso, si el avión tiene sprite
    private static final double DURACION_MANIOBRA = 0.7;   // segundos que dura el ladeo del avión
    private static final double DURACION_PASO = 0.45;      // lo que tarda en irse el obstáculo resuelto
    private static final double DURACION_AVISO = 1.1;      // el cartel de «esquivado» o «copiloto al mando»
    private static final double HORIZONTE = 0.52;          // a qué parte del alto va el horizonte, sin maniobras
    private static final double PIE_DE_VENTANA = 0.84;     // a qué parte del alto empieza el tablero de la cabina

    private final ModuloVuelo vuelo;
    private final Timer reloj = new Timer(33, e -> tic());
    private long ultimoTic;
    private boolean pausado;
    private final long inicio = System.nanoTime();

    /** Las teclas que están apretadas (por su código), para no contar las repeticiones del teclado. */
    private final boolean[] apretada = new boolean[256];
    private Consumer<Maniobra> alManiobrar = m -> { };
    private Runnable alAvanzar = () -> { };
    private Supplier<String> textoEnTierra = () -> "";

    /**
     * Crea el dibujo del vuelo.
     *
     * @param vuelo el módulo que se dibuja y al que le pasa el tiempo
     */
    public LienzoVuelo(ModuloVuelo vuelo) {
        super("");
        this.vuelo = vuelo;

        setFocusable(true);
        setToolTipText("");
        // El reloj solo corre mientras la pantalla se ve: al salir de la sección, el vuelo queda en pausa
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    ultimoTic = System.nanoTime();
                    reloj.start();
                    requestFocusInWindow();
                } else {
                    reloj.stop();
                    for (int k = 0; k < apretada.length; k++) {
                        apretada[k] = false; // al volver, ninguna tecla queda trabada
                    }
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                for (Maniobra m : Maniobra.values()) {
                    if (!pausado && boton(m).contains(e.getPoint())) {
                        LienzoVuelo.this.alManiobrar.accept(m);
                    }
                }
            }
        });
        tecla(KeyEvent.VK_LEFT, Maniobra.IZQUIERDA);
        tecla(KeyEvent.VK_A, Maniobra.IZQUIERDA);
        tecla(KeyEvent.VK_UP, Maniobra.SUBIR);
        tecla(KeyEvent.VK_W, Maniobra.SUBIR);
        tecla(KeyEvent.VK_RIGHT, Maniobra.DERECHA);
        tecla(KeyEvent.VK_D, Maniobra.DERECHA);
    }

    /**
     * Asocia una tecla a una maniobra, tenga el foco el lienzo o cualquier
     * otra cosa de la ventana. Dejarla apretada es una sola maniobra: las
     * repeticiones del teclado no cuentan (si contaran, cada una gastaría combustible).
     */
    private void tecla(int codigo, Maniobra maniobra) {
        String apretar = "maniobra-" + codigo;
        String soltar = "soltar-" + codigo;
        for (int condicion : new int[] {JComponent.WHEN_FOCUSED, JComponent.WHEN_IN_FOCUSED_WINDOW}) {
            getInputMap(condicion).put(KeyStroke.getKeyStroke(codigo, 0, false), apretar);
            getInputMap(condicion).put(KeyStroke.getKeyStroke(codigo, 0, true), soltar);
        }
        getActionMap().put(apretar, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && !pausado && !apretada[codigo]) {
                    apretada[codigo] = true;
                    alManiobrar.accept(maniobra);
                }
            }
        });
        getActionMap().put(soltar, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                apretada[codigo] = false;
            }
        });
    }

    // --- Lo que llaman PanelVuelo y EstacionVuelo ---

    /**
     * Pone el vuelo en pausa o lo reanuda: en pausa no pasa el tiempo y las maniobras no cuentan.
     *
     * @param pausado true para detenerlo
     */
    public void setPausado(boolean pausado) {
        this.pausado = pausado;
        ultimoTic = System.nanoTime();
        repaint();
    }

    /**
     * Dónde están las tres flechas, en coordenadas del lienzo: el tutorial las señala.
     *
     * @return su lugar
     */
    public Rectangle lugarDeLasFlechas() {
        Rectangle r = boton(Maniobra.values()[0]);
        for (Maniobra m : Maniobra.values()) {
            r = r.union(boton(m));
        }
        return r;
    }

    /**
     * Dónde está el tablero (el radar, el progreso y el combustible), en coordenadas del lienzo.
     *
     * @return su lugar
     */
    public Rectangle lugarDelTablero() {
        return new Rectangle(0, altoVista(), ancho(), ALTO_TABLERO);
    }

    /**
     * Qué hacer cuando el capitán maniobra (con el teclado o con un clic en una flecha).
     *
     * @param alManiobrar qué hacer con la maniobra
     */
    public void alManiobrar(Consumer<Maniobra> alManiobrar) {
        this.alManiobrar = alManiobrar;
    }

    /**
     * Qué hacer después de cada cuadro del vuelo (por ejemplo, revisar si ya llegó).
     *
     * @param alAvanzar lo que se hace
     */
    public void alAvanzar(Runnable alAvanzar) {
        this.alAvanzar = alAvanzar;
    }

    /**
     * De dónde sale el texto que se muestra mientras el avión está en tierra.
     *
     * @param textoEnTierra de dónde sale el texto
     */
    public void setTextoEnTierra(Supplier<String> textoEnTierra) {
        this.textoEnTierra = textoEnTierra;
    }

    private void tic() {
        long ahora = System.nanoTime();
        double dt = (ahora - ultimoTic) / 1e9;
        ultimoTic = ahora;
        if (vuelo.getEstado() == Estado.VOLANDO && !pausado) {
            vuelo.avanzar(dt);
            alAvanzar.run();
        }
        repaint();
    }

    /** Segundos desde que se creó el lienzo: para lo que se mueve siempre (nubes, aleteo, luces). */
    private double segundos() {
        return (System.nanoTime() - inicio) / 1e9;
    }

    // --- Geometría ---

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(ANCHO_MINIMO, ALTO_MINIMO);
    }

    private int ancho() {
        return Math.max(ANCHO_MINIMO, getWidth());
    }

    private int altoVista() {
        return Math.max(ALTO_MINIMO, getHeight()) - ALTO_TABLERO;
    }

    /** El rectángulo de la flecha de una maniobra, sobre la ventana. */
    private Rectangle boton(Maniobra m) {
        int total = 3 * ANCHO_BOTON + 2 * ENTRE_BOTONES;
        int x = (ancho() - total) / 2 + m.ordinal() * (ANCHO_BOTON + ENTRE_BOTONES);
        return new Rectangle(x, altoVista() - ALTO_BOTON - 16, ANCHO_BOTON, ALTO_BOTON);
    }

    // --- Dibujo ---

    @Override
    protected void dibujar(Graphics2D g2) {
        int w = ancho();
        int h = altoVista();
        dibujarVista(g2, w, h);
        dibujarCabina(g2, w, h);
        dibujarFlechas(g2, w, h);
        dibujarTablero(g2, w, h);
        if (vuelo.getEstado() == Estado.EN_TIERRA) {
            dibujarCartel(g2, w, h, "En tierra", textoEnTierra.get());
        } else if (vuelo.isEmergencia()) {
            // Se vació el tanque: la ventana en rojo y el cartel de la emergencia, con lo que cuesta
            conAlfa(g2, 0.22, () -> {
                g2.setColor(Tema.PELIGRO);
                g2.fillRect(0, 0, w, h);
            });
            String donde = "Se acabó el combustible a " + Dinero.numero(vuelo.getKmQueFaltaron()) + " km de "
                    + vuelo.getProximaParada() + (vuelo.getProximaParada().equals(vuelo.getDestino()) ? "."
                            : " (la escala hacia " + vuelo.getDestino() + ").");
            String copiloto = "El copiloto bajó en el aeropuerto más cercano.";
            String costo = "Aterrizar allí y atender a los pasajeros cuesta " + Dinero.corto(vuelo.getCostoEmergencia()) + ".";
            String sinAlerta = vuelo.getManiobrasSinAlerta() == 0 ? ""
                    : "Maniobras sin alerta: " + vuelo.getManiobrasSinAlerta() + " (" + Dinero.litros(vuelo.getLitrosDeManiobras())
                            + " de combustible).";
            dibujarCartel(g2, w, h, Tema.PELIGRO, "Aterrizaje de emergencia", donde, copiloto, costo, sinAlerta);
        } else if (vuelo.getEstado() == Estado.TERMINADO) {
            String esquivados = "Esquivaste " + vuelo.getEsquivados() + " de " + vuelo.getResueltos() + " obstáculos"
                    + (vuelo.getEsquivados() == 0 ? "." : " (tu mejor reacción: " + Dinero.decimal(vuelo.getMejorReaccion())
                            + " s de " + Dinero.decimal(vuelo.ventana()) + " s).");
            String copiloto = vuelo.getIntervenciones() == 0 ? "El copiloto no tuvo que intervenir."
                    : "El copiloto intervino " + vuelo.getIntervenciones() + (vuelo.getIntervenciones() == 1 ? " vez" : " veces")
                            + " y cobró " + Dinero.corto(vuelo.getCobrado()) + ".";
            String sinAlerta = vuelo.getManiobrasSinAlerta() == 0 ? ""
                    : "Maniobras sin alerta: " + vuelo.getManiobrasSinAlerta() + " (" + Dinero.litros(vuelo.getLitrosDeManiobras())
                            + " de combustible).";
            dibujarCartel(g2, w, h, "Aterrizaste en " + vuelo.getDestino(), esquivados, copiloto, sinAlerta);
        }
    }

    /** La ventana: cielo, tierra y obstáculos, ladeados según la última maniobra. */
    private void dibujarVista(Graphics2D g2, int w, int h) {
        double t = segundos();
        double ladeo = 0.012 * Math.sin(t * 0.7);
        double corre = 0;
        double baja = 3 * Math.sin(t * 1.1);
        double desde = vuelo.getTiempo() - vuelo.getCuandoManiobra();
        if (vuelo.getEstado() == Estado.VOLANDO && vuelo.getUltimaManiobra() != null && desde >= 0 && desde < DURACION_MANIOBRA) {
            double f = Math.sin(Math.PI * desde / DURACION_MANIOBRA);
            switch (vuelo.getUltimaManiobra()) {
                case IZQUIERDA -> {
                    ladeo += 0.16 * f;
                    corre += 46 * f;
                }
                case DERECHA -> {
                    ladeo -= 0.16 * f;
                    corre -= 46 * f;
                }
                default -> baja += 52 * f;
            }
        }
        // En el aterrizaje de emergencia, el avión queda bajando, con la nariz abajo y un ala caída
        if (vuelo.isEmergencia()) {
            ladeo += 0.07;
            baja -= h * 0.16;
        }
        // Si acaba de intervenir el copiloto, la cabina se sacude
        Suceso s = vuelo.getUltimoSuceso();
        double desdeSuceso = s == null ? 99 : vuelo.getTiempo() - s.cuando();
        if (vuelo.getEstado() == Estado.VOLANDO && s != null && s.resultado() != Resultado.ESQUIVADO && desdeSuceso < 0.5) {
            corre += 7 * Math.sin(t * 70) * (1 - desdeSuceso / 0.5);
        }

        Shape recorte = g2.getClip();
        g2.clipRect(0, 0, w, h);
        AffineTransform antes = g2.getTransform();
        double cx = w / 2.0 + corre;
        double y0 = h * HORIZONTE + baja;
        g2.rotate(ladeo, w / 2.0, y0);

        // El cielo y la tierra (más grandes que la ventana, para que al ladear no se vean los bordes)
        g2.setPaint(new GradientPaint(0, (float) (y0 - h), Tema.CIELO_ALTO, 0, (float) y0, Tema.CIELO_BAJO));
        g2.fillRect(-w, (int) (y0 - 2 * h), 3 * w, 2 * h);
        g2.setPaint(new GradientPaint(0, (float) y0, Tema.TIERRA_LEJOS, 0, (float) (y0 + h * 0.6), Tema.TIERRA_CERCA));
        g2.fillRect(-w, (int) y0, 3 * w, 2 * h);
        // Con pixel art: el cielo y la tierra de sus sprites, encima de los degradados y sin deformarse (ver
        // Sprites.paisaje), repetidos a lo ancho; lo que se destapa al ladear o al bajar se cubre estirando su fila del
        // borde. El cielo va del horizonte a lo alto de la ventana. La tierra, del mismo alto, va con su borde de abajo
        // al pie de la ventana, para que se vea lo de más cerca: lo que sube del horizonte se recorta
        Sprites.paisaje(g2, "vuelo/cielo", -w, y0 - h * HORIZONTE, 3 * w, h * HORIZONTE, 2 * h, 0);
        Shape sinTierra = g2.getClip();
        g2.clipRect(-w, (int) y0, 3 * w, 3 * h);
        boolean sueloPropio = Sprites.paisaje(g2, "vuelo/suelo", -w, y0 + h * (PIE_DE_VENTANA - 2 * HORIZONTE), 3 * w,
                h * HORIZONTE, 0, 2 * h);
        g2.setClip(sinTierra);

        // Nubes lejanas, que pasan despacio
        for (int i = 0; i < 6; i++) {
            double x = ((i * 0.23 + t * 0.006 * (1 + i % 3)) % 1.4 - 0.2) * w;
            double y = y0 - 26 - (i * 37) % 110;
            int ancho = 90 + (i * 29) % 70;
            if (!Sprites.imagen(g2, "vuelo/nube", (int) x, (int) y - 10, ancho, ancho / 3)) {
                conAlfa(g2, 0.75, () -> {
                    g2.setColor(Color.WHITE);
                    g2.fillOval((int) x, (int) y, ancho, 20);
                    g2.fillOval((int) x + ancho / 4, (int) y - 9, ancho / 2, 22);
                });
            }
        }

        // La tierra: franjas que vienen hacia el avión y líneas que salen del punto de fuga
        boolean volando = vuelo.getEstado() == Estado.VOLANDO;
        double fase = volando ? (t * 0.9) % 1 : 0.4;
        for (int k = 0; k < 8; k++) {
            double f = (k + fase) / 8;
            int y = (int) (y0 + f * f * h * 0.6);
            conAlfa(g2, (sueloPropio ? 0.5 : 1) * (0.10 + 0.25 * f), () -> {
                g2.setColor(Color.WHITE);
                g2.drawLine(-w, y, 2 * w, y);
            });
        }
        conAlfa(g2, sueloPropio ? 0 : 0.18, () -> {
            g2.setColor(Color.WHITE);
            for (int m = -4; m <= 4; m++) {
                g2.drawLine((int) cx, (int) y0, (int) (cx + m * w * 0.45), (int) (y0 + h * 0.6));
            }
        });

        // El obstáculo que acaba de pasar se va por su lado; los del radar, del más lejano al más cercano
        if (volando && s != null && desdeSuceso < DURACION_PASO) {
            double p = 1 + 1.6 * desdeSuceso / DURACION_PASO;
            double alfa = 1 - desdeSuceso / DURACION_PASO;
            conAlfa(g2, alfa, () -> dibujarObstaculo(g2, s.obstaculo(), p, cx, y0, w, h, t, false));
        }
        ColaCircular<Obstaculo> radar = vuelo.getRadar();
        for (int k = radar.longitud() - 1; k >= 0; k--) {
            Obstaculo o = radar.obtener(k);
            if (o.getTiempo() <= vuelo.segundosALaVista()) {
                double distancia = Math.max(0, o.getTiempo() / vuelo.segundosALaVista());
                double p = 0.12 / (0.12 + distancia);   // de lejos casi no crece; de cerca, de golpe
                dibujarObstaculo(g2, o, p, cx, y0, w, h, t, k == 0 && vuelo.enReaccion());
            }
        }
        g2.setTransform(antes);
        g2.setClip(recorte);
    }

    /**
     * Un obstáculo en perspectiva: p va de casi 0 (en el horizonte) a 1 (ya
     * encima); con p mayor que 1, ya pasó y se va saliendo de la ventana.
     */
    private void dibujarObstaculo(Graphics2D g2, Obstaculo o, double p, double cx, double y0, int w, int h, double t,
            boolean enReaccion) {
        int carril = o.getCarril() == Carril.IZQUIERDA ? -1 : o.getCarril() == Carril.DERECHA ? 1 : 0;
        double tam = p * h * 0.5;
        double x = cx + carril * (18 + p * w * 0.33);
        double y = y0 - 4 + p * 26 + (carril == 0 && p > 1 ? (p - 1) * h * 0.9 : 0);
        Stroke anterior = g2.getStroke();
        // Su sprite (obstaculos/ y su dibujo) o, si no hay, el dibujo de siempre; los obstáculos
        // nuevos de obstaculos.txt que todavía no tienen sprite se ven como una señal de peligro
        if (!Sprites.centrado(g2, "obstaculos/" + o.getTipo().dibujo(), x, y, tam, tam)) {
            switch (o.getTipo().dibujo()) {
                case "aves" -> dibujarAves(g2, x, y, tam, t);
                case "tormenta" -> dibujarTormenta(g2, x, y, tam, t);
                case "turbulencia" -> dibujarTurbulencia(g2, x, y, tam, t);
                case "otro_avion" -> dibujarOtroAvion(g2, x, y, tam, t);
                case "globo" -> dibujarGlobo(g2, x, y, tam);
                default -> dibujarSenal(g2, x, y, tam, t);
            }
        }
        if (enReaccion) {
            double pulso = 0.5 + 0.5 * Math.sin(t * 14);
            int r = (int) (tam * 0.62 + 6 * pulso);
            g2.setStroke(new BasicStroke(3f));
            g2.setColor(Tema.PELIGRO);
            g2.drawOval((int) x - r, (int) y - r, 2 * r, 2 * r);
        }
        g2.setStroke(anterior);
    }

    private void dibujarAves(Graphics2D g2, double x, double y, double tam, double t) {
        double[][] puestos = {{0, 0}, {-0.34, -0.16}, {0.34, -0.14}, {-0.2, 0.2}, {0.24, 0.22}};
        g2.setStroke(new BasicStroke((float) Math.max(1.5, tam / 26), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Tema.TEXTO);
        for (int i = 0; i < puestos.length; i++) {
            double bx = x + puestos[i][0] * tam;
            double by = y + puestos[i][1] * tam;
            double ala = tam * 0.16;
            double aleteo = Math.sin(t * 11 + i * 1.7) * ala * 0.55;
            Path2D ave = new Path2D.Double();
            ave.moveTo(bx - ala, by - aleteo);
            ave.quadTo(bx - ala / 2, by - ala * 0.5 - aleteo, bx, by);
            ave.quadTo(bx + ala / 2, by - ala * 0.5 - aleteo, bx + ala, by - aleteo);
            g2.draw(ave);
        }
    }

    private void dibujarTormenta(Graphics2D g2, double x, double y, double tam, double t) {
        g2.setColor(Tema.TORMENTA);
        double[][] bolas = {{-0.3, 0.02, 0.36}, {0.02, -0.14, 0.46}, {0.3, 0.04, 0.34}, {0, 0.1, 0.5}};
        for (double[] b : bolas) {
            int d = (int) (b[2] * tam);
            g2.fillOval((int) (x + b[0] * tam) - d / 2, (int) (y + b[1] * tam) - d / 2, d, (int) (d * 0.8));
        }
        if (Math.sin(t * 9) > 0.2) {
            Polygon rayo = new Polygon();
            double[][] puntos = {{0.02, 0.2}, {-0.1, 0.42}, {0, 0.42}, {-0.08, 0.66}, {0.14, 0.36}, {0.04, 0.36}, {0.12, 0.2}};
            for (double[] punto : puntos) {
                rayo.addPoint((int) (x + punto[0] * tam), (int) (y + punto[1] * tam));
            }
            g2.setColor(Tema.ADVERTENCIA);
            g2.fillPolygon(rayo);
        }
    }

    private void dibujarTurbulencia(Graphics2D g2, double x, double y, double tam, double t) {
        g2.setStroke(new BasicStroke((float) Math.max(1.5, tam / 22), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 4; i++) {
            double ly = y + (i - 1.5) * tam * 0.2;
            double largo = tam * (0.5 - 0.06 * Math.abs(i - 1.5));
            double onda = tam * 0.09;
            double corre = Math.sin(t * 6 + i) * tam * 0.07;
            Path2D linea = new Path2D.Double();
            linea.moveTo(x - largo + corre, ly);
            linea.curveTo(x - largo / 2 + corre, ly - onda, x - largo / 4 + corre, ly + onda, x + corre, ly);
            linea.curveTo(x + largo / 4 + corre, ly - onda, x + largo / 2 + corre, ly + onda, x + largo + corre, ly);
            g2.setColor(i % 2 == 0 ? Color.WHITE : Tema.TEXTO_SUAVE);
            g2.draw(linea);
        }
    }

    /** Otro avión, de frente: el fuselaje, las alas, la cola y una luz que parpadea. */
    private void dibujarOtroAvion(Graphics2D g2, double x, double y, double tam, double t) {
        g2.setColor(Tema.MENU_FONDO);
        int ala = (int) (tam * 0.55);
        int grosor = (int) Math.max(2, tam * 0.05);
        g2.fillRoundRect((int) x - ala, (int) y - grosor / 2, 2 * ala, grosor, grosor, grosor);
        int cuerpo = (int) Math.max(4, tam * 0.2);
        g2.fillOval((int) x - cuerpo / 2, (int) y - cuerpo / 2, cuerpo, cuerpo);
        g2.fillRect((int) x - grosor / 2, (int) (y - tam * 0.26), grosor, (int) (tam * 0.2));
        int motor = (int) Math.max(3, tam * 0.09);
        g2.fillOval((int) (x - tam * 0.3) - motor / 2, (int) y, motor, motor);
        g2.fillOval((int) (x + tam * 0.3) - motor / 2, (int) y, motor, motor);
        g2.setColor(Tema.MENU_TEXTO);
        int cabina = (int) Math.max(2, cuerpo * 0.5);
        g2.fillArc((int) x - cabina / 2, (int) y - cabina / 2 - 1, cabina, cabina, 0, 180);
        if (Math.sin(t * 8) > 0) {
            int luz = (int) Math.max(3, tam * 0.05);
            g2.setColor(Tema.PELIGRO);
            g2.fillOval((int) x - ala - luz / 2, (int) y - luz / 2, luz, luz);
            g2.setColor(Tema.EXITO);
            g2.fillOval((int) x + ala - luz / 2, (int) y - luz / 2, luz, luz);
        }
    }

    private void dibujarGlobo(Graphics2D g2, double x, double y, double tam) {
        int anchoGlobo = (int) (tam * 0.56);
        int altoGlobo = (int) (tam * 0.66);
        int arriba = (int) (y - tam * 0.42);
        g2.setColor(Tema.ACENTO);
        g2.fillOval((int) x - anchoGlobo / 2, arriba, anchoGlobo, altoGlobo);
        g2.setColor(Tema.PELIGRO);
        g2.fillOval((int) x - anchoGlobo / 6, arriba, anchoGlobo / 3, altoGlobo);
        int canasta = (int) Math.max(4, tam * 0.14);
        int yCanasta = (int) (y + tam * 0.34);
        g2.setColor(Tema.MENU_FONDO);
        g2.drawLine((int) x - anchoGlobo / 4, arriba + altoGlobo - 4, (int) x - canasta / 2, yCanasta);
        g2.drawLine((int) x + anchoGlobo / 4, arriba + altoGlobo - 4, (int) x + canasta / 2, yCanasta);
        g2.fillRect((int) x - canasta / 2, yCanasta, canasta, (int) (canasta * 0.8));
    }

    /** Un obstáculo sin dibujo propio ni sprite: un triángulo de peligro que late. */
    private void dibujarSenal(Graphics2D g2, double x, double y, double tam, double t) {
        double lado = tam * (0.62 + 0.04 * Math.sin(t * 6));
        int arriba = (int) (y - lado * 0.5);
        int abajo = (int) (y + lado * 0.38);
        Polygon triangulo = new Polygon(new int[] {(int) x, (int) (x + lado / 2), (int) (x - lado / 2)},
                new int[] {arriba, abajo, abajo}, 3);
        g2.setColor(Tema.ADVERTENCIA);
        g2.fillPolygon(triangulo);
        g2.setStroke(new BasicStroke((float) Math.max(1.5, tam / 30), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Tema.MENU_FONDO);
        g2.drawPolygon(triangulo);
        int grosor = (int) Math.max(2, lado * 0.08);
        g2.fillRect((int) x - grosor / 2, (int) (arriba + lado * 0.3), grosor, (int) (lado * 0.3));
        g2.fillRect((int) x - grosor / 2, (int) (abajo - lado * 0.17), grosor, grosor);
    }

    /** El marco de la cabina (los parales de la ventana) y los carteles de lo que acaba de pasar. */
    private void dibujarCabina(Graphics2D g2, int w, int h) {
        if (!Sprites.imagen(g2, "vuelo/cabina", 0, 0, w, h)) {
            g2.setColor(Tema.MENU_FONDO);
            g2.fillPolygon(new int[] {0, (int) (w * 0.06), (int) (w * 0.025), 0}, new int[] {0, 0, h, h}, 4);
            g2.fillPolygon(new int[] {w, (int) (w * 0.94), (int) (w * 0.975), w}, new int[] {0, 0, h, h}, 4);
            g2.fillRect(0, 0, w, 8);
        }

        if (vuelo.getEstado() != Estado.VOLANDO) {
            return;
        }
        // Mientras dura la habilidad del copiloto, la ventana se enmarca en dorado
        if (vuelo.isHabilidadActiva()) {
            double pulso = 0.55 + 0.25 * Math.sin(segundos() * 5);
            conAlfa(g2, pulso, () -> {
                Stroke antes = g2.getStroke();
                g2.setStroke(new BasicStroke(6f));
                g2.setColor(Tema.JUEGO_ORO);
                g2.drawRect(3, 3, w - 6, h - 6);
                g2.setStroke(antes);
            });
        }
        // La regla, siempre a la vista
        g2.setFont(Tema.PEQUENA);
        String regla = "Si viene por un lado, gira al otro (← →). Si viene de frente, sube (↑).";
        int anchoRegla = g2.getFontMetrics().stringWidth(regla) + 24;
        conAlfa(g2, 0.6, () -> {
            g2.setColor(Tema.MENU_FONDO);
            g2.fillRoundRect((w - anchoRegla) / 2, 16, anchoRegla, 24, 12, 12);
        });
        g2.setColor(Color.WHITE);
        dibujarTextoCentrado(g2, regla, w / 2, 28);

        // Lo que acaba de pasar: esquivado (con el tiempo de reacción), el copiloto al mando o una maniobra sin alerta
        Suceso s = vuelo.getUltimoSuceso();
        double desde = s == null ? 99 : vuelo.getTiempo() - s.cuando();
        double desdeSinAlerta = vuelo.getTiempo() - vuelo.getCuandoSinAlerta();
        double desdeHabilidad = vuelo.getTiempo() - vuelo.getCuandoHabilidad();
        if (desdeHabilidad < 2 * DURACION_AVISO && desdeHabilidad <= desde && desdeHabilidad <= desdeSinAlerta) {
            // Se acaba de activar la habilidad del copiloto
            String texto = "¡" + vuelo.getCopiloto().poder() + "! " + vuelo.getCopiloto().nombre() + " te ayuda por "
                    + Math.round(vuelo.getHabilidad().segundos()) + " s";
            g2.setFont(Tema.SUBTITULO);
            int anchoTexto = g2.getFontMetrics().stringWidth(texto) + 32;
            g2.setColor(Tema.JUEGO_ORO);
            g2.fillRoundRect((w - anchoTexto) / 2, 50, anchoTexto, 34, 12, 12);
            g2.setColor(Tema.TEXTO);
            dibujarTextoCentrado(g2, texto, w / 2, 67);
        } else if (desdeSinAlerta < DURACION_AVISO && desdeSinAlerta <= desde) {
            String texto = "Maniobra sin alerta: " + Dinero.litros(vuelo.getLitrosPorManiobra()) + " de combustible";
            g2.setFont(Tema.SUBTITULO);
            int anchoTexto = g2.getFontMetrics().stringWidth(texto) + 32;
            g2.setColor(Tema.ADVERTENCIA);
            g2.fillRoundRect((w - anchoTexto) / 2, 50, anchoTexto, 34, 12, 12);
            g2.setColor(Color.WHITE);
            dibujarTextoCentrado(g2, texto, w / 2, 67);
        } else if (s != null && desde < DURACION_AVISO) {
            boolean bien = s.resultado() == Resultado.ESQUIVADO;
            if (!bien) {
                conAlfa(g2, 0.28 * (1 - desde / DURACION_AVISO), () -> {
                    g2.setColor(Tema.PELIGRO);
                    g2.fillRect(0, 0, w, h);
                });
            }
            // Lo que cobra: nada si lo dejó gratis o si el obstáculo volvió al final del radar (por su habilidad)
            String cobro = s.cobro() > 0 ? Dinero.corto(s.cobro())
                    : vuelo.getHabilidad() == Habilidad.RECUPERACION ? "vuelve al final del radar" : "no lo cobra";
            String texto = bien ? "¡Esquivado! Reacción: " + Dinero.decimal(s.reaccion()) + " s"
                    : s.resultado() == Resultado.TARDE ? "¡Tarde! El copiloto toma el control (" + cobro + ")"
                    : "¡Por ahí no! Era " + Maniobra.para(s.obstaculo().getCarril()) + ": corrige el copiloto"
                            + (s.cobro() > 0 ? "" : " (" + cobro + ")");
            g2.setFont(Tema.SUBTITULO);
            int anchoTexto = g2.getFontMetrics().stringWidth(texto) + 32;
            g2.setColor(bien ? Tema.EXITO : Tema.PELIGRO);
            g2.fillRoundRect((w - anchoTexto) / 2, 50, anchoTexto, 34, 12, 12);
            g2.setColor(Color.WHITE);
            dibujarTextoCentrado(g2, texto, w / 2, 67);
        }
    }

    /** Las tres flechas de maniobra y, encima, la barra del tiempo que queda para reaccionar. */
    private void dibujarFlechas(Graphics2D g2, int w, int h) {
        if (vuelo.getEstado() != Estado.VOLANDO) {
            return;
        }
        boolean activo = vuelo.enReaccion();
        Suceso s = vuelo.getUltimoSuceso();
        double desde = s == null ? 99 : vuelo.getTiempo() - s.cuando();
        String[] simbolos = {"←", "↑", "→"};
        String[] nombres = {"izquierda", "subir", "derecha"};
        for (Maniobra m : Maniobra.values()) {
            Rectangle r = boton(m);
            Color fondo = activo ? Tema.PRIMARIO : Tema.MENU_FONDO;
            // Un momento después de resolver: en verde la que era, en rojo la que se pulsó mal
            if (s != null && desde < 0.5) {
                if (m == Maniobra.para(s.obstaculo().getCarril())) {
                    fondo = Tema.EXITO;
                } else if (m == s.hecha() && s.resultado() == Resultado.EQUIVOCADA) {
                    fondo = Tema.PELIGRO;
                }
            }
            // Y en naranja la que se pulsó sin alerta
            if (vuelo.getTiempo() - vuelo.getCuandoSinAlerta() < 0.5 && m == vuelo.getUltimaManiobra()) {
                fondo = Tema.ADVERTENCIA;
            }
            Color color = fondo;
            // Con pixel art: la flecha encendida o apagada (los colores de lo que acaba de pasar van encima, tenues)
            boolean conSprite = Sprites.marco(g2, activo ? "vuelo/flecha_activa" : "vuelo/flecha", r.x, r.y, r.width, r.height);
            double alfa = conSprite ? (color == Tema.MENU_FONDO || color == Tema.PRIMARIO ? 0 : 0.55)
                    : activo || color != Tema.MENU_FONDO ? 0.95 : 0.5;
            conAlfa(g2, alfa, () -> {
                g2.setColor(color);
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            });
            if (activo && !conSprite) {
                g2.setColor(Color.WHITE);
                g2.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            }
            g2.setColor(activo ? Color.WHITE : Tema.MENU_TEXTO_SUAVE);
            g2.setFont(Tema.TITULO);
            dibujarTextoCentrado(g2, simbolos[m.ordinal()], r.x + r.width / 2, r.y + 19);
            g2.setFont(Tema.DIMINUTA);
            dibujarTextoCentrado(g2, nombres[m.ordinal()], r.x + r.width / 2, r.y + 39);
        }

        // La barra del tiempo de reacción
        Rectangle primero = boton(Maniobra.IZQUIERDA);
        int total = 3 * ANCHO_BOTON + 2 * ENTRE_BOTONES;
        int y = primero.y - 30;
        String texto;
        if (activo) {
            double queda = vuelo.ventanaRestante();
            conAlfa(g2, 0.6, () -> {
                g2.setColor(Tema.MENU_FONDO);
                g2.fillRoundRect(primero.x, y + 14, total, 10, 8, 8);
            });
            g2.setColor(queda > 0.5 ? Tema.EXITO : queda > 0.25 ? Tema.ADVERTENCIA : Tema.PELIGRO);
            g2.fillRoundRect(primero.x, y + 14, (int) (total * queda), 10, 8, 8);
            texto = "¡ESQUIVA!";
        } else if (!vuelo.getRadar().esVacia() && vuelo.getRadar().frente().getTiempo() <= vuelo.segundosALaVista()) {
            texto = "Se acerca: espera a que se enciendan las flechas (antes gasta combustible)";
        } else {
            texto = "";
        }
        if (!texto.isEmpty()) {
            g2.setFont(activo ? Tema.NEGRITA : Tema.PEQUENA);
            int anchoTexto = g2.getFontMetrics().stringWidth(texto) + 20;
            conAlfa(g2, 0.6, () -> {
                g2.setColor(activo ? Tema.PELIGRO : Tema.MENU_FONDO);
                g2.fillRoundRect((w - anchoTexto) / 2, y - 12, anchoTexto, 22, 10, 10);
            });
            g2.setColor(Color.WHITE);
            dibujarTextoCentrado(g2, texto, w / 2, y - 1);
        }
    }

    // --- El tablero ---

    private void dibujarTablero(Graphics2D g2, int w, int h) {
        if (!Sprites.fondo(g2, "vuelo/tablero", 0, h, w, ALTO_TABLERO)) {
            g2.setColor(Tema.MENU_FONDO);
            g2.fillRect(0, h, w, ALTO_TABLERO);
        }
        g2.setColor(Tema.MENU_SELECCION);
        g2.fillRect(0, h, w, 4);

        int xRadar = (int) (w * 0.53);
        int xDerecha = (int) (w * 0.65);
        dibujarCopiloto(g2, 16, h + 16, xRadar - 86 - 16);
        dibujarRadar(g2, xRadar, h + 96);
        dibujarIndicadores(g2, xDerecha, h + 14, w - 16 - xDerecha);
    }

    /** El retrato del copiloto y, a su derecha, lo que dice. */
    private void dibujarCopiloto(Graphics2D g2, int x, int y, int ancho) {
        Gesto gesto = vuelo.getGesto();
        // El retrato del copiloto de esta jornada, según el gesto (ver RetratoCopiloto)
        Copiloto copiloto = vuelo.getCopiloto();
        BufferedImage sprite = RetratoCopiloto.sprite(copiloto.dibujo(), gesto);
        Color aro = switch (gesto) {
            case HABLA -> Tema.PRIMARIO;
            case ALERTA -> Tema.ADVERTENCIA;
            case INTERVIENE -> Tema.PELIGRO;
            default -> Tema.MENU_TEXTO_SUAVE;
        };
        g2.setColor(Tema.MENU_SELECCION);
        g2.fillRoundRect(x, y, RETRATO, RETRATO, 12, 12);
        // Con el control del avión, el retrato tiembla un poco
        int tiembla = gesto == Gesto.INTERVIENE ? (int) Math.round(2 * Math.sin(segundos() * 40)) : 0;
        if (sprite != null) {
            Shape recorte = g2.getClip();
            g2.clip(new RoundRectangle2D.Double(x, y, RETRATO, RETRATO, 12, 12));
            dibujarSprite(g2, sprite, x + tiembla, y, RETRATO, RETRATO, "", Tema.MENU_SELECCION);
            g2.setClip(recorte);
        } else {
            RetratoCopiloto.dibujar(g2, copiloto.dibujo(), x + tiembla, y, gesto, segundos());
        }
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(aro);
        g2.drawRoundRect(x, y, RETRATO, RETRATO, 12, 12);
        g2.setStroke(anterior);
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.MENU_TEXTO_SUAVE);
        dibujarTextoCentrado(g2, gesto == Gesto.INTERVIENE ? "COPILOTO AL MANDO" : copiloto.nombre().toUpperCase(),
                x + RETRATO / 2, y + RETRATO + 12);

        // El globo de lo que dice
        int xGlobo = x + RETRATO + 16;
        int anchoGlobo = ancho - RETRATO - 16;
        dibujarHabilidad(g2, xGlobo, y + RETRATO + 6, anchoGlobo);
        String mensaje = vuelo.getMensaje();
        g2.setColor(mensaje.isEmpty() ? Tema.MENU_SELECCION : Tema.PANEL);
        g2.fillRoundRect(xGlobo, y, anchoGlobo, RETRATO, 14, 14);
        g2.fillPolygon(new int[] {xGlobo - 9, xGlobo + 1, xGlobo + 1}, new int[] {y + 30, y + 22, y + 38}, 3);
        if (mensaje.isEmpty()) {
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.MENU_TEXTO_SUAVE);
            dibujarTextoCentrado(g2, "...", xGlobo + anchoGlobo / 2, y + RETRATO / 2);
            return;
        }
        // Si no cabe en cinco renglones (por ejemplo, al llegar con maniobras sin alerta), va en letra más pequeña
        g2.setFont(Tema.PEQUENA);
        Arreglo<String> lineas = envolver(mensaje, g2.getFontMetrics(), anchoGlobo - 24);
        int entre = 16;
        if (lineas.longitud() > 5) {
            g2.setFont(Tema.DIMINUTA);
            lineas = envolver(mensaje, g2.getFontMetrics(), anchoGlobo - 24);
            entre = 13;
        }
        g2.setColor(Tema.TEXTO);
        int yLinea = y + (lineas.longitud() > 6 ? 15 : 20);
        for (int k = 0; k < lineas.longitud(); k++) {
            g2.drawString(lineas.obtener(k), xGlobo + 12, yLinea + k * entre);
        }
    }

    /**
     * Debajo del globo, la habilidad del copiloto: apagada mientras no se
     * activa, con la barra de lo que le queda mientras dura, y marcada al
     * terminar.
     */
    private void dibujarHabilidad(Graphics2D g2, int x, int y, int ancho) {
        if (vuelo.getEstado() == Estado.EN_TIERRA) {
            return;
        }
        Copiloto copiloto = vuelo.getCopiloto();
        boolean activa = vuelo.isHabilidadActiva();
        String texto = activa ? copiloto.poder() + ": " + Math.max(1, (int) Math.ceil(vuelo.getSegundosDeHabilidad())) + " s"
                : vuelo.isHabilidadUsada() ? copiloto.poder() + ": ya la usó en este vuelo"
                : "Habilidad: " + copiloto.poder() + " (en algún momento del vuelo)";
        int alto = 22;
        g2.setColor(Tema.MENU_SELECCION);
        g2.fillRoundRect(x, y, ancho, alto, alto, alto);
        if (activa) {
            g2.setColor(Tema.JUEGO_ORO);
            g2.fillRoundRect(x, y, (int) Math.max(alto, ancho * vuelo.habilidadRestante()), alto, alto, alto);
        }
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(activa ? Tema.TEXTO : Tema.MENU_TEXTO_SUAVE);
        FontMetrics fm = g2.getFontMetrics();
        while (fm.stringWidth(texto) > ancho - 20 && texto.length() > 4) {
            texto = texto.substring(0, texto.length() - 2).trim() + "…";
        }
        g2.drawString(texto, x + 10, y + (alto + fm.getAscent() - fm.getDescent()) / 2);
    }

    /** Parte un texto en renglones que quepan en un ancho, sin cortar palabras. */
    private static Arreglo<String> envolver(String texto, FontMetrics fm, int ancho) {
        Arreglo<String> lineas = new Arreglo<>();
        StringBuilder linea = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String prueba = linea.length() == 0 ? palabra : linea + " " + palabra;
            if (fm.stringWidth(prueba) > ancho && linea.length() > 0) {
                lineas.agregar(linea.toString());
                linea = new StringBuilder(palabra);
            } else {
                linea = new StringBuilder(prueba);
            }
        }
        lineas.agregar(linea.toString());
        return lineas;
    }

    /**
     * El radar: la cola circular como un anillo. Cada casilla del arreglo es
     * un círculo con el número del obstáculo que guarda; por fuera, dónde
     * están el frente (el próximo en llegar) y el final (donde entra el siguiente).
     */
    private void dibujarRadar(Graphics2D g2, int cx, int cy) {
        ColaCircular<Obstaculo> radar = vuelo.getRadar();
        int n = radar.capacidad();
        int radio = 44;
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.MENU_TEXTO_SUAVE);
        dibujarTextoCentrado(g2, "RADAR · COLA CIRCULAR", cx, cy - 82);

        Stroke anterior = g2.getStroke();
        g2.setColor(Tema.MENU_SELECCION);
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(cx - radio, cy - radio, 2 * radio, 2 * radio);
        g2.setStroke(anterior);
        boolean volando = vuelo.getEstado() == Estado.VOLANDO;
        for (int k = 0; k < n; k++) {
            double angulo = -Math.PI / 2 + k * 2 * Math.PI / n;
            int x = cx + (int) Math.round(radio * Math.cos(angulo));
            int y = cy + (int) Math.round(radio * Math.sin(angulo));
            Obstaculo o = radar.enCasilla(k);
            boolean esFrente = o != null && k == radar.casillaFrente();
            g2.setColor(o == null ? Tema.MENU_SELECCION : esFrente ? (vuelo.enReaccion() ? Tema.PELIGRO : Tema.ADVERTENCIA)
                    : Tema.PRIMARIO);
            g2.fillOval(x - 13, y - 13, 26, 26);
            g2.setColor(Tema.MENU_FONDO);
            g2.drawOval(x - 13, y - 13, 26, 26);
            if (o != null) {
                g2.setFont(Tema.PEQUENA_NEGRITA);
                g2.setColor(Color.WHITE);
                dibujarTextoCentrado(g2, String.valueOf(o.getNumero()), x, y);
            }
            // Por fuera del anillo: el frente y el final
            boolean frente = volando && k == radar.casillaFrente();
            boolean fin = volando && k == radar.casillaFinal();
            if (frente || fin) {
                int xe = cx + (int) Math.round((radio + 30) * Math.cos(angulo));
                int ye = cy + (int) Math.round((radio + 24) * Math.sin(angulo));
                g2.setFont(Tema.DIMINUTA);
                String texto = frente && fin ? (radar.esVacia() ? "frente = final" : "frente = final (llena)")
                        : frente ? "frente" : "final";
                g2.setColor(frente ? Tema.ADVERTENCIA : Tema.EXITO);
                dibujarTextoCentrado(g2, texto, xe, ye);
            }
        }
        g2.setFont(Tema.NEGRITA);
        g2.setColor(radar.esLlena() ? Tema.PELIGRO : Color.WHITE);
        dibujarTextoCentrado(g2, radar.longitud() + " / " + n, cx, cy - 4);
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.MENU_TEXTO_SUAVE);
        dibujarTextoCentrado(g2, radar.esLlena() ? "LLENA" : radar.esVacia() ? "vacía" : "en cola", cx, cy + 10);
    }

    /** A la derecha del tablero: el progreso del vuelo, el combustible, las alertas y la cuenta de obstáculos. */
    private void dibujarIndicadores(Graphics2D g2, int x, int y, int ancho) {
        boolean enTierra = vuelo.getEstado() == Estado.EN_TIERRA;
        double parpadeo = Math.sin(segundos() * 9) > 0 ? 1 : 0.45;

        // El progreso del vuelo
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.MENU_TEXTO_SUAVE);
        double progreso = enTierra ? 0 : vuelo.progreso();
        Ruta ruta = vuelo.getRuta();
        String destino = enTierra || ruta == null ? "Bogotá → destino"
                : ruta.esDirecta() ? "Bogotá → " + vuelo.getDestino() : ruta.codigos();
        String porcentaje = enTierra ? "" : vuelo.isEmergencia()
                ? Math.round(progreso * 100) + " %  ·  bajó a " + Dinero.numero(vuelo.getKmQueFaltaron()) + " km"
                : Math.round(progreso * 100) + " %  ·  faltan " + Math.round(vuelo.getSegundosQueFaltan()) + " s";
        // Con una ruta larga no cabe todo: primero se quita «PROGRESO», y si aún no cabe, va solo la próxima parada
        FontMetrics fm = g2.getFontMetrics();
        int cabe = ancho - fm.stringWidth(porcentaje) - 10;
        String izquierda = "PROGRESO · " + destino;
        if (fm.stringWidth(izquierda) > cabe) {
            izquierda = destino;
        }
        if (fm.stringWidth(izquierda) > cabe && ruta != null) {
            izquierda = "→ " + codigoDe(vuelo.getProximaParada());
        }
        g2.drawString(izquierda, x, y + 8);
        g2.drawString(porcentaje, x + ancho - fm.stringWidth(porcentaje), y + 8);
        g2.setColor(Tema.MENU_SELECCION);
        g2.fillRoundRect(x, y + 14, ancho, 10, 8, 8);
        g2.setColor(Tema.PRIMARIO);
        g2.fillRoundRect(x, y + 14, (int) (ancho * progreso), 10, 8, 8);
        // Las escalas: una raya donde termina cada tramo (menos el último)
        if (!enTierra && ruta != null) {
            g2.setColor(Color.WHITE);
            for (int i = 0; i < ruta.tramos() - 1; i++) {
                int xEscala = x + (int) Math.round(ancho * vuelo.finDeTramo(i));
                g2.fillRect(xEscala - 1, y + 12, 2, 14);
            }
        }
        int xAvion = x + (int) (ancho * progreso);
        if (Aviones.haySprite(vuelo.getModelo())) {
            Aviones.dibujar(g2, vuelo.getModelo(), xAvion, y + 18, ANCHO_AVION);
        } else {
            g2.setColor(Color.WHITE);
            g2.fillPolygon(new int[] {xAvion - 7, xAvion + 5, xAvion - 7}, new int[] {y + 11, y + 19, y + 27}, 3);
        }

        // El combustible, con la reserva marcada
        int yC = y + 44;
        int cargados = Math.max(1, vuelo.getLitrosCargados());
        int ahora = enTierra ? 0 : vuelo.litrosAhora();
        g2.setFont(Tema.DIMINUTA);
        g2.setColor(Tema.MENU_TEXTO_SUAVE);
        String litros = "";
        if (!enTierra) {
            boolean conEscalas = ruta != null && !ruta.esDirecta();
            litros = vuelo.isEmergencia() ? "0 L  ·  tanque vacío"
                    : Dinero.litros(ahora) + "  ·  " + (vuelo.litrosAlLlegar() >= 0
                            ? (conEscalas ? "a " + codigoDe(vuelo.getProximaParada()) + ": " : "llegas con ")
                                    + Dinero.litros(vuelo.litrosAlLlegar())
                            : "faltan " + Dinero.litros(-vuelo.litrosAlLlegar()));
        }
        // La etiqueta, solo si no la tapan los litros
        if (fm.stringWidth("COMBUSTIBLE") + 10 + fm.stringWidth(litros) <= ancho) {
            g2.drawString("COMBUSTIBLE", x, yC + 8);
        }
        if (!enTierra) {
            g2.setColor(vuelo.alertaCombustible() ? Tema.PELIGRO : vuelo.alertaReserva() ? Tema.ADVERTENCIA : Tema.MENU_TEXTO_SUAVE);
            g2.drawString(litros, x + ancho - fm.stringWidth(litros), yC + 8);
        }
        g2.setColor(Tema.MENU_SELECCION);
        g2.fillRoundRect(x, yC + 14, ancho, 10, 8, 8);
        if (!enTierra) {
            g2.setColor(vuelo.alertaCombustible() ? Tema.PELIGRO : vuelo.alertaReserva() ? Tema.ADVERTENCIA : Tema.EXITO);
            g2.fillRoundRect(x, yC + 14, (int) (ancho * Math.min(1.0, ahora / (double) cargados)), 10, 8, 8);
            int xReserva = x + (int) (ancho * Math.min(1.0, vuelo.getLitrosDeReserva() / (double) cargados));
            g2.setColor(Color.WHITE);
            g2.fillRect(xReserva - 1, yC + 11, 2, 16);
            g2.setColor(Tema.MENU_TEXTO_SUAVE);
            g2.drawString("reserva", Math.min(xReserva + 4, x + ancho - 40), yC + 37);
        }

        // Las luces de alerta
        int yA = y + 88;
        int anchoLuz = (ancho - 8) / 2;
        ColaCircular<Obstaculo> radar = vuelo.getRadar();
        boolean seVe = !enTierra && !radar.esVacia() && radar.frente().getTiempo() <= vuelo.segundosALaVista();
        dibujarLuz(g2, x, yA, anchoLuz, "OBSTÁCULO", vuelo.enReaccion() ? Tema.PELIGRO : seVe ? Tema.ADVERTENCIA : null,
                vuelo.enReaccion() ? parpadeo : 1);
        dibujarLuz(g2, x + anchoLuz + 8, yA, anchoLuz, "RADAR LLENO", vuelo.alertaRadarLleno() ? Tema.ADVERTENCIA : null, parpadeo);
        dibujarLuz(g2, x, yA + 24, anchoLuz, "RESERVA", vuelo.alertaReserva() && !vuelo.alertaCombustible()
                ? Tema.ADVERTENCIA : null, 1);
        dibujarLuz(g2, x + anchoLuz + 8, yA + 24, anchoLuz, "SIN COMBUSTIBLE", vuelo.alertaCombustible() ? Tema.PELIGRO : null,
                parpadeo);

        // La cuenta, en dos renglones
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.MENU_TEXTO);
        String cuenta = enTierra ? "Esquivados: –  ·  Copiloto: –"
                : "Esquivados: " + vuelo.getEsquivados() + " de " + vuelo.getResueltos() + "  ·  Copiloto: "
                        + vuelo.getIntervenciones() + (vuelo.getIntervenciones() > 0
                                ? " (" + Dinero.corto(vuelo.getCobrado()) + ")" : "");
        g2.drawString(cuenta, x, y + 147);
        g2.setColor(!enTierra && vuelo.getManiobrasSinAlerta() > 0 ? Tema.ADVERTENCIA : Tema.MENU_TEXTO_SUAVE);
        g2.drawString(enTierra ? "Sin alerta: –"
                : "Sin alerta: " + vuelo.getManiobrasSinAlerta()
                        + (vuelo.getManiobrasSinAlerta() > 0 ? " (" + Dinero.litros(vuelo.getLitrosDeManiobras()) + ")" : ""), x, y + 163);
    }

    /** El código de una parada de la ruta (para que quepa en el tablero), o la ciudad si no tiene. */
    private String codigoDe(String ciudad) {
        Ruta ruta = vuelo.getRuta();
        for (int i = 0; ruta != null && i < ruta.cantidadParadas(); i++) {
            if (ruta.parada(i).ciudad().equals(ciudad) && !ruta.parada(i).codigo().isEmpty()) {
                return ruta.parada(i).codigo();
            }
        }
        return ciudad;
    }

    /** Una luz del tablero: apagada (color null) o encendida de un color. */
    private void dibujarLuz(Graphics2D g2, int x, int y, int ancho, String texto, Color color, double brillo) {
        if (color == null) {
            g2.setColor(Tema.MENU_SELECCION);
            g2.fillRoundRect(x, y, ancho, 20, 8, 8);
            g2.setColor(Tema.MENU_TEXTO_SUAVE);
        } else {
            conAlfa(g2, brillo, () -> {
                g2.setColor(color);
                g2.fillRoundRect(x, y, ancho, 20, 8, 8);
            });
            g2.setColor(Color.WHITE);
        }
        g2.setFont(Tema.DIMINUTA);
        dibujarTextoCentrado(g2, texto, x + ancho / 2, y + 10);
    }

    /** Un cartel en medio de la ventana: en tierra, o al aterrizar con el resumen del vuelo (los renglones vacíos no van). */
    private void dibujarCartel(Graphics2D g2, int w, int h, String titulo, String... lineas) {
        dibujarCartel(g2, w, h, null, titulo, lineas);
    }

    /** El mismo cartel, con un borde del color dado (null: sin borde) y el título de ese color. */
    private void dibujarCartel(Graphics2D g2, int w, int h, Color color, String titulo, String... lineas) {
        g2.setFont(Tema.NORMAL);
        FontMetrics fm = g2.getFontMetrics();
        int masAncha = 0;
        int cuantas = 0;
        for (String linea : lineas) {
            if (!linea.isEmpty()) {
                masAncha = Math.max(masAncha, fm.stringWidth(linea));
                cuantas++;
            }
        }
        int ancho = Math.min(w - 120, Math.max(360, masAncha + 48));
        int alto = 72 + 24 * cuantas;
        int x = (w - ancho) / 2;
        int y = (h - alto) / 2 - 10;
        conAlfa(g2, 0.9, () -> {
            g2.setColor(Tema.MENU_FONDO);
            g2.fillRoundRect(x, y, ancho, alto, 16, 16);
        });
        if (color != null) {
            Stroke anterior = g2.getStroke();
            g2.setStroke(new BasicStroke(3f));
            g2.setColor(color);
            g2.drawRoundRect(x, y, ancho, alto, 16, 16);
            g2.setStroke(anterior);
        }
        g2.setFont(Tema.TITULO);
        g2.setColor(color != null ? color : Color.WHITE);
        dibujarTextoCentrado(g2, titulo, w / 2, y + 30);
        g2.setFont(Tema.NORMAL);
        int yLinea = y + 62;
        for (String linea : lineas) {
            if (!linea.isEmpty()) {
                g2.setColor(linea.startsWith("Maniobras sin alerta") ? Tema.ADVERTENCIA : Tema.MENU_TEXTO);
                dibujarTextoCentrado(g2, linea, w / 2, yLinea);
                yLinea += 24;
            }
        }
    }

    // --- Tooltips ---

    /** Sobre una casilla del radar: qué obstáculo guarda. */
    @Override
    public String getToolTipText(MouseEvent e) {
        int cx = (int) (ancho() * 0.53);
        int cy = altoVista() + 96;
        ColaCircular<Obstaculo> radar = vuelo.getRadar();
        for (int k = 0; k < radar.capacidad(); k++) {
            double angulo = -Math.PI / 2 + k * 2 * Math.PI / radar.capacidad();
            if (Math.hypot(e.getX() - (cx + 44 * Math.cos(angulo)), e.getY() - (cy + 44 * Math.sin(angulo))) <= 14) {
                Obstaculo o = radar.enCasilla(k);
                return "Casilla " + k + " del arreglo: " + (o == null ? "libre"
                        : "obstáculo " + o.getNumero() + ", " + nombre(o.getTipo()) + " " + o.getCarril() + ", llega en "
                                + Dinero.decimal(Math.max(0, o.getTiempo())) + " s");
            }
        }
        return null;
    }

    private static String nombre(Tipo tipo) {
        return tipo.toString();
    }

    // --- Ayudantes ---

    /** Dibuja con transparencia y deja el lápiz como estaba. */
    private static void conAlfa(Graphics2D g2, double alfa, Runnable dibujo) {
        Composite anterior = g2.getComposite();
        float base = anterior instanceof AlphaComposite ac ? ac.getAlpha() : 1f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, base * (float) Math.max(0, Math.min(1, alfa))));
        dibujo.run();
        g2.setComposite(anterior);
    }
}
