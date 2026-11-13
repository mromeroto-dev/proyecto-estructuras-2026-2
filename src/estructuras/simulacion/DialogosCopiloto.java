package estructuras.simulacion;

import estructuras.datos.Arreglo;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/**
 * Lo que dice el copiloto durante el vuelo. Las líneas salen del archivo
 * recursos/textos/copiloto.txt, para poder cambiarlas sin tocar el código:
 *
 * <pre>
 * # Los renglones que empiezan con # son comentarios
 * [saludo]
 * Buenos días, capitán. Rumbo a {destino}.
 * [al azar]
 * Todo en orden por aquí.
 * </pre>
 *
 * Cada sección es un momento (ver Momento) y cada renglón, una línea
 * posible: se elige una al azar, sin repetir la última. En las líneas se
 * pueden usar comodines entre llaves ({destino}, {obstaculo}, {lado},
 * {maniobra}, {litros}, {intervenciones}, {multa}, {multas}, {multadas}),
 * que se cambian por su valor.
 *
 * Si el archivo no existe, o a una sección le faltan líneas, se usan las de
 * respaldo de esa sección.
 */
public final class DialogosCopiloto {

    /** Dónde está el archivo de las líneas, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/copiloto.txt";

    /** Los momentos en que habla el copiloto: cada uno es una sección del archivo. */
    public enum Momento {
        /** Al despegar. Comodín: {destino}. */
        SALUDO("saludo", "Buenos días, capitán. Rumbo a {destino}: yo vigilo el radar.",
                "Despegue limpio. Próxima parada: {destino}."),
        /** Cada tanto, cuando no pasa nada. Comodín: {destino}. */
        AL_AZAR("al azar", "Todo en orden por aquí.", "¿Ya probó el café de a bordo? Yo tampoco lo recomiendo.",
                "Buen día para volar.", "Los pasajeros van tranquilos."),
        /** Cuando un obstáculo ya se ve. Comodines: {obstaculo}, {lado}, {maniobra}. */
        AVISO("aviso", "¡Atención! {obstaculo} {lado}.", "Ojo: {obstaculo} {lado}.", "Radar: {obstaculo} {lado}."),
        /** Cuando el capitán lo esquiva a tiempo. */
        ESQUIVADO("esquivado", "¡Bien esquivado!", "Limpio, capitán.", "Ni se movió el café."),
        /** Cuando el capitán no reacciona y el copiloto esquiva. Comodines: {obstaculo}, {litros}. */
        TARDE("interviene tarde", "¡Mío! Tomo el control... Listo. Gastamos {litros} L en la maniobra.",
                "Se nos venía encima: maniobré yo. {litros} L menos."),
        /** Cuando el capitán gira hacia donde no era y el copiloto corrige. Comodines: {maniobra}, {litros}. */
        EQUIVOCADA("interviene equivocada", "¡Por ahí no! Había que {maniobra}. Corrijo yo: {litros} L de más.",
                "Hacia el otro lado, capitán. Ya corregí: {litros} L."),
        /** Cuando el capitán maniobra sin alerta y lo multan. Comodines: {multa}, {multas}, {multadas}. */
        SIN_ALERTA("sin alerta", "¿Y eso? No había nada. La Aerocivil nos multa: {multa}.",
                "Capitán, maniobrar sin motivo cuesta {multa} de multa."),
        /** Cuando el radar se llena y no cabe otro obstáculo. */
        RADAR_LLENO("radar lleno", "El radar está lleno: no cabe uno más hasta que pasemos alguno.",
                "Radar copado, capitán."),
        /** Cuando las maniobras ya se están comiendo la reserva. */
        RESERVA("reserva", "Capitán, con estas maniobras vamos a llegar tocando la reserva.",
                "Ojo con el combustible: ya vamos por la reserva."),
        /** Cuando el combustible ya no alcanza para llegar. */
        SIN_COMBUSTIBLE("sin combustible", "Capitán... con lo que queda no llegamos. Voy buscando dónde aterrizar.",
                "No alcanza el combustible: nos toca un aterrizaje de emergencia."),
        /** Cuando el capitán le deja el vuelo al copiloto. */
        PILOTO_AUTOMATICO("lo deja volar", "Entendido, yo lo llevo. Eso sí: mis maniobras gastan combustible.",
                "Mío el avión. Descanse, capitán."),
        /** Al llegar sin que el copiloto interviniera. Comodín: {destino}. */
        LLEGADA_BIEN("llegada bien", "Aterrizamos en {destino} sin que yo tocara nada. Vuelo perfecto.",
                "{destino} a la vista y ni una intervención. Impecable."),
        /** Al llegar con intervenciones. Comodines: {destino}, {intervenciones}, {litros}. */
        LLEGADA_REGULAR("llegada regular", "Llegamos a {destino}. Intervine {intervenciones} veces: {litros} L de más.",
                "{destino}. Me debe {intervenciones} maniobras, capitán."),
        /** Al llegar, si hubo multas (va después de la línea de llegada). Comodines: {multas}, {multadas}. */
        MULTAS_AL_LLEGAR("multas al llegar", "Y llegan {multadas} multas por maniobrar sin motivo: {multas}.",
                "La Aerocivil ya mandó la cuenta: {multas}.");

        private final String seccion;
        private final String[] respaldo;

        Momento(String seccion, String... respaldo) {
            this.seccion = seccion;
            this.respaldo = respaldo;
        }

        /**
         * Devuelve el nombre de la sección en el archivo, sin los corchetes.
         *
         * @return por ejemplo "al azar"
         */
        public String seccion() {
            return seccion;
        }
    }

    private final Arreglo<Arreglo<String>> lineas = new Arreglo<>(); // por momento.ordinal()
    private final int[] ultima;      // la última que se dijo de cada momento, para no repetirla
    private boolean leidoDeArchivo;

    /** Lee las líneas del archivo de siempre (ARCHIVO). */
    public DialogosCopiloto() {
        this(ARCHIVO);
    }

    /**
     * Lee las líneas de un archivo. Si no existe o no se puede leer, quedan las de respaldo.
     *
     * @param ruta la ruta del archivo
     */
    public DialogosCopiloto(String ruta) {
        Momento[] momentos = Momento.values();
        ultima = new int[momentos.length];
        for (int m = 0; m < momentos.length; m++) {
            lineas.agregar(new Arreglo<>());
            ultima[m] = -1;
        }
        leer(new File(ruta));
        for (Momento m : momentos) {
            Arreglo<String> suyas = lineas.obtener(m.ordinal());
            if (suyas.esVacio()) {
                for (String linea : m.respaldo) {
                    suyas.agregar(linea);
                }
            }
        }
    }

    private void leer(File archivo) {
        if (!archivo.isFile()) {
            return;
        }
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            Arreglo<String> actual = null;
            String renglon = lector.readLine();
            while (renglon != null) {
                String texto = renglon.replace("﻿", "").trim(); // el bloc de notas a veces pone esa marca al principio
                if (texto.startsWith("[") && texto.endsWith("]")) {
                    actual = seccion(texto.substring(1, texto.length() - 1).trim());
                } else if (!texto.isEmpty() && !texto.startsWith("#") && actual != null) {
                    actual.agregar(texto);
                }
                renglon = lector.readLine();
            }
            leidoDeArchivo = true;
        } catch (IOException e) {
            System.err.println("No se pudo leer " + archivo + ": " + e.getMessage());
        }
    }

    /** Las líneas de la sección con ese nombre (sin importar mayúsculas), o null si no es de ningún momento. */
    private Arreglo<String> seccion(String nombre) {
        for (Momento m : Momento.values()) {
            if (m.seccion.equalsIgnoreCase(nombre)) {
                return lineas.obtener(m.ordinal());
            }
        }
        return null; // una sección que no conocemos: sus renglones se saltan
    }

    /**
     * Elige al azar una línea de un momento (distinta de la última que se
     * dijo, si hay más de una) y le cambia los comodines.
     *
     * @param momento    cuándo habla
     * @param azar       de dónde sale la elección
     * @param reemplazos los comodines y sus valores, de a pares: "destino", "Lima", "litros", "380"...
     * @return la línea, lista para mostrar
     */
    public String decir(Momento momento, Random azar, String... reemplazos) {
        Arreglo<String> suyas = lineas.obtener(momento.ordinal());
        int i = azar.nextInt(suyas.longitud());
        if (suyas.longitud() > 1 && i == ultima[momento.ordinal()]) {
            i = (i + 1) % suyas.longitud();
        }
        ultima[momento.ordinal()] = i;
        String linea = suyas.obtener(i);
        for (int k = 0; k + 1 < reemplazos.length; k += 2) {
            linea = linea.replace("{" + reemplazos[k] + "}", reemplazos[k + 1]);
        }
        return linea;
    }

    /**
     * Devuelve cuántas líneas hay para un momento.
     *
     * @param momento el momento
     * @return cuántas líneas tiene (al menos una)
     */
    public int cuantas(Momento momento) {
        return lineas.obtener(momento.ordinal()).longitud();
    }

    /**
     * Indica si las líneas se leyeron del archivo (si no, todas son las de respaldo).
     *
     * @return true si el archivo existía y se pudo leer
     */
    public boolean isLeidoDeArchivo() {
        return leidoDeArchivo;
    }
}
