package estructuras.gui.juego;

import estructuras.gui.paneles.LienzoPista;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloPista;
import estructuras.simulacion.ModuloPista.Lluvia;
import java.awt.Rectangle;

/**
 * El puesto de la pista: se elige la hora de salida. En las horas pico se
 * vende más, pero si la franja está llena el avión espera. El pronóstico de
 * lluvia es una apuesta: deja cupos y gente de los vuelos que se cancelan,
 * pero si llueve la pista aguanta la mitad (ver ModuloPista). Por dentro, el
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
                    : "Sales " + hora + ": " + retraso + " min de espera")
                    + (pista.getPronostico() == null ? "" : "\nSi llueve, " + LienzoPista.siLlueve(pista) + ".");
        });
        titulo("El pronóstico");
        dato(() -> {
            Lluvia lluvia = pista.getPronostico();
            return lluvia == null ? "Hoy no hay riesgo de lluvia."
                    : "*" + lluvia.probabilidad() + " % de lluvia de " + ModuloPista.hora(lluvia.desde()) + " a "
                            + ModuloPista.hora(lluvia.hasta() + 1) + "\nOtras aerolíneas cancelaron: hay cupos y su gente te"
                            + " compra a ti. Pero si llueve, la pista aguanta la mitad.";
        });
        titulo("Qué cuesta esperar");
        dato(() -> "La mitad de volar ese tiempo y, por cada hora completa, el "
                + Math.round(100 * Economia.COMPENSACION_POR_HORA) + " % de los tiquetes.");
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
        juego.decir(pista.getPronostico() == null ? "Elige la hora de salida: en las horas pico se vende más, pero si la"
                + " franja está llena el avión espera en tierra. Haz clic en la gráfica."
                : "Puede llover: en esas horas hay cupos y más gente quiere volar (en Asientos le cobras más), pero si"
                        + " llueve te toca esperar. ¿Te arriesgas? Haz clic en la gráfica.");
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
                        : "Está llena: sales a las " + ModuloPista.hora(salida) + ".")
                + (pista.enPronostico(franja) ? " Si llueve, " + LienzoPista.siLlueve(pista) + "." : ""));
    }
}
