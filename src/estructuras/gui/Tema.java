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

    public static final Color FONDO = new Color(0xF4F5F7);
    public static final Color PANEL = new Color(0xFFFFFF);
    public static final Color BORDE = new Color(0xD9DCE1);
    public static final Color TEXTO = new Color(0x1F2328);
    public static final Color TEXTO_SUAVE = new Color(0x6B7280);
    public static final Color PRIMARIO = new Color(0x2563EB);
    public static final Color PRIMARIO_HOVER = new Color(0x1D4ED8);
    public static final Color PRIMARIO_PRESIONADO = new Color(0x1E40AF);
    public static final Color CUADRICULA = new Color(0xECEEF1);

    // Estados (asiento libre/ocupado, aprobado/rechazado, etc.)
    public static final Color EXITO = new Color(0x16A34A);
    public static final Color ADVERTENCIA = new Color(0xD97706);
    public static final Color PELIGRO = new Color(0xDC2626);

    // Menú lateral
    public static final Color MENU_FONDO = new Color(0x111827);
    public static final Color MENU_HOVER = new Color(0x1F2937);
    public static final Color MENU_SELECCION = new Color(0x273449);
    public static final Color MENU_TEXTO = new Color(0xD1D5DB);
    public static final Color MENU_TEXTO_SUAVE = new Color(0x9CA3AF);

    // Si existe recursos/fuentes/principal.ttf se usa esa fuente; si no, SansSerif
    private static final Font BASE = Recursos.cargarFuente("principal.ttf", new Font("SansSerif", Font.PLAIN, 14));

    public static final Font TITULO = BASE.deriveFont(Font.BOLD, 20f);
    public static final Font SUBTITULO = BASE.deriveFont(Font.BOLD, 16f);
    public static final Font NORMAL = BASE.deriveFont(Font.PLAIN, 14f);
    public static final Font NEGRITA = BASE.deriveFont(Font.BOLD, 14f);
    public static final Font PEQUENA = BASE.deriveFont(Font.PLAIN, 12f);

    private Tema() {
    }

    /** Configura el suavizado según ESTILO_PIXEL. Todo paintComponent debe llamarlo. */
    public static void configurar(Graphics2D g2) {
        Object bordes = ESTILO_PIXEL ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON;
        Object textos = ESTILO_PIXEL ? RenderingHints.VALUE_TEXT_ANTIALIAS_OFF : RenderingHints.VALUE_TEXT_ANTIALIAS_ON;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, bordes);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, textos);
    }
}
