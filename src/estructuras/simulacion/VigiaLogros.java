package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Grupo;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Historia.Final;
import java.time.LocalTime;

/**
 * Está pendiente de los logros de una partida (ver Logro): revisa la historia
 * cada vez que cambia de etapa y cuenta lo que la pantalla le avisa (los
 * métodos en pasado: sacoOGuardo, pauso...).
 */
public final class VigiaLogros {

    private static final int ROTACIONES = 12;
    private static final int MOVIMIENTOS = 20;
    private static final int DECOMISOS = 8;
    private static final int PAUSAS = 7;
    private static final int SIN_ALERTA = 8;
    private static final int TABLAS = 4;
    private static final int MINUTOS_EN_PISTA = 90;
    private static final long UNICORNIO = 1_000_000_000L;

    private final Simulador simulador;
    private final Historia historia;
    private final Progreso progreso;
    private Etapa anterior;
    private int ciclo;

    // Lo que se cuenta en el ciclo
    private int rotaciones;
    private int movimientos;   // meter y sacar en la maleta del que está en la ventanilla
    private int pausas;
    private int decomisos;
    private boolean queso;
    private boolean vino;

    /**
     * Empieza a vigilar una partida.
     *
     * @param simulador la simulación de la partida
     * @param progreso  donde se anotan los logros
     */
    VigiaLogros(Simulador simulador, Progreso progreso) {
        this.simulador = simulador;
        this.historia = simulador.getHistoria();
        this.progreso = progreso;
        historia.alCambiar(this::revisar);
    }

    private void si(boolean condicion, Logro l) {
        if (condicion) {
            progreso.lograr(l);
        }
    }

    // --- Cada vez que la historia cambia de etapa ---

    private void revisar() {
        Etapa etapa = historia.getEtapa();
        if (etapa == null) {
            return;
        }
        if (historia.getNumero() != ciclo || etapa == Etapa.INDICE && anterior != Etapa.INDICE) {
            empezoCiclo();
        }
        if (etapa == Etapa.INDICE) {
            // En el primer ciclo basta una rotación: llamar al técnico sin haber hecho ninguna...
            si(historia.getNumero() == 1 && historia.isTecnicoLlamado() && rotaciones == 0, Logro.COPIAR_Y_PEGAR);
        }
        if (etapa != anterior) {
            anterior = etapa;
            switch (etapa) {
                case MIGRACION -> alVender(historia.getJornada());
                case VUELO -> alDespegar(historia.getJornada());
                case BALANCE -> alTerminarCiclo(historia.getJornada());
                case FINAL -> alTerminar();
                default -> { }
            }
        }
    }

    private void empezoCiclo() {
        ciclo = historia.getNumero();
        rotaciones = 0;
        movimientos = 0;
        pausas = 0;
        decomisos = 0;
        queso = false;
        vino = false;
        int hora = LocalTime.now().getHour();
        si(hora < 5, Logro.ENTREGA);
    }

    /** Se vendieron los tiquetes: la ruta y los precios. */
    private void alVender(Jornada j) {
        Ruta ruta = j.getRuta();
        Ruta sinCierres = simulador.getRutas().rutaSinCierres(ruta.destino());
        si(ruta.escalas() >= 3, Logro.TRASBORDO);
        si(sinCierres != null && ruta.horasTotales() - sinCierres.horasTotales() >= 3, Logro.PARO);
        boolean regalado = true;
        for (Grupo g : Grupo.values()) {
            if (j.asientos(g) > 0) {
                double veces = j.precio(g) / (double) Math.max(1, Economia.precioReferencia(j.getDestino(), g, j.getAvion()));
                si(veces >= 2.5, Logro.REVENTA); // a ese precio ya no compra nadie: basta con ponerlo
                regalado &= veces <= 0.5;
            }
        }
        si(regalado, Logro.LOW_COST);
    }

    /** El avión salió a la pista: los que van y lo que se esperó. */
    private void alDespegar(Jornada j) {
        si(j.ocupacion() <= 15, Logro.MATRIZ_DISPERSA);
        si(j.ocupacion() >= 100, Logro.ARREGLO_LLENO);
        si(j.getDespegue() != null && j.getDespegue().retraso() >= MINUTOS_EN_PISTA, Logro.PORTAL_NORTE);
        si(j.getErrores() == 0 && j.getAciertos() >= 5, Logro.SIN_CURVA);
        Encargos e = historia.getEncargos();
        if (e != null) {
            si(e.isSoborno(), Logro.TINTO);
            si(e.isDeclaro(), Logro.RUT);
        }
    }

    private void alTerminarCiclo(Jornada j) {
        boolean emergencia = j.getLlegada() == Jornada.Llegada.EMERGENCIA;
        si(emergencia, Logro.KERNEL_PANIC);
        si(j.getManiobrasSinAlerta() >= SIN_ALERTA, Logro.MACHUCAR);
        si(j.getMejorReaccion() > 0 && j.getMejorReaccion() <= 0.25, Logro.LATENCIA);
        if (j.getLlegada() == Jornada.Llegada.CON_RESERVA) {
            int sobra = j.getLitrosAlLlegar() - j.getLitrosReserva();
            si(sobra >= 0 && sobra < 100 && j.getIntervenciones() == 0, Logro.COTA_AJUSTADA);
            si(j.getRuta().esDirecta() && j.getLitrosAlLlegar() * 2 > j.getLitros(), Logro.POR_SI_ACASO);
        }
        if (historia.getNumero() == Historia.JORNADAS) {
            si(j.getIntervenciones() >= TABLAS, Logro.LE_DIERON_TABLA);
            si(!emergencia && j.getIntervenciones() == 0 && j.getObstaculos() >= 5, Logro.CINCO_CERO);
        }
        si(historia.caja() < 0, Logro.QUIEBRA);
        si(historia.caja() >= UNICORNIO, Logro.UNICORNIO);
        si(historia.salioDelRojo(), Logro.ROTACION_DOBLE);
    }

    private void alTerminar() {
        Arreglo<ResumenCiclo> r = historia.getResumenes();
        boolean sinTecnico = true;
        boolean todosIguales = true;
        boolean todosDistintos = true;
        for (int a = 0; a < r.longitud(); a++) {
            sinTecnico &= r.obtener(a).negativos(Etapa.INDICE) == 0;
            todosIguales &= r.obtener(a).getDestino().equals(r.obtener(0).getDestino());
            for (int b = 0; b < a; b++) {
                todosDistintos &= !r.obtener(a).getDestino().equals(r.obtener(b).getDestino());
            }
        }
        si(sinTecnico, Logro.ADELSON);
        si(todosIguales, Logro.LISTA_CIRCULAR);
        si(todosDistintos, Logro.HASHSET);
        Encargos e = historia.getEncargos();
        if (e != null && !e.getTodos().esVacio()) {
            si(historia.favores() == e.getTodos().longitud(), Logro.LAVADORA);
            si(historia.favores() == 0, Logro.CONTRALORIA);
        }
        int aciertos = historia.decisiones() == 0 ? 0 : Math.round(100f * historia.aciertos() / historia.decisiones());
        si(aciertos >= 60 && aciertos <= 62, Logro.PAPA);
        si(historia.getFinal() == Final.ASCENSO, Logro.MATRICULA);
        si(historia.getFinal() == Final.SIGUES, Logro.PROMEDIO);
        si(historia.getFinal() == Final.DESPIDO, Logro.BLOQUEADO);
        si(historia.getFinal() == Final.SOCIO, Logro.TESTAFERRO);
        si(historia.getFinal() == Final.DIAN, Logro.CASA_POR_CARCEL);
        si(historia.getFinal() == Final.GERENCIA, Logro.CEO);
        si(historia.getFinal() == Final.QUIEBRA, Logro.LEY_1116);
    }

    // --- Lo que avisa la pantalla ---

    /** Se rotó a mano en el índice. */
    public void roto() {
        rotaciones++;
        si(rotaciones >= ROTACIONES, Logro.WHILE_TRUE);
    }

    /** Pasó alguien a la ventanilla. */
    public void llamo() {
        movimientos = 0;
    }

    /** Se sacó algo de la maleta o se guardó en ella. */
    public void sacoOGuardo() {
        movimientos++;
        si(movimientos >= MOVIMIENTOS, Logro.STACK_OVERFLOW);
        ModuloMigracion m = simulador.getMigracion();
        si(m.getFrase() != null && m.getFrase().toLowerCase().contains("gato") && m.objetosEnMaleta() == 0, Logro.SCHRODINGER);
    }

    /** Se trató de usar la maleta o el sello sin nadie en la ventanilla. */
    public void usoLaVentanillaVacia() {
        progreso.lograr(Logro.NULL_POINTER);
    }

    /**
     * Se decomisó algo.
     *
     * @param objeto lo que se decomisó
     */
    public void decomiso(ObjetoMaleta objeto) {
        decomisos++;
        si(decomisos >= DECOMISOS, Logro.GARBAGE_COLLECTOR);
        queso |= objeto.getNombre().toLowerCase().contains("queso");
        vino |= objeto.getNombre().toLowerCase().contains("vino");
        si(queso && vino, Logro.TABLA_DE_QUESOS);
    }

    /**
     * Se decidió sobre un pasajero de la muestra.
     *
     * @param r cómo fue
     */
    public void decidio(ModuloMigracion.ResultadoDecision r) {
        si(r.aprobado() && !r.debiaPasar(), Logro.COLADO);
    }

    /** Se dejó el vuelo al copiloto. */
    public void dejoElVuelo() {
        progreso.lograr(Logro.TRABAJO_EN_GRUPO);
    }

    /** Se puso el juego en pausa. */
    public void pauso() {
        pausas++;
        si(pausas >= PAUSAS, Logro.THREAD_SLEEP);
    }

    /** Se saltó el tutorial. */
    public void saltoElTutorial() {
        progreso.lograr(Logro.SIN_PRERREQUISITO);
    }
}
