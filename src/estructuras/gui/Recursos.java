package estructuras.gui;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Carga los archivos de la carpeta recursos/ (sprites, imágenes y fuentes).
 *
 * Si un archivo todavía no existe, no pasa nada: cargarSprite y cargarImagen
 * devuelven null (y PanelLienzo.dibujarSprite dibuja una caja en su lugar) y
 * cargarFuente devuelve la fuente de respaldo. Así la aplicación funciona
 * mientras se hace el arte.
 *
 * Cargar un archivo es lento: cada panel debe cargar sus imágenes UNA vez
 * (en el constructor) y guardarlas en un campo, nunca dentro de dibujar().
 */
public final class Recursos {

    private static final String CARPETA = "recursos";

    private Recursos() {
    }

    /**
     * Carga recursos/sprites/[nombre].png (pixel art).
     *
     * @param nombre el nombre del archivo, sin la extensión .png
     * @return la imagen, o null si el archivo no existe o no se puede leer
     */
    public static BufferedImage cargarSprite(String nombre) {
        return leerImagen(new File(CARPETA + "/sprites/" + nombre + ".png"));
    }

    /**
     * Carga recursos/imagenes/[archivo]: fotos e ilustraciones que no son pixel art.
     *
     * @param archivo el nombre del archivo con su extensión, por ejemplo "avion.png"
     * @return la imagen, o null si el archivo no existe o no se puede leer
     */
    public static BufferedImage cargarImagen(String archivo) {
        return leerImagen(new File(CARPETA + "/imagenes/" + archivo));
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

    /**
     * Indica si un archivo de la carpeta recursos/ existe (para contar cuántos sprites hay, por ejemplo).
     *
     * @param ruta la ruta dentro de recursos/, por ejemplo "sprites/copiloto/copiloto_normal.png"
     * @return true si el archivo existe
     */
    public static boolean existe(String ruta) {
        return new File(CARPETA + "/" + ruta).isFile();
    }

    /**
     * Devuelve la carpeta recursos/ (para abrirla desde la aplicación).
     *
     * @return la carpeta, desde donde se abrió el programa
     */
    public static File carpeta() {
        return new File(CARPETA).getAbsoluteFile();
    }

    private static BufferedImage leerImagen(File archivo) {
        if (!archivo.isFile()) {
            return null;
        }
        try {
            return ImageIO.read(archivo);
        } catch (IOException e) {
            System.err.println("No se pudo leer la imagen " + archivo + ": " + e.getMessage());
            return null;
        }
    }
}
