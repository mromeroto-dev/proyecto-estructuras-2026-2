package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.gui.paneles.LienzoMigracion;
import estructuras.modelo.Especial;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.simulacion.Encargo;
import estructuras.simulacion.Encargos;
import estructuras.simulacion.Guion;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Interrogatorio;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import java.awt.Rectangle;
import javax.swing.Timer;

/**
 * El puesto de migración (cola y pilas): llega sola la muestra del vuelo, y de
 * a uno se revisa el pasaporte y la maleta, y se aprueba o se rechaza. Entre
 * ellos llegan los encargos de Atigrardo, que llama antes a pedirlos (y escribe al
 * aterrizar, para decir cómo le fue a su gente), y la DIAN,
 * a la que se le responde (ver Encargos).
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
            return "*Faltan " + historia.faltanEnMigracion() + " de " + (j.tamanoMuestra() + j.getEspeciales()) + "\nAciertos: "
                    + migracion.getAciertos() + " · errores: " + migracion.getErrores() + loDeAtigrardo();
        });
        boton("Llamar siguiente", Tema.PUESTO_RUTAS, this::llamar);
        titulo("La maleta");
        boton("Sacar objeto", Tema.JUEGO_BARRA, () -> {
            dibujo.terminarVentanilla();
            revisarVentanilla();
            juego.decir("Sacaste: " + migracion.sacarObjeto());
            juego.getVigia().sacoOGuardo();
        });
        boton("Guardar objeto", Tema.JUEGO_BARRA, () -> {
            dibujo.terminarVentanilla();
            revisarVentanilla();
            juego.decir("Guardaste en la maleta: " + migracion.guardarObjeto());
            juego.getVigia().sacoOGuardo();
        });
        boton("Decomisar", Tema.PUESTO_PISTA, () -> {
            dibujo.terminarVentanilla();
            revisarVentanilla();
            ObjetoMaleta objeto = migracion.decomisar();
            juego.decir("Decomisaste: " + objeto);
            juego.getVigia().decomiso(objeto);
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
        juego.getConversacion().cancelar();
    }

    @Override
    void empezar() {
        Jornada j = historia.getJornada();
        // Con el tope, la muestra puede ser menos que el porcentaje del ciclo: se dice cuántos son de verdad
        int porCada = Math.max(1, Math.round((float) j.totalVendidos() / Math.max(1, j.tamanoMuestra())));
        juego.decir("Llegan " + j.tamanoMuestra() + " de los " + j.totalVendidos() + " que compraron"
                + (porCada > 1 ? ": lo que decidas con cada uno vale por unos " + porCada + ". " : ". ")
                + (migracion.getConfiguracion().getProbTrampaFina(historia.getNumero()) == 0
                        ? "Llama al primero y revisa sus papeles."
                        : "Mira bien: hay apellidos con una letra cambiada y pasaportes recién vencidos."));
        llegadas.start();
        llamaAtigrardo(0, 0);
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
        juego.getVigia().llamo();
        if (e.getEspecial() == null) {
            juego.decir("En ventanilla: " + e.getPasajero().getNombre() + (e.tieneMaleta() ? ", con maleta." : ", sin maleta."));
        } else if (e.getEspecial().tipo() == Especial.Tipo.RECOMENDADO) {
            juego.decir("En ventanilla: " + e.getEspecial().nombre() + ", de parte de Atigrardo. Para que pague, tiene que pasar con"
                    + " todo. Tú decides.");
        } else {
            juego.error("Llegó la DIAN. Piensa bien lo que respondes.");
            preguntaLaDian(e);
        }
    }

    /** Sin nadie en la ventanilla no hay a quién revisar. */
    private void revisarVentanilla() {
        if (migracion.getEnVentanilla() == null) {
            juego.getVigia().usoLaVentanillaVacia();
        }
    }

    // --- Los encargos de Atigrardo y la DIAN ---

    /** Cómo van los encargos, para el mostrador ("" si no hay). */
    private String loDeAtigrardo() {
        Encargos encargos = historia.getEncargos();
        if (encargos == null || encargos.getTodos().esVacio()) {
            return "";
        }
        Arreglo<Encargo> hoy = encargos.deEsteCiclo();
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < hoy.longitud(); k++) {
            sb.append("\n*Encargo: ").append(hoy.obtener(k).getEspecial().nombre());
        }
        if (historia.sospecha() > 0 || encargos.getInterrogatorio() != null) {
            sb.append("\nSospecha de la DIAN: ").append(historia.sospecha()).append(" %");
        }
        return sb.toString();
    }

    private String[] comodines(long plata) {
        return juego.comodines(plata);
    }

    private static Arreglo<String> una(String respuesta) {
        Arreglo<String> opciones = new Arreglo<>();
        opciones.agregar(respuesta);
        return opciones;
    }

    /** Antes de empezar, Atigrardo llama a pedir sus favores: un renglón detrás de otro. */
    private void llamaAtigrardo(int encargo, int renglon) {
        Arreglo<Encargo> hoy = historia.getEncargos() == null ? new Arreglo<>() : historia.getEncargos().deEsteCiclo();
        if (encargo >= hoy.longitud()) {
            return;
        }
        Encargo e = hoy.obtener(encargo);
        if (renglon >= e.getPide().longitud()) {
            llamaAtigrardo(encargo + 1, 0);
            return;
        }
        boolean ultimo = renglon == e.getPide().longitud() - 1;
        juego.getConversacion().mostrar(juego.getGuion().linea(e.getPide().obtener(renglon), comodines(e.getPaga())), "Llamada",
                renglon == 0, una(ultimo ? "Ya veremos..." : "Ajá..."), k -> llamaAtigrardo(encargo, renglon + 1));
    }

    /** La DIAN pregunta (donde vaya la conversación) y se elige una respuesta. Al llegar a una hoja, se va. */
    private void preguntaLaDian(Expediente e) {
        Encargos encargos = historia.getEncargos();
        Interrogatorio visita = encargos.getInterrogatorio();
        Arreglo<Interrogatorio.Paso> pasos = encargos.opciones();
        Arreglo<String> opciones = new Arreglo<>();
        for (int k = 0; k < pasos.longitud(); k++) {
            opciones.agregar(juego.getGuion().linea("Narrador: " + pasos.obtener(k).getRespuesta(), comodines(0)).texto());
        }
        boolean hoja = opciones.esVacio();
        if (hoja) {
            opciones.agregar("Que le vaya bien");
        }
        String replica = juego.getGuion().linea("Narrador: " + visita.getActual().getReplica(), comodines(0)).texto();
        Guion.Linea dice = new Guion.Linea(Guion.Tipo.DICE, visita.getQuien().nombre(), visita.getQuien().dibujo(), "", replica);
        juego.getConversacion().mostrar(dice, "Sospecha: " + historia.sospecha() + " %", false, opciones, k -> {
            if (hoja) {
                migracion.despedirVisita();
                dibujo.animarDecision(e, true, null);
                juego.decir("La DIAN se fue. Sospecha: " + historia.sospecha() + " %.");
                terminoUno();
            } else {

                encargos.responder(pasos.obtener(k));
                preguntaLaDian(e);
            }
        });
        juego.refrescar();
    }

    /**
     * Se decidió sobre alguien de parte de Atigrardo: se dice qué paga y cómo va
     * la sospecha. Lo que él dice llega por mensaje al aterrizar (ver
     * PantallaJuego.mensajesDeAtigrardo), que es cuando se entera.
     */
    private void decidioRecomendado(ResultadoDecision r) {
        boolean termino = historia.revisar();
        Encargos.Reaccion reaccion = historia.getEncargos().getUltima();
        String plata = reaccion.plata() > 0 ? "Atigrardo te paga " + Dinero.corto(reaccion.plata()) + " al final del ciclo."
                : reaccion.plata() < 0 ? "Atigrardo te descuenta " + Dinero.corto(-reaccion.plata()) + "." : "Atigrardo no paga.";
        String texto = (r.aprobado() ? "Dejaste pasar a " : "Rechazaste a ") + r.expediente().getEspecial().nombre() + ". " + plata
                + " Sospecha de la DIAN: " + historia.sospecha() + " %.";
        if (reaccion.resultado() == Encargos.Resultado.PASO) {
            juego.decir(texto);
        } else {
            juego.error(texto);
        }
        if (termino) {
            juego.refrescar();
        }
    }

    /** Se fue alguien que no era de la muestra: puede ser el último. */
    private void terminoUno() {
        if (historia.revisar()) {
            Jornada j = historia.getJornada();
            juego.decir("Terminó la migración: aprobaste a " + j.totalAprobados() + " de " + j.tamanoMuestra() + ".");
        }
        refrescar();
        lienzo.repaint();
        juego.refrescar();
    }

    private void decidir(boolean aprobar) {
        dibujo.terminarVentanilla();
        revisarVentanilla();
        ResultadoDecision r = migracion.decidir(aprobar);
        dibujo.animarDecision(r.expediente(), r.aprobado(), r.reclamo());
        if (r.expediente().getEspecial() != null) {
            decidioRecomendado(r);
            return;
        }
        juego.getVigia().decidio(r);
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
