package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Aviones;
import estructuras.gui.Dinero;
import estructuras.gui.Recursos;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.BordeSprite;
import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.Deslizador;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.Fondo;
import estructuras.gui.componentes.Selector;
import estructuras.modelo.Grupo;
import estructuras.simulacion.AjustesGuardados;
import estructuras.simulacion.ConfiguracionHistoria;
import estructuras.simulacion.ConfiguracionMigracion;
import estructuras.simulacion.ConfiguracionPista;
import estructuras.simulacion.ConfiguracionVentas;
import estructuras.simulacion.ConfiguracionVuelo;
import estructuras.simulacion.DialogosCopiloto;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Encargos;
import estructuras.simulacion.FrasesPasajero;
import estructuras.simulacion.Guion;
import estructuras.simulacion.Logro;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloPista;
import estructuras.simulacion.Noticiero;
import estructuras.simulacion.ObstaculosDelVuelo;
import estructuras.simulacion.ReglasMigracion;
import estructuras.simulacion.Secciones;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.HeadlessException;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.HierarchyEvent;
import java.io.IOException;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

/**
 * Pantalla de configuración, en dos tarjetas:
 *
 * - La dificultad de cada parte: migración, los ciclos del juego (la muestra,
 *   las rutas cerradas y el índice averiado), la venta de tiquetes, la pista y
 *   el vuelo. Lo que cambia de un ciclo a otro se ajusta con un selector de
 *   ciclo, y cada módulo dice desde cuándo aplican sus cambios. Las partidas
 *   del juego usan estos mismos ajustes: los toman al empezar o al retomarse
 *   (ver Partida). Los ajustes se guardan al cerrar el programa y se cargan al
 *   abrirlo (ver AjustesGuardados).
 * - Lo que se puede personalizar sin programar (los textos del copiloto y de
 *   los pasajeros, los objetos de las maletas, los obstáculos del vuelo, los sprites, la portada de
 *   Asientos, la letra y los colores), con dónde está cada archivo y cuántos
 *   hay ahora.
 *
 * Si hay espacio, las tarjetas van lado a lado; si no, una debajo de la otra.
 * Otro módulo puede agregar sus ajustes con agregarModulo / agregarGrupo /
 * agregarDeslizador.
 */
public class PanelConfiguracion extends Fondo {

    private static final int ANCHO_ETIQUETA = 240;
    private static final int ANCHO_DESLIZADOR = 220;
    private static final int ANCHO_VALOR = 104;
    /** El ancho de una fila de la tarjeta de ajustes, y el de sus textos largos. */
    private static final int ANCHO_FILA = ANCHO_ETIQUETA + ANCHO_DESLIZADOR + ANCHO_VALOR + 24;
    /** El ancho de los textos de la tarjeta de personalizar. */
    private static final int ANCHO_PERSONALIZAR = 316;
    private static final int ENTRE_TARJETAS = 16;
    /** Los deslizadores de plata se mueven de a tanto. */
    private static final int PASO_COBRO = 100_000;
    private static final int PASO_TECNICO = 500_000;

    /** Tarjeta blanca de los ajustes. */
    private final JPanel tarjeta = nuevaTarjeta();
    /** Tarjeta blanca de lo que se puede personalizar. */
    private final JPanel personalizar = nuevaTarjeta();
    /** Acciones que vuelven a leer cada valor de la configuración (tras un cambio o "restaurar"). */
    private final Arreglo<Runnable> refrescos = new Arreglo<>();
    /** Acciones que vuelven a revisar los archivos de recursos/ (al mostrar la pantalla). */
    private final Arreglo<Runnable> revisiones = new Arreglo<>();

    /** La simulación (de ella salen las líneas del copiloto, para contarlas). */
    private final Simulador simulador;
    /** La dificultad de migración en cada ciclo. */
    private final ConfiguracionMigracion migracion;
    /** La muestra, las rutas cerradas y el índice averiado de cada ciclo. */
    private final ConfiguracionHistoria historia;
    /** Los topes de filas de cada clase y qué tanto se venden los tiquetes. */
    private final ConfiguracionVentas ventas;
    /** El tráfico y la lluvia de cada ciclo, y el peso de la hora de salida. */
    private final ConfiguracionPista pista;
    /** La dificultad del vuelo en cada ciclo. */
    private final ConfiguracionVuelo vuelo;

    /** El ciclo que se está ajustando en migración. */
    private int jornadaMigracion = 1;
    /** El ciclo que se está ajustando en la historia. */
    private int cicloHistoria = 1;
    /** El ciclo que se está ajustando en la pista. */
    private int jornadaPista = 1;
    /** El ciclo que se está ajustando en el vuelo. */
    private int jornadaVuelo = 1;

    /**
     * Crea la pantalla de configuración.
     *
     * @param simulador la simulación cuyas configuraciones se editan
     */
    public PanelConfiguracion(Simulador simulador) {
        super(new BorderLayout(12, 12), "ui/fondo", Tema.FONDO);
        this.simulador = simulador;
        migracion = simulador.getMigracion().getConfiguracion();
        historia = simulador.getHistoria().getConfiguracion();
        ventas = simulador.getAsientos().getVentas();
        pista = simulador.getPista().getConfiguracion();
        vuelo = simulador.getModuloVuelo().getConfiguracion();

        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        construirMigracion();
        construirHistoria();
        construirVentas();
        construirPista();
        construirVuelo();
        agregarRestaurar();
        construirPersonalizar();
        refrescar();

        JScrollPane desplazamiento = new JScrollPane(new DosTarjetas(tarjeta, personalizar));
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setOpaque(false); // que se vea el fondo (ui/fondo) detrás de las tarjetas
        desplazamiento.getViewport().setOpaque(false);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);

        // Arriba: el encabezado y, a la derecha, la apariencia (siempre a la vista, quepan o no las dos tarjetas)
        JPanel arriba = new JPanel(new BorderLayout(16, 0));
        arriba.setOpaque(false);
        arriba.add(new Encabezado("Configuración",
                "Ajusta la dificultad de cada parte del juego y mira qué se puede personalizar sin programar."),
                BorderLayout.CENTER);
        arriba.add(selectorDeApariencia(), BorderLayout.EAST);
        add(arriba, BorderLayout.NORTH);
        add(desplazamiento, BorderLayout.CENTER);

        // Los archivos de recursos/ se vuelven a contar cada vez que se abre la pantalla
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                for (int i = 0; i < revisiones.longitud(); i++) {
                    revisiones.obtener(i).run();
                }
            }
        });
    }

    // --- Los módulos ---

    private void construirMigracion() {
        agregarModulo("Migración", "Aplica a los pasajeros que lleguen después (en el juego, desde el próximo ciclo o al "
                + "retomar la partida).");
        agregarSelector(v -> jornadaMigracion = v + 1, ciclos());

        agregarGrupo("Pasaporte", "Cada pasaporte trae como mucho un problema, así que entre los tres no pasan de 100 %.");
        agregarDeslizador("Pasaporte vencido", 0, 100, " %",
                () -> migracion.getProbVencido(jornadaMigracion), v -> migracion.cambiarProbVencido(jornadaMigracion, v));
        agregarDeslizador("Nombre distinto al del tiquete", 0, 100, " %", () -> migracion.getProbNombreDistinto(jornadaMigracion),
                v -> migracion.cambiarProbNombreDistinto(jornadaMigracion, v));
        agregarDeslizador("Sin visa cuando la necesita", 0, 100, " %",
                () -> migracion.getProbSinVisa(jornadaMigracion), v -> migracion.cambiarProbSinVisa(jornadaMigracion, v));

        agregarGrupo("Maleta", "Probabilidad de que el pasajero lleve maleta y de lo que pueda traer dentro.");
        agregarDeslizador("Lleva maleta", 0, 100, " %",
                () -> migracion.getProbMaleta(jornadaMigracion), v -> migracion.cambiarProbMaleta(jornadaMigracion, v));
        agregarDeslizador("Trae un objeto leve", 0, 100, " %",
                () -> migracion.getProbObjetoLeve(jornadaMigracion), v -> migracion.cambiarProbObjetoLeve(jornadaMigracion, v));
        agregarDeslizador("Trae un objeto grave", 0, 100, " %",
                () -> migracion.getProbObjetoGrave(jornadaMigracion), v -> migracion.cambiarProbObjetoGrave(jornadaMigracion, v));
        agregarDeslizador("Mínimo de objetos", 1, ConfiguracionMigracion.LIMITE_OBJETOS, "",
                () -> migracion.getMinObjetos(jornadaMigracion), v -> migracion.cambiarMinObjetos(jornadaMigracion, v));
        agregarDeslizador("Máximo de objetos", 1, ConfiguracionMigracion.LIMITE_OBJETOS, "",
                () -> migracion.getMaxObjetos(jornadaMigracion), v -> migracion.cambiarMaxObjetos(jornadaMigracion, v));

        agregarGrupo("Qué tan difícil es verlos", "Las trampas finas: el pasaporte venció hace unos días, el apellido cambia por "
                + "una letra, la visa falta por el país al que va el vuelo o el objeto grave va en el fondo. La multa se "
                + "paga por cada uno que pasó y no debía.");
        agregarDeslizador("Son trampas finas", 0, 100, " %", () -> migracion.getProbTrampaFina(jornadaMigracion),
                v -> migracion.cambiarProbTrampaFina(jornadaMigracion, v));
        agregarDeslizador("Multa (% del tiquete)", 0, ConfiguracionMigracion.MULTA_MAXIMA, " %",
                () -> migracion.getMulta(jornadaMigracion), v -> migracion.cambiarMulta(jornadaMigracion, v));
        agregarResumen(() -> "Con esto, en el ciclo " + jornadaMigracion + " habría que rechazar a unos "
                + Math.round(migracion.porcentajeRechazoEsperado(jornadaMigracion) * 15 / 100)
                + " de cada 15 pasajeros (menos en los vuelos nacionales, que no piden visa).");

        agregarGrupo("Reclamos", "En todos los ciclos.");
        agregarDeslizador("Reclama lo que quedó en la mesa", 0, 100, " %",
                migracion::getProbReclamo, migracion::cambiarProbReclamo);
    }

    private void construirHistoria() {
        agregarModulo("Los ciclos del juego", "Aplica desde el próximo ciclo que empiece (o al retomar una partida). El "
                + "ciclo 1 es el tutorial.");
        agregarSelector(v -> cicloHistoria = v + 1, ciclos());

        agregarGrupo("Muestra de migración", "Qué parte de los que compraron pasa por la ventanilla, y cuántos como mucho "
                + "(sin contar a los de Atigrardo ni a la DIAN). Lo que se decide con ella se extiende a todo el vuelo.");
        agregarDeslizador("Pasa por migración", 1, ConfiguracionHistoria.MUESTRA_MAXIMA, " %",
                () -> historia.getMuestra(cicloHistoria), v -> historia.cambiarMuestra(cicloHistoria, v));
        agregarDeslizador("Como mucho", ConfiguracionHistoria.TOPE_MINIMO, ConfiguracionHistoria.TOPE_MAXIMO, " pasajeros",
                () -> historia.getTope(cicloHistoria), v -> historia.cambiarTope(cicloHistoria, v));

        agregarGrupo("Rutas cerradas", "Cuántas rutas directas amanecen cerradas (por una tormenta, una huelga...): "
                + "obligan a volar por otro lado, con más escalas o más kilómetros. Nunca dejan a un destino sin camino.");
        agregarDeslizador("Amanecen cerradas", 0, ConfiguracionHistoria.RUTAS_CERRADAS_MAXIMO, v -> v + (v == 1 ? " ruta" : " rutas"),
                () -> historia.getRutasCerradas(cicloHistoria), v -> historia.cambiarRutasCerradas(cicloHistoria, v));

        agregarGrupo("Índice averiado", "Una rama del índice de destinos amanece en mal orden. Más destinos en la rama: más "
                + "rotaciones para arreglarla.");
        agregarDeslizador("Destinos en la rama, mínimo", ConfiguracionHistoria.RAMA_MINIMA, ConfiguracionHistoria.RAMA_MAXIMA,
                "", () -> historia.getRamaMinima(cicloHistoria), v -> historia.cambiarRamaMinima(cicloHistoria, v));
        agregarDeslizador("Destinos en la rama, máximo", ConfiguracionHistoria.RAMA_MINIMA, ConfiguracionHistoria.RAMA_MAXIMA,
                "", () -> historia.getRamaMaxima(cicloHistoria), v -> historia.cambiarRamaMaxima(cicloHistoria, v));
        agregarDeslizador("El técnico cobra por nivel", 0, ConfiguracionHistoria.TECNICO_MAXIMO / PASO_TECNICO,
                v -> Dinero.corto((long) v * PASO_TECNICO), () -> historia.getTecnico(cicloHistoria) / PASO_TECNICO,
                v -> historia.cambiarTecnico(cicloHistoria, v * PASO_TECNICO) / PASO_TECNICO);
    }

    /** Las opciones de los selectores de ciclo. */
    private static String[] ciclos() {
        String[] nombres = new String[ConfiguracionHistoria.JORNADAS];
        for (int j = 0; j < nombres.length; j++) {
            nombres[j] = "Ciclo " + (j + 1);
        }
        return nombres;
    }

    private void construirVentas() {
        agregarModulo("Asientos y venta de tiquetes", "Aplica enseguida: en Asientos se ve el cambio (en el juego, al retomar "
                + "la partida).");
        agregarGrupo("Filas por clase", "Hasta cuánto del avión puede ser de lujo y de asistencia. El resto es económica, que "
                + "no tiene tope. Si bajas un tope, las filas que sobren pasan a económica.");
        agregarDeslizador("De lujo, como mucho", 0, 100, " %", ventas::getTopeLujo, v -> conTopes(ventas.cambiarTopeLujo(v)));
        agregarDeslizador("De asistencia, como mucho", 0, 100, " %", ventas::getTopeAsistencia,
                v -> conTopes(ventas.cambiarTopeAsistencia(v)));
        agregarResumen(this::resumenDeTopes);
        agregarGrupo("Precio", "El precio de referencia es lo que la gente espera pagar por cada clase y destino.");
        agregarDeslizador("Se vende al precio de referencia", ConfiguracionVentas.A_REFERENCIA_MINIMA, 100, " %",
                ventas::getAlReferencia, ventas::cambiarAlReferencia);
        agregarDeslizador("Cada 50 % más caro, se vende", 0, ConfiguracionVentas.CAIDA_MAXIMA, v -> v + " % menos",
                ventas::getCaidaPorMitad, ventas::cambiarCaidaPorMitad);
        agregarGrupo("Hora de salida", "En las horas pico se vende más y al mediodía menos (hasta un 15 % con 100 %).");
        agregarDeslizador("Peso de la hora de salida", 0, ConfiguracionPista.EFECTO_HORA_MAXIMO, " %",
                pista::getEfectoHora, pista::cambiarEfectoHora);

        agregarResumen(() -> "Con esto, de cada zona se vende el " + venta(0.5) + " % a mitad de precio, el " + venta(1.0)
                + " % al de referencia y el " + venta(2.0) + " % al doble.");
    }

    /** Después de cambiar un tope: las filas que sobren en el avión de la consola pasan a económica. */
    private int conTopes(int quedo) {
        simulador.getAsientos().respetarTopes();
        return quedo;
    }

    /** Lo que les cabe de lujo y de asistencia al avión más chico y al más grande. */
    private String resumenDeTopes() {
        ModuloAsientos.ModeloAvion chico = ModuloAsientos.MODELOS[0];
        ModuloAsientos.ModeloAvion grande = ModuloAsientos.MODELOS[ModuloAsientos.MODELOS.length - 1];
        return "Con esto, el " + chico.nombre() + " (" + chico.filas() + " filas) lleva hasta "
                + ventas.filasMaximas(chico, Grupo.LUJO) + " de lujo y " + ventas.filasMaximas(chico, Grupo.ASISTENCIA)
                + " de asistencia; el " + grande.nombre() + " (" + grande.filas() + "), hasta "
                + ventas.filasMaximas(grande, Grupo.LUJO) + " y " + ventas.filasMaximas(grande, Grupo.ASISTENCIA) + ".";
    }

    /** Qué porcentaje de una zona se vende a un precio, en veces la referencia (sin la hora). */
    private int venta(double veces) {
        int referencia = 1_000_000;
        return (int) Math.round(100 * Economia.demanda((int) Math.round(veces * referencia), referencia,
                ventas.getAlReferencia(), ventas.getCaidaPorMitad()));
    }

    private void construirPista() {
        agregarModulo("Pista", "Aplica desde el próximo día de la pista: el próximo ciclo del juego o, en la consola, «Nuevo "
                + "día» en Pista.");
        agregarSelector(v -> jornadaPista = v + 1, ciclos());
        agregarDeslizador("Tráfico de las demás aerolíneas", 0, ConfiguracionPista.TRAFICO_MAXIMO, " %",
                () -> pista.getTrafico(jornadaPista), v -> pista.cambiarTrafico(jornadaPista, v));
        agregarDeslizador("...y en las horas pico, por", 0, ConfiguracionPista.TRAFICO_MAXIMO, " %",
                () -> pista.getTraficoPico(jornadaPista), v -> pista.cambiarTraficoPico(jornadaPista, v));
        agregarGrupo("Lluvia", "Con el pronóstico, las demás aerolíneas cancelan vuelos en esas horas (casi siempre pico): quedan "
                + "cupos y más gente te compra. Pero si llueve, la pista aguanta la mitad.");
        agregarDeslizador("Probabilidad de que llueva", 0, 100, " %",
                () -> pista.getLluvia(jornadaPista), v -> pista.cambiarLluvia(jornadaPista, v));
        agregarDeslizador("Puede empezar desde las", 0, ModuloPista.FRANJAS - 1, ModuloPista::hora,
                () -> pista.getLluviaDesde(jornadaPista), v -> pista.cambiarLluviaDesde(jornadaPista, v));
        agregarDeslizador("...hasta las", 0, ModuloPista.FRANJAS - 1, ModuloPista::hora,
                () -> pista.getLluviaHasta(jornadaPista), v -> pista.cambiarLluviaHasta(jornadaPista, v));
        agregarDeslizador("Dura", 1, ConfiguracionPista.LLUVIA_MAXIMA, PanelConfiguracion::duracion,
                () -> pista.getLluviaFranjas(jornadaPista), v -> pista.cambiarLluviaFranjas(jornadaPista, v));

        agregarResumen(() -> pista.getLluvia(jornadaPista) == 0 ? "En el ciclo " + jornadaPista + " no llueve."
                : "En el ciclo " + jornadaPista + " llueve con un " + pista.getLluvia(jornadaPista) + " % de probabilidad, "
                        + duracion(pista.getLluviaFranjas(jornadaPista)) + ", empezando entre las "
                        + ModuloPista.hora(pista.getLluviaDesde(jornadaPista)) + " y las "
                        + ModuloPista.hora(pista.getLluviaHasta(jornadaPista)) + " (en hora pico, si se puede).");
        agregarGrupo("La apuesta de la lluvia", "En todos los ciclos. Fuera de las horas pico, se vende la mitad de eso.");
        agregarDeslizador("Vuelos que se cancelan", 0, 100, " %", pista::getCancelan,
                pista::cambiarCancelan);
        agregarDeslizador("En hora pico se vende", 0, ConfiguracionPista.EFECTO_LLUVIA_MAXIMO, v -> v + " % más",
                pista::getEfectoLluvia, pista::cambiarEfectoLluvia);
    }

    /** Cuánto duran tantas franjas de media hora, por ejemplo "1 h 30". */
    private static String duracion(int franjas) {
        int minutos = franjas * ModuloPista.MINUTOS_FRANJA;
        return minutos < 60 ? minutos + " min" : minutos / 60 + " h" + (minutos % 60 == 0 ? "" : " " + minutos % 60);
    }

    private void construirVuelo() {
        agregarModulo("Vuelo", "Aplica desde el próximo despegue.");
        agregarSelector(v -> jornadaVuelo = v + 1, ciclos());
        IntFunction<String> segundos = v -> Dinero.decimal(v / 10.0) + " s";
        agregarGrupo("Obstáculos", "Entre un obstáculo y otro hay al menos el tiempo para reaccionar más 0,3 s, para "
                + "que nunca haya dos en reacción a la vez.");
        agregarDeslizador("Tiempo para reaccionar", ConfiguracionVuelo.VENTANA_MINIMA, ConfiguracionVuelo.VENTANA_MAXIMA,
                segundos, () -> vuelo.getVentana(jornadaVuelo), v -> vuelo.cambiarVentana(jornadaVuelo, v));
        agregarDeslizador("Entre obstáculos, como mínimo", 1, ConfiguracionVuelo.INTERVALO_MAXIMO, segundos,
                () -> vuelo.getIntervaloMinimo(jornadaVuelo), v -> vuelo.cambiarIntervaloMinimo(jornadaVuelo, v));
        agregarDeslizador("Entre obstáculos, como máximo", 1, ConfiguracionVuelo.INTERVALO_MAXIMO, segundos,
                () -> vuelo.getIntervaloMaximo(jornadaVuelo), v -> vuelo.cambiarIntervaloMaximo(jornadaVuelo, v));
        agregarDeslizador("Se ven venir desde", 1, ConfiguracionVuelo.A_LA_VISTA_MAXIMA, v -> segundos.apply(v) + " antes",
                () -> vuelo.getALaVista(jornadaVuelo), v -> vuelo.cambiarALaVista(jornadaVuelo, v));
        agregarDeslizador("El copiloto avisa", 0, 100, " %",
                () -> vuelo.getAviso(jornadaVuelo), v -> vuelo.cambiarAviso(jornadaVuelo, v));
        agregarGrupo("Lo que cuesta fallar", "Si no esquivas, el copiloto toma el control y cobra; maniobrar sin "
                + "alerta gasta combustible (se puede ir la reserva y, si se vacía el tanque, hay aterrizaje de emergencia).");
        agregarDeslizador("El copiloto cobra por intervención", 0, ConfiguracionVuelo.COBRO_MAXIMO / PASO_COBRO,
                v -> Dinero.pesos((long) v * PASO_COBRO), () -> vuelo.getCobroCopiloto(jornadaVuelo) / PASO_COBRO,
                v -> vuelo.cambiarCobroCopiloto(jornadaVuelo, v * PASO_COBRO) / PASO_COBRO);
        agregarDeslizador("Cada maniobra sin alerta gasta", 0, ConfiguracionVuelo.KM_MAXIMOS, v -> v + " km",
                () -> vuelo.getKmSinAlerta(jornadaVuelo), v -> vuelo.cambiarKmSinAlerta(jornadaVuelo, v));
        agregarResumen(() -> "Con esto, un vuelo corto (30 s) trae unos " + vuelo.obstaculosEsperados(jornadaVuelo, 30)
                + " obstáculos y uno largo (60 s), unos " + vuelo.obstaculosEsperados(jornadaVuelo, 60) + ".");
    }

    /** El botón que devuelve todos los módulos a sus valores por defecto. */
    private void agregarRestaurar() {
        tarjeta.add(Box.createVerticalStrut(18));
        BotonRedondeado restaurar = new BotonRedondeado("Restaurar valores por defecto");
        restaurar.setAlignmentX(Component.LEFT_ALIGNMENT);
        restaurar.setMaximumSize(restaurar.getPreferredSize());
        restaurar.addActionListener(e -> {
            migracion.restaurar();
            historia.restaurar();
            ventas.restaurar();
            simulador.getAsientos().respetarTopes();
            pista.restaurar();
            vuelo.restaurar();
            refrescar();
        });
        tarjeta.add(restaurar);
        agregarTexto(tarjeta, "Los ajustes se guardan al cerrar el programa, en <b>" + AjustesGuardados.ARCHIVO + "</b> (en la "
                + "carpeta del proyecto; cada quien tiene los suyos y ese archivo no se sube a GitHub). Si se borra, todo "
                + "vuelve a los valores por defecto.",
                Tema.TEXTO_SUAVE, ANCHO_FILA);
    }

    // --- Lo que se puede personalizar ---

    private void construirPersonalizar() {
        JLabel titulo = new JLabel("Personalizar sin programar");
        titulo.setFont(Tema.SUBTITULO);
        titulo.setForeground(Tema.TEXTO);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        personalizar.add(titulo);

        // La apariencia se elige arriba a la derecha (ver selectorDeApariencia); aquí se explica
        agregarTexto(personalizar, "<b>Apariencia</b> (arriba a la derecha). <b>Pixel art:</b> la interfaz con los "
                + "sprites de recursos/sprites/ (lo que no tenga sprite se dibuja igual). <b>Clásica:</b> la interfaz "
                + "dibujada de siempre, con bordes suaves; los retratos, el copiloto, los objetos y los obstáculos "
                + "conservan su arte. Se guarda al cerrar el programa.", Tema.TEXTO, ANCHO_PERSONALIZAR);
        personalizar.add(Box.createVerticalStrut(6));

        agregarTexto(personalizar, "Sin tocar el código se pueden cambiar: lo que dicen el copiloto y los pasajeros, "
                + "los objetos de las maletas, los obstáculos del vuelo, los retratos, la portada de Asientos, las letras, "
                + "los colores y el pixel art de toda la interfaz. Todo está en la carpeta <b>recursos</b> del proyecto, "
                + "que en este computador es:", Tema.TEXTO_SUAVE, ANCHO_PERSONALIZAR);
        agregarTexto(personalizar, "<b>" + Recursos.carpeta().getPath() + "</b>", Tema.TEXTO, ANCHO_PERSONALIZAR);
        agregarTexto(personalizar, "Abajo va cada cosa con su ruta dentro de esa carpeta, y los detalles están en "
                + "recursos/LEEME.md. Los textos se editan con el bloc de notas, en UTF-8, y los cambios se ven al volver "
                + "a abrir el programa.", Tema.TEXTO_SUAVE, ANCHO_PERSONALIZAR);

        DialogosCopiloto copiloto = simulador.getModuloVuelo().getDialogos();
        agregarRecurso("Los diálogos de la historia", "textos/historia.txt",
                "Una sección por escena ([intro], [ciclo 2], [final ascenso]...) y adentro un renglón por cosa que se dice: "
                        + "«Atigrardo (contento): texto». También cambia el fondo (@escena) y hace efectos (@efecto). Se vuelve "
                        + "a leer al entrar a una partida.",
                () -> new Secciones(Guion.ARCHIVO).isLeido() ? "leído" : "no está: solo queda una introducción corta",
                () -> new Secciones(Guion.ARCHIVO).isLeido());
        agregarRecurso("El noticiero", "textos/noticiero.txt",
                "Una sección por ciclo ([ciclo 2], o varias: [ciclo 2 otra]): a quiénes se les pide visa («visa = Ecuador, Perú», «visa "
                        + "para España = todos») y lo que dice la presentadora, como en historia.txt. Se vuelve a leer al entrar a "
                        + "una partida.",
                () -> new Secciones(Noticiero.ARCHIVO).isLeido() ? "leído" : "no está: solo se le pide visa a Ecuador",
                () -> new Secciones(Noticiero.ARCHIVO).isLeido());
        agregarRecurso("El tutorial y los créditos", "textos/tutorial.txt|textos/creditos.txt",
                "tutorial.txt: lo que explica el técnico en cada puesto del primer ciclo, «lugar: texto» por paso. creditos.txt: "
                        + "una sección por título; las que empiezan con un porcentaje arman la barra.",
                () -> (Recursos.existe("textos/tutorial.txt") ? "tutorial leído" : "sin tutorial") + " y "
                        + (Recursos.existe("textos/creditos.txt") ? "créditos leídos" : "sin créditos"),
                () -> Recursos.existe("textos/tutorial.txt") && Recursos.existe("textos/creditos.txt"));
        agregarRecurso("Los encargos de Atigrardo y la DIAN", "textos/encargos.txt|textos/dian.txt|sprites/especiales/",
                "encargos.txt: la gente que Atigrardo pide dejar pasar en migración, una sección por persona (en qué ciclo llega, qué "
                        + "lleva, cuánto paga y cuánto sube la sospecha). dian.txt: las visitas de la DIAN, como un árbol de "
                        + "preguntas y respuestas. La carpeta: el dibujo de cada uno, de 32 × 32. Se vuelven a leer al entrar a una "
                        + "partida.",
                () -> new Secciones(Encargos.ARCHIVO).isLeido() ? "leído: " + new Encargos().getTodos().longitud() + " encargos"
                        : "no está: nadie llega de parte de Atigrardo",
                () -> new Secciones(Encargos.ARCHIVO).isLeido());
        agregarRecurso("Los logros", "textos/logros.txt|sprites/logros/",
                "El título, la pista y lo que se hizo de cada uno. La carpeta: el dibujo de cada logro, con el nombre de su sección "
                        + "(stack_overflow.png, de 32 × 32); mientras falte, se ve una medalla.",
                () -> new Secciones(Logro.ARCHIVO).isLeido() ? "leído: " + Logro.values().length + " logros"
                        : "no está: quedan como vienen",
                () -> new Secciones(Logro.ARCHIVO).isLeido());
        agregarRecurso("Los aviones", "sprites/aviones/",
                "Uno por modelo: su nombre en minúsculas y con _ (airbus_a350_900.png, de 60 × 21, de perfil y mirando a la "
                        + "derecha), el mismo con _luces y el marco de los asientos con _fuselaje. Sale en todas las partes donde "
                        + "se ve un avión; sin él, se usa el de la portada de Asientos.",
                () -> cuantos("aviones/") + " de " + 3 * ModuloAsientos.MODELOS.length, () -> cuantos("aviones/") > 0);
        agregarRecurso("Los personajes y los escenarios", "sprites/personajes/|sprites/escenas/",
                "Personajes: millonario, tecnico, profesor, jugador, dian y presentadora, cada uno con _normal y sus gestos (millonario_contento.png...), de "
                        + "cuerpo entero y con los pies abajo. Pueden tener cualquier proporción (Atigrardo, bien alto): no se "
                        + "deforman, y en una escena todos se agrandan igual. Escenas: salon, pasillo, oficina, aeropuerto, noticiero y "
                        + "menu (320 × 180). Mientras falten, se dibujan solos.",
                () -> cuantos("personajes/") + " de " + enCatalogo("personajes/") + " y " + cuantos("escenas/") + " de "
                        + enCatalogo("escenas/"),
                () -> cuantos("personajes/") + cuantos("escenas/") > 0);
        agregarRecurso("Las rutas", "textos/rutas.txt",
                "[rutas]: qué ciudades tienen ruta directa («Bogotá - Madrid»). [motivos de cierre]: por qué amanecen "
                        + "cerradas en el juego.",
                () -> simulador.getRutas().isLeidoDelArchivo() ? "leído: " + simulador.getRutas().getGrafo().cantidadAristas()
                        + " rutas" : "no está: se usan las de respaldo",
                () -> simulador.getRutas().isLeidoDelArchivo());
        agregarRecurso("Los copilotos", "textos/copilotos.txt|textos/copilotos/|textos/copiloto.txt",
                "copilotos.txt: el de cada ciclo, «ciclo = nombre | dibujo». La carpeta: lo que dice cada uno (profesor.txt), con una "
                        + "sección por momento del vuelo ([saludo], [aviso], [sin alerta]...). copiloto.txt: lo que dicen si no tienen "
                        + "una línea propia. Comodines como {destino}, {cobro} o {litros}.",
                () -> copiloto.isLeidoDeArchivo() ? "leído: " + lineasDelCopiloto(copiloto) + " líneas"
                        : "no está: se usan las líneas de respaldo",
                copiloto::isLeidoDeArchivo);
        agregarRecurso("Lo que dicen los pasajeros", "textos/pasajeros.txt",
                "[al llegar]: lo que dicen en la ventanilla de migración. [reclamos]: si dejan algo en la mesa, "
                        + "con {objeto}.",
                () -> FrasesPasajero.isLeidoDeArchivo() ? "leído: " + FrasesPasajero.FRASES.length + " frases y "
                        + FrasesPasajero.RECLAMOS.length + " reclamos" : "no está: se usan las frases de respaldo",
                FrasesPasajero::isLeidoDeArchivo);
        agregarRecurso("Los objetos de las maletas", "textos/objetos.txt|sprites/objetos/",
                "El .txt: [permitidos], [leves] (se decomisan) y [graves] (se rechaza al pasajero), uno por renglón; el "
                        + "manual del oficial los muestra solos. La carpeta: el dibujo de cada uno, con su nombre en "
                        + "minúsculas, sin tildes y con _ («navaja grande» → navaja_grande.png, de 32 × 32); se ve grande "
                        + "en su casilla de la maleta y de la mesa.",
                () -> ReglasMigracion.isObjetosDelArchivo() ? "leído: " + ReglasMigracion.OBJETOS_PERMITIDOS.length
                        + " permitidos, " + ReglasMigracion.OBJETOS_LEVES.length + " leves y "
                        + ReglasMigracion.OBJETOS_GRAVES.length + " graves" : "no está: se usan los de respaldo",
                ReglasMigracion::isObjetosDelArchivo);
        agregarRecurso("Los obstáculos del vuelo", "textos/obstaculos.txt|sprites/obstaculos/",
                "El .txt: uno por renglón, cómo lo nombra el copiloto | su dibujo | qué tan seguido sale (por ejemplo, "
                        + "«una bandada de aves | aves | 2»). La carpeta: el dibujo de cada uno (aves.png, de 32 × 32); "
                        + "uno nuevo sin dibujo se ve como una señal de peligro.",
                () -> ObstaculosDelVuelo.isDelArchivo() ? "leído: " + ObstaculosDelVuelo.cantidad() + " obstáculos"
                        : "no está: se usan los cinco de respaldo",
                ObstaculosDelVuelo::isDelArchivo);
        agregarRecurso("Retratos de los pasajeros", "sprites/pasajeros/",
                "mujer_01.png a mujer_30.png y hombre_01.png a hombre_30.png: pixel art de 32 × 32. Los que falten se "
                        + "dibujan con el ícono de siempre.",
                () -> retratosDePasajeros() + " de 60", () -> retratosDePasajeros() > 0);
        agregarRecurso("Retratos de los copilotos", "sprites/copiloto/",
                "De cada uno, con su dibujo (mayari, luis, juanpablo, copilot y profesor): el retrato del vuelo (por "
                        + "ejemplo mayari.png, de 200 × 200; se ve a 112 × 112) y el de la contratación (mayari_presentacion.png). "
                        + "Si se quiere uno por gesto: _habla, _alerta e _interviene. Mientras falten, se dibujan solos.",
                () -> cuantos("copiloto/") + " de " + enCatalogo("copiloto/"), () -> cuantos("copiloto/") > 0);
        agregarRecurso("El avión de la portada de Asientos", "sprites/aviones/ y asientos/portada_*.png|sprites/vuelo/cielo.png y nube.png",
                "Antes de elegir modelo, Asientos muestra una de las animaciones de portada (ver «Las animaciones»); "
                        + "si no hay ninguna, un avión que vuela sobre las nubes, todo con sprites. El avión sale al azar entre los de aviones/ (uno por modelo) y portada_avion.png, todos de "
                        + "60 × 21, de perfil y mirando a la derecha; con _luces al final, el mismo con las luces "
                        + "encendidas, para que parpadeen. portada_nubes.png es el mar de nubes (64 × 24), y el cielo y "
                        + "las nubes sueltas son vuelo/cielo.png y vuelo/nube.png. Lo que falte no se ve.",
                () -> Aviones.sprites(null).longitud() + (Aviones.sprites(null).longitud() == 1 ? " avión" : " aviones"),
                () -> Aviones.sprites(null).longitud() > 0);
        agregarRecurso("Las animaciones", "sprites/animaciones/",
                "Tiras de cuadros del mismo tamaño, uno al lado del otro, que se pasan en bucle a "
                        + Sprites.CUADROS_POR_SEGUNDO + " por segundo (cuántos cuadros son sale del ancho de la tira). "
                        + "menu.png (cuadros de 300 × 200) es la pantalla de título al abrir el juego, que después queda "
                        + "oscurecida detrás de las casillas; asientos_1.png a asientos_" + Sprites.PORTADAS_ANIMADAS
                        + ".png (200 × 200) son la portada de Asientos, una al azar; cada avión que se desbloquea puede "
                        + "traer la suya, con su nombre (gulfstream_g650er.png), que sale solo si ya se puede usar. Cubren todo el espacio y lo que sobra "
                        + "se recorta. Para pasar un video a tira, se saca cada cuadro como imagen (con ffmpeg, por "
                        + "ejemplo) y se pegan a lo ancho.",
                () -> cuantos("animaciones/") + " de " + enCatalogo("animaciones/"), () -> cuantos("animaciones/") > 0);
        agregarRecurso("Los fondos", "sprites/ui/fondo.png, fondo_menu.png y fondo_lienzo.png|sprites/vuelo/tablero.png",
                "El de las pantallas, el del menú, el de las áreas de dibujo y el del tablero del vuelo. Un dibujo "
                        + "pequeño (hasta " + Sprites.MAXIMO_MOSAICO + " px de lado) se repite. Uno más grande es una "
                        + "escena, y llena todo sea cual sea el tamaño de la ventana: se agranda a un múltiplo exacto "
                        + "(los píxeles quedan parejos) y se recorta por los bordes, centrada, así que lo importante va "
                        + "en el medio. Da igual si se exporta agrandado (× 2, × 6...): se usa el tamaño real del dibujo. "
                        + "Por ejemplo, 256 × 180 o 320 × 180.",
                () -> fondos() + " de 4", () -> fondos() > 0);
        agregarRecurso("Las letras", "fuentes/principal.ttf|fuentes/titulos.ttf",
                "principal.ttf: si existe, toda la aplicación usa esa letra. titulos.ttf: si existe, la de los títulos.",
                () -> letras() + " de 2" + (letras() == 0 ? ": se usa la del sistema" : ""), () -> letras() > 0);
        agregarRecurso("La interfaz en pixel art", "sprites/ (juego/, ui/, iconos/, cajas/, comun/, historia/, destinos/, "
                        + "indice/, pista/, asientos/, abordaje/, migracion/, vuelo/...)",
                "Cualquier parte de la interfaz se puede cambiar por un PNG: los botones, el menú y sus íconos, los fondos, "
                        + "las tarjetas, los asientos, el mapa, los obstáculos del vuelo... La lista, con el tamaño de cada "
                        + "uno, está en recursos/LEEME.md; «Exportar plantillas» deja un PNG de muestra de cada uno en "
                        + "recursos/plantillas/. Lo que falte se dibuja como siempre.",
                () -> Sprites.cuantosHay() + " de " + Sprites.catalogo().longitud()
                        + (Tema.isPixelArt() ? "" : " (con la apariencia clásica, solo se usan los de contenido)"),
                () -> Sprites.cuantosHay() > 0);
        agregarRecurso("Colores, letras y estilo", "apariencia.txt",
                "Los colores de todo (#RRGGBB), el tamaño de las letras, «estilo = pixel» para quitar el suavizado y la "
                        + "escala de los sprites de la interfaz.",
                () -> Tema.isLeidoDeArchivo() ? "leído (estilo " + (Tema.ESTILO_PIXEL ? "pixel" : "suave") + ", escala "
                        + Tema.ESCALA_PIXEL + ")" : "no está: todo queda como viene",
                Tema::isLeidoDeArchivo);

        personalizar.add(Box.createVerticalStrut(14));
        BotonRedondeado abrir = new BotonRedondeado("Abrir la carpeta recursos");
        abrir.setAlignmentX(Component.LEFT_ALIGNMENT);
        abrir.setMaximumSize(abrir.getPreferredSize());
        abrir.addActionListener(e -> abrirRecursos());
        personalizar.add(abrir);
        personalizar.add(Box.createVerticalStrut(8));
        BotonRedondeado plantillas = new BotonRedondeado("Exportar plantillas");
        plantillas.setAlignmentX(Component.LEFT_ALIGNMENT);
        plantillas.setMaximumSize(plantillas.getPreferredSize());
        plantillas.addActionListener(e -> exportarPlantillas());
        personalizar.add(plantillas);
        personalizar.add(Box.createVerticalStrut(8));
        BotonRedondeado recargar = new BotonRedondeado("Volver a cargar los sprites");
        recargar.setAlignmentX(Component.LEFT_ALIGNMENT);
        recargar.setMaximumSize(recargar.getPreferredSize());
        recargar.addActionListener(e -> {
            Sprites.recargar();
            repintarTodo();
        });
        personalizar.add(recargar);
        personalizar.add(Box.createVerticalStrut(8));
        BotonRedondeado revisar = new BotonRedondeado("Revisar los sprites");
        revisar.setAlignmentX(Component.LEFT_ALIGNMENT);
        revisar.setMaximumSize(revisar.getPreferredSize());
        revisar.addActionListener(e -> VisorSprites.mostrar());
        personalizar.add(revisar);
        agregarTexto(personalizar, "Al guardar un PNG en recursos/sprites/ con el programa abierto, el cambio se ve solo en un "
                + "momento: se puede dejar abierta la pantalla donde sale e ir editando. «Volver a cargar» lee otra vez "
                + "todos los sprites, por si no se vio. «Revisar los sprites» abre una ventana con todos: cuáles están, cuáles "
                + "faltan, cuáles tienen algo raro y cuáles sobran, y cómo se ve cada uno sin tener que llegar a donde sale. "
                + "Los textos, los colores y las letras se leen al abrir el programa.",
                Tema.TEXTO_SUAVE,
                ANCHO_PERSONALIZAR);
    }

    /**
     * El selector de la apariencia: pixel art (con los sprites de la interfaz)
     * o la clásica (la interfaz dibujada de siempre). Cambia enseguida y se
     * guarda al cerrar con los demás ajustes (ver Main).
     */
    private JPanel selectorDeApariencia() {
        JPanel caja = new JPanel();
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setOpaque(false);
        JLabel etiqueta = new JLabel("Apariencia");
        etiqueta.setFont(Tema.PEQUENA_NEGRITA);
        etiqueta.setForeground(Tema.TEXTO_SUAVE);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        caja.add(etiqueta);
        caja.add(Box.createVerticalStrut(4));
        Selector estilo = new Selector("Pixel art", "Clásica");
        estilo.setAlignmentX(Component.LEFT_ALIGNMENT);
        estilo.setMaximumSize(estilo.getPreferredSize());
        estilo.setElegida(Tema.isPixelArt() ? 0 : 1);
        estilo.setToolTipText("<html>Pixel art: la interfaz con los sprites de recursos/sprites/.<br>Clásica: la de siempre, "
                + "con bordes suaves (los retratos, el copiloto, los objetos y los obstáculos conservan su arte).</html>");
        estilo.setAlCambiar(v -> {
            Tema.setPixelArt(v == 0);
            repintarTodo();
        });
        caja.add(estilo);
        return caja;
    }

    /** Vuelve a contar lo personalizable y repinta todas las ventanas (después de cambiar los sprites o la apariencia). */
    private void repintarTodo() {
        for (int i = 0; i < revisiones.longitud(); i++) {
            revisiones.obtener(i).run();
        }
        for (java.awt.Window w : java.awt.Window.getWindows()) {
            w.revalidate();
            w.repaint();
        }
    }

    /** Escribe las plantillas de todos los sprites en recursos/plantillas/ y abre esa carpeta. */
    private void exportarPlantillas() {
        java.io.File carpeta = new java.io.File(Recursos.carpeta(), "plantillas");
        try {
            int escritas = Sprites.exportarPlantillas(carpeta);
            JOptionPane.showMessageDialog(this, "Se escribieron " + escritas + " plantillas en " + carpeta
                    + ".\nCada una tiene el nombre y el tamaño que lleva el sprite en recursos/sprites/.",
                    "Exportar plantillas", JOptionPane.INFORMATION_MESSAGE);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(carpeta);
            }
        } catch (IOException | RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron escribir las plantillas en " + carpeta + ": " + ex.getMessage(),
                    "Exportar plantillas", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Una entrada de lo que se puede personalizar: su nombre, sus rutas dentro
     * de recursos/ (si son varias, separadas por |, y va cada una en su
     * línea), qué es y cómo está ahora.
     */
    private void agregarRecurso(String nombre, String rutas, String descripcion, Supplier<String> estado,
            Supplier<Boolean> hay) {
        personalizar.add(Box.createVerticalStrut(12));
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        personalizar.add(etiqueta);
        StringBuilder lineas = new StringBuilder();
        for (String ruta : rutas.split("\\|")) {
            lineas.append("<span style='color:").append(hex(Tema.PRIMARIO)).append("'>recursos/").append(ruta.trim())
                    .append("</span><br>");
        }
        agregarTexto(personalizar, lineas + descripcion, Tema.TEXTO, ANCHO_PERSONALIZAR);
        JLabel ahora = new JLabel();
        ahora.setFont(Tema.PEQUENA);
        ahora.setAlignmentX(Component.LEFT_ALIGNMENT);
        Runnable revisar = () -> {
            ahora.setText(html("Ahora: " + estado.get(), ANCHO_PERSONALIZAR)); // en varias líneas si es largo
            ahora.setForeground(hay.get() ? Tema.EXITO : Tema.TEXTO_SUAVE);
        };
        revisar.run();
        revisiones.agregar(revisar);
        personalizar.add(ahora);
    }

    private static int lineasDelCopiloto(DialogosCopiloto copiloto) {
        int total = 0;
        for (DialogosCopiloto.Momento m : DialogosCopiloto.Momento.values()) {
            total += copiloto.cuantas(m);
        }
        return total;
    }

    private static int retratosDePasajeros() {
        int hay = 0;
        for (int i = 1; i <= 30; i++) {
            hay += Recursos.existe(String.format("sprites/pasajeros/mujer_%02d.png", i)) ? 1 : 0;
            hay += Recursos.existe(String.format("sprites/pasajeros/hombre_%02d.png", i)) ? 1 : 0;
        }
        return hay;
    }

    /** Cuántas de las dos letras (la principal y la de los títulos) hay en recursos/fuentes/. */
    private static int letras() {
        return (Recursos.existe("fuentes/principal.ttf") ? 1 : 0) + (Recursos.existe("fuentes/titulos.ttf") ? 1 : 0);
    }

    private static int fondos() {
        int hay = 0;
        for (String fondo : new String[] {"ui/fondo", "ui/fondo_menu", "ui/fondo_lienzo", "vuelo/tablero"}) {
            hay += Sprites.existe(fondo) ? 1 : 0;
        }
        return hay;
    }

    /** Cuántos sprites del catálogo que están en una carpeta ya tienen su PNG. */
    private static int cuantos(String carpeta) {
        int hay = 0;
        for (int k = 0; k < Sprites.catalogo().longitud(); k++) {
            String nombre = Sprites.catalogo().obtener(k).nombre();
            hay += nombre.startsWith(carpeta) && Sprites.existe(nombre) ? 1 : 0;
        }
        return hay;
    }

    /** Cuántos sprites tiene el catálogo en una carpeta. */
    private static int enCatalogo(String carpeta) {
        int n = 0;
        for (int k = 0; k < Sprites.catalogo().longitud(); k++) {
            n += Sprites.catalogo().obtener(k).nombre().startsWith(carpeta) ? 1 : 0;
        }
        return n;
    }

    private void abrirRecursos() {
        try {
            if (!Desktop.isDesktopSupported()) {
                throw new IOException("este sistema no deja abrir carpetas desde Java");
            }
            Desktop.getDesktop().open(Recursos.carpeta());
        } catch (IOException | RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir " + Recursos.carpeta() + ": " + ex.getMessage(),
                    "Abrir la carpeta", JOptionPane.WARNING_MESSAGE);
        }
    }

    // --- Para armar la tarjeta de ajustes ---

    /** Título grande de un módulo dentro de la tarjeta (con espacio arriba si no es el primero) y desde cuándo aplica. */
    private void agregarModulo(String nombre, String cuando) {
        if (tarjeta.getComponentCount() > 0) {
            tarjeta.add(Box.createVerticalStrut(24));
        }
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(Tema.SUBTITULO);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(etiqueta);
        agregarTexto(tarjeta, cuando, Tema.PRIMARIO, ANCHO_FILA);
    }

    /** Subtítulo de un grupo de ajustes, con una línea de ayuda. */
    private void agregarGrupo(String nombre, String ayuda) {
        tarjeta.add(Box.createVerticalStrut(10));
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(etiqueta);
        agregarTexto(tarjeta, ayuda, Tema.TEXTO_SUAVE, ANCHO_FILA);
    }

    /** Un selector (por ejemplo, de ciclo): al elegir, se avisa y todos los valores se vuelven a leer. */
    private Selector agregarSelector(IntConsumer alElegir, String... opciones) {
        tarjeta.add(Box.createVerticalStrut(8));
        Selector selector = new Selector(opciones);
        selector.setAlignmentX(Component.LEFT_ALIGNMENT);
        selector.setAlCambiar(v -> {
            alElegir.accept(v);
            refrescar();
        });
        tarjeta.add(selector);
        return selector;
    }

    /** Agrega una fila "texto ─── deslizador ─── valor", con el valor seguido de su unidad. */
    private void agregarDeslizador(String texto, int minimo, int maximo, String unidad,
            IntSupplier valor, IntUnaryOperator cambiar) {
        agregarDeslizador(texto, minimo, maximo, v -> v + unidad, valor, cambiar);
    }

    /**
     * Agrega una fila "texto ─── deslizador ─── valor". cambiar recibe el valor
     * que eligió el usuario y devuelve el que de verdad quedó (la configuración
     * lo puede ajustar). Después todos los deslizadores vuelven a leer su valor,
     * por si un cambio afecta a otros.
     */
    private void agregarDeslizador(String texto, int minimo, int maximo, IntFunction<String> formato,
            IntSupplier valor, IntUnaryOperator cambiar) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.NORMAL);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setPreferredSize(new Dimension(ANCHO_ETIQUETA, 28));

        Deslizador deslizador = new Deslizador(minimo, maximo, valor.getAsInt());
        deslizador.setPreferredSize(new Dimension(ANCHO_DESLIZADOR, 28));

        JLabel etiquetaValor = new JLabel(formato.apply(valor.getAsInt()), SwingConstants.RIGHT);
        etiquetaValor.setFont(Tema.NEGRITA);
        etiquetaValor.setForeground(Tema.TEXTO);
        etiquetaValor.setPreferredSize(new Dimension(ANCHO_VALOR, 28));

        deslizador.setAlCambiar(v -> {
            cambiar.applyAsInt(v);
            refrescar();
        });
        refrescos.agregar(() -> {
            deslizador.setValor(valor.getAsInt());
            etiquetaValor.setText(formato.apply(valor.getAsInt()));
        });

        JPanel fila = new JPanel(new BorderLayout(12, 0));
        fila.setOpaque(false);
        fila.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);
        fila.add(etiqueta, BorderLayout.WEST);
        fila.add(deslizador, BorderLayout.CENTER);
        fila.add(etiquetaValor, BorderLayout.EAST);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        tarjeta.add(fila);
    }

    /** Una línea en negrita que se vuelve a escribir con cada cambio (por ejemplo, cuántos se rechazarían). */
    private void agregarResumen(Supplier<String> texto) {
        tarjeta.add(Box.createVerticalStrut(8));
        JLabel resumen = new JLabel();
        resumen.setFont(Tema.NEGRITA);
        resumen.setForeground(Tema.TEXTO);
        resumen.setAlignmentX(Component.LEFT_ALIGNMENT);
        refrescos.agregar(() -> resumen.setText(html(texto.get(), ANCHO_FILA)));
        tarjeta.add(resumen);
    }

    /** Un texto que se parte en renglones para no pasar de un ancho (en HTML, así que puede llevar <b>). */
    private static void agregarTexto(JPanel donde, String texto, Color color, int ancho) {
        JLabel etiqueta = new JLabel(html(texto, ancho));
        etiqueta.setFont(Tema.PEQUENA);
        etiqueta.setForeground(color);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        etiqueta.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));
        donde.add(etiqueta);
    }

    /** Todos los deslizadores y los resúmenes vuelven a leer los valores de la configuración. */
    private void refrescar() {
        for (int i = 0; i < refrescos.longitud(); i++) {
            refrescos.obtener(i).run();
        }
    }

    private static JPanel nuevaTarjeta() {
        JPanel t = new JPanel();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.setBackground(Tema.PANEL);
        t.setBorder(BorderFactory.createCompoundBorder(
                new BordeSprite("ui/tarjeta"),
                BorderFactory.createEmptyBorder(14, 20, 16, 20)));
        return t;
    }

    /**
     * Un texto en HTML que se parte en renglones para no pasar de un ancho en
     * píxeles. Swing mide el ancho de CSS en puntos (1/72 de pulgada) y lo
     * agranda a la resolución de la pantalla, así que se convierte antes.
     */
    private static String html(String texto, int anchoPixeles) {
        int resolucion = 96;
        try {
            resolucion = Toolkit.getDefaultToolkit().getScreenResolution();
        } catch (HeadlessException e) {
            // sin pantalla (en las pruebas): la resolución típica
        }
        int ancho = (int) Math.round((anchoPixeles - 10) * 72.0 / resolucion);
        return "<html><div style='width:" + ancho + "px'>" + texto + "</div></html>";
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    /**
     * Las dos tarjetas: lado a lado si caben en el ancho de la ventana, y si
     * no, una debajo de la otra. Sigue el ancho del área visible (Scrollable)
     * para poder decidir.
     */
    private static final class DosTarjetas extends JPanel implements Scrollable {

        private final JComponent izquierda;
        private final JComponent derecha;

        DosTarjetas(JComponent izquierda, JComponent derecha) {
            super(null);
            this.izquierda = izquierda;
            this.derecha = derecha;
            setOpaque(false);
            add(izquierda);
            add(derecha);
        }

        private int anchoDisponible() {
            return getParent() instanceof JViewport v ? v.getWidth() : getWidth();
        }

        private boolean ladoALado() {
            return anchoDisponible() >= izquierda.getPreferredSize().width + ENTRE_TARJETAS
                    + derecha.getPreferredSize().width;
        }

        @Override
        public void doLayout() {
            Dimension a = izquierda.getPreferredSize();
            Dimension b = derecha.getPreferredSize();
            izquierda.setBounds(0, 0, a.width, a.height);
            if (ladoALado()) {
                derecha.setBounds(a.width + ENTRE_TARJETAS, 0, b.width, b.height);
            } else {
                derecha.setBounds(0, a.height + ENTRE_TARJETAS, b.width, b.height);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension a = izquierda.getPreferredSize();
            Dimension b = derecha.getPreferredSize();
            return ladoALado() ? new Dimension(a.width + ENTRE_TARJETAS + b.width, Math.max(a.height, b.height))
                    : new Dimension(Math.max(a.width, b.width), a.height + ENTRE_TARJETAS + b.height);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
            return orientacion == SwingConstants.VERTICAL ? visible.height - 32 : visible.width - 32;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            // Sigue el ancho de la ventana mientras quepa al menos la tarjeta más ancha
            return getParent() instanceof JViewport v
                    && v.getWidth() >= Math.max(izquierda.getPreferredSize().width, derecha.getPreferredSize().width);
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
