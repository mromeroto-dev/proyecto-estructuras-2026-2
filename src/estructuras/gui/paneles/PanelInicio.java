package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Pantalla de inicio: muestra el recorrido del pasajero y qué estructura
 * usa cada etapa. También sirve de ejemplo de cómo dibujar en un PanelLienzo.
 */
public class PanelInicio extends JPanel {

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

        LienzoRecorrido() {
            super("");
        }

        @Override
        protected void dibujar(Graphics2D g2) {
            int ancho = 170;
            int alto = 64;
            int separacion = 70;
            int total = ETAPAS.length * ancho + (ETAPAS.length - 1) * separacion;
            int x = (getWidth() - total) / 2;
            int y = getHeight() / 2 - alto / 2;

            for (int i = 0; i < ETAPAS.length; i++) {
                dibujarCaja(g2, x, y, ancho, alto, ETAPAS[i], Tema.PRIMARIO);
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
