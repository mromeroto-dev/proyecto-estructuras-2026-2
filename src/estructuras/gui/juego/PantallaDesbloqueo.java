package estructuras.gui.juego;

import estructuras.gui.Aviones;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Después de un final nuevo: el avión que desbloquea, que entra volando, con
 * sus datos.
 */
final class PantallaDesbloqueo extends Animada {

    private static final int RAYOS = 14;

    private final BotonJuego seguir = new BotonJuego("¡Listo! →", Tema.PUESTO_HECHO);
    private Runnable alSeguir = () -> { };
    private ModeloAvion modelo;
    private Final fin;

    /** Crea la pantalla, sin ningún avión. */
    PantallaDesbloqueo() {
        add(seguir);
        seguir.setLate(true);
        seguir.addActionListener(e -> alSeguir.run());
    }

    /** Muestra un avión recién desbloqueado. */
    void mostrar(ModeloAvion modelo, Final fin, Runnable alSeguir) {
        this.modelo = modelo;
        this.fin = fin;
        this.alSeguir = alSeguir;
        reiniciarTiempo();
    }

    @Override
    public void doLayout() {
        seguir.setBounds(getWidth() / 2 - 120, getHeight() - 86, 240, seguir.getPreferredSize().height + 8);
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        Escenarios.dibujar(g2, "negro", w, h, t);
        if (modelo == null) {
            return;
        }
        // Los rayos que giran detrás
        double cx = w / 2.0;
        double cy = h * 0.43;
        for (int k = 0; k < RAYOS; k++) {
            double a = t * 0.25 + k * 2 * Math.PI / RAYOS;
            Path2D rayo = new Path2D.Double();
            rayo.moveTo(cx, cy);
            rayo.lineTo(cx + 1500 * Math.cos(a), cy + 1500 * Math.sin(a));
            rayo.lineTo(cx + 1500 * Math.cos(a + 0.2), cy + 1500 * Math.sin(a + 0.2));
            rayo.closePath();
            Lapiz.conAlfa(g2, 0.16, () -> {
                g2.setColor(Tema.JUEGO_ORO);
                g2.fill(rayo);
            });
        }
        double entra = Lapiz.rebote(Math.min(1, t / 0.5));
        g2.setFont(Tema.JUEGO_TITULO.deriveFont((float) (52 * Math.max(0.2, entra))));
        Lapiz.conBordeCentrado(g2, "¡Avión desbloqueado!", cx, h * 0.13, Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 6);
        g2.setFont(Tema.JUEGO_DIALOGO);
        Lapiz.conBordeCentrado(g2, "Por el final «" + fin.getTitulo() + "», para todas tus partidas", cx, h * 0.21, Tema.JUEGO_TEXTO,
                Tema.JUEGO_BORDE, 2);
        double u = Lapiz.suave((t - 0.4) / 1.1);
        Aviones.dibujar(g2, modelo.nombre(), cx - (1 - u) * w, cy + 7 * Math.sin(t * 1.6), 480);
        g2.setFont(Tema.JUEGO_SUBTITULO);
        Lapiz.conBordeCentrado(g2, modelo.nombre(), cx, h * 0.65, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 4);
        String[][] datos = {{modelo.capacidad() + "", "sillas"},
            {Dinero.numero(Economia.alcanceKm(modelo)) + " km", "lleno y sin escalas"},
            {Dinero.corto(modelo.costoHora()), "la hora de vuelo"}};
        double an = 220;
        double x = cx - (3 * an + 2 * 16) / 2;
        for (int k = 0; k < datos.length; k++) {
            double dx = x + k * (an + 16);
            double y = h * 0.71;
            g2.setColor(Tema.JUEGO_BARRA);
            g2.fill(new RoundRectangle2D.Double(dx, y, an, 64, 18, 18));
            g2.setFont(Tema.JUEGO_BOTON);
            g2.setColor(Tema.JUEGO_ORO);
            Lapiz.centrado(g2, datos[k][0], dx + an / 2, y + 23);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.JUEGO_TEXTO_SUAVE);
            Lapiz.centrado(g2, datos[k][1], dx + an / 2, y + 47);
        }
        if (modelo.privado()) {
            g2.setFont(Tema.JUEGO_DIALOGO);
            Lapiz.conBordeCentrado(g2, "Jet privado: vuela un " + Math.round((Economia.RAPIDEZ_PRIVADO - 1) * 100)
                    + " % más rápido y cada silla vale " + Math.round(Economia.PRECIO_PRIVADO) + " veces lo normal",
                    cx, h * 0.71 + 94, Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 2);
        }
        if (Sprites.hay(Aviones.animacion(modelo.nombre()))) {
            g2.setFont(Tema.JUEGO_DIALOGO);
            Lapiz.conBordeCentrado(g2, "Y trae su propia portada animada en Asientos", cx, h * 0.71 + (modelo.privado() ? 122 : 94),
                    Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 2);
        }
    }
}
