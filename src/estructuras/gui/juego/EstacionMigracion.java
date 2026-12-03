package estructuras.gui.juego;

import estructuras.gui.Tema;
import estructuras.gui.paneles.LienzoMigracion;
import estructuras.modelo.Expediente;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import java.awt.Rectangle;
import javax.swing.Timer;

/**
 * El puesto de migración (cola y pilas): llega sola la muestra del vuelo, y de
 * a uno se revisa el pasaporte y la maleta, y se aprueba o se rechaza.
 */
final class EstacionMigracion extends Estacion {

    private static final int INTERVALO_PASOS = 100;   // cada cuánto se revisa si ya puede llegar el siguiente

    private final ModuloMigracion migracion;
    private final LienzoMigracion dibujo;
    private final Timer llegadas = new Timer(INTERVALO_PASOS, e -> llegaOtro());

    EstacionMigracion(PantallaJuego juego) {
        super(juego, Etapa.MIGRACION, new LienzoMigracion(juego.getSimulador().getMigracion()));
        migracion = simulador.getMigracion();
        dibujo = (LienzoMigracion) lienzo;

        titulo("La fila");
        dato(() -> {
            if (!enCurso()) {
                return "Ya atendiste a todos los de hoy.";
            }
            Jornada j = historia.getJornada();
            return "*Faltan " + historia.faltanEnMigracion() + " de " + j.tamanoMuestra() + "\nAciertos: " + migracion.getAciertos()
                    + " · errores: " + migracion.getErrores();
        });
        boton("Llamar siguiente", Tema.PUESTO_RUTAS, this::llamar);
        titulo("La maleta");
        boton("Sacar objeto", Tema.JUEGO_BARRA, () -> {
            dibujo.terminarVentanilla();
            juego.decir("Sacaste: " + migracion.sacarObjeto());
        });
        boton("Guardar objeto", Tema.JUEGO_BARRA, () -> {
            dibujo.terminarVentanilla();
            juego.decir("Guardaste en la maleta: " + migracion.guardarObjeto());
        });
        boton("Decomisar", Tema.PUESTO_PISTA, () -> {
            dibujo.terminarVentanilla();
            juego.decir("Decomisaste: " + migracion.decomisar());
        });
        titulo("La decisión");
        boton("Aprobar", Tema.PUESTO_HECHO, () -> decidir(true)).setFont(Tema.JUEGO_BOTON);
        boton("Rechazar", Tema.PELIGRO, () -> decidir(false)).setFont(Tema.JUEGO_BOTON);
        dato(() -> "Lo que decidas aquí se extiende a todo el vuelo: si apruebas a 9 de 10, viaja el 90 %.");
        ponerMostrador();
    }

    @Override
    String textoSeguir() {
        return null; // se sigue solo, al decidir sobre el último
    }

    @Override
    boolean listo() {
        return false;
    }

    @Override
    void seguir() {
    }

    @Override
    void reiniciar() {
        llegadas.stop();
        dibujo.terminarFila();
        dibujo.terminarVentanilla();
    }

    @Override
    void empezar() {
        Jornada j = historia.getJornada();
        juego.decir("Llegan " + j.tamanoMuestra() + " pasajeros, el " + j.getPorcentaje() + " % de los que compraron. Llama al"
                + " primero y revisa sus papeles.");
        llegadas.start();
    }

    @Override
    void volver() {
        if (enCurso() && historia.porLlegarAMigracion() > 0) {
            llegadas.start();
        }
    }

    @Override
    void pausar(boolean pausa) {
        if (pausa) {
            llegadas.stop();
        } else {
            volver();
        }
    }

    @Override
    boolean hecho(String nombre) {
        return !enCurso() || (nombre.equals("boton Llamar siguiente") && migracion.getEnVentanilla() != null)
                || (nombre.equals("boton Sacar objeto") && (migracion.getEnVentanilla() != null
                        && (!migracion.getEnVentanilla().tieneMaleta() || migracion.objetosEnMesa() > 0)))
                || (nombre.equals("mostrador") && migracion.cantidadDecisiones() > 0);
    }

    @Override
    Rectangle lugar(String nombre) {
        return nombre.equals("mesa") ? super.lugar("lienzo") : super.lugar(nombre);
    }

    /** El temporizador: hace llegar al siguiente de la muestra cuando el anterior ya entró a la fila. */
    private void llegaOtro() {
        if (!enCurso() || historia.porLlegarAMigracion() == 0) {
            llegadas.stop();
            return;
        }
        if (!dibujo.hayLlegadaEnCurso()) {
            dibujo.animarLlegada(historia.llegaAMigracion());
            refrescar();
        }
    }

    private void llamar() {
        // Si todavía no llega nadie más, se espera al siguiente
        if (migracion.personasEnFila() == 0 && historia.porLlegarAMigracion() > 0) {
            historia.llegaAMigracion();
        }
        dibujo.terminarFila();
        Expediente e = migracion.llamarSiguiente();
        dibujo.animarLlamada(e);
        juego.decir("En ventanilla: " + e.getPasajero().getNombre() + (e.tieneMaleta() ? ", con maleta." : ", sin maleta."));
    }

    private void decidir(boolean aprobar) {
        dibujo.terminarVentanilla();
        ResultadoDecision r = migracion.decidir(aprobar);
        dibujo.animarDecision(r.expediente(), r.aprobado(), r.reclamo());
        String texto = (r.acierto() ? "Acierto. " : "Error. ") + (r.aprobado() ? "Aprobaste a " : "Rechazaste a ")
                + r.expediente().getPasajero().getNombre() + ": " + r.explicacion() + ".";
        if (historia.revisar()) {
            Jornada j = historia.getJornada();
            texto += " Terminó la migración: aprobaste a " + j.totalAprobados() + " de " + j.tamanoMuestra() + ".";
            if (r.acierto()) {
                juego.celebrar(texto);
            } else {
                juego.error(texto);
            }
        } else if (r.acierto()) {
            juego.decir(texto);
        } else {
            juego.error(texto);
        }
    }
}
