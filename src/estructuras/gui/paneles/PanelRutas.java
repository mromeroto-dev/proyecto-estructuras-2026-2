package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.datos.Grafo.Arista;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloRutas;
import estructuras.simulacion.ModuloRutas.Cierre;
import estructuras.simulacion.Simulador;
import java.awt.GridLayout;
import java.util.Random;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 * Panel de las rutas (grafo ponderado sobre un mapa): aquí se elige a dónde
 * va el vuelo. Al hacer clic en un aeropuerto, Dijkstra busca el camino más
 * corto en horas desde Bogotá, contando una hora por escala, y esa es la ruta.
 *
 * Las rutas cerradas obligan a ir por otro lado. En el modo historia, cada
 * jornada amanece con algunas cerradas; en el modo libre se cierran y se
 * abren con un clic en la ruta, o con los botones.
 */
public class PanelRutas extends PanelModulo {

    /** Cuántas rutas cierra «Cerrar rutas al azar» en el modo libre. */
    private static final int AL_AZAR = 3;

    /** El grafo de rutas al que llaman los botones. */
    private final ModuloRutas rutas;
    /** El modo historia: el destino solo se elige en su etapa, y las rutas cerradas son las del día. */
    private final Historia historia;
    /** El lienzo, para animar Dijkstra y moverse por el mapa. */
    private final LienzoRutas dibujo;
    private final Random azar = new Random();

    /**
     * Crea la pantalla de rutas con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen las rutas, los destinos, los asientos y la historia)
     */
    public PanelRutas(Simulador simulador) {
        super(simulador, "Rutas",
                "Grafo ponderado: cada ruta directa pesa sus horas de vuelo. Dijkstra busca la ruta más corta desde Bogotá.",
                new LienzoRutas(simulador.getRutas()));

        rutas = simulador.getRutas();
        historia = simulador.getHistoria();
        dibujo = (LienzoRutas) lienzo;

        agregarTitulo("Destino");
        agregarBoton("Buscar destino", () -> {
            String ciudad = JOptionPane.showInputDialog(this, "Ciudad (con o sin tildes):", "Buscar destino",
                    JOptionPane.QUESTION_MESSAGE);
            if (ciudad != null && !ciudad.isBlank()) {
                Destino d = rutas.getDestinos().buscar(ciudad.trim());
                if (d == null) {
                    throw new IllegalArgumentException("«" + ciudad.trim() + "» no está en el catálogo (agrégalo en Destinos)");
                }
                dibujo.mostrar(d);
                elegir(d);
            }
        });
        agregarBoton("Ver todo el mapa", dibujo::verTodo);
        agregarBoton("Repetir Dijkstra", () -> {
            dibujo.animarDijkstra();
            mostrarMensaje("Dijkstra deja listo primero a Bogotá (0 h) y, cada vez, al que tiene menos horas de los que faltan;"
                    + " desde él mira a sus vecinos por las rutas abiertas. La tabla de la derecha va en ese orden.");
        });
        agregarDato(this::resumenRuta);

        agregarTitulo("Rutas cerradas");
        agregarDato(this::resumenCierres);
        soloEnModoLibre(() -> {
            agregarBoton("Cerrar una ruta", this::cerrarUna);
            agregarBoton("Cerrar " + AL_AZAR + " al azar", () -> {
                int n = rutas.cerrarAlAzar(AL_AZAR, azar);
                dibujo.animarDijkstra();
                mostrarMensaje("Se cerraron " + n + " rutas (todas las demás se abrieron): " + lista(rutas.getCierres())
                        + ". " + textoRuta());
            });
            agregarBoton("Abrir todas", () -> {
                rutas.abrirTodas();
                dibujo.animarDijkstra();
                mostrarMensaje("Todas las rutas están abiertas. " + textoRuta());
            });
            agregarDato(() -> "<html>También puedes hacer clic en una ruta del mapa para cerrarla o abrirla.</html>");
        });

        agregarBotonHistoria("Elegir y seguir →", () -> {
            historia.confirmarDestino();
            irA("Pista");
        });

        dibujo.alHacerClic(d -> ejecutar(() -> elegir(d)), a -> ejecutar(() -> tocarRuta(a)));
        rutas.alCambiar(lienzo::repaint);
        rutas.getDestinos().alCambiar(lienzo::repaint);
        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.DESTINO) {
                dibujo.animarDijkstra();
                Arreglo<Cierre> cierres = rutas.getCierres();
                mostrarMensaje("Jornada " + historia.getNumero() + " de " + Historia.JORNADAS + ": "
                        + (cierres.esVacio() ? "todas las rutas están abiertas." : "amanecieron cerradas " + lista(cierres) + ".")
                        + " Elige a dónde va el vuelo y pulsa «Elegir y seguir».");
            }
        });
    }

    /** Deja un aeropuerto como destino del vuelo, con la ruta más corta, si se puede cambiar ahora. */
    private void elegir(Destino d) {
        if (d.equals(ModuloRutas.ORIGEN)) {
            mostrarMensaje("Bogotá es el origen: de aquí salen todos los vuelos. Haz clic en otro aeropuerto.");
            return;
        }
        if (historia.destinoBloqueado()) {
            Ruta r = rutas.rutaA(d);
            mostrarMensaje(d + (r == null ? ": no hay cómo llegar hoy." : ": " + r + ", " + Dinero.decimal(r.horasTotales())
                    + " h.") + " El destino de hoy ya está elegido: " + rutas.getDestinos().getDestino().ciudad() + ".");
            return;
        }
        Ruta ruta = rutas.elegirDestino(d.ciudad());
        simulador.getAsientos().ponerPreciosDe(d);
        dibujo.animarDijkstra();
        mostrarMensaje(d + " es el destino, con sus precios de referencia. " + textoRuta(ruta));
    }

    /** Un clic en una ruta: en el modo libre la cierra o la abre; en la historia, solo dice cómo está. */
    private void tocarRuta(Arista<Destino> a) {
        String nombre = a.getA().ciudad() + " – " + a.getB().ciudad();
        if (historia.isActiva()) {
            Cierre c = rutas.cierreDe(a.getA(), a.getB());
            mostrarMensaje(nombre + ": " + Dinero.decimal(a.getPeso()) + " h. " + (c == null ? "Está abierta."
                    : "Hoy está cerrada" + (c.motivo().isEmpty() ? "." : " " + c.motivo() + "."))
                    + " En la historia, las rutas cerradas son las del día.");
            return;
        }
        if (a.isCerrada()) {
            rutas.abrir(a.getA().ciudad(), a.getB().ciudad());
            dibujo.animarDijkstra();
            mostrarMensaje("Se abrió " + nombre + ". " + textoRuta());
        } else {
            rutas.cerrar(a.getA().ciudad(), a.getB().ciudad(), "");
            dibujo.animarDijkstra();
            mostrarMensaje("Se cerró " + nombre + ": Dijkstra ya no pasa por ahí. " + textoRuta());
        }
    }

    /** Pide las dos ciudades de una ruta y la cierra, con un motivo opcional. */
    private void cerrarUna() {
        Arreglo<Destino> vertices = rutas.getGrafo().vertices();
        String[] nombres = new String[vertices.longitud()];
        for (int i = 0; i < nombres.length; i++) {
            nombres[i] = vertices.obtener(i).ciudad();
        }
        java.util.Arrays.sort(nombres, (x, y) -> Destino.normalizar(x).compareTo(Destino.normalizar(y)));
        JComboBox<String> a = combo(nombres);
        JComboBox<String> b = combo(nombres);
        a.setSelectedItem(ModuloRutas.ORIGEN.ciudad());
        b.setSelectedItem(rutas.getDestinos().getDestino().ciudad());
        JComboBox<String> motivo = combo(new String[] {"", "por una tormenta", "por una huelga de controladores aéreos",
            "por ceniza volcánica", "porque cerraron el espacio aéreo"});
        motivo.setEditable(true);
        JPanel formulario = new JPanel(new GridLayout(3, 2, 8, 6));
        fila(formulario, "Desde", a);
        fila(formulario, "Hasta", b);
        fila(formulario, "Motivo (opcional)", motivo);
        int respuesta = JOptionPane.showConfirmDialog(this, formulario, "Cerrar una ruta", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (respuesta != JOptionPane.OK_OPTION) {
            return;
        }
        Object m = motivo.getSelectedItem();
        Cierre c = rutas.cerrar((String) a.getSelectedItem(), (String) b.getSelectedItem(), m == null ? "" : m.toString());
        dibujo.animarDijkstra();
        mostrarMensaje("Se cerró " + c + ". " + textoRuta());
    }

    // --- Textos ---

    private String textoRuta() {
        return textoRuta(rutas.getRuta());
    }

    private String textoRuta(Ruta r) {
        Destino d = rutas.getDestinos().getDestino();
        if (r == null) {
            return rutas.sinCamino(d) + ".";
        }
        return "Ruta a " + d.ciudad() + ": " + r + (r.esDirecta() ? ", directo" : ", " + r.escalas()
                + (r.escalas() == 1 ? " escala" : " escalas")) + ", " + Dinero.decimal(r.horasTotales()) + " h.";
    }

    private String resumenRuta() {
        Ruta r = rutas.getRuta();
        if (r == null) {
            return "<html><font color='" + hex(Tema.PELIGRO) + "'>Sin camino a " + rutas.getDestinos().getDestino().ciudad()
                    + "</font></html>";
        }
        return "<html>Ruta: <b>" + r.codigos() + "</b><br>" + (r.esDirecta() ? "Directo" : r.escalas()
                + (r.escalas() == 1 ? " escala" : " escalas")) + " · " + Dinero.numero(r.kmTotal()) + " km · <b>"
                + Dinero.decimal(r.horasTotales()) + " h</b></html>";
    }

    private String resumenCierres() {
        Arreglo<Cierre> cierres = rutas.getCierres();
        if (cierres.esVacio()) {
            return "<html>Ninguna: todas las rutas están abiertas.</html>";
        }
        StringBuilder sb = new StringBuilder("<html>");
        for (int k = 0; k < cierres.longitud(); k++) {
            Cierre c = cierres.obtener(k);
            sb.append(k == 0 ? "" : "<br>").append("✕ ").append(c.a().codigo()).append(" – ").append(c.b().codigo());
            if (!c.motivo().isEmpty()) {
                sb.append(" <font color='").append(hex(Tema.TEXTO_SUAVE)).append("'>").append(c.motivo()).append("</font>");
            }
        }
        return sb.append("</html>").toString();
    }

    private static String lista(Arreglo<Cierre> cierres) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < cierres.longitud(); k++) {
            sb.append(k == 0 ? "" : k == cierres.longitud() - 1 ? " y " : "; ").append(cierres.obtener(k));
        }
        return sb.toString();
    }

    private static String hex(java.awt.Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static JComboBox<String> combo(String[] opciones) {
        JComboBox<String> combo = new JComboBox<>(opciones);
        combo.setFont(Tema.NORMAL);
        return combo;
    }

    private static void fila(JPanel formulario, String texto, java.awt.Component campo) {
        JLabel etiqueta = new JLabel(texto + ":");
        etiqueta.setFont(Tema.NORMAL);
        formulario.add(etiqueta);
        formulario.add(campo);
    }
}
