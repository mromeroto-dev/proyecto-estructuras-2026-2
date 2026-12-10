package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Retratos;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Asiento;
import estructuras.modelo.Especial;
import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasaporte;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ReglasMigracion;
import estructuras.simulacion.Visados;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;
import javax.swing.Timer;

/**
 * Dibujo del módulo de migración: la fila (cola) arriba, la ventanilla con
 * el pasajero, su pasaporte y su tiquete a la izquierda, la maleta y la mesa
 * (pilas) a la derecha y el manual del oficial abajo.
 *
 * Cada pasajero es un ícono con el color de su prioridad, la misma del
 * abordaje. En migración la prioridad no cambia el orden: la fila es una
 * cola normal y el primero que llega es el primero que pasa.
 *
 * Las animaciones solo cambian el dibujo (el módulo ya hizo el cambio): el
 * que llega entra por la derecha hasta el final de la fila; el que se llama
 * baja de la fila a la ventanilla mientras los demás avanzan un puesto; y al
 * decidir, el pasaporte recibe un sello (y, si el pasajero reclama por algo
 * que dejó en la mesa, su reclamo sale en su globo; si se llama al siguiente,
 * este espera al frente de la fila hasta que el reclamo se alcance a leer).
 *
 * @serial exclude
 */
public class LienzoMigracion extends PanelLienzo {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int MARGEN = 16;
    private static final int ANCHO_TARJETA = 236;
    private static final int ALTO_ENCABEZADO = 24;   // de la tarjeta del pasaporte y del tiquete
    private static final int ALTO_LINEA = 19;
    private static final int ANCHO_PUESTO = 66;      // lo que ocupa cada persona de la fila
    private static final int TAM_FILA = 36;          // diámetro del ícono en la fila (retrato de 32 px, x1)
    private static final int Y_FILA = 32;            // parte de arriba de los íconos de la fila
    private static final int TAM_VENTANILLA = 68;    // diámetro del ícono del pasajero en ventanilla (retrato x2)
    /** La maleta y la mesa son cuadrículas de COLUMNAS_PILA × FILAS_PILA: caben los 10 objetos de una maleta. */
    private static final int COLUMNAS_PILA = 2;
    private static final int FILAS_PILA = 5;
    private static final int ENTRE_CASILLAS = 6;
    /** El nombre de un objeto en una casilla chica: la letra diminuta, en negrita. */
    private static final Font LETRA_OBJETO_PEQUENA = Tema.DIMINUTA.deriveFont(Font.BOLD);
    private static final int Y_SECCIONES = 104;
    /** Dónde empieza la mesa del oficial: debajo del pasajero de la ventanilla. */
    private static final int Y_MESA = Y_SECCIONES + 10 + TAM_VENTANILLA + 14;
    /** El margen de las cosas que están sobre la mesa. */
    private static final int RELLENO_MESA = 14;
    /** Entre los papeles, la maleta y lo que se sacó. */
    private static final int ENTRE_COLUMNAS = 22;
    /** Lo que separa los objetos del borde de la maleta (o de su sitio en la mesa). */
    private static final int RELLENO_MALETA = 12;
    private static final int ANCHO_BASE = 820;         // la escena está pensada para este tamaño...
    private static final int ALTO_BASE = 620;
    private static final double ESCALA_MAXIMA = 1.6;   // ...y en pantallas grandes crece hasta esto
    private static final int ANCHO_MAXIMO = 1000;      // si aun así sobra ancho, la escena se centra

    // Tiempos (milisegundos) y velocidades (píxeles por milisegundo) de las animaciones
    private static final double VELOCIDAD_LLEGADA = 1.0;
    private static final int DURACION_LLAMADA = 450;
    private static final int CORRIMIENTO = 300;        // la fila avanza un puesto
    private static final int DURACION_SELLO = 1300;
    private static final int DURACION_RECLAMO = 3200;  // el sello dura más si hay un reclamo que leer
    private static final int MINIMO_RECLAMO = 2200;    // si se llama al siguiente, el reclamo sigue al menos esto

    private final ModuloMigracion migracion;
    private final Timer reloj = new Timer(15, e -> avanzar());

    private Expediente llegando;      // el que entra a la fila (uno a la vez), o null
    private long inicioLlegada;
    private boolean corriendo;        // la fila avanza porque alguien pasó a la ventanilla
    private long inicioCorrimiento;
    private Expediente llamado;       // el que baja de la fila a la ventanilla, o null
    private long inicioLlamada;
    private Expediente atendido;      // el que acaba de recibir el sello, o null
    private boolean aprobado;
    private String reclamo;           // lo que dijo al irse, o null
    private long inicioSello;

    /**
     * Crea el dibujo de la migración.
     *
     * @param migracion el módulo que se dibuja
     */
    public LienzoMigracion(ModuloMigracion migracion) {
        super("");
        this.migracion = migracion;
        Retratos.cargar();
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
    }

    // --- Animaciones (las llaman PanelMigracion y EstacionMigracion justo después de cambiar el módulo) ---

    /**
     * Anima al pasajero que acaba de llegar: entra por la derecha hasta el final de la fila.
     *
     * @param e el que llega
     */
    public void animarLlegada(Expediente e) {
        terminarFila();
        llegando = e;
        inicioLlegada = ahora();
        reloj.start();
    }

    /**
     * Anima al que acaba de pasar a la ventanilla: baja de la fila y los demás
     * avanzan. Si el anterior todavía está reclamando, espera al frente de la
     * fila hasta que el reclamo se alcance a leer.
     *
     * @param e el que pasa
     */
    public void animarLlamada(Expediente e) {
        terminarFila();
        long inicio = ahora();
        if (atendido != null && reclamo != null) {
            inicio = Math.max(inicio, inicioSello + MINIMO_RECLAMO);
        } else {
            terminarVentanilla();
        }
        llamado = e;
        corriendo = true;
        inicioLlamada = inicio;
        inicioCorrimiento = inicio;
        reloj.start();
    }

    /**
     * Anima la decisión: el sello sobre el pasaporte y, si lo hay, el reclamo del pasajero.
     *
     * @param e        el que se va
     * @param aprobado true si se aprobó
     * @param reclamo  lo que reclama, o null
     */
    public void animarDecision(Expediente e, boolean aprobado, String reclamo) {
        terminarVentanilla();
        atendido = e;
        this.aprobado = aprobado;
        this.reclamo = reclamo;
        inicioSello = ahora();
        reloj.start();
    }

    /**
     * Indica si alguien va entrando a la fila.
     *
     * @return true mientras entra
     */
    public boolean hayLlegadaEnCurso() {
        return llegando != null;
    }

    /** Termina de una vez lo que mueve la fila (la llegada y el avance). */
    public void terminarFila() {
        llegando = null;
        corriendo = false;
        repaint();
    }

    /** Termina de una vez lo de la ventanilla (el que baja y el sello). */
    public void terminarVentanilla() {
        if (llamado != null) {
            corriendo = false; // si esperaba a que terminara un reclamo, la fila tampoco había avanzado
        }
        llamado = null;
        atendido = null;
        repaint();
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
        if (llamado != null && t - inicioLlamada >= DURACION_LLAMADA) {
            llamado = null;
        }
        boolean llegaElSiguiente = llamado != null && t >= inicioLlamada;
        if (atendido != null && (llegaElSiguiente || t - inicioSello >= (reclamo == null ? DURACION_SELLO : DURACION_RECLAMO))) {
            atendido = null;
        }
        if (llegando == null && !corriendo && llamado == null && atendido == null) {
            reloj.stop();
        }
        repaint();
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    /** Arranca y termina despacio (de 0 a 1). */
    private static double suave(double u) {
        return 0.5 - 0.5 * Math.cos(Math.PI * u);
    }

    /** El progreso de una animación: 0 si todavía no empieza y 1 si ya terminó. */
    private static double entre0y1(double u) {
        return Math.max(0, Math.min(1, u));
    }

    private static Color colorDe(Expediente e) {
        if (e.getEspecial() != null) {
            return e.getEspecial().tipo() == Especial.Tipo.DIAN ? Tema.ESPECIAL_DIAN : Tema.ESPECIAL_RECOMENDADO;
        }
        return LienzoAbordaje.colorDe(Grupo.de(e.getPasajero()));
    }

    /** Una persona: su retrato en el círculo de su color. Los especiales (ver Especial) tienen el suyo. */
    private void dibujarPersona(Graphics2D g2, Expediente e, int cx, int cy, int diametro) {
        Especial especial = e.getEspecial();
        BufferedImage retrato = especial == null ? Retratos.de(e.getPasajero().getFigura())
                : Sprites.de("especiales/" + especial.dibujo());
        dibujarPasajero(g2, retrato, cx, cy, diametro, colorDe(e));
        if (especial == null) {
            return;
        }
        double d = diametro;
        if (retrato == null && especial.tipo() == Especial.Tipo.RECOMENDADO) {
            // Mientras no tenga su sprite: las gafas oscuras de incógnito
            g2.setColor(Tema.MENU_FONDO);
            g2.fill(new RoundRectangle2D.Double(cx - 0.2 * d, cy - 0.21 * d, 0.17 * d, 0.1 * d, 0.06 * d, 0.06 * d));
            g2.fill(new RoundRectangle2D.Double(cx + 0.03 * d, cy - 0.21 * d, 0.17 * d, 0.1 * d, 0.06 * d, 0.06 * d));
            g2.fill(new RoundRectangle2D.Double(cx - 0.2 * d, cy - 0.21 * d, 0.4 * d, 0.03 * d, 0, 0));
        }
        if (especial.tipo() == Especial.Tipo.DIAN) {
            // El letrero, abajo
            double w = 0.72 * d;
            double h = Math.max(11, 0.24 * d);
            g2.setColor(Tema.MENU_FONDO);
            g2.fill(new RoundRectangle2D.Double(cx - w / 2 - 1, cy + 0.5 * d - h + 1, w + 2, h + 2, 6, 6));
            g2.setColor(Tema.JUEGO_ORO);
            g2.fill(new RoundRectangle2D.Double(cx - w / 2, cy + 0.5 * d - h + 2, w, h, 6, 6));
            g2.setFont(Tema.DIMINUTA.deriveFont((float) (0.78 * h)));
            g2.setColor(Tema.MENU_FONDO);
            dibujarTextoCentrado(g2, "DIAN", cx, (int) (cy + 0.5 * d - h / 2 + 2));
        }
    }

    // --- Dibujo ---

    @Override
    protected void dibujar(Graphics2D g2) {
        long t = ahora();
        // En una pantalla grande la escena se agranda y se centra, en vez de quedar en una esquina
        g2.scale(escala(), escala());
        g2.translate(desplazamiento(), 0);
        dibujarFila(g2, t);
        dibujarVentanilla(g2, MARGEN, Y_SECCIONES, t);

        // La mesa del oficial: los papeles y el manual a la izquierda, la maleta abierta en el medio y,
        // a la derecha, lo que se va sacando de ella (las dos son pilas)
        dibujarEscritorio(g2);
        int xMaleta = xPapeles() + ANCHO_TARJETA + ENTRE_COLUMNAS;
        int anchoColumna = anchoColumna();
        int yBase = alto() - MARGEN - RELLENO_MESA;
        dibujarMaleta(g2, xMaleta, anchoColumna, yBase);
        dibujarMesa(g2, xMaleta + anchoColumna + ENTRE_COLUMNAS, anchoColumna, yBase);
        dibujarPapeles(g2, t);
        dibujarManual(g2, xPapeles(), yManual(), ANCHO_TARJETA, yBase - yManual());

        dibujarLlamado(g2, t);
    }

    /** La mesa, a todo lo ancho debajo de la ventanilla: su sprite o una tabla de madera con el borde de adelante. */
    private void dibujarEscritorio(Graphics2D g2) {
        int x = MARGEN;
        int ancho = anchoEscena() - 2 * MARGEN;
        int alto = alto() - MARGEN - Y_MESA;
        if (Sprites.marco(g2, "migracion/mesa", x, Y_MESA, ancho, alto)) {
            return;
        }
        g2.setColor(Tema.MESA_BORDE);
        g2.fillRoundRect(x, Y_MESA, ancho, alto, 14, 14);
        g2.setColor(Tema.MESA);
        g2.fillRoundRect(x + 2, Y_MESA + 2, ancho - 4, alto - 10, 12, 12);
        // Unas vetas, para que se vea de madera
        g2.setColor(Tema.MESA_BORDE);
        Composite antes = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f));
        for (int y = Y_MESA + 22; y < Y_MESA + alto - 16; y += 26) {
            g2.drawLine(x + 10, y, x + ancho - 10, y + 3);
        }
        g2.setComposite(antes);
    }

    /** x de los papeles (pasaporte y tiquete) y del manual, sobre la mesa. */
    private static int xPapeles() {
        return MARGEN + RELLENO_MESA;
    }

    /** y del pasaporte, sobre la mesa. */
    private static int yPapeles() {
        return Y_MESA + RELLENO_MESA;
    }

    /** y del manual: debajo del tiquete. */
    private static int yManual() {
        return yPapeles() + altoTarjeta(3) + 10 + altoTarjeta(2) + 14;
    }

    /** Ancho de la maleta y de la columna de lo que se saca: lo que quede, entre 100 y 220. */
    private int anchoColumna() {
        int disponible = anchoEscena() - MARGEN - RELLENO_MESA - (xPapeles() + ANCHO_TARJETA + 2 * ENTRE_COLUMNAS);
        return Math.max(100, Math.min(220, disponible / 2));
    }

    // --- Tamaño de la escena ---
    // Todo se dibuja en coordenadas de la escena: escala() las agranda en pantallas grandes, y
    // desplazamiento() centra la escena si sobra ancho aun así.

    /** Cuánto se agranda la escena: nada hasta ANCHO_BASE × ALTO_BASE, y como mucho ESCALA_MAXIMA. */
    private double escala() {
        double cabe = Math.min(getWidth() / (double) ANCHO_BASE, getHeight() / (double) ALTO_BASE);
        return Math.max(1, Math.min(ESCALA_MAXIMA, cabe));
    }

    /** Ancho del lienzo en coordenadas de la escena. */
    private int anchoLienzo() {
        return (int) (getWidth() / escala());
    }

    /** Alto del lienzo en coordenadas de la escena. */
    private int alto() {
        return (int) (getHeight() / escala());
    }

    /** Ancho de la escena: el del lienzo, sin pasar de ANCHO_MAXIMO. */
    private int anchoEscena() {
        return Math.min(anchoLienzo(), ANCHO_MAXIMO);
    }

    /** Cuánto se corre la escena a la derecha para quedar centrada. */
    private int desplazamiento() {
        return (anchoLienzo() - anchoEscena()) / 2;
    }

    /** x del borde derecho del lienzo, en coordenadas de la escena (por ahí entran los que llegan). */
    private int bordeDerecho() {
        return anchoLienzo() - desplazamiento();
    }

    // --- Fila (cola) y marcador ---

    /** Cuántas personas caben a lo ancho de la fila. */
    private int puestosFila() {
        return Math.max(1, (anchoEscena() - 2 * MARGEN) / ANCHO_PUESTO);
    }

    /** x del centro del puesto de la fila (puede ser fraccionario mientras se mueve). */
    private int xPuesto(double puesto) {
        return (int) Math.round(MARGEN + 26 + puesto * ANCHO_PUESTO);
    }

    private void dibujarFila(Graphics2D g2, long t) {
        int n = migracion.personasEnFila();
        dibujarEtiqueta(g2, "FILA (" + n + ")", MARGEN, 24);
        dibujarMarcador(g2, 24);

        int otros = llegando != null ? n - 1 : n;   // el que llega es el último de la fila
        if (otros == 0 && llegando == null) {
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString("La fila está vacía", MARGEN, Y_FILA + TAM_FILA / 2 + 5);
            return;
        }
        int caben = puestosFila();
        boolean hayMas = otros > caben;              // si no caben todos, el último puesto dice "+N"
        int visibles = hayMas ? caben - 1 : otros;

        // Si alguien pasó a la ventanilla, los demás vienen un puesto atrás y avanzan
        double atras = corriendo ? 1 - suave(entre0y1((t - inicioCorrimiento) / (double) CORRIMIENTO)) : 0;
        Shape recorte = g2.getClip();
        if (hayMas) {
            g2.clipRect(0, 0, xPuesto(caben - 1) - ANCHO_PUESTO / 2, Y_SECCIONES - 14); // lo que sale del "+N" aparece detrás de él
        }
        for (int i = 0; i < visibles; i++) {
            dibujarEnFila(g2, migracion.enFila(i), xPuesto(i + atras), i == 0 && !corriendo);
        }
        g2.setClip(recorte);
        if (hayMas) {
            dibujarMas(g2, xPuesto(caben - 1), otros - visibles);
        }
        if (llegando != null) {
            double u = Math.min(1, (t - inicioLlegada) / (double) duracionLlegada());
            double desde = bordeDerecho() + TAM_FILA;
            double hasta = xPuesto(destinoLlegada());
            // Entra rápido y frena al llegar a su puesto
            double frenado = 1 - (1 - u) * (1 - u);
            dibujarEnFila(g2, llegando, (int) Math.round(desde + frenado * (hasta - desde)), false);
        }
    }

    /** Puesto al que entra el que llega: el último de la fila, o el "+N" si no cabe. */
    private int destinoLlegada() {
        return Math.min(migracion.personasEnFila() - 1, puestosFila() - 1);
    }

    private int duracionLlegada() {
        double distancia = bordeDerecho() + TAM_FILA - xPuesto(destinoLlegada());
        return (int) Math.max(250, Math.min(900, distancia / VELOCIDAD_LLEGADA));
    }

    /** Una persona de la fila: su ícono con el color de su prioridad y su nombre debajo. */
    private void dibujarEnFila(Graphics2D g2, Expediente e, int centroX, boolean siguiente) {
        int centroY = Y_FILA + TAM_FILA / 2;
        if (siguiente) {
            Stroke anterior = g2.getStroke();
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(Tema.TEXTO);
            g2.drawOval(centroX - TAM_FILA / 2 - 3, centroY - TAM_FILA / 2 - 3, TAM_FILA + 6, TAM_FILA + 6);
            g2.setStroke(anterior);
        }
        dibujarPersona(g2, e, centroX, centroY, TAM_FILA);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(siguiente ? Tema.TEXTO : Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, primerNombre(e), centroX, Y_FILA + TAM_FILA + 10);
    }

    /** El último puesto cuando no caben todos: cuántos más hay detrás. */
    private void dibujarMas(Graphics2D g2, int centroX, int cuantos) {
        int centroY = Y_FILA + TAM_FILA / 2;
        g2.setColor(Tema.FONDO);
        g2.fillOval(centroX - TAM_FILA / 2, centroY - TAM_FILA / 2, TAM_FILA, TAM_FILA);
        g2.setColor(Tema.BORDE);
        g2.drawOval(centroX - TAM_FILA / 2, centroY - TAM_FILA / 2, TAM_FILA, TAM_FILA);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, "+" + cuantos, centroX, centroY);
        dibujarTextoCentrado(g2, "más", centroX, Y_FILA + TAM_FILA + 10);
    }

    private void dibujarMarcador(Graphics2D g2, int y) {
        String aciertos = "Aciertos " + migracion.getAciertos();
        String separador = "   ·   ";
        String errores = "Errores " + migracion.getErrores();
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        int x = anchoEscena() - MARGEN - fm.stringWidth(aciertos + separador + errores);
        g2.setColor(Tema.EXITO);
        g2.drawString(aciertos, x, y);
        x += fm.stringWidth(aciertos);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(separador, x, y);
        x += fm.stringWidth(separador);
        g2.setColor(migracion.getErrores() > 0 ? Tema.PELIGRO : Tema.TEXTO_SUAVE);
        g2.drawString(errores, x, y);
    }

    /** El que pasa a la ventanilla: baja de la fila y crece hasta su lugar (va encima de todo). */
    private void dibujarLlamado(Graphics2D g2, long t) {
        if (llamado == null) {
            return;
        }
        if (t < inicioLlamada) {
            // Espera al frente de la fila, marcado como el siguiente, a que el anterior termine de reclamar
            dibujarEnFila(g2, llamado, xPuesto(0), true);
            return;
        }
        double u = suave(entre0y1((t - inicioLlamada) / (double) DURACION_LLAMADA));
        double x0 = xPuesto(0);
        double y0 = Y_FILA + TAM_FILA / 2.0;
        double x1 = MARGEN + TAM_VENTANILLA / 2.0;
        double y1 = Y_SECCIONES + 10 + TAM_VENTANILLA / 2.0;
        int diametro = (int) Math.round(TAM_FILA + u * (TAM_VENTANILLA - TAM_FILA));
        dibujarPersona(g2, llamado, (int) Math.round(x0 + u * (x1 - x0)), (int) Math.round(y0 + u * (y1 - y0)), diametro);
    }

    // --- Ventanilla: el pasajero, el pasaporte y el tiquete ---

    /**
     * La ventanilla, arriba de la mesa: el pasajero que se atiende (o el que
     * acaba de decidirse) con lo que dice al lado. Sus papeles están sobre la
     * mesa (ver dibujarPapeles).
     */
    private void dibujarVentanilla(Graphics2D g2, int x, int y, long t) {
        dibujarEtiqueta(g2, "VENTANILLA · hoy " + migracion.getFecha().format(FORMATO_FECHA), x, y);
        // A la derecha, la cuenta del oficial
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        String cuenta = "Aprobados " + migracion.cantidadAprobados() + " · Rechazados " + migracion.cantidadRechazados()
                + " · Decomisados " + migracion.cantidadDecomisados();
        g2.drawString(cuenta, anchoEscena() - MARGEN - g2.getFontMetrics().stringWidth(cuenta), y);
        int yPasajero = y + 10;
        int anchoGlobo = Math.min(440, anchoEscena() - 2 * MARGEN - TAM_VENTANILLA - 6);
        Sprites.marco(g2, "migracion/ventanilla", x - 6, yPasajero - 6, TAM_VENTANILLA + 6 + anchoGlobo + 12, TAM_VENTANILLA + 12);

        if (atendido != null) {
            // Acaba de decidir: él y, si reclamó, lo que dijo
            dibujarPasajeroEnVentanilla(g2, atendido, x, yPasajero, anchoGlobo, reclamo, true);
            return;
        }
        Expediente e = migracion.getEnVentanilla();
        if (e == null) {
            g2.setColor(Tema.BORDE);
            g2.drawOval(x, yPasajero, TAM_VENTANILLA, TAM_VENTANILLA);
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString("Ventanilla libre", x + TAM_VENTANILLA + 14, yPasajero + TAM_VENTANILLA / 2 - 4);
            g2.setFont(Tema.PEQUENA);
            g2.drawString("Llama al siguiente de la fila", x + TAM_VENTANILLA + 14, yPasajero + TAM_VENTANILLA / 2 + 14);
            return;
        }
        if (llamado != e) { // si va bajando de la fila, aparece cuando llegue
            dibujarPasajeroEnVentanilla(g2, e, x, yPasajero, anchoGlobo, migracion.getFrase(), false);
        }
    }

    /** El pasajero de la ventanilla: su retrato con lo que dice al lado. */
    private void dibujarPasajeroEnVentanilla(Graphics2D g2, Expediente e, int x, int yPasajero, int anchoGlobo, String dice,
            boolean esReclamo) {
        dibujarPersona(g2, e, x + TAM_VENTANILLA / 2, yPasajero + TAM_VENTANILLA / 2, TAM_VENTANILLA);
        if (dice != null) {
            dibujarGlobo(g2, x + TAM_VENTANILLA + 6, yPasajero + TAM_VENTANILLA / 2, anchoGlobo, dice,
                    esReclamo ? Tema.ADVERTENCIA : Tema.BORDE);
        }
        if (e.getEspecial() != null) {
            // Al lado del globo, de parte de quién viene
            boolean dian = e.getEspecial().tipo() == Especial.Tipo.DIAN;
            String letrero = dian ? "VISITA DE LA DIAN" : "DE PARTE DE ATIGRARDO";
            g2.setFont(Tema.PEQUENA_NEGRITA);
            int xl = x + TAM_VENTANILLA + 6 + anchoGlobo + 12;
            int w = Math.min(g2.getFontMetrics().stringWidth(letrero) + 24, anchoEscena() - MARGEN - xl);
            int yl = yPasajero + TAM_VENTANILLA / 2 - 15;
            g2.setColor(colorDe(e));
            g2.fillRoundRect(xl, yl, w, 30, 14, 14);
            g2.setColor(Tema.TEXTO_SOBRE_COLOR);
            dibujarTextoCentrado(g2, letrero, xl + w / 2, yl + 15);
        }
    }

    /**
     * Los papeles del que se atiende, sobre la mesa: su pasaporte (nombre,
     * vencimiento, visa y nacionalidad) y su tiquete (nombre, prioridad y, en
     * el juego, el asiento). Al decidir, el pasaporte recibe el sello.
     */
    private void dibujarPapeles(Graphics2D g2, long t) {
        int x = xPapeles();
        int y = yPapeles();
        if (atendido != null) {
            dibujarDocumentos(g2, atendido, x, y);
            dibujarSello(g2, x, y, t);
            return;
        }
        Expediente e = migracion.getEnVentanilla();
        if (e == null || llamado == e) {
            // Sin nadie (o mientras baja de la fila): el lugar de los papeles, vacío
            g2.setColor(Tema.MESA_BORDE);
            Stroke antes = g2.getStroke();
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {5f, 4f}, 0f));
            g2.drawRoundRect(x, y, ANCHO_TARJETA, altoTarjeta(3) + 10 + altoTarjeta(2), 10, 10);
            g2.setStroke(antes);
            g2.setFont(Tema.PEQUENA);
            dibujarTextoCentrado(g2, "Aquí van el pasaporte y el tiquete", x + ANCHO_TARJETA / 2,
                    y + (altoTarjeta(3) + 10 + altoTarjeta(2)) / 2);
            return;
        }
        dibujarDocumentos(g2, e, x, y);
    }

    /** El pasaporte y, debajo, el tiquete de un pasajero. */
    private void dibujarDocumentos(Graphics2D g2, Expediente e, int x, int yPasaporte) {
        Pasaporte p = e.getPasaporte();
        if (e.getEspecial() != null && e.getEspecial().tipo() == Especial.Tipo.DIAN) {
            // La DIAN no trae pasaporte ni tiquete: trae un carné y preguntas
            dibujarTarjeta(g2, x, yPasaporte, "CARNÉ · DIAN", Tema.ESPECIAL_DIAN, 3);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.TEXTO);
            g2.drawString("Nombre: " + p.getNombre(), x + 10, linea(yPasaporte, 0));
            g2.drawString("Motivo: inspección", x + 10, linea(yPasaporte, 1));
            g2.drawString("Viaja: no. Pregunta.", x + 10, linea(yPasaporte, 2));
            return;
        }
        int altoPasaporte = dibujarTarjeta(g2, x, yPasaporte, "PASAPORTE", Tema.PRIMARIO_PRESIONADO, 3);
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("Nombre: " + p.getNombre(), x + 10, linea(yPasaporte, 0));
        g2.drawString("Vence: " + p.getVencimiento().format(FORMATO_FECHA), x + 10, linea(yPasaporte, 1));
        String visa = "Visa: " + (p.isTieneVisa() ? "Sí" : "No");
        g2.drawString(visa, x + ANCHO_TARJETA - 10 - fm.stringWidth(visa), linea(yPasaporte, 1));
        g2.drawString("Nacionalidad: " + p.getNacionalidad(), x + 10, linea(yPasaporte, 2));

        int yTiquete = yPasaporte + altoPasaporte + 10;
        // En el juego, el pasajero ya trae su asiento
        Asiento asiento = e.getPasajero().getAsiento();
        dibujarTarjeta(g2, x, yTiquete, e.getEspecial() != null ? "TIQUETE · CORTESÍA"
                : asiento == null ? "TIQUETE" : "TIQUETE · ASIENTO " + asiento.codigo(), Tema.MENU_SELECCION, 2);
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Nombre: " + e.getPasajero().getNombre(), x + 10, linea(yTiquete, 0));
        dibujarPrioridad(g2, Grupo.de(e.getPasajero()), x + 10, linea(yTiquete, 1), x + ANCHO_TARJETA - 10);
    }

    /** "Prioridad: (n) Grupo", con el número en un círculo del color del grupo. */
    private void dibujarPrioridad(Graphics2D g2, Grupo grupo, int x, int base, int xMax) {
        String etiqueta = "Prioridad: ";
        g2.drawString(etiqueta, x, base);
        x += g2.getFontMetrics().stringWidth(etiqueta);
        Color color = LienzoAbordaje.colorDe(grupo);
        g2.setColor(color);
        g2.fillOval(x, base - 13, 16, 16);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.PEQUENA);
        dibujarTextoCentrado(g2, String.valueOf(grupo.prioridad()), x + 8, base - 5);
        x += 22;
        // El nombre del grupo, en pequeño si no cabe
        g2.setFont(Tema.NEGRITA);
        if (x + g2.getFontMetrics().stringWidth(grupo.toString()) > xMax) {
            g2.setFont(Tema.PEQUENA);
        }
        g2.setColor(color);
        g2.drawString(grupo.toString(), x, base);
    }

    /** Globo de diálogo con la cola hacia la izquierda (hacia el pasajero), centrado en centroY. */
    private void dibujarGlobo(Graphics2D g2, int x, int centroY, int ancho, String texto, Color borde) {
        g2.setFont(Tema.PEQUENA);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<String> lineas = partirEnLineas(fm, texto, ancho - 22);
        int alto = lineas.longitud() * fm.getHeight() + 12;
        int y = centroY - alto / 2;
        int xCuerpo = x + 8;

        if (!Sprites.marco(g2, "migracion/globo", xCuerpo, y, ancho - 8, alto)) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(xCuerpo, y, ancho - 8, alto, 12, 12);
            g2.setColor(borde);
            g2.drawRoundRect(xCuerpo, y, ancho - 9, alto - 1, 12, 12);
            // La cola tapa el borde donde se une con el globo
            g2.setColor(Tema.PANEL);
            g2.fillPolygon(new int[] {x, xCuerpo + 1, xCuerpo + 1}, new int[] {centroY, centroY - 6, centroY + 6}, 3);
            g2.setColor(borde);
            g2.drawLine(x, centroY, xCuerpo, centroY - 6);
            g2.drawLine(x, centroY, xCuerpo, centroY + 6);
        }

        g2.setColor(Tema.TEXTO);
        for (int i = 0; i < lineas.longitud(); i++) {
            g2.drawString(lineas.obtener(i), xCuerpo + 7, y + 6 + fm.getAscent() + i * fm.getHeight());
        }
    }

    /** Sello de APROBADO o RECHAZADO sobre el pasaporte: cae grande y se asienta. */
    private void dibujarSello(Graphics2D g2, int x, int yPasaporte, long t) {
        double u = suave(Math.min(1, (t - inicioSello) / 200.0));
        double escala = 1.6 - 0.6 * u;
        String texto = aprobado ? "APROBADO" : "RECHAZADO";
        Color color = aprobado ? Tema.EXITO : Tema.PELIGRO;

        Graphics2D g = (Graphics2D) g2.create();
        g.translate(x + ANCHO_TARJETA / 2, yPasaporte + altoTarjeta(3) / 2 + 4);
        g.rotate(Math.toRadians(-10));
        g.scale(escala, escala);
        g.setFont(Tema.TITULO);
        FontMetrics fm = g.getFontMetrics();
        int ancho = fm.stringWidth(texto) + 24;
        int alto = fm.getHeight() + 8;
        if (Sprites.imagen(g, aprobado ? "migracion/sello_aprobado" : "migracion/sello_rechazado", -ancho / 2, -ancho / 4, ancho,
                ancho / 2)) {
            g.dispose();
            return;
        }
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
        g.fillRoundRect(-ancho / 2, -alto / 2, ancho, alto, 10, 10);
        g.setColor(color);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(-ancho / 2, -alto / 2, ancho, alto, 10, 10);
        dibujarTextoCentrado(g, texto, 0, 0);
        g.dispose();
    }

    /** Tarjeta con encabezado de color y espacio para tantas líneas de texto. Devuelve su alto. */
    private int dibujarTarjeta(Graphics2D g2, int x, int y, String titulo, Color color, int lineas) {
        int alto = altoTarjeta(lineas);
        if (!Sprites.marco(g2, "migracion/documento", x, y, ANCHO_TARJETA, alto)) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, ANCHO_TARJETA, alto, 10, 10);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, y, ANCHO_TARJETA, alto, 10, 10);
        }
        dibujarCaja(g2, x, y, ANCHO_TARJETA, ALTO_ENCABEZADO, titulo, color);
        return alto;
    }

    private static int altoTarjeta(int lineas) {
        return ALTO_ENCABEZADO + lineas * ALTO_LINEA + 8;
    }

    /** y de la línea de texto i dentro de una tarjeta que empieza en yTarjeta. */
    private static int linea(int yTarjeta, int i) {
        return yTarjeta + ALTO_ENCABEZADO + 17 + i * ALTO_LINEA;
    }

    // --- Maleta y mesa (pilas) ---

    private void dibujarMaleta(Graphics2D g2, int x, int ancho, int yBase) {
        Expediente e = migracion.getEnVentanilla();
        boolean enCamino = e != null && llamado == e;   // su maleta aparece cuando llegue a la ventanilla
        int n = enCamino ? 0 : migracion.objetosEnMaleta();
        int yEtiqueta = Y_MESA + RELLENO_MESA + 10;
        dibujarEtiquetaEnMesa(g2, "MALETA (" + n + ")", x, yEtiqueta);

        if (e == null || enCamino) {
            return;
        }
        if (!e.tieneMaleta()) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.MESA_BORDE);
            dibujarTextoCentrado(g2, "No trae maleta", x + ancho / 2, yEtiqueta + 40);
            return;
        }
        dibujarMaletaAbierta(g2, x, ancho, yEtiqueta + 14, yBase);
        if (migracion.maletaRevisada()) {
            g2.setFont(Tema.PEQUENA_NEGRITA);
            g2.setColor(Tema.EXITO);
            String revisada = "revisada";
            g2.drawString(revisada, x + ancho - g2.getFontMetrics().stringWidth(revisada), yEtiqueta);
        }
        // Lo que no se ha sacado no se ve (en una pila solo se alcanza la cima);
        // lo que se revisó y se guardó de nuevo sí muestra su dibujo y su nombre
        dibujarPila(g2, areaPila(x, ancho, yBase), n, migracion::enMaleta, true);
    }

    /** La maleta abierta sobre la mesa: su sprite o una de cuero con su forro y su manija. */
    private void dibujarMaletaAbierta(Graphics2D g2, int x, int ancho, int arriba, int yBase) {
        int alto = yBase + 6 - arriba;
        if (Sprites.marco(g2, "migracion/maleta", x, arriba, ancho, alto)) {
            return;
        }
        g2.setColor(Tema.MALETA);
        g2.fillRoundRect(x + ancho / 2 - 22, arriba - 8, 44, 14, 10, 10);           // la manija
        g2.setColor(Tema.MESA);
        g2.fillRoundRect(x + ancho / 2 - 14, arriba - 3, 28, 6, 4, 4);
        g2.setColor(Tema.MALETA);
        g2.fillRoundRect(x, arriba, ancho, alto, 14, 14);                           // el cuero
        g2.setColor(Tema.MALETA_FORRO);
        g2.fillRoundRect(x + 6, arriba + 6, ancho - 12, alto - 12, 10, 10);          // el forro
    }

    private void dibujarMesa(Graphics2D g2, int x, int ancho, int yBase) {
        int n = migracion.objetosEnMesa();
        int yEtiqueta = Y_MESA + RELLENO_MESA + 10;
        dibujarEtiquetaEnMesa(g2, (ancho >= 170 ? "SOBRE LA MESA (" : "MESA (") + n + ")", x, yEtiqueta);
        // Donde se van poniendo: una bandeja sobre la madera (o su sprite)
        int arriba = yEtiqueta + 14;
        if (!Sprites.marco(g2, "migracion/bandeja", x, arriba, ancho, yBase + 6 - arriba)) {
            g2.setColor(Tema.BANDEJA);
            g2.fillRoundRect(x, arriba, ancho, yBase + 6 - arriba, 12, 12);
            g2.setColor(Tema.MANUAL_BORDE);
            g2.drawRoundRect(x, arriba, ancho, yBase + 6 - arriba, 12, 12);
        }
        dibujarPila(g2, areaPila(x, ancho, yBase), n, migracion::enMesa, false);
    }

    // --- La cuadrícula de una pila ---
    // La maleta y lo que se saca son pilas de a lo más 10 objetos: se ven como una cuadrícula de
    // COLUMNAS_PILA × FILAS_PILA que se llena desde abajo, de izquierda a derecha, así que el último
    // que entró (la cima) es el de más arriba. Cada objeto visto muestra su dibujo grande y, debajo,
    // su nombre.

    /** Dónde va la cuadrícula: dentro de la maleta, o del sitio de la mesa, de la columna en x. */
    private static Rectangle areaPila(int x, int ancho, int yBase) {
        int arriba = Y_MESA + RELLENO_MESA + 10 + 14 + RELLENO_MALETA; // debajo de la etiqueta, con el borde de la maleta
        return new Rectangle(x + RELLENO_MALETA, arriba, ancho - 2 * RELLENO_MALETA, yBase - 4 - arriba);
    }

    /** Cuántas filas tiene la cuadrícula: FILAS_PILA, o más si llegaran a ser más objetos. */
    private static int filasPila(int n) {
        return Math.max(FILAS_PILA, (n + COLUMNAS_PILA - 1) / COLUMNAS_PILA);
    }

    /** La casilla número desdeAbajo (0 es la de abajo a la izquierda, la primera que se llena). */
    private static Rectangle casilla(Rectangle area, int filas, int desdeAbajo) {
        int ancho = (area.width - (COLUMNAS_PILA - 1) * ENTRE_CASILLAS) / COLUMNAS_PILA;
        int alto = (area.height - (filas - 1) * ENTRE_CASILLAS) / filas;
        int columna = desdeAbajo % COLUMNAS_PILA;
        int fila = filas - 1 - desdeAbajo / COLUMNAS_PILA; // la fila 0 es la de arriba
        return new Rectangle(area.x + columna * (ancho + ENTRE_CASILLAS), area.y + fila * (alto + ENTRE_CASILLAS),
                ancho, alto);
    }

    /**
     * Una pila de n objetos como cuadrícula: las casillas vacías y, en las que
     * tocan, sus objetos (el k = 0 es la cima).
     *
     * @param ocultarSinRevisar true en la maleta: lo que todavía no se ha sacado se ve como «?»
     */
    private void dibujarPila(Graphics2D g2, Rectangle area, int n, IntFunction<ObjetoMaleta> objeto,
            boolean ocultarSinRevisar) {
        int filas = filasPila(n);
        for (int c = n; c < filas * COLUMNAS_PILA; c++) {
            dibujarCasillaVacia(g2, casilla(area, filas, c));
        }
        for (int k = 0; k < n; k++) {
            ObjetoMaleta o = objeto.apply(k);
            Rectangle r = casilla(area, filas, n - 1 - k);
            if (ocultarSinRevisar && !o.isRevisado()) {
                dibujarObjetoOculto(g2, r, k == 0);
            } else {
                dibujarObjeto(g2, o.getNombre(), r, k == 0);
            }
        }
        if (n > 0) {
            dibujarCima(g2, casilla(area, filas, n - 1));
        }
    }

    /** Una casilla libre: su sprite o un recuadro tenue. */
    private void dibujarCasillaVacia(Graphics2D g2, Rectangle r) {
        if (Sprites.marco(g2, "migracion/casilla", r.x, r.y, r.width, r.height)) {
            return;
        }
        Composite antes = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        g2.setColor(Tema.MESA_BORDE);
        g2.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, 8, 8);
        g2.setComposite(antes);
    }

    /**
     * Un objeto ya visto: su dibujo (el sprite objetos/..., agrandado sin
     * suavizar a un múltiplo de su tamaño) y su nombre debajo, en una o dos
     * líneas. La cima lleva el borde de color.
     */
    private void dibujarObjeto(Graphics2D g2, String nombre, Rectangle r, boolean cima) {
        boolean conSprite = Sprites.marco(g2, "migracion/objeto", r.x, r.y, r.width, r.height);
        if (!conSprite) {
            g2.setColor(Tema.OBJETO);
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);
        }
        if (!conSprite || cima) {
            g2.setColor(cima ? Tema.PRIMARIO : Tema.MANUAL_BORDE);
            Stroke antes = g2.getStroke();
            g2.setStroke(new BasicStroke(cima ? 2.5f : 1f));
            g2.drawRoundRect(r.x, r.y, r.width, r.height, 8, 8);
            g2.setStroke(antes);
        }
        // El nombre, abajo, en una o dos líneas (si no cabe, termina en «…»). La letra depende del tamaño de
        // la casilla, igual para todas: la normal si caben dos líneas y un dibujo de 32, si no la pequeña. En
        // una casilla muy chica solo va el dibujo (el nombre sale al pasar el mouse)
        boolean conNombre = r.height >= 44 && r.width >= 50;
        Arreglo<String> lineas = new Arreglo<>();
        int altoTexto = 0;
        if (conNombre) {
            int altoNormal = g2.getFontMetrics(Tema.PEQUENA_NEGRITA).getHeight();
            g2.setFont(r.height - 2 * altoNormal - 8 >= 32 ? Tema.PEQUENA_NEGRITA : LETRA_OBJETO_PEQUENA);
            FontMetrics fm = g2.getFontMetrics();
            lineas = nombreEnLineas(fm, nombre, r.width - 6);
            altoTexto = lineas.longitud() * fm.getHeight();
            g2.setColor(conSprite && Sprites.esOscuro("migracion/objeto") ? Tema.TEXTO_SOBRE_COLOR : Tema.TEXTO);
            int yTexto = r.y + r.height - 3 - altoTexto + fm.getAscent();
            for (int i = 0; i < lineas.longitud(); i++) {
                String linea = lineas.obtener(i);
                g2.drawString(linea, r.x + (r.width - fm.stringWidth(linea)) / 2, yTexto + i * fm.getHeight());
            }
        }
        // El dibujo, en lo que queda arriba
        int espacio = Math.min(r.width - 8, r.height - altoTexto - 8);
        int cx = r.x + r.width / 2;
        int cy = r.y + 4 + (r.height - altoTexto - 6) / 2;
        BufferedImage dibujo = Sprites.de(Sprites.deObjeto(nombre));
        if (dibujo != null && espacio > 0) {
            int nativo = Math.max(dibujo.getWidth(), dibujo.getHeight());
            int tam = tamanoNitido(nativo, espacio);
            int w = (int) Math.round(dibujo.getWidth() * tam / (double) nativo);
            int h = (int) Math.round(dibujo.getHeight() * tam / (double) nativo);
            if (tam > 0) {
                Sprites.imagen(g2, Sprites.deObjeto(nombre), cx - w / 2, cy - h / 2, w, h);
            } else {
                // Un dibujo grande en un sitio chico: se achica suavizado, para que no se deshaga
                w = (int) Math.round(dibujo.getWidth() * espacio / (double) nativo);
                h = (int) Math.round(dibujo.getHeight() * espacio / (double) nativo);
                g2.drawImage(achicado(dibujo, w, h), cx - w / 2, cy - h / 2, null);
            }
        } else if (espacio >= 12) {
            dibujarBulto(g2, cx, cy, Math.min(espacio, 32));
        }
    }

    /**
     * El tamaño más grande, hasta espacio, al que un dibujo de nativo píxeles
     * se ve nítido sin suavizar: un múltiplo de su tamaño (16 → 32, 48...) o,
     * si es más grande que el espacio, una fracción exacta (256 → 64, 32...)
     * que no lo deje mucho más chico que el espacio. Devuelve 0 si no hay
     * ninguna: entonces hay que achicarlo suavizado.
     */
    static int tamanoNitido(int nativo, int espacio) {
        if (espacio >= nativo) {
            return nativo * (espacio / nativo);
        }
        for (int partes = 2; partes <= nativo; partes++) {
            if (nativo % partes == 0 && nativo / partes <= espacio) {
                return nativo / partes * 4 >= espacio * 3 ? nativo / partes : 0;
            }
        }
        return 0;
    }

    /** Los dibujos ya achicados, para no repetir el trabajo en cada cuadro. */
    private final Map<String, BufferedImage> achicados = new HashMap<>();

    /** Achica un dibujo con suavizado, de a la mitad cada vez (así no se pierden los detalles). */
    private BufferedImage achicado(BufferedImage original, int ancho, int alto) {
        String clave = System.identityHashCode(original) + ":" + ancho + "x" + alto;
        BufferedImage hecho = achicados.get(clave);
        if (hecho == null) {
            hecho = original;
            int w = original.getWidth();
            int h = original.getHeight();
            do {
                w = Math.max(ancho, w / 2);
                h = Math.max(alto, h / 2);
                BufferedImage paso = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = paso.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(hecho, 0, 0, w, h, null);
                g.dispose();
                hecho = paso;
            } while (w > ancho || h > alto);
            achicados.put(clave, hecho);
        }
        return hecho;
    }

    /** Parte el nombre de un objeto en una o dos líneas que quepan en anchoMax. */
    private static Arreglo<String> nombreEnLineas(FontMetrics fm, String nombre, int anchoMax) {
        Arreglo<String> lineas = partirEnLineas(fm, nombre, anchoMax);
        if (lineas.longitud() <= 2) {
            return lineas;
        }
        // Más de dos líneas: la segunda se queda con el resto y se recorta
        String resto = nombre.substring(lineas.obtener(0).length()).trim();
        while (resto.length() > 1 && fm.stringWidth(resto + "…") > anchoMax) {
            resto = resto.substring(0, resto.length() - 1).trim();
        }
        Arreglo<String> dos = new Arreglo<>();
        dos.agregar(lineas.obtener(0));
        dos.agregar(resto + "…");
        return dos;
    }

    /** Lo que se ve si un objeto todavía no tiene su sprite: un paquete amarrado, del mismo color para todos. */
    private static void dibujarBulto(Graphics2D g2, int cx, int cy, int tam) {
        int x = cx - tam / 2;
        int y = cy - tam / 2 + tam / 8;
        int alto = tam * 3 / 4;
        g2.setColor(Tema.MESA);
        g2.fillRoundRect(x, y, tam, alto, 6, 6);
        g2.setColor(Tema.MESA_BORDE);
        g2.drawRoundRect(x, y, tam - 1, alto - 1, 6, 6);
        g2.fillRect(cx - 1, y, 3, alto);
        g2.fillRect(x, y + alto / 2 - 1, tam, 3);
    }

    /** Un objeto que todavía no se saca de la maleta: no se sabe qué es. */
    private void dibujarObjetoOculto(Graphics2D g2, Rectangle r, boolean cima) {
        if (!Sprites.marco(g2, "migracion/objeto_oculto", r.x, r.y, r.width, r.height)) {
            dibujarCaja(g2, r.x, r.y, r.width, r.height, "?", Tema.TEXTO_SUAVE,
                    r.height >= 40 ? Tema.SUBTITULO : Tema.NEGRITA);
        }
        if (cima) {
            Stroke antes = g2.getStroke();
            g2.setStroke(new BasicStroke(2.5f));
            g2.setColor(Tema.PRIMARIO);
            g2.drawRoundRect(r.x, r.y, r.width, r.height, 8, 8);
            g2.setStroke(antes);
        }
    }

    /** La etiqueta «cima» sobre el borde de arriba de su casilla (encima solo hay casillas libres). */
    private void dibujarCima(Graphics2D g2, Rectangle r) {
        g2.setFont(Tema.DIMINUTA);
        FontMetrics fm = g2.getFontMetrics();
        int ancho = fm.stringWidth("cima") + 10;
        int alto = fm.getHeight() + 1;
        int x = r.x + (r.width - ancho) / 2;
        int y = r.y - alto / 2;
        g2.setColor(Tema.PRIMARIO);
        g2.fillRoundRect(x, y, ancho, alto, alto, alto);
        g2.setColor(Tema.TEXTO_SOBRE_COLOR);
        g2.drawString("cima", x + 5, y + fm.getAscent());
    }

    /** El objeto bajo el mouse en una pila, o null. */
    private ObjetoMaleta objetoEn(Rectangle area, int n, IntFunction<ObjetoMaleta> objeto, double mx, double my) {
        int filas = filasPila(n);
        for (int k = 0; k < n; k++) {
            if (casilla(area, filas, n - 1 - k).contains(mx, my)) {
                return objeto.apply(k);
            }
        }
        return null;
    }

    private void dibujarEtiquetaEnMesa(Graphics2D g2, String texto, int x, int y) {
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString(texto, x, y);
    }

    // --- Manual del oficial ---

    /** El manual, como una hoja sobre la mesa, debajo de los papeles. */
    private void dibujarManual(Graphics2D g2, int x, int y, int ancho, int alto) {
        if (!Sprites.marco(g2, "migracion/manual", x, y, ancho, alto)) {
            g2.setColor(Tema.MANUAL);
            g2.fillRoundRect(x, y, ancho, alto, 8, 8);
            g2.setColor(Tema.MANUAL_BORDE);
            g2.drawRoundRect(x, y, ancho, alto, 8, 8);
        }
        Color letra = Sprites.esOscuro("migracion/manual") ? Tema.TEXTO_SOBRE_COLOR : Tema.TEXTO;
        Shape recorte = g2.getClip();
        g2.clipRect(x, y, ancho, alto);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(letra);
        g2.drawString("MANUAL DEL OFICIAL", x + 10, y + 19);

        // Si no cabe con la letra pequeña, va con la diminuta
        int anchoTexto = ancho - 20;
        g2.setFont(Tema.PEQUENA);
        if (altoManual(g2, anchoTexto) > alto - 34) {
            g2.setFont(Tema.DIMINUTA);
        }
        g2.setColor(letra);
        int yTexto = y + 38;
        for (String parrafo : parrafosManual()) {
            yTexto = dibujarParrafo(g2, parrafo, x + 10, yTexto, anchoTexto);
        }
        g2.setClip(recorte);
        if (yTexto - g2.getFontMetrics().getHeight() > y + alto) {
            // No cabe todo: se avisa, y con el mouse encima sale entero (ver getToolTipText)
            g2.setFont(Tema.DIMINUTA);
            String mas = "más… (pasa el mouse)";
            FontMetrics fm = g2.getFontMetrics();
            int xMas = x + ancho - 6 - fm.stringWidth(mas);
            g2.setColor(Tema.PANEL);
            g2.fillRect(xMas - 4, y + alto - fm.getHeight() - 4, fm.stringWidth(mas) + 8, fm.getHeight() + 2);
            g2.setColor(Tema.PRIMARIO);
            g2.drawString(mas, xMas, y + alto - 5);
        }
    }

    /**
     * Lo que dice el manual: las visas, los objetos graves y leves (de
     * recursos/textos/objetos.txt) y cuándo rechazar. Las visas van primero,
     * porque son lo que cambia con cada noticiero y con el destino, y luego las
     * listas: si la mesa es baja, lo del final no se alcanza a ver.
     */
    private String[] parrafosManual() {
        Visados visados = migracion.getVisados();
        boolean hayVisas = !visados.necesitan().esVacio();
        return new String[] {
            "Visa: " + visados.enElManual() + ".",
            "Graves (rechazar): " + String.join(", ", ReglasMigracion.OBJETOS_GRAVES) + ".",
            "Leves (decomisar y dejar pasar): " + String.join(", ", ReglasMigracion.OBJETOS_LEVES) + ".",
            "Rechazar también si el pasaporte está vencido (el de hoy sirve)" + (hayVisas ? "," : " o")
                    + " si el nombre no es igual al del tiquete" + (hayVisas ? " o si le falta la visa." : ".")
        };
    }

    /** Lo que mide el texto del manual con la letra que tenga el lápiz. */
    private int altoManual(Graphics2D g2, int anchoTexto) {
        FontMetrics fm = g2.getFontMetrics();
        int lineas = 0;
        for (String parrafo : parrafosManual()) {
            lineas += partirEnLineas(fm, parrafo, anchoTexto).longitud();
        }
        return lineas * (fm.getHeight() + 1);
    }

    /** Escribe el texto partiéndolo en líneas que quepan en anchoMax. Devuelve la y de la línea siguiente. */
    private int dibujarParrafo(Graphics2D g2, String texto, int x, int y, int anchoMax) {
        FontMetrics fm = g2.getFontMetrics();
        int interlineado = fm.getHeight() + 1;
        Arreglo<String> lineas = partirEnLineas(fm, texto, anchoMax);
        for (int i = 0; i < lineas.longitud(); i++) {
            g2.drawString(lineas.obtener(i), x, y);
            y += interlineado;
        }
        return y;
    }

    /** Parte el texto en líneas que quepan en anchoMax, sin cortar palabras. */
    private static Arreglo<String> partirEnLineas(FontMetrics fm, String texto, int anchoMax) {
        Arreglo<String> lineas = new Arreglo<>();
        String linea = "";
        for (String palabra : texto.split(" ")) {
            String prueba = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (fm.stringWidth(prueba) > anchoMax && !linea.isEmpty()) {
                lineas.agregar(linea);
                linea = palabra;
            } else {
                linea = prueba;
            }
        }
        lineas.agregar(linea);
        return lineas;
    }

    // --- Tooltips ---

    /** Al pasar el mouse sobre alguien de la fila o sobre el de la ventanilla: su nombre y su prioridad. */
    @Override
    public String getToolTipText(MouseEvent e) {
        // El mouse, en coordenadas de la escena
        double mx = e.getX() / escala() - desplazamiento();
        double my = e.getY() / escala();
        int centroFila = Y_FILA + TAM_FILA / 2;
        if (Math.abs(my - centroFila) <= TAM_FILA / 2) {
            int n = migracion.personasEnFila();
            int visibles = n > puestosFila() ? puestosFila() - 1 : n;
            for (int i = 0; i < visibles; i++) {
                if (Math.abs(mx - xPuesto(i)) <= TAM_FILA / 2) {
                    return descripcion(migracion.enFila(i)) + (i == 0 ? " · siguiente" : "");
                }
            }
        }
        Expediente v = migracion.getEnVentanilla();
        int centroX = MARGEN + TAM_VENTANILLA / 2;
        int centroY = Y_SECCIONES + 10 + TAM_VENTANILLA / 2;
        if (v != null && Math.hypot(mx - centroX, my - centroY) <= TAM_VENTANILLA / 2.0) {
            return descripcion(v) + " · en ventanilla";
        }
        // Sobre un objeto de la maleta o de la mesa: su nombre entero (en la casilla puede ir recortado)
        int yBase = alto() - MARGEN - RELLENO_MESA;
        int xMaleta = xPapeles() + ANCHO_TARJETA + ENTRE_COLUMNAS;
        if (v != null && llamado != v && v.tieneMaleta()) {
            ObjetoMaleta o = objetoEn(areaPila(xMaleta, anchoColumna(), yBase), migracion.objetosEnMaleta(),
                    migracion::enMaleta, mx, my);
            if (o != null) {
                return o.isRevisado() ? o.getNombre() + " · en la maleta" : "Todavía no lo sacas: no se sabe qué es";
            }
        }
        ObjetoMaleta enMesa = objetoEn(areaPila(xMaleta + anchoColumna() + ENTRE_COLUMNAS, anchoColumna(), yBase),
                migracion.objetosEnMesa(), migracion::enMesa, mx, my);
        if (enMesa != null) {
            return enMesa.getNombre() + " · sobre la mesa";
        }
        // Sobre la hoja del manual: el manual entero (por si en la mesa no cabe)
        if (mx >= xPapeles() && mx <= xPapeles() + ANCHO_TARJETA && my >= yManual() && my <= yBase) {
            return "<html><div style='width:300px'><b>Manual del oficial</b><br>" + String.join("<br>", parrafosManual())
                    + "</div></html>";
        }
        return null;
    }

    private static String descripcion(Expediente e) {
        if (e.getEspecial() != null) {
            return e.getEspecial().nombre() + (e.getEspecial().tipo() == Especial.Tipo.DIAN ? " · de la DIAN"
                    : " · de parte de Atigrardo");
        }
        Grupo grupo = Grupo.de(e.getPasajero());
        return e.getPasajero().getNombre() + " · " + grupo + " (prioridad " + grupo.prioridad() + ")";
    }

    // --- Ayudantes ---

    private void dibujarEtiqueta(Graphics2D g2, String texto, int x, int y) {
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(texto, x, y);
    }

    private static String primerNombre(Expediente e) {
        if (e.getEspecial() != null && e.getEspecial().tipo() == Especial.Tipo.DIAN) {
            return "DIAN";
        }
        return e.getPasajero().getNombre().split(" ")[0];
    }
}
