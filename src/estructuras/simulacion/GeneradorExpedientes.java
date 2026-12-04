package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Pila;
import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Pasaporte;
import java.time.LocalDate;
import java.util.Random;

/**
 * Crea expedientes aleatorios para migración: un pasajero (del
 * GeneradorPasajeros), su pasaporte (a veces con un problema) y, a veces,
 * una maleta con objetos. Las probabilidades salen de ConfiguracionMigracion
 * y dependen del ciclo. También elige lo que dice cada pasajero (ver
 * FrasesPasajero).
 *
 * Los problemas pueden ser trampas finas, que cuesta más ver: el pasaporte
 * venció hace poquitos días, el apellido cambia por una letra, la visa falta
 * por la regla del país al que va el vuelo (y no por la de todos los vuelos) o
 * el objeto grave va en el fondo de la maleta. Y al revés: en los ciclos con
 * trampas, algunos pasaportes en regla se vencen hoy o en estos días.
 */
public class GeneradorExpedientes {

    /** Una trampa fina: el pasaporte venció hace máximo tantos días. */
    static final int DIAS_FINOS = 3;
    /** En los demás casos venció hace al menos tantos días. */
    private static final int DIAS_GRUESOS = 30;
    /** De cada tantas trampas finas posibles, una es un pasaporte en regla que parece vencido. */
    private static final int FALSAS_ALARMAS = 6;
    /** Las letras que se confunden al escribir un apellido (la primera por la segunda). */
    private static final String[][] PARECIDAS = {
        {"z", "s"}, {"s", "z"}, {"v", "b"}, {"b", "v"}, {"g", "j"}, {"j", "g"}, {"ca", "sa"}, {"cí", "sí"}, {"rr", "r"},
        {"o", "a"}, {"as", "os"}, {"er", "ar"}, {"é", "á"}, {"í", "é"}, {"ó", "é"}, {"á", "é"}
    };

    private final Random azar;
    private final Random azarFrases;   // aparte: así las frases no cambian los expedientes de una semilla
    private final GeneradorPasajeros pasajeros;
    private final ConfiguracionMigracion configuracion;
    private Visados visados = new Visados();
    private int ciclo = ConfiguracionMigracion.LIBRE;

    /** Crea un generador aleatorio con la configuración por defecto. */
    public GeneradorExpedientes() {
        this(new ConfiguracionMigracion());
    }

    /**
     * Crea un generador aleatorio con una configuración dada.
     *
     * @param configuracion las probabilidades que se usan
     */
    public GeneradorExpedientes(ConfiguracionMigracion configuracion) {
        this(new Random(), new Random(), new GeneradorPasajeros(), configuracion);
    }

    /**
     * Crea un generador reproducible: con una semilla fija salen siempre los
     * mismos expedientes, lo que es útil para probar.
     *
     * @param semilla la semilla del generador de números aleatorios
     */
    public GeneradorExpedientes(long semilla) {
        this(semilla, new ConfiguracionMigracion());
    }

    /**
     * Crea un generador reproducible con una configuración dada.
     *
     * @param semilla       la semilla del generador de números aleatorios
     * @param configuracion las probabilidades que se usan
     */
    public GeneradorExpedientes(long semilla, ConfiguracionMigracion configuracion) {
        this(new Random(semilla), new Random(semilla + 2), new GeneradorPasajeros(semilla + 1), configuracion);
    }

    /**
     * Vuelve a empezar la serie de expedientes y de frases desde una semilla
     * (la historia lo hace al empezar cada ciclo, para que al repetirlo salgan los mismos).
     *
     * @param semilla la semilla
     */
    public void sembrar(long semilla) {
        azar.setSeed(semilla);
        pasajeros.sembrar(semilla + 1);
        azarFrases.setSeed(semilla + 2);
    }

    private GeneradorExpedientes(Random azar, Random azarFrases, GeneradorPasajeros pasajeros,
            ConfiguracionMigracion configuracion) {
        this.azar = azar;
        this.azarFrases = azarFrases;
        this.pasajeros = pasajeros;
        this.configuracion = configuracion;
    }

    /**
     * Devuelve las probabilidades que usa el generador (se pueden cambiar en cualquier momento).
     *
     * @return las probabilidades que usa el generador (se pueden cambiar en cualquier momento)
     */
    public ConfiguracionMigracion getConfiguracion() {
        return configuracion;
    }

    /**
     * Pone de dónde sale a quiénes se les pide visa (si no, las de siempre).
     *
     * @param visados las visas del vuelo que se atiende
     */
    public void setVisados(Visados visados) {
        this.visados = visados;
    }

    /**
     * Dice de qué ciclo es la dificultad que se usa desde ahora (al principio, ConfiguracionMigracion.LIBRE).
     *
     * @param ciclo el ciclo, desde 1
     */
    public void setCiclo(int ciclo) {
        this.ciclo = ciclo;
    }

    /**
     * Crea un expediente al azar: pasajero, pasaporte (con como mucho un
     * problema) y, a veces, una maleta.
     *
     * @param fecha la fecha del simulador, para decidir qué pasaportes están vencidos
     * @return el expediente nuevo
     */
    public Expediente generar(LocalDate fecha) {
        return generar(fecha, pasajeros.generar());
    }

    /**
     * Crea un expediente al azar para un pasajero cuyo tiquete es de un grupo
     * dado (la zona de su asiento). Lo usa el modo historia.
     *
     * @param fecha la fecha del simulador, para decidir qué pasaportes están vencidos
     * @param grupo la zona del asiento del pasajero
     * @return el expediente nuevo
     */
    public Expediente generar(LocalDate fecha, Grupo grupo) {
        return generar(fecha, pasajeros.generar(grupo));
    }

    private Expediente generar(LocalDate fecha, Pasajero pasajero) {
        String nombre = pasajero.getNombre();
        LocalDate vencimiento = fecha.plusDays(30 + azar.nextInt(3650));
        boolean tieneVisa = visados.necesita(pasajero.getNacionalidad());

        // Como mucho un problema por pasaporte: se reparte un número de 0 a 99 entre los tres casos
        int vencido = configuracion.getProbVencido(ciclo);
        int distinto = configuracion.getProbNombreDistinto(ciclo);
        int sinVisa = configuracion.getProbSinVisa(ciclo);
        int r = azar.nextInt(100);
        boolean fina = azar.nextInt(100) < configuracion.getProbTrampaFina(ciclo);
        if (r < vencido) {
            vencimiento = fecha.minusDays(fina ? 1 + azar.nextInt(DIAS_FINOS) : DIAS_GRUESOS + azar.nextInt(1000));
        } else if (r < vencido + distinto) {
            nombre = fina ? cambiarLetra(nombre) : cambiarApellido(nombre);
        } else if (r < vencido + distinto + sinVisa) {
            // Para que el caso exista, el pasajero pasa a ser de un país que necesita visa (si en este vuelo no la
            // necesita nadie, no hay problema)
            Arreglo<String> posibles = fina ? visados.necesitanPorDestino() : visados.necesitan();
            if (posibles.esVacio()) {
                posibles = visados.necesitan();
            }
            if (!posibles.esVacio()) {
                pasajero = conNacionalidad(pasajero, posibles.obtener(azar.nextInt(posibles.longitud())));
                tieneVisa = false;
            }
        } else if (fina && azar.nextInt(FALSAS_ALARMAS) == 0) {
            vencimiento = fecha.plusDays(azar.nextInt(DIAS_FINOS)); // hoy todavía sirve
        }

        Pasaporte pasaporte = new Pasaporte(pasajero.getPasaporte(), nombre, pasajero.getNacionalidad(), vencimiento, tieneVisa);
        Pila<ObjetoMaleta> maleta = azar.nextInt(100) < configuracion.getProbMaleta(ciclo) ? generarMaleta() : null;
        return new Expediente(pasajero, pasaporte, maleta);
    }

    /**
     * Elige al azar lo que dice un pasajero al llegar a la ventanilla.
     *
     * @return una de las frases de FrasesPasajero
     */
    public String frase() {
        return FrasesPasajero.FRASES[azarFrases.nextInt(FrasesPasajero.FRASES.length)];
    }

    /**
     * Decide al azar si el pasajero reclama lo que dejó en la mesa (según la configuración)
     * y, si reclama, elige qué dice.
     *
     * @param objeto el nombre del objeto que dejó
     * @return el reclamo, o null si no reclama
     */
    public String reclamo(String objeto) {
        if (azarFrases.nextInt(100) >= configuracion.getProbReclamo()) {
            return null;
        }
        return String.format(FrasesPasajero.RECLAMOS[azarFrases.nextInt(FrasesPasajero.RECLAMOS.length)], objeto);
    }

    private static Pasajero conNacionalidad(Pasajero p, String nacionalidad) {
        return new Pasajero(p.getNombre(), p.getPasaporte(), nacionalidad, p.getClase(), p.isAsistenciaEspecial(),
                p.getFigura());
    }

    private String cambiarApellido(String nombre) {
        String[] partes = nombre.split(" ", 2);
        String otroApellido;
        do {
            otroApellido = pasajeros.generar().getNombre().split(" ", 2)[1];
        } while (otroApellido.equals(partes[1]));
        return partes[0] + " " + otroApellido;
    }

    /**
     * Cambia el apellido por otro que se le parece: una letra por otra que se
     * confunde con ella («Gómez» por «Gómes», «Vargas» por «Bargas»).
     */
    String cambiarLetra(String nombre) {
        int espacio = nombre.indexOf(' ') + 1;
        String apellido = nombre.substring(espacio);
        Arreglo<String> posibles = new Arreglo<>();
        for (String[] par : PARECIDAS) {
            for (int i = apellido.toLowerCase().indexOf(par[0]); i >= 0; i = apellido.toLowerCase().indexOf(par[0], i + 1)) {
                boolean mayuscula = Character.isUpperCase(apellido.charAt(i));
                String nueva = mayuscula ? Character.toUpperCase(par[1].charAt(0)) + par[1].substring(1) : par[1];
                posibles.agregar(apellido.substring(0, i) + nueva + apellido.substring(i + par[0].length()));
            }
        }
        return posibles.esVacio() ? cambiarApellido(nombre)
                : nombre.substring(0, espacio) + posibles.obtener(azar.nextInt(posibles.longitud()));
    }

    private Pila<ObjetoMaleta> generarMaleta() {
        int min = configuracion.getMinObjetos(ciclo);
        int cantidad = min + azar.nextInt(configuracion.getMaxObjetos(ciclo) - min + 1);
        // Posición al azar del objeto prohibido (si hay), para que no quede siempre arriba o abajo. Las trampas finas
        // traen el grave en el fondo: hay que sacarlo todo para verlo
        int posLeve = azar.nextInt(100) < configuracion.getProbObjetoLeve(ciclo) ? azar.nextInt(cantidad) : -1;
        boolean alFondo = azar.nextInt(100) < configuracion.getProbTrampaFina(ciclo);
        int posGrave = azar.nextInt(100) >= configuracion.getProbObjetoGrave(ciclo) ? -1 : alFondo ? 0 : azar.nextInt(cantidad);
        if (posLeve >= 0 && posLeve == posGrave && cantidad > 1) {
            posLeve = (posLeve + 1) % cantidad; // que no se pisen
        }

        Pila<ObjetoMaleta> maleta = new Pila<>();
        for (int i = 0; i < cantidad; i++) {
            if (i == posGrave) {
                maleta.apilar(new ObjetoMaleta(elegir(ReglasMigracion.OBJETOS_GRAVES), ObjetoMaleta.Tipo.PROHIBIDO_GRAVE));
            } else if (i == posLeve) {
                maleta.apilar(new ObjetoMaleta(elegir(ReglasMigracion.OBJETOS_LEVES), ObjetoMaleta.Tipo.PROHIBIDO_LEVE));
            } else {
                maleta.apilar(new ObjetoMaleta(elegir(ReglasMigracion.OBJETOS_PERMITIDOS), ObjetoMaleta.Tipo.PERMITIDO));
            }
        }
        return maleta;
    }

    private String elegir(String[] opciones) {
        return opciones[azar.nextInt(opciones.length)];
    }
}
