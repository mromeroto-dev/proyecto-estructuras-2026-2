package estructuras.gui.paneles;

import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Pasajero;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloMigracion.Resultado;
import estructuras.simulacion.Simulador;

/**
 * Panel del módulo de control de migración.
 * PENDIENTE: un lienzo propio que dibuje la fila (cola) y el historial (pila).
 */
public class PanelMigracion extends PanelModulo {

    private final ModuloMigracion migracion;

    public PanelMigracion(Simulador simulador) {
        super(simulador, "Control de migración",
                "Cola: la fila de pasajeros en orden de llegada. Pila: historial de decisiones para poder deshacer.",
                new PanelLienzo("Aquí se dibujarán la fila y el historial de decisiones"));

        migracion = simulador.getMigracion();

        agregarTitulo("Fila");
        agregarBoton("Llega un pasajero", () -> {
            Pasajero p = simulador.getGenerador().generar();
            migracion.llegarAFila(p);
            mostrarMensaje(p + " llegó a la fila");
        });
        agregarBoton("Llamar siguiente", () -> mostrarMensaje("En ventanilla: " + migracion.llamarSiguiente()));

        agregarTitulo("Decisión del oficial");
        agregarBoton("Aprobar", () -> decidir(Resultado.APROBADO));
        agregarBoton("Rechazar", () -> decidir(Resultado.RECHAZADO));
        agregarBoton("Revisión de equipaje", () -> decidir(Resultado.REVISION_EQUIPAJE));
        agregarBoton("Deshacer última", () -> {
            ModuloMigracion.Decision d = migracion.deshacer();
            mostrarMensaje("Se deshizo: " + d.resultado() + " de " + d.pasajero());
        });
    }

    private void decidir(Resultado resultado) {
        Pasajero p = migracion.getEnVentanilla();
        migracion.decidir(resultado);
        mostrarMensaje(p + ": " + resultado);
    }
}
