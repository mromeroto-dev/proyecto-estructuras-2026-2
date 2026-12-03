package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Negativo;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * El minimenú de los negativos: un cajón que sale por la izquierda con lo malo
 * que va pasando, por puesto: cada cosa del ciclo con lo que costó y, al lado
 * del puesto, cuántas lleva en toda la partida. Abajo, los totales. Se cierra
 * con un clic en él o con el mismo botón que lo abrió.
 */
final class CajonNegativos extends Animada {

    /** El ancho del cajón abierto. */
    static final int ANCHO = 350;

    private static final int ALTO_PUESTO = 34;
    private static final int PIE = 92;

    private final Historia historia;
    private boolean abierto;
    private double sale;        // 0 escondido, 1 afuera
    private int baja;           // cuánto se ha desplazado la lista
    private int altoLista;

    CajonNegativos(Historia historia) {
        this.historia = historia;
        setOpaque(false);
        setVisible(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                alternar();
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                baja = Math.max(0, Math.min(Math.max(0, altoLista - (getHeight() - 52 - PIE)), baja + e.getWheelRotation() * 30));
            }
        };
        addMouseListener(mouse);
        addMouseWheelListener(mouse);
    }

    /** Lo abre o lo cierra. */
    void alternar() {
        abierto = !abierto;
        if (abierto) {
            baja = 0;
            setVisible(true);
        }
    }

    /** Lo cierra de una vez. */
    void cerrar() {
        abierto = false;
        sale = 0;
        setVisible(false);
    }

    @Override
    void avanzar() {
        sale += ((abierto ? 1 : 0) - sale) * 0.3;
        if (!abierto && sale < 0.02) {
            cerrar();
        }
    }

    @Override
    public boolean contains(int x, int y) {
        return x < ANCHO * sale;
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int h = getHeight();
        g2.translate(-ANCHO * (1 - sale), 0);
        if (!Sprites.marco(g2, "juego/cajon", -8, 4, ANCHO + 4, h - 8)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(-30, 4, ANCHO + 26, h - 8, 26, 26));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(-30, 8, ANCHO + 22, h - 16, 22, 22));
        }
        g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont(22f));
        g2.setColor(Tema.DIALOGO_TEXTO);
        g2.drawString("Negativos", 18, 42);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.DIALOGO_BORDE);
        String total = "ciclo " + historia.getNumero() + " · total de la partida";
        g2.drawString(total, ANCHO - 26 - g2.getFontMetrics().stringWidth(total), 40);

        Shape recorte = g2.getClip();
        g2.clipRect(0, 52, ANCHO - 10, h - 52 - PIE);
        altoLista = lista(g2, 56 - baja);
        g2.setClip(recorte);
        pie(g2, h - PIE);
    }

    /** La lista por puesto; devuelve su alto. */
    private int lista(Graphics2D g2, int desde) {
        Arreglo<Negativo> negativos = historia.negativos();
        int y = desde;
        for (Etapa p : Etapa.puestos()) {
            int totalPuesto = historia.totalNegativos(p);
            boolean hay = false;
            for (int k = 0; k < negativos.longitud(); k++) {
                hay |= negativos.obtener(k).etapa() == p;
            }
            Color c = hay ? Tema.PELIGRO : totalPuesto > 0 ? Tema.PUESTO_BLOQUEADO : Tema.PUESTO_HECHO;
            g2.setColor(c);
            g2.fill(new Ellipse2D.Double(16, y + 3, 28, 28));
            Iconos.dibujar(g2, Iconos.de(p), 30, y + 17, 18, Color.WHITE);
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.DIALOGO_TEXTO);
            g2.drawString(p.toString(), 54, y + 22);
            g2.setFont(Tema.PEQUENA_NEGRITA);
            g2.setColor(totalPuesto > 0 ? Tema.PELIGRO : Tema.PUESTO_HECHO);
            String cuenta = totalPuesto == 0 ? "limpio" : totalPuesto + " en total";
            g2.drawString(cuenta, ANCHO - 26 - g2.getFontMetrics().stringWidth(cuenta), y + 22);
            y += ALTO_PUESTO;
            for (int k = 0; k < negativos.longitud(); k++) {
                Negativo n = negativos.obtener(k);
                if (n.etapa() != p) {
                    continue;
                }
                g2.setFont(Tema.PEQUENA);
                FontMetrics fm = g2.getFontMetrics();
                String costo = n.costo() > 0 ? "−" + Dinero.corto(n.costo()) : "";
                int anchoCosto = fm.stringWidth(costo);
                Arreglo<String> renglones = Lapiz.partir(fm, n.texto(), ANCHO - 60 - 34 - (costo.isEmpty() ? 0 : anchoCosto + 10));
                g2.setColor(Tema.PELIGRO);
                g2.fill(new Ellipse2D.Double(46, y + 5, 5, 5));
                for (int r = 0; r < renglones.longitud(); r++) {
                    g2.setColor(Tema.DIALOGO_TEXTO);
                    g2.drawString(renglones.obtener(r), 58, y + 12 + r * (fm.getHeight()));
                }
                g2.setColor(Tema.PELIGRO);
                g2.drawString(costo, ANCHO - 26 - anchoCosto, y + 12);
                y += renglones.longitud() * fm.getHeight() + 5;
            }
        }
        return y - desde;
    }

    /** Los totales: lo que ha costado lo malo en el ciclo y en la partida. */
    private void pie(Graphics2D g2, int y) {
        Arreglo<Negativo> negativos = historia.negativos();
        long ciclo = 0;
        for (int k = 0; k < negativos.longitud(); k++) {
            ciclo += negativos.obtener(k).costo();
        }
        long partida = 0;
        for (Etapa p : Etapa.puestos()) {
            partida += historia.costoNegativos(p);
        }
        g2.setColor(Tema.DIALOGO_BORDE);
        g2.fillRect(16, y + 4, ANCHO - 42, 2);
        fila(g2, "Este ciclo", ciclo, y + 32);
        fila(g2, "Toda la partida", partida, y + 60);
    }

    private static void fila(Graphics2D g2, String texto, long costo, int y) {
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(Tema.DIALOGO_TEXTO);
        g2.drawString(texto, 18, y);
        String cifra = costo == 0 ? "$0" : "−" + Dinero.corto(costo);
        g2.setColor(costo == 0 ? Tema.PUESTO_HECHO : Tema.PELIGRO);
        g2.drawString(cifra, ANCHO - 26 - g2.getFontMetrics().stringWidth(cifra), y);
    }
}
