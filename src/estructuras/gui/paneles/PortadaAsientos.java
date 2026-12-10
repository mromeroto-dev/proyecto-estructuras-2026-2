package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Aviones;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * La portada de Asientos mientras no se ha elegido un modelo. Si hay
 * animaciones de portada (animaciones/asientos_1, _2... y las de los
 * modelos que se pueden usar; ver Sprites.portadasAnimadas), es una de ellas,
 * al azar cada vez que la portada vuelve a verse, cubriendo todo el espacio. Si no hay ninguna, es un avión
 * que vuela sobre un mar de nubes, armado con sprites; lo que falte no se ve:
 * <ul>
 * <li>el cielo es vuelo/cielo, estirado a todo el fondo (sin él, el fondo es
 * de un solo color);</li>
 * <li>las nubes sueltas son vuelo/nube, a su tamaño, en tres alturas;</li>
 * <li>el mar de nubes es asientos/portada_nubes, repetido a lo ancho en tres
 * capas;</li>
 * <li>el avión sale al azar entre los sprites de avión que haya (ver
 * Aviones.sprites), cada vez que la portada vuelve a verse. Al pasar el mouse
 * por un modelo que tiene sprite propio, se ve ese.</li>
 * </ul>
 *
 * Todo se dibuja en una imagen pequeña que después se agranda sin suavizar,
 * así que cada píxel de la escena es un cuadro de varios píxeles de pantalla,
 * el mismo para el avión, las nubes y el cielo. El movimiento depende solo
 * del tiempo: el avión sube y baja despacio, y si tiene la versión _luces se
 * alterna con ella para que parpadeen; las nubes pasan a varias velocidades
 * (las lejanas, más despacio) y el mar de nubes se corre.
 */
final class PortadaAsientos {

    /** Más o menos cuántos píxeles de escena caben a lo ancho y a lo alto (de ahí sale el tamaño del píxel). */
    private static final double ANCHO_ESCENA = 175;
    private static final double ALTO_ESCENA = 112;

    // Velocidades, en píxeles de escena por segundo (todo va hacia la izquierda: el avión vuela a la derecha)
    private static final double V_LEJANAS = 4;
    private static final double V_MAR_ATRAS = 9;
    private static final double V_AIRE = 24;     // las nubes de la altura del avión
    private static final double V_MAR_FRENTE = 32;
    private static final double V_MAR_CERCA = 55;
    private static final double V_CERCANA = 70;  // la nube que pasa por delante

    private final Random azar = new Random();
    private BufferedImage escena;   // la imagen pequeña; se reusa mientras no cambie el tamaño
    private String modelo;          // el modelo por el que pasa el mouse (null: ninguno)
    private String[] candidatos;    // los modelos entre los que se sortea (null: todos)
    private String sorteado;        // el sprite del avión que salió (null: aún no se sortea o no hay)
    private String animada;         // la animación que salió (null: aún no se sortea o no hay)

    /**
     * Cambia el avión que se ve volar: el de un modelo, si tiene sprite propio
     * (solo en la portada armada con sprites; las animaciones traen el suyo).
     *
     * @param modelo el nombre del modelo, o null para el que salió al azar
     */
    void setModelo(String modelo) {
        this.modelo = modelo;
    }

    /**
     * Cambia los modelos entre los que se sortea el avión (por ejemplo, los que
     * ya se pueden usar en el juego) y vuelve a sortear.
     *
     * @param modelos los nombres de los modelos, o null para todos
     */
    void setCandidatos(String[] modelos) {
        candidatos = modelos;
        sortear();
    }

    /** Escoge al azar otra animación y otro avión entre los que haya (si hay más de uno, distinto al de ahora). */
    void sortear() {
        animada = otro(Sprites.portadasAnimadas(candidatos), animada);
        sorteado = otro(Aviones.sprites(candidatos), sorteado);
    }

    /** Uno al azar de los que hay, distinto de antes si se puede; null si no hay ninguno. */
    private String otro(Arreglo<String> hay, String antes) {
        if (hay.longitud() == 0) {
            return null;
        }
        String nuevo;
        do {
            nuevo = hay.obtener(azar.nextInt(hay.longitud()));
        } while (hay.longitud() > 1 && nuevo.equals(antes));
        return nuevo;
    }

    /** Dibuja la portada en el tiempo t (en segundos), cubriendo el área. */
    void dibujar(Graphics2D g2, Rectangle area, double t) {
        if (animada == null || !Sprites.hay(animada)) {
            animada = otro(Sprites.portadasAnimadas(candidatos), animada); // la primera vez, o si se borró la que había salido
        }
        if (animada != null && Sprites.animacion(g2, animada, area.x, area.y, area.width, area.height, t, 0.5)) {
            return;
        }
        int px = tamPixel(area.width, area.height);
        int w = (area.width + px - 1) / px;
        int h = (area.height + px - 1) / px;
        if (escena == null || escena.getWidth() != w || escena.getHeight() != h) {
            escena = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D g = escena.createGraphics();
        try {
            pintar(g, w, h, t);
        } finally {
            g.dispose();
        }
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(escena, area.x, area.y, w * px, h * px, null);
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    /** Cuántos píxeles de pantalla mide cada píxel de la escena. */
    static int tamPixel(int ancho, int alto) {
        return Math.max(2, (int) Math.round(Math.min(ancho / ANCHO_ESCENA, alto / ALTO_ESCENA)));
    }

    // --- La escena, de atrás para adelante ---

    private void pintar(Graphics2D g, int w, int h, double t) {
        int horizonte = h * 3 / 4; // donde empieza el mar de nubes
        if (!Sprites.imagen(g, "vuelo/cielo", 0, 0, w, h)) {
            g.setColor(Tema.CIELO_ALTO);
            g.fillRect(0, 0, w, h);
        }
        nubesLejanas(g, w, horizonte, t);
        mar(g, w, h, horizonte - 10, t * V_MAR_ATRAS, 0.3, 0.65);
        nubesDelAire(g, w, horizonte, t);
        avion(g, w, h, t);
        mar(g, w, h, horizonte - 1, t * V_MAR_FRENTE, 0.7, 1);
        mar(g, w, h, horizonte + 11, t * V_MAR_CERCA, 0, 1);
        nubeCercana(g, w, h, t);
    }

    /** El avión: el del modelo por el que pasa el mouse o el que salió al azar, y sus luces cada tanto. */
    private void avion(Graphics2D g, int w, int h, double t) {
        String sprite = modelo != null && Sprites.hay(Aviones.de(modelo)) ? Aviones.de(modelo) : sorteadoOSortear();
        BufferedImage avion = sprite == null ? null : Sprites.de(sprite);
        if (avion == null) {
            return;
        }
        BufferedImage luces = Sprites.de(sprite + "_luces");
        boolean encendidas = luces != null && (t % 1.1) < 0.12;
        int x = (int) Math.round(w * 0.5 - avion.getWidth() / 2.0 + 5 * Math.sin(t * 2 * Math.PI / 11)); // se adelanta y se atrasa, muy despacio
        int y = (int) Math.round(h * 0.40 - avion.getHeight() / 2.0 + 2.4 * Math.sin(t * 2 * Math.PI / 3.4)); // y sube y baja
        g.drawImage(encendidas ? luces : avion, x, y, null);
    }

    /** El que salió al azar; si todavía no se ha sorteado (o el que salió ya no está), se sortea. */
    private String sorteadoOSortear() {
        if (sorteado == null || !Sprites.hay(sorteado)) {
            sorteado = otro(Aviones.sprites(candidatos), sorteado);
        }
        return sorteado;
    }

    /** Nubes pálidas, arriba, que casi no se mueven. */
    private static void nubesLejanas(Graphics2D g, int w, int horizonte, double t) {
        for (int i = 0; i < 5; i++) {
            double x = pasar(w, i * 0.41 + 0.1, t * V_LEJANAS * (1 + 0.15 * (i % 3)));
            nube(g, (int) x, (int) (horizonte * (0.08 + 0.13 * ((i * 3) % 5))), 0.55);
        }
    }

    /** Nubes a la altura del avión, detrás de él. */
    private static void nubesDelAire(Graphics2D g, int w, int horizonte, double t) {
        for (int i = 0; i < 3; i++) {
            double x = pasar(w, i * 0.37 + 0.55, t * V_AIRE * (0.9 + 0.1 * i));
            nube(g, (int) x, (int) (horizonte * (0.18 + 0.24 * i)), 0.9);
        }
    }

    /** Una nube que de vez en cuando pasa rápido por delante de todo, abajo. */
    private static void nubeCercana(Graphics2D g, int w, int h, double t) {
        BufferedImage nube = Sprites.de("vuelo/nube");
        if (nube == null) {
            return;
        }
        double recorrido = w + nube.getWidth() + 4 * w; // pasa una vez y tarda en volver
        double x = w - ((t * V_CERCANA + w * 0.8) % recorrido);
        if (x > -nube.getWidth() && x < w) {
            nube(g, (int) x, h - nube.getHeight() - 2, 1);
        }
    }

    /** x de algo que entra por la derecha y sale por la izquierda, una y otra vez (con el ancho de la nube). */
    private static double pasar(int w, double desfase, double corrido) {
        BufferedImage nube = Sprites.de("vuelo/nube");
        int ancho = nube == null ? 0 : nube.getWidth();
        double recorrido = w + ancho;
        double x = (desfase * recorrido - corrido) % recorrido;
        if (x < 0) {
            x += recorrido;
        }
        return x - ancho;
    }

    /** La nube de vuelo/nube, a su tamaño (con algo de transparencia si es lejana). */
    private static void nube(Graphics2D g, int x, int y, double opacidad) {
        BufferedImage nube = Sprites.de("vuelo/nube");
        if (nube == null) {
            return;
        }
        Composite antes = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacidad));
        g.drawImage(nube, x, y, null);
        g.setComposite(antes);
    }

    /**
     * Una capa del mar de nubes: asientos/portada_nubes repetido a lo ancho y
     * corrido a la izquierda; lo que quede debajo se pinta del color de su
     * última fila.
     *
     * @param arriba   la y del borde de arriba (sin pasarse del fondo de la escena)
     * @param corrido  cuánto se ha corrido
     * @param desfase  para que las capas no empiecen iguales (en anchos del sprite)
     * @param opacidad 1 para opaca
     */
    private static void mar(Graphics2D g, int w, int h, int arriba, double corrido, double desfase, double opacidad) {
        BufferedImage propio = Sprites.de("asientos/portada_nubes");
        if (propio == null) {
            return;
        }
        Composite antes = g.getComposite();
        if (opacidad < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacidad));
        }
        int ancho = propio.getWidth();
        int alto = propio.getHeight();
        int desde = -(int) Math.floor((corrido + desfase * ancho) % ancho) - ancho;
        int y = Math.min(arriba, h - alto);
        for (int x = desde; x < w; x += ancho) {
            g.drawImage(propio, x, y, null);
        }
        Color abajo = new Color(propio.getRGB(ancho / 2, alto - 1), true);
        if (y + alto < h && abajo.getAlpha() > 0) {
            g.setColor(abajo);
            g.fillRect(0, y + alto, w, h - y - alto);
        }
        g.setComposite(antes);
    }
}
