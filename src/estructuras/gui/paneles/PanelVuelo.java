package estructuras.gui.paneles;

import estructuras.datos.ColaCircular;
import estructuras.gui.Dinero;
import estructuras.modelo.Destino;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloVuelo;
import estructuras.simulacion.ModuloVuelo.Estado;
import estructuras.simulacion.ModuloVuelo.Maniobra;
import estructuras.simulacion.ModuloVuelo.Obstaculo;
import estructuras.simulacion.ModuloVuelo.Resultado;
import estructuras.simulacion.ModuloVuelo.Suceso;
import estructuras.simulacion.Simulador;
import java.util.Random;

/**
 * Panel del vuelo (cola circular): el minijuego. El radar guarda los
 * obstáculos que vienen en una cola circular; cuando el del frente entra en
 * la distancia de reacción, hay que esquivarlo con la maniobra contraria a su
 * lado (con las flechas del teclado, con A, W y D, o con los botones). Si no,
 * lo esquiva el copiloto, y su maniobra gasta combustible.
 *
 * En el modo historia, el vuelo empieza solo al terminar el abordaje, con el
 * avión, el destino y el combustible de la jornada; cada jornada hay menos
 * tiempo para reaccionar y más obstáculos. «Dejar al copiloto» termina el
 * vuelo de una vez (él esquiva todo lo que falta). En el modo libre se elige
 * la dificultad y se despega cuando se quiera.
 */
public class PanelVuelo extends PanelModulo {

    /** El vuelo al que llaman los botones y las teclas. */
    private final ModuloVuelo vuelo;
    /** El modo historia: el vuelo es la etapa que sigue al abordaje. */
    private final Historia historia;
    /** El lienzo, que hace pasar el tiempo del vuelo mientras se ve. */
    private final LienzoVuelo dibujo;
    /** De dónde salen los obstáculos en el modo libre. */
    private final Random azar = new Random();
    /** La dificultad del modo libre: como la jornada, de 1 a 3. */
    private int nivelLibre = 1;
    /** El último suceso que ya se contó abajo, para no repetirlo. */
    private Suceso contado;

    /**
     * Crea la pantalla del vuelo con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen el vuelo, el avión, el destino y la historia)
     */
    public PanelVuelo(Simulador simulador) {
        super(simulador, "Vuelo",
                "Cola circular: el radar guarda los obstáculos que vienen en un arreglo fijo que da la vuelta. Esquívalos a tiempo.",
                new LienzoVuelo(simulador.getModuloVuelo()));

        vuelo = simulador.getModuloVuelo();
        historia = simulador.getHistoria();
        dibujo = (LienzoVuelo) lienzo;

        agregarBotonHistoria("Dejar al copiloto", () -> {
            if (historia.getEtapa() != Historia.Etapa.VUELO) {
                throw new IllegalStateException("Ahora no: " + minuscula(historia.pendiente()));
            }
            vuelo.dejarAlCopiloto();
            historia.revisar();
            mostrarMensaje("El copiloto voló el resto: esquivó " + vuelo.getIntervenciones() + " obstáculos y sus maniobras"
                    + " gastaron " + Dinero.litros(vuelo.getLitrosDeManiobras()) + ". Pulsa «Ver el balance».");
        });
        agregarBotonHistoria("Ver el balance →", () -> {
            if (historia.getEtapa().ordinal() < Historia.Etapa.VUELO.ordinal()) {
                throw new IllegalStateException("Ahora no: " + minuscula(historia.pendiente()));
            }
            if (historia.getEtapa() == Historia.Etapa.VUELO) {
                throw new IllegalStateException("Primero termina el vuelo (o pulsa «Dejar al copiloto»)");
            }
            irA("Historia");
        });

        agregarTitulo("Maniobras");
        agregarDato(() -> "<html>Cuando se enciendan las flechas, esquiva hacia el lado contrario: si viene por la izquierda,"
                + " gira a la derecha; si viene de frente, sube. Maniobrar sin alerta se multa.</html>");
        agregarBoton("← Girar a la izquierda", () -> maniobrar(Maniobra.IZQUIERDA));
        agregarBoton("↑ Subir", () -> maniobrar(Maniobra.SUBIR));
        agregarBoton("Girar a la derecha →", () -> maniobrar(Maniobra.DERECHA));
        agregarDato(() -> "<html>También con las flechas del teclado, con A, W y D, o con un clic en las flechas de la"
                + " ventana.</html>");

        agregarTitulo("El vuelo");
        agregarDato(() -> {
            if (vuelo.getEstado() == Estado.EN_TIERRA) {
                return "<html>El avión está en tierra.</html>";
            }
            return "<html>Dificultad: jornada <b>" + vuelo.getNivel() + "</b> (" + Dinero.decimal(vuelo.ventana())
                    + " s para reaccionar)<br>Esquivados: <b>" + vuelo.getEsquivados() + "</b> de " + vuelo.getResueltos()
                    + "<br>Copiloto: <b>" + vuelo.getIntervenciones() + "</b> × " + Dinero.litros(vuelo.getLitrosPorManiobra())
                    + "<br>Multas: <b>" + vuelo.getManiobrasSinAlerta() + "</b> × " + Dinero.corto(vuelo.getMultaSinAlerta())
                    + (vuelo.getEsquivados() > 0 ? "<br>Mejor reacción: " + Dinero.decimal(vuelo.getMejorReaccion()) + " s" : "")
                    + "</html>";
        });
        agregarDato(() -> {
            ColaCircular<Obstaculo> radar = vuelo.getRadar();
            return "<html>Radar: " + radar.longitud() + " de " + radar.capacidad() + " casillas. Frente en la "
                    + radar.casillaFrente() + ", final en la " + radar.casillaFinal() + ".</html>";
        });

        soloEnModoLibre(() -> {
            agregarTitulo("Vuelo libre");
            agregarContador("Dificultad (jornada)", () -> nivelLibre, v -> {
                nivelLibre = Math.max(1, Math.min(ModuloVuelo.NIVELES, v));
                return nivelLibre;
            });
            agregarBoton("Despegar", this::despegarLibre);
            agregarBoton("Volver a tierra", () -> {
                vuelo.cancelar();
                mostrarMensaje("El avión volvió a tierra.");
            });
        });

        dibujo.alManiobrar(m -> ejecutar(() -> maniobrar(m)));
        dibujo.alAvanzar(this::alAvanzar);
        dibujo.setTextoEnTierra(() -> historia.isActiva()
                ? (historia.getEtapa().ordinal() < Historia.Etapa.VUELO.ordinal()
                        ? "El vuelo de hoy sale cuando termine el abordaje."
                        : "El vuelo de hoy ya llegó.")
                : "Elige la dificultad y pulsa «Despegar».");
        vuelo.alCambiar(() -> ejecutar(() -> { })); // se releen los datos de la columna
        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.VUELO && vuelo.getEstado() == Estado.VOLANDO && vuelo.getTiempo() == 0) {
                contado = null;
                mostrarMensaje("Despegaste rumbo a " + vuelo.getDestino() + ". Tienes " + Dinero.decimal(vuelo.ventana())
                        + " s para esquivar cada obstáculo; si no, lo hace el copiloto y gasta "
                        + Dinero.litros(vuelo.getLitrosPorManiobra()) + ". Maniobrar sin alerta cuesta "
                        + Dinero.corto(vuelo.getMultaSinAlerta()) + " de multa. El vuelo solo corre mientras ves esta sección.");
            }
        });
    }

    /** Después de cada cuadro: cuenta abajo lo que acaba de pasar y, si el vuelo de la historia llegó, pasa al balance. */
    private void alAvanzar() {
        Suceso s = vuelo.getUltimoSuceso();
        if (s != null && s != contado && s.resultado() == Resultado.TARDE) {
            contado = s;
            mostrarError("No reaccionaste a tiempo a " + s.obstaculo().getTipo() + " " + s.obstaculo().getCarril()
                    + ": esquivó el copiloto (" + Dinero.litros(vuelo.getLitrosPorManiobra()) + " de más).");
        }
        if (vuelo.isTerminado() && historia.isActiva() && historia.getEtapa() == Historia.Etapa.VUELO && historia.revisar()) {
            mostrarMensaje("Aterrizaste en " + vuelo.getDestino() + ": esquivaste " + vuelo.getEsquivados() + " de "
                    + vuelo.getResueltos() + ". Pulsa «Ver el balance».");
        }
    }

    private void maniobrar(Maniobra m) {
        dibujo.requestFocusInWindow(); // para que las flechas del teclado sigan llegando al lienzo
        if (vuelo.getEstado() != Estado.VOLANDO) {
            throw new IllegalStateException(vuelo.getEstado() == Estado.EN_TIERRA
                    ? "El avión está en tierra" : "El vuelo ya llegó");
        }
        int multadasAntes = vuelo.getManiobrasSinAlerta();
        Resultado r = vuelo.maniobrar(m);
        Suceso s = vuelo.getUltimoSuceso();
        contado = s;
        if (r == null) {
            if (vuelo.getManiobrasSinAlerta() > multadasAntes) {
                mostrarError("Maniobraste sin alerta: multa de " + Dinero.corto(vuelo.getMultaSinAlerta()) + " (van "
                        + vuelo.getManiobrasSinAlerta() + ", " + Dinero.corto(vuelo.getMultas())
                        + "). Espera a que se enciendan las flechas.");
            }
        } else if (r == Resultado.ESQUIVADO) {
            mostrarMensaje("¡Esquivado! Reaccionaste en " + Dinero.decimal(s.reaccion()) + " s. El obstáculo "
                    + s.obstaculo().getNumero() + " salió por el frente de la cola circular.");
        } else {
            mostrarError("Era " + Maniobra.para(s.obstaculo().getCarril()) + " (venía " + s.obstaculo().getCarril()
                    + "): corrigió el copiloto y gastó " + Dinero.litros(vuelo.getLitrosPorManiobra()) + ".");
        }
    }

    /** En el modo libre: despega con el destino del vuelo y el avión de Asientos (o un A320, si no se ha elegido). */
    private void despegarLibre() {
        if (historia.isActiva()) {
            throw new IllegalStateException("En el modo historia, el vuelo sale solo al terminar el abordaje");
        }
        ModuloAsientos asientos = simulador.getAsientos();
        Destino destino = simulador.getDestinos().getDestino();
        ModeloAvion modelo = asientos.hayModelo() ? asientos.getModelo() : ModuloAsientos.MODELOS[1];
        int capacidad = asientos.hayModelo() ? asientos.capacidad() : modelo.filas() * modelo.columnas();
        int pasajeros = asientos.hayModelo() ? asientos.vendidos(destino) : capacidad * 3 / 4;
        int justo = Economia.litrosNecesarios(modelo, destino, pasajeros, capacidad);
        int litros = asientos.hayModelo() && asientos.getLitros() > 0 ? asientos.getLitros() : justo;
        contado = null;
        vuelo.empezar(nivelLibre, destino, modelo, pasajeros, capacidad, litros, azar);
        dibujo.requestFocusInWindow();
        mostrarMensaje("Despegaste rumbo a " + destino.ciudad() + " en un " + modelo.nombre() + " con "
                + Dinero.litros(litros) + ". Tienes " + Dinero.decimal(vuelo.ventana()) + " s para esquivar cada obstáculo;"
                + " maniobrar sin alerta cuesta " + Dinero.corto(vuelo.getMultaSinAlerta()) + " de multa.");
    }

    private static String minuscula(String texto) {
        return texto.substring(0, 1).toLowerCase() + texto.substring(1);
    }
}
