package estructuras.gui.paneles;

import estructuras.datos.ArbolAVL.Rotacion;
import estructuras.modelo.Destino;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.ModuloDestinos.Averia;
import estructuras.simulacion.Simulador;
import java.util.Random;
import javax.swing.JOptionPane;
import javax.swing.Timer;

/**
 * Panel del índice de destinos (árbol AVL): se elige un nodo con un clic y se
 * rota a la izquierda o a la derecha; la columna dice hacia dónde conviene
 * rotar el nodo elegido. El técnico equilibra lo que falte de a una rotación
 * (simple o doble), y se ve cada una. También se desordena una rama al azar
 * para verla degenerarse: primero se ve todo el índice y luego la cámara se
 * acerca a la rama, y ahí ya se puede rotar.
 */
public class PanelIndice extends PanelModulo {

    /** Cada cuánto hace el técnico una rotación, en ms (cada una se anima). */
    private static final int PASO_TECNICO = 450;

    /** Los destinos, con el índice que se rota. */
    private final ModuloDestinos destinos;
    /** El lienzo, para saber qué nodo está elegido y marcar las rotaciones. */
    private final LienzoIndice dibujo;
    /** Hace los pasos del técnico, de a uno, para que cada rotación se vea. */
    private final Timer tecnico = new Timer(PASO_TECNICO, e -> ejecutar(this::pasoDelTecnico));
    /** Cuántas rotaciones lleva el técnico en esta llamada (para el mensaje final). */
    private int rotacionesDelTecnico;
    /** Para desordenar una rama. */
    private final Random azar = new Random();

    /**
     * Crea la pantalla del índice con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen los destinos)
     */
    public PanelIndice(Simulador simulador) {
        super(simulador, "Índice",
                "Árbol AVL: el índice de destinos por nombre de ciudad se mantiene equilibrado con rotaciones.",
                new LienzoIndice(simulador.getDestinos()));

        destinos = simulador.getDestinos();
        dibujo = (LienzoIndice) lienzo;

        agregarTitulo("Rotar");
        agregarDato(() -> {
            Destino d = dibujo.getElegido();
            return d == null ? "<html>Haz clic en un nodo del árbol (de cerca).</html>"
                    : "<html>Elegido: <b>" + d.ciudad() + "</b> (factor " + destinos.getIndice().factorEquilibrio(d)
                            + ")<br>" + LienzoIndice.consejo(destinos.getIndice(), d) + "</html>";
        });
        agregarBoton("Rotar a la izquierda", () -> rotarElegido(true));
        agregarBoton("Rotar a la derecha", () -> rotarElegido(false));
        agregarDato(() -> "<html>A la izquierda sube su hijo derecho; a la derecha, su hijo izquierdo.</html>");
        agregarBoton("Acercar al problema", () -> {
            if (!destinos.indiceEquilibrado()) {
                dibujo.acercar();
            } else {
                mostrarMensaje("El índice está equilibrado: no hay ningún problema que ver de cerca.");
            }
        });
        agregarBoton("Ver todo el índice", dibujo::verTodo);

        agregarTitulo("El índice");
        agregarDato(() -> "<html>Altura <b>" + destinos.getIndice().altura() + "</b> (lo mínimo: "
                + destinos.alturaMinima() + ")<br>Rotaciones a mano: " + destinos.getRotacionesAMano()
                + (destinos.getAveria() == null ? "" : "<br>Rama cargada " + destinos.getAveria() + " ("
                        + destinos.getZonaAveriada().longitud() + " destinos)") + "</html>");
        agregarBoton("Buscar ciudad", () -> {
            String ciudad = JOptionPane.showInputDialog(this, "Ciudad (con o sin tildes):", "Buscar en el índice",
                    JOptionPane.QUESTION_MESSAGE);
            if (ciudad != null && !ciudad.isBlank()) {
                buscar(ciudad.trim());
            }
        });

        agregarTitulo("Averiar el índice");
        agregarBoton("Desordenar una rama", this::desordenar);
        agregarBoton("Dejarlo equilibrado", () -> {
            detenerTecnico();
            destinos.recargarIndice();
            dibujo.verTodo();
            mostrarMensaje("Se cargaron en orden alfabético con el equilibrio automático: el AVL rotó mientras tanto"
                    + " y quedó con altura " + destinos.getIndice().altura() + ".");
        });
        agregarTitulo("El técnico");
        agregarBoton("Un paso del técnico", () -> {
            detenerTecnico();
            Rotacion<Destino> r = destinos.pasoDelTecnico();
            mostrarPaso(r);
        });
        agregarBoton("Equilibrar todo", () -> empezarTecnico());

        dibujo.alHacerClic(d -> {
            refrescarDatos();
            if (d != null) {
                mostrarMensaje(d.ciudad() + " (factor " + destinos.getIndice().factorEquilibrio(d) + "): "
                        + LienzoIndice.consejo(destinos.getIndice(), d));
            }
        }, (d, aLaIzquierda) -> ejecutar(() -> rotar(d, aLaIzquierda)));
        dibujo.setPuedeRotar(() -> !tecnico.isRunning());
        destinos.alCambiar(this::refrescarDatos); // Destinos también cambia el índice
    }

    // --- Rotar a mano ---

    private void rotarElegido(boolean aLaIzquierda) {
        Destino d = dibujo.getElegido();
        if (d == null) {
            throw new IllegalStateException("Primero haz clic en un nodo del árbol");
        }
        rotar(d, aLaIzquierda);
    }

    private void rotar(Destino d, boolean aLaIzquierda) {
        if (tecnico.isRunning()) {
            throw new IllegalStateException("El técnico está trabajando en el índice");
        }
        if (!dibujo.listoParaEditar()) {
            throw new IllegalStateException(dibujo.estaLejos()
                    ? "Primero acércate a la rama dañada: pulsa «Acercar al problema»"
                    : "Espera a que la cámara termine de moverse");
        }
        Rotacion<Destino> r = destinos.rotar(d.ciudad(), aLaIzquierda);
        dibujo.rotado(r);
        String hecho = "Rotación " + r.tipo() + " en " + d.ciudad() + ": subió "
                + (aLaIzquierda ? "su hijo derecho" : "su hijo izquierdo") + ". Altura: " + destinos.getIndice().altura() + ".";
        mostrarMensaje(hecho + (destinos.indiceEquilibrado() ? " Ya está equilibrado." : ""));
    }

    // --- El técnico ---

    private void empezarTecnico() {
        dibujo.limpiar();
        rotacionesDelTecnico = 0;
        tecnico.start();
    }

    private void detenerTecnico() {
        tecnico.stop();
    }

    private void pasoDelTecnico() {
        Rotacion<Destino> r = destinos.pasoDelTecnico();
        if (r == null) {
            tecnico.stop();
            mostrarMensaje("El técnico terminó: " + rotacionesDelTecnico + " rotaciones. El índice quedó con altura "
                    + destinos.getIndice().altura() + " y el equilibrio automático encendido.");
            return;
        }
        rotacionesDelTecnico += r.tipo().rotaciones();
        mostrarPaso(r);
    }

    private void mostrarPaso(Rotacion<Destino> r) {
        if (r == null) {
            mostrarMensaje("El índice ya está equilibrado: no falta ninguna rotación (el equilibrio automático quedó encendido).");
            return;
        }
        dibujo.rotado(r);
        mostrarMensaje("Técnico: rotación " + r.tipo() + " en " + r.dato().ciudad() + ", el nodo desequilibrado más"
                + " profundo. Altura: " + destinos.getIndice().altura() + ".");
    }

    // --- Desordenar y buscar ---

    /** Avería al azar una rama de 5 a 9 destinos, de una de las cinco maneras. */
    private void desordenar() {
        detenerTecnico();
        Averia tipo = Averia.values()[azar.nextInt(Averia.values().length)];
        destinos.averiarIndice(tipo, 5, 9, azar);
        dibujo.presentarAveria();
        mostrarMensaje("Una rama de " + destinos.getZonaAveriada().longitud() + " destinos se cargó " + tipo
                + ", sin equilibrio: el índice quedó con altura " + destinos.getIndice().altura()
                + ". Mira todo el índice; luego la cámara se acerca a la rama.");
    }

    private void buscar(String ciudad) {
        Destino d = destinos.buscar(ciudad);
        int pasos = destinos.pasosEnElIndice(ciudad);
        dibujo.iluminarCamino(ciudad);
        if (d == null) {
            mostrarError("«" + ciudad + "» no está en el índice: se revisaron " + pasos + " nodos.");
            return;
        }
        mostrarMensaje(d + " se encontró en " + pasos + (pasos == 1 ? " paso" : " pasos") + " (la altura del índice es "
                + destinos.getIndice().altura() + ").");
    }

    private void refrescarDatos() {
        ejecutar(() -> { }); // vuelve a escribir los datos de la columna
    }
}
