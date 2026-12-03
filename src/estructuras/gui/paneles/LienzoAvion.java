package estructuras.gui.paneles;

import estructuras.gui.Aviones;
import estructuras.gui.Sprites;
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
 *
 * Una subclase puede pedir espacio a la izquierda del fuselaje (para dibujar
 * algo al lado, como la cola de abordaje) y un pasillo de entrada entre las
 * letras y la primera fila (por donde entran los pasajeros). En ese caso el
 * avión y lo de la izquierda se centran juntos.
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
    private final int anchoIzquierda;   // espacio que se deja a la izquierda del fuselaje
    private final int altoEntrada;      // alto del pasillo de entrada (0: no hay)

    /**
     * @param mensajeVacio texto que se muestra mientras no hay avión
     * @param yLetras      altura de las letras de las columnas (lo de arriba queda para el resumen)
     */
    LienzoAvion(String mensajeVacio, int yLetras) {
        this(mensajeVacio, yLetras, 0, 0);
    }

    /**
     * @param mensajeVacio   texto que se muestra mientras no hay avión
     * @param yLetras        altura de las letras de las columnas (lo de arriba queda para el resumen)
     * @param anchoIzquierda espacio que se deja a la izquierda del fuselaje
     * @param altoEntrada    alto del pasillo de entrada entre las letras y la primera fila
     */
    LienzoAvion(String mensajeVacio, int yLetras, int anchoIzquierda, int altoEntrada) {
        super(mensajeVacio);
        this.yLetras = yLetras;
        this.anchoIzquierda = anchoIzquierda;
        this.altoEntrada = altoEntrada;
    }

    /** @return true si hay un avión para dibujar */
    abstract boolean hayAvion();

    /** @return el nombre del modelo del avión (para su sprite) */
    abstract String modelo();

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
        int ancho = anchoGrupo() + 2 * MARGEN;
        int alto = yAsientos() + filas() * (ALTO_ASIENTO + SEPARACION) + ALTO_NARIZ / 2 + MARGEN;
        return new Dimension(ancho, alto);
    }

    /** Dibuja el fuselaje, las letras, los números de fila y cada asiento. */
    void dibujarAvion(Graphics2D g2) {
        int xMapa = xMapa();

        // Fuselaje: un óvalo alargado alrededor de los asientos (la nariz queda arriba)
        int xFuselaje = xFuselaje();
        int yFuselaje = yLetras() - ALTO_NARIZ / 2;
        int anchoFuselaje = anchoMapa() + 2 * MARGEN_FUSELAJE;
        int altoFuselaje = (yAsientos() - yFuselaje) + filas() * (ALTO_ASIENTO + SEPARACION) + ALTO_NARIZ / 2;
        if (!Sprites.marco(g2, Aviones.fuselaje(modelo()), xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje)) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje, anchoFuselaje, ALTO_NARIZ * 2);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(xFuselaje, yFuselaje, anchoFuselaje, altoFuselaje, anchoFuselaje, ALTO_NARIZ * 2);
        }

        // Letras de las columnas
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        for (int j = 0; j < columnas(); j++) {
            dibujarTextoCentrado(g2, String.valueOf((char) ('A' + j)), xAsiento(xMapa, j) + ANCHO_ASIENTO / 2, yLetras());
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

    // --- Posiciones, para que las subclases ubiquen lo que dibujan al lado o encima ---

    /** @return x donde empieza el espacio de la izquierda (o el fuselaje, si no se pidió espacio) */
    int xInicio() {
        return Math.max(MARGEN, (getWidth() - anchoGrupo()) / 2);
    }

    /** @return x del borde izquierdo del fuselaje */
    int xFuselaje() {
        return xMapa() - MARGEN_FUSELAJE;
    }

    /**
     * @return x de la pared izquierda del fuselaje a la altura y (en la nariz la
     *         pared se curva hacia adentro, como el óvalo que dibuja dibujarAvion)
     */
    int xParedIzquierda(int y) {
        double radioX = (anchoMapa() + 2 * MARGEN_FUSELAJE) / 2.0;
        double radioY = ALTO_NARIZ;
        double dy = (yLetras() - ALTO_NARIZ / 2 + radioY) - y;   // cuánto falta para que la pared sea recta
        if (dy <= 0) {
            return xFuselaje();
        }
        dy = Math.min(dy, radioY);
        return (int) Math.round(xFuselaje() + radioX - radioX * Math.sqrt(1 - (dy / radioY) * (dy / radioY)));
    }

    /**
     * @return y de las letras de las columnas: lo que queda arriba es para lo que
     *         la subclase dibuje encima (se puede sobrescribir si cambia con el tamaño)
     */
    int yLetras() {
        return yLetras;
    }

    /** @return y del centro del pasillo de entrada (entre las letras y la primera fila) */
    int yEntrada() {
        return yLetras() + 12 + altoEntrada / 2;
    }

    /** @return y de la parte de arriba de los asientos de la fila i */
    int yFila(int i) {
        return yAsientos() + i * (ALTO_ASIENTO + SEPARACION);
    }

    /** @return x de la esquina izquierda del asiento de la columna j */
    int xAsiento(int j) {
        return xAsiento(xMapa(), j);
    }

    /** @return x del centro del pasillo más cercano al asiento de la columna j */
    int xPasilloCercano(int j) {
        int centroAsiento = xAsiento(j) + ANCHO_ASIENTO / 2;
        int mejor = -1;
        for (int c = 0; c < columnas() - 1; c++) {
            if (ModuloAsientos.hayPasilloDespues(c, columnas())) {
                int centroPasillo = xAsiento(c) + ANCHO_ASIENTO + (SEPARACION + ANCHO_PASILLO) / 2;
                if (mejor < 0 || Math.abs(centroPasillo - centroAsiento) < Math.abs(mejor - centroAsiento)) {
                    mejor = centroPasillo;
                }
            }
        }
        return mejor < 0 ? centroAsiento : mejor;
    }

    private int yAsientos() {
        return yLetras() + 16 + altoEntrada;
    }

    private int xMapa() {
        return xInicio() + anchoIzquierda + MARGEN_FUSELAJE;
    }

    /** @return el ancho de lo que se centra: el espacio de la izquierda y el fuselaje */
    int anchoGrupo() {
        return anchoIzquierda + anchoMapa() + 2 * MARGEN_FUSELAJE;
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
