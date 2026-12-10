package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Recursos;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.Selector;
import estructuras.modelo.Figura;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Una ventana para revisar todos los sprites sin entrar a la partida. Lista
 * las ranuras del catálogo (ver Sprites.catalogo), los retratos de los
 * pasajeros y los PNG de recursos/sprites/ que el programa no usa, cada uno
 * con su estado:
 * <ul>
 * <li>bien: está y no tiene nada raro;</li>
 * <li>con avisos: está, pero algo no cuadra (otra proporción, exportado
 * agrandado donde no se reduce solo, todo transparente...);</li>
 * <li>con errores: no se puede leer, o es un marco demasiado pequeño;</li>
 * <li>falta: no hay PNG y el programa lo dibuja con código;</li>
 * <li>sin uso: un PNG que ninguna parte del programa busca (un nombre viejo
 * o con un error).</li>
 * </ul>
 *
 * Al elegir uno se ve el archivo agrandado y cómo queda según su tipo: las
 * imágenes a varios tamaños, los marcos a varios anchos (con sus nueve trozos
 * marcados en el archivo), los mosaicos repetidos y los fondos en una ventana
 * ancha y en una angosta, sobre fondo claro y oscuro. Se dibujan con los
 * mismos métodos de Sprites que usa el programa, pero con el archivo tal cual,
 * así que se ven también en la apariencia clásica. Como los sprites se vuelven
 * a leer al guardarlos (ver Sprites.alRecargar), se puede dejar abierta
 * mientras se edita: todo se actualiza solo.
 */
final class VisorSprites extends JFrame {

    /** La ventana abierta: hay una sola. */
    private static VisorSprites abierta;

    private static final String TODAS = "Todas las carpetas";
    private static final String PASAJEROS = "pasajeros";
    private static final String SIN_USO = "sin uso";
    private static final String[] GESTOS = {"_normal", "_habla", "_alerta", "_interviene"};
    private static final String RETRATO = "Retrato de un pasajero (migración y abordaje): de frente, cabeza y hombros,"
            + " con fondo transparente. El programa lo recorta en un círculo y le pone el aro del color de su prioridad."
            + " Se ve a 32 px en la fila, a 64 en la ventanilla y a 24 en el asiento.";
    /** Qué tanto puede variar la proporción (ancho / alto) antes de avisar. */
    private static final double TOLERANCIA = 0.06;

    /** Cómo está un sprite, con el color de su punto en la lista. */
    private enum Estado {
        BIEN("bien", Tema.EXITO),
        AVISO("con avisos", Tema.ADVERTENCIA),
        ERROR("con errores", Tema.PELIGRO),
        FALTA("falta", Tema.TEXTO_SUAVE),
        SIN_USO("sin uso", Tema.PUESTO_INDICE);

        private final String texto;
        private final Color color;

        Estado(String texto, Color color) {
            this.texto = texto;
            this.color = color;
        }
    }

    /** Una fila de la lista: una ranura, un retrato o un PNG sin uso (tipo null). */
    private record Entrada(String nombre, Sprites.Tipo tipo, int ancho, int alto, String descripcion, String grupo) {
    }

    /** Lo que se encontró al revisar un sprite. */
    private record Revision(Estado estado, Arreglo<String> notas) {
    }

    /** Un PNG leído, con la fecha y el tamaño del archivo para saber si cambió. */
    private record Leido(long fecha, long largo, BufferedImage img) {
    }

    private final Map<String, Leido> leidos = new HashMap<>();
    private final Map<String, Revision> revisiones = new HashMap<>();
    private final Set<String> conocidos = new HashSet<>();
    private Arreglo<Entrada> entradas = new Arreglo<>();
    private boolean armando; // mientras se rearma la lista, los avisos de los filtros no cuentan

    private final DefaultListModel<Entrada> modelo = new DefaultListModel<>();
    private final JList<Entrada> lista = new JList<>(modelo);
    private final JComboBox<String> carpeta = new JComboBox<>();
    private final Selector estado = new Selector("Todos", "Avisos", "Faltan", "Sin uso");
    private final JTextField buscar = new JTextField(16);
    private final JLabel resumen = new JLabel();
    private final Vista vista = new Vista();
    private final BotonRedondeado abrirPng = new BotonRedondeado("Abrir el PNG");
    private final Runnable alRecargar = this::refrescar;

    /** Abre la ventana, o la trae al frente si ya estaba abierta. */
    static void mostrar() {
        if (abierta == null) {
            abierta = new VisorSprites();
            abierta.setVisible(true);
        }
        abierta.toFront();
        abierta.requestFocus();
    }

    private VisorSprites() {
        super("Revisar los sprites");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel raiz = new JPanel(new BorderLayout(14, 12));
        raiz.setBackground(Tema.FONDO);
        raiz.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setContentPane(raiz);

        // Arriba: qué es y cómo va todo
        JPanel arriba = new JPanel();
        arriba.setOpaque(false);
        arriba.setLayout(new BoxLayout(arriba, BoxLayout.Y_AXIS));
        arriba.add(etiqueta("Revisar los sprites", Tema.TITULO, Tema.TEXTO));
        arriba.add(Box.createVerticalStrut(2));
        arriba.add(etiqueta("Todo lo de recursos/sprites/. Se actualiza solo cada vez que se guarda un PNG, así que se puede"
                + " dejar abierta mientras se edita.", Tema.PEQUENA, Tema.TEXTO_SUAVE));
        arriba.add(Box.createVerticalStrut(6));
        resumen.setFont(Tema.NORMAL);
        resumen.setForeground(Tema.TEXTO);
        arriba.add(resumen);
        raiz.add(arriba, BorderLayout.NORTH);

        // A la izquierda: los filtros y la lista
        JPanel filtros = new JPanel();
        filtros.setOpaque(false);
        filtros.setLayout(new BoxLayout(filtros, BoxLayout.Y_AXIS));
        carpeta.setFont(Tema.NORMAL);
        buscar.setFont(Tema.NORMAL);
        buscar.setToolTipText("Buscar por nombre");
        JLabel rotulo = etiqueta("Buscar por nombre:", Tema.PEQUENA, Tema.TEXTO_SUAVE);
        for (JComponent c : new JComponent[] {carpeta, estado, rotulo, buscar}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(c == estado ? c.getPreferredSize().width : Integer.MAX_VALUE,
                    c.getPreferredSize().height));
            filtros.add(c);
            filtros.add(Box.createVerticalStrut(c == rotulo ? 2 : 6));
        }
        lista.setCellRenderer(new Fila());
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setBackground(Tema.PANEL);
        lista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                elegido();
            }
        });
        JScrollPane desplazaLista = new JScrollPane(lista);
        desplazaLista.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        JPanel izquierda = new JPanel(new BorderLayout(0, 4));
        izquierda.setOpaque(false);
        izquierda.setPreferredSize(new Dimension(390, 0));
        izquierda.add(filtros, BorderLayout.NORTH);
        izquierda.add(desplazaLista, BorderLayout.CENTER);
        raiz.add(izquierda, BorderLayout.WEST);

        // Al centro: el elegido, y los botones para abrirlo
        JScrollPane desplazaVista = new JScrollPane(vista);
        desplazaVista.getVerticalScrollBar().setUnitIncrement(24);
        desplazaVista.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        BotonRedondeado abrirCarpeta = new BotonRedondeado("Abrir su carpeta");
        BotonRedondeado otraVez = new BotonRedondeado("Volver a revisar todo");
        abrirPng.addActionListener(e -> abrir(false));
        abrirCarpeta.addActionListener(e -> abrir(true));
        otraVez.addActionListener(e -> Sprites.recargar()); // avisa, y con el aviso se revisa todo
        botones.add(abrirPng);
        botones.add(abrirCarpeta);
        botones.add(otraVez);
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(desplazaVista, BorderLayout.CENTER);
        centro.add(botones, BorderLayout.SOUTH);
        raiz.add(centro, BorderLayout.CENTER);

        carpeta.addActionListener(e -> filtrar());
        estado.setAlCambiar(v -> filtrar());
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrar();
            }
        });
        Sprites.alRecargar(alRecargar);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                Sprites.quitarAviso(alRecargar);
                vista.reloj.stop();
                abierta = null;
            }
        });

        refrescar();
        setSize(1200, 780);
        setMinimumSize(new Dimension(920, 560));
        setLocationRelativeTo(null);
    }

    private static JLabel etiqueta(String texto, Font letra, Color color) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(letra);
        etiqueta.setForeground(color);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        return etiqueta;
    }

    // --- Qué hay ---

    /** Vuelve a mirar la carpeta (qué hay, qué falta y qué sobra), revisa cada uno y rearma la lista. */
    private void refrescar() {
        entradas = todas();
        revisiones.clear();
        int[] cuenta = new int[Estado.values().length];
        for (int i = 0; i < entradas.longitud(); i++) {
            Entrada e = entradas.obtener(i);
            Revision r = revisar(e);
            revisiones.put(e.nombre(), r);
            cuenta[r.estado().ordinal()]++;
        }
        Estado[] partes = {Estado.BIEN, Estado.AVISO, Estado.ERROR, Estado.FALTA};
        String[] dichos = {"bien", "con avisos", "con errores", "faltan"};
        StringBuilder texto = new StringBuilder("<html>");
        texto.append(entradas.longitud() - cuenta[Estado.SIN_USO.ordinal()]).append(" sprites: ");
        for (int i = 0; i < partes.length; i++) {
            texto.append(i == 0 ? "" : " · ").append(negrita(cuenta[partes[i].ordinal()] + " " + dichos[i], partes[i].color));
        }
        texto.append(". Además, ").append(negrita(cuenta[Estado.SIN_USO.ordinal()] + " PNG", Estado.SIN_USO.color))
                .append(" que el programa no usa.</html>");
        resumen.setText(texto.toString());
        armarCarpetas();
        filtrar();
    }

    private static String negrita(String texto, Color color) {
        return "<b style='color:" + hex(color) + "'>" + texto + "</b>";
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    /** Las ranuras del catálogo, los retratos de los pasajeros, los gestos que haya de los copilotos y los PNG sin uso. */
    private Arreglo<Entrada> todas() {
        Arreglo<Entrada> todas = new Arreglo<>();
        conocidos.clear();
        Arreglo<Sprites.Ranura> catalogo = Sprites.catalogo();
        for (int k = 0; k < catalogo.longitud(); k++) {
            Sprites.Ranura r = catalogo.obtener(k);
            todas.agregar(new Entrada(r.nombre(), r.tipo(), r.ancho(), r.alto(), r.descripcion(), r.grupo()));
            conocidos.add(r.nombre());
        }
        for (String sexo : new String[] {"mujer", "hombre"}) {
            for (int i = 1; i <= Figura.POR_SEXO; i++) {
                String nombre = String.format("%s/%s_%02d", PASAJEROS, sexo, i);
                todas.agregar(new Entrada(nombre, Sprites.Tipo.IMAGEN, 32, 32, RETRATO, PASAJEROS));
                conocidos.add(nombre);
            }
        }
        sueltos(new File(Recursos.carpeta(), "sprites"), "", todas);
        return todas;
    }

    /** Los PNG de una carpeta (y de las de adentro) que no son de ninguna ranura: los gestos de los copilotos y los sin uso. */
    private void sueltos(File dir, String prefijo, Arreglo<Entrada> todas) {
        File[] hijos = dir.listFiles();
        if (hijos == null) {
            return;
        }
        Arrays.sort(hijos);
        for (File f : hijos) {
            String archivo = f.getName();
            if (f.isDirectory()) {
                sueltos(f, prefijo + archivo + "/", todas);
            } else if (archivo.toLowerCase(Locale.ROOT).endsWith(".png")) {
                String nombre = prefijo + archivo.substring(0, archivo.length() - 4);
                if (conocidos.contains(nombre)) {
                    continue;
                }
                Entrada gesto = gestoDeCopiloto(nombre);
                todas.agregar(gesto != null ? gesto : new Entrada(nombre, null, 0, 0, "", SIN_USO));
            }
        }
    }

    /** Si el nombre es un gesto opcional de un copiloto (mayari_habla...), su entrada; si no, null. */
    private Entrada gestoDeCopiloto(String nombre) {
        for (String gesto : GESTOS) {
            String base = nombre.endsWith(gesto) ? nombre.substring(0, nombre.length() - gesto.length()) : "";
            if (base.startsWith("copiloto/") && conocidos.contains(base)) {
                return new Entrada(nombre, Sprites.Tipo.IMAGEN, 200, 200, "Gesto opcional del retrato " + base
                        + ": si está, se usa en vez del retrato mientras hace ese gesto en el vuelo.", "copiloto");
            }
        }
        return null;
    }

    /** Rearma la lista de carpetas si cambió, sin perder la elegida. */
    private void armarCarpetas() {
        Arreglo<String> grupos = new Arreglo<>();
        grupos.agregar(TODAS);
        for (int i = 0; i < entradas.longitud(); i++) {
            String g = entradas.obtener(i).grupo();
            boolean esta = false;
            for (int k = 0; k < grupos.longitud() && !esta; k++) {
                esta = grupos.obtener(k).equals(g);
            }
            if (!esta) {
                grupos.agregar(g);
            }
        }
        boolean igual = grupos.longitud() == carpeta.getItemCount();
        for (int k = 0; k < grupos.longitud() && igual; k++) {
            igual = grupos.obtener(k).equals(carpeta.getItemAt(k));
        }
        if (igual) {
            return;
        }
        Object antes = carpeta.getSelectedItem();
        armando = true;
        carpeta.removeAllItems();
        for (int k = 0; k < grupos.longitud(); k++) {
            carpeta.addItem(grupos.obtener(k));
        }
        carpeta.setSelectedItem(antes != null ? antes : TODAS);
        armando = false;
    }

    /** Llena la lista con lo que pasa los filtros, sin perder el elegido si sigue en ella. */
    private void filtrar() {
        if (armando) {
            return;
        }
        Entrada antes = lista.getSelectedValue();
        String grupo = (String) carpeta.getSelectedItem();
        String texto = buscar.getText().trim().toLowerCase(Locale.ROOT);
        int filtro = estado.getElegida();
        armando = true;
        modelo.clear();
        int elegir = -1;
        for (int i = 0; i < entradas.longitud(); i++) {
            Entrada e = entradas.obtener(i);
            Estado est = revisiones.get(e.nombre()).estado();
            boolean pasa = (grupo == null || grupo.equals(TODAS) || grupo.equals(e.grupo()))
                    && (texto.isEmpty() || e.nombre().toLowerCase(Locale.ROOT).contains(texto))
                    && switch (filtro) {
                        case 1 -> est == Estado.AVISO || est == Estado.ERROR;
                        case 2 -> est == Estado.FALTA;
                        case 3 -> est == Estado.SIN_USO;
                        default -> true;
                    };
            if (pasa) {
                if (antes != null && e.nombre().equals(antes.nombre())) {
                    elegir = modelo.size();
                }
                modelo.addElement(e);
            }
        }
        armando = false;
        if (elegir < 0 && !modelo.isEmpty()) {
            elegir = 0;
        }
        if (elegir >= 0) {
            lista.setSelectedIndex(elegir);
            lista.ensureIndexIsVisible(elegir);
        }
        elegido();
        lista.repaint();
    }

    private void elegido() {
        if (armando) {
            return;
        }
        Entrada e = lista.getSelectedValue();
        vista.mostrar(e, e == null ? null : revisiones.get(e.nombre()));
        abrirPng.setEnabled(e != null && archivo(e.nombre()).isFile());
    }

    // --- Leer y revisar ---

    private static File archivo(String nombre) {
        return new File(Recursos.carpeta(), "sprites/" + nombre + ".png");
    }

    /** Lee un PNG tal cual (aunque la apariencia no lo use); solo vuelve a leerlo si el archivo cambió. */
    private BufferedImage leer(String nombre) {
        File f = archivo(nombre);
        if (!f.isFile()) {
            leidos.remove(nombre);
            return null;
        }
        Leido leido = leidos.get(nombre);
        if (leido == null || leido.fecha() != f.lastModified() || leido.largo() != f.length()) {
            BufferedImage img;
            try {
                img = ImageIO.read(f);
            } catch (IOException | RuntimeException ex) {
                img = null; // a medio guardar, o no es un PNG
            }
            leido = new Leido(f.lastModified(), f.length(), img);
            leidos.put(nombre, leido);
        }
        return leido.img();
    }

    /** El PNG ya leído (para dibujar sin tocar el disco en cada cuadro). */
    private BufferedImage leido(String nombre) {
        Leido leido = leidos.get(nombre);
        return leido == null ? null : leido.img();
    }

    /** Lo que se nota de un sprite: si está, si se puede leer, y si su tamaño cuadra con cómo se usa. */
    private Revision revisar(Entrada e) {
        Arreglo<String> notas = new Arreglo<>();
        if (e.tipo() == null) {
            String parecido = parecido(e.nombre());
            notas.agregar(parecido != null
                    ? "El nombre solo cambia en mayúsculas o minúsculas de " + parecido + ".png: en Windows sirve, pero"
                            + " en otros sistemas no. Mejor renombrarlo."
                    : "Ninguna parte del programa busca este archivo. Si es nuevo, revisa que se llame como su ranura;"
                            + " si es de un nombre viejo, se puede borrar.");
            leer(e.nombre());
            return new Revision(Estado.SIN_USO, notas);
        }
        if (!archivo(e.nombre()).isFile()) {
            notas.agregar("No hay PNG: el programa lo dibuja con código. El archivo tiene que llamarse " + e.nombre() + ".png.");
            return new Revision(Estado.FALTA, notas);
        }
        BufferedImage img = leer(e.nombre());
        if (img == null) {
            notas.agregar("El archivo no se puede leer como imagen (¿está a medio guardar, o no es un PNG?).");
            return new Revision(Estado.ERROR, notas);
        }
        Estado estado = Estado.BIEN;
        int w = img.getWidth();
        int h = img.getHeight();
        int cuadrito = Sprites.tamanoDeCuadrito(img);
        if (transparente(img)) {
            notas.agregar("Es todo transparente: no se va a ver nada.");
            estado = Estado.AVISO;
        }
        switch (e.tipo()) {
            case MARCO -> {
                if (w < 3 || h < 3) {
                    notas.agregar("Un marco se parte en 3 × 3 trozos: necesita al menos 3 píxeles por lado.");
                    return new Revision(Estado.ERROR, notas);
                }
                if (cuadrito > 1) {
                    notas.agregar("Parece exportado a ×" + cuadrito + " (cada píxel es un cuadrito de " + cuadrito + " × "
                            + cuadrito + "). Los marcos no se reducen solos: las esquinas se verán " + cuadrito
                            + " veces más grandes. Mejor exportarlo a ×1.");
                    estado = Estado.AVISO;
                }
                notas.agregar("Cada esquina es de " + w / 3 + " × " + h / 3 + " píxeles del dibujo y se ve de "
                        + w / 3 * Tema.ESCALA_PIXEL + " × " + h / 3 * Tema.ESCALA_PIXEL + " en pantalla; el resto se estira.");
            }
            case MOSAICO -> {
                if (cuadrito > 1) {
                    notas.agregar("Parece exportado a ×" + cuadrito + ". Los mosaicos no se reducen solos: se verá "
                            + cuadrito + " veces más grande. Mejor exportarlo a ×1.");
                    estado = Estado.AVISO;
                }
                notas.agregar("Se repite con cada píxel a " + Tema.ESCALA_PIXEL + " × " + Tema.ESCALA_PIXEL
                        + " de pantalla: el borde izquierdo tiene que empatar con el derecho, y el de arriba con el de abajo.");
            }
            case FONDO -> {
                int rw = (w + cuadrito - 1) / cuadrito;
                int rh = (h + cuadrito - 1) / cuadrito;
                if (cuadrito > 1) {
                    notas.agregar("Está exportado a ×" + cuadrito + ": se reduce solo a " + rw + " × " + rh + ".");
                }
                notas.agregar(Math.max(rw, rh) <= Sprites.MAXIMO_MOSAICO
                        ? "Es pequeño (hasta " + Sprites.MAXIMO_MOSAICO + " px de lado), así que se repite como un mosaico."
                        : "Es una escena: se agranda para cubrir toda la ventana y lo que sobra se recorta por los bordes.");
            }
            case ANIMACION -> {
                BufferedImage real = cuadrito > 1 ? Sprites.aTamanoReal(img) : img;
                if (cuadrito > 1) {
                    notas.agregar("Está exportada a ×" + cuadrito + ": se reduce sola a " + real.getWidth() + " × "
                            + real.getHeight() + ".");
                }
                int lado = Sprites.anchoDeCuadro(real, e.ancho(), e.alto());
                int n = Sprites.cuadros(real, e.ancho(), e.alto());
                String dura = String.valueOf(n / (double) Sprites.CUADROS_POR_SEGUNDO).replace('.', ',').replaceAll(",0$", "");
                notas.agregar(n == 1 ? "Tiene un solo cuadro: se ve quieta. Los cuadros van uno al lado del otro, de "
                        + lado + " × " + real.getHeight() + " cada uno."
                        : n + " cuadros de " + lado + " × " + real.getHeight() + ": dura " + dura + " s a "
                                + Sprites.CUADROS_POR_SEGUNDO + " cuadros por segundo, y vuelve a empezar.");
                if (real.getWidth() % lado != 0) {
                    notas.agregar("El ancho de la tira (" + real.getWidth() + ") no es un múltiplo del de un cuadro (" + lado
                            + "): lo que sobra a la derecha no se ve. Cada cuadro tiene que tener la proporción sugerida ("
                            + e.ancho() + " × " + e.alto() + ") y el alto de la tira.");
                    estado = Estado.AVISO;
                }
            }
            case PAISAJE -> {
                if (cuadrito > 1) {
                    notas.agregar("Está exportado a ×" + cuadrito + ": se reduce solo a " + (w + cuadrito - 1) / cuadrito
                            + " × " + (h + cuadrito - 1) / cuadrito + ".");
                }
                notas.agregar("Se agranda al alto que le toca sin deformarse y se repite a lo ancho: la copia del medio va"
                        + " tal cual y las de los lados, una sí y otra no al espejo, así que los bordes no tienen que empatar.");
                if (!opaco(img)) {
                    notas.agregar("Tiene partes transparentes: por ahí se ve el degradado que el programa pinta detrás.");
                    estado = Estado.AVISO;
                }
            }
            case IMAGEN -> {
                double propia = w / (double) h;
                double sugerida = e.ancho() / (double) e.alto();
                if (Math.abs(propia - sugerida) / sugerida > TOLERANCIA) {
                    notas.agregar("La proporción no es la sugerida (" + e.ancho() + " × " + e.alto() + "): según dónde"
                            + " se use, puede verse estirado, aplastado o con espacio de sobra.");
                    estado = Estado.AVISO;
                } else if (w != e.ancho() || h != e.alto()) {
                    notas.agregar("Mide " + w + " × " + h + " y se sugiere " + e.ancho() + " × " + e.alto()
                            + "; como la proporción es la misma, se ve bien.");
                }
            }
            default -> {
            }
        }
        if (!Tema.isPixelArt() && !Sprites.esContenido(e.nombre()) && !PASAJEROS.equals(e.grupo())) {
            notas.agregar("En la apariencia clásica los sprites de la interfaz no se usan: para verlo en el programa,"
                    + " cambia a pixel art en Configuración. Aquí sí se ve.");
        }
        if (notas.longitud() == 0) {
            notas.agregar("Todo bien: está y cuadra con cómo se usa.");
        }
        return new Revision(estado, notas);
    }

    /** La ranura cuyo nombre es igual salvo por mayúsculas y minúsculas, o null. */
    private String parecido(String nombre) {
        for (String c : conocidos) {
            if (c.equalsIgnoreCase(nombre)) {
                return c;
            }
        }
        return null;
    }

    private static boolean transparente(BufferedImage img) {
        if (!img.getColorModel().hasAlpha()) {
            return false;
        }
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (img.getRGB(x, y) >>> 24 != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Indica si no tiene ni un píxel transparente ni a medias. */
    private static boolean opaco(BufferedImage img) {
        if (!img.getColorModel().hasAlpha()) {
            return true;
        }
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (img.getRGB(x, y) >>> 24 != 255) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Abre el PNG elegido con el programa de siempre para las imágenes, o su carpeta. */
    private void abrir(boolean soloCarpeta) {
        Entrada e = lista.getSelectedValue();
        if (e == null) {
            return;
        }
        File png = archivo(e.nombre());
        File destino = soloCarpeta || !png.isFile() ? png.getParentFile() : png;
        try {
            if (!destino.exists() && !destino.mkdirs()) {
                throw new IOException("no se pudo crear la carpeta");
            }
            if (!Desktop.isDesktopSupported()) {
                throw new IOException("este sistema no deja abrir archivos desde Java");
            }
            Desktop.getDesktop().open(destino);
        } catch (IOException | RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir " + destino + ": " + ex.getMessage(), "Abrir",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    // --- Dibujar ---

    /** Un fondo de cuadritos claros, para que se note lo transparente. */
    private static void ajedrez(Graphics2D g2, int x, int y, int ancho, int alto) {
        int lado = 8;
        for (int j = 0; j * lado < alto; j++) {
            for (int i = 0; i * lado < ancho; i++) {
                g2.setColor((i + j) % 2 == 0 ? Tema.PANEL : Tema.CUADRICULA);
                g2.fillRect(x + i * lado, y + j * lado, Math.min(lado, ancho - i * lado), Math.min(lado, alto - j * lado));
            }
        }
    }

    /** Dibuja una imagen agrandada sin suavizar. */
    private static void nitida(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, ancho < img.getWidth()
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(img, x, y, ancho, alto, null);
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    private static Color conAlfa(Color c, int alfa) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alfa);
    }

    /** Cada sprite en la lista: el punto de su estado, una miniatura y su nombre. */
    private final class Fila extends JComponent implements ListCellRenderer<Entrada> {

        private static final int ALTO = 34;
        private Entrada entrada;
        private boolean elegida;

        @Override
        public Component getListCellRendererComponent(JList<? extends Entrada> l, Entrada valor, int i, boolean sel,
                boolean foco) {
            entrada = valor;
            elegida = sel;
            return this;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(320, ALTO);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setColor(elegida ? Tema.PRIMARIO : Tema.PANEL);
                g2.fillRect(0, 0, getWidth(), getHeight());
                if (entrada == null) {
                    return;
                }
                Revision r = revisiones.get(entrada.nombre());
                Estado est = r == null ? Estado.FALTA : r.estado();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(elegida ? Tema.TEXTO_SOBRE_COLOR : est.color);
                g2.fillOval(9, ALTO / 2 - 5, 10, 10);
                if (elegida) {
                    g2.setColor(est.color);
                    g2.fillOval(11, ALTO / 2 - 3, 6, 6);
                }
                // La miniatura, en una cajita de 26 × 26
                int lado = 26;
                int mx = 26;
                int my = (ALTO - lado) / 2;
                BufferedImage img = leido(entrada.nombre());
                if (img != null && entrada.tipo() == Sprites.Tipo.ANIMACION) {
                    img = Sprites.cuadro(img, entrada.ancho(), entrada.alto(), 0); // de una tira, el primer cuadro
                }
                if (img != null) {
                    ajedrez(g2, mx, my, lado, lado);
                    double f = Math.min(lado / (double) img.getWidth(), lado / (double) img.getHeight());
                    int w = Math.max(1, (int) Math.round(img.getWidth() * f));
                    int h = Math.max(1, (int) Math.round(img.getHeight() * f));
                    nitida(g2, img, mx + (lado - w) / 2, my + (lado - h) / 2, w, h);
                } else {
                    g2.setColor(elegida ? conAlfa(Tema.TEXTO_SOBRE_COLOR, 120) : Tema.BORDE);
                    g2.drawRect(mx, my, lado - 1, lado - 1);
                }
                g2.setFont(Tema.NORMAL);
                g2.setColor(elegida ? Tema.TEXTO_SOBRE_COLOR : est == Estado.FALTA ? Tema.TEXTO_SUAVE : Tema.TEXTO);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(entrada.nombre(), mx + lado + 10, (ALTO - fm.getHeight()) / 2 + fm.getAscent());
            } finally {
                g2.dispose();
            }
        }
    }

    /** El sprite elegido: sus datos, lo que se notó, el archivo agrandado y cómo queda según su tipo. */
    private final class Vista extends JComponent {

        private static final int MARGEN = 18;
        /** Mientras se ve una animación, la redibuja a su ritmo. */
        final Timer reloj = new Timer(1000 / Sprites.CUADROS_POR_SEGUNDO, e -> repaint());
        private final long inicio = System.nanoTime();
        private Entrada entrada;
        private Revision revision;
        private int altoUsado = 400;
        private BufferedImage tiraReal;   // la animación elegida, a su tamaño real (se reduce una sola vez)
        private BufferedImage tiraLeida;  // de qué archivo leído salió tiraReal

        void mostrar(Entrada e, Revision r) {
            entrada = e;
            revision = r;
            if (e != null && e.tipo() == Sprites.Tipo.ANIMACION && archivo(e.nombre()).isFile()) {
                reloj.start();
            } else {
                reloj.stop();
            }
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(560, altoUsado);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setColor(Tema.PANEL);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int alto = pintar(g2, getWidth());
                if (alto != altoUsado) {
                    altoUsado = alto;
                    SwingUtilities.invokeLater(this::revalidate);
                }
            } finally {
                g2.dispose();
            }
        }

        /** Dibuja todo y devuelve hasta dónde llegó. */
        private int pintar(Graphics2D g2, int ancho) {
            int x = MARGEN;
            int util = Math.max(240, ancho - 2 * MARGEN);
            if (entrada == null || revision == null) {
                return parrafo(g2, "Elige un sprite de la lista.", Tema.NORMAL, Tema.TEXTO_SUAVE, x, MARGEN, util) + MARGEN;
            }
            // El nombre y su estado
            g2.setFont(Tema.SUBTITULO);
            FontMetrics fm = g2.getFontMetrics();
            int y = MARGEN;
            g2.setColor(Tema.TEXTO);
            g2.drawString(entrada.nombre(), x, y + fm.getAscent());
            int px = x + fm.stringWidth(entrada.nombre()) + 12;
            g2.setFont(Tema.PEQUENA_NEGRITA);
            FontMetrics fp = g2.getFontMetrics();
            int pw = fp.stringWidth(revision.estado().texto) + 16;
            int ph = fp.getHeight() + 4;
            int py = y + (fm.getHeight() - ph) / 2;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(revision.estado().color);
            g2.fillRoundRect(px, py, pw, ph, ph, ph);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g2.setColor(Tema.TEXTO_SOBRE_COLOR);
            g2.drawString(revision.estado().texto, px + 8, py + 2 + fp.getAscent());
            y += fm.getHeight() + 2;

            // Dónde está y qué tamaño tiene
            BufferedImage img = leido(entrada.nombre());
            StringBuilder datos = new StringBuilder("recursos/sprites/" + entrada.nombre() + ".png");
            if (entrada.tipo() != null) {
                datos.append(" · ").append(entrada.tipo()).append(" · sugerido ").append(entrada.ancho()).append(" × ")
                        .append(entrada.alto());
            }
            if (img != null) {
                datos.append(" · el PNG mide ").append(img.getWidth()).append(" × ").append(img.getHeight());
            }
            y = parrafo(g2, datos.toString(), Tema.PEQUENA, Tema.TEXTO_SUAVE, x, y, util) + 8;
            for (int i = 0; i < revision.notas().longitud(); i++) {
                g2.setColor(revision.estado().color);
                g2.fillRect(x, y + 7, 6, 6);
                y = parrafo(g2, revision.notas().obtener(i), Tema.NORMAL, Tema.TEXTO, x + 14, y, util - 14) + 2;
            }
            if (!entrada.descripcion().isEmpty()) {
                y = parrafo(g2, entrada.descripcion(), Tema.PEQUENA, Tema.TEXTO_SUAVE, x, y + 6, util);
            }
            if (img == null) {
                return y + MARGEN;
            }

            // El archivo, agrandado (en los marcos, con los nueve trozos marcados)
            int aumento = Math.max(1, Math.min(8, Math.min(util, 360) / Math.max(img.getWidth(), img.getHeight())));
            int w = img.getWidth() * aumento;
            int h = img.getHeight() * aumento;
            if (w > util) {
                h = (int) Math.round(h * util / (double) w);
                w = util;
            }
            y = subtitulo(g2, aumento > 1 ? "El archivo, a ×" + aumento : "El archivo", x, y + 16);
            ajedrez(g2, x, y, w, h);
            nitida(g2, img, x, y, w, h);
            if (entrada.tipo() == Sprites.Tipo.MARCO && img.getWidth() >= 3 && img.getHeight() >= 3) {
                g2.setColor(conAlfa(Tema.PELIGRO, 170));
                int tx = img.getWidth() / 3 * aumento;
                int ty = img.getHeight() / 3 * aumento;
                g2.drawLine(x + tx, y, x + tx, y + h - 1);
                g2.drawLine(x + w - tx, y, x + w - tx, y + h - 1);
                g2.drawLine(x, y + ty, x + w - 1, y + ty);
                g2.drawLine(x, y + h - ty, x + w - 1, y + h - ty);
            }
            y += h;
            if (entrada.tipo() == null) {
                return y + MARGEN;
            }

            // Cómo queda donde se usa
            y = subtitulo(g2, "Cómo se ve", x, y + 20);
            if (PASAJEROS.equals(entrada.grupo())) {
                y = retratos(g2, img, x, y);
            } else {
                y = switch (entrada.tipo()) {
                    case MARCO -> marcos(g2, img, x, y, util);
                    case MOSAICO -> mosaicos(g2, img, x, y, util);
                    case FONDO -> fondos(g2, Sprites.aTamanoReal(img), x, y, util);
                    case ANIMACION -> animaciones(g2, img, x, y, util);
                    case PAISAJE -> paisajes(g2, Sprites.aTamanoReal(img), x, y, util);
                    default -> imagenes(g2, img, x, y, util);
                };
            }
            return y + MARGEN;
        }

        /** Los marcos a tres tamaños, con un texto encima, sobre fondo claro y oscuro. */
        private int marcos(Graphics2D g2, BufferedImage img, int x, int y, int util) {
            int ancho3 = Math.min(util - 24, 460);
            for (Color fondo : new Color[] {Tema.FONDO, Tema.JUEGO_FONDO}) {
                int alto = 12 + 120 + 12 + 64 + 12;
                tira(g2, x, y, util, alto, fondo);
                Shape antes = g2.getClip();
                g2.clipRect(x, y, util, alto);
                marcoConTexto(g2, img, x + 12, y + 12 + 38, 150, 44);
                marcoConTexto(g2, img, x + 12 + 150 + 16, y + 12, 260, 120);
                marcoConTexto(g2, img, x + 12, y + 12 + 120 + 12, ancho3, 64);
                g2.setClip(antes);
                y += alto + 8;
            }
            return parrafo(g2, "El texto va claro u oscuro según el centro del marco, como en el programa.", Tema.PEQUENA,
                    Tema.TEXTO_SUAVE, x, y, util);
        }

        private void marcoConTexto(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
            Sprites.marco(g2, img, x, y, ancho, alto);
            g2.setFont(Tema.NEGRITA);
            FontMetrics fm = g2.getFontMetrics();
            String texto = "Texto de prueba";
            g2.setColor(Sprites.esOscuro(img) ? Tema.JUEGO_TEXTO : Tema.TEXTO);
            g2.drawString(texto, x + (ancho - fm.stringWidth(texto)) / 2, y + (alto - fm.getHeight()) / 2 + fm.getAscent());
        }

        /** El mosaico cubriendo una franja, sobre fondo claro y oscuro (por si tiene partes transparentes). */
        private int mosaicos(Graphics2D g2, BufferedImage img, int x, int y, int util) {
            for (Color fondo : new Color[] {Tema.FONDO, Tema.JUEGO_FONDO}) {
                tira(g2, x, y, util, 140, fondo);
                Sprites.mosaico(g2, img, x + 12, y + 12, util - 24, 116);
                y += 148;
            }
            return y;
        }

        /** El fondo en una ventana ancha y en una angosta, como en el programa (repetido o cubriendo). */
        private int fondos(Graphics2D g2, BufferedImage real, int x, int y, int util) {
            int w1 = Math.min(util, 440);
            int h1 = w1 * 9 / 16;
            int w2 = h1 * 3 / 4;
            boolean alLado = w1 + 16 + w2 <= util;
            y = ventana(g2, real, x, y, w1, h1, "Una ventana ancha (16:9)");
            if (alLado) {
                y -= h1 + 22;
                return ventana(g2, real, x + w1 + 16, y, w2, h1, "Una angosta");
            }
            return ventana(g2, real, x, y + 8, w2, h1, "Una angosta");
        }

        /** La animación pasando, en una ventana ancha y en una angosta, como en el programa. */
        private int animaciones(Graphics2D g2, BufferedImage img, int x, int y, int util) {
            if (tiraLeida != img) {
                tiraLeida = img;
                tiraReal = Sprites.aTamanoReal(img);
            }
            double segundos = (System.nanoTime() - inicio) / 1e9;
            BufferedImage cuadro = Sprites.cuadro(tiraReal, entrada.ancho(), entrada.alto(), segundos);
            int n = Sprites.cuadros(tiraReal, entrada.ancho(), entrada.alto());
            int k = (int) Math.floorMod((long) Math.floor(segundos * Sprites.CUADROS_POR_SEGUNDO), (long) n);
            int w1 = Math.min(util, 440);
            int h1 = w1 * 9 / 16;
            int w2 = h1 * 3 / 4;
            boolean alLado = w1 + 16 + w2 <= util;
            int abajo = ventana(g2, cuadro, x, y, w1, h1, "Una ventana ancha (16:9) · cuadro " + (k + 1) + " de " + n);
            if (alLado) {
                ventana(g2, cuadro, x + w1 + 16, y, w2, h1, "Una angosta");
            } else {
                abajo = ventana(g2, cuadro, x, abajo + 8, w2, h1, "Una angosta");
            }
            return parrafo(g2, "Centrada; si sobra a lo alto, se recorta igual arriba y abajo (en el menú, solo abajo).",
                    Tema.PEQUENA, Tema.TEXTO_SUAVE, x, abajo + 4, util);
        }

        /** El paisaje repetido a lo ancho, a dos altos, como en el vuelo. */
        private int paisajes(Graphics2D g2, BufferedImage real, int x, int y, int util) {
            for (int alto : new int[] {110, 190}) {
                ajedrez(g2, x, y, util, alto);
                Shape antes = g2.getClip();
                g2.clipRect(x, y, util, alto);
                Sprites.paisaje(g2, real, x, y, util, alto, 0, 0);
                g2.setClip(antes);
                g2.setColor(Tema.BORDE);
                g2.drawRect(x, y, util - 1, alto - 1);
                y += alto + 8;
            }
            return parrafo(g2, "A dos altos: la copia del medio va tal cual y las de los lados, una sí y otra no al espejo."
                    + " En el vuelo, el cielo llega hasta el horizonte y la tierra va con su borde de abajo al pie de la"
                    + " ventana (lo que sube del horizonte se recorta).", Tema.PEQUENA, Tema.TEXTO_SUAVE, x, y, util);
        }

        private int ventana(Graphics2D g2, BufferedImage real, int x, int y, int ancho, int alto, String rotulo) {
            ajedrez(g2, x, y, ancho, alto);
            Shape antes = g2.getClip();
            g2.clipRect(x, y, ancho, alto);
            if (entrada.tipo() == Sprites.Tipo.ANIMACION) {
                Sprites.llenar(g2, real, x, y, ancho, alto, 0.5);
            } else {
                Sprites.fondo(g2, real, x, y, ancho, alto);
            }
            g2.setClip(antes);
            g2.setColor(Tema.BORDE);
            g2.drawRect(x, y, ancho - 1, alto - 1);
            return parrafo(g2, rotulo, Tema.PEQUENA, Tema.TEXTO_SUAVE, x, y + alto + 4, ancho);
        }

        /** La imagen a 1, 2 y 3 veces su alto sugerido (con su propia proporción), sobre fondo claro y oscuro. */
        private int imagenes(Graphics2D g2, BufferedImage img, int x, int y, int util) {
            double proporcion = img.getWidth() / (double) img.getHeight();
            int veces = 3;
            while (veces > 1 && anchoDe(veces, proporcion) > util - 24) {
                veces--;
            }
            int altoMax = entrada.alto() * veces;
            double reduce = Math.min(1, (util - 24) / (double) anchoDe(veces, proporcion)); // las muy grandes, que no caben
            int alto = (int) Math.round(altoMax * reduce) + 24 + 16;
            for (Color fondo : new Color[] {Tema.FONDO, Tema.JUEGO_FONDO}) {
                tira(g2, x, y, util, alto, fondo);
                int cx = x + 12;
                for (int k = 1; k <= veces; k++) {
                    int h = (int) Math.round(entrada.alto() * k * reduce);
                    int w = (int) Math.round(h * proporcion);
                    nitida(g2, img, cx, y + 12 + (int) Math.round(altoMax * reduce) - h, w, h);
                    g2.setFont(Tema.DIMINUTA);
                    g2.setColor(fondo == Tema.FONDO ? Tema.TEXTO_SUAVE : Tema.JUEGO_TEXTO_SUAVE);
                    g2.drawString("×" + k, cx, y + alto - 8);
                    cx += w + 16;
                }
                y += alto + 8;
            }
            return parrafo(g2, "A 1, 2 y 3 veces el alto sugerido, con la proporción del archivo.", Tema.PEQUENA,
                    Tema.TEXTO_SUAVE, x, y, util);
        }

        private int anchoDe(int veces, double proporcion) {
            int total = 0;
            for (int k = 1; k <= veces; k++) {
                total += (int) Math.round(entrada.alto() * k * proporcion) + 16;
            }
            return total;
        }

        /** El retrato recortado en un círculo, con el aro de cada prioridad, a 24, 32 y 64 px. */
        private int retratos(Graphics2D g2, BufferedImage img, int x, int y) {
            int[] lados = {24, 32, 64};
            Color[] aros = {Tema.ACENTO, Tema.PRIMARIO, Tema.PUESTO_BLOQUEADO};
            int alto = 64 + 24;
            for (Color fondo : new Color[] {Tema.FONDO, Tema.JUEGO_FONDO}) {
                tira(g2, x, y, 3 * (24 + 32 + 64 + 3 * 14) + 24, alto, fondo);
                int cx = x + 12;
                for (Color aro : aros) {
                    for (int lado : lados) {
                        int cy = y + 12 + 64 - lado;
                        Shape antes = g2.getClip();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(conAlfa(aro, 70));
                        g2.fillOval(cx, cy, lado, lado);
                        g2.clip(new Ellipse2D.Double(cx, cy, lado, lado));
                        nitida(g2, img, cx, cy, lado, lado);
                        g2.setClip(antes);
                        g2.setColor(aro);
                        g2.setStroke(new BasicStroke(2f));
                        g2.drawOval(cx, cy, lado - 1, lado - 1);
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                        cx += lado + 14;
                    }
                }
                y += alto + 8;
            }
            return parrafo(g2, "Con el aro de cada prioridad, a 24, 32 y 64 px (el asiento, la fila y la ventanilla).",
                    Tema.PEQUENA, Tema.TEXTO_SUAVE, x, y, 520);
        }

        /** Un fondo con borde donde se muestra algo. */
        private void tira(Graphics2D g2, int x, int y, int ancho, int alto, Color fondo) {
            g2.setColor(fondo);
            g2.fillRect(x, y, ancho, alto);
            g2.setColor(Tema.BORDE);
            g2.drawRect(x, y, ancho - 1, alto - 1);
        }

        private int subtitulo(Graphics2D g2, String texto, int x, int y) {
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.TEXTO);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(texto, x, y + fm.getAscent());
            return y + fm.getHeight() + 6;
        }

        /** Escribe un texto partido en renglones que quepan en el ancho; devuelve la y de abajo. */
        private int parrafo(Graphics2D g2, String texto, Font letra, Color color, int x, int y, int ancho) {
            g2.setFont(letra);
            g2.setColor(color);
            FontMetrics fm = g2.getFontMetrics();
            StringBuilder renglon = new StringBuilder();
            for (String palabra : texto.split(" ")) {
                String prueba = renglon.length() == 0 ? palabra : renglon + " " + palabra;
                if (fm.stringWidth(prueba) > ancho && renglon.length() > 0) {
                    g2.drawString(renglon.toString(), x, y + fm.getAscent());
                    y += fm.getHeight();
                    renglon = new StringBuilder(palabra);
                } else {
                    renglon = new StringBuilder(prueba);
                }
            }
            if (renglon.length() > 0) {
                g2.drawString(renglon.toString(), x, y + fm.getAscent());
                y += fm.getHeight();
            }
            return y;
        }
    }
}
