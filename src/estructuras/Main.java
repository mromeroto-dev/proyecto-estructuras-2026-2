package estructuras;

import estructuras.gui.VentanaPrincipal;
import estructuras.simulacion.AjustesGuardados;
import estructuras.simulacion.Simulador;
import javax.swing.SwingUtilities;

/**
 * Punto de entrada de la aplicación.
 */
public class Main {

    private Main() {
    }

    /**
     * Crea la simulación, le carga los ajustes guardados (los de Configuración)
     * y abre la ventana principal. Al cerrar el programa, los ajustes se
     * vuelven a guardar (en AjustesGuardados.ARCHIVO, que no se sube a GitHub).
     *
     * @param args no se usan
     */
    public static void main(String[] args) {
        Simulador simulador = new Simulador();
        AjustesGuardados ajustes = simulador.getAjustesGuardados();
        if (ajustes.cargar(AjustesGuardados.ARCHIVO) > 0) {
            simulador.getPista().reiniciar(); // el día del modo libre, ya con el tráfico y la lluvia guardados
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> ajustes.guardar(AjustesGuardados.ARCHIVO)));
        // Swing exige que la interfaz se construya en el hilo de eventos (EDT)
        SwingUtilities.invokeLater(() -> new VentanaPrincipal(simulador).setVisible(true));
    }
}
