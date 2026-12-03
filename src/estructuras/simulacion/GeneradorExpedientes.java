package estructuras.simulacion;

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
 * una maleta con objetos. Las probabilidades salen de ConfiguracionMigracion.
 * También elige lo que dice cada pasajero (ver FrasesPasajero).
 */
public class GeneradorExpedientes {

    private final Random azar;
    private final Random azarFrases;   // aparte: así las frases no cambian los expedientes de una semilla
    private final GeneradorPasajeros pasajeros;
    private final ConfiguracionMigracion configuracion;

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
        boolean tieneVisa = ReglasMigracion.necesitaVisa(pasajero.getNacionalidad());

        // Como mucho un problema por pasaporte: se reparte un número de 0 a 99 entre los tres casos
        int vencido = configuracion.getProbVencido();
        int distinto = configuracion.getProbNombreDistinto();
        int sinVisa = configuracion.getProbSinVisa();
        int r = azar.nextInt(100);
        if (r < vencido) {
            vencimiento = fecha.minusDays(1 + azar.nextInt(1000));
        } else if (r < vencido + distinto) {
            nombre = cambiarApellido(nombre);
        } else if (r < vencido + distinto + sinVisa && ReglasMigracion.NECESITAN_VISA.length > 0) {
            // Para que el caso exista, el pasajero pasa a ser de un país que necesita visa
            pasajero = conNacionalidad(pasajero, elegir(ReglasMigracion.NECESITAN_VISA));
            tieneVisa = false;
        }

        Pasaporte pasaporte = new Pasaporte(pasajero.getPasaporte(), nombre, pasajero.getNacionalidad(), vencimiento, tieneVisa);
        Pila<ObjetoMaleta> maleta = azar.nextInt(100) < configuracion.getProbMaleta() ? generarMaleta() : null;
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

    private Pila<ObjetoMaleta> generarMaleta() {
        int min = configuracion.getMinObjetos();
        int cantidad = min + azar.nextInt(configuracion.getMaxObjetos() - min + 1);
        // Posición al azar del objeto prohibido (si hay), para que no quede siempre arriba o abajo
        int posLeve = azar.nextInt(100) < configuracion.getProbObjetoLeve() ? azar.nextInt(cantidad) : -1;
        int posGrave = azar.nextInt(100) < configuracion.getProbObjetoGrave() ? azar.nextInt(cantidad) : -1;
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
