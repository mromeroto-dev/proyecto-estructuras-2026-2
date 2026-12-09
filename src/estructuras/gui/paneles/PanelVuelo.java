package estructuras.gui.paneles;

import estructuras.datos.ColaCircular;
import estructuras.gui.Dinero;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Habilidad;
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
 * Aquí se elige la dificultad (la de cada ciclo del juego) y se despega
 * cuando se quiera, con el avión de Asientos y la ruta de Rutas.
 */
public class PanelVuelo extends PanelModulo {

    /** El vuelo al que llaman los botones y las teclas. */
    private final ModuloVuelo vuelo;

    /** El lienzo, que hace pasar el tiempo del vuelo mientras se ve. */
    private final LienzoVuelo dibujo;
    /** De dónde salen los obstáculos. */
    private final Random azar = new Random();
    /** La dificultad: como el ciclo, de 1 a ModuloVuelo.NIVELES. */
    private int nivelLibre = 1;
    /** El último suceso que ya se contó abajo, para no repetirlo. */
    private Suceso contado;
    private boolean habilidadDicha; // si ya se dijo que se activó la habilidad del copiloto

    /**
     * Crea la pantalla del vuelo con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen el vuelo, el avión y el destino)
     */
    public PanelVuelo(Simulador simulador) {
        super(simulador, "Vuelo",
                "Cola circular: el radar guarda los obstáculos que vienen en un arreglo fijo que da la vuelta. Esquívalos a tiempo.",
                new LienzoVuelo(simulador.getModuloVuelo()));

        vuelo = simulador.getModuloVuelo();
        dibujo = (LienzoVuelo) lienzo;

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
            return "<html>Dificultad: ciclo <b>" + vuelo.getNivel() + "</b> (" + Dinero.decimal(vuelo.ventana())
                    + " s para reaccionar)<br>Esquivados: <b>" + vuelo.getEsquivados() + "</b> de " + vuelo.getResueltos()
                    + "<br>Copiloto: <b>" + vuelo.getIntervenciones() + "</b> × " + Dinero.corto(vuelo.getCobroPorIntervencion())
                    + "<br>Sin alerta: <b>" + vuelo.getManiobrasSinAlerta() + "</b> × " + Dinero.litros(vuelo.getLitrosPorManiobra())
                    + (vuelo.getEsquivados() > 0 ? "<br>Mejor reacción: " + Dinero.decimal(vuelo.getMejorReaccion()) + " s" : "")
                    + "<br>Habilidad: <b>" + vuelo.getCopiloto().poder() + "</b> (" + (vuelo.isHabilidadActiva()
                            ? "le quedan " + Math.round(Math.ceil(vuelo.getSegundosDeHabilidad())) + " s"
                            : vuelo.isHabilidadUsada() ? "ya la usó" : "todavía no") + ")"
                    + (vuelo.getLitrosAhorrados() > 0 ? "<br>Ahorrado: " + Dinero.litros(vuelo.getLitrosAhorrados()) : "")
                    + "</html>";
        });
        agregarDato(() -> {
            ColaCircular<Obstaculo> radar = vuelo.getRadar();
            return "<html>Radar: " + radar.longitud() + " de " + radar.capacidad() + " casillas. Frente en la "
                    + radar.casillaFrente() + ", final en la " + radar.casillaFinal() + ".</html>";
        });

        agregarTitulo("Vuelo libre");
        agregarContador("Dificultad", () -> nivelLibre, v -> {
            nivelLibre = Math.max(1, Math.min(ModuloVuelo.NIVELES, v));
            return nivelLibre;
        });
        agregarBoton("Despegar", this::despegar);
        agregarBoton("Volver a tierra", () -> {
            vuelo.cancelar();
            mostrarMensaje("El avión volvió a tierra.");
        });

        dibujo.alManiobrar(m -> ejecutar(() -> maniobrar(m)));
        dibujo.alAvanzar(this::alAvanzar);
        dibujo.setTextoEnTierra(() -> "Elige la dificultad y pulsa «Despegar».");
        vuelo.alCambiar(() -> ejecutar(() -> { })); // se releen los datos de la columna
    }

    /** Después de cada cuadro: cuenta abajo lo que acaba de pasar y, si el vuelo terminó, cómo llegó. */
    private void alAvanzar() {
        Suceso s = vuelo.getUltimoSuceso();
        if (s != null && s != contado && s.resultado() == Resultado.TARDE) {
            contado = s;
            mostrarError("No reaccionaste a tiempo a " + s.obstaculo().getTipo() + " " + s.obstaculo().getCarril()
                    + ": esquivó el copiloto " + cobro(s) + ".");
        }
        if (vuelo.isHabilidadActiva() && !habilidadDicha) {
            habilidadDicha = true;
            String radar = vuelo.getHabilidad() == Habilidad.DESPEJE ? " Del radar salieron " + vuelo.getDespejados()
                    + " obstáculos por el frente de la cola circular." : "";
            mostrarMensaje("Habilidad de " + vuelo.getCopiloto().nombre() + ": " + vuelo.getCopiloto().poder() + ". "
                    + vuelo.getCopiloto().queHace() + radar);
        }
        if (vuelo.isTerminado()) {
            alTerminar();
        }
    }

    /** Lo que cobró el copiloto por un obstáculo que no se esquivó (nada, si su habilidad lo dejó gratis). */
    private String cobro(Suceso s) {
        if (s.cobro() > 0) {
            return "y cobró " + Dinero.corto(s.cobro());
        }
        return vuelo.getHabilidad() == Habilidad.RECUPERACION ? "sin cobrar: el obstáculo " + s.obstaculo().getNumero()
                + " salió por el frente de la cola circular y volvió a entrar por el final («" + vuelo.getCopiloto().poder() + "»)"
                : "y no lo cobró («" + vuelo.getCopiloto().poder() + "»)";
    }

    /** El vuelo acaba de terminar (llegó, o se vació el tanque): abajo se cuenta cómo llegó. */
    private void alTerminar() {
        if (vuelo.isEmergencia()) {
            mostrarError("¡Aterrizaje de emergencia! Se acabó el combustible a " + Dinero.numero(vuelo.getKmQueFaltaron())
                    + " km de " + vuelo.getProximaParada() + " y el copiloto bajó en otro aeropuerto ("
                    + Dinero.corto(vuelo.getCostoEmergencia()) + ").");
        } else {
            mostrarMensaje("Aterrizaste en " + vuelo.getDestino() + ": esquivaste " + vuelo.getEsquivados() + " de "
                    + vuelo.getResueltos() + ".");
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
                    + "): corrigió el copiloto " + cobro(s) + ".");
        }
    }

    /**
     * Despega con la ruta del vuelo y el avión de Asientos.
     * Si no se ha elegido avión, va el primero al que le alcanza el tanque
     * para el tramo más largo; si no se ha cargado combustible, lo justo (y
     * nunca más de lo que le cabe al tanque).
     */
    private void despegar() {
        ModuloAsientos asientos = simulador.getAsientos();
        Destino destino = simulador.getDestinos().getDestino();
        Ruta ruta = simulador.getRutas().getRuta();
        if (ruta == null) {
            throw new IllegalStateException(simulador.getRutas().sinCamino(destino) + ": elige otro destino en Rutas");
        }
        ModeloAvion modelo = asientos.hayModelo() ? asientos.getModelo() : null;
        if (modelo == null) {
            for (ModeloAvion m : ModuloAsientos.MODELOS) {
                if (Economia.litrosNecesarios(m, ruta, m.filas() * m.columnas() * 3 / 4) <= m.tanque()) {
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
        int justo = Math.min(modelo.tanque(), Economia.litrosNecesarios(modelo, ruta, pasajeros));
        int litros = asientos.hayModelo() && asientos.getLitros() > 0 ? asientos.getLitros() : justo;
        contado = null;
        habilidadDicha = false;
        vuelo.empezar(nivelLibre, ruta, modelo, pasajeros, capacidad, litros, azar);
        dibujo.requestFocusInWindow();
        mostrarMensaje("Despegaste rumbo a " + destino.ciudad() + (ruta.esDirecta() ? "" : " (" + ruta.codigos() + ")")
                + " en un " + modelo.nombre() + " con " + Dinero.litros(vuelo.getLitrosCargados()) + ". Tienes "
                + Dinero.decimal(vuelo.ventana()) + " s para esquivar cada obstáculo;"
                + " si no, el copiloto cobra " + Dinero.corto(vuelo.getCobroPorIntervencion())
                + ", y maniobrar sin alerta gasta " + Dinero.litros(vuelo.getLitrosPorManiobra()) + ".");
    }
}
