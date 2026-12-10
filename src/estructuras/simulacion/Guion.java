package estructuras.simulacion;

import estructuras.datos.Arreglo;

/**
 * El guion de la historia: los diálogos, que salen de
 * recursos/textos/historia.txt para cambiarlos sin tocar el código:
 *
 * <pre>
 * [personajes]
 * Atigrardo = millonario
 * [intro]
 * {@literal @}escena salon
 * Profe Jonatan: Y si el nodo queda desbalanceado, rotamos.
 * {@literal @}efecto zzz
 * {jugador} (dormido): zzzzz...
 * </pre>
 *
 * Cada sección es una escena. Un renglón «Personaje (gesto): texto» es algo
 * que alguien dice (el gesto es opcional y elige su sprite), y los que
 * empiezan con @ son indicaciones: «@escena» cambia el fondo, «@efecto» hace
 * que pase algo (ver PantallaDialogo) y «@titular» pone un letrero de noticiero
 * hasta que cambie el fondo. Los comodines entre llaves ({jugador},
 * {aerolinea}, {final}...) se cambian por su valor.
 *
 * La sección [personajes] dice qué dibujo usa cada uno (la carpeta de sus
 * sprites, ver Sprites): quien no esté ahí no tiene dibujo, como el narrador.
 */
public final class Guion {

    /** Dónde está el archivo, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/historia.txt";

    /** Cuando el archivo no existe: lo mínimo para que la historia se entienda. */
    private static final String[] INTRO_DE_RESPALDO = {
        "@escena salon",
        "Narrador: Clase de Estructuras de Datos, siete de la mañana.",
        "Profe Jonatan: Y si el nodo queda desbalanceado, rotamos.",
        "@efecto zzz",
        "{jugador} (dormido): zzzzz...",
        "@efecto celular",
        "Narrador: Suena el celular.",
        "@escena pasillo",
        "Atigrardo: ¡{jugador}! Compré una aerolínea y no sé manejarla. ¿La diriges por mí?",
    };
    private static final String[][] PERSONAJES_DE_RESPALDO = {{"Profe Jonatan", "profesor"}, {"{jugador}", "jugador"},
        {"Atigrardo", "millonario"}, {"Técnico", "tecnico"}, {"DIAN", "dian"}, {"Estela Nodo", "presentadora"}};

    /** Qué es un renglón de una escena. */
    public enum Tipo {
        /** Alguien dice algo. */
        DICE,
        /** Cambia el fondo. */
        ESCENA,
        /** Pasa algo. */
        EFECTO,
        /** Sale un titular, como en un noticiero. */
        TITULAR
    }

    /**
     * Un renglón de una escena.
     *
     * @param tipo   qué es
     * @param quien  quién lo dice (con los comodines ya cambiados), o "" si no lo dice nadie
     * @param dibujo la carpeta de los sprites de quien habla (por ejemplo "millonario"), o "" si no tiene
     * @param gesto  el gesto con que lo dice, por ejemplo "contento" ("" = normal)
     * @param texto  lo que dice, el titular, o el nombre de la escena o del efecto
     */
    public record Linea(Tipo tipo, String quien, String dibujo, String gesto, String texto) {
    }

    private final Secciones secciones;

    /** Lee el guion de siempre (ARCHIVO). */
    public Guion() {
        this(ARCHIVO);
    }

    /**
     * Lee el guion de un archivo.
     *
     * @param ruta la ruta del archivo
     */
    public Guion(String ruta) {
        secciones = new Secciones(ruta);
    }

    /**
     * Devuelve una escena, lista para mostrarla.
     *
     * @param nombre     la sección, por ejemplo "intro" o "ciclo 2"
     * @param reemplazos los comodines y sus valores, de a pares: "jugador", "Marlon"...
     * @return sus renglones (vacío si el guion no la tiene)
     */
    public Arreglo<Linea> escena(String nombre, String... reemplazos) {
        Arreglo<String> renglones = secciones.lineas(nombre);
        if (renglones.esVacio() && !secciones.isLeido() && nombre.equals("intro")) {
            renglones = new Arreglo<>();
            for (String r : INTRO_DE_RESPALDO) {
                renglones.agregar(r);
            }
        }
        return lineas(renglones, reemplazos);
    }

    /**
     * Entiende una escena que no está en el archivo del guion (por ejemplo, la del noticiero).
     *
     * @param renglones  sus renglones
     * @param reemplazos los comodines y sus valores, de a pares
     * @return la escena, lista para mostrarla
     */
    public Arreglo<Linea> lineas(Arreglo<String> renglones, String... reemplazos) {
        Arreglo<Linea> escena = new Arreglo<>();
        for (int k = 0; k < renglones.longitud(); k++) {
            escena.agregar(entender(renglones.obtener(k), reemplazos));
        }
        return escena;
    }

    /**
     * Devuelve una línea al azar de una sección (por ejemplo, lo que dice
     * Atigrardo al ver el balance).
     *
     * @param nombre     la sección
     * @param azar       de dónde sale la elección
     * @param reemplazos los comodines y sus valores, de a pares
     * @return la línea, o null si la sección no tiene ninguna
     */
    public Linea alAzar(String nombre, java.util.Random azar, String... reemplazos) {
        Arreglo<String> renglones = secciones.lineas(nombre);
        return renglones.esVacio() ? null : entender(renglones.obtener(azar.nextInt(renglones.longitud())), reemplazos);
    }

    /**
     * Entiende un renglón suelto, que no está en el archivo del guion (por
     * ejemplo, lo que dice Atigrardo al pedir un encargo).
     *
     * @param renglon    el renglón, por ejemplo "Atigrardo (contento): ¡Plata!"
     * @param reemplazos los comodines y sus valores, de a pares
     * @return el renglón, listo para mostrarlo
     */
    public Linea linea(String renglon, String... reemplazos) {
        return entender(renglon, reemplazos);
    }

    private Linea entender(String renglon, String[] reemplazos) {
        if (renglon.startsWith("@")) {
            int espacio = renglon.indexOf(' ');
            String orden = espacio < 0 ? renglon.substring(1) : renglon.substring(1, espacio);
            String valor = espacio < 0 ? "" : renglon.substring(espacio + 1).trim();
            if (orden.equalsIgnoreCase("titular")) {
                return new Linea(Tipo.TITULAR, "", "", "", cambiar(valor, reemplazos));
            }
            return new Linea(orden.equalsIgnoreCase("escena") ? Tipo.ESCENA : Tipo.EFECTO, "", "", "", valor);
        }
        int dosPuntos = renglon.indexOf(": ");
        if (dosPuntos < 0) {
            return new Linea(Tipo.DICE, "", "", "", cambiar(renglon, reemplazos)); // un renglón suelto lo dice el narrador
        }
        String quien = renglon.substring(0, dosPuntos).trim();
        String gesto = "";
        int abre = quien.lastIndexOf('(');
        if (abre > 0 && quien.endsWith(")")) {
            gesto = quien.substring(abre + 1, quien.length() - 1).trim();
            quien = quien.substring(0, abre).trim();
        }
        String dibujo = dibujoDe(quien);
        boolean narrador = quien.equalsIgnoreCase("Narrador");
        return new Linea(Tipo.DICE, narrador ? "" : cambiar(quien, reemplazos), dibujo, gesto,
                cambiar(renglon.substring(dosPuntos + 2).trim(), reemplazos));
    }

    /** La carpeta de los sprites de un personaje, como está en [personajes] ("" si no está). */
    private String dibujoDe(String quien) {
        Arreglo<String> personajes = secciones.lineas("personajes");
        for (int k = 0; k < personajes.longitud(); k++) {
            int igual = personajes.obtener(k).indexOf('=');
            if (igual > 0 && personajes.obtener(k).substring(0, igual).trim().equalsIgnoreCase(quien)) {
                return personajes.obtener(k).substring(igual + 1).trim();
            }
        }
        if (personajes.esVacio()) {
            for (String[] p : PERSONAJES_DE_RESPALDO) {
                if (p[0].equalsIgnoreCase(quien)) {
                    return p[1];
                }
            }
        }
        return "";
    }

    private static String cambiar(String texto, String[] reemplazos) {
        String salida = texto;
        for (int k = 0; k + 1 < reemplazos.length; k += 2) {
            salida = salida.replace("{" + reemplazos[k] + "}", reemplazos[k + 1]);
        }
        return salida;
    }
}
