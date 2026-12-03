package estructuras.gui.juego;

import estructuras.gui.paneles.LienzoAbordaje;
import estructuras.modelo.Grupo;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloAbordaje;
import java.awt.Rectangle;
import javax.swing.Timer;

/**
 * El puesto de abordaje (cola con prioridad): los que viajan llegan a la sala
 * y suben solos, por prioridad, en unos 13 segundos. El botón grande lo
 * termina de una vez si no se quiere esperar.
 */
final class EstacionAbordaje extends Estacion {

    private static final int INTERVALO = 40;
    private static final int DURACION_LLEGADAS = 4000;    // en lo que llegan todos a la sala
    private static final int PAUSA_ANTES_DE_SUBIR = 400;
    private static final int DURACION_SUBIDA = 8000;      // en lo que salen todos de la cola (más lo que camina el último)

    private final ModuloAbordaje abordaje;
    private final LienzoAbordaje dibujo;
    private final Timer reloj = new Timer(INTERVALO, e -> avanzar());
    private long transcurrido;      // lo que lleva el abordaje, sin contar las pausas
    private long ultimoTic;

    EstacionAbordaje(PantallaJuego juego) {
        super(juego, Etapa.ABORDAJE, new LienzoAbordaje(juego.getSimulador().getAbordaje(),
                () -> juego.getSimulador().getHistoria().pendiente()));
        abordaje = simulador.getAbordaje();
        dibujo = (LienzoAbordaje) lienzo;
    }

    @Override
    String textoSeguir() {
        return abordaje.hayPasajeros() && terminado() ? null : "Saltar el abordaje »";
    }

    @Override
    boolean listo() {
        return false;
    }

    /** Termina de una vez el abordaje. */
    @Override
    void seguir() {
        reloj.stop();
        if (abordaje.porLlegar() > 0) {
            abordaje.llegar(abordaje.porLlegar());
        }
        if (abordaje.enEspera() > 0) {
            abordaje.abordar(abordaje.enEspera());
        }
        dibujo.reiniciar();
        historia.revisar();
        juego.irAlActual();
    }

    @Override
    void reiniciar() {
        reloj.stop();
        dibujo.reiniciar();
        lienzo.revalidate();
    }

    @Override
    void empezar() {
        if (abordaje.hayPasajeros()) {
            return;
        }
        int total = historia.llenarAvion();
        dibujo.reiniciar();
        lienzo.revalidate(); // el avión lleno cambia el tamaño del dibujo
        lienzo.repaint();
        if (historia.revisar()) {
            juego.error("Migración no aprobó a nadie: el avión sale vacío.");
            return;
        }
        juego.decir("Viajan " + total + " pasajeros (" + abordaje.contar(Grupo.ASISTENCIA) + " de asistencia, "
                + abordaje.contar(Grupo.LUJO) + " de lujo y " + abordaje.contar(Grupo.ECONOMICA) + " de económica).");
        transcurrido = 0;
        ultimoTic = System.currentTimeMillis();
        reloj.start();
    }

    @Override
    void pausar(boolean pausa) {
        if (pausa) {
            reloj.stop();
        } else if (enCurso() && abordaje.hayPasajeros() && !terminado()) {
            ultimoTic = System.currentTimeMillis();
            reloj.start();
        }
    }

    @Override
    Rectangle lugar(String nombre) {
        return nombre.equals("cola") ? super.lugar("lienzo") : super.lugar(nombre);
    }

    private boolean terminado() {
        return abordaje.porLlegar() == 0 && abordaje.enEspera() == 0;
    }

    /** Cada tic: llegan o suben los que ya deberían, según el tiempo que pasó. */
    private void avanzar() {
        long ahora = System.currentTimeMillis();
        transcurrido += Math.min(200, ahora - ultimoTic);
        ultimoTic = ahora;
        if (!abordaje.hayPasajeros() || !enCurso()) {
            reloj.stop();
            return;
        }
        int total = abordaje.total();
        int deberianLlegar = hastaAhora(total, transcurrido, DURACION_LLEGADAS);
        int llegados = total - abordaje.porLlegar();
        if (deberianLlegar > llegados) {
            abordaje.llegar(deberianLlegar - llegados);
        }
        int deberianSubir = hastaAhora(total, transcurrido - DURACION_LLEGADAS - PAUSA_ANTES_DE_SUBIR, DURACION_SUBIDA);
        while (abordaje.cantidadAbordados() < deberianSubir && abordaje.enEspera() > 0) {
            abordaje.abordar(1);
            dibujo.animarAbordajeRapido(abordaje.ultimoAbordado());
        }
        if (abordaje.porLlegar() > 0) {
            juego.decir("Llegan a la sala y cada uno entra a la cola de su grupo: " + (total - abordaje.porLlegar()) + " de " + total + ".");
        } else if (abordaje.enEspera() > 0) {
            juego.decir("Suben por prioridad (asistencia, lujo y económica): " + abordaje.cantidadAbordados() + " de " + total
                    + " a bordo.");
        } else {
            reloj.stop();
            if (historia.revisar()) {
                juego.celebrar("¡Todos a bordo! El avión ya salió a la pista: ahora vuelas tú.");
            }
            juego.refrescar();
        }
        lienzo.repaint();
    }

    /** Cuántos de {@code total} deberían ir, si se reparten parejos en {@code duracion} milisegundos. */
    private static int hastaAhora(int total, long transcurrido, int duracion) {
        return transcurrido <= 0 ? 0 : (int) Math.min(total, Math.ceil(total * transcurrido / (double) duracion));
    }
}
