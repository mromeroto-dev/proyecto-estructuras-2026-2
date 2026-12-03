package estructuras.gui.componentes;

import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;

/**
 * Agranda todo lo que tiene adentro cuando la ventana es más grande que un
 * tamaño base: el contenido se acomoda como si la pantalla fuera más chica y
 * se dibuja ampliado (los textos quedan nítidos, porque se dibujan ya
 * grandes). Lo usa el juego, que está pensado para verse a pantalla completa.
 *
 * Como Swing no sabe que el contenido está ampliado, aquí se hacen dos cosas
 * más: los eventos del mouse se reciben en un vidrio que lo tapa todo y se
 * pasan al componente que se ve debajo, con sus coordenadas; y cuando algo de
 * adentro pide redibujarse, se redibuja todo (ver instalarRedibujo).
 *
 * @serial exclude
 */
public final class Zoom extends JPanel {

    private final JComponent contenido;
    private final Dimension base;
    private final double maximo;
    private final Vidrio vidrio = new Vidrio();

    /**
     * Crea el zoom.
     *
     * @param contenido lo que se amplía
     * @param base      el tamaño para el que está pensado: hasta ahí, no se amplía
     * @param maximo    cuánto se amplía como mucho
     */
    public Zoom(JComponent contenido, Dimension base, double maximo) {
        super(null);
        this.contenido = contenido;
        this.base = base;
        this.maximo = maximo;
        instalarRedibujo();
        add(vidrio);     // encima
        add(contenido);
    }

    /**
     * Devuelve cuánto se amplía ahora.
     *
     * @return 1 si la ventana no es más grande que el tamaño base
     */
    public double factor() {
        double cabe = Math.min(getWidth() / (double) base.width, getHeight() / (double) base.height);
        return Math.max(1, Math.min(maximo, cabe));
    }

    @Override
    public void doLayout() {
        double f = factor();
        vidrio.setBounds(0, 0, getWidth(), getHeight());
        vidrio.setVisible(f > 1.001); // sin ampliar, el mouse llega derecho
        contenido.setBounds(0, 0, (int) Math.ceil(getWidth() / f), (int) Math.ceil(getHeight() / f));
    }

    @Override
    protected void paintChildren(Graphics g) {
        double f = factor();
        if (f <= 1.001) {
            super.paintChildren(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(f, f);
        super.paintChildren(g2); // y no contenido.paint: así sabe que ya se está dibujando en el búfer de aquí
        g2.dispose();
    }

    /** Si algo de adentro se pinta por su cuenta, se empieza desde aquí (así sale ampliado). */
    @Override
    protected boolean isPaintingOrigin() {
        return true;
    }

    /** El contenido se pinta siempre desde aquí, ampliado. */
    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    /**
     * Cambia el encargado de redibujar de Swing por uno que, cuando algo de
     * adentro de un Zoom ampliado pide redibujarse, redibuja el Zoom entero:
     * la zona que calcularía Swing no es la que se ve en la pantalla.
     */
    private static void instalarRedibujo() {
        if (RepaintManager.currentManager(null) instanceof Redibujo) {
            return;
        }
        RepaintManager.setCurrentManager(new Redibujo());
    }

    private static final class Redibujo extends RepaintManager {

        @Override
        public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
            Container zoom = SwingUtilities.getAncestorOfClass(Zoom.class, c);
            if (zoom instanceof Zoom z && z.factor() > 1.001) {
                if (c.isShowing()) {
                    super.addDirtyRegion(z, 0, 0, z.getWidth(), z.getHeight());
                }
                return;
            }
            super.addDirtyRegion(c, x, y, w, h);
        }
    }

    // --- El mouse ---

    /** El vidrio: recibe el mouse y se lo pasa al componente que se ve debajo. */
    private final class Vidrio extends JComponent {

        private Component debajo;     // sobre el que está el mouse
        private Component agarrado;   // el que recibió el último apretón: recibe el arrastre y el soltar

        Vidrio() {
            setOpaque(false);
            setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    seguir(e);
                    agarrado = debajo;
                    pasar(e, agarrado);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pasar(e, agarrado);
                    seguir(e); // lo de abajo pudo cambiar (por ejemplo, se abrió otra pantalla)
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    pasar(e, agarrado);
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    pasar(e, agarrado);
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    seguir(e);
                    pasar(e, debajo);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    cambiar(e, null);
                }

                @Override
                public void mouseWheelMoved(MouseWheelEvent e) {
                    Component c = objetivo(contenido, logico(e.getPoint()));
                    while (c != null && c != contenido && c.getMouseWheelListeners().length == 0) {
                        c = c.getParent();
                    }
                    if (c != null) {
                        Point p = en(c, e.getPoint());
                        c.dispatchEvent(new MouseWheelEvent(c, e.getID(), e.getWhen(), e.getModifiersEx(), p.x, p.y,
                                e.getXOnScreen(), e.getYOnScreen(), e.getClickCount(), e.isPopupTrigger(), e.getScrollType(),
                                e.getScrollAmount(), e.getWheelRotation(), e.getPreciseWheelRotation()));
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
            addMouseWheelListener(mouse);
        }

        private Point logico(Point p) {
            double f = factor();
            return new Point((int) (p.x / f), (int) (p.y / f));
        }

        /** Un punto del vidrio, en las coordenadas de un componente de adentro. */
        private Point en(Component c, Point p) {
            return SwingUtilities.convertPoint(contenido, logico(p), c);
        }

        /** El componente más profundo que escucha el mouse en un punto, como lo elegiría Swing. */
        private Component objetivo(Component c, Point p) {
            if (!c.isVisible() || !c.contains(p)) {
                return null;
            }
            if (c instanceof Container caja) {
                for (Component hijo : caja.getComponents()) {
                    Point ph = new Point(p.x - hijo.getX(), p.y - hijo.getY());
                    Component r = objetivo(hijo, ph);
                    if (r != null) {
                        return r;
                    }
                }
            }
            boolean escucha = c.getMouseListeners().length + c.getMouseMotionListeners().length
                    + c.getMouseWheelListeners().length > 0;
            return escucha ? c : null;
        }

        private void seguir(MouseEvent e) {
            cambiar(e, objetivo(contenido, logico(e.getPoint())));
        }

        private void cambiar(MouseEvent e, Component nuevo) {
            if (nuevo == debajo) {
                setCursor(nuevo == null ? Cursor.getDefaultCursor() : nuevo.getCursor());
                return;
            }
            if (debajo != null && debajo.isShowing()) {
                enviar(e, debajo, MouseEvent.MOUSE_EXITED);
            }
            debajo = nuevo;
            if (nuevo != null) {
                enviar(e, nuevo, MouseEvent.MOUSE_ENTERED);
            }
            setCursor(nuevo == null ? Cursor.getDefaultCursor() : nuevo.getCursor());
        }

        private void pasar(MouseEvent e, Component c) {
            if (c != null) {
                enviar(e, c, e.getID());
                setCursor(c.getCursor());
            }
        }

        private void enviar(MouseEvent e, Component c, int tipo) {
            Point p = en(c, e.getPoint());
            c.dispatchEvent(new MouseEvent(c, tipo, e.getWhen(), e.getModifiersEx(), p.x, p.y, e.getXOnScreen(), e.getYOnScreen(),
                    e.getClickCount(), e.isPopupTrigger(), e.getButton()));
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            Component c = objetivo(contenido, logico(e.getPoint()));
            if (!(c instanceof JComponent j)) {
                return null;
            }
            Point p = en(c, e.getPoint());
            return j.getToolTipText(new MouseEvent(c, e.getID(), e.getWhen(), e.getModifiersEx(), p.x, p.y, e.getClickCount(), false));
        }
    }
}
