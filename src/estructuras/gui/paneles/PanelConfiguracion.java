package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Recursos;
import estructuras.gui.Tema;
import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.Deslizador;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.Selector;
import estructuras.simulacion.AjustesGuardados;
import estructuras.simulacion.ConfiguracionHistoria;
import estructuras.simulacion.ConfiguracionMigracion;
import estructuras.simulacion.ConfiguracionPista;
import estructuras.simulacion.ConfiguracionVentas;
import estructuras.simulacion.ConfiguracionVuelo;
import estructuras.simulacion.DialogosCopiloto;
import estructuras.simulacion.FrasesPasajero;
import estructuras.simulacion.ModuloPista;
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
 * - La dificultad de cada parte del juego: migración, la historia (la muestra
 *   y el índice averiado), la venta de tiquetes, la pista y el vuelo. Lo que
 *   cambia de una jornada a otra se ajusta con un selector de jornada, y cada
 *   módulo dice desde cuándo aplican sus cambios. Los ajustes se guardan al
 *   cerrar el programa y se cargan al abrirlo (ver AjustesGuardados).
 * - Lo que se puede personalizar sin programar (los textos del copiloto y de
 *   los pasajeros, los sprites, la foto del avión y la letra), con dónde está
 *   cada archivo y cuántos hay ahora.
 *
 * Si hay espacio, las tarjetas van lado a lado; si no, una debajo de la otra.
 * Otro módulo puede agregar sus ajustes con agregarModulo / agregarGrupo /
 * agregarDeslizador.
 */
public class PanelConfiguracion extends JPanel {

    private static final int ANCHO_ETIQUETA = 240;
    private static final int ANCHO_DESLIZADOR = 220;
    private static final int ANCHO_VALOR = 104;
    /** El ancho de una fila de la tarjeta de ajustes, y el de sus textos largos. */
    private static final int ANCHO_FILA = ANCHO_ETIQUETA + ANCHO_DESLIZADOR + ANCHO_VALOR + 24;
    /** El ancho de los textos de la tarjeta de personalizar. */
    private static final int ANCHO_PERSONALIZAR = 340;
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
    /** Las probabilidades de migración. */
    private final ConfiguracionMigracion migracion;
    /** La muestra y el índice averiado de cada jornada. */
    private final ConfiguracionHistoria historia;
    /** Qué tanto se venden los tiquetes. */
    private final ConfiguracionVentas ventas;
    /** El tráfico y la lluvia de cada jornada, y el peso de la hora de salida. */
    private final ConfiguracionPista pista;
    /** La dificultad del vuelo en cada jornada. */
    private final ConfiguracionVuelo vuelo;

    /** La jornada que se está ajustando en la pista. */
    private int jornadaPista = 1;
    /** La jornada que se está ajustando en el vuelo. */
    private int jornadaVuelo = 1;

    /**
     * Crea la pantalla de configuración.
     *
     * @param simulador la simulación cuyas configuraciones se editan
     */
    public PanelConfiguracion(Simulador simulador) {
        this.simulador = simulador;
        migracion = simulador.getMigracion().getConfiguracion();
        historia = simulador.getHistoria().getConfiguracion();
        ventas = simulador.getAsientos().getVentas();
        pista = simulador.getPista().getConfiguracion();
        vuelo = simulador.getModuloVuelo().getConfiguracion();

        setLayout(new BorderLayout(12, 12));
        setBackground(Tema.FONDO);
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
        desplazamiento.getViewport().setBackground(Tema.FONDO);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);

        add(new Encabezado("Configuración",
                "Ajusta la dificultad de cada parte del juego y mira qué se puede personalizar sin programar."),
                BorderLayout.NORTH);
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
        agregarModulo("Migración", "Aplica a los pasajeros que lleguen después.");

        agregarGrupo("Pasaporte", "Cada pasaporte trae como mucho un problema, así que entre los tres no pasan de 100 %.");
        agregarDeslizador("Pasaporte vencido", 0, 100, " %",
                migracion::getProbVencido, migracion::cambiarProbVencido);
        agregarDeslizador("Nombre distinto al del tiquete", 0, 100, " %",
                migracion::getProbNombreDistinto, migracion::cambiarProbNombreDistinto);
        agregarDeslizador("Sin visa cuando la necesita", 0, 100, " %",
                migracion::getProbSinVisa, migracion::cambiarProbSinVisa);

        agregarGrupo("Maleta", "Probabilidad de que el pasajero lleve maleta, de lo que pueda traer dentro "
                + "y de que reclame lo que quede en la mesa.");
        agregarDeslizador("Lleva maleta", 0, 100, " %",
                migracion::getProbMaleta, migracion::cambiarProbMaleta);
        agregarDeslizador("Trae un objeto leve", 0, 100, " %",
                migracion::getProbObjetoLeve, migracion::cambiarProbObjetoLeve);
        agregarDeslizador("Trae un objeto grave", 0, 100, " %",
                migracion::getProbObjetoGrave, migracion::cambiarProbObjetoGrave);
        agregarDeslizador("Mínimo de objetos", 1, ConfiguracionMigracion.LIMITE_OBJETOS, "",
                migracion::getMinObjetos, migracion::cambiarMinObjetos);
        agregarDeslizador("Máximo de objetos", 1, ConfiguracionMigracion.LIMITE_OBJETOS, "",
                migracion::getMaxObjetos, migracion::cambiarMaxObjetos);
        agregarDeslizador("Reclama lo que quedó en la mesa", 0, 100, " %",
                migracion::getProbReclamo, migracion::cambiarProbReclamo);

        agregarResumen(() -> String.format("Con esta configuración, cerca de %d de cada 100 pasajeros deberían ser rechazados.",
                Math.round(migracion.porcentajeRechazoEsperado())));
    }

    private void construirHistoria() {
        agregarModulo("Modo historia", "Aplica desde la próxima jornada que empiece.");

        agregarGrupo("Muestra de migración", "Qué parte de los que compraron pasa por la ventanilla. Lo que se decide con "
                + "ella se extiende a todo el vuelo.");
        for (int j = 1; j <= ConfiguracionHistoria.JORNADAS; j++) {
            int jornada = j;
            agregarDeslizador("Jornada " + j, 1, ConfiguracionHistoria.MUESTRA_MAXIMA, " %",
                    () -> historia.getMuestra(jornada), v -> historia.cambiarMuestra(jornada, v));
        }

        agregarGrupo("Índice averiado", "Desde la jornada " + ConfiguracionHistoria.PRIMERA_CON_INDICE + ", una rama del "
                + "índice de destinos amanece en mal orden. Más destinos en la rama: más rotaciones para arreglarla.");
        for (int j = ConfiguracionHistoria.PRIMERA_CON_INDICE; j <= ConfiguracionHistoria.JORNADAS; j++) {
            int jornada = j;
            agregarDeslizador("Jornada " + j + ": destinos, mínimo", ConfiguracionHistoria.RAMA_MINIMA,
                    ConfiguracionHistoria.RAMA_MAXIMA, "", () -> historia.getRamaMinima(jornada),
                    v -> historia.cambiarRamaMinima(jornada, v));
            agregarDeslizador("Jornada " + j + ": destinos, máximo", ConfiguracionHistoria.RAMA_MINIMA,
                    ConfiguracionHistoria.RAMA_MAXIMA, "", () -> historia.getRamaMaxima(jornada),
                    v -> historia.cambiarRamaMaxima(jornada, v));
        }
        for (int j = ConfiguracionHistoria.PRIMERA_CON_INDICE; j <= ConfiguracionHistoria.JORNADAS; j++) {
            int jornada = j;
            agregarDeslizador("Jornada " + j + ": el técnico cobra por nivel", 0,
                    ConfiguracionHistoria.TECNICO_MAXIMO / PASO_TECNICO, v -> Dinero.corto((long) v * PASO_TECNICO),
                    () -> historia.getTecnico(jornada) / PASO_TECNICO,
                    v -> historia.cambiarTecnico(jornada, v * PASO_TECNICO) / PASO_TECNICO);
        }
    }

    private void construirVentas() {
        agregarModulo("Venta de tiquetes", "Aplica enseguida: en Asientos se ve el cambio (en la historia, hasta que se "
                + "confirma el avión).");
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

    /** Qué porcentaje de una zona se vende a un precio, en veces la referencia (sin la hora). */
    private int venta(double veces) {
        double fraccion = ventas.getAlReferencia() / 100.0 - 2 * (ventas.getCaidaPorMitad() / 100.0) * (veces - 1);
        return (int) Math.round(100 * Math.max(0.10, Math.min(1.0, fraccion)));
    }

    private void construirPista() {
        agregarModulo("Pista", "Aplica desde el próximo día de la pista: la próxima jornada o, en el modo libre, «Nuevo "
                + "día» en Pista.");
        agregarSelector(v -> jornadaPista = v + 1, "Jornada 1", "Jornada 2", "Jornada 3");
        agregarDeslizador("Tráfico de las demás aerolíneas", 0, ConfiguracionPista.TRAFICO_MAXIMO, " %",
                () -> pista.getTrafico(jornadaPista), v -> pista.cambiarTrafico(jornadaPista, v));
        agregarGrupo("Lluvia", "Si llueve, la pista aguanta la mitad de operaciones mientras dura.");
        agregarDeslizador("Probabilidad de que llueva", 0, 100, " %",
                () -> pista.getLluvia(jornadaPista), v -> pista.cambiarLluvia(jornadaPista, v));
        agregarDeslizador("Puede empezar desde las", 0, ModuloPista.FRANJAS - 1, ModuloPista::hora,
                () -> pista.getLluviaDesde(jornadaPista), v -> pista.cambiarLluviaDesde(jornadaPista, v));
        agregarDeslizador("...hasta las", 0, ModuloPista.FRANJAS - 1, ModuloPista::hora,
                () -> pista.getLluviaHasta(jornadaPista), v -> pista.cambiarLluviaHasta(jornadaPista, v));
        agregarDeslizador("Dura", 1, ConfiguracionPista.LLUVIA_MAXIMA, PanelConfiguracion::duracion,
                () -> pista.getLluviaFranjas(jornadaPista), v -> pista.cambiarLluviaFranjas(jornadaPista, v));
        agregarResumen(() -> pista.getLluvia(jornadaPista) == 0 ? "En la jornada " + jornadaPista + " no llueve."
                : "En la jornada " + jornadaPista + " llueve con un " + pista.getLluvia(jornadaPista) + " % de probabilidad, "
                        + duracion(pista.getLluviaFranjas(jornadaPista)) + ", empezando entre las "
                        + ModuloPista.hora(pista.getLluviaDesde(jornadaPista)) + " y las "
                        + ModuloPista.hora(pista.getLluviaHasta(jornadaPista)) + ".");
    }

    /** Cuánto duran tantas franjas de media hora, por ejemplo "1 h 30". */
    private static String duracion(int franjas) {
        int minutos = franjas * ModuloPista.MINUTOS_FRANJA;
        return minutos < 60 ? minutos + " min" : minutos / 60 + " h" + (minutos % 60 == 0 ? "" : " " + minutos % 60);
    }

    private void construirVuelo() {
        agregarModulo("Vuelo", "Aplica desde el próximo despegue.");
        agregarSelector(v -> jornadaVuelo = v + 1, "Jornada 1", "Jornada 2", "Jornada 3");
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
                + "alerta gasta combustible (y se puede ir la reserva).");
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
        agregarTexto(personalizar, "Todo está en la carpeta <b>recursos/</b> del proyecto (los detalles, en "
                + "recursos/LEEME.md). Los textos se editan con el bloc de notas, en UTF-8, y los cambios se ven al volver "
                + "a abrir el programa.", Tema.TEXTO_SUAVE, ANCHO_PERSONALIZAR);

        DialogosCopiloto copiloto = simulador.getModuloVuelo().getDialogos();
        agregarRecurso("Lo que dice el copiloto", "textos/copiloto.txt",
                "Una sección por momento del vuelo ([saludo], [aviso], [sin alerta]...) y una línea por renglón. "
                        + "Comodines como {destino}, {cobro} o {litros}.",
                () -> copiloto.isLeidoDeArchivo() ? "leído: " + lineasDelCopiloto(copiloto) + " líneas"
                        : "no está: se usan las líneas de respaldo",
                copiloto::isLeidoDeArchivo);
        agregarRecurso("Lo que dicen los pasajeros", "textos/pasajeros.txt",
                "[al llegar]: lo que dicen en la ventanilla de migración. [reclamos]: si dejan algo en la mesa, "
                        + "con {objeto}.",
                () -> FrasesPasajero.isLeidoDeArchivo() ? "leído: " + FrasesPasajero.FRASES.length + " frases y "
                        + FrasesPasajero.RECLAMOS.length + " reclamos" : "no está: se usan las frases de respaldo",
                FrasesPasajero::isLeidoDeArchivo);
        agregarRecurso("Retratos de los pasajeros", "sprites/pasajeros/",
                "mujer_01.png a mujer_30.png y hombre_01.png a hombre_30.png: pixel art de 32 × 32. Los que falten se "
                        + "dibujan con el ícono de siempre.",
                () -> retratosDePasajeros() + " de 60", () -> retratosDePasajeros() > 0);
        agregarRecurso("Retratos del copiloto", "sprites/copiloto/",
                "copiloto_normal, _habla, _alerta e _interviene (.png, de 32 × 32; se ven a × 3). Mientras falten, se "
                        + "dibuja uno.",
                () -> retratosDelCopiloto() + " de 4", () -> retratosDelCopiloto() > 0);
        agregarRecurso("Foto del avión", "imagenes/avion.png", "La de la ficha del vuelo en Asientos.",
                () -> Recursos.existe("imagenes/avion.png") ? "está" : "no está: se dibuja una caja",
                () -> Recursos.existe("imagenes/avion.png"));
        agregarRecurso("La letra", "fuentes/principal.ttf", "Si existe, toda la aplicación usa esa letra.",
                () -> Recursos.existe("fuentes/principal.ttf") ? "está" : "no está: se usa la del sistema",
                () -> Recursos.existe("fuentes/principal.ttf"));

        personalizar.add(Box.createVerticalStrut(14));
        BotonRedondeado abrir = new BotonRedondeado("Abrir la carpeta recursos");
        abrir.setAlignmentX(Component.LEFT_ALIGNMENT);
        abrir.setMaximumSize(abrir.getPreferredSize());
        abrir.addActionListener(e -> abrirRecursos());
        personalizar.add(abrir);
    }

    /** Un archivo (o carpeta) personalizable: su nombre, dónde está, qué es y cómo está ahora. */
    private void agregarRecurso(String nombre, String ruta, String descripcion, Supplier<String> estado,
            Supplier<Boolean> hay) {
        personalizar.add(Box.createVerticalStrut(12));
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        personalizar.add(etiqueta);
        agregarTexto(personalizar, "<span style='color:" + hex(Tema.PRIMARIO) + "'>recursos/" + ruta + "</span><br>"
                + descripcion, Tema.TEXTO, ANCHO_PERSONALIZAR);
        JLabel ahora = new JLabel();
        ahora.setFont(Tema.PEQUENA);
        ahora.setAlignmentX(Component.LEFT_ALIGNMENT);
        Runnable revisar = () -> {
            ahora.setText("Ahora: " + estado.get());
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

    private static int retratosDelCopiloto() {
        int hay = 0;
        for (String gesto : new String[] {"normal", "habla", "alerta", "interviene"}) {
            hay += Recursos.existe("sprites/copiloto/copiloto_" + gesto + ".png") ? 1 : 0;
        }
        return hay;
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

    /** Un selector (por ejemplo, de jornada): al elegir, se avisa y todos los valores se vuelven a leer. */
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
                BorderFactory.createLineBorder(Tema.BORDE),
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
            setBackground(Tema.FONDO);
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
