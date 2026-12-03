package estructuras.gui.juego;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Historia.Final;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * El árbol de la historia: los ciclos uno detrás de otro y los finales en que
 * termina. Se arma con los datos de Historia (cuántos ciclos hay y los finales
 * con su condición), así que si la historia cambia, el árbol cambia solo.
 * Marca el camino: lo jugado en verde, el ciclo actual en azul y, punteado, el
 * final al que se va encaminando el jugador.
 */
final class ArbolHistoria {

    private static final int ANCHO_FINAL = 290;
    private static final int ALTO_FINAL = 24;
    private static final int RADIO = 21;

    private ArbolHistoria() {
    }

    /** El color de cada final: verde el mejor, naranja el del medio y rojo el peor. */
    static Color colorDe(Final f) {
        return switch (f) {
            case ASCENSO -> Tema.EXITO;
            case SIGUES -> Tema.ADVERTENCIA;
            case DESPIDO -> Tema.PELIGRO;
            case SOCIO -> Tema.PUESTO_INDICE;
            case DIAN -> Tema.TORMENTA;
        };
    }

    /**
     * Dibuja el árbol en un rectángulo, sobre el papel de los diálogos.
     *
     * @param g2       el lápiz
     * @param historia de dónde salen los ciclos y los finales
     * @param x        x de la izquierda
     * @param y        y de arriba
     * @param w        el ancho
     * @param h        el alto
     * @param t        el tiempo, para lo que late
     */
    static void dibujar(Graphics2D g2, Historia historia, int x, int y, int w, int h, double t) {
        double pulso = 0.5 + 0.5 * Math.sin(t * 3.5);
        boolean terminada = historia.getEtapa() == Etapa.FINAL;
        int n = Historia.JORNADAS;
        double cy = y + h / 2.0;
        double xFinales = x + w - 10 - ANCHO_FINAL;
        double xPrimero = x + 22 + RADIO;
        double xUltimo = xFinales - 60 - RADIO;
        double separacion = n > 1 ? (xUltimo - xPrimero) / (n - 1) : 0;
        for (int c = 1; c <= n; c++) {
            double cx = xPrimero + (c - 1) * separacion;
            int estado = estado(historia, c);
            if (c > 1) {
                flecha(g2, cx - separacion + RADIO + 5, cy, cx - RADIO - 6, cy, estado > 0 ? Tema.PUESTO_HECHO : Tema.PUESTO_BLOQUEADO);
            }
            ciclo(g2, cx, cy, c, estado, pulso);
        }
        Final[] finales = Final.values();
        Final alcanzado = terminada ? historia.getFinal() : null;
        Final probable = terminada ? null : historia.getFinalProbable();
        double paso = Math.min(ALTO_FINAL + 10, (h - ALTO_FINAL - 4) / (double) (finales.length - 1));
        for (int i = 0; i < finales.length; i++) {
            double yf = cy + (i - (finales.length - 1) / 2.0) * paso;
            flecha(g2, xUltimo + RADIO + 5, cy, xFinales - 6, yf, finales[i] == alcanzado ? Tema.PUESTO_HECHO : Tema.PUESTO_BLOQUEADO);
            fin(g2, xFinales, yf - ALTO_FINAL / 2.0, finales[i], alcanzado, finales[i] == probable, pulso);
        }
    }

    /** 2 si el ciclo ya se jugó, 1 si es el actual y 0 si falta. */
    private static int estado(Historia historia, int c) {
        int actual = historia.getNumero();
        Etapa etapa = historia.getEtapa();
        if (c < actual || (c == actual && (etapa == Etapa.BALANCE || etapa == Etapa.FINAL))) {
            return 2;
        }
        return c == actual ? 1 : 0;
    }

    private static void ciclo(Graphics2D g2, double cx, double cy, int c, int estado, double pulso) {
        Color color = estado == 2 ? Tema.PUESTO_HECHO : estado == 1 ? Tema.PUESTO_RUTAS : Tema.PUESTO_BLOQUEADO;
        if (estado == 1) {
            Lapiz.conAlfa(g2, 0.15 + 0.25 * pulso, () -> {
                double halo = RADIO + 5 + 4 * pulso;
                g2.setColor(color);
                g2.fill(new Ellipse2D.Double(cx - halo, cy - halo, 2 * halo, 2 * halo));
            });
        }
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new Ellipse2D.Double(cx - RADIO - 2, cy - RADIO - 2, 2 * RADIO + 4, 2 * RADIO + 4));
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(cx - RADIO, cy - RADIO, 2 * RADIO, 2 * RADIO));
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(Color.WHITE);
        Lapiz.centrado(g2, String.valueOf(c), cx, cy);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.DIALOGO_TEXTO);
        Lapiz.centrado(g2, c == 1 ? "Tutorial" : "Ciclo " + c, cx, cy + RADIO + 13);
    }

    private static void fin(Graphics2D g2, double x, double y, Final f, Final alcanzado, boolean probable, double pulso) {
        Color color = colorDe(f);
        boolean apagado = alcanzado != null && f != alcanzado;
        Stroke antes = g2.getStroke();
        if (f == alcanzado) {
            Lapiz.conAlfa(g2, 0.15 + 0.25 * pulso, () -> {
                g2.setColor(color);
                g2.fill(new RoundRectangle2D.Double(x - 5, y - 5, ANCHO_FINAL + 10, ALTO_FINAL + 10, 16, 16));
            });
            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Double(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10));
        } else {
            if (!Sprites.marco(g2, "historia/final", (int) x, (int) y, ANCHO_FINAL, ALTO_FINAL)) {
                g2.setColor(Tema.PANEL);
                g2.fill(new RoundRectangle2D.Double(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10));
            }
            g2.setColor(apagado ? Tema.BORDE : color);
            g2.fill(new RoundRectangle2D.Double(x, y, 7, ALTO_FINAL, 6, 6));
            g2.setStroke(probable ? new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {6f, 5f}, 0f)
                    : new BasicStroke(1f));
            g2.setColor(probable ? color : Tema.BORDE);
            g2.draw(new RoundRectangle2D.Double(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10));
            g2.setStroke(antes);
        }
        g2.setFont(Tema.PEQUENA_NEGRITA);
        g2.setColor(f == alcanzado ? Color.WHITE : apagado ? Tema.TEXTO_SUAVE : Tema.TEXTO);
        g2.drawString(f.getTitulo(), (float) x + 15, (float) y + 16);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(f == alcanzado ? Color.WHITE : Tema.TEXTO_SUAVE);
        String condicion = f.getCondicion() + (f.getMinimo() >= 0 ? " en migración" : "");
        g2.drawString(condicion, (float) (x + ANCHO_FINAL - 10 - g2.getFontMetrics().stringWidth(condicion)), (float) y + 16);
    }

    private static void flecha(Graphics2D g2, double x1, double y1, double x2, double y2, Color color) {
        Stroke antes = g2.getStroke();
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
        g2.setStroke(antes);
        double a = Math.atan2(y2 - y1, x2 - x1);
        Path2D p = new Path2D.Double();
        p.moveTo(x2, y2);
        p.lineTo(x2 - 10 * Math.cos(a - 0.5), y2 - 10 * Math.sin(a - 0.5));
        p.lineTo(x2 - 10 * Math.cos(a + 0.5), y2 - 10 * Math.sin(a + 0.5));
        p.closePath();
        g2.fill(p);
    }
}
