package estructuras.gui;

import estructuras.datos.Arreglo;
import estructuras.simulacion.Flota;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

/**
 * El dibujo de cada modelo de avión, de perfil y mirando a la derecha. Cada
 * modelo puede tener el suyo, en sprites/aviones/ (ver de): se usa en todas
 * las partes donde sale un avión. Si un modelo no tiene, se usa el básico
 * (asientos/portada_avion) y, si tampoco está, uno dibujado con los colores
 * del modelo.
 */
public final class Aviones {

    /**
     * El avión de perfil, mirando a la derecha. Cada letra es un color (ver
     * colorDe) y el punto es transparente. R es la baliza roja de arriba, S el
     * estrobo blanco de la cola y r la luz roja de la punta del ala.
     */
    private static final String[] AVION = {
        "...kkkkkk...................................................",
        "..kdbaabbkk.................................................",
        "..kdbbbaabbk................................................",
        "...kdbbbaabbkk..............................................",
        "...kdbbbbbaabbk.............................................",
        "...kdbbbbbbaabbkk...........................................",
        "....kdbbbbbbbaabbk..........................................",
        "....kkkkkkkkkkkkkkkkkkkkkkkkkkkkRkkkkkkkkkkkkkkkkkkkk.......",
        "....Swwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwkk.....",
        "...kkwwwwwwwlwwwvwvwvwvwvwvwvwvwvwvwvwvwvwvwvwvwlwwchcwkk...",
        ".kkwwkwwwwwwlwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwlwwwwwwwwk..",
        "klllllkkbbbblbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbblbbbbbbbbbk.",
        ".kkkkkkkkkklllllllllllllllllllllllllllllllllllllllllllllllk.",
        "...........kkksssssssssssssssssssssssssssssssssssssssssssk..",
        "..............kkkkkkkkkkkkkkslllllllllwkkkkkkkkkkkkkkkkkk...",
        "........................kksllllllllkkkkkkkkk................",
        "......................kkslllllllkkkwwwwwwwwwk...............",
        "....................kksllllllllkxkllllllllllwk..............",
        "..................kksllllllllwkkxksssssssssswk..............",
        ".................krllllllwkkkk..kkkmmmmmmmmmk...............",
        "..................kkkkkkkk.........kkkkkkkkk................",
    };
    /** El ancho del avión dibujado, en píxeles de la cuadrícula. */
    public static final int ANCHO = AVION[0].length();
    /** El alto del avión dibujado, en píxeles de la cuadrícula. */
    public static final int ALTO = AVION.length;

    private static final String BASICO = "asientos/portada_avion";
    private static final Color CONTORNO = Tema.MENU_FONDO;
    /** Los dibujados, por el nombre del modelo ("" para el de siempre). */
    private static final Map<String, BufferedImage> DIBUJADOS = new HashMap<>();
    private static String insignia;

    private Aviones() {
    }

    // --- Los sprites de cada modelo ---

    /**
     * Devuelve el sprite de un modelo: aviones/ y su nombre en minúsculas, con
     * _ en vez de espacios y guiones ("Airbus A350-900" → "aviones/airbus_a350_900").
     * Con _luces al final es el mismo con las luces encendidas, y con
     * _fuselaje, el marco del avión visto desde arriba, alrededor de los asientos.
     *
     * @param modelo el nombre del modelo
     * @return el nombre del sprite
     */
    public static String de(String modelo) {
        String sinTildes = Normalizer.normalize(modelo, Normalizer.Form.NFD).replaceAll("[^\\x00-\\x7F]", "");
        return "aviones/" + sinTildes.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    /**
     * Devuelve la animación de la portada de Asientos propia de un modelo:
     * animaciones/ y su nombre como en de ("Gulfstream G650ER" →
     * "animaciones/gulfstream_g650er"). Sale al azar con las demás, pero solo
     * si el modelo ya se puede usar (ver Sprites.portadasAnimadas).
     *
     * @param modelo el nombre del modelo
     * @return el nombre de la animación
     */
    public static String animacion(String modelo) {
        return "animaciones/" + de(modelo).substring("aviones/".length());
    }

    /**
     * Indica si un modelo se ve con un sprite: el suyo o el básico.
     *
     * @param modelo el nombre del modelo, o null para el avión de siempre
     * @return true si hay sprite; false si se dibuja
     */
    public static boolean haySprite(String modelo) {
        return modelo != null && Sprites.hay(de(modelo)) || Sprites.hay(BASICO);
    }

    /**
     * Devuelve los sprites de avión de perfil que hay, sin repetir: el de cada
     * modelo que tenga el suyo y el básico. De aquí sale al azar el avión de la
     * portada de Asientos.
     *
     * @param modelos los nombres de los modelos que cuentan, o null para todos
     * @return los nombres de los sprites (vacío si no hay ninguno)
     */
    public static Arreglo<String> sprites(String[] modelos) {
        Arreglo<String> hay = new Arreglo<>();
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (Sprites.hay(de(m.nombre())) && (modelos == null || esta(modelos, m.nombre()))) {
                hay.agregar(de(m.nombre()));
            }
        }
        if (Sprites.hay(BASICO)) {
            hay.agregar(BASICO);
        }
        return hay;
    }

    /** Indica si un nombre está entre los dados. */
    static boolean esta(String[] nombres, String nombre) {
        for (String n : nombres) {
            if (nombre.equals(n)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve el avión de perfil, mirando a la derecha.
     *
     * @param modelo el nombre del modelo, o null para el avión de siempre
     * @return su sprite, el básico o el dibujado
     */
    public static BufferedImage perfil(String modelo) {
        BufferedImage propio = modelo == null ? null : Sprites.de(de(modelo));
        if (propio == null) {
            propio = Sprites.de(BASICO);
        }
        return propio != null ? propio : DIBUJADOS.computeIfAbsent(modelo == null ? "" : modelo, Aviones::dibujar);
    }

    /**
     * Devuelve el marco del fuselaje de un modelo, para el mapa de asientos.
     *
     * @param modelo el nombre del modelo
     * @return el suyo si tiene, o el de siempre
     */
    public static String fuselaje(String modelo) {
        String propio = modelo == null ? "" : de(modelo) + "_fuselaje";
        return !propio.isEmpty() && Sprites.hay(propio) ? propio : "asientos/fuselaje";
    }

    /**
     * Dibuja el avión de perfil, centrado, sin deformarlo ni suavizarlo.
     *
     * @param g2     el lápiz
     * @param modelo el nombre del modelo, o null para el avión de siempre
     * @param cx     x del centro
     * @param cy     y del centro
     * @param ancho  el ancho con que se ve
     */
    public static void dibujar(Graphics2D g2, String modelo, double cx, double cy, double ancho) {
        BufferedImage img = perfil(modelo);
        int w = Math.max(1, (int) Math.round(ancho));
        int h = Math.max(1, (int) Math.round(ancho * img.getHeight() / img.getWidth()));
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, w < img.getWidth()
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(img, (int) Math.round(cx - w / 2.0), (int) Math.round(cy - h / 2.0), w, h, null);
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    // --- El avión insignia: el que se ve en el menú ---

    /**
     * Cambia el avión que se ve en el menú del juego: el último que se desbloqueó.
     *
     * @param modelo el nombre del modelo, o null para el de siempre
     */
    public static void setInsignia(String modelo) {
        insignia = modelo;
    }

    /**
     * Devuelve el avión que se ve en el menú del juego.
     *
     * @return el nombre del modelo, o null si es el de siempre
     */
    public static String getInsignia() {
        return insignia;
    }

    // --- El dibujado ---

    /** Pasa la cuadrícula a una imagen (con las luces apagadas), con los colores del modelo. */
    private static BufferedImage dibujar(String modelo) {
        BufferedImage img = new BufferedImage(ANCHO, ALTO, BufferedImage.TYPE_INT_ARGB);
        for (int fila = 0; fila < ALTO; fila++) {
            for (int col = 0; col < ANCHO; col++) {
                Color c = colorDe(AVION[fila].charAt(col), modelo);
                if (c != null) {
                    img.setRGB(col, fila, c.getRGB());
                }
            }
        }
        return img;
    }

    /** El color de cada letra de la cuadrícula (null: transparente). El blanco es blanco con cualquier tema. */
    private static Color colorDe(char letra, String modelo) {
        Color franja = franja(modelo);
        Color raya = franja == Tema.PRIMARIO ? Tema.ACENTO : Color.WHITE;
        return switch (letra) {
            case 'k' -> CONTORNO;
            case 'w' -> Color.WHITE;
            case 'l' -> mezcla(Color.WHITE, CONTORNO, 0.14);
            case 's' -> mezcla(Color.WHITE, CONTORNO, 0.33);
            case 'm' -> mezcla(Color.WHITE, CONTORNO, 0.55);
            case 'x' -> mezcla(Color.WHITE, CONTORNO, 0.85);
            case 'v' -> mezcla(Tema.CIELO_ALTO, CONTORNO, 0.7);
            case 'c' -> Tema.CIELO_ALTO;
            case 'h' -> Tema.CIELO_BAJO;
            case 'b' -> franja;
            case 'd' -> mezcla(franja, CONTORNO, 0.35);
            case 'a' -> raya;
            case 'r' -> Tema.PELIGRO;
            case 'R' -> mezcla(Tema.PELIGRO, CONTORNO, 0.45); // la baliza apagada
            case 'S' -> mezcla(Color.WHITE, CONTORNO, 0.14);  // el estrobo apagado
            default -> null;
        };
    }

    /** El color de la franja y la cola: los que se desbloquean tienen el suyo. */
    private static Color franja(String modelo) {
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (m.nombre().equals(modelo) && Flota.llaveDe(m) != null) {
                return switch (Flota.llaveDe(m)) {
                    case ASCENSO -> Tema.JUEGO_ORO;
                    case GERENCIA -> Tema.PUESTO_VUELO;
                    case DIAN -> Tema.ESPECIAL_DIAN;
                    default -> Tema.PUESTO_INDICE;
                };
            }
        }
        return Tema.PRIMARIO;
    }

    /** De a (f = 0) a b (f = 1). */
    private static Color mezcla(Color a, Color b, double f) {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * f),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * f),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * f));
    }
}
