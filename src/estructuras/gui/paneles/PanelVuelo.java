package estructuras.gui.paneles;

import estructuras.datos.ColaCircular;
import estructuras.gui.Dinero;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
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
 * lo esquiva el copiloto, que cobra por cada intervención; y cada maniobra
 * sin alerta gasta combustible.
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
            if (vuelo.isEmergencia()) {
                mostrarError("El copiloto tomó el control, pero no alcanzó el combustible: aterrizaje de emergencia a "
                        + Dinero.numero(vuelo.getKmQueFaltaron()) + " km de " + vuelo.getProximaParada() + " ("
                        + Dinero.corto(vuelo.getCostoEmergencia()) + "). Pulsa «Ver el balance».");
            } else {
                mostrarMensaje("El copiloto voló el resto: esquivó " + vuelo.getIntervenciones() + " obstáculos y cobró "
                        + Dinero.corto(vuelo.getCobrado()) + ". Pulsa «Ver el balance».");
            }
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
                + " gira a la derecha; si viene de frente, sube. Maniobrar sin alerta gasta combustible.</html>");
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
                    + "<br>Copiloto: <b>" + vuelo.getIntervenciones() + "</b> × " + Dinero.corto(vuelo.getCobroPorIntervencion())
                    + "<br>Sin alerta: <b>" + vuelo.getManiobrasSinAlerta() + "</b> × " + Dinero.litros(vuelo.getLitrosPorManiobra())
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
                        + " s para esquivar cada obstáculo; si no, lo hace el copiloto y cobra "
                        + Dinero.corto(vuelo.getCobroPorIntervencion()) + ". Maniobrar sin alerta gasta "
                        + Dinero.litros(vuelo.getLitrosPorManiobra()) + ". El vuelo solo corre mientras ves esta sección.");
            }
        });
    }

    /** Después de cada cuadro: cuenta abajo lo que acaba de pasar y, si el vuelo terminó, cómo llegó. */
    private void alAvanzar() {
        Suceso s = vuelo.getUltimoSuceso();
        if (s != null && s != contado && s.resultado() == Resultado.TARDE) {
            contado = s;
            mostrarError("No reaccionaste a tiempo a " + s.obstaculo().getTipo() + " " + s.obstaculo().getCarril()
                    + ": esquivó el copiloto y cobró " + Dinero.corto(vuelo.getCobroPorIntervencion()) + ".");
        }
        if (vuelo.isTerminado()) {
            alTerminar();
        }
    }

    /**
     * El vuelo acaba de terminar (llegó, o se vació el tanque): en el modo
     * historia pasa al balance, y abajo se cuenta cómo llegó.
     */
    private void alTerminar() {
        boolean alBalance = historia.isActiva() && historia.getEtapa() == Historia.Etapa.VUELO && historia.revisar();
        String balance = alBalance ? " Pulsa «Ver el balance»." : "";
        if (vuelo.isEmergencia()) {
            mostrarError("¡Aterrizaje de emergencia! Se acabó el combustible a " + Dinero.numero(vuelo.getKmQueFaltaron())
                    + " km de " + vuelo.getProximaParada() + " y el copiloto bajó en otro aeropuerto ("
                    + Dinero.corto(vuelo.getCostoEmergencia()) + ")." + balance);
        } else if (alBalance) {
            mostrarMensaje("Aterrizaste en " + vuelo.getDestino() + ": esquivaste " + vuelo.getEsquivados() + " de "
                    + vuelo.getResueltos() + "." + balance);
        }
    }

    private void maniobrar(Maniobra m) {
        dibujo.requestFocusInWindow(); // para que las flechas del teclado sigan llegando al lienzo
        if (vuelo.getEstado() != Estado.VOLANDO) {
            throw new IllegalStateException(vuelo.getEstado() == Estado.EN_TIERRA
                    ? "El avión está en tierra" : "El vuelo ya llegó");
        }
        int sinAlertaAntes = vuelo.getManiobrasSinAlerta();
        Resultado r = vuelo.maniobrar(m);
        Suceso s = vuelo.getUltimoSuceso();
        contado = s;
        if (vuelo.isTerminado()) {
            alTerminar(); // esa maniobra sin alerta vació el tanque
        } else if (r == null) {
            if (vuelo.getManiobrasSinAlerta() > sinAlertaAntes) {
                mostrarError("Maniobraste sin alerta: " + Dinero.litros(vuelo.getLitrosPorManiobra()) + " de combustible (van "
                        + vuelo.getManiobrasSinAlerta() + ", " + Dinero.litros(vuelo.getLitrosDeManiobras())
                        + "). Espera a que se enciendan las flechas.");
            }
        } else if (r == Resultado.ESQUIVADO) {
            mostrarMensaje("¡Esquivado! Reaccionaste en " + Dinero.decimal(s.reaccion()) + " s. El obstáculo "
                    + s.obstaculo().getNumero() + " salió por el frente de la cola circular.");
        } else {
            mostrarError("Era " + Maniobra.para(s.obstaculo().getCarril()) + " (venía " + s.obstaculo().getCarril()
                    + "): corrigió el copiloto y cobró " + Dinero.corto(vuelo.getCobroPorIntervencion()) + ".");
        }
    }

    /**
     * En el modo libre: despega con la ruta del vuelo y el avión de Asientos.
     * Si no se ha elegido avión, va el primero al que le alcanza el tanque
     * para el tramo más largo; si no se ha cargado combustible, lo justo (y
     * nunca más de lo que le cabe al tanque).
     */
    private void despegarLibre() {
        if (historia.isActiva()) {
            throw new IllegalStateException("En el modo historia, el vuelo sale solo al terminar el abordaje");
        }
        ModuloAsientos asientos = simulador.getAsientos();
        Destino destino = simulador.getDestinos().getDestino();
        Ruta ruta = simulador.getRutas().getRuta();
        if (ruta == null) {
            throw new IllegalStateException(simulador.getRutas().sinCamino(destino) + ": elige otro destino en Rutas");
        }
        ModeloAvion modelo = asientos.hayModelo() ? asientos.getModelo() : null;
        if (modelo == null) {
            for (ModeloAvion m : ModuloAsientos.MODELOS) {
                if (Economia.litrosNecesarios(m, ruta, m.filas() * m.columnas() * 3 / 4, m.filas() * m.columnas()) <= m.tanque()) {
                    modelo = m;
                    break;
                }
            }
            if (modelo == null) {
                throw new IllegalStateException("Ningún avión llega a " + destino.ciudad() + " por esta ruta");
            }
        }
        int capacidad = asientos.hayModelo() ? asientos.capacidad() : modelo.filas() * modelo.columnas();
        int pasajeros = asientos.hayModelo() ? asientos.vendidos(destino) : capacidad * 3 / 4;
        int justo = Math.min(modelo.tanque(), Economia.litrosNecesarios(modelo, ruta, pasajeros, capacidad));
        int litros = asientos.hayModelo() && asientos.getLitros() > 0 ? asientos.getLitros() : justo;
        contado = null;
        vuelo.empezar(nivelLibre, ruta, modelo, pasajeros, capacidad, litros, azar);
        dibujo.requestFocusInWindow();
        mostrarMensaje("Despegaste rumbo a " + destino.ciudad() + (ruta.esDirecta() ? "" : " (" + ruta.codigos() + ")")
                + " en un " + modelo.nombre() + " con " + Dinero.litros(vuelo.getLitrosCargados()) + ". Tienes "
                + Dinero.decimal(vuelo.ventana()) + " s para esquivar cada obstáculo;"
                + " si no, el copiloto cobra " + Dinero.corto(vuelo.getCobroPorIntervencion())
                + ", y maniobrar sin alerta gasta " + Dinero.litros(vuelo.getLitrosPorManiobra()) + ".");
    }

    private static String minuscula(String texto) {
        return texto.substring(0, 1).toLowerCase() + texto.substring(1);
    }
}
