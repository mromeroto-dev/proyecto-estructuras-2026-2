package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.gui.componentes.BordeSprite;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.Fondo;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Pantalla de inicio: una infografía animada del simulador (ver LienzoInicio).
 * Arriba, las tres etapas con su estructura de datos en movimiento; abajo, el
 * árbol de la historia con el camino del jugador. También sirve de ejemplo de
 * cómo dibujar y animar en un PanelLienzo.
 */
public class PanelInicio extends Fondo {

    /**
     * Crea la pantalla de inicio.
     *
     * @param simulador la simulación (de ella sale la historia que dibuja el árbol)
     */
    public PanelInicio(Simulador simulador) {
        super(new BorderLayout(12, 12), "ui/fondo", Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        JPanel contenedorLienzo = new JPanel(new BorderLayout());
        contenedorLienzo.setBorder(new BordeSprite("ui/tarjeta"));
        contenedorLienzo.add(new LienzoInicio(simulador.getHistoria()), BorderLayout.CENTER);

        add(new Encabezado(Simulador.AEROLINEA,
                "Cada etapa del recorrido usa una estructura de datos distinta, y el modo historia las encadena."),
                BorderLayout.NORTH);
        add(contenedorLienzo, BorderLayout.CENTER);
    }
}
