package estructuras.gui;

import java.awt.Color;
import java.awt.Font;

/**
 * Colores y fuentes compartidos por toda la interfaz.
 * Cambiar algo aquí cambia el aspecto de toda la aplicación.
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

    public static final Font TITULO = new Font("SansSerif", Font.BOLD, 20);
    public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font NEGRITA = new Font("SansSerif", Font.BOLD, 14);

    private Tema() {
    }
}
