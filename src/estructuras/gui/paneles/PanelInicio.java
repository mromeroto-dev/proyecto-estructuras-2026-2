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
 * Pantalla de inicio de la consola: una infografía animada del simulador, con
 * cada etapa y su estructura de datos en movimiento (ver LienzoInicio).
 * También sirve de ejemplo de cómo dibujar y animar en un PanelLienzo.
 */
public class PanelInicio extends Fondo {

    /** Crea la pantalla de inicio. */
    public PanelInicio() {
        super(new BorderLayout(12, 12), "ui/fondo", Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        JPanel contenedorLienzo = new JPanel(new BorderLayout());
        contenedorLienzo.setBorder(new BordeSprite("ui/tarjeta"));
        contenedorLienzo.add(new LienzoInicio(), BorderLayout.CENTER);

        add(new Encabezado(Simulador.AEROLINEA, "La consola: cada sección es una etapa del recorrido y usa una estructura"
                + " de datos distinta. Aquí funcionan por separado."), BorderLayout.NORTH);
        add(contenedorLienzo, BorderLayout.CENTER);
    }
}
