package estructuras.simulacion;

import estructuras.datos.Arreglo;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Random;

/**
 * Las tres casillas de guardado del juego. Cada partida es un archivo de texto
 * («casilla1.txt»...) con un renglón «clave = valor» por dato: el nombre del
 * jugador, la semilla, el primer día, el avión con que quedó y un renglón por
 * ciclo terminado (ver ResumenCiclo). La carpeta no se sube a GitHub (está en
 * .gitignore): las partidas son de cada quien.
 */
public final class Partidas {

    /** Cuántas casillas hay. */
    public static final int CASILLAS = 3;
    /** La carpeta de siempre, desde la carpeta del proyecto. */
    public static final String CARPETA = "partidas";
    /** El nombre más largo que se guarda. */
    public static final int NOMBRE_MAXIMO = 16;

    /**
     * Lo que se muestra de una casilla sin abrir la partida.
     *
     * @param casilla    cuál es, de 1 a CASILLAS
     * @param jugador    el nombre del jugador
     * @param ciclo      el ciclo que sigue, de 1 a Historia.JORNADAS
     * @param caja       con cuánta plata va
     * @param libros     cuánta de esa plata está en los libros (sin la de Atigrardo que no se ha declarado)
     * @param aciertos   las decisiones de migración correctas
     * @param decisiones las decisiones de migración
     * @param fin        el final al que se llegó, o null si no ha terminado
     * @param guardada   cuándo se guardó por última vez
     */
    public record Casilla(int casilla, String jugador, int ciclo, long caja, long libros, int aciertos, int decisiones,
            Historia.Final fin, LocalDate guardada) {

        /**
         * Indica si la partida ya terminó sus ciclos.
         *
         * @return true si ya tiene su final
         */
        public boolean terminada() {
            return fin != null;
        }
    }

    private final File carpeta;
    private Progreso progreso;   // se lee la primera vez que se pide

    /** Usa la carpeta de siempre (CARPETA). */
    public Partidas() {
        this(CARPETA);
    }

    /**
     * Usa otra carpeta (útil para probar).
     *
     * @param carpeta dónde se guardan las casillas
     */
    public Partidas(String carpeta) {
        this.carpeta = new File(carpeta);
    }

    private File archivo(int casilla) {
        if (casilla < 1 || casilla > CASILLAS) {
            throw new IllegalArgumentException("Las casillas van de 1 a " + CASILLAS);
        }
        return new File(carpeta, "casilla" + casilla + ".txt");
    }

    /**
     * Devuelve lo que se ha desbloqueado entre todas las partidas. La primera
     * vez, se cuentan también los finales de las partidas ya terminadas.
     *
     * @return los finales y los logros
     */
    public Progreso getProgreso() {
        if (progreso == null) {
            progreso = new Progreso(carpeta);
            for (int c = 1; c <= CASILLAS; c++) {
                Casilla casilla = ver(c);
                if (casilla != null && casilla.terminada()) {
                    progreso.agregarFinal(casilla.fin());
                }
            }
        }
        return progreso;
    }

    // --- Consultar y borrar ---

    /**
     * Devuelve lo que hay en una casilla, para el menú.
     *
     * @param casilla de 1 a CASILLAS
     * @return sus datos, o null si está vacía (o su archivo no se entiende)
     */
    public Casilla ver(int casilla) {
        Partida p = leer(casilla);
        if (p == null) {
            return null;
        }
        Arreglo<ResumenCiclo> ciclos = p.getPasados();
        long caja = Economia.CAPITAL_INICIAL;
        int aciertos = 0;
        int decisiones = 0;
        int favores = 0;
        for (int k = 0; k < ciclos.longitud(); k++) {
            favores += ciclos.obtener(k).getFavores();
            caja += ciclos.obtener(k).getGanancia();
            aciertos += ciclos.obtener(k).getAciertos();
            decisiones += ciclos.obtener(k).getAciertos() + ciclos.obtener(k).getErrores();
        }
        boolean terminada = ciclos.longitud() >= Historia.JORNADAS;
        long libros = Historia.enLibros(ciclos, ciclos.longitud());
        return new Casilla(casilla, p.getJugador(), Math.min(Historia.JORNADAS, ciclos.longitud() + 1), caja, libros, aciertos,
                decisiones, terminada ? Historia.finalPara(aciertos, decisiones, libros, favores,
                        ciclos.obtener(ciclos.longitud() - 1).getSospecha(), new Encargos().getParaSocio()) : null,
                java.time.Instant.ofEpochMilli(archivo(casilla).lastModified()).atZone(java.time.ZoneId.systemDefault())
                        .toLocalDate());
    }

    /**
     * Borra la partida de una casilla.
     *
     * @param casilla de 1 a CASILLAS
     * @return true si había una y se borró
     */
    public boolean borrar(int casilla) {
        boolean borrada = archivo(casilla).delete();
        if (borrada) {
            getProgreso().lograr(Logro.RM_RF);
        }
        return borrada;
    }

    // --- Crear y abrir ---

    /**
     * Crea una partida nueva en una casilla y la guarda (si había otra, la reemplaza).
     *
     * @param casilla de 1 a CASILLAS
     * @param jugador el nombre del jugador (si está en blanco, «Capitán»)
     * @return la partida, sin empezar (ver Partida.empezar)
     */
    public Partida nueva(int casilla, String jugador) {
        return nueva(casilla, jugador, new Random().nextLong() >>> 16);
    }

    /**
     * Crea una partida con una semilla dada (útil para probar).
     *
     * @param casilla de 1 a CASILLAS
     * @param jugador el nombre del jugador
     * @param semilla la semilla de los eventos de la partida
     * @return la partida, sin empezar
     */
    public Partida nueva(int casilla, String jugador, long semilla) {
        File f = archivo(casilla);
        if (f.isFile() && leer(casilla) == null) {
            // Un archivo que no se entiende se ve como una casilla vacía: antes de reemplazarlo, se guarda aparte
            f.renameTo(new File(carpeta, f.getName() + ".dañado"));
        }
        getProgreso().revisarNombre(jugador);
        Partida p = new Partida(this, casilla, nombre(jugador), semilla, LocalDate.now());
        guardar(p);
        return p;
    }

    /**
     * Lee la partida de una casilla.
     *
     * @param casilla de 1 a CASILLAS
     * @return la partida, sin empezar (ver Partida.empezar), o null si la casilla está vacía o no se entiende
     */
    public Partida abrir(int casilla) {
        return leer(casilla);
    }

    private static String nombre(String escrito) {
        String limpio = escrito == null ? "" : escrito.replaceAll("[\\p{Cntrl}{}|=]", "").trim();
        if (limpio.isEmpty()) {
            return "Capitán";
        }
        return limpio.length() > NOMBRE_MAXIMO ? limpio.substring(0, NOMBRE_MAXIMO).trim() : limpio;
    }

    // --- El archivo ---

    /**
     * Guarda una partida en su casilla. Primero se escribe en un archivo
     * aparte y luego se cambia por el anterior: si algo falla a la mitad, la
     * partida de antes no se daña.
     *
     * @param p la partida
     * @return true si se pudo guardar
     */
    boolean guardar(Partida p) {
        File destino = archivo(p.getCasilla());
        File temporal = new File(carpeta, destino.getName() + ".nuevo");
        try {
            Files.createDirectories(carpeta.toPath());
            try (Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(temporal), StandardCharsets.UTF_8))) {
                w.write("# Partida guardada de la historia. Se escribe sola al empezar cada ciclo. No se sube a GitHub.\n");
                w.write("jugador = " + p.getJugador() + "\n");
                w.write("semilla = " + p.getSemilla() + "\n");
                w.write("primerDia = " + p.getPrimerDia() + "\n");
                w.write("intro = " + (p.isIntroVista() ? 1 : 0) + "\n");
                w.write("avion = " + p.getAvion() + "\n");
                Arreglo<ResumenCiclo> ciclos = p.getPasados();
                for (int k = 0; k < ciclos.longitud(); k++) {
                    w.write("ciclo = " + ciclos.obtener(k).escribir() + "\n");
                }
            }
            Files.move(temporal.toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.err.println("No se pudo guardar la partida en " + destino + ": " + e.getMessage());
            return false;
        }
    }

    private Partida leer(int casilla) {
        File f = archivo(casilla);
        if (!f.isFile()) {
            return null;
        }
        String jugador = "";
        String avion = "";
        long semilla = 0;
        boolean intro = false;
        LocalDate primerDia = LocalDate.now();
        Arreglo<ResumenCiclo> ciclos = new Arreglo<>();
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String renglon = lector.readLine();
            while (renglon != null) {
                String texto = renglon.replace("\uFEFF", "").trim();
                int igual = texto.indexOf('=');
                if (!texto.startsWith("#") && igual > 0) {
                    String valor = texto.substring(igual + 1).trim();
                    switch (texto.substring(0, igual).trim()) {
                        case "jugador" -> jugador = valor;
                        case "semilla" -> semilla = Long.parseLong(valor);
                        case "primerDia" -> primerDia = LocalDate.parse(valor);
                        case "intro" -> intro = valor.equals("1");
                        case "avion" -> avion = valor;
                        case "ciclo" -> {
                            if (ciclos.longitud() < Historia.JORNADAS) {
                                ciclos.agregar(ResumenCiclo.leer(valor));
                            }
                        }
                        default -> { } // una clave que no se conoce se salta
                    }
                }
                renglon = lector.readLine();
            }
        } catch (IOException | IllegalArgumentException | DateTimeParseException e) {
            System.err.println("No se pudo leer la partida de " + f + ": " + e.getMessage());
            return null;
        }
        Partida p = new Partida(this, casilla, nombre(jugador), semilla, primerDia);
        p.poner(intro, avion, ciclos);
        return p;
    }
}
