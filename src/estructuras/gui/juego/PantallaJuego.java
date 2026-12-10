package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Encargos;
import estructuras.simulacion.Guion;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.Partida;
import estructuras.simulacion.Secciones;
import estructuras.simulacion.Simulador;
import estructuras.simulacion.VigiaLogros;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Una partida en juego: arriba, la cabecera (pausa, negativos, ciclo y caja);
 * en el medio, el puesto que se está viendo; y abajo, la línea de mensajes y
 * la barra de puestos. Encima van, cuando hacen falta, el cajón de los
 * negativos, el tutorial del primer ciclo, los carteles, el balance y el menú
 * de pausa.
 */
final class PantallaJuego extends JLayeredPane {

    /** Lo que pasa afuera de la partida: lo hace Juego. */
    interface Afuera {

        /** Salir al menú principal. */
        void salir();

        /** Terminó el balance: pasar al ciclo siguiente o al final. */
        void siguienteCiclo();

        /** Se volvió a empezar el ciclo. */
        void cicloReiniciado();
    }

    private final Partida partida;
    private final Simulador simulador;
    private final Historia historia;
    private final Guion guion;
    private final Afuera afuera;

    private final Estacion[] puestos;
    private final boolean[] empezados = new boolean[Etapa.puestos().length];
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel estaciones = new JPanel(tarjetas);
    private final Cabecera cabecera;
    private final BarraPuestos barra;
    private final Mensaje mensaje = new Mensaje();
    private final JPanel base = new JPanel(new BorderLayout()) {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            if (!Sprites.fondo(g2, "juego/fondo", 0, 0, getWidth(), getHeight())) {
                g2.setColor(Tema.JUEGO_FONDO);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
            g2.dispose();
        }
    };
    private final CajonNegativos cajon;
    private final Cortina cortina = new Cortina();
    private final Confeti confeti = new Confeti();
    private final CapaTutorial tutorial;
    private final CapaConversacion conversacion;
    private final Cartel cartel = new Cartel();
    private final PantallaBalance balance;
    private final MenuPausa pausa;

    private final Secciones textosTutorial = new Secciones(CapaTutorial.ARCHIVO);
    private boolean tutorialSaltado;
    private Etapa vista;
    private boolean pausado;

    /**
     * Arma la pantalla de una partida ya empezada (ver Partida.empezar).
     *
     * @param partida la partida
     * @param guion   de dónde sale lo que dice Atigrardo en el balance
     * @param afuera  lo que pasa afuera de la partida
     */
    PantallaJuego(Partida partida, Guion guion, Afuera afuera) {
        this.partida = partida;
        this.simulador = partida.getSimulador();
        this.historia = simulador.getHistoria();
        this.guion = guion;
        this.afuera = afuera;

        puestos = new Estacion[] {new EstacionIndice(this), new EstacionRutas(this), new EstacionPista(this),
            new EstacionAsientos(this), new EstacionMigracion(this), new EstacionAbordaje(this), new EstacionVuelo(this)};
        estaciones.setOpaque(false);
        for (Estacion e : puestos) {
            estaciones.add(e, e.etapa.name());
        }
        cajon = new CajonNegativos(historia);
        cabecera = new Cabecera(historia, cajon::alternar, this::alternarPausa);
        barra = new BarraPuestos(historia, this::abrir, this::seguir);
        conversacion = new CapaConversacion(this);
        tutorial = new CapaTutorial(this, () -> {
            tutorialSaltado = true;
            partida.getVigia().saltoElTutorial();
        });
        Arreglo<String> quien = textosTutorial.lineas("quien explica");
        if (!quien.esVacio()) {
            tutorial.setQuien(quien.obtener(0));
        }
        balance = new PantallaBalance(historia, afuera::siguienteCiclo);
        pausa = new MenuPausa(this::alternarPausa, this::reiniciarCiclo, afuera::salir);

        JPanel abajo = new JPanel(new BorderLayout());
        abajo.setOpaque(false);
        abajo.add(mensaje, BorderLayout.CENTER);
        abajo.add(barra, BorderLayout.SOUTH);
        base.add(cabecera, BorderLayout.NORTH);
        base.add(estaciones, BorderLayout.CENTER);
        base.add(abajo, BorderLayout.SOUTH);

        add(base, Integer.valueOf(0));
        add(cortina, Integer.valueOf(10));
        add(cajon, Integer.valueOf(100));
        add(confeti, Integer.valueOf(150));
        add(tutorial, Integer.valueOf(200));
        add(conversacion, Integer.valueOf(240));
        add(cartel, Integer.valueOf(250));
        add(balance, Integer.valueOf(300));
        add(pausa, Integer.valueOf(400));

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "pausa");
        getActionMap().put("pausa", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && !balance.isVisible()) {
                    alternarPausa();
                }
            }
        });
        historia.alCambiar(this::refrescar);
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        for (Component c : getComponents()) {
            c.setBounds(0, 0, w, h);
        }
        base.validate();
        Rectangle r = estaciones.getBounds();
        cortina.setBounds(r);
        int arriba = cabecera.getPreferredSize().height;
        cajon.setBounds(0, arriba, CajonNegativos.ANCHO, Math.max(100, h - arriba - barra.getPreferredSize().height));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(1100, 650);
    }

    /** El alto de la cabecera: lo que se dibuja encima del puesto (como quien habla) no debe taparla. */
    int altoCabecera() {
        return cabecera.getPreferredSize().height;
    }

    // --- Consultas ---

    Simulador getSimulador() {
        return simulador;
    }

    /** La partida que se juega. */
    Partida getPartida() {
        return partida;
    }

    /** Quien está pendiente de los logros. */
    VigiaLogros getVigia() {
        return partida.getVigia();
    }

    /** El guion, para entender lo que dice alguien. */
    Guion getGuion() {
        return guion;
    }

    /** Donde alguien habla y se le responde, encima del puesto. */
    CapaConversacion getConversacion() {
        return conversacion;
    }

    /**
     * Los comodines de lo que dicen Atigrardo y la DIAN: el jugador, la
     * aerolínea, la plata de un encargo, la sospecha y la plata sin declarar.
     *
     * @param plata lo que paga Atigrardo (o, si es negativo, lo que descuenta)
     */
    String[] comodines(long plata) {
        Encargos encargos = historia.getEncargos();
        return new String[] {"jugador", partida.getJugador(), "aerolinea", Simulador.AEROLINEA, "paga",
            Dinero.corto(plata), "plata", Dinero.corto(Math.abs(plata)), "sospecha", historia.sospecha() + " %", "sucia",
            Dinero.corto(encargos == null ? 0 : encargos.getSucia())};
    }

    /**
     * Al aterrizar, Atigrardo escribe lo que piensa de cada uno de su gente de
     * este ciclo, un mensaje detrás de otro (si no hubo encargos, nada).
     */
    void mensajesDeAtigrardo() {
        mensajeDeAtigrardo(0);
    }

    private void mensajeDeAtigrardo(int desde) {
        Encargos encargos = historia.getEncargos();
        Arreglo<Encargos.Reaccion> hoy = encargos == null ? new Arreglo<>() : encargos.getReacciones();
        int k = desde;
        while (k < hoy.longitud() && hoy.obtener(k).dice().isEmpty()) {
            k++;
        }
        if (k >= hoy.longitud()) {
            return;
        }
        Encargos.Reaccion r = hoy.obtener(k);
        Arreglo<String> listo = new Arreglo<>();
        listo.agregar("Listo");
        int siguiente = k + 1;
        conversacion.mostrar(guion.linea(r.dice(), comodines(r.plata())), "Mensaje", true, listo,
                elegida -> mensajeDeAtigrardo(siguiente));
    }

    /** El puesto que se está viendo. */
    Etapa getVista() {
        return vista;
    }

    private Estacion estacion(Etapa e) {
        for (Estacion p : puestos) {
            if (p.etapa == e) {
                return p;
            }
        }
        return null;
    }

    private int posicion(Etapa e) {
        for (int k = 0; k < puestos.length; k++) {
            if (puestos[k].etapa == e) {
                return k;
            }
        }
        return -1;
    }

    /** Dónde está algo que señala el tutorial, en coordenadas de esta pantalla (null: en ninguna parte). */
    Rectangle lugar(String nombre, Estacion e) {
        Container de = null;
        Rectangle r = null;
        switch (nombre) {
            case "centro" -> { }
            case "seguir" -> {
                de = barra;
                r = barra.getSeguir().isVisible() ? barra.getSeguir().getBounds() : null;
            }
            case "barra" -> {
                de = barra;
                Etapa[] todos = Etapa.puestos();
                r = barra.lugar(todos[0]).union(barra.lugar(todos[todos.length - 1]));
            }
            case "negativos", "pausa", "caja" -> {
                de = cabecera;
                r = cabecera.lugar(nombre);
            }
            default -> {
                de = e;
                r = e.lugar(nombre);
            }
        }
        return de == null || r == null || r.isEmpty() ? null : SwingUtilities.convertRectangle(de, r, this);
    }

    // --- Empezar un ciclo ---

    /**
     * Empieza el ciclo actual: muestra el cartel con su número y abre el
     * primer puesto. En el primero, además, el tutorial.
     */
    void empezarCiclo() {
        balance.setVisible(false);
        pausa.setVisible(false);
        tutorial.cancelar();
        conversacion.cancelar();
        cajon.cerrar();
        for (int k = 0; k < puestos.length; k++) {
            empezados[k] = false;
            puestos[k].reiniciar();
            puestos[k].refrescar();
        }
        vista = null;
        // Primero el cartel: el puesto empieza cuando se va
        cartel.mostrar("Ciclo " + historia.getNumero(), historia.getNumero() == 1 ? "Tutorial"
                : historia.getNumero() == Historia.JORNADAS ? "¡El último!" : "de " + Historia.JORNADAS, () -> {
                    actualizarPausa();
                    empezarPuesto(historia.getEtapa());
                });
        decir(" ");
        mostrar(historia.getEtapa(), false);
        actualizarPausa();
        refrescar();
    }

    /** Se deja la partida: se detiene todo lo que se mueve solo. */
    void cerrar() {
        tutorial.cancelar();
        for (Estacion e : puestos) {
            e.pausar(true);
        }
    }

    private void reiniciarCiclo() {
        historia.reiniciarCiclo();
        afuera.cicloReiniciado();
        empezarCiclo();
    }

    // --- Moverse entre los puestos ---

    /** Se tocó un puesto en la barra. */
    private void abrir(Etapa e) {
        Etapa actual = historia.getEtapa();
        if (e.ordinal() > actual.ordinal()) {
            error("«" + e + "» todavía está bloqueado. " + historia.pendiente() + ".");
            return;
        }
        mostrar(e, true);
    }

    /** Va al puesto que toca (o al balance, si ya se hicieron todos). */
    void irAlActual() {
        if (historia.getEtapa() == Etapa.BALANCE) {
            mostrarBalance();
        } else {
            mostrar(historia.getEtapa(), true);
        }
    }

    /** Abre un puesto, con el anterior corriéndose a un lado. */
    private void mostrar(Etapa e, boolean animado) {
        if (e == vista || posicion(e) < 0) {
            return;
        }
        if (tutorial.isVisible()) {
            tutorial.cancelar();
        }
        BufferedImage antes = null;
        boolean haciaAdelante = vista == null || e.ordinal() > vista.ordinal();
        if (animado && vista != null && isShowing() && estaciones.getWidth() > 0) {
            antes = new BufferedImage(estaciones.getWidth(), estaciones.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = antes.createGraphics();
            g.setColor(Tema.JUEGO_FONDO);
            g.fillRect(0, 0, antes.getWidth(), antes.getHeight());
            estaciones.paint(g);
            g.dispose();
        }
        if (vista != null) {
            estacion(vista).pausar(true);
        }
        vista = e;
        tarjetas.show(estaciones, e.name());
        barra.setVista(e);
        Estacion nueva = estacion(e);
        nueva.refrescar();
        if (antes != null) {
            cortina.correr(antes, haciaAdelante);
        }
        nueva.pausar(pausado);
        if (!cartel.isVisible()) {
            empezarPuesto(e);
        }
        refrescar();
    }

    /** La primera vez que se abre un puesto en el ciclo, empieza (y en el primer ciclo sale su tutorial). */
    private void empezarPuesto(Etapa e) {
        int k = posicion(e);
        if (k < 0 || e != vista) {
            return;
        }
        if (empezados[k] || historia.getEtapa() != e) {
            puestos[k].volver();
            if (historia.getEtapa() != e) {
                decir("«" + e + "» ya está hecho: por aquí solo puedes mirar.");
            }
            return;
        }
        empezados[k] = true;
        puestos[k].empezar();
        puestos[k].refrescar();
        if (historia.getNumero() == 1 && !tutorialSaltado) {
            Arreglo<CapaTutorial.Paso> pasos = new Arreglo<>();
            if (k == 0) {
                agregar(pasos, "inicio");
            }
            agregar(pasos, Iconos.de(e));
            if (!pasos.esVacio()) {
                tutorial.empezar(puestos[k], pasos, e == Etapa.VUELO ? this::aVolar : () -> { });
            } else if (e == Etapa.VUELO) {
                aVolar();
            }
        } else if (e == Etapa.VUELO) {
            aVolar();
        }
        actualizarPausa();
    }

    /** El cartel con que empieza el vuelo: el tiempo corre cuando se va. */
    private void aVolar() {
        cartel.mostrar("¡A volar!", "Rumbo a " + historia.getJornada().getDestino().ciudad() + ", con "
                + simulador.getModuloVuelo().getCopiloto().nombre() + " de copiloto", this::actualizarPausa);
    }

    private void agregar(Arreglo<CapaTutorial.Paso> pasos, String seccion) {
        Arreglo<CapaTutorial.Paso> suyos = CapaTutorial.entender(textosTutorial.lineas(seccion));
        for (int i = 0; i < suyos.longitud(); i++) {
            pasos.agregar(suyos.obtener(i));
        }
    }

    /** El botón grande: lo del puesto que se ve, o ir al que toca. */
    private void seguir() {
        if (historia.getEtapa() != vista) {
            irAlActual();
            return;
        }
        Estacion e = estacion(vista);
        e.mirar(e::seguir);
    }

    // --- El balance ---

    private void mostrarBalance() {
        if (balance.isVisible()) {
            return;
        }
        partida.guardar(); // el ciclo ya terminó: queda guardado aunque se cierre aquí
        tutorial.cancelar();
        cajon.cerrar();
        Jornada j = historia.getJornada();
        Guion.Linea dice = null;
        if (j.getLlegada() == Jornada.Llegada.EMERGENCIA) {
            dice = deAtigrardo("emergencia");
        } else if (historia.enLibros() < 0) {
            dice = deAtigrardo("balance en rojo");
        }
        if (dice == null) {
            dice = deAtigrardo(j.ganancia() >= 0 ? "ganancia" : "perdida");
        }
        balance.mostrar(dice, simulador.getModuloVuelo().getCopiloto().nombre());
        estacion(vista).pausar(true);
    }

    /** Algo que dice Atigrardo al ver el balance, al azar entre lo que hay en una sección del guion (null si no hay nada). */
    private Guion.Linea deAtigrardo(String seccion) {
        return guion.alAzar(seccion, new Random(partida.getSemilla() + historia.getNumero()), "jugador", partida.getJugador(),
                "aerolinea", Simulador.AEROLINEA, "caja", Dinero.corto(historia.caja()), "libros", Dinero.corto(historia.enLibros()),
                "capital", Dinero.corto(Economia.CAPITAL_INICIAL));
    }

    // --- Pausa ---

    private void alternarPausa() {
        if (pausa.isVisible()) {
            pausa.setVisible(false);
        } else {
            pausa.mostrar();
            partida.getVigia().pauso();
        }
        actualizarPausa();
    }

    /** Pone en pausa (o reanuda) el puesto que se ve, según lo que haya encima. */
    void actualizarPausa() {
        boolean p = pausa.isVisible() || tutorial.bloquea() || cartel.isVisible() || balance.isVisible()
                || conversacion.isVisible();
        if (p != pausado) {
            pausado = p;
            if (vista != null) {
                estacion(vista).pausar(p);
            }
        }
    }

    // --- Lo que se dice ---

    /** Un mensaje normal en la línea de abajo. */
    void decir(String texto) {
        mensaje.poner(texto, Tema.JUEGO_TEXTO);
    }

    /** Un error o algo malo, en rojo. */
    void error(String texto) {
        mensaje.poner(texto, Lapiz.aclarar(Tema.PELIGRO, 0.45));
    }

    /** Algo bueno, en verde y con confeti. */
    void celebrar(String texto) {
        mensaje.poner(texto, Lapiz.aclarar(Tema.PUESTO_HECHO, 0.45));
        confeti.lanzar();
    }

    /** Vuelve a leer todo lo que depende de cómo va la historia. */
    void refrescar() {
        if (vista == null || !historia.isActiva()) {
            return;
        }
        cabecera.refrescar();
        Etapa actual = historia.getEtapa();
        Estacion e = estacion(vista);
        if (actual == vista) {
            barra.setSeguir(e.textoSeguir(), e.listo());
        } else if (actual == Etapa.BALANCE) {
            barra.setSeguir("Ver el balance →", true);
        } else if (actual != Etapa.FINAL) {
            barra.setSeguir("Ir a " + actual + " →", true);
        }
        e.refrescar();
        barra.repaint();
    }

    // --- Piezas ---

    /** La línea de mensajes, en uno o dos renglones. */
    private static final class Mensaje extends JComponent {

        private String texto = " ";
        private Color color = Tema.JUEGO_TEXTO;

        void poner(String texto, Color color) {
            this.texto = texto;
            this.color = color;
            setToolTipText(texto);
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(400, 36);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            g2.setFont(Tema.NORMAL);
            FontMetrics fm = g2.getFontMetrics();
            Arreglo<String> renglones = Lapiz.partir(fm, texto, getWidth() - 60);
            int n = Math.min(2, renglones.longitud());
            int alto = n * (fm.getHeight() + 1);
            int y = (getHeight() - alto) / 2 + fm.getAscent();
            g2.setColor(color);
            for (int k = 0; k < n; k++) {
                String r = k == 1 && renglones.longitud() > 2 ? renglones.obtener(k) + "…" : renglones.obtener(k);
                g2.drawString(r, (getWidth() - fm.stringWidth(r)) / 2, y + k * (fm.getHeight() + 1));
            }
            g2.dispose();
        }
    }

    /** El puesto anterior, que se corre a un lado al cambiar. */
    private static final class Cortina extends Animada {

        private static final double DURACION = 0.32;
        private BufferedImage imagen;
        private int direccion;

        Cortina() {
            setOpaque(false);
            setVisible(false);
        }

        void correr(BufferedImage imagen, boolean haciaAdelante) {
            this.imagen = imagen;
            direccion = haciaAdelante ? -1 : 1;
            reiniciarTiempo();
            setVisible(true);
        }

        @Override
        void avanzar() {
            if (segundos() > DURACION) {
                setVisible(false);
                imagen = null;
            }
        }

        @Override
        public boolean contains(int x, int y) {
            return false;
        }

        @Override
        void dibujar(Graphics2D g2, double t) {
            if (imagen != null) {
                g2.drawImage(imagen, (int) (direccion * getWidth() * Lapiz.suave(t / DURACION)), 0, null);
            }
        }
    }

    /** Papelitos que caen al terminar bien un puesto. */
    private static final class Confeti extends Animada {

        private static final int CUANTOS = 70;
        private static final double DURACION = 1.8;
        private static final Color[] COLORES = {Tema.PUESTO_INDICE, Tema.PUESTO_RUTAS, Tema.PUESTO_PISTA, Tema.PUESTO_ASIENTOS,
            Tema.PUESTO_HECHO, Tema.JUEGO_ORO};

        Confeti() {
            setOpaque(false);
            setVisible(false);
        }

        void lanzar() {
            reiniciarTiempo();
            setVisible(true);
        }

        @Override
        void avanzar() {
            if (segundos() > DURACION) {
                setVisible(false);
            }
        }

        @Override
        public boolean contains(int x, int y) {
            return false;
        }

        @Override
        void dibujar(Graphics2D g2, double t) {
            Random r = new Random(7);
            for (int k = 0; k < CUANTOS; k++) {
                double angulo = -Math.PI / 2 + (r.nextDouble() - 0.5) * 1.9;
                double v = 420 + 620 * r.nextDouble();
                double x = getWidth() / 2.0 + v * Math.cos(angulo) * t + 12 * Math.sin(t * 9 + k);
                double y = getHeight() - 90 + v * Math.sin(angulo) * t + 620 * t * t;
                int lado = 6 + r.nextInt(7);
                double giro = t * (4 + r.nextDouble() * 8);
                int color = k % COLORES.length;
                Lapiz.conAlfa(g2, 1 - Math.max(0, t - DURACION + 0.5) / 0.5, () -> {
                    g2.setColor(COLORES[color]);
                    g2.fillRect((int) x, (int) y, (int) Math.max(2, lado * Math.abs(Math.cos(giro))), lado);
                });
            }
        }
    }

    /** Un cartel grande que aparece, se queda un momento y se va. */
    private static final class Cartel extends Animada {

        private static final double DURACION = 1.9;
        private String titulo = "";
        private String subtitulo = "";
        private Runnable despues = () -> { };

        Cartel() {
            setOpaque(false);
            setVisible(false);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    quitar(); // con un clic no hay que esperar
                }
            });
        }

        void mostrar(String titulo, String subtitulo, Runnable despues) {
            this.titulo = titulo;
            this.subtitulo = subtitulo;
            this.despues = despues;
            reiniciarTiempo();
            setVisible(true);
        }

        private void quitar() {
            if (!isVisible()) {
                return;
            }
            setVisible(false);
            Runnable accion = despues;
            despues = () -> { };
            accion.run();
        }

        @Override
        void avanzar() {
            if (segundos() > DURACION) {
                quitar();
            }
        }

        @Override
        void dibujar(Graphics2D g2, double t) {
            int w = getWidth();
            int h = getHeight();
            double entra = Lapiz.rebote(Math.min(1, t / 0.45));
            double sale = Lapiz.entre0y1((t - DURACION + 0.35) / 0.35);
            Lapiz.conAlfa(g2, 0.6 * (1 - sale) * Math.min(1, t / 0.2), () -> {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fillRect(0, 0, w, h);
            });
            Lapiz.conAlfa(g2, 1 - sale, () -> {
                int alto = 190;
                g2.setColor(Tema.PUESTO_RUTAS);
                g2.fillRect((int) (-w * (1 - Math.min(1, t / 0.3))), h / 2 - alto / 2, w, alto);
                g2.setColor(Tema.JUEGO_ORO);
                g2.fillRect((int) (w * (1 - Math.min(1, t / 0.3))), h / 2 - alto / 2, w, 6);
                g2.fillRect((int) (w * (1 - Math.min(1, t / 0.3))), h / 2 + alto / 2 - 6, w, 6);
                g2.setFont(Tema.JUEGO_TITULO.deriveFont((float) (72 * Math.max(0.1, entra))));
                Lapiz.conBordeCentrado(g2, titulo, w / 2.0, h / 2.0 - 18, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 6);
                g2.setFont(Tema.JUEGO_SUBTITULO);
                Lapiz.conBordeCentrado(g2, subtitulo, w / 2.0, h / 2.0 + 52, Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 3);
            });
        }
    }
}
