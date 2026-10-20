package estructuras.gui.paneles;

import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Pasajero;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.Simulador;

/**
 * Panel del módulo de asientos y sobreventa.
 * PENDIENTE: un lienzo propio que dibuje el mapa de asientos.
 */
public class PanelAsientos extends PanelModulo {

    public PanelAsientos(Simulador simulador) {
        super(simulador, "Asientos y sobreventa",
                "Arreglo dinámico: el avión es una matriz de asientos y la venta de tiquetes puede superar la capacidad.",
                new PanelLienzo("Aquí se dibujará el mapa de asientos del avión"));

        ModuloAsientos asientos = simulador.getAsientos();

        agregarTitulo("Venta");
        agregarBoton("Vender tiquete", () -> {
            Pasajero p = simulador.getGenerador().generar();
            asientos.venderTiquete(p);
            mostrarMensaje("Tiquete vendido a " + p + ", clase " + p.getClase());
        });
        agregarBoton("¿Hay sobreventa?", () -> mostrarMensaje(asientos.haySobreventa()
                ? "Sí: hay más tiquetes vendidos que asientos"
                : "No: todavía hay asientos disponibles"));
    }
}
