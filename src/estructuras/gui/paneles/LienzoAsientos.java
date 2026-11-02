package estructuras.gui.paneles;

import estructuras.gui.Recursos;
import estructuras.gui.Tema;
import estructuras.modelo.Grupo;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Dibujo del módulo de asientos: el fuselaje del avión con su mapa de
 * asientos (ver LienzoAvion), cada uno con el color de su zona: lujo,
 * asistencia o económica (los mismos colores del abordaje). Mientras no se
 * ha elegido un modelo, muestra la foto del avión.
 */
class LienzoAsientos extends LienzoAvion {

    private static final int Y_LETRAS = 140;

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
        dibujarCaja(g2, x, y, ANCHO_ASIENTO, ALTO_ASIENTO, codigo, LienzoAbordaje.colorDe(asientos.zonaDe(fila)), Tema.PEQUENA);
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
        dibujarZonas(g2, 62);

        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        Double precio = asientos.getPrecioTiquete();
        if (precio == null) {
            g2.drawString("Usa «Calcular venta» para saber cuánto se recibe vendiendo todos los tiquetes.", MARGEN, 98);
        } else {
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.EXITO);
            g2.drawString("Venta: " + asientos.capacidad() + " tiquetes × " + PanelAsientos.pesos(precio)
                    + " = " + PanelAsientos.pesos(asientos.valorVenta()), MARGEN, 98);
        }
    }

    /** Leyenda de las zonas, de adelante hacia atrás: un cuadrito de su color y sus filas. */
    private void dibujarZonas(Graphics2D g2, int y) {
        g2.setFont(Tema.PEQUENA);
        FontMetrics fm = g2.getFontMetrics();
        int x = MARGEN;
        int primera = 1; // primera fila de la zona, contando desde 1
        for (Grupo zona : new Grupo[] {Grupo.LUJO, Grupo.ASISTENCIA, Grupo.ECONOMICA}) {
            int filas = asientos.filasEn(zona);
            String rango = filas == 0 ? "ninguna fila"
                    : filas == 1 ? "fila " + primera
                    : "filas " + primera + "–" + (primera + filas - 1);
            String nombre = switch (zona) {
                case LUJO -> "Lujo";
                case ASISTENCIA -> "Asistencia";
                case ECONOMICA -> "Económica";
            };
            String texto = nombre + ": " + rango + " (" + filas * asientos.columnas() + ")";
            g2.setColor(LienzoAbordaje.colorDe(zona));
            g2.fillRoundRect(x, y, 14, 14, 4, 4);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString(texto, x + 20, y + 11);
            x += 20 + fm.stringWidth(texto) + 18;
            primera += filas;
        }
    }
}
