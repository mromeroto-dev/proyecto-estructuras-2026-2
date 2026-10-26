package estructuras.gui.paneles;

import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAbordaje.Grupo;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.Simulador;

/**
 * Panel del módulo de abordaje, basado en el código de abordaje del grupo:
 * llenar el avión elegido en Asientos y subir a los pasajeros por prioridad.
 */
public class PanelAbordaje extends PanelModulo {

    /** El módulo de abordaje al que llaman los botones. */
    private final ModuloAbordaje abordaje;

    /**
     * Crea la pantalla de abordaje con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen los módulos de abordaje y de asientos)
     */
    public PanelAbordaje(Simulador simulador) {
        super(simulador, "Abordaje",
                "Cola con prioridad: suben primero quienes necesitan asistencia, luego clase de lujo y por último económica.",
                new LienzoAbordaje(simulador.getAbordaje(), simulador.getAsientos()));

        abordaje = simulador.getAbordaje();
        ModuloAsientos asientos = simulador.getAsientos();

        agregarTitulo("Pasajeros");
        agregarBoton("Llenar el avión", () -> {
            int total = abordaje.llenarAvion(asientos);
            mostrarMensaje("El " + abordaje.getModelo() + " se llenó con " + total + " pasajeros: "
                    + abordaje.contar(Grupo.ASISTENCIA) + " necesitan asistencia, "
                    + abordaje.contar(Grupo.LUJO) + " de lujo y "
                    + abordaje.contar(Grupo.ECONOMICA) + " de económica.");
        });

        agregarTitulo("Abordar");
        agregarBoton("Subir 1 pasajero", () -> subir(1));
        agregarBoton("Subir 10 pasajeros", () -> subir(10));
    }

    private void subir(int cantidad) {
        int subieron = abordaje.abordar(cantidad);
        String texto = subieron == 1
                ? "Subió: " + abordaje.ultimoAbordado() + "."
                : "Subieron " + subieron + " pasajeros. Clase abordando: " + abordaje.getGrupoAbordando() + ".";
        if (abordaje.enEspera() == 0) {
            texto += " ¡Todos abordaron!";
        }
        mostrarMensaje(texto);
    }
}
