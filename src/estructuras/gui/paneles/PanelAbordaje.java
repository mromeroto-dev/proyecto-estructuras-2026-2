package estructuras.gui.paneles;

import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Pasajero;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.Simulador;

/**
 * Panel del módulo de abordaje.
 * PENDIENTE: un lienzo propio que dibuje la sala de espera ordenada por prioridad.
 */
public class PanelAbordaje extends PanelModulo {

    public PanelAbordaje(Simulador simulador) {
        super(simulador, "Abordaje",
                "Cola con prioridad: abordan primero asistencia especial, luego primera, ejecutiva y económica.",
                new PanelLienzo("Aquí se dibujará la sala de espera por grupos de abordaje"));

        ModuloAbordaje abordaje = simulador.getAbordaje();

        agregarTitulo("Sala de espera");
        agregarBoton("Llega un pasajero", () -> {
            Pasajero p = simulador.getGenerador().generar();
            abordaje.llegarASala(p);
            mostrarMensaje(p + " llegó a la sala (grupo " + ModuloAbordaje.prioridadDe(p) + ")");
        });
        agregarBoton("Abordar siguiente", () -> mostrarMensaje("Abordó: " + abordaje.abordarSiguiente()));
    }
}
