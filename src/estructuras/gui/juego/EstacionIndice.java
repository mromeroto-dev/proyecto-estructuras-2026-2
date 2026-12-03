package estructuras.gui.juego;

import estructuras.datos.ArbolAVL.Rotacion;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.gui.paneles.LienzoIndice;
import estructuras.modelo.Destino;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloDestinos;
import java.awt.Rectangle;
import javax.swing.Timer;

/**
 * El puesto del índice (árbol AVL): cada ciclo amanece con una rama en mal
 * orden, y hay que dejarlo equilibrado rotando a mano (gratis) o llamando al
 * técnico (que cobra por cada nivel de altura de más).
 */
final class EstacionIndice extends Estacion {

    /** Cada cuánto hace el técnico una rotación, en ms (cada una se anima). */
    private static final int PASO_TECNICO = 650;

    private final ModuloDestinos destinos;
    private final LienzoIndice dibujo;
    private final Timer tecnico = new Timer(PASO_TECNICO, e -> pasoDelTecnico());

    EstacionIndice(PantallaJuego juego) {
        super(juego, Etapa.INDICE, new LienzoIndice(juego.getSimulador().getDestinos()));
        destinos = simulador.getDestinos();
        dibujo = (LienzoIndice) lienzo;

        titulo("Rotar");
        dato(() -> {
            Destino d = dibujo.getElegido();
            return d == null ? "Haz clic en un nodo del árbol para elegirlo. Empieza por el rojo más bajo."
                    : "*" + d.ciudad() + " (factor " + destinos.getIndice().factorEquilibrio(d) + ")\n"
                            + mayuscula(LienzoIndice.consejo(destinos.getIndice(), d));
        });
        boton("Rotar a la izquierda", Tema.PUESTO_INDICE, () -> rotarElegido(true));
        boton("Rotar a la derecha", Tema.PUESTO_INDICE, () -> rotarElegido(false));
        dato(() -> "A la izquierda sube su hijo derecho; a la derecha, su hijo izquierdo.");
        titulo("Mirar");
        botonDeMirar("Acercar al problema", dibujo::acercar);
        botonDeMirar("Ver todo el índice", dibujo::verTodo);
        titulo("El técnico");
        alguien("tecnico", () -> historia.isTecnicoLlamado() ? "contento" : "", () -> historia.isTecnicoLlamado()
                ? "Son " + Dinero.corto(historia.costoTecnico()) + ". Un gusto."
                : "Te lo arreglo todo: " + Dinero.corto(historia.tecnicoPorNivel()) + " por nivel de más.\n*Ahora: "
                        + Dinero.corto(historia.costoTecnico()));
        boton("Llamar al técnico", Tema.PELIGRO, this::llamarTecnico);
        dato(() -> "Rotaciones a mano: " + destinos.getRotacionesAMano() + ".");
        ponerMostrador();

        dibujo.setAyuda(() -> historia.isTecnicoLlamado() ? "El técnico está equilibrando el índice."
                : "Elige el rojo más bajo y rótalo hacia el lado contrario al que pesa (a la derecha te dice cómo).");
        dibujo.alHacerClic(d -> {
            refrescar();
            if (d != null) {
                juego.decir(d.ciudad() + ": " + LienzoIndice.consejo(destinos.getIndice(), d));
            }
        }, (d, aLaIzquierda) -> actuar(() -> rotar(d, aLaIzquierda)));
        dibujo.setPuedeRotar(() -> enCurso() && !historia.isTecnicoLlamado());
        destinos.alCambiar(this::refrescar);
    }

    @Override
    String textoSeguir() {
        return null; // se sigue solo, al quedar equilibrado
    }

    @Override
    boolean listo() {
        return false;
    }

    @Override
    void seguir() {
    }

    @Override
    void reiniciar() {
        tecnico.stop();
        dibujo.limpiar();
    }

    @Override
    void empezar() {
        dibujo.presentarAveria();
        juego.decir("Anoche reinstalaron el sistema y una rama del índice se cargó " + destinos.getAveria()
                + ". Mírala de cerca y rótala hasta que no quede nada en rojo.");
    }

    @Override
    void pausar(boolean pausa) {
        if (pausa) {
            tecnico.stop();
        } else if (historia.isTecnicoLlamado() && enCurso()) {
            tecnico.start();
        }
    }

    @Override
    Rectangle lugar(String nombre) {
        if (nombre.equals("rama")) {
            Destino peor = null;
            for (int k = 0; k < destinos.getZonaAveriada().longitud(); k++) {
                Destino d = destinos.getZonaAveriada().obtener(k);
                if (Math.abs(destinos.getIndice().factorEquilibrio(d)) > 1) {
                    peor = d;
                }
            }
            return peor == null ? delLienzo(lienzo.getVisibleRect()) : delLienzo(dibujo.lugarDe(peor));
        }
        return super.lugar(nombre);
    }

    @Override
    boolean hecho(String nombre) {
        return !enCurso() || (nombre.equals("rama") && dibujo.getElegido() != null
                && Math.abs(destinos.getIndice().factorEquilibrio(dibujo.getElegido())) > 1);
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
        if (historia.isTecnicoLlamado()) {
            throw new IllegalStateException("El técnico está trabajando en el índice");
        }
        if (!dibujo.listoParaEditar()) {
            throw new IllegalStateException(dibujo.estaLejos() ? "Primero acércate a la rama dañada: «Acercar al problema»"
                    : "Espera a que la cámara termine de moverse");
        }
        Rotacion<Destino> r = destinos.rotar(d.ciudad(), aLaIzquierda);
        dibujo.rotado(r);
        juego.getVigia().roto();
        String hecho = "Rotación " + r.tipo() + " en " + d.ciudad() + ". Altura: " + destinos.getIndice().altura() + ".";
        if (historia.revisar()) {
            juego.celebrar("¡Equilibrado! " + hecho + " Y sin pagarle al técnico.");
        } else {
            juego.decir(hecho);
        }
    }

    // --- El técnico ---

    private void llamarTecnico() {
        if (destinos.indiceEquilibrado()) {
            historia.revisar();
            return;
        }
        long costo = historia.llamarTecnico();
        juego.error("El técnico cobra " + Dinero.corto(costo) + " y empieza a equilibrar el índice.");
        dibujo.limpiar();
        tecnico.start();
    }

    private void pasoDelTecnico() {
        if (!enCurso()) {
            tecnico.stop();
            return;
        }
        Rotacion<Destino> r = destinos.pasoDelTecnico();
        if (r == null) {
            tecnico.stop();
            historia.revisar();
            juego.decir("El técnico terminó: el índice quedó con altura " + destinos.getIndice().altura() + ".");
        } else {
            dibujo.rotado(r);
            juego.decir("Técnico: rotación " + r.tipo() + " en " + r.dato().ciudad() + ".");
        }
        refrescar();
        juego.refrescar();
    }

    private static String mayuscula(String texto) {
        return texto.substring(0, 1).toUpperCase() + texto.substring(1);
    }
}
