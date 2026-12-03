package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.simulacion.Historia.Final;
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
import java.util.function.Consumer;

/**
 * Lo que se va desbloqueando entre todas las partidas: los finales a los que
 * ya se llegó (que desbloquean aviones, ver Flota) y los logros. No se pierde
 * al borrar una partida. Se guarda en «progreso.txt», en la carpeta de las
 * partidas, que no se sube a GitHub.
 */
public final class Progreso {

    /** El nombre del archivo, dentro de la carpeta de las partidas. */
    public static final String ARCHIVO = "progreso.txt";

    private final File archivo;   // null: no se guarda
    private final Arreglo<Final> finales = new Arreglo<>();                       // en el orden en que se consiguieron
    private final LocalDate[] logrados = new LocalDate[Logro.values().length];    // cuándo se logró cada uno (o null)
    private final Arreglo<Consumer<Logro>> oyentes = new Arreglo<>();

    /** Un progreso que empieza vacío y no se guarda (útil para probar). */
    public Progreso() {
        archivo = null;
    }

    /**
     * Lee el progreso de una carpeta (si no hay, empieza vacío).
     *
     * @param carpeta la carpeta de las partidas
     */
    public Progreso(File carpeta) {
        archivo = new File(carpeta, ARCHIVO);
        leer();
    }

    /**
     * Registra una acción que se ejecuta cada vez que se consigue un logro.
     *
     * @param oyente lo que se ejecuta, con el logro
     */
    public void alLograr(Consumer<Logro> oyente) {
        oyentes.agregar(oyente);
    }

    // --- Desbloquear ---

    /**
     * Consigue un logro (si ya se tenía, no pasa nada).
     *
     * @param l el logro
     * @return true si es nuevo
     */
    public boolean lograr(Logro l) {
        if (hay(l)) {
            return false;
        }
        logrados[l.ordinal()] = LocalDate.now();
        guardar();
        for (int k = 0; k < oyentes.longitud(); k++) {
            oyentes.obtener(k).accept(l);
        }
        if (cuantos() == Logro.values().length - 1) {
            lograr(Logro.GRADO);   // ya están todos los demás
        }
        return true;
    }

    /**
     * Anota que se llegó a un final.
     *
     * @param f el final
     * @return true si es la primera vez
     */
    public boolean agregarFinal(Final f) {
        if (f == null || hay(f)) {
            return false;
        }
        finales.agregar(f);
        guardar();
        return true;
    }

    /**
     * Revisa el nombre de un jugador nuevo: algunos tienen su logro.
     *
     * @param escrito el nombre, como se escribió
     */
    void revisarNombre(String escrito) {
        String n = escrito == null ? "" : escrito.toLowerCase().trim();
        if (n.contains("drop") || n.contains("--") || n.contains("';") || n.contains("');") || n.contains("1=1")) {
            lograr(Logro.BOBBY_TABLES);
        }
        for (String s : new String[] {"root", "admin", "sudo", "administrador", "superusuario"}) {
            if (n.equals(s)) {
                lograr(Logro.SUDO);
            }
        }
        for (String s : new String[] {"dijkstra", "cormen", "knuth", "adelson", "velski", "velsky", "landis", "turing", "lovelace",
            "ada", "hoare", "bellman", "floyd", "warshall", "kruskal", "prim", "huffman", "euler", "von neumann", "hopper",
            "linus", "gosling", "ritchie", "tarjan", "bayer"}) {
            if (n.equals(s) || n.startsWith(s + " ") || n.endsWith(" " + s)) {
                lograr(Logro.DEL_CORMEN);
            }
        }
    }

    // --- Consultar ---

    /**
     * Indica si ya se consiguió un logro.
     *
     * @param l el logro
     * @return true si ya se tiene
     */
    public boolean hay(Logro l) {
        return logrados[l.ordinal()] != null;
    }

    /**
     * Indica si ya se llegó a un final.
     *
     * @param f el final
     * @return true si alguna partida terminó así
     */
    public boolean hay(Final f) {
        for (int k = 0; k < finales.longitud(); k++) {
            if (finales.obtener(k) == f) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve cuándo se consiguió un logro.
     *
     * @param l el logro
     * @return la fecha, o null si todavía no
     */
    public LocalDate cuando(Logro l) {
        return logrados[l.ordinal()];
    }

    /**
     * Devuelve cuántos logros se tienen.
     *
     * @return cuántos
     */
    public int cuantos() {
        int n = 0;
        for (LocalDate d : logrados) {
            n += d == null ? 0 : 1;
        }
        return n;
    }

    /**
     * Devuelve los finales a los que ya se llegó.
     *
     * @return los finales, en el orden en que se consiguieron
     */
    public Arreglo<Final> getFinales() {
        return finales;
    }

    // --- El archivo ---

    private void leer() {
        if (!archivo.isFile()) {
            return;
        }
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String renglon = lector.readLine();
            while (renglon != null) {
                entender(renglon.replace("\uFEFF", "").trim());
                renglon = lector.readLine();
            }
        } catch (IOException e) {
            System.err.println("No se pudo leer " + archivo + ": " + e.getMessage());
        }
    }

    /** Un renglón «final = ASCENSO» o «logro = RM_RF|2026-12-02» (lo que no se entiende se salta). */
    private void entender(String renglon) {
        int igual = renglon.indexOf('=');
        if (renglon.startsWith("#") || igual < 0) {
            return;
        }
        String clave = renglon.substring(0, igual).trim();
        String valor = renglon.substring(igual + 1).trim();
        if (clave.equals("final")) {
            for (Final f : Final.values()) {
                if (f.name().equals(valor) && !hay(f)) {
                    finales.agregar(f);
                }
            }
        } else if (clave.equals("logro")) {
            int barra = valor.indexOf('|');
            Logro l = Logro.deNombre(barra < 0 ? valor : valor.substring(0, barra).trim());
            if (l != null) {
                try {
                    logrados[l.ordinal()] = LocalDate.parse(valor.substring(barra + 1).trim());
                } catch (DateTimeParseException e) {
                    logrados[l.ordinal()] = LocalDate.now();
                }
            }
        }
    }

    private void guardar() {
        if (archivo == null) {
            return;
        }
        File temporal = new File(archivo.getParentFile(), ARCHIVO + ".nuevo");
        try {
            Files.createDirectories(archivo.getParentFile().toPath());
            try (Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(temporal), StandardCharsets.UTF_8))) {
                w.write("# Lo que se ha desbloqueado en todas las partidas. Se escribe solo. No se sube a GitHub.\n");
                for (int k = 0; k < finales.longitud(); k++) {
                    w.write("final = " + finales.obtener(k).name() + "\n");
                }
                for (Logro l : Logro.values()) {
                    if (hay(l)) {
                        w.write("logro = " + l.name() + "|" + logrados[l.ordinal()] + "\n");
                    }
                }
            }
            Files.move(temporal.toPath(), archivo.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("No se pudo guardar " + archivo + ": " + e.getMessage());
        }
    }
}
