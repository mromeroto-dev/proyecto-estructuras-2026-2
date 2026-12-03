package estructuras.gui.juego;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.geom.RoundRectangle2D;

/**
 * El menú de pausa: continuar, volver a empezar el ciclo (pide confirmación),
 * cambiar la apariencia y salir al menú principal (la partida se guarda al
 * empezar cada ciclo, así que al volver se retoma el ciclo).
 */
final class MenuPausa extends Animada {

    private static final int ANCHO = 420;
    private static final int ALTO = 392;

    private final BotonJuego continuar = new BotonJuego("Continuar", Tema.PUESTO_HECHO);
    private final BotonJuego reiniciar = new BotonJuego("", Tema.PUESTO_PISTA);
    private final BotonJuego apariencia = new BotonJuego("", Tema.PUESTO_INDICE);
    private final BotonJuego salir = new BotonJuego("", Tema.PUESTO_RUTAS);
    private final BotonJuego[] botones = {continuar, reiniciar, apariencia, salir};
    private boolean confirmaReinicio;
    private boolean confirmaSalida;

    MenuPausa(Runnable alContinuar, Runnable alReiniciar, Runnable alSalir) {
        setOpaque(false);
        setVisible(false);
        for (BotonJuego b : botones) {
            add(b);
        }
        continuar.addActionListener(e -> alContinuar.run());
        reiniciar.addActionListener(e -> {
            if (confirmaReinicio) {
                alReiniciar.run();
            } else {
                confirmaReinicio = true;
                confirmaSalida = false;
                textos();
            }
        });
        apariencia.addActionListener(e -> {
            Tema.setPixelArt(!Tema.isPixelArt());
            textos();
            getTopLevelAncestor().repaint();
        });
        salir.addActionListener(e -> {
            if (confirmaSalida) {
                alSalir.run();
            } else {
                confirmaSalida = true;
                confirmaReinicio = false;
                textos();
            }
        });
        addMouseListener(new MouseAdapter() { }); // que los clics no pasen al juego
        textos();
    }

    /** Lo muestra desde el principio (sin nada por confirmar). */
    void mostrar() {
        confirmaReinicio = false;
        confirmaSalida = false;
        textos();
        reiniciarTiempo();
        setVisible(true);
    }

    private void textos() {
        reiniciar.setText(confirmaReinicio ? "¿Seguro? Se pierde este ciclo" : "Reiniciar el ciclo");
        apariencia.setText("Apariencia: " + (Tema.isPixelArt() ? "pixel art" : "clásica"));
        salir.setText(confirmaSalida ? "¿Salir? Retomas desde este ciclo" : "Menú principal");
    }

    @Override
    public void doLayout() {
        int x = (getWidth() - ANCHO) / 2 + 40;
        int y = (getHeight() - ALTO) / 2 + 96;
        for (BotonJuego b : botones) {
            b.setBounds(x, y, ANCHO - 80, 56);
            y += 68;
        }
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        Lapiz.conAlfa(g2, 0.65 * Lapiz.suave(t / 0.2), () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, getWidth(), getHeight());
        });
        int x = (getWidth() - ANCHO) / 2;
        int y = (getHeight() - ALTO) / 2;
        if (!Sprites.marco(g2, "juego/dialogo", x, y, ANCHO, ALTO)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 4, y - 4, ANCHO + 8, ALTO + 8, 34, 34));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x, y, ANCHO, ALTO, 28, 28));
        }
        g2.setFont(Tema.JUEGO_TITULO.deriveFont(36f));
        Lapiz.conBordeCentrado(g2, "Pausa", getWidth() / 2.0, y + 50, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 4);
    }
}
