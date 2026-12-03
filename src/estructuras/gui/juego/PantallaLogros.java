package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Aviones;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Flota;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.Logro;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.Progreso;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * La vitrina: los finales a los que se ha llegado (con los aviones que
 * desbloquean) y los logros. De los que faltan solo se ve la pista.
 */
final class PantallaLogros extends Animada {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int COLUMNAS = 4;
    private static final int FILAS = 4;
    private static final int POR_PAGINA = COLUMNAS * FILAS;

    private final Progreso progreso;
    private final BotonJuego volver = new BotonJuego("← Menú", Tema.PUESTO_RUTAS);
    private final BotonJuego antes = new BotonJuego("◂", Tema.JUEGO_BARRA);
    private final BotonJuego despues = new BotonJuego("▸", Tema.JUEGO_BARRA);
    private Runnable alVolver = () -> { };
    private int pagina;

    /**
     * Crea la vitrina.
     *
     * @param progreso lo que se ha desbloqueado
     */
    PantallaLogros(Progreso progreso) {
        this.progreso = progreso;
        add(volver);
        add(antes);
        add(despues);
        volver.addActionListener(e -> alVolver.run());
        antes.addActionListener(e -> pasar(-1));
        despues.addActionListener(e -> pasar(1));
        tecla(KeyEvent.VK_ESCAPE, () -> alVolver.run());
        tecla(KeyEvent.VK_LEFT, () -> pasar(-1));
        tecla(KeyEvent.VK_RIGHT, () -> pasar(1));
    }

    private void tecla(int tecla, Runnable accion) {
        String nombre = "tecla" + tecla;
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), nombre);
        getActionMap().put(nombre, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                accion.run();
            }
        });
    }

    /** La muestra desde la primera página. */
    void empezar(Runnable alVolver) {
        this.alVolver = alVolver;
        pagina = 0;
        pasar(0);
        reiniciarTiempo();
    }

    private static int paginas() {
        return (Logro.values().length + POR_PAGINA - 1) / POR_PAGINA;
    }

    private void pasar(int cuanto) {
        pagina = Math.max(0, Math.min(paginas() - 1, pagina + cuanto));
        antes.setEnabled(pagina > 0);
        despues.setEnabled(pagina < paginas() - 1);
        repaint();
    }

    @Override
    public void doLayout() {
        volver.setBounds(24, 22, volver.getPreferredSize().width + 10, volver.getPreferredSize().height);
        int y = getHeight() - 54;
        antes.setBounds(getWidth() / 2 - 120, y, 54, 42);
        despues.setBounds(getWidth() / 2 + 66, y, 54, 42);
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        Escenarios.dibujar(g2, "menu", w, h, t);
        Lapiz.conAlfa(g2, 0.6, () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, w, h);
        });
        g2.setFont(Tema.JUEGO_TITULO.deriveFont(38f));
        Lapiz.conBordeCentrado(g2, "Logros", w / 2.0, 42, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 5);
        g2.setFont(Tema.JUEGO_BOTON);
        String cuenta = progreso.cuantos() + " de " + Logro.values().length;
        Lapiz.conBorde(g2, cuenta, w - 30 - g2.getFontMetrics().stringWidth(cuenta), 48, Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 2);

        int margen = 24;
        finales(g2, margen, 78, w - 2 * margen, 104);

        int y = 196;
        int alto = h - y - 66;
        double cw = (w - 2 * margen - (COLUMNAS - 1) * 12) / (double) COLUMNAS;
        double ch = (alto - (FILAS - 1) * 10) / (double) FILAS;
        Logro[] todos = Logro.values();
        for (int k = 0; k < POR_PAGINA && pagina * POR_PAGINA + k < todos.length; k++) {
            tarjeta(g2, todos[pagina * POR_PAGINA + k], margen + (k % COLUMNAS) * (cw + 12), y + (k / COLUMNAS) * (ch + 10), cw, ch);
        }
        g2.setFont(Tema.JUEGO_BOTON);
        Lapiz.conBordeCentrado(g2, (pagina + 1) + " / " + paginas(), w / 2.0, h - 33, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 2);
    }

    /** Los finales, con el avión que desbloquea cada uno. */
    private void finales(Graphics2D g2, int x, int y, int w, int h) {
        Final[] todos = Final.values();
        double an = (w - (todos.length - 1) * 12) / (double) todos.length;
        for (int k = 0; k < todos.length; k++) {
            boolean hay = progreso.hay(todos[k]);
            double fx = x + k * (an + 12);
            Color color = hay ? ArbolHistoria.colorDe(todos[k]) : Tema.PUESTO_BLOQUEADO;
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(fx - 2, y - 2, an + 4, h + 4, 18, 18));
            g2.setColor(Lapiz.mezclar(color, Tema.JUEGO_FONDO, hay ? 0.35 : 0.7));
            g2.fill(new RoundRectangle2D.Double(fx, y, an, h, 16, 16));
            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Double(fx, y, an, 30, 16, 16));
            g2.fill(new Rectangle2D.Double(fx, y + 16, an, 14));
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.JUEGO_TEXTO);
            Lapiz.centrado(g2, hay ? todos[k].getTitulo() : "Final por descubrir", fx + an / 2, y + 15);
            Arreglo<ModeloAvion> aviones = Flota.desbloquea(todos[k]);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(hay ? Tema.JUEGO_TEXTO : Tema.JUEGO_TEXTO_SUAVE);
            if (aviones.esVacio()) {
                Lapiz.centrado(g2, hay ? todos[k].getCondicion() + (todos[k].getMinimo() >= 0 ? " en migración" : "") : "?",
                        fx + an / 2, y + 66);
            } else if (hay) {
                Aviones.dibujar(g2, aviones.obtener(0).nombre(), fx + an / 2, y + 58, 120);
                Lapiz.centrado(g2, aviones.obtener(0).nombre(), fx + an / 2, y + 90);
            } else {
                Iconos.dibujar(g2, "candado", fx + an / 2, y + 56, 30, Tema.JUEGO_TEXTO_SUAVE);
                Lapiz.centrado(g2, "Desbloquea un avión", fx + an / 2, y + 90);
            }
        }
    }

    private void tarjeta(Graphics2D g2, Logro l, double x, double y, double w, double h) {
        boolean hay = progreso.hay(l);
        if (!Sprites.marco(g2, "juego/logro", (int) x, (int) y, (int) w, (int) h)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 2, y - 2, w + 4, h + 4, 18, 18));
            g2.setColor(hay ? Tema.JUEGO_ORO : Tema.PUESTO_BLOQUEADO);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
            g2.setColor(hay ? Tema.JUEGO_BARRA : Tema.JUEGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x + 3, y + 3, w - 6, h - 6, 14, 14));
        }
        double lado = Math.min(56, h - 30);
        AvisoLogro.medalla(g2, l, x + 14 + lado / 2, y + h / 2, lado, hay);
        int xt = (int) (x + 26 + lado);
        int an = (int) (w - 36 - lado);
        // El título, en uno o dos renglones, y debajo lo que se hizo (o la pista)
        g2.setFont(Tema.NEGRITA);
        FontMetrics fn = g2.getFontMetrics();
        Arreglo<String> titulo = Lapiz.partir(fn, hay ? l.getTitulo() : "???", an);
        int nt = Math.min(2, titulo.longitud());
        Font letra = hay ? Tema.PEQUENA : Tema.PEQUENA.deriveFont(Font.ITALIC);
        g2.setFont(letra);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<String> texto = Lapiz.partir(fm, hay ? l.getTexto() : l.getPista(), an);
        int caben = (int) Math.max(1, (h - 14 - nt * fn.getHeight() - (hay ? 13 : 0)) / fm.getHeight());
        int n = Math.min(caben, texto.longitud());
        double ty = y + (h - nt * fn.getHeight() - n * fm.getHeight() - (hay ? 13 : 0)) / 2;
        g2.setFont(Tema.NEGRITA);
        g2.setColor(hay ? Tema.JUEGO_ORO : Tema.JUEGO_TEXTO_SUAVE);
        for (int k = 0; k < nt; k++) {
            g2.drawString(Lapiz.recortar(fn, titulo.obtener(k), an), xt, (float) (ty + fn.getAscent() + k * fn.getHeight()));
        }
        ty += nt * fn.getHeight();
        g2.setFont(letra);
        g2.setColor(hay ? Tema.JUEGO_TEXTO : Tema.JUEGO_TEXTO_SUAVE);
        for (int k = 0; k < n; k++) {
            String r = k == n - 1 && n < texto.longitud() ? texto.obtener(k) + "…" : texto.obtener(k);
            g2.drawString(r, xt, (float) (ty + fm.getAscent() + k * fm.getHeight()));
        }
        if (hay) {
            g2.setFont(Tema.DIMINUTA);
            g2.setColor(Tema.JUEGO_TEXTO_SUAVE);
            g2.drawString(progreso.cuando(l).format(FECHA), xt, (float) (ty + n * fm.getHeight() + 11));
        }
    }
}
