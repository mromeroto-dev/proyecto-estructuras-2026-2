package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAbordaje.Grupo;
import estructuras.simulacion.ModuloAbordaje.PasajeroAbordaje;
import estructuras.simulacion.ModuloAsientos;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.event.MouseEvent;

/**
 * Dibujo del módulo de abordaje: el avión con un pasajero en cada asiento.
 * Los que esperan se ven con el color de su grupo; los que ya subieron, en
 * verde. Al pasar el mouse sobre un asiento se ve quién va ahí.
 */
class LienzoAbordaje extends LienzoAvion {

    private static final int Y_LETRAS = 140;

    private final ModuloAbordaje abordaje;
    private final ModuloAsientos asientos;

    LienzoAbordaje(ModuloAbordaje abordaje, ModuloAsientos asientos) {
        super("", Y_LETRAS);
        this.abordaje = abordaje;
        this.asientos = asientos;
        setToolTipText(""); // activa los tooltips; el texto sale de getToolTipText(MouseEvent)
    }

    @Override
    boolean hayAvion() {
        return abordaje.hayPasajeros();
    }

    @Override
    int filas() {
        return abordaje.filas();
    }

    @Override
    int columnas() {
        return abordaje.columnas();
    }

    /** Color de cada grupo mientras espera. */
    static Color colorDe(Grupo grupo) {
        return switch (grupo) {
            case ASISTENCIA -> Tema.ADVERTENCIA;
            case LUJO -> Tema.PRIMARIO;
            case ECONOMICA -> Tema.TEXTO_SUAVE;
        };
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        if (!abordaje.hayPasajeros()) {
            dibujarSinPasajeros(g2);
            return;
        }
        dibujarResumen(g2);
        dibujarAvion(g2);
    }

    @Override
    void dibujarAsiento(Graphics2D g2, int fila, int columna, int x, int y) {
        PasajeroAbordaje p = abordaje.pasajeroEn(fila, columna);
        Color color = colorDe(p.getGrupo());
        if (p.isABordo()) {
            g2.setColor(Tema.EXITO);
            g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
            dibujarPersona(g2, x + ANCHO_ASIENTO / 2, y, Color.WHITE);
        } else {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
            if (p.getGrupo() != Grupo.ECONOMICA) {
                // Fondo suave del color del grupo, para que asistencia y lujo resalten entre los económicos
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
                g2.fillRoundRect(x, y, ANCHO_ASIENTO, ALTO_ASIENTO, 10, 10);
            }
            Stroke anterior = g2.getStroke();
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(color);
            g2.drawRoundRect(x, y, ANCHO_ASIENTO - 1, ALTO_ASIENTO - 1, 10, 10);
            g2.setStroke(anterior);
            dibujarPersona(g2, x + ANCHO_ASIENTO / 2, y, color);
        }
    }

    /** Muñequito: cabeza y hombros, centrado en x, dentro de un asiento que empieza en y. */
    private void dibujarPersona(Graphics2D g2, int centroX, int y, Color color) {
        g2.setColor(color);
        g2.fillOval(centroX - 4, y + 4, 8, 8);                  // cabeza
        g2.fillArc(centroX - 8, y + 13, 16, 16, 0, 180);        // hombros
    }

    /** Al pasar el mouse sobre un asiento, quién va ahí y si ya subió. */
    @Override
    public String getToolTipText(MouseEvent e) {
        int[] asiento = asientoEn(e.getPoint());
        if (asiento == null) {
            return null;
        }
        PasajeroAbordaje p = abordaje.pasajeroEn(asiento[0], asiento[1]);
        return p + (p.isABordo() ? " · a bordo" : " · esperando");
    }

    // --- Sin pasajeros: qué hacer primero ---

    private void dibujarSinPasajeros(Graphics2D g2) {
        String texto = asientos.hayModelo()
                ? "Pulsa «Llenar el avión» para sentar un pasajero en cada asiento"
                : "Primero elige un modelo de avión en la sección Asientos";
        Rectangle visible = getVisibleRect();
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        int anchoCaja = fm.stringWidth(texto) + 32;
        dibujarCaja(g2, visible.x + (visible.width - anchoCaja) / 2, visible.y + visible.height / 2 - 18,
                anchoCaja, 36, texto, Tema.MENU_FONDO);
    }

    // --- Con pasajeros: resumen y leyenda arriba ---

    private void dibujarResumen(Graphics2D g2) {
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString(abordaje.getModelo(), MARGEN, 28);

        // Qué clase está abordando (como en la versión original)
        Grupo grupo = abordaje.getGrupoAbordando();
        String clase;
        Color color;
        if (abordaje.enEspera() == 0) {
            clase = "Todos abordaron";
            color = Tema.EXITO;
        } else if (grupo == null) {
            clase = "ninguna todavía";
            color = Tema.TEXTO_SUAVE;
        } else {
            clase = grupo.toString();
            color = colorDe(grupo);
        }
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        String etiqueta = "Clase abordando: ";
        g2.drawString(etiqueta, MARGEN, 52);
        g2.setColor(color);
        g2.drawString(clase, MARGEN + g2.getFontMetrics().stringWidth(etiqueta), 52);

        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        PasajeroAbordaje siguiente = abordaje.siguiente();
        g2.drawString("A bordo " + abordaje.cantidadAbordados() + " de " + abordaje.total()
                + " · esperan " + abordaje.enEspera()
                + (siguiente == null ? "" : " · sigue: " + siguiente), MARGEN, 74);

        // Leyenda
        int x = MARGEN;
        g2.setFont(Tema.PEQUENA);
        for (Grupo g : Grupo.values()) {
            x = dibujarLeyenda(g2, x, colorDe(g), false, g + " (" + abordaje.contar(g) + ")");
        }
        dibujarLeyenda(g2, x, Tema.EXITO, true, "A bordo");
    }

    /** Un cuadrito de color con su texto. Devuelve la x donde puede ir el siguiente. */
    private int dibujarLeyenda(Graphics2D g2, int x, Color color, boolean relleno, String texto) {
        int y = 88;
        g2.setColor(color);
        if (relleno) {
            g2.fillRoundRect(x, y, 14, 14, 4, 4);
        } else {
            g2.drawRoundRect(x, y, 13, 13, 4, 4);
            g2.fillOval(x + 4, y + 3, 6, 6);
        }
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(texto, x + 20, y + 11);
        return x + 20 + g2.getFontMetrics().stringWidth(texto) + 18;
    }
}
