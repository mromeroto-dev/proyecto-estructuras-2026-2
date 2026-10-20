package estructuras.gui;

import java.awt.Color;
import java.awt.Font;

/**
 * Colores y fuentes compartidos por toda la interfaz.
 * Cambiar algo aquí cambia el aspecto de toda la aplicación, así que
 * los paneles nunca deben definir sus propios colores.
 */
public final class Tema {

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

    public static final Font TITULO = new Font("SansSerif", Font.BOLD, 20);
    public static final Font SUBTITULO = new Font("SansSerif", Font.BOLD, 16);
    public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font NEGRITA = new Font("SansSerif", Font.BOLD, 14);
    public static final Font PEQUENA = new Font("SansSerif", Font.PLAIN, 12);

    private Tema() {
    }
}
