package estructuras.simulacion;

import estructuras.datos.Arreglo;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

/**
 * Lee los archivos de recursos/textos/ (lo que dicen el copiloto y los
 * pasajeros), que se editan con el bloc de notas sin tocar el código:
 *
 * <pre>
 * # Los renglones que empiezan con # son comentarios
 * [nombre de la sección]
 * Una línea posible.
 * Otra línea posible.
 * </pre>
 *
 * Cada renglón que no esté vacío ni sea un comentario es una línea de la
 * última sección que se abrió. El archivo va en UTF-8 (si el bloc de notas le
 * pone la marca del principio, se quita).
 */
final class ArchivoDeTextos {

    private ArchivoDeTextos() {
    }

    /**
     * Lee un archivo de secciones.
     *
     * @param ruta    la ruta del archivo, desde la carpeta del proyecto
     * @param seccion para cada nombre de sección (sin los corchetes), dónde guardar sus líneas, o null si
     *                es una sección que no se conoce (sus renglones se saltan)
     * @return true si el archivo existía y se pudo leer
     */
    static boolean leer(String ruta, Function<String, Arreglo<String>> seccion) {
        File archivo = new File(ruta);
        if (!archivo.isFile()) {
            return false;
        }
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            Arreglo<String> actual = null;
            String renglon = lector.readLine();
            while (renglon != null) {
                String texto = renglon.replace("﻿", "").trim(); // el bloc de notas a veces pone esa marca al principio
                if (texto.startsWith("[") && texto.endsWith("]")) {
                    actual = seccion.apply(texto.substring(1, texto.length() - 1).trim());
                } else if (!texto.isEmpty() && !texto.startsWith("#") && actual != null) {
                    actual.agregar(texto);
                }
                renglon = lector.readLine();
            }
            return true;
        } catch (IOException e) {
            System.err.println("No se pudo leer " + archivo + ": " + e.getMessage());
            return false;
        }
    }
}
