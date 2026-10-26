package estructuras.gui.paneles;

import estructuras.gui.Recursos;
import estructuras.gui.Tema;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Dibujo del módulo de asientos: el fuselaje del avión con su mapa de
 * asientos (ver LienzoAvion). Mientras no se ha elegido un modelo, muestra
 * la foto del avión.
 */
class LienzoAsientos extends LienzoAvion {

    private static final int Y_LETRAS = 116;

    private final ModuloAsientos asientos;
    private final BufferedImage foto; // foto del avión (de la parte de Hanna); null si no está

    LienzoAsientos(ModuloAsientos asientos) {
        super("Elige un modelo de avión en los botones de la izquierda", Y_LETRAS);
        this.asientos = asientos;
        this.foto = Recursos.cargarImagen("avion.png");
    }

    @Override
    boolean hayAvion() {
        return asientos.hayModelo();
    }

    @Override
    int filas() {
        return asientos.filas();
    }

    @Override
    int columnas() {
        return asientos.columnas();
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        if (!asientos.hayModelo()) {
            dibujarPortada(g2);
            return;
        }
        dibujarResumen(g2);
        dibujarAvion(g2);
    }

    @Override
    void dibujarAsiento(Graphics2D g2, int fila, int columna, int x, int y) {
        String codigo = asientos.obtenerAsiento(fila, columna).codigo();
        dibujarCaja(g2, x, y, ANCHO_ASIENTO, ALTO_ASIENTO, codigo, Tema.PRIMARIO, Tema.PEQUENA);
    }

    // --- Sin modelo: la foto del avión con un mensaje ---

    private void dibujarPortada(Graphics2D g2) {
        Rectangle visible = getVisibleRect();
        if (foto != null) {
            // Que la foto cubra todo el lienzo sin deformarse (se recorta lo que sobre)
            double escala = Math.max((double) visible.width / foto.getWidth(), (double) visible.height / foto.getHeight());
            int ancho = (int) (foto.getWidth() * escala);
            int alto = (int) (foto.getHeight() * escala);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(foto, visible.x + (visible.width - ancho) / 2, visible.y + (visible.height - alto) / 2, ancho, alto, null);
        }
        String texto = "Elige un modelo de avión en los botones de la izquierda";
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        int anchoCaja = fm.stringWidth(texto) + 32;
        int x = visible.x + (visible.width - anchoCaja) / 2;
        int y = visible.y + visible.height - 70;
        dibujarCaja(g2, x, y, anchoCaja, 36, texto, Tema.MENU_FONDO);
    }

    // --- Con modelo: resumen arriba ---

    private void dibujarResumen(Graphics2D g2) {
        ModeloAvion modelo = asientos.getModelo();
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString(modelo.nombre(), MARGEN, 28);

        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(asientos.filas() + " filas × " + asientos.columnas() + " asientos = "
                + asientos.capacidad() + " asientos", MARGEN, 50);

        Double precio = asientos.getPrecioTiquete();
        if (precio == null) {
            g2.drawString("Usa «Calcular venta» para saber cuánto se recibe vendiendo todos los tiquetes.", MARGEN, 72);
        } else {
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.EXITO);
            g2.drawString("Venta: " + asientos.capacidad() + " tiquetes × " + PanelAsientos.pesos(precio)
                    + " = " + PanelAsientos.pesos(asientos.valorVenta()), MARGEN, 72);
        }
    }
}
