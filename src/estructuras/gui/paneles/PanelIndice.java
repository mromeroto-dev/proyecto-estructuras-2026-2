package estructuras.gui.paneles;

import estructuras.datos.ArbolAVL.Rotacion;
import estructuras.gui.Dinero;
import estructuras.modelo.Destino;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia;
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
 * (simple o doble), y se ve cada una. En el modo libre, además, se desordena
 * una rama al azar para verla degenerarse.
 *
 * En el modo historia, la segunda y la tercera jornada empiezan aquí: anoche
 * reinstalaron el sistema y una rama del índice quedó desequilibrada. Primero
 * se ve todo el índice y luego la cámara se acerca a la rama, y ahí ya se
 * puede rotar. A mano es gratis; el técnico cobra por cada nivel de altura que
 * le sobre al índice cuando se le llama.
 */
public class PanelIndice extends PanelModulo {

    /** Cada cuánto hace el técnico una rotación, en ms (cada una se anima). */
    private static final int PASO_TECNICO = 450;

    /** Los destinos, con el índice que se rota. */
    private final ModuloDestinos destinos;
    /** El modo historia: en la segunda y la tercera jornada, el índice amanece averiado. */
    private final Historia historia;
    /** El lienzo, para saber qué nodo está elegido y marcar las rotaciones. */
    private final LienzoIndice dibujo;
    /** Hace los pasos del técnico, de a uno, para que cada rotación se vea. */
    private final Timer tecnico = new Timer(PASO_TECNICO, e -> ejecutar(this::pasoDelTecnico));
    /** Cuántas rotaciones lleva el técnico en esta llamada (para el mensaje final). */
    private int rotacionesDelTecnico;
    /** Para desordenar una rama en el modo libre. */
    private final Random azar = new Random();

    /**
     * Crea la pantalla del índice con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen los destinos y la historia)
     */
    public PanelIndice(Simulador simulador) {
        super(simulador, "Índice",
                "Árbol AVL: el índice de destinos por nombre de ciudad se mantiene equilibrado con rotaciones.",
                new LienzoIndice(simulador.getDestinos(), simulador.getHistoria()));

        destinos = simulador.getDestinos();
        historia = simulador.getHistoria();
        dibujo = (LienzoIndice) lienzo;

        agregarBotonHistoria("Llamar al técnico", this::llamarTecnico);
        agregarBotonHistoria("Seguir a Destinos →", () -> {
            if (historia.getEtapa() == Historia.Etapa.INDICE) {
                throw new IllegalStateException("Primero deja el índice equilibrado: rótalo a mano o llama al técnico");
            }
            irA("Destinos");
        });

        agregarTitulo("Rotar");
        agregarDato(() -> {
            Destino d = dibujo.getElegido();
            return d == null ? "<html>Haz clic en un nodo del árbol (de cerca).</html>"
                    : "<html>Elegido: <b>" + d.ciudad() + "</b> (factor " + destinos.getIndice().factorEquilibrio(d)
                            + ")<br>" + consejo(d) + "</html>";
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
        agregarDato(() -> historia.isActiva() && historia.getEtapa() == Historia.Etapa.INDICE
                ? "<html>El técnico cobra " + Dinero.corto(Economia.costoTecnico(1, historia.getNumero()))
                        + " por nivel de más. Ahora: <b>" + Dinero.corto(historia.costoTecnico()) + "</b></html>"
                : "<html>El técnico cobra por cada nivel de altura que le sobre al índice.</html>");
        agregarBoton("Buscar ciudad", () -> {
            String ciudad = JOptionPane.showInputDialog(this, "Ciudad (con o sin tildes):", "Buscar en el índice",
                    JOptionPane.QUESTION_MESSAGE);
            if (ciudad != null && !ciudad.isBlank()) {
                buscar(ciudad.trim());
            }
        });

        soloEnModoLibre(() -> {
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
        });

        dibujo.alHacerClic(d -> {
            refrescarDatos();
            if (d != null) {
                mostrarMensaje(d.ciudad() + " (factor " + destinos.getIndice().factorEquilibrio(d) + "): " + consejo(d));
            }
        }, (d, aLaIzquierda) -> ejecutar(() -> rotar(d, aLaIzquierda)));
        dibujo.setPuedeRotar(this::puedeRotar);
        destinos.alCambiar(this::refrescarDatos); // la historia y Destinos también cambian el índice

        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.INDICE && !historia.isTecnicoLlamado()) {
                dibujo.presentarAveria();
                mostrarMensaje((historia.getNumero() == 2 ? "Anoche reinstalaron el sistema" : "Otra reinstalación")
                        + " y una rama del índice se cargó " + destinos.getAveria() + ", sin equilibrio. Mira cómo quedó"
                        + " el índice; luego la cámara se acerca a la rama y ya puedes rotar."
                        + (historia.getNumero() == 3 ? " Esta vez hay curvas: a veces hace falta rotar primero el hijo." : ""));
            }
        });
    }

    /**
     * Qué hacer con un nodo, en palabras: hacia dónde rotarlo para quitarle
     * peso del lado que le sobra (y si es un zigzag, que primero va el hijo).
     */
    private String consejo(Destino d) {
        var indice = destinos.getIndice();
        int f = indice.factorEquilibrio(d);
        if (Math.abs(f) <= 1) {
            return "está equilibrado: no hace falta rotarlo.";
        }
        boolean pesaDerecha = f < 0;
        Destino hijo = pesaDerecha ? indice.derecho(d) : indice.izquierdo(d);
        int fHijo = indice.factorEquilibrio(hijo);
        boolean zigzag = pesaDerecha ? fHijo > 0 : fHijo < 0;
        if (zigzag) {
            return "pesa a la " + (pesaDerecha ? "derecha" : "izquierda") + " y su hijo " + hijo.ciudad() + " pesa al otro"
                    + " lado (un zigzag): primero rota " + hijo.ciudad() + " a la " + (pesaDerecha ? "derecha" : "izquierda")
                    + " y después este a la " + (pesaDerecha ? "izquierda" : "derecha") + ".";
        }
        return "pesa a la " + (pesaDerecha ? "derecha" : "izquierda") + ": rótalo a la "
                + (pesaDerecha ? "izquierda" : "derecha") + " para que suba " + hijo.ciudad() + ".";
    }

    // --- Rotar a mano ---

    /** En la historia solo se rota en la etapa del índice, y no mientras trabaja el técnico. */
    private boolean puedeRotar() {
        if (tecnico.isRunning()) {
            return false;
        }
        return !historia.isActiva() || (historia.getEtapa() == Historia.Etapa.INDICE && !historia.isTecnicoLlamado());
    }

    private void rotarElegido(boolean aLaIzquierda) {
        Destino d = dibujo.getElegido();
        if (d == null) {
            throw new IllegalStateException("Primero haz clic en un nodo del árbol");
        }
        rotar(d, aLaIzquierda);
    }

    private void rotar(Destino d, boolean aLaIzquierda) {
        if (!puedeRotar()) {
            throw new IllegalStateException(tecnico.isRunning() || historia.isTecnicoLlamado()
                    ? "El técnico está trabajando en el índice"
                    : "En la historia, el índice solo se rota cuando se avería");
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
        if (historia.revisar()) {
            mostrarMensaje("¡Listo! " + hecho + " El índice volvió a ser AVL y lo arreglaste a mano, sin pagarle al"
                    + " técnico. Sigue a Destinos.");
        } else {
            mostrarMensaje(hecho + (destinos.indiceEquilibrado() ? " Ya está equilibrado." : ""));
        }
    }

    // --- El técnico ---

    private void llamarTecnico() {
        if (historia.getEtapa() == Historia.Etapa.INDICE && destinos.indiceEquilibrado()) {
            historia.revisar(); // ya estaba bien: no hace falta
            return;
        }
        long costo = historia.llamarTecnico();
        mostrarMensaje("El técnico cobra " + Dinero.corto(costo) + " (" + destinos.nivelesDeMas() + " niveles de más) y"
                + " empieza a equilibrar el índice, de a una rotación.");
        empezarTecnico();
    }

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
            boolean siguio = historia.revisar();
            mostrarMensaje("El técnico terminó: " + rotacionesDelTecnico + " rotaciones. El índice quedó con altura "
                    + destinos.getIndice().altura() + " y el equilibrio automático encendido."
                    + (siguio ? " Ahora sí, sigue a Destinos." : ""));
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
