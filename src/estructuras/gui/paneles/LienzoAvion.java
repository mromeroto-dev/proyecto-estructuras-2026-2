package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.ModuloAsientos;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;

/**
 * Base de los lienzos que dibujan el avión por dentro (asientos y abordaje):
 * el fuselaje, las letras de las columnas, los números de fila y un lugar
 * por asiento, con un pasillo cada tres asientos. Cada subclase decide qué
 * se pinta en cada asiento (dibujarAsiento).
 *
 * Si el avión tiene muchas filas, el lienzo se hace más alto y aparece la
 * barra de desplazamiento.
 */
abstract class LienzoAvion extends PanelLienzo {

    static final int MARGEN = 16;
    static final int ANCHO_ASIENTO = 40;
    static final int ALTO_ASIENTO = 24;
    static final int SEPARACION = 6;
    static final int ANCHO_PASILLO = 26;
    static final int ANCHO_NUMERO_FILA = 30;
    static final int MARGEN_FUSELAJE = 18;
    static final int ALTO_NARIZ = 70;   // espacio redondeado arriba (la nariz del avión)

    private final int yLetras;          // dónde van las letras de las columnas

    /**
     * @param mensajeVacio texto que se muestra mientras no hay avión
     * @param yLetras      altura de las letras de las columnas (lo de arriba queda para el resumen)
     */
    LienzoAvion(String mensajeVacio, int yLetras) {
        super(mensajeVacio);
        this.yLetras = yLetras;
    }

    /** @return true si hay un avión para dibujar */
    abstract boolean hayAvion();

    /** @return cuántas filas tiene el avión */
    abstract int filas();

    /** @return cuántos asientos tiene cada fila */
    abstract int columnas();

    /** Dibuja lo que va en el asiento (fila, columna), cuya esquina superior izquierda es (x, y). */
    abstract void dibujarAsiento(Graphics2D g2, int fila, int columna, int x, int y);

    /** Con un avión, pide el alto necesario para todas sus filas (aparece la barra si no cabe). */
    @Override
    public Dimension getPreferredSize() {
        if (!hayAvion()) {
            return super.getPreferredSize();
        }
        int ancho = anchoMapa() + 2 * (MARGEN + MARGEN_FUSELAJE);
        int alto = yAsientos() + filas() * (ALTO_ASIENTO + SEPARACION) + ALTO_NARIZ / 2 + MARGEN;
        return new Dimension(ancho, alto);
    }

    /** Dibuja el fuselaje, las letras, los números de fila y cada asiento. */
    void dibujarAvion(Graphics2D g2) {
        int xMapa = xMapa();

        // Fuselaje: un óvalo alargado alrededor de los asientos (la nariz queda arriba)
        int xFuselaje = xMapa - MARGEN_FUSELAJE;
        int yFuselaje = yLetras - ALTO_NARIZ / 2;
        int anchoFuselaje = anchoMapa() + 2 * MARGEN_FUSELAJE;
        int altoFuselaje = (yAsientos() - yFuselaje) + filas() * (ALTO_ASIENTO + SEPARACION) + ALTO_NARIZ / 2;
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje, anchoFuselaje, ALTO_NARIZ * 2);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje, anchoFuselaje, ALTO_NARIZ * 2);

        // Letras de las columnas
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        for (int j = 0; j < columnas(); j++) {
            dibujarTextoCentrado(g2, String.valueOf((char) ('A' + j)), xAsiento(xMapa, j) + ANCHO_ASIENTO / 2, yLetras);
        }

        // Filas: número a la izquierda y los asientos
        for (int i = 0; i < filas(); i++) {
            int y = yFila(i);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, String.valueOf(i + 1), xMapa + ANCHO_NUMERO_FILA / 2 - 4, y + ALTO_ASIENTO / 2);
            for (int j = 0; j < columnas(); j++) {
                dibujarAsiento(g2, i, j, xAsiento(xMapa, j), y);
            }
        }
    }

    /**
     * Busca qué asiento hay debajo de un punto (por ejemplo, el mouse).
     *
     * @return {fila, columna}, o null si el punto no cae sobre un asiento
     */
    int[] asientoEn(Point p) {
        if (!hayAvion()) {
            return null;
        }
        int xMapa = xMapa();
        for (int i = 0; i < filas(); i++) {
            int y = yFila(i);
            if (p.y < y || p.y >= y + ALTO_ASIENTO) {
                continue;
            }
            for (int j = 0; j < columnas(); j++) {
                int x = xAsiento(xMapa, j);
                if (p.x >= x && p.x < x + ANCHO_ASIENTO) {
                    return new int[] {i, j};
                }
            }
        }
        return null;
    }

    private int yAsientos() {
        return yLetras + 16;
    }

    private int yFila(int i) {
        return yAsientos() + i * (ALTO_ASIENTO + SEPARACION);
    }

    private int xMapa() {
        return Math.max(MARGEN + MARGEN_FUSELAJE, (getWidth() - anchoMapa()) / 2);
    }

    /** x del asiento de la columna j, contando los pasillos que hay antes. */
    private int xAsiento(int xMapa, int j) {
        int pasillosAntes = 0;
        for (int c = 0; c < j; c++) {
            if (ModuloAsientos.hayPasilloDespues(c, columnas())) {
                pasillosAntes++;
            }
        }
        return xMapa + ANCHO_NUMERO_FILA + j * (ANCHO_ASIENTO + SEPARACION) + pasillosAntes * ANCHO_PASILLO;
    }

    /** Ancho del mapa: números de fila, asientos, separaciones y pasillos. */
    private int anchoMapa() {
        int pasillos = 0;
        for (int c = 0; c < columnas(); c++) {
            if (ModuloAsientos.hayPasilloDespues(c, columnas())) {
                pasillos++;
            }
        }
        return ANCHO_NUMERO_FILA + columnas() * ANCHO_ASIENTO + (columnas() - 1) * SEPARACION + pasillos * ANCHO_PASILLO;
    }
}
