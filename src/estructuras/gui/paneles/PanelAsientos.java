package estructuras.gui.paneles;

import estructuras.modelo.Grupo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.Simulador;
import java.util.Locale;
import javax.swing.JOptionPane;

/**
 * Panel del módulo de asientos, basado en la parte de Hanna Mesa: elegir el
 * modelo de avión, crear o borrar filas, ajustar las zonas (cuántas filas son
 * de lujo y cuántas de asistencia) y calcular la venta de los tiquetes. En el
 * modo historia, aquí se elige el avión de cada jornada.
 */
public class PanelAsientos extends PanelModulo {

    private static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");

    /** El módulo de asientos al que llaman los botones. */
    private final ModuloAsientos asientos;
    /** El modo historia: mientras dura una jornada, su avión no se puede cambiar. */
    private final Historia historia;

    /**
     * Crea la pantalla de asientos con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella sale el módulo de asientos)
     */
    public PanelAsientos(Simulador simulador) {
        super(simulador, "Asientos",
                "Arreglo dinámico: el mapa de asientos es una matriz a la que se le agregan o quitan filas.",
                new LienzoAsientos(simulador.getAsientos()));

        asientos = simulador.getAsientos();
        historia = simulador.getHistoria();

        agregarTitulo("Modelo de avión");
        for (ModeloAvion modelo : ModuloAsientos.MODELOS) {
            agregarBoton(modelo.nombre(), () -> {
                verificarAvionLibre();
                asientos.elegirModelo(modelo);
                mostrarMensaje(modelo.nombre() + ": " + modelo.filas() + " filas de " + modelo.columnas()
                        + " asientos (" + asientos.capacidad() + " en total). Zonas: " + asientos.getFilasLujo()
                        + " filas de lujo, " + asientos.getFilasAsistencia() + " de asistencia y el resto de económica."
                        + (historia.isActiva() ? " Cuando esté listo, pulsa «Confirmar y seguir»." : ""));
            });
        }

        agregarTitulo("Filas");
        agregarBoton("Crear fila", () -> {
            verificarAvionLibre();
            asientos.agregarFila();
            mostrarMensaje("Se creó la fila " + asientos.filas() + ". Ahora hay " + asientos.capacidad() + " asientos.");
        });
        agregarBoton("Borrar última fila", () -> {
            verificarAvionLibre();
            asientos.borrarFila();
            mostrarMensaje("Se borró la última fila. Ahora hay " + asientos.filas() + " filas y "
                    + asientos.capacidad() + " asientos.");
        });

        agregarTitulo("Zonas (filas)");
        agregarContador("Lujo", () -> zona(asientos.getFilasLujo()), v -> {
            verificarAvionLibre();
            int quedo = asientos.cambiarFilasLujo(v);
            mostrarZonas();
            return quedo;
        });
        agregarContador("Asistencia", () -> zona(asientos.getFilasAsistencia()), v -> {
            verificarAvionLibre();
            int quedo = asientos.cambiarFilasAsistencia(v);
            mostrarZonas();
            return quedo;
        });

        soloEnModoLibre(() -> {
            agregarTitulo("Venta");
            agregarBoton("Calcular venta", this::calcularVenta);
        });

        agregarBotonHistoria("Confirmar y seguir →", () -> {
            historia.confirmarAvion();
            irA("Migración");
        });
        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.ASIENTOS) {
                mostrarMensaje("Jornada " + historia.getNumero() + " de " + Historia.JORNADAS
                        + ": elige el avión y sus zonas, y pulsa «Confirmar y seguir».");
            }
        });
    }

    /** En el modo historia, el avión no se cambia mientras dura su jornada. */
    private void verificarAvionLibre() {
        if (historia.avionBloqueado()) {
            throw new IllegalStateException("El avión de la jornada " + historia.getNumero()
                    + " ya está confirmado: se puede cambiar al empezar la siguiente");
        }
    }

    private void mostrarZonas() {
        mostrarMensaje("Zonas: " + asientos.getFilasLujo() + " filas de lujo, " + asientos.getFilasAsistencia()
                + " de asistencia y " + asientos.filasEn(Grupo.ECONOMICA) + " de económica. "
                + (historia.isActiva() ? "Cuando esté listo, pulsa «Confirmar y seguir»."
                        : "En Abordaje, vuelve a llenar el avión para usarlas."));
    }

    /** El valor de un contador de zonas; sin modelo no hay zonas (y el contador lo avisa). */
    private int zona(int filas) {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión");
        }
        return filas;
    }

    /** Pide el precio por tiquete y muestra cuánto se recibe vendiendo todos los asientos. */
    private void calcularVenta() {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión");
        }
        String entrada = JOptionPane.showInputDialog(this, "Precio por tiquete:", "Calcular venta",
                JOptionPane.QUESTION_MESSAGE);
        if (entrada == null || entrada.isBlank()) {
            return; // canceló
        }
        double total = asientos.calcularVenta(leerPrecio(entrada));
        mostrarMensaje(asientos.capacidad() + " tiquetes × " + pesos(asientos.getPrecioTiquete())
                + " = " + pesos(total));
    }

    /**
     * Convierte lo que escribió el usuario en un número. Acepta "250000",
     * "250.000" (puntos de miles), "1.250.000,50" y "99.5".
     */
    private static double leerPrecio(String texto) {
        String limpio = texto.trim().replace("$", "").replace(" ", "");
        if (limpio.matches("\\d{1,3}(\\.\\d{3})+(,\\d+)?")) {
            limpio = limpio.replace(".", "").replace(",", ".");
        } else {
            limpio = limpio.replace(",", ".");
        }
        try {
            return Double.parseDouble(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido: escribe solo el número, por ejemplo 250000");
        }
    }

    /**
     * Formatea un valor en pesos colombianos, por ejemplo "$250.000" o "$99,50".
     *
     * @param valor el valor
     * @return el texto con el signo de pesos y los separadores de miles
     */
    static String pesos(double valor) {
        boolean entero = valor == Math.rint(valor);
        return String.format(COLOMBIA, entero ? "$%,.0f" : "$%,.2f", valor);
    }
}
