package estructuras.gui;

import estructuras.datos.Arreglo;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Colores, fuentes y estilo de dibujo compartidos por toda la interfaz.
 * Cambiar algo aquí cambia el aspecto de toda la aplicación, así que
 * los paneles nunca deben definir sus propios colores ni fuentes.
 *
 * Todo se puede cambiar sin tocar el código en recursos/apariencia.txt (un
 * renglón «CLAVE = valor» por cosa): el estilo (pixel o suave), la escala de
 * los sprites de la interfaz, el tamaño de cada letra y cada color, en
 * #RRGGBB. Lo que no esté en el archivo queda con el valor de aquí. El archivo
 * se lee al abrir el programa. Las letras salen de recursos/fuentes/: la de
 * siempre es principal.ttf, y los títulos usan titulos.ttf si existe.
 */
public final class Tema {

    /** Dónde está el archivo de la apariencia, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/apariencia.txt";

    /** Lo que trae el archivo, de a pares: clave, valor. */
    private static final Arreglo<String[]> LEIDO = leer();

    /**
     * true: estilo pixel art (sin suavizado, bordes nítidos).
     * false: estilo actual, con bordes y textos suavizados.
     * En el archivo: «estilo = pixel» o «estilo = suave».
     */
    public static final boolean ESTILO_PIXEL = "pixel".equalsIgnoreCase(texto("estilo", "suave"));

    /** Cuántos píxeles de pantalla ocupa cada píxel de los marcos y mosaicos (ver Sprites). En el archivo: «escala». */
    public static final int ESCALA_PIXEL = entero("escala", 2, 1, 8);

    /** Tamaño base de los sprites en píxeles (ver recursos/LEEME.md). */
    public static final int TAM_SPRITE = 32;

    /**
     * Qué tan tapado queda un fondo de sprite detrás de los textos, de 0 a 100:
     * sobre ui/fondo_lienzo (el fondo de los dibujos) y detrás del título y de
     * los mensajes de cada pantalla se pone un velo del color PANEL con esa opacidad, para que
     * el texto oscuro se lea aunque el fondo sea oscuro. Con 0, el fondo se ve
     * tal cual. En el archivo: «velo».
     */
    public static final int VELO = entero("velo", 75, 0, 100);

    /** Fondo general de las pantallas. */
    public static final Color FONDO = color("FONDO", 0xF4F5F7);
    /** Fondo de tarjetas y paneles (blanco). */
    public static final Color PANEL = color("PANEL", 0xFFFFFF);
    /** Bordes y líneas divisorias. */
    public static final Color BORDE = color("BORDE", 0xD9DCE1);
    /** Texto principal. */
    public static final Color TEXTO = color("TEXTO", 0x1F2328);
    /** Texto secundario (descripciones, ayudas). */
    public static final Color TEXTO_SUAVE = color("TEXTO_SUAVE", 0x6B7280);
    /** Color principal de botones y elementos destacados. */
    public static final Color PRIMARIO = color("PRIMARIO", 0x2563EB);
    /** Color principal con el mouse encima. */
    public static final Color PRIMARIO_HOVER = color("PRIMARIO_HOVER", 0x1D4ED8);
    /** Color principal al presionar, o para marcar el elemento activo (la cima de una pila...). */
    public static final Color PRIMARIO_PRESIONADO = color("PRIMARIO_PRESIONADO", 0x1E40AF);
    /** Líneas de la cuadrícula del lienzo. */
    public static final Color CUADRICULA = color("CUADRICULA", 0xECEEF1);

    /** Estado correcto: aciertos, asiento libre, maleta revisada. */
    public static final Color EXITO = color("EXITO", 0x16A34A);
    /** Estado de atención (encabezado del tiquete...). */
    public static final Color ADVERTENCIA = color("ADVERTENCIA", 0xD97706);
    /** Estado de error: errores, avisos en rojo. */
    public static final Color PELIGRO = color("PELIGRO", 0xDC2626);

    /** Botones del modo historia (por defecto, el naranja de ADVERTENCIA, que también marca el paso actual en el menú). */
    public static final Color ACENTO = color("ACENTO", ADVERTENCIA.getRGB());
    /** Botón del modo historia con el mouse encima. */
    public static final Color ACENTO_HOVER = color("ACENTO_HOVER", 0xB45309);
    /** Botón del modo historia al presionar. */
    public static final Color ACENTO_PRESIONADO = color("ACENTO_PRESIONADO", 0x92400E);

    /** Mapa de destinos: el mar. */
    public static final Color MAPA_AGUA = color("MAPA_AGUA", 0xDCEAF7);
    /** Mapa de destinos: la tierra de fondo. */
    public static final Color MAPA_TIERRA = color("MAPA_TIERRA", 0xF1F2EC);
    /** Mapa de destinos: los países del catálogo. */
    public static final Color MAPA_PAIS = color("MAPA_PAIS", 0xE2E6DA);
    /** Mapa de destinos: las costas y fronteras. */
    public static final Color MAPA_BORDE = color("MAPA_BORDE", 0xB9C2B0);

    /** El cielo del vuelo, arriba (azul). */
    public static final Color CIELO_ALTO = color("CIELO_ALTO", 0x3B82C4);
    /** El cielo del vuelo, cerca del horizonte (casi blanco). */
    public static final Color CIELO_BAJO = color("CIELO_BAJO", 0xCFE6F7);
    /** La tierra del vuelo, lejos (en el horizonte). */
    public static final Color TIERRA_LEJOS = color("TIERRA_LEJOS", 0xA7C4A0);
    /** La tierra del vuelo, cerca. */
    public static final Color TIERRA_CERCA = color("TIERRA_CERCA", 0x5F8F68);
    /** Las nubes de tormenta del vuelo. */
    public static final Color TORMENTA = color("TORMENTA", 0x475569);

    /** La mesa del oficial de migración (madera). */
    public static final Color MESA = color("MESA", 0xD8B88E);
    /** El borde y la sombra de la mesa. */
    public static final Color MESA_BORDE = color("MESA_BORDE", 0x9C7652);
    /** La maleta abierta, por fuera (cuero). */
    public static final Color MALETA = color("MALETA", 0x5B4636);
    /** El forro de la maleta, por dentro. */
    public static final Color MALETA_FORRO = color("MALETA_FORRO", 0xEFE3D2);

    /** Fondo del menú lateral. */
    public static final Color MENU_FONDO = color("MENU_FONDO", 0x111827);
    /** Botón del menú con el mouse encima. */
    public static final Color MENU_HOVER = color("MENU_HOVER", 0x1F2937);
    /** Botón del menú de la sección abierta. */
    public static final Color MENU_SELECCION = color("MENU_SELECCION", 0x273449);
    /** Texto del menú. */
    public static final Color MENU_TEXTO = color("MENU_TEXTO", 0xD1D5DB);
    /** Texto secundario del menú. */
    public static final Color MENU_TEXTO_SUAVE = color("MENU_TEXTO_SUAVE", 0x9CA3AF);
    /** El texto sobre los botones y las cajas de color (blanco). */
    public static final Color TEXTO_SOBRE_COLOR = color("TEXTO_SOBRE_COLOR", 0xFFFFFF);

    // Si existe recursos/fuentes/principal.ttf se usa esa fuente; si no, SansSerif. Los títulos, titulos.ttf si existe.
    private static final Font BASE = Recursos.cargarFuente("principal.ttf", new Font("SansSerif", Font.PLAIN, 14));
    private static final Font BASE_TITULOS = Recursos.cargarFuente("titulos.ttf", BASE);

    /** Títulos de pantalla (20 pt, negrita; en el archivo, «letra_titulo»). */
    public static final Font TITULO = BASE_TITULOS.deriveFont(Font.BOLD, entero("letra_titulo", 20, 6, 60));
    /** Subtítulos (16 pt, negrita; «letra_subtitulo»). */
    public static final Font SUBTITULO = BASE_TITULOS.deriveFont(Font.BOLD, entero("letra_subtitulo", 16, 6, 60));
    /** Texto normal (14 pt; «letra_normal»). */
    public static final Font NORMAL = BASE.deriveFont(Font.PLAIN, entero("letra_normal", 14, 6, 60));
    /** Texto normal en negrita (14 pt): botones, etiquetas. */
    public static final Font NEGRITA = BASE.deriveFont(Font.BOLD, entero("letra_normal", 14, 6, 60));
    /** Texto pequeño (12 pt; «letra_pequena»): ayudas, textos largos dentro de cajas. */
    public static final Font PEQUENA = BASE.deriveFont(Font.PLAIN, entero("letra_pequena", 12, 6, 60));
    /** Texto pequeño en negrita (12 pt): códigos dentro de nodos chicos. */
    public static final Font PEQUENA_NEGRITA = BASE.deriveFont(Font.BOLD, entero("letra_pequena", 12, 6, 60));
    /** Texto diminuto en negrita (10 pt; «letra_diminuta»): factores de equilibrio y códigos en nodos muy chicos. */
    public static final Font DIMINUTA = BASE.deriveFont(Font.BOLD, entero("letra_diminuta", 10, 6, 60));

    private Tema() {
    }

    /**
     * La apariencia que se usa ahora. true: pixel art (los sprites de la
     * interfaz y, si apariencia.txt dice «estilo = pixel», sin suavizar).
     * false: la clásica, la interfaz dibujada de siempre y suavizada (los
     * retratos, el copiloto, los objetos y los obstáculos conservan su arte).
     * Se elige en Configuración y se guarda con los demás ajustes.
     */
    private static volatile boolean pixelArt = true;

    /**
     * Indica si se usa la apariencia en pixel art (si no, la clásica).
     *
     * @return true con pixel art
     */
    public static boolean isPixelArt() {
        return pixelArt;
    }

    /**
     * Cambia entre la apariencia en pixel art y la clásica. Hay que repintar
     * las ventanas para que se vea.
     *
     * @param activo true para pixel art, false para la clásica
     */
    public static void setPixelArt(boolean activo) {
        pixelArt = activo;
    }

    /**
     * Configura el suavizado según ESTILO_PIXEL (en la apariencia clásica, siempre
     * suavizado). Todo paintComponent debe llamarlo.
     *
     * @param g2 el lápiz que se va a usar para dibujar
     */
    public static void configurar(Graphics2D g2) {
        boolean pixel = ESTILO_PIXEL && pixelArt;
        Object bordes = pixel ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON;
        Object textos = pixel ? RenderingHints.VALUE_TEXT_ANTIALIAS_OFF : RenderingHints.VALUE_TEXT_ANTIALIAS_ON;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, bordes);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, textos);
    }

    /**
     * Indica si la apariencia se leyó de su archivo (si no, todo es lo de por defecto).
     *
     * @return true si recursos/apariencia.txt existía
     */
    public static boolean isLeidoDeArchivo() {
        return LEIDO.longitud() > 0;
    }

    // --- El archivo de la apariencia ---

    /** Lee recursos/apariencia.txt: «clave = valor» por renglón; # es comentario. */
    private static Arreglo<String[]> leer() {
        Arreglo<String[]> pares = new Arreglo<>();
        File archivo = new File(ARCHIVO);
        if (!archivo.isFile()) {
            return pares;
        }
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String renglon = lector.readLine();
            while (renglon != null) {
                String texto = renglon.replace("﻿", "").trim();
                int igual = texto.indexOf('=');
                if (!texto.startsWith("#") && igual > 0) {
                    pares.agregar(new String[] {texto.substring(0, igual).trim(), texto.substring(igual + 1).trim()});
                }
                renglon = lector.readLine();
            }
        } catch (IOException e) {
            System.err.println("No se pudo leer " + archivo + ": " + e.getMessage());
        }
        return pares;
    }

    /** El valor de una clave en el archivo (sin importar mayúsculas), o el de respaldo. */
    private static String texto(String clave, String respaldo) {
        for (int k = LEIDO.longitud() - 1; k >= 0; k--) { // si una clave se repite, gana la última
            if (LEIDO.obtener(k)[0].equalsIgnoreCase(clave)) {
                return LEIDO.obtener(k)[1];
            }
        }
        return respaldo;
    }

    private static int entero(String clave, int respaldo, int minimo, int maximo) {
        try {
            return Math.max(minimo, Math.min(maximo, Integer.parseInt(texto(clave, String.valueOf(respaldo)))));
        } catch (NumberFormatException e) {
            return respaldo;
        }
    }

    /** Un color del archivo, en #RRGGBB (o RRGGBB), o el de respaldo si no está o no se entiende. */
    private static Color color(String clave, int respaldo) {
        String valor = texto(clave, null);
        if (valor != null) {
            String hex = valor.startsWith("#") ? valor.substring(1) : valor;
            try {
                if (hex.length() == 6) {
                    return new Color(Integer.parseInt(hex, 16));
                }
            } catch (NumberFormatException e) {
                // se usa el de respaldo
            }
            System.err.println("Color mal escrito en " + ARCHIVO + ": " + clave + " = " + valor);
        }
        return new Color(respaldo & 0xFFFFFF);
    }
}
