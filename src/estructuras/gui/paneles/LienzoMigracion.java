package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Retratos;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Asiento;
import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasaporte;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ReglasMigracion;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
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
 */
class LienzoMigracion extends PanelLienzo {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int MARGEN = 16;
    private static final int ANCHO_TARJETA = 236;
    private static final int ALTO_ENCABEZADO = 24;   // de la tarjeta del pasaporte y del tiquete
    private static final int ALTO_LINEA = 19;
    private static final int ANCHO_PUESTO = 66;      // lo que ocupa cada persona de la fila
    private static final int TAM_FILA = 36;          // diámetro del ícono en la fila (retrato de 32 px, x1)
    private static final int Y_FILA = 32;            // parte de arriba de los íconos de la fila
    private static final int TAM_VENTANILLA = 68;    // diámetro del ícono del pasajero en ventanilla (retrato x2)
    private static final int ALTO_OBJETO = 26;
    private static final int SEPARACION_OBJETO = 4;
    private static final int Y_SECCIONES = 104;
    private static final int ALTO_MANUAL = 136;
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

    LienzoMigracion(ModuloMigracion migracion) {
        super("");
        this.migracion = migracion;
        Retratos.cargar();
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
    }

    // --- Animaciones (las llama PanelMigracion justo después de cambiar el módulo) ---

    /** Anima al pasajero que acaba de llegar: entra por la derecha hasta el final de la fila. */
    void animarLlegada(Expediente e) {
        terminarFila();
        llegando = e;
        inicioLlegada = ahora();
        reloj.start();
    }

    /**
     * Anima al que acaba de pasar a la ventanilla: baja de la fila y los demás
     * avanzan. Si el anterior todavía está reclamando, espera al frente de la
     * fila hasta que el reclamo se alcance a leer.
     */
    void animarLlamada(Expediente e) {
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

    /** Anima la decisión: el sello sobre el pasaporte y, si lo hay, el reclamo del pasajero. */
    void animarDecision(Expediente e, boolean aprobado, String reclamo) {
        terminarVentanilla();
        atendido = e;
        this.aprobado = aprobado;
        this.reclamo = reclamo;
        inicioSello = ahora();
        reloj.start();
    }

    /** @return true mientras alguien va entrando a la fila */
    boolean hayLlegadaEnCurso() {
        return llegando != null;
    }

    /** Termina de una vez lo que mueve la fila (la llegada y el avance). */
    void terminarFila() {
        llegando = null;
        corriendo = false;
        repaint();
    }

    /** Termina de una vez lo de la ventanilla (el que baja y el sello). */
    void terminarVentanilla() {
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
        return LienzoAbordaje.colorDe(Grupo.de(e.getPasajero()));
    }

    private static BufferedImage retrato(Expediente e) {
        return Retratos.de(e.getPasajero().getFigura());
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

        int xPilas = MARGEN + ANCHO_TARJETA + 24;
        int anchoColumna = Math.min(180, (anchoEscena() - xPilas - MARGEN - 16) / 2);
        int yBase = alto() - ALTO_MANUAL - 26;
        dibujarMaleta(g2, xPilas, anchoColumna, yBase);
        dibujarMesa(g2, xPilas + anchoColumna + 16, anchoColumna, yBase);

        dibujarManual(g2, alto() - ALTO_MANUAL);
        dibujarLlamado(g2, t);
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
        dibujarPasajero(g2, retrato(e), centroX, centroY, TAM_FILA, colorDe(e));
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
        dibujarPasajero(g2, retrato(llamado), (int) Math.round(x0 + u * (x1 - x0)), (int) Math.round(y0 + u * (y1 - y0)),
                diametro, colorDe(llamado));
    }

    // --- Ventanilla: el pasajero, el pasaporte y el tiquete ---

    private void dibujarVentanilla(Graphics2D g2, int x, int y, long t) {
        dibujarEtiqueta(g2, "VENTANILLA · hoy " + migracion.getFecha().format(FORMATO_FECHA), x, y);
        int yPasajero = y + 10;
        int alto = TAM_VENTANILLA + 10 + altoTarjeta(3) + 10 + altoTarjeta(2);

        if (atendido != null) {
            // Acaba de decidir: su pasaporte con el sello y, si reclamó, lo que dijo
            dibujarAtencion(g2, atendido, x, yPasajero, reclamo, true);
            dibujarSello(g2, x, yPasajero + TAM_VENTANILLA + 10, t);
            return;
        }
        Expediente e = migracion.getEnVentanilla();
        if (e == null || llamado == e) {
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, yPasajero, ANCHO_TARJETA, alto, 10, 10);
            if (e == null) {
                g2.setFont(Tema.NEGRITA);
                g2.setColor(Tema.TEXTO_SUAVE);
                dibujarTextoCentrado(g2, "Ventanilla libre", x + ANCHO_TARJETA / 2, yPasajero + alto / 2 - 10);
                g2.setFont(Tema.PEQUENA);
                dibujarTextoCentrado(g2, "Llama al siguiente de la fila", x + ANCHO_TARJETA / 2, yPasajero + alto / 2 + 12);
            }
            return; // si va bajando de la fila, sus papeles aparecen cuando llegue
        }
        dibujarAtencion(g2, e, x, yPasajero, migracion.getFrase(), false);
    }

    /**
     * El pasajero en ventanilla: su ícono con lo que dice al lado, y debajo su
     * pasaporte (nombre, vencimiento, visa y nacionalidad) y su tiquete (nombre,
     * prioridad y, en el modo historia, el asiento).
     */
    private void dibujarAtencion(Graphics2D g2, Expediente e, int x, int yPasajero, String dice, boolean esReclamo) {
        dibujarPasajero(g2, retrato(e), x + TAM_VENTANILLA / 2, yPasajero + TAM_VENTANILLA / 2, TAM_VENTANILLA, colorDe(e));
        if (dice != null) {
            dibujarGlobo(g2, x + TAM_VENTANILLA + 6, yPasajero + TAM_VENTANILLA / 2, ANCHO_TARJETA - TAM_VENTANILLA - 6,
                    dice, esReclamo ? Tema.ADVERTENCIA : Tema.BORDE);
        }

        Pasaporte p = e.getPasaporte();
        int yPasaporte = yPasajero + TAM_VENTANILLA + 10;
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
        // En el modo historia el pasajero ya trae su asiento
        Asiento asiento = e.getPasajero().getAsiento();
        dibujarTarjeta(g2, x, yTiquete, asiento == null ? "TIQUETE" : "TIQUETE · ASIENTO " + asiento.codigo(),
                Tema.MENU_SELECCION, 2);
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
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ANCHO_TARJETA, alto, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ANCHO_TARJETA, alto, 10, 10);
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
        dibujarEtiqueta(g2, "MALETA (" + n + ")", x, Y_SECCIONES);
        dibujarBase(g2, x, ancho, yBase);

        if (e == null || enCamino) {
            return;
        }
        if (!e.tieneMaleta()) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, "Sin maleta", x + ancho / 2, yBase - 20);
            return;
        }
        if (migracion.maletaRevisada()) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.EXITO);
            g2.drawString("revisada", x, Y_SECCIONES + 16);
        }
        // Lo que no se ha sacado no se ve (en una pila solo se alcanza la cima);
        // lo que se revisó y se guardó de nuevo sí muestra su nombre
        for (int k = 0; k < n; k++) {
            ObjetoMaleta objeto = migracion.enMaleta(k);
            int y = yObjeto(yBase, n, k);
            if (objeto.isRevisado()) {
                Color color = k == 0 ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO;
                dibujarCaja(g2, x, y, ancho, altoObjeto(yBase, n), objeto.getNombre(), color, Tema.PEQUENA);
            } else {
                dibujarCaja(g2, x, y, ancho, altoObjeto(yBase, n), "?", Tema.TEXTO_SUAVE);
            }
        }
        dibujarCima(g2, x, ancho, yBase, n);
    }

    private void dibujarMesa(Graphics2D g2, int x, int ancho, int yBase) {
        int n = migracion.objetosEnMesa();
        dibujarEtiqueta(g2, "MESA (" + n + ")", x, Y_SECCIONES);
        dibujarBase(g2, x, ancho, yBase);
        for (int k = 0; k < n; k++) {
            Color color = k == 0 ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO;
            dibujarCaja(g2, x, yObjeto(yBase, n, k), ancho, altoObjeto(yBase, n), migracion.enMesa(k).getNombre(), color, Tema.PEQUENA);
        }
        dibujarCima(g2, x, ancho, yBase, n);
    }

    /** y del objeto k (k = 0 es la cima) en una pila de n objetos que se apoya en yBase. */
    private int yObjeto(int yBase, int n, int k) {
        return yBase - SEPARACION_OBJETO - (n - k) * (altoObjeto(yBase, n) + SEPARACION_OBJETO);
    }

    /** Alto de cada objeto: ALTO_OBJETO, o menos si son tantos que la pila no cabe. */
    private int altoObjeto(int yBase, int n) {
        int disponible = yBase - Y_SECCIONES - 30;
        return Math.max(12, Math.min(ALTO_OBJETO, disponible / Math.max(1, n) - SEPARACION_OBJETO));
    }

    private void dibujarBase(Graphics2D g2, int x, int ancho, int yBase) {
        g2.setColor(Tema.BORDE);
        g2.fillRect(x - 4, yBase, ancho + 8, 3);
    }

    private void dibujarCima(Graphics2D g2, int x, int ancho, int yBase, int n) {
        if (n > 0) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, "cima", x + ancho / 2, yObjeto(yBase, n, 0) - 10);
        }
    }

    // --- Manual del oficial ---

    private void dibujarManual(Graphics2D g2, int y) {
        int x = MARGEN;
        int ancho = anchoEscena() - 2 * MARGEN;
        int alto = alto() - y - MARGEN;
        g2.setColor(Tema.FONDO);
        g2.fillRoundRect(x, y, ancho, alto, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ancho, alto, 10, 10);

        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("MANUAL DEL OFICIAL", x + 10, y + 20);

        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        String conteo = "Aprobados " + migracion.cantidadAprobados() + " · Rechazados " + migracion.cantidadRechazados()
                + " · Decomisados " + migracion.cantidadDecomisados();
        g2.drawString(conteo, x + ancho - 10 - g2.getFontMetrics().stringWidth(conteo), y + 20);

        g2.setColor(Tema.TEXTO);
        int anchoTexto = ancho - 20;
        int yTexto = y + 38;
        yTexto = dibujarParrafo(g2, "Rechazar si: el pasaporte está vencido, el nombre no coincide con el del tiquete, "
                + "falta la visa (la necesitan: " + String.join(", ", ReglasMigracion.NECESITAN_VISA)
                + ") o lleva un objeto grave.", x + 10, yTexto, anchoTexto);
        yTexto = dibujarParrafo(g2, "Graves (rechazar): " + String.join(", ", ReglasMigracion.OBJETOS_GRAVES) + ".",
                x + 10, yTexto, anchoTexto);
        dibujarParrafo(g2, "Leves (decomisar y dejar pasar): " + String.join(", ", ReglasMigracion.OBJETOS_LEVES) + ".",
                x + 10, yTexto, anchoTexto);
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
        return null;
    }

    private static String descripcion(Expediente e) {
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
        return e.getPasajero().getNombre().split(" ")[0];
    }
}
