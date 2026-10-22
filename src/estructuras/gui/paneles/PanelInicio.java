package estructuras.gui.paneles;

import estructuras.gui.Recursos;
import estructuras.gui.Tema;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Pantalla de inicio: muestra el recorrido del pasajero y qué estructura
 * usa cada etapa. También sirve de ejemplo de cómo dibujar en un PanelLienzo.
 */
public class PanelInicio extends JPanel {

    /**
     * Crea la pantalla de inicio.
     *
     * @param simulador la simulación (de ella sale el vuelo del título)
     */
    public PanelInicio(Simulador simulador) {
        setLayout(new BorderLayout(12, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        JPanel contenedorLienzo = new JPanel(new BorderLayout());
        contenedorLienzo.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        contenedorLienzo.add(new LienzoRecorrido(), BorderLayout.CENTER);

        add(new Encabezado("Vuelo " + simulador.getVuelo(),
                "Recorrido del pasajero: cada etapa usa una estructura de datos distinta."), BorderLayout.NORTH);
        add(contenedorLienzo, BorderLayout.CENTER);
    }

    private static class LienzoRecorrido extends PanelLienzo {

        private static final String[] ETAPAS = {"Asientos", "Migración", "Abordaje"};
        private static final String[] ESTRUCTURAS = {"Arreglo dinámico", "Cola + Pila", "Cola con prioridad"};
        private static final String[] NOMBRES_SPRITE = {"etapa_asientos", "etapa_migracion", "etapa_abordaje"};

        // Los sprites se cargan una sola vez; si no existen quedan en null y se dibuja la caja
        private final BufferedImage[] sprites = new BufferedImage[ETAPAS.length];

        LienzoRecorrido() {
            super("");
            for (int i = 0; i < ETAPAS.length; i++) {
                sprites[i] = Recursos.cargarSprite(NOMBRES_SPRITE[i]);
            }
        }

        @Override
        protected void dibujar(Graphics2D g2) {
            int ancho = 192; // 192 x 64 = sprite de 96 x 32 a escala x2
            int alto = 64;
            int separacion = 70;
            int total = ETAPAS.length * ancho + (ETAPAS.length - 1) * separacion;
            int x = (getWidth() - total) / 2;
            int y = getHeight() / 2 - alto / 2;

            for (int i = 0; i < ETAPAS.length; i++) {
                dibujarSprite(g2, sprites[i], x, y, ancho, alto, ETAPAS[i], Tema.PRIMARIO);
                g2.setFont(Tema.NORMAL);
                g2.setColor(Tema.TEXTO_SUAVE);
                dibujarTextoCentrado(g2, ESTRUCTURAS[i], x + ancho / 2, y + alto + 20);
                if (i < ETAPAS.length - 1) {
                    dibujarFlecha(g2, x + ancho + 10, y + alto / 2, x + ancho + separacion - 10, y + alto / 2);
                }
                x += ancho + separacion;
            }
        }
    }
}
