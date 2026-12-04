package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.simulacion.ArbolFinales.Cuentas;
import estructuras.simulacion.Encargos;
import estructuras.simulacion.Flota;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.Progreso;
import estructuras.simulacion.Simulador;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Panel de la historia: el árbol de decisión con que se escoge el final, con
 * lo que se necesita para cada uno, y el árbol n-ario de las decisiones de
 * cada ciclo (el noticiero, los encargos y la DIAN). Con las cuentas de la
 * izquierda se prueba a qué final se llegaría.
 */
public class PanelHistoria extends PanelModulo {

    private static final int MILLON = 1_000_000;

    /** El lienzo, para cambiar lo que se ve. */
    private final LienzoHistoria dibujo;
    private int aciertos = 75;
    private int libros = 200;     // en millones
    private int favores;
    private int sospecha;
    private int ciclo;            // el que se ve en las decisiones (0 = todos)

    /**
     * Crea la pantalla de la historia.
     *
     * @param simulador la simulación de la consola
     * @param progreso  para marcar los finales a los que ya se llegó en el juego
     */
    public PanelHistoria(Simulador simulador, Progreso progreso) {
        super(simulador, "Historia",
                "El árbol de los finales, con lo que se necesita para cada uno, y el de las decisiones. Ojo: aquí se cuenta todo.",
                new LienzoHistoria(progreso));
        dibujo = (LienzoHistoria) lienzo;
        ponerCuentas();

        agregarTitulo("Qué ver");
        agregarBoton("Los finales", () -> {
            verFinales();
            contarFinal();
        });
        agregarBoton("Las decisiones", this::verDecisiones);

        agregarTitulo("¿Y si terminaras así?");
        agregarContador("Migración", () -> aciertos, v -> {
            aciertos = entre(0, v, 100);
            return probar(aciertos);
        }, () -> 5, v -> v + " %");
        agregarContador("Los libros", () -> libros, v -> {
            libros = entre(-2000, v, 4000);
            return probar(libros);
        }, () -> 50, v -> Dinero.corto((double) v * MILLON));
        agregarContador("Favores", () -> favores, v -> {
            favores = entre(0, v, dibujo.cuantosEncargos());
            return probar(favores);
        }, () -> 1, v -> v + " de " + dibujo.cuantosEncargos());
        agregarContador("Sospecha", () -> sospecha, v -> {
            sospecha = entre(0, v, Encargos.LIMITE);
            return probar(sospecha);
        }, () -> 10, v -> v + " %");
        agregarDato(() -> "<html>Saldría: <b>" + dibujo.decidir().getTitulo() + "</b></html>");

        agregarTitulo("Las decisiones de");
        agregarContador("Ciclo", () -> ciclo, v -> {
            ciclo = entre(0, v, Historia.JORNADAS);
            verDecisiones();
            return ciclo;
        }, () -> 1, v -> v == 0 ? "todos" : String.valueOf(v));

        // Los archivos se pueden haber cambiado mientras tanto
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                dibujo.recargar(ciclo);
                lienzo.revalidate();
                lienzo.repaint();
            }
        });
    }

    private static int entre(int minimo, int v, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }

    private void ponerCuentas() {
        dibujo.setCuentas(new Cuentas(aciertos, 100, (long) libros * MILLON, favores, sospecha));
    }

    /** Se cambió una de las cuentas: marca su camino. */
    private int probar(int valor) {
        ponerCuentas();
        verFinales();
        contarFinal();
        return valor;
    }

    private void verFinales() {
        if (!dibujo.isVerFinales()) {
            dibujo.verFinales();
            lienzo.scrollRectToVisible(new Rectangle(0, 0, 1, 1));
        }
    }

    private void contarFinal() {
        Final f = dibujo.decidir();
        Arreglo<ModeloAvion> aviones = Flota.desbloquea(f);
        mostrarMensaje(f.getTitulo() + ": " + f.getDescripcion() + (aviones.esVacio() ? "" : " Desbloquea el "
                + aviones.obtener(0).nombre() + "."));
    }

    private void verDecisiones() {
        dibujo.verDecisiones(ciclo);
        lienzo.scrollRectToVisible(new Rectangle(0, 0, 1, 1));
        mostrarMensaje(ciclo == 0 ? "Todas las decisiones de la historia. Con − y + se ve un solo ciclo."
                : "Las decisiones del ciclo " + ciclo + ".");
    }
}
