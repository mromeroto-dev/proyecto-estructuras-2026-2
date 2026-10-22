package estructuras.gui;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Carga los archivos de la carpeta recursos/ (sprites y fuentes).
 *
 * Si un archivo todavía no existe, no pasa nada: cargarSprite devuelve null
 * (y PanelLienzo.dibujarSprite dibuja una caja en su lugar) y cargarFuente
 * devuelve la fuente de respaldo. Así la aplicación funciona mientras se
 * hace el arte.
 *
 * Cargar un archivo es lento: cada panel debe cargar sus sprites UNA vez
 * (en el constructor) y guardarlos en un campo, nunca dentro de dibujar().
 */
public final class Recursos {

    private static final String CARPETA = "recursos";

    private Recursos() {
    }

    /**
     * Carga recursos/sprites/[nombre].png.
     *
     * @param nombre el nombre del archivo, sin la extensión .png
     * @return la imagen, o null si el archivo no existe o no se puede leer
     */
    public static BufferedImage cargarSprite(String nombre) {
        File archivo = new File(CARPETA + "/sprites/" + nombre + ".png");
        if (!archivo.isFile()) {
            return null;
        }
        try {
            return ImageIO.read(archivo);
        } catch (IOException e) {
            System.err.println("No se pudo leer el sprite " + archivo + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Carga recursos/fuentes/[archivo] (.ttf) con el estilo y el tamaño del respaldo.
     *
     * @param archivo  el nombre del archivo, por ejemplo "principal.ttf"
     * @param respaldo la fuente que se usa si el archivo no existe o no se puede leer
     * @return la fuente cargada, o el respaldo
     */
    public static Font cargarFuente(String archivo, Font respaldo) {
        File ruta = new File(CARPETA + "/fuentes/" + archivo);
        if (!ruta.isFile()) {
            return respaldo;
        }
        try {
            return Font.createFont(Font.TRUETYPE_FONT, ruta).deriveFont(respaldo.getStyle(), respaldo.getSize2D());
        } catch (IOException | FontFormatException e) {
            System.err.println("No se pudo leer la fuente " + ruta + ": " + e.getMessage());
            return respaldo;
        }
    }
}
