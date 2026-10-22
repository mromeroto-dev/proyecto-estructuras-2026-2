package estructuras;

import estructuras.gui.VentanaPrincipal;
import estructuras.simulacion.Simulador;
import javax.swing.SwingUtilities;

/**
 * Punto de entrada de la aplicación.
 */
public class Main {

    private Main() {
    }

    /**
     * Crea la simulación y abre la ventana principal.
     *
     * @param args no se usan
     */
    public static void main(String[] args) {
        Simulador simulador = new Simulador();
        // Swing exige que la interfaz se construya en el hilo de eventos (EDT)
        SwingUtilities.invokeLater(() -> new VentanaPrincipal(simulador).setVisible(true));
    }
}
