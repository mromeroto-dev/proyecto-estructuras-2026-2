package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Tema;
import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.Deslizador;
import estructuras.gui.componentes.Encabezado;
import estructuras.simulacion.ConfiguracionMigracion;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * Pantalla de configuración de la simulación. Por ahora solo tiene la
 * sección de migración; los demás módulos pueden agregar la suya con
 * agregarModulo / agregarGrupo / agregarDeslizador.
 */
public class PanelConfiguracion extends JPanel {

    private static final int ANCHO_ETIQUETA = 250;
    private static final int ANCHO_VALOR = 70;

    /** Tarjeta blanca donde van todos los ajustes. */
    private final JPanel tarjeta = new JPanel();
    /** Línea que dice cuántos pasajeros deberían ser rechazados. */
    private final JLabel resumenMigracion = new JLabel();
    /** Acciones que vuelven a leer cada valor de la configuración (tras "restaurar"). */
    private final Arreglo<Runnable> refrescos = new Arreglo<>();
    /** La configuración de migración que se edita. */
    private final ConfiguracionMigracion migracion;

    /**
     * Crea la pantalla de configuración.
     *
     * @param simulador la simulación cuyas configuraciones se editan
     */
    public PanelConfiguracion(Simulador simulador) {
        migracion = simulador.getMigracion().getConfiguracion();

        setLayout(new BorderLayout(12, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBackground(Tema.PANEL);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.BORDE),
                BorderFactory.createEmptyBorder(14, 20, 16, 20)));

        construirMigracion();

        JPanel envoltura = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        envoltura.setBackground(Tema.FONDO);
        envoltura.add(tarjeta);
        JScrollPane desplazamiento = new JScrollPane(envoltura);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getViewport().setBackground(Tema.FONDO);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);

        add(new Encabezado("Configuración",
                "Ajusta las probabilidades de la simulación. Los cambios aplican a los pasajeros que lleguen después."),
                BorderLayout.NORTH);
        add(desplazamiento, BorderLayout.CENTER);
    }

    private void construirMigracion() {
        agregarModulo("Migración");

        agregarGrupo("Pasaporte", "Cada pasaporte trae como mucho un problema, así que entre los tres no pasan de 100 %.");
        agregarDeslizador("Pasaporte vencido", 0, 100, " %",
                migracion::getProbVencido, migracion::cambiarProbVencido);
        agregarDeslizador("Nombre distinto al del tiquete", 0, 100, " %",
                migracion::getProbNombreDistinto, migracion::cambiarProbNombreDistinto);
        agregarDeslizador("Sin visa cuando la necesita", 0, 100, " %",
                migracion::getProbSinVisa, migracion::cambiarProbSinVisa);

        agregarGrupo("Maleta", "Probabilidad de que el pasajero lleve maleta y de lo que pueda traer dentro.");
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

        tarjeta.add(Box.createVerticalStrut(10));
        resumenMigracion.setFont(Tema.NEGRITA);
        resumenMigracion.setForeground(Tema.TEXTO);
        resumenMigracion.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(resumenMigracion);
        actualizarResumen();

        tarjeta.add(Box.createVerticalStrut(10));
        BotonRedondeado restaurar = new BotonRedondeado("Restaurar valores por defecto");
        restaurar.setAlignmentX(Component.LEFT_ALIGNMENT);
        restaurar.setMaximumSize(restaurar.getPreferredSize());
        restaurar.addActionListener(e -> {
            migracion.restaurar();
            for (int i = 0; i < refrescos.longitud(); i++) {
                refrescos.obtener(i).run();
            }
            actualizarResumen();
        });
        tarjeta.add(restaurar);
    }

    /** Título grande de un módulo dentro de la tarjeta. */
    private void agregarModulo(String nombre) {
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(Tema.SUBTITULO);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(etiqueta);
    }

    /** Subtítulo de un grupo de ajustes, con una línea de ayuda. */
    private void agregarGrupo(String nombre, String ayuda) {
        tarjeta.add(Box.createVerticalStrut(10));
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(etiqueta);

        JLabel textoAyuda = new JLabel(ayuda);
        textoAyuda.setFont(Tema.PEQUENA);
        textoAyuda.setForeground(Tema.TEXTO_SUAVE);
        textoAyuda.setAlignmentX(Component.LEFT_ALIGNMENT);
        textoAyuda.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));
        tarjeta.add(textoAyuda);
    }

    /**
     * Agrega una fila "texto ─── deslizador ─── valor". cambiar recibe el valor
     * que eligió el usuario y devuelve el que de verdad quedó (la configuración
     * lo puede ajustar), y el deslizador se acomoda a ese valor.
     */
    private void agregarDeslizador(String texto, int minimo, int maximo, String unidad,
            IntSupplier valor, IntUnaryOperator cambiar) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.NORMAL);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setPreferredSize(new Dimension(ANCHO_ETIQUETA, 28));

        Deslizador deslizador = new Deslizador(minimo, maximo, valor.getAsInt());

        JLabel etiquetaValor = new JLabel(valor.getAsInt() + unidad, SwingConstants.RIGHT);
        etiquetaValor.setFont(Tema.NEGRITA);
        etiquetaValor.setForeground(Tema.TEXTO);
        etiquetaValor.setPreferredSize(new Dimension(ANCHO_VALOR, 28));

        deslizador.setAlCambiar(v -> {
            int aplicado = cambiar.applyAsInt(v);
            deslizador.setValor(aplicado);
            etiquetaValor.setText(aplicado + unidad);
            actualizarResumen();
        });
        refrescos.agregar(() -> {
            deslizador.setValor(valor.getAsInt());
            etiquetaValor.setText(valor.getAsInt() + unidad);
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

    private void actualizarResumen() {
        resumenMigracion.setText(String.format("Con esta configuración, cerca de %d de cada 100 pasajeros deberían ser rechazados.",
                Math.round(migracion.porcentajeRechazoEsperado())));
    }
}
