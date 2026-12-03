package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Retratos;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.modelo.Grupo;

import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAbordaje.PasajeroAbordaje;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;
import javax.swing.Timer;

/**
 * Dibujo del módulo de abordaje.
 *
 * A la izquierda está la cola con prioridad de la sala: cada pasajero es un
 * nodo con el color de su grupo y su número de prioridad, enlazado con el
 * siguiente. El frente queda arriba, junto a la pasarela que lleva a la
 * puerta del avión, y abajo está la entrada a la sala. A la derecha, el
 * avión con el asiento de cada pasajero: vacío si todavía no llega, con el
 * color de su grupo si ya está en la sala y en verde cuando ya se sentó. En
 * el juego, los asientos en los que no viaja nadie van en gris.
 *
 * Las animaciones solo cambian el dibujo (el módulo ya hizo el cambio): al
 * llegar, el pasajero aparece en la entrada y sube hasta su puesto de la
 * cola mientras los de detrás le abren espacio; al abordar, el del frente
 * cruza la pasarela, entra por la puerta, va por el pasillo y se sienta.
 *
 * @serial exclude
 */
public class LienzoAbordaje extends LienzoAvion {

    private static final int Y_LETRAS = 150;
    private static final int ALTO_ENTRADA = 30;               // pasillo de entrada del avión, con la puerta
    private static final int ANCHO_FICHA = 104;
    private static final int ALTO_FICHA = 24;
    private static final int PASO_FICHA = ALTO_FICHA + 10;    // de una ficha a la siguiente, con la flecha
    private static final int LARGO_PASARELA = 44;
    private static final int ALTO_PASARELA = 28;
    private static final int TAM_VIAJERO = 18;                // el pasajero caminando dentro del avión

    // Tiempos (milisegundos) y velocidades (píxeles por milisegundo) de las animaciones
    private static final int PAUSA_LLEGADA = 300;             // quieto en la entrada, para que se vea quién llegó
    private static final double VELOCIDAD_LLEGADA = 0.9;
    private static final int CORRIMIENTO = 250;               // la cola se corre un puesto hacia el frente
    private static final double VELOCIDAD_ABORDAJE = 0.55;
    private static final double VELOCIDAD_RAPIDA = 1.6;       // en el juego, el abordaje va solo

    /** Un pasajero que salió de la cola y va camino a su asiento. */
    private static class Viajero {
        final PasajeroAbordaje pasajero;
        final long inicio;
        final double velocidad;   // píxeles por milisegundo

        Viajero(PasajeroAbordaje pasajero, long inicio, double velocidad) {
            this.pasajero = pasajero;
            this.inicio = inicio;
            this.velocidad = velocidad;
        }

        /** Cuánto ha caminado desde que salió de la cola. */
        double avance(long t) {
            return (t - inicio) * velocidad;
        }
    }

    private final ModuloAbordaje abordaje;
    private final Supplier<String> sinPasajeros;
    private final Timer reloj = new Timer(15, e -> avanzar());

    private PasajeroAbordaje llegando;   // el que va de la entrada a su puesto (uno a la vez), o null
    private int puestoLlegada;           // a qué puesto de la cola va
    private long inicioLlegada;
    private boolean corriendo;           // la cola se está corriendo porque alguien salió del frente
    private long inicioCorrimiento;
    private Arreglo<Viajero> viajeros = new Arreglo<>();

    /**
     * Crea el dibujo del abordaje.
     *
     * @param abordaje     el módulo que se dibuja
     * @param sinPasajeros de dónde sale el texto mientras no hay pasajeros (qué hacer primero)
     */
    public LienzoAbordaje(ModuloAbordaje abordaje, Supplier<String> sinPasajeros) {
        super("", Y_LETRAS, ANCHO_FICHA + LARGO_PASARELA, ALTO_ENTRADA);
        this.abordaje = abordaje;
        this.sinPasajeros = sinPasajeros;
        Retratos.cargar();
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
    }

    @Override
    boolean hayAvion() {
        return abordaje.hayPasajeros();
    }

    @Override
    String modelo() {
        return abordaje.getModelo();
    }

    @Override
    int filas() {
        return abordaje.filas();
    }

    @Override
    int columnas() {
        return abordaje.columnas();
    }

    /**
     * Color de cada grupo.
     *
     * @param grupo el grupo
     * @return su color, de Tema
     */
    public static Color colorDe(Grupo grupo) {
        return switch (grupo) {
            case ASISTENCIA -> Tema.ADVERTENCIA;
            case LUJO -> Tema.PRIMARIO;
            case ECONOMICA -> Tema.TEXTO_SUAVE;
        };
    }

    // --- Animaciones (las llaman PanelAbordaje y EstacionAbordaje justo después de cambiar el módulo) ---

    /** Anima al pasajero que acaba de entrar a la cola: de la entrada de la sala a su puesto. */
    void animarLlegada(PasajeroAbordaje p) {
        terminarMovimientosDeCola();
        llegando = p;
        puestoLlegada = abordaje.posicionEnCola(p);
        inicioLlegada = ahora();
        reloj.start();
    }

    /** Anima al pasajero que acaba de salir del frente de la cola: de ahí a su asiento. */
    void animarAbordaje(PasajeroAbordaje p) {
        terminarMovimientosDeCola();
        viajeros.agregar(new Viajero(p, ahora(), VELOCIDAD_ABORDAJE));
        corriendo = true;
        inicioCorrimiento = ahora();
        reloj.start();
    }

    /**
     * Como animarAbordaje, pero para el abordaje automático del juego:
     * camina más rápido y la cola no se corre (suben tantos seguidos que el
     * corrimiento no se alcanzaría a ver).
     *
     * @param p el que sube
     */
    public void animarAbordajeRapido(PasajeroAbordaje p) {
        viajeros.agregar(new Viajero(p, ahora(), VELOCIDAD_RAPIDA));
        reloj.start();
    }

    /** @return true mientras alguien va de la entrada a su puesto de la cola */
    boolean hayLlegadaEnCurso() {
        return llegando != null;
    }

    /** Termina de una vez lo que mueve la cola (la llegada y el corrimiento); los que caminan siguen. */
    void terminarMovimientosDeCola() {
        llegando = null;
        corriendo = false;
        repaint();
    }

    /** Quita todas las animaciones (por ejemplo, al volver a llenar el avión). */
    public void reiniciar() {
        terminarMovimientosDeCola();
        viajeros = new Arreglo<>();
        reloj.stop();
    }

    /** Cada tic del reloj: quita lo que ya terminó y redibuja. */
    private void avanzar() {
        long t = ahora();
        if (llegando != null && t - inicioLlegada >= duracionLlegada()) {
            llegando = null;
        }
        if (corriendo && t - inicioCorrimiento >= CORRIMIENTO) {
            corriendo = false;
        }
        Arreglo<Viajero> siguen = new Arreglo<>();
        for (int i = 0; i < viajeros.longitud(); i++) {
            Viajero v = viajeros.obtener(i);
            if (v.avance(t) < largoRecorrido(v.pasajero)) {
                siguen.agregar(v);
            }
        }
        viajeros = siguen;
        if (llegando == null && !corriendo && viajeros.esVacio()) {
            reloj.stop();
        }
        repaint();
    }

    private boolean estaCaminando(PasajeroAbordaje p) {
        for (int i = 0; i < viajeros.longitud(); i++) {
            if (viajeros.obtener(i).pasajero == p) {
                return true;
            }
        }
        return false;
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    /** Arranca y termina despacio (de 0 a 1). */
    private static double suave(double u) {
        return 0.5 - 0.5 * Math.cos(Math.PI * u);
    }

    // --- Dibujo ---

    @Override
    protected void dibujar(Graphics2D g2) {
        if (!abordaje.hayPasajeros()) {
            dibujarSinPasajeros(g2);
            return;
        }
        dibujarResumen(g2);
        dibujarAvion(g2);
        dibujarPasarela(g2);
        dibujarCola(g2);
        long t = ahora();
        for (int i = 0; i < viajeros.longitud(); i++) {
            Viajero v = viajeros.obtener(i);
            dibujarViajero(g2, v.pasajero, v.avance(t));
        }
    }

    @Override
    void dibujarAsiento(Graphics2D g2, int fila, int columna, int x, int y) {
        PasajeroAbordaje p = abordaje.pasajeroEn(fila, columna);
        if (p == null) {
            // Nadie viaja en este asiento (pasa en el juego): gris, sin borde
            if (!Sprites.imagen(g2, "abordaje/asiento_vacio", x, y, ANCHO_ASIENTO, ALTO_ASIENTO)) {
                g2.setColor(Tema.CUADRICULA);
                g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
            }
            return;
        }
        boolean caminando = estaCaminando(p);
        if (p.isABordo() && !caminando) {
            boolean conSprite = Sprites.imagen(g2, "abordaje/asiento_ocupado", x, y, ANCHO_ASIENTO, ALTO_ASIENTO);
            if (!conSprite) {
                g2.setColor(Tema.EXITO);
                g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
            }
            BufferedImage retrato = Retratos.de(p.getFigura());
            if (retrato != null) {
                // Su retrato, del alto del asiento
                dibujarSprite(g2, retrato, x + (ANCHO_ASIENTO - ALTO_ASIENTO) / 2, y, ALTO_ASIENTO, ALTO_ASIENTO, "", Tema.EXITO);
            } else if (!conSprite) {
                dibujarPersona(g2, x + ANCHO_ASIENTO / 2, y, Color.WHITE);
            }
            return;
        }
        if (!p.haLlegado() && Sprites.imagen(g2, "abordaje/asiento", x, y, ANCHO_ASIENTO, ALTO_ASIENTO)) {
            return; // todavía no llega a la sala: asiento vacío (su sprite)
        }
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
        if (!p.haLlegado()) {
            // Todavía no llega a la sala: asiento vacío
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, y, ANCHO_ASIENTO - 1, ALTO_ASIENTO - 1, 10, 10);
            return;
        }
        // Ya está en la sala: el asiento lo espera con el color de su grupo (con borde oscuro si va en camino)
        Color color = colorDe(p.getGrupo());
        if (p.getGrupo() != Grupo.ECONOMICA) {
            // Fondo suave del color del grupo, para que asistencia y lujo resalten entre los económicos
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
            g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
        }
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(caminando ? 2.5f : 1.5f));
        g2.setColor(caminando ? Tema.TEXTO : color);
        g2.drawRoundRect(x, y, ANCHO_ASIENTO - 1, ALTO_ASIENTO - 1, 10, 10);
        g2.setStroke(anterior);
    }

    /** Muñequito: cabeza y hombros, centrado en x, dentro de un asiento que empieza en y. */
    private void dibujarPersona(Graphics2D g2, int centroX, int y, Color color) {
        g2.setColor(color);
        g2.fillOval(centroX - 4, y + 4, 8, 8);                  // cabeza
        g2.fillArc(centroX - 8, y + 13, 16, 16, 0, 180);        // hombros
    }

    // --- La cola con prioridad ---

    private int xCola() {
        return xInicio();
    }

    /** y de la parte de arriba del puesto 0 (el frente), a la altura de la pasarela. */
    private int yFrente() {
        return yEntrada() - ALTO_FICHA / 2;
    }

    /** y de la parte de arriba de un puesto de la cola (puede ser fraccionario mientras se mueve). */
    private int yPuesto(double puesto) {
        return (int) Math.round(yFrente() + puesto * PASO_FICHA);
    }

    /** y de la entrada de la sala: abajo de lo que se ve (sin bajar la barra de desplazamiento). */
    private int yEntradaSala() {
        Rectangle visible = getVisibleRect();
        int alto = visible.height > 0 ? visible.height : getHeight();
        return Math.max(yFrente() + 5 * PASO_FICHA, alto - MARGEN - ALTO_FICHA);
    }

    /** Cuántos puestos de la cola caben entre el frente y la entrada. */
    private int puestos() {
        return (yEntradaSala() - 10 - ALTO_FICHA - yFrente()) / PASO_FICHA + 1;
    }

    private void dibujarCola(Graphics2D g2) {
        int x = xCola();
        int n = abordaje.enEspera();
        long t = ahora();

        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Cola (" + n + ")", x, yFrente() - 10);
        dibujarEntradaSala(g2, x);

        int puestos = puestos();
        int otros = llegando == null ? n : n - 1;     // los que ya estaban en la cola
        boolean hayMas = otros > puestos;             // si no caben todos, el último puesto dice "+N más"
        int visibles = hayMas ? puestos - 1 : otros;

        if (otros == 0 && llegando == null) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            String texto = abordaje.porLlegar() == 0 ? "Todos abordaron"
                    : abordaje.cantidadAbordados() == 0 ? "Nadie ha llegado" : "Nadie en la sala";
            dibujarTextoCentrado(g2, texto, x + ANCHO_FICHA / 2, yFrente() + ALTO_FICHA / 2);
        }

        // Si alguien salió del frente, todos se corren un puesto hacia adelante; si alguien
        // llega, los que quedan detrás de su puesto se corren uno hacia atrás para abrirle espacio
        double adelante = corriendo ? 1 - suave(Math.min(1, (t - inicioCorrimiento) / (double) CORRIMIENTO)) : 0;
        double hueco = llegando == null ? 0 : suave(Math.min(1, 2 * progresoSubida(t)));

        // Lo que se corre hacia el "+N más" queda escondido detrás de él (y de ahí sale lo que sube)
        Shape recorte = g2.getClip();
        if (hayMas) {
            g2.clipRect(0, 0, getWidth(), yPuesto(puestos - 1) - 4);
        }
        int yAnterior = -1;
        int dibujados = 0;
        for (int i = 0; i < n && dibujados < visibles; i++) {
            PasajeroAbordaje p = abordaje.enCola(i);
            if (p == llegando) {
                continue;
            }
            double puesto = dibujados + adelante;
            if (llegando != null && i > puestoLlegada) {
                puesto += hueco;
            }
            int y = yPuesto(puesto);
            if (yAnterior >= 0) {
                dibujarEnlace(g2, x + ANCHO_FICHA / 2, yAnterior + ALTO_FICHA, y);
            }
            dibujarFicha(g2, p, x, y, ANCHO_FICHA, ALTO_FICHA, false);
            yAnterior = y;
            dibujados++;
        }
        g2.setClip(recorte);
        if (hayMas) {
            int y = yPuesto(puestos - 1);
            dibujarEnlace(g2, x + ANCHO_FICHA / 2, yAnterior + ALTO_FICHA, y);
            dibujarMas(g2, x, y, otros - visibles);
        }
        if (llegando != null) {
            dibujarLlegada(g2, x, t);
        }
    }

    /** El que llega: quieto un momento en la entrada y luego sube hasta su puesto. */
    private void dibujarLlegada(Graphics2D g2, int x, long t) {
        int yDesde = yEntradaSala();
        int yHasta = yPuesto(puestoDestinoLlegada());
        int y = (int) Math.round(yDesde + suave(progresoSubida(t)) * (yHasta - yDesde));
        dibujarFicha(g2, llegando, x, y, ANCHO_FICHA, ALTO_FICHA, true);
    }

    /** Puesto al que sube la ficha del que llega (si su puesto no se ve, sube hasta el "+N más"). */
    private int puestoDestinoLlegada() {
        return Math.min(puestoLlegada, puestos() - 1);
    }

    private int duracionLlegada() {
        double distancia = yEntradaSala() - yPuesto(puestoDestinoLlegada());
        return PAUSA_LLEGADA + (int) Math.max(250, distancia / VELOCIDAD_LLEGADA);
    }

    /** De 0 a 1: cuánto ha subido el que llega desde la entrada (0 mientras está quieto). */
    private double progresoSubida(long t) {
        long transcurrido = t - inicioLlegada - PAUSA_LLEGADA;
        if (transcurrido <= 0) {
            return 0;
        }
        return Math.min(1, transcurrido / (double) (duracionLlegada() - PAUSA_LLEGADA));
    }

    /**
     * Ficha de un pasajero: su prioridad en un círculo, su número y su asiento.
     * Si es angosta (porque se encoge al cruzar la pasarela) solo lleva la prioridad.
     */
    private void dibujarFicha(Graphics2D g2, PasajeroAbordaje p, int x, int y, int ancho, int alto, boolean resaltada) {
        Color color = colorDe(p.getGrupo());
        g2.setColor(color);
        g2.fillRoundRect(x, y, ancho, alto, 10, 10);
        if (resaltada) {
            Stroke anterior = g2.getStroke();
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(Tema.TEXTO);
            g2.drawRoundRect(x - 1, y - 1, ancho + 1, alto + 1, 12, 12);
            g2.setStroke(anterior);
        }
        g2.setFont(Tema.PEQUENA);
        String prioridad = String.valueOf(p.getGrupo().prioridad());
        if (ancho < ANCHO_FICHA - 20) {
            g2.setColor(Color.WHITE);
            dibujarTextoCentrado(g2, prioridad, x + ancho / 2, y + alto / 2);
            return;
        }
        int d = alto - 6;
        g2.setColor(Tema.PANEL);
        g2.fillOval(x + 3, y + 3, d, d);
        g2.setColor(color);
        dibujarTextoCentrado(g2, prioridad, x + 3 + d / 2, y + alto / 2);
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("#" + p.getNumero() + " · " + p.getAsiento().codigo(), x + d + 10,
                y + (alto - fm.getHeight()) / 2 + fm.getAscent());
    }

    /** Flecha corta de una ficha a la siguiente: el "siguiente" de cada nodo de la lista. */
    private void dibujarEnlace(Graphics2D g2, int x, int yDesde, int yHasta) {
        if (yHasta - yDesde < 8) {
            return;
        }
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawLine(x, yDesde + 1, x, yHasta - 4);
        g2.fillPolygon(new int[] {x - 4, x + 4, x}, new int[] {yHasta - 6, yHasta - 6, yHasta - 1}, 3);
    }

    /** El último puesto cuando no caben todos: cuántos más hay detrás. */
    private void dibujarMas(Graphics2D g2, int x, int y, int cuantos) {
        g2.setColor(Tema.FONDO);
        g2.fillRoundRect(x, y, ANCHO_FICHA, ALTO_FICHA, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ANCHO_FICHA - 1, ALTO_FICHA - 1, 10, 10);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.setFont(Tema.PEQUENA);
        dibujarTextoCentrado(g2, "+" + cuantos + " más", x + ANCHO_FICHA / 2, y + ALTO_FICHA / 2);
    }

    /** La entrada de la sala, abajo de la cola: un recuadro punteado por donde aparecen los que llegan. */
    private void dibujarEntradaSala(Graphics2D g2, int x) {
        int y = yEntradaSala();
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {5f, 4f}, 0f));
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawRoundRect(x, y, ANCHO_FICHA - 1, ALTO_FICHA - 1, 10, 10);
        g2.setStroke(anterior);
        g2.setFont(Tema.PEQUENA);
        dibujarTextoCentrado(g2, "Entrada a la sala", x + ANCHO_FICHA / 2, y + ALTO_FICHA / 2);
    }

    /**
     * La pasarela entre el frente de la cola y la puerta del avión. Su borde
     * derecho sigue la pared (que ahí todavía se curva) y la tapa: ese hueco es la puerta.
     */
    private void dibujarPasarela(Graphics2D g2) {
        int x = xCola() + ANCHO_FICHA;
        int yArriba = yEntrada() - ALTO_PASARELA / 2;
        int yAbajo = yArriba + ALTO_PASARELA;
        int xArriba = xParedIzquierda(yArriba) + 1;
        int xAbajo = xParedIzquierda(yAbajo) + 1;

        int puntos = ALTO_PASARELA + 3;
        int[] xs = new int[puntos];
        int[] ys = new int[puntos];
        xs[0] = x;
        ys[0] = yArriba;
        for (int k = 0; k <= ALTO_PASARELA; k++) {
            xs[k + 1] = xParedIzquierda(yArriba + k) + 1;
            ys[k + 1] = yArriba + k;
        }
        xs[puntos - 1] = x;
        ys[puntos - 1] = yAbajo;
        g2.setColor(Tema.FONDO);
        g2.fillPolygon(xs, ys, puntos);
        g2.setColor(Tema.BORDE);
        g2.drawLine(x, yArriba, xArriba, yArriba);
        g2.drawLine(x, yAbajo, xAbajo, yAbajo);

        // Marco de la puerta
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawLine(xArriba - 3, yArriba, xArriba + 3, yArriba);
        g2.drawLine(xAbajo - 3, yAbajo, xAbajo + 3, yAbajo);
        g2.setStroke(anterior);
        g2.setFont(Tema.PEQUENA);
        dibujarTextoCentrado(g2, "Puerta", (x + xArriba) / 2, yArriba - 10);
    }

    // --- El que va camino a su asiento ---

    /** Puntos por los que pasa un pasajero, desde el frente de la cola hasta su asiento. */
    private int[][] recorrido(PasajeroAbordaje p) {
        int columna = p.getAsiento().getColumna();
        int yE = yEntrada();
        int xPasillo = xPasilloCercano(columna);
        int yAsiento = yFila(p.getAsiento().getFila()) + ALTO_ASIENTO / 2;
        return new int[][] {
            {xCola() + ANCHO_FICHA / 2, yE},                        // el frente de la cola
            {xParedIzquierda(yE) + 6 + TAM_VIAJERO / 2, yE},        // recién entra por la puerta
            {xPasillo, yE},                                         // por el pasillo de entrada
            {xPasillo, yAsiento},                                   // por el pasillo del avión hasta su fila
            {xAsiento(columna) + ANCHO_ASIENTO / 2, yAsiento}       // a su asiento
        };
    }

    private double largoRecorrido(PasajeroAbordaje p) {
        int[][] r = recorrido(p);
        double largo = 0;
        for (int k = 1; k < r.length; k++) {
            largo += distancia(r[k - 1], r[k]);
        }
        return largo;
    }

    private static double distancia(int[] a, int[] b) {
        return Math.hypot(b[0] - a[0], b[1] - a[1]);
    }

    /** Dibuja al pasajero que ya recorrió {@code avance} píxeles de su camino. */
    private void dibujarViajero(Graphics2D g2, PasajeroAbordaje p, double avance) {
        int[][] r = recorrido(p);
        double pasarela = distancia(r[0], r[1]);
        if (avance < pasarela) {
            // Cruzando la pasarela: la ficha se encoge hasta el tamaño del que camina
            double u = avance / pasarela;
            int ancho = (int) Math.round(ANCHO_FICHA + u * (TAM_VIAJERO - ANCHO_FICHA));
            int alto = (int) Math.round(ALTO_FICHA + u * (TAM_VIAJERO - ALTO_FICHA));
            int centroX = (int) Math.round(r[0][0] + u * (r[1][0] - r[0][0]));
            dibujarFicha(g2, p, centroX - ancho / 2, r[0][1] - alto / 2, ancho, alto, false);
            return;
        }

        // Dentro del avión: un círculo con su prioridad, que avanza tramo por tramo
        double resto = avance - pasarela;
        int x = r[r.length - 1][0];
        int y = r[r.length - 1][1];
        for (int k = 1; k < r.length - 1; k++) {
            double largo = distancia(r[k], r[k + 1]);
            if (resto <= largo) {
                double u = largo == 0 ? 1 : resto / largo;
                x = (int) Math.round(r[k][0] + u * (r[k + 1][0] - r[k][0]));
                y = (int) Math.round(r[k][1] + u * (r[k + 1][1] - r[k][1]));
                break;
            }
            resto -= largo;
        }
        g2.setColor(Tema.PANEL);
        g2.fillOval(x - TAM_VIAJERO / 2 - 2, y - TAM_VIAJERO / 2 - 2, TAM_VIAJERO + 4, TAM_VIAJERO + 4);
        g2.setColor(colorDe(p.getGrupo()));
        g2.fillOval(x - TAM_VIAJERO / 2, y - TAM_VIAJERO / 2, TAM_VIAJERO, TAM_VIAJERO);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.PEQUENA);
        dibujarTextoCentrado(g2, String.valueOf(p.getGrupo().prioridad()), x, y);
    }

    // --- Tooltips ---

    /** Al pasar el mouse sobre un asiento o una ficha de la cola, quién es y dónde está. */
    @Override
    public String getToolTipText(MouseEvent e) {
        if (!abordaje.hayPasajeros()) {
            return null;
        }
        int[] asiento = asientoEn(e.getPoint());
        if (asiento != null) {
            PasajeroAbordaje p = abordaje.pasajeroEn(asiento[0], asiento[1]);
            if (p == null) {
                return "Asiento " + (asiento[0] + 1) + (char) ('A' + asiento[1]) + " · va vacío";
            }
            return p + " · " + estado(p);
        }
        int puesto = puestoEn(e.getX(), e.getY());
        if (puesto >= 0) {
            PasajeroAbordaje p = abordaje.enCola(puesto);
            return "Puesto " + (puesto + 1) + " de la cola · " + p + " · prioridad " + p.getGrupo().prioridad();
        }
        return null;
    }

    private String estado(PasajeroAbordaje p) {
        if (!p.haLlegado()) {
            return "todavía no llega";
        }
        if (p.isABordo()) {
            return estaCaminando(p) ? "camino a su asiento" : "a bordo";
        }
        return "en la cola, puesto " + (abordaje.posicionEnCola(p) + 1);
    }

    /** @return el puesto de la ficha que hay en (x, y), o -1 si ahí no hay una ficha */
    private int puestoEn(int x, int y) {
        if (x < xCola() || x >= xCola() + ANCHO_FICHA || y < yFrente()) {
            return -1;
        }
        int puesto = (y - yFrente()) / PASO_FICHA;
        boolean sobreFicha = (y - yFrente()) % PASO_FICHA < ALTO_FICHA;
        int n = abordaje.enEspera();
        int visibles = n > puestos() ? puestos() - 1 : n;
        return sobreFicha && puesto < visibles ? puesto : -1;
    }

    // --- Sin pasajeros: qué hacer primero ---

    private void dibujarSinPasajeros(Graphics2D g2) {
        String texto = sinPasajeros.get();
        Rectangle visible = getVisibleRect();
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        int anchoCaja = fm.stringWidth(texto) + 32;
        dibujarCaja(g2, visible.x + (visible.width - anchoCaja) / 2, visible.y + visible.height / 2 - 18,
                anchoCaja, 36, texto, Tema.MENU_FONDO);
    }

    // --- Arriba: resumen y leyenda ---

    private void dibujarResumen(Graphics2D g2) {
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString(abordaje.getModelo(), MARGEN, 28);

        // Qué clase está abordando (como en la versión original)
        Grupo grupo = abordaje.getGrupoAbordando();
        String clase;
        Color color;
        if (abordaje.porLlegar() == 0 && abordaje.enEspera() == 0) {
            clase = "Todos abordaron";
            color = Tema.EXITO;
        } else if (grupo == null) {
            clase = "ninguna todavía";
            color = Tema.TEXTO_SUAVE;
        } else {
            clase = grupo.toString();
            color = colorDe(grupo);
        }
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        String etiqueta = "Clase abordando: ";
        g2.drawString(etiqueta, MARGEN, 52);
        g2.setColor(color);
        g2.drawString(clase, MARGEN + g2.getFontMetrics().stringWidth(etiqueta), 52);

        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("Por llegar " + abordaje.porLlegar() + " · en la cola " + abordaje.enEspera()
                + " · a bordo " + abordaje.cantidadAbordados() + " de " + abordaje.total(), MARGEN, 74);

        // Leyenda: los grupos con su prioridad y los estados del asiento (si no cabe, sigue en otra línea)
        int[] posicion = {MARGEN, 88};
        g2.setFont(Tema.PEQUENA);
        for (Grupo g : Grupo.values()) {
            dibujarLeyenda(g2, posicion, colorDe(g), g.prioridad(), g + " (" + abordaje.contar(g) + ")");
        }
        dibujarLeyenda(g2, posicion, Tema.BORDE, -1, "Por llegar");
        dibujarLeyenda(g2, posicion, Tema.EXITO, 0, "A bordo");
        int vacios = filas() * columnas() - abordaje.total();
        if (vacios > 0) {
            dibujarLeyenda(g2, posicion, Tema.CUADRICULA, 0, "Vacío (" + vacios + ")");
        }
    }

    /**
     * Un ícono con su texto en {x, y}, y corre la posición para el siguiente.
     * prioridad mayor que 0: el círculo de prioridad del grupo; 0: un cuadrito
     * relleno; -1: un asiento vacío.
     */
    private void dibujarLeyenda(Graphics2D g2, int[] posicion, Color color, int prioridad, String texto) {
        FontMetrics fm = g2.getFontMetrics();
        int ancho = 20 + fm.stringWidth(texto);
        if (posicion[0] > MARGEN && posicion[0] + ancho > getWidth() - MARGEN) {
            posicion[0] = MARGEN;
            posicion[1] += 20;
        }
        int x = posicion[0];
        int y = posicion[1];
        if (prioridad > 0) {
            g2.setColor(color);
            g2.fillOval(x, y, 15, 15);
            g2.setColor(Color.WHITE);
            dibujarTextoCentrado(g2, String.valueOf(prioridad), x + 7, y + 7);
        } else if (prioridad == 0) {
            g2.setColor(color);
            g2.fillRoundRect(x, y, 14, 14, 4, 4);
        } else {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, 14, 14, 4, 4);
            g2.setColor(color);
            g2.drawRoundRect(x, y, 13, 13, 4, 4);
        }
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(texto, x + 20, y + 11);
        posicion[0] = x + ancho + 16;
    }
}
