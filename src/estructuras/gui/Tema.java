package estructuras.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Colores, fuentes y estilo de dibujo compartidos por toda la interfaz.
 * Cambiar algo aquí cambia el aspecto de toda la aplicación, así que
 * los paneles nunca deben definir sus propios colores ni fuentes.
 */
public final class Tema {

    /**
     * true: estilo pixel art (sin suavizado, bordes nítidos).
     * false: estilo actual, con bordes y textos suavizados.
     */
    public static final boolean ESTILO_PIXEL = false;

    /** Tamaño base de los sprites en píxeles (ver recursos/LEEME.md). */
    public static final int TAM_SPRITE = 32;

    /** Fondo general de las pantallas. */
    public static final Color FONDO = new Color(0xF4F5F7);
    /** Fondo de tarjetas y paneles (blanco). */
    public static final Color PANEL = new Color(0xFFFFFF);
    /** Bordes y líneas divisorias. */
    public static final Color BORDE = new Color(0xD9DCE1);
    /** Texto principal. */
    public static final Color TEXTO = new Color(0x1F2328);
    /** Texto secundario (descripciones, ayudas). */
    public static final Color TEXTO_SUAVE = new Color(0x6B7280);
    /** Color principal de botones y elementos destacados. */
    public static final Color PRIMARIO = new Color(0x2563EB);
    /** Color principal con el mouse encima. */
    public static final Color PRIMARIO_HOVER = new Color(0x1D4ED8);
    /** Color principal al presionar, o para marcar el elemento activo (la cima de una pila...). */
    public static final Color PRIMARIO_PRESIONADO = new Color(0x1E40AF);
    /** Líneas de la cuadrícula del lienzo. */
    public static final Color CUADRICULA = new Color(0xECEEF1);

    /** Estado correcto: aciertos, asiento libre, maleta revisada. */
    public static final Color EXITO = new Color(0x16A34A);
    /** Estado de atención (encabezado del tiquete...). */
    public static final Color ADVERTENCIA = new Color(0xD97706);
    /** Estado de error: errores, avisos en rojo. */
    public static final Color PELIGRO = new Color(0xDC2626);

    /** Botones del modo historia (el naranja de ADVERTENCIA, que también marca el paso actual en el menú). */
    public static final Color ACENTO = ADVERTENCIA;
    /** Botón del modo historia con el mouse encima. */
    public static final Color ACENTO_HOVER = new Color(0xB45309);
    /** Botón del modo historia al presionar. */
    public static final Color ACENTO_PRESIONADO = new Color(0x92400E);

    /** Mapa de destinos: el mar. */
    public static final Color MAPA_AGUA = new Color(0xDCEAF7);
    /** Mapa de destinos: la tierra de fondo. */
    public static final Color MAPA_TIERRA = new Color(0xF1F2EC);
    /** Mapa de destinos: los países del catálogo. */
    public static final Color MAPA_PAIS = new Color(0xE2E6DA);
    /** Mapa de destinos: las costas y fronteras. */
    public static final Color MAPA_BORDE = new Color(0xB9C2B0);

    /** El cielo del vuelo, arriba (azul). */
    public static final Color CIELO_ALTO = new Color(0x3B82C4);
    /** El cielo del vuelo, cerca del horizonte (casi blanco). */
    public static final Color CIELO_BAJO = new Color(0xCFE6F7);
    /** La tierra del vuelo, lejos (en el horizonte). */
    public static final Color TIERRA_LEJOS = new Color(0xA7C4A0);
    /** La tierra del vuelo, cerca. */
    public static final Color TIERRA_CERCA = new Color(0x5F8F68);
    /** Las nubes de tormenta del vuelo. */
    public static final Color TORMENTA = new Color(0x475569);

    /** Fondo del menú lateral. */
    public static final Color MENU_FONDO = new Color(0x111827);
    /** Botón del menú con el mouse encima. */
    public static final Color MENU_HOVER = new Color(0x1F2937);
    /** Botón del menú de la sección abierta. */
    public static final Color MENU_SELECCION = new Color(0x273449);
    /** Texto del menú. */
    public static final Color MENU_TEXTO = new Color(0xD1D5DB);
    /** Texto secundario del menú. */
    public static final Color MENU_TEXTO_SUAVE = new Color(0x9CA3AF);

    // Si existe recursos/fuentes/principal.ttf se usa esa fuente; si no, SansSerif
    private static final Font BASE = Recursos.cargarFuente("principal.ttf", new Font("SansSerif", Font.PLAIN, 14));

    /** Títulos de pantalla (20 pt, negrita). */
    public static final Font TITULO = BASE.deriveFont(Font.BOLD, 20f);
    /** Subtítulos (16 pt, negrita). */
    public static final Font SUBTITULO = BASE.deriveFont(Font.BOLD, 16f);
    /** Texto normal (14 pt). */
    public static final Font NORMAL = BASE.deriveFont(Font.PLAIN, 14f);
    /** Texto normal en negrita (14 pt): botones, etiquetas. */
    public static final Font NEGRITA = BASE.deriveFont(Font.BOLD, 14f);
    /** Texto pequeño (12 pt): ayudas, textos largos dentro de cajas. */
    public static final Font PEQUENA = BASE.deriveFont(Font.PLAIN, 12f);
    /** Texto pequeño en negrita (12 pt): códigos dentro de nodos chicos. */
    public static final Font PEQUENA_NEGRITA = BASE.deriveFont(Font.BOLD, 12f);
    /** Texto diminuto en negrita (10 pt): factores de equilibrio y códigos en nodos muy chicos. */
    public static final Font DIMINUTA = BASE.deriveFont(Font.BOLD, 10f);

    private Tema() {
    }

    /**
     * Configura el suavizado según ESTILO_PIXEL. Todo paintComponent debe llamarlo.
     *
     * @param g2 el lápiz que se va a usar para dibujar
     */
    public static void configurar(Graphics2D g2) {
        Object bordes = ESTILO_PIXEL ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON;
        Object textos = ESTILO_PIXEL ? RenderingHints.VALUE_TEXT_ANTIALIAS_OFF : RenderingHints.VALUE_TEXT_ANTIALIAS_ON;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, bordes);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, textos);
    }
}
