package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

/**
 * Área de dibujo donde se representan gráficamente las estructuras.
 *
 * Para dibujar algo propio: crear una subclase y sobrescribir dibujar(g2).
 * La cuadrícula de fondo ya viene pintada. Los métodos dibujarNodo,
 * dibujarCaja, dibujarAvatar, dibujarPasajero, dibujarSprite y dibujarFlecha están para
 * reutilizarse en todos los módulos.
 *
 * Si el dibujo no cabe (por ejemplo, un avión con muchas filas), la subclase
 * sobrescribe getPreferredSize() con el tamaño que necesita y aparecen barras
 * de desplazamiento. Si cabe, el lienzo ocupa todo el espacio disponible.
 */
public class PanelLienzo extends JPanel implements Scrollable {

    private static final int TAM_CELDA = 24;

    /** Texto que se muestra en el centro mientras la subclase no dibuje nada. */
    private final String mensajeVacio;

    /**
     * Crea un lienzo vacío.
     *
     * @param mensajeVacio texto que se muestra en el centro mientras la subclase no dibuje nada
     */
    public PanelLienzo(String mensajeVacio) {
        this.mensajeVacio = mensajeVacio;
        setBackground(Tema.PANEL);
    }

    /**
     * Pinta la cuadrícula de fondo y luego llama a dibujar(g2). Es final:
     * las subclases dibujan sobrescribiendo dibujar, no este método.
     *
     * @param g el contexto gráfico que entrega Swing
     */
    @Override
    protected final void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);

        // El fondo: el sprite ui/fondo_lienzo (en mosaico o como escena), o la cuadrícula. Se pinta
        // en la parte que se ve: si el dibujo es más grande y se desplaza, la escena queda quieta
        // (por eso PanelModulo redibuja toda la vista al desplazar)
        Rectangle vista = getVisibleRect();
        if (Sprites.fondo(g2, "ui/fondo_lienzo", vista.x, vista.y, vista.width, vista.height)) {
            // Un velo encima del fondo (ver Tema.VELO): así los textos oscuros se leen aunque el fondo sea oscuro
            if (Tema.VELO > 0) {
                Composite antes = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Tema.VELO / 100f));
                g2.setColor(Tema.PANEL);
                g2.fillRect(vista.x, vista.y, vista.width, vista.height);
                g2.setComposite(antes);
            }
        } else {
            g2.setColor(Tema.CUADRICULA);
            for (int x = 0; x < getWidth(); x += TAM_CELDA) {
                g2.drawLine(x, 0, x, getHeight());
            }
            for (int y = 0; y < getHeight(); y += TAM_CELDA) {
                g2.drawLine(0, y, getWidth(), y);
            }
        }

        dibujar(g2);
        g2.dispose();
    }

    /**
     * Lo que dibuja cada módulo. Por defecto muestra el mensaje de "vacío".
     *
     * @param g2 el lápiz para dibujar, ya configurado con el estilo de Tema
     */
    protected void dibujar(Graphics2D g2) {
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, mensajeVacio, getWidth() / 2, getHeight() / 2);
    }

    /**
     * Nodo circular con su valor centrado (listas, árboles, grafos...).
     *
     * @param g2      el lápiz para dibujar
     * @param centroX x del centro del círculo
     * @param centroY y del centro del círculo
     * @param radio   radio del círculo
     * @param valor   el texto que va dentro
     */
    protected void dibujarNodo(Graphics2D g2, int centroX, int centroY, int radio, String valor) {
        if (!Sprites.centrado(g2, "comun/nodo", centroX, centroY, radio * 2, radio * 2)) {
            g2.setColor(Tema.PRIMARIO);
            g2.fillOval(centroX - radio, centroY - radio, radio * 2, radio * 2);
        }
        g2.setColor(Tema.TEXTO_SOBRE_COLOR);
        g2.setFont(Tema.NEGRITA);
        dibujarTextoCentrado(g2, valor, centroX, centroY);
    }

    /**
     * Caja redondeada con texto centrado en negrita (elementos de pilas, colas, asientos...).
     *
     * @param g2    el lápiz para dibujar
     * @param x     x de la esquina superior izquierda
     * @param y     y de la esquina superior izquierda
     * @param ancho ancho de la caja
     * @param alto  alto de la caja
     * @param texto el texto que va dentro (en blanco)
     * @param fondo el color de la caja (uno de Tema)
     */
    protected void dibujarCaja(Graphics2D g2, int x, int y, int ancho, int alto, String texto, Color fondo) {
        dibujarCaja(g2, x, y, ancho, alto, texto, fondo, Tema.NEGRITA);
    }

    /**
     * Igual que la anterior, pero eligiendo la fuente (por ejemplo Tema.PEQUENA para textos largos).
     *
     * @param g2     el lápiz para dibujar
     * @param x      x de la esquina superior izquierda
     * @param y      y de la esquina superior izquierda
     * @param ancho  ancho de la caja
     * @param alto   alto de la caja
     * @param texto  el texto que va dentro (en blanco)
     * @param fondo  el color de la caja (uno de Tema)
     * @param fuente la fuente del texto (una de Tema)
     */
    protected void dibujarCaja(Graphics2D g2, int x, int y, int ancho, int alto, String texto, Color fondo, Font fuente) {
        String caja = Sprites.cajaDe(fondo);
        if (caja == null || !Sprites.marco(g2, caja, x, y, ancho, alto)) {
            g2.setColor(fondo);
            g2.fillRoundRect(x, y, ancho, alto, 10, 10);
        }
        g2.setColor(Tema.TEXTO_SOBRE_COLOR);
        g2.setFont(fuente);
        dibujarTextoCentrado(g2, texto, x + ancho / 2, y + alto / 2);
    }

    /**
     * Ícono de una persona: un círculo de color con la cabeza y los hombros en
     * blanco (pasajeros de la fila, el de la ventanilla...).
     *
     * @param g2       el lápiz para dibujar
     * @param centroX  x del centro del círculo
     * @param centroY  y del centro del círculo
     * @param diametro diámetro del círculo
     * @param color    el color del círculo (uno de Tema)
     */
    protected void dibujarAvatar(Graphics2D g2, int centroX, int centroY, int diametro, Color color) {
        double d = diametro;
        double x = centroX - d / 2;
        double y = centroY - d / 2;
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(x, y, d, d));
        // Con pixel art: la silueta del sprite comun/persona sobre el círculo de color
        if (Sprites.centrado(g2, "comun/persona", centroX, centroY, 0.88 * d, 0.88 * d)) {
            return;
        }

        Shape recorte = g2.getClip();
        double interior = 0.88 * d; // los hombros se cortan un poco antes del borde, que queda de color
        g2.clip(new Ellipse2D.Double(centroX - interior / 2, centroY - interior / 2, interior, interior));
        double yCabeza = centroY - 0.13 * d;
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(centroX - 0.36 * d, centroY + 0.07 * d, 0.72 * d, 0.75 * d)); // hombros
        g2.setColor(color);
        double aro = 0.48 * d; // separa la cabeza de los hombros
        g2.fill(new Ellipse2D.Double(centroX - aro / 2, yCabeza - aro / 2, aro, aro));
        g2.setColor(Color.WHITE);
        double cabeza = 0.40 * d;
        g2.fill(new Ellipse2D.Double(centroX - cabeza / 2, yCabeza - cabeza / 2, cabeza, cabeza));
        g2.setClip(recorte);
    }

    /**
     * Un pasajero con su retrato: un círculo del color de su prioridad con el
     * sprite adentro, sobre un fondo suave del mismo color. Si todavía no hay
     * retrato (null), dibuja el ícono de dibujarAvatar.
     *
     * El retrato ocupa el diámetro menos un borde de 2 px a cada lado; se ve
     * nítido si eso es múltiplo del tamaño del sprite (con sprites de 32 px,
     * diámetros de 36 o de 68).
     *
     * @param g2       el lápiz para dibujar
     * @param retrato  el sprite (de Retratos.de), o null si no existe
     * @param centroX  x del centro del círculo
     * @param centroY  y del centro del círculo
     * @param diametro diámetro del círculo
     * @param color    el color del borde (uno de Tema)
     */
    protected void dibujarPasajero(Graphics2D g2, BufferedImage retrato, int centroX, int centroY, int diametro,
            Color color) {
        if (retrato == null) {
            dibujarAvatar(g2, centroX, centroY, diametro, color);
            return;
        }
        double d = diametro;
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(centroX - d / 2, centroY - d / 2, d, d));
        int lado = diametro - 4;
        Ellipse2D interior = new Ellipse2D.Double(centroX - lado / 2.0, centroY - lado / 2.0, lado, lado);
        g2.setColor(Tema.PANEL);
        g2.fill(interior);
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 50));
        g2.fill(interior);

        Shape recorte = g2.getClip();
        g2.clip(interior);
        dibujarSprite(g2, retrato, centroX - lado / 2, centroY - lado / 2, lado, lado, "", color);
        g2.setClip(recorte);
    }

    /**
     * Dibuja un sprite en un rectángulo de ancho x alto, sin suavizar, para que
     * el pixel art se vea nítido. Para que no se deforme, ancho y alto deben ser
     * múltiplos del tamaño del sprite (x2, x3, x4...). Si se dibuja más pequeño
     * que el original sí se suaviza, porque al achicarlo sin suavizar se pierden
     * líneas enteras de píxeles.
     *
     * Si el sprite es null (todavía no existe el PNG) dibuja una caja con el
     * texto de respaldo, así la pantalla funciona antes de tener el arte.
     *
     * @param g2            el lápiz para dibujar
     * @param sprite        la imagen (de Recursos.cargarSprite), o null si no existe
     * @param x             x de la esquina superior izquierda
     * @param y             y de la esquina superior izquierda
     * @param ancho         ancho en pantalla
     * @param alto          alto en pantalla
     * @param textoRespaldo el texto de la caja que se dibuja si no hay sprite
     * @param colorRespaldo el color de esa caja
     */
    protected void dibujarSprite(Graphics2D g2, BufferedImage sprite, int x, int y, int ancho, int alto,
            String textoRespaldo, Color colorRespaldo) {
        if (sprite == null) {
            dibujarCaja(g2, x, y, ancho, alto, textoRespaldo, colorRespaldo);
            return;
        }
        Object anterior = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        boolean achica = ancho < sprite.getWidth() || alto < sprite.getHeight();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, achica
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(sprite, x, y, ancho, alto, null);
        if (anterior != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, anterior);
        }
    }

    /**
     * Flecha de (x1, y1) a (x2, y2), con la punta en el destino.
     *
     * @param g2 el lápiz para dibujar
     * @param x1 x del origen
     * @param y1 y del origen
     * @param x2 x del destino (donde va la punta)
     * @param y2 y del destino
     */
    protected void dibujarFlecha(Graphics2D g2, int x1, int y1, int x2, int y2) {
        dibujarFlecha(g2, x1, y1, x2, y2, Tema.TEXTO_SUAVE);
    }

    /**
     * Igual que la anterior, pero eligiendo el color (por ejemplo, para resaltar un camino).
     *
     * @param g2    el lápiz para dibujar
     * @param x1    x del origen
     * @param y1    y del origen
     * @param x2    x del destino (donde va la punta)
     * @param y2    y del destino
     * @param color el color de la flecha (uno de Tema)
     */
    protected void dibujarFlecha(Graphics2D g2, int x1, int y1, int x2, int y2, Color color) {
        Stroke anterior = g2.getStroke();
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(x1, y1, x2, y2);
        g2.setStroke(anterior);

        double angulo = Math.atan2(y2 - y1, x2 - x1);
        int punta = 10;
        int[] xs = {
            x2,
            (int) (x2 - punta * Math.cos(angulo - Math.PI / 6)),
            (int) (x2 - punta * Math.cos(angulo + Math.PI / 6))
        };
        int[] ys = {
            y2,
            (int) (y2 - punta * Math.sin(angulo - Math.PI / 6)),
            (int) (y2 - punta * Math.sin(angulo + Math.PI / 6))
        };
        g2.fillPolygon(xs, ys, 3);
    }

    // --- Desplazamiento (Scrollable): el lienzo llena el espacio si su dibujo cabe ---

    /**
     * Tamaño visible que prefiere el lienzo dentro de su barra de desplazamiento.
     *
     * @return el tamaño preferido
     */
    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    /**
     * Cuánto se mueve el dibujo con cada clic en las flechas de la barra.
     *
     * @param visible     el área visible
     * @param orientacion horizontal o vertical
     * @param direccion   hacia dónde se mueve
     * @return los píxeles que se desplaza
     */
    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
        return 16;
    }

    /**
     * Cuánto se mueve el dibujo con cada clic en la barra (fuera de la flecha).
     *
     * @param visible     el área visible
     * @param orientacion horizontal o vertical
     * @param direccion   hacia dónde se mueve
     * @return los píxeles que se desplaza (casi una pantalla)
     */
    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
        return (orientacion == SwingConstants.VERTICAL ? visible.height : visible.width) - 32;
    }

    /**
     * Indica si el lienzo toma todo el ancho visible (cuando su dibujo cabe a lo ancho).
     *
     * @return true si el dibujo cabe a lo ancho
     */
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() instanceof JViewport v && v.getWidth() >= getPreferredSize().width;
    }

    /**
     * Indica si el lienzo toma todo el alto visible (cuando su dibujo cabe a lo alto).
     *
     * @return true si el dibujo cabe a lo alto
     */
    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
    }

    /**
     * Escribe el texto centrado en (centroX, centroY) con la fuente y el color actuales.
     *
     * @param g2      el lápiz para dibujar
     * @param texto   el texto
     * @param centroX x del centro
     * @param centroY y del centro
     */
    protected void dibujarTextoCentrado(Graphics2D g2, String texto, int centroX, int centroY) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texto, centroX - fm.stringWidth(texto) / 2, centroY - fm.getHeight() / 2 + fm.getAscent());
    }
}
