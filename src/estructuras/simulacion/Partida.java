package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import java.time.LocalDate;

/**
 * Una partida de la historia, en una de las casillas de guardado (ver
 * Partidas). Tiene su propia simulación (sus módulos no son los de la
 * consola), que empieza con la dificultad que esté puesta en Configuración.
 *
 * Se guarda al empezar cada ciclo y al terminarlo: lo que se guarda son los
 * resúmenes de los ciclos terminados y con qué avión quedó, así que al
 * retomarla se vuelve a empezar el ciclo que seguía.
 */
public final class Partida {

    private static final Grupo[] ZONAS = {Grupo.LUJO, Grupo.ASISTENCIA, Grupo.ECONOMICA};

    private final Partidas partidas;
    private final int casilla;
    private final String jugador;
    private final long semilla;
    private final LocalDate primerDia;
    private boolean introVista;
    private String avion = "";                             // como lo escribe describirAvion
    private Arreglo<ResumenCiclo> pasados = new Arreglo<>();
    private Simulador simulador;                           // null hasta que se empieza
    private VigiaLogros vigia;                             // null hasta que se empieza

    Partida(Partidas partidas, int casilla, String jugador, long semilla, LocalDate primerDia) {
        this.partidas = partidas;
        this.casilla = casilla;
        this.jugador = jugador;
        this.semilla = semilla;
        this.primerDia = primerDia;
    }

    /** Lo que se leyó del archivo. */
    void poner(boolean introVista, String avion, Arreglo<ResumenCiclo> pasados) {
        this.introVista = introVista;
        this.avion = avion;
        this.pasados = pasados;
    }

    /**
     * Empieza (o retoma) la partida: crea su simulación y deja la historia en
     * el ciclo que sigue.
     *
     * @param ajustes de dónde sale la dificultad (los de la consola), o null para la de por defecto
     * @return la simulación de la partida
     * @throws IllegalStateException si la partida ya terminó
     */
    public Simulador empezar(AjustesGuardados ajustes) {
        if (isTerminada()) {
            throw new IllegalStateException("Esta partida ya terminó");
        }
        simulador = new Simulador();
        if (ajustes != null) {
            simulador.getAjustesGuardados().copiarDe(ajustes);
        }
        simulador.getAsientos().getFlota().setProgreso(partidas.getProgreso());
        simulador.getHistoria().setEncargos(new Encargos());
        simulador.getHistoria().setNoticiero(new Noticiero());
        ponerAvion();
        vigia = new VigiaLogros(simulador, partidas.getProgreso());
        simulador.getHistoria().continuar(semilla, primerDia, pasados);
        guardar();
        return simulador;
    }

    /**
     * Guarda la partida en su casilla: los ciclos terminados hasta ahora y el avión.
     *
     * @return true si se pudo guardar
     */
    public boolean guardar() {
        if (simulador != null) {
            Historia historia = simulador.getHistoria();
            pasados = new Arreglo<>();
            for (int k = 0; k < historia.getResumenes().longitud(); k++) {
                pasados.agregar(historia.getResumenes().obtener(k));
            }
            // El avión cambia durante el ciclo: solo cuenta con cuál se terminó (o se empezó)
            if (historia.getEtapa() == Historia.Etapa.BALANCE || historia.getEtapa() == Historia.Etapa.FINAL) {
                avion = describirAvion();
            }
        }
        return partidas.guardar(this);
    }

    /** Anota que ya se vio la introducción (para no repetirla al retomar la partida) y guarda. */
    public void verIntro() {
        introVista = true;
        guardar();
    }

    // --- El avión con que quedó ---

    /** El modelo, las filas de cada zona, el combustible y el destino, separados por «|» (vacío si no hay avión). */
    private String describirAvion() {
        ModuloAsientos asientos = simulador.getAsientos();
        if (!asientos.hayModelo()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(asientos.getModelo().nombre());
        for (Grupo zona : ZONAS) {
            sb.append('|').append(asientos.filasEn(zona));
        }
        return sb.append('|').append(asientos.getLitros()).append('|').append(simulador.getDestinos().getDestino().ciudad())
                .toString();
    }

    /** Deja el avión como lo describe el archivo (si algo no se entiende, queda sin avión). */
    private void ponerAvion() {
        String[] p = avion.split("\\|");
        ModuloAsientos asientos = simulador.getAsientos();
        for (ModuloAsientos.ModeloAvion modelo : ModuloAsientos.MODELOS) {
            if (p.length < 2 + ZONAS.length || !modelo.nombre().equals(p[0])) {
                continue;
            }
            try {
                asientos.elegirModelo(modelo);
                // Primero se quitan las que sobran y luego se ponen las que faltan, sin pasar de lo que le cabe
                // (en las partidas de antes de que hubiera un máximo puede haber de más)
                for (int z = 0; z < ZONAS.length; z++) {
                    int filas = Math.max(0, Integer.parseInt(p[1 + z].trim()));
                    while (asientos.filasEn(ZONAS[z]) > filas) {
                        asientos.borrarFila(ZONAS[z]);
                    }
                }
                for (int z = 0; z < ZONAS.length; z++) {
                    int filas = Math.min(asientos.filasMaximas(ZONAS[z]), Integer.parseInt(p[1 + z].trim()));
                    while (asientos.filasEn(ZONAS[z]) < filas && asientos.filas() < modelo.filas()) {
                        asientos.agregarFila(ZONAS[z]);
                    }
                }
                asientos.cargarCombustible(Integer.parseInt(p[1 + ZONAS.length].trim()));
            } catch (NumberFormatException e) {
                System.err.println("El avión guardado no se entiende: " + avion);
            }
        }
        if (p.length > 2 + ZONAS.length) {
            Destino d = simulador.getDestinos().buscar(p[2 + ZONAS.length]);
            if (d != null && !d.equals(ModuloRutas.ORIGEN)) {
                simulador.getRutas().elegirDestino(d.ciudad());
                asientos.ponerPreciosDe(d);
            }
        }
    }

    // --- Consultas ---

    /**
     * Devuelve la casilla de la partida.
     *
     * @return de 1 a Partidas.CASILLAS
     */
    public int getCasilla() {
        return casilla;
    }

    /**
     * Devuelve el nombre del jugador.
     *
     * @return el nombre
     */
    public String getJugador() {
        return jugador;
    }

    /**
     * Devuelve la semilla de los eventos de la partida.
     *
     * @return la semilla
     */
    public long getSemilla() {
        return semilla;
    }

    /**
     * Devuelve la fecha del primer ciclo.
     *
     * @return el primer día
     */
    public LocalDate getPrimerDia() {
        return primerDia;
    }

    /**
     * Indica si ya se vio la introducción.
     *
     * @return true si ya se vio (o se saltó)
     */
    public boolean isIntroVista() {
        return introVista;
    }

    /**
     * Indica si ya se jugaron todos los ciclos.
     *
     * @return true si la partida terminó
     */
    public boolean isTerminada() {
        return pasados.longitud() >= Historia.JORNADAS;
    }

    /**
     * Devuelve los ciclos terminados (los que están guardados).
     *
     * @return sus resúmenes, en orden
     */
    public Arreglo<ResumenCiclo> getPasados() {
        return pasados;
    }

    /**
     * Devuelve la simulación de la partida.
     *
     * @return la simulación, o null si todavía no se empieza
     */
    public Simulador getSimulador() {
        return simulador;
    }

    /**
     * Devuelve quien está pendiente de los logros de la partida.
     *
     * @return el vigía, o null si todavía no se empieza
     */
    public VigiaLogros getVigia() {
        return vigia;
    }

    /** El avión como se guarda. */
    String getAvion() {
        return avion;
    }
}
