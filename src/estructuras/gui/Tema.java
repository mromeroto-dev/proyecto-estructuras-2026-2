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

    /** El botón de seguir del juego y lo que se resalta (por defecto, el naranja de ADVERTENCIA). */
    public static final Color ACENTO = color("ACENTO", ADVERTENCIA.getRGB());
    /** El color de acento, más oscuro. */
    public static final Color ACENTO_HOVER = color("ACENTO_HOVER", 0xB45309);
    /** El color de acento, todavía más oscuro. */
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
    /** La hoja del manual del oficial (azul muy claro). */
    public static final Color MANUAL = color("MANUAL", 0xDDEBFF);
    /** El sitio de la mesa donde se ponen los objetos que se sacan (azul claro). */
    public static final Color BANDEJA = color("BANDEJA", 0xB4D2FA);
    /** La casilla de un objeto ya visto, en la maleta o en la mesa. */
    public static final Color OBJETO = color("OBJETO", 0xF4F9FF);
    /** El borde del manual, de la bandeja y de los objetos. */
    public static final Color MANUAL_BORDE = color("MANUAL_BORDE", 0x5C86C4);
    /** Migración: la gente que Atigrardo pide dejar pasar. */
    public static final Color ESPECIAL_RECOMENDADO = color("ESPECIAL_RECOMENDADO", 0xC9A227);
    /** Migración: la DIAN. */
    public static final Color ESPECIAL_DIAN = color("ESPECIAL_DIAN", 0x1F3A5F);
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

    /** El juego: lo que se ve detrás de los puestos y de las pantallas oscuras. */
    public static final Color JUEGO_FONDO = color("JUEGO_FONDO", 0x16203A);
    /** El juego: la barra de abajo y la de arriba. */
    public static final Color JUEGO_BARRA = color("JUEGO_BARRA", 0x273250);
    /** El juego: el borde oscuro de los botones, los puestos y las letras grandes. */
    public static final Color JUEGO_BORDE = color("JUEGO_BORDE", 0x0D1326);
    /** El juego: el texto sobre lo oscuro. */
    public static final Color JUEGO_TEXTO = color("JUEGO_TEXTO", 0xF8FAFC);
    /** El juego: el texto secundario sobre lo oscuro. */
    public static final Color JUEGO_TEXTO_SUAVE = color("JUEGO_TEXTO_SUAVE", 0xB6C2DA);
    /** El juego: las estrellas, la plata y lo que brilla. */
    public static final Color JUEGO_ORO = color("JUEGO_ORO", 0xFFC83D);
    /** Un puesto al que todavía no se llega. */
    public static final Color PUESTO_BLOQUEADO = color("PUESTO_BLOQUEADO", 0x6B7488);
    /** Un puesto ya hecho. */
    public static final Color PUESTO_HECHO = color("PUESTO_HECHO", 0x2FA84F);
    /** El puesto del índice. */
    public static final Color PUESTO_INDICE = color("PUESTO_INDICE", 0x8B5CF6);
    /** El puesto de las rutas. */
    public static final Color PUESTO_RUTAS = color("PUESTO_RUTAS", 0x2F7DEB);
    /** El puesto de la pista. */
    public static final Color PUESTO_PISTA = color("PUESTO_PISTA", 0xF2802B);
    /** El puesto de los asientos. */
    public static final Color PUESTO_ASIENTOS = color("PUESTO_ASIENTOS", 0xE64C8F);
    /** El puesto de migración. */
    public static final Color PUESTO_MIGRACION = color("PUESTO_MIGRACION", 0xD93A3A);
    /** El puesto de abordaje. */
    public static final Color PUESTO_ABORDAJE = color("PUESTO_ABORDAJE", 0xDDA514);
    /** El puesto del vuelo. */
    public static final Color PUESTO_VUELO = color("PUESTO_VUELO", 0x12A5D6);
    /** El cuadro de diálogo: el papel. */
    public static final Color DIALOGO_FONDO = color("DIALOGO_FONDO", 0xFFF6E3);
    /** El cuadro de diálogo: el borde. */
    public static final Color DIALOGO_BORDE = color("DIALOGO_BORDE", 0x5B4636);
    /** El cuadro de diálogo: las letras. */
    public static final Color DIALOGO_TEXTO = color("DIALOGO_TEXTO", 0x2B2118);
    /** Los escenarios sin sprite: la pared. */
    public static final Color ESCENA_PARED = color("ESCENA_PARED", 0xEEDFC2);
    /** Los escenarios sin sprite: el piso. */
    public static final Color ESCENA_PISO = color("ESCENA_PISO", 0xB98A5C);
    /** Los escenarios sin sprite: el tablero del salón. */
    public static final Color ESCENA_TABLERO = color("ESCENA_TABLERO", 0x23614A);
    /** Los personajes sin sprite: la piel. */
    public static final Color PERSONAJE_PIEL = color("PERSONAJE_PIEL", 0xE3AE82);
    /** Los personajes sin sprite: el pelo. */
    public static final Color PERSONAJE_PELO = color("PERSONAJE_PELO", 0x37261B);
    /** Los personajes sin sprite: el traje de Atigrardo. */
    public static final Color PERSONAJE_TRAJE = color("PERSONAJE_TRAJE", 0x2C2A4A);
    /** Los personajes sin sprite: el overol del técnico. */
    public static final Color PERSONAJE_OVEROL = color("PERSONAJE_OVEROL", 0xD9822B);
    /** Los personajes sin sprite: la ropa de los demás. */
    public static final Color PERSONAJE_ROPA = color("PERSONAJE_ROPA", 0x4B7F9E);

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

    /** El juego: el título del menú y los carteles (46 pt; «letra_juego_titulo»). */
    public static final Font JUEGO_TITULO = BASE_TITULOS.deriveFont(Font.BOLD, entero("letra_juego_titulo", 46, 10, 120));
    /** El juego: los títulos de las pantallas (26 pt; «letra_juego_subtitulo»). */
    public static final Font JUEGO_SUBTITULO = BASE_TITULOS.deriveFont(Font.BOLD, entero("letra_juego_subtitulo", 26, 8, 80));
    /** El juego: los botones y los nombres de los puestos (17 pt; «letra_juego_boton»). */
    public static final Font JUEGO_BOTON = BASE_TITULOS.deriveFont(Font.BOLD, entero("letra_juego_boton", 17, 8, 60));
    /** El juego: lo que dicen los personajes (19 pt; «letra_juego_dialogo»). */
    public static final Font JUEGO_DIALOGO = BASE.deriveFont(Font.PLAIN, entero("letra_juego_dialogo", 19, 8, 60));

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
