package estructuras;

import estructuras.gui.VentanaPrincipal;
import javax.swing.SwingUtilities;

/**
 * Punto de entrada de la aplicación.
 */
public class Main {

    public static void main(String[] args) {
        // Swing exige que la interfaz se construya en el hilo de eventos (EDT)
        SwingUtilities.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }
}
