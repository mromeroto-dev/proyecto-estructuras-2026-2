package estructuras.gui.juego;

import estructuras.gui.Tema;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.HierarchyEvent;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Base de lo que se mueve en el juego: un panel dibujado a mano que se
 * redibuja unas 30 veces por segundo, solo mientras se ve. Las subclases
 * dibujan con el tiempo que lleva a la vista (segundos).
 */
abstract class Animada extends JPanel {

    private long inicio = System.nanoTime();
    private final Timer reloj = new Timer(33, e -> {
        avanzar();
        repaint();
    });

    Animada() {
        setLayout(null);
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    reloj.start();
                } else {
                    reloj.stop();
                }
            }
        });
    }

    /** Los segundos que lleva la animación. */
    double segundos() {
        return (System.nanoTime() - inicio) / 1e9;
    }

    /** Vuelve a empezar la animación. */
    void reiniciarTiempo() {
        inicio = System.nanoTime();
    }

    /** Lo que pasa en cada cuadro, antes de dibujar. */
    void avanzar() {
    }

    /** Lo que se dibuja en cada cuadro. */
    abstract void dibujar(Graphics2D g2, double t);

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);
        dibujar(g2, segundos());
        g2.dispose();
    }
}
