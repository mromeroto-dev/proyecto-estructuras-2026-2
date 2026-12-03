package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Tema;
import estructuras.simulacion.Secciones;
import estructuras.simulacion.Simulador;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Los créditos: salen de recursos/textos/creditos.txt y suben solos por la
 * pantalla. Las secciones que empiezan con un porcentaje («50 % Nosotros»)
 * arman, además, la barra de quién hizo cuánto.
 */
final class PantallaCreditos extends Animada {

    /** Dónde está el archivo, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/creditos.txt";

    private static final double VELOCIDAD = 46;   // píxeles por segundo
    private static final int Y_LISTA = 250;

    private final BotonJuego volver = new BotonJuego("← Menú", Tema.PUESTO_RUTAS);
    private Secciones secciones = new Secciones(ARCHIVO);
    private final Runnable alVerlos;
    private Runnable alVolver = () -> { };
    private boolean vistos;

    /**
     * Crea la pantalla de los créditos.
     *
     * @param alVerlos qué hacer cuando pasan enteros
     */
    public PantallaCreditos(Runnable alVerlos) {
        this.alVerlos = alVerlos;
        add(volver);
        volver.addActionListener(e -> alVolver.run());
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "volver");
        getActionMap().put("volver", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    alVolver.run();
                }
            }
        });
    }

    /**
     * Empieza los créditos desde el principio (vuelve a leer el archivo).
     *
     * @param alVolver qué hacer al pulsar «Menú»
     */
    public void empezar(Runnable alVolver) {
        this.alVolver = alVolver;
        secciones = new Secciones(ARCHIVO);
        vistos = false;
        reiniciarTiempo();
    }

    @Override
    public void doLayout() {
        volver.setBounds(24, 22, volver.getPreferredSize().width + 10, volver.getPreferredSize().height);
    }

    /** El porcentaje con que empieza una sección («50 % Nosotros»), o -1 si no tiene. */
    private static int porcentaje(String nombre) {
        int signo = nombre.indexOf('%');
        if (signo <= 0) {
            return -1;
        }
        try {
            return Math.max(0, Math.min(100, Integer.parseInt(nombre.substring(0, signo).trim())));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        Escenarios.dibujar(g2, "menu", w, h, t);
        Lapiz.conAlfa(g2, 0.55, () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, w, h);
        });
        g2.setFont(Tema.JUEGO_TITULO);
        Lapiz.conBordeCentrado(g2, "Créditos", w / 2.0, 74, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 5);
        barra(g2, w, t);

        // La lista sube; cuando sale entera, vuelve a empezar
        Shape recorte = g2.getClip();
        g2.clipRect(0, Y_LISTA, w, h - Y_LISTA);
        Arreglo<String> nombres = secciones.getNombres();
        int alto = 0;
        for (int s = 0; s < nombres.longitud(); s++) {
            alto += 96 + 34 * secciones.lineas(nombres.obtener(s)).longitud();
        }
        if (!vistos && !nombres.esVacio() && t * VELOCIDAD > alto + h - Y_LISTA) {
            vistos = true;
            SwingUtilities.invokeLater(alVerlos);
        }
        double recorrido = (t * VELOCIDAD) % (alto + h - Y_LISTA + 60.0);
        double y = h - 10 - recorrido;
        for (int s = 0; s < nombres.longitud(); s++) {
            String nombre = nombres.obtener(s);
            g2.setFont(Tema.JUEGO_SUBTITULO);
            Lapiz.conBordeCentrado(g2, nombre, w / 2.0, y + 40, Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 3);
            g2.setFont(Tema.JUEGO_DIALOGO);
            g2.setColor(Tema.JUEGO_TEXTO);
            Arreglo<String> lineas = secciones.lineas(nombre);
            for (int k = 0; k < lineas.longitud(); k++) {
                Lapiz.centrado(g2, lineas.obtener(k), w / 2.0, y + 82 + 34 * k);
            }
            y += 96 + 34 * lineas.longitud();
        }
        if (nombres.esVacio()) {
            g2.setFont(Tema.JUEGO_DIALOGO);
            g2.setColor(Tema.JUEGO_TEXTO);
            Lapiz.centrado(g2, Simulador.AEROLINEA, w / 2.0, h / 2.0);
        }
        g2.setClip(recorte);
    }

    /** La barra de quién hizo cuánto, que se llena al entrar. */
    private void barra(Graphics2D g2, int w, double t) {
        Color[] colores = {Tema.PUESTO_RUTAS, Tema.PUESTO_PISTA, Tema.PUESTO_INDICE, Tema.PUESTO_ASIENTOS};
        Arreglo<String> nombres = secciones.getNombres();
        double ancho = Math.min(720, w - 120);
        double x = (w - ancho) / 2;
        double y = 130;
        double alto = 54;
        double lleno = Lapiz.suave(t / 1.4);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new RoundRectangle2D.Double(x - 5, y - 5, ancho + 10, alto + 10, 24, 24));
        Shape recorte = g2.getClip();
        g2.clip(new RoundRectangle2D.Double(x, y, ancho, alto, 18, 18));
        double desde = x;
        int color = 0;
        g2.setFont(Tema.JUEGO_BOTON);
        for (int s = 0; s < nombres.longitud(); s++) {
            int p = porcentaje(nombres.obtener(s));
            if (p < 0) {
                continue;
            }
            double an = ancho * p / 100 * lleno;
            g2.setColor(colores[color % colores.length]);
            g2.fill(new java.awt.geom.Rectangle2D.Double(desde, y, an, alto));
            if (lleno > 0.6) {
                String texto = Lapiz.recortar(g2.getFontMetrics(), nombres.obtener(s), (int) an - 10);
                double cx = desde + an / 2;
                Lapiz.conAlfa(g2, (lleno - 0.6) / 0.4, () -> Lapiz.conBordeCentrado(g2, texto, cx, y + alto / 2,
                        Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 2));
            }
            desde += an;
            color++;
        }
        g2.setClip(recorte);
    }
}
