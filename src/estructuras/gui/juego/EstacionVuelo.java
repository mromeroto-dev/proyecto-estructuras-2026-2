package estructuras.gui.juego;

import estructuras.gui.Dinero;
import estructuras.gui.paneles.LienzoVuelo;
import estructuras.simulacion.Habilidad;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloVuelo;
import estructuras.simulacion.ModuloVuelo.Estado;
import estructuras.simulacion.ModuloVuelo.Maniobra;
import estructuras.simulacion.ModuloVuelo.Resultado;
import estructuras.simulacion.ModuloVuelo.Suceso;
import java.awt.Rectangle;

/**
 * El puesto del vuelo (cola circular): el minijuego de esquivar lo que detecta
 * el radar, con las flechas, con A, W y D o con los botones de la ventana. El
 * botón grande le deja el vuelo al copiloto, que cobra por cada intervención.
 */
final class EstacionVuelo extends Estacion {

    private final ModuloVuelo vuelo;
    private final LienzoVuelo dibujo;
    private Suceso contado;      // el último suceso que ya se dijo, para no repetirlo
    private boolean habilidadDicha; // si ya se dijo que se activó la habilidad del copiloto

    EstacionVuelo(PantallaJuego juego) {
        super(juego, Etapa.VUELO, new LienzoVuelo(juego.getSimulador().getModuloVuelo()));
        vuelo = simulador.getModuloVuelo();
        dibujo = (LienzoVuelo) lienzo;
        dibujo.alManiobrar(m -> {
            if (enCurso()) { // si ya aterrizó, las teclas no hacen nada
                actuar(() -> maniobrar(m));
            }
        });
        dibujo.alAvanzar(this::alAvanzar);
        dibujo.setTextoEnTierra(() -> "El vuelo sale cuando termine el abordaje.");
        dibujo.setPausado(true);
    }

    @Override
    String textoSeguir() {
        return "Dejar al copiloto";
    }

    @Override
    boolean listo() {
        return false;
    }

    /** Le deja el resto del vuelo al copiloto. */
    @Override
    void seguir() {
        if (vuelo.getResueltos() == 0) {
            juego.getVigia().dejoElVuelo(); // sin esquivar ni uno
        }
        vuelo.dejarAlCopiloto();
        alTerminar();
    }

    @Override
    void reiniciar() {
        contado = null;
        habilidadDicha = false;
        dibujo.setPausado(true);
    }

    @Override
    void empezar() {
        contado = null;
        habilidadDicha = false;
        dibujo.requestFocusInWindow();
        juego.decir("Rumbo a " + vuelo.getDestino() + ". Tienes " + Dinero.decimal(vuelo.ventana()) + " s para esquivar cada"
                + " obstáculo con las flechas; si no, lo hace " + vuelo.getCopiloto().nombre() + " y cobra "
                + Dinero.corto(vuelo.getCobroPorIntervencion()) + ". En algún momento usará su habilidad, «"
                + vuelo.getCopiloto().poder() + "».");
    }

    /** Lo que cobró el copiloto por un obstáculo que no se esquivó, para decirlo después de «esquivó» o «corrigió». */
    private String cobro(Suceso s) {
        String quien = vuelo.getCopiloto().nombre();
        if (s.cobro() > 0) {
            return quien + " y cobró " + Dinero.corto(s.cobro());
        }
        return vuelo.getHabilidad() == Habilidad.RECUPERACION ? quien + " sin cobrar: vuelve al final del radar"
                : quien + " y no lo cobró (" + vuelo.getCopiloto().poder() + ")";
    }

    @Override
    void volver() {
        dibujo.requestFocusInWindow();
    }

    @Override
    void pausar(boolean pausa) {
        dibujo.setPausado(pausa);
        if (!pausa) {
            dibujo.requestFocusInWindow();
        }
    }

    @Override
    Rectangle lugar(String nombre) {
        return switch (nombre) {
            case "flechas" -> delLienzo(dibujo.lugarDeLasFlechas());
            case "tablero" -> delLienzo(dibujo.lugarDelTablero());
            default -> super.lugar(nombre);
        };
    }

    /** Después de cada cuadro: dice lo que acaba de pasar y, si el vuelo terminó, cómo llegó. */
    private void alAvanzar() {
        Suceso s = vuelo.getUltimoSuceso();
        if (s != null && s != contado && s.resultado() == Resultado.TARDE) {
            contado = s;
            juego.error("No reaccionaste a tiempo a " + s.obstaculo().getTipo() + " " + s.obstaculo().getCarril()
                    + ": esquivó " + cobro(s) + ".");
            juego.refrescar();
        }
        if (!habilidadDicha && vuelo.isHabilidadActiva()) {
            habilidadDicha = true;
            juego.celebrar("¡" + vuelo.getCopiloto().poder() + "! " + vuelo.getCopiloto().queHace());
        }
        if (vuelo.isTerminado()) {
            alTerminar();
        }
    }

    private void maniobrar(Maniobra m) {
        dibujo.requestFocusInWindow(); // para que las flechas del teclado sigan llegando al lienzo
        if (vuelo.getEstado() != Estado.VOLANDO) {
            return;
        }
        int antes = vuelo.getManiobrasSinAlerta();
        Resultado r = vuelo.maniobrar(m);
        Suceso s = vuelo.getUltimoSuceso();
        contado = s;
        if (vuelo.isTerminado()) {
            alTerminar(); // esa maniobra sin alerta vació el tanque
        } else if (r == null) {
            if (vuelo.getManiobrasSinAlerta() > antes) {
                juego.error("Maniobraste sin alerta: se fueron " + Dinero.litros(vuelo.getLitrosPorManiobra())
                        + ". Espera a que se enciendan las flechas.");
            }
        } else if (r == Resultado.ESQUIVADO) {
            juego.decir("¡Esquivado! Reaccionaste en " + Dinero.decimal(s.reaccion()) + " s.");
        } else {
            juego.error("Era " + Maniobra.para(s.obstaculo().getCarril()) + " (venía " + s.obstaculo().getCarril()
                    + "): corrigió " + cobro(s) + ".");
        }
    }

    /** El vuelo terminó (llegó, o se vació el tanque): llegan los mensajes de Atigrardo y se pasa al balance. */
    private void alTerminar() {
        if (!enCurso() || !historia.revisar()) {
            return;
        }
        if (vuelo.isEmergencia()) {
            juego.error("¡Aterrizaje de emergencia a " + Dinero.numero(vuelo.getKmQueFaltaron()) + " km de "
                    + vuelo.getProximaParada() + "! Mira el balance.");
        } else {
            String texto = "Aterrizaste en " + vuelo.getDestino() + ": esquivaste " + vuelo.getEsquivados() + " de "
                    + vuelo.getResueltos() + ".";
            if (vuelo.getEsquivados() * 2 >= vuelo.getResueltos()) {
                juego.celebrar(texto);
            } else {
                juego.decir(texto);
            }
        }
        juego.mensajesDeAtigrardo(); // ya aterrizó: Atigrardo se entera de cómo le fue a su gente
        juego.refrescar();
    }
}
