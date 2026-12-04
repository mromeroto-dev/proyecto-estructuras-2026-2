package estructuras.gui.paneles;

import estructuras.simulacion.ConfiguracionPista;
import estructuras.simulacion.Economia;
import estructuras.simulacion.ModuloPista;
import estructuras.simulacion.ModuloPista.Despegue;
import estructuras.simulacion.ModuloPista.Lluvia;
import estructuras.simulacion.Simulador;
import java.util.Random;

/**
 * Panel de la pista (árbol de segmentos): se elige la hora de salida con un
 * clic en la gráfica o con − y +, y se ve a qué hora se sale de verdad: la
 * primera franja con cupo desde la pedida, que el árbol de máximos encuentra
 * sin revisar una por una. Arrastrando sobre la gráfica se consulta un rango
 * (cuántas operaciones hay y si queda algún cupo). También se agregan y
 * quitan vuelos, se hace llover y se despega.
 */
public class PanelPista extends PanelModulo {

    /** La pista a la que llaman los botones. */
    private final ModuloPista pista;

    /** El lienzo, para el rango marcado y el árbol que se dibuja. */
    private final LienzoPista dibujo;
    /** Para la lluvia del despegue y los días nuevos. */
    private final Random azar = new Random();

    /**
     * Crea la pantalla de la pista con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella sale la pista)
     */
    public PanelPista(Simulador simulador) {
        super(simulador, "Pista",
                "Árbol de segmentos: cuántos vuelos hay en cada media hora y dónde queda cupo para salir.",
                new LienzoPista(simulador.getPista(), true));

        pista = simulador.getPista();
        dibujo = (LienzoPista) lienzo;

        agregarTitulo("Hora de salida");
        agregarContador("Pides salir a las", pista::getPedida, f -> {
            pedir(Math.max(0, Math.min(ModuloPista.FRANJAS - 1, f)));
            return pista.getPedida();
        }, () -> 1, f -> ModuloPista.hora(f) + " · " + LienzoPista.porcentaje(pista.factorDemanda()));
        agregarDato(() -> {
            int salida = pista.franjaDeSalida();
            int retraso = pista.retrasoEsperado();
            String hora = salida >= ModuloPista.FRANJAS ? "al cierre" : "a las " + ModuloPista.hora(salida);
            return retraso == 0 ? "<html>Sales <b>" + hora + "</b>, a tiempo.</html>"
                    : "<html>Sales <b>" + hora + "</b>: esperas " + retraso + " min en tierra.</html>";
        });
        agregarDato(() -> "<html>Haz clic en la gráfica para pedir otra hora. La espera cuesta la mitad de volar ese"
                + " tiempo y, por cada hora completa, el " + Math.round(100 * Economia.COMPENSACION_POR_HORA)
                + " % de los tiquetes.</html>");
        agregarDato(() -> pista.getPronostico() == null ? "<html>Hoy no hay riesgo de lluvia.</html>"
                : "<html>Con el pronóstico, las otras aerolíneas cancelan: hay cupos y más gente quiere volar. Si llueve, "
                        + LienzoPista.siLlueve(pista) + ".</html>");
        agregarBoton("Primer cupo desde aquí", () -> {
            int salida = pista.franjaDeSalida();
            mostrarMensaje(salida >= ModuloPista.FRANJAS
                    ? "No queda cupo desde las " + ModuloPista.hora(pista.getPedida()) + " hasta el cierre."
                    : "El árbol bajó de la raíz a la hoja de las " + ModuloPista.hora(salida) + " (camino en verde):"
                            + " salta los rangos cuyo mayor cupo es 0, sin revisarlos uno por uno.");
        });

        agregarTitulo("Consultar un rango");
        agregarDato(() -> {
            int[] marca = dibujo.getMarca();
            if (marca == null) {
                return "<html>Arrastra sobre la gráfica para marcar un rango de horas: en azul salen los nodos del"
                        + " árbol que lo responden.</html>";
            }
            int cupo = pista.mayorCupoEntre(marca[0], marca[1]);
            return "<html>De " + ModuloPista.hora(marca[0]) + " a " + ModuloPista.hora(marca[1] + 1) + ": mayor cupo <b>"
                    + cupo + "</b>" + (cupo == 0 ? " (todo lleno)" : "") + ".<br>«Quitar la marca» vuelve a la vista de"
                    + " siempre: el camino hasta tu hora de salida.</html>";
        });
        agregarBoton("Quitar la marca", () -> {
            dibujo.quitarMarca();
            mostrarMensaje("Vista de siempre: en verde, el camino del árbol hasta la franja en que sales.");
        });

        agregarTitulo("Tráfico");
        agregarBoton("Agregar un vuelo", () -> {
            pista.agregarVuelo(pista.getPedida());
            mostrarMensaje("Un vuelo más a las " + ModuloPista.hora(pista.getPedida()) + ": cambió su hoja y los nodos"
                    + " de su camino hasta la raíz.");
        });
        agregarBoton("Quitar un vuelo", () -> {
            pista.quitarVuelo(pista.getPedida());
            mostrarMensaje("Un vuelo menos a las " + ModuloPista.hora(pista.getPedida()) + ".");
        });
        agregarBoton("Que llueva", this::llover);
        agregarBoton("Despegar", () -> {
            Despegue d = pista.despegar(azar);
            mostrarMensaje("El vuelo despegó a las " + (d.salida() >= ModuloPista.FRANJAS ? "22:00" : ModuloPista.hora(d.salida()))
                    + (d.retraso() == 0 ? ", a tiempo." : ", con " + d.retraso() + " min de retraso.")
                    + (d.llovio() ? " Llovió." : ""));
        });
        agregarBoton("Nuevo día", () -> {
            pista.nuevoDia(1 + azar.nextInt(ConfiguracionPista.JORNADAS), azar);
            dibujo.quitarMarca();
            mostrarMensaje("Un día nuevo en la pista (tráfico del ciclo " + pista.getJornada() + ").");
        });

        dibujo.alHacerClic(f -> ejecutar(() -> pedir(f)), (i, j) -> ejecutar(() -> consultar(i, j)));
        pista.alCambiar(() -> ejecutar(() -> { })); // se releen los datos
    }

    private void pedir(int franja) {
        pista.pedir(franja);
        int salida = pista.franjaDeSalida();
        mostrarMensaje("Pides las " + ModuloPista.hora(franja) + " (demanda " + LienzoPista.porcentaje(pista.factorDemanda())
                + "). "
                + (salida == franja ? "Esa franja tiene cupo."
                        : salida >= ModuloPista.FRANJAS ? "No queda cupo hasta el cierre."
                        : "Está llena: sales a las " + ModuloPista.hora(salida) + " (" + pista.retrasoEsperado() + " min)."));
    }

    private void consultar(int desde, int hasta) {
        int cupo = pista.mayorCupoEntre(desde, hasta);
        mostrarMensaje("De " + ModuloPista.hora(desde) + " a " + ModuloPista.hora(hasta + 1) + ": "
                + (cupo == 0 ? "todo lleno, ningún cupo libre" : "a lo más " + cupo + " cupos en una franja")
                + (pista.getCupos().nodosDeConsulta(desde, hasta).longitud() == 1 ? ". Lo respondió un solo nodo"
                        : ". Se juntaron " + pista.getCupos().nodosDeConsulta(desde, hasta).longitud() + " nodos")
                + " (en azul), no las "
                + (hasta - desde + 1) + " franjas.");
    }

    private void llover() {
        int[] marca = dibujo.getMarca();
        Lluvia pronostico = pista.getPronostico();
        if (marca == null && pronostico == null) {
            throw new IllegalStateException("Marca primero un rango de horas arrastrando sobre la gráfica");
        }
        int desde = marca != null ? marca[0] : pronostico.desde();
        int hasta = marca != null ? marca[1] : pronostico.hasta();
        pista.llover(desde, hasta);
        mostrarMensaje("Llueve de " + ModuloPista.hora(desde) + " a " + ModuloPista.hora(hasta + 1) + ": la pista aguanta "
                + ModuloPista.CAPACIDAD_CON_LLUVIA + " por franja. Se actualizaron " + (hasta - desde + 1) + " hojas.");
    }
}
