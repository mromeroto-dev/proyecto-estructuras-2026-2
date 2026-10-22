package estructuras.gui.paneles;

import estructuras.gui.Recursos;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Dibujo del módulo de asientos: el fuselaje del avión con su mapa de
 * asientos (filas numeradas, columnas con letras y un pasillo cada tres
 * asientos). Mientras no se ha elegido un modelo, muestra la foto del avión.
 *
 * Si el avión tiene muchas filas, el lienzo se hace más alto y aparece la
 * barra de desplazamiento.
 */
class LienzoAsientos extends PanelLienzo {

    private static final int MARGEN = 16;
    private static final int ANCHO_ASIENTO = 40;
    private static final int ALTO_ASIENTO = 24;
    private static final int SEPARACION = 6;
    private static final int ANCHO_PASILLO = 26;
    private static final int ANCHO_NUMERO_FILA = 30;
    private static final int Y_LETRAS = 116;          // donde van las letras de las columnas
    private static final int Y_ASIENTOS = Y_LETRAS + 16;
    private static final int MARGEN_FUSELAJE = 18;
    private static final int ALTO_NARIZ = 70;         // espacio redondeado arriba (la nariz del avión)

    private final ModuloAsientos asientos;
    private final BufferedImage foto; // foto del avión (de la parte de Hanna); null si no está

    LienzoAsientos(ModuloAsientos asientos) {
        super("Elige un modelo de avión en los botones de la izquierda");
        this.asientos = asientos;
        this.foto = Recursos.cargarImagen("avion.png");
    }

    /** Con un avión elegido, pide el alto necesario para todas sus filas (aparece la barra si no cabe). */
    @Override
    public Dimension getPreferredSize() {
        if (!asientos.hayModelo()) {
            return super.getPreferredSize();
        }
        int ancho = anchoMapa() + 2 * (MARGEN + MARGEN_FUSELAJE);
        int alto = Y_ASIENTOS + asientos.filas() * (ALTO_ASIENTO + SEPARACION) + ALTO_NARIZ / 2 + MARGEN;
        return new Dimension(ancho, alto);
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

    // --- Con modelo: resumen arriba y el mapa del avión ---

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

    private void dibujarAvion(Graphics2D g2) {
        int filas = asientos.filas();
        int columnas = asientos.columnas();
        int xMapa = Math.max(MARGEN + MARGEN_FUSELAJE, (getWidth() - anchoMapa()) / 2);

        // Fuselaje: un óvalo alargado alrededor de los asientos (la nariz queda arriba)
        int xFuselaje = xMapa - MARGEN_FUSELAJE;
        int yFuselaje = Y_LETRAS - ALTO_NARIZ / 2;
        int anchoFuselaje = anchoMapa() + 2 * MARGEN_FUSELAJE;
        int altoFuselaje = (Y_ASIENTOS - yFuselaje) + filas * (ALTO_ASIENTO + SEPARACION) + ALTO_NARIZ / 2;
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje, anchoFuselaje, ALTO_NARIZ * 2);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje, anchoFuselaje, ALTO_NARIZ * 2);

        // Letras de las columnas
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        for (int j = 0; j < columnas; j++) {
            dibujarTextoCentrado(g2, String.valueOf((char) ('A' + j)), xAsiento(xMapa, j) + ANCHO_ASIENTO / 2, Y_LETRAS);
        }

        // Filas: número a la izquierda y los asientos
        for (int i = 0; i < filas; i++) {
            int y = Y_ASIENTOS + i * (ALTO_ASIENTO + SEPARACION);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, String.valueOf(i + 1), xMapa + ANCHO_NUMERO_FILA / 2 - 4, y + ALTO_ASIENTO / 2);
            for (int j = 0; j < columnas; j++) {
                String codigo = asientos.obtenerAsiento(i, j).codigo();
                dibujarCaja(g2, xAsiento(xMapa, j), y, ANCHO_ASIENTO, ALTO_ASIENTO, codigo, Tema.PRIMARIO, Tema.PEQUENA);
            }
        }
    }

    /** x del asiento de la columna j, contando los pasillos que hay antes. */
    private int xAsiento(int xMapa, int j) {
        int pasillosAntes = 0;
        for (int c = 0; c < j; c++) {
            if (ModuloAsientos.hayPasilloDespues(c, asientos.columnas())) {
                pasillosAntes++;
            }
        }
        return xMapa + ANCHO_NUMERO_FILA + j * (ANCHO_ASIENTO + SEPARACION) + pasillosAntes * ANCHO_PASILLO;
    }

    /** Ancho del mapa: números de fila, asientos, separaciones y pasillos. */
    private int anchoMapa() {
        int columnas = asientos.columnas();
        int pasillos = 0;
        for (int c = 0; c < columnas; c++) {
            if (ModuloAsientos.hayPasilloDespues(c, columnas)) {
                pasillos++;
            }
        }
        return ANCHO_NUMERO_FILA + columnas * ANCHO_ASIENTO + (columnas - 1) * SEPARACION + pasillos * ANCHO_PASILLO;
    }
}
