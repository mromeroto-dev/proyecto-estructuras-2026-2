package estructuras.gui.juego;

import estructuras.gui.paneles.LienzoPista;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloPista;
import java.awt.Rectangle;

/**
 * El puesto de la pista: se elige la hora de salida. En las horas pico se
 * vende más, pero si la franja está llena el avión espera. Por dentro, el
 * primer cupo lo busca el árbol de segmentos, pero aquí no se ve: el árbol se
 * dibuja solo en la consola.
 */
final class EstacionPista extends Estacion {

    private final ModuloPista pista;
    private final LienzoPista dibujo;
    private boolean pidio;   // si en este ciclo ya eligió una hora

    EstacionPista(PantallaJuego juego) {
        super(juego, Etapa.PISTA, new LienzoPista(juego.getSimulador().getPista(), false));
        pista = simulador.getPista();
        dibujo = (LienzoPista) lienzo;

        titulo("Hora de salida");
        contador("Pides salir a las", pista::getPedida, f -> {
            pedir(Math.max(0, Math.min(ModuloPista.FRANJAS - 1, f)));
            return pista.getPedida();
        }, () -> 1, f -> ModuloPista.hora(f));
        dato(() -> {
            int salida = pista.franjaDeSalida();
            int retraso = pista.retrasoEsperado();
            String hora = salida >= ModuloPista.FRANJAS ? "al cierre" : "a las " + ModuloPista.hora(salida);
            return "Demanda: " + LienzoPista.porcentaje(pista.factorDemanda()) + "\n*" + (retraso == 0 ? "Sales " + hora + ", a tiempo"
                    : "Sales " + hora + ": " + retraso + " min de espera");
        });
        titulo("Qué cuesta esperar");
        dato(() -> "La espera cuesta la mitad de volar ese tiempo y, desde " + Economia.RETRASO_CON_COMPENSACION
                + " min, se compensa a cada pasajero. Si llueve, la pista aguanta la mitad.");
        ponerMostrador();

        dibujo.alHacerClic(f -> actuar(() -> pedir(f)), (i, j) -> { });
        pista.alCambiar(() -> {
            refrescar();
            lienzo.repaint();
        });
    }

    @Override
    String textoSeguir() {
        return "Salir a las " + ModuloPista.hora(pista.getPedida()) + " →";
    }

    @Override
    boolean listo() {
        return pidio;
    }

    @Override
    void seguir() {
        historia.confirmarHorario();
        juego.irAlActual();
    }

    @Override
    void reiniciar() {
        pidio = false;
    }

    @Override
    void empezar() {
        juego.decir("Elige la hora de salida: en las horas pico se vende más, pero si la franja está llena el avión espera"
                + " en tierra. Haz clic en la gráfica.");
    }

    @Override
    Rectangle lugar(String nombre) {
        return nombre.equals("grafica") ? delLienzo(dibujo.lugarDeLaGrafica()) : super.lugar(nombre);
    }

    @Override
    boolean hecho(String nombre) {
        return !enCurso() || (nombre.equals("grafica") && pidio);
    }

    private void pedir(int franja) {
        pista.pedir(franja);
        pidio = true;
        int salida = pista.franjaDeSalida();
        juego.decir("Pides las " + ModuloPista.hora(franja) + " (demanda " + LienzoPista.porcentaje(pista.factorDemanda()) + "). "
                + (salida == franja ? "Esa franja tiene cupo." : salida >= ModuloPista.FRANJAS ? "No queda cupo hasta el cierre."
                        : "Está llena: sales a las " + ModuloPista.hora(salida) + "."));
    }
}
