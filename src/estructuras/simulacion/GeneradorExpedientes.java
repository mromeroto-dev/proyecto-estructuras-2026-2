package estructuras.simulacion;

import estructuras.datos.Pila;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Pasaporte;
import java.time.LocalDate;
import java.util.Random;

/**
 * Crea expedientes aleatorios para migración: un pasajero (del
 * GeneradorPasajeros), su pasaporte (a veces con un problema) y, a veces,
 * una maleta con objetos.
 */
public class GeneradorExpedientes {

    // Probabilidades en porcentaje: ajustarlas aquí
    private static final int PROB_PROBLEMA_PASAPORTE = 25;
    private static final int PROB_MALETA = 50;
    private static final int PROB_OBJETO_LEVE = 20;  // por maleta
    private static final int PROB_OBJETO_GRAVE = 7;  // por maleta
    private static final int MIN_OBJETOS = 3;
    private static final int MAX_OBJETOS = 7;

    private static final String[] OBJETOS_PERMITIDOS = {
        "ropa", "zapatos", "cepillo de dientes", "libro", "cargador", "portátil",
        "sombrero vueltiao", "gafas de sol"
    };

    private final Random azar;
    private final GeneradorPasajeros pasajeros;

    public GeneradorExpedientes() {
        this(new Random(), new GeneradorPasajeros());
    }

    /** Con una semilla fija salen siempre los mismos expedientes: útil para probar. */
    public GeneradorExpedientes(long semilla) {
        this(new Random(semilla), new GeneradorPasajeros(semilla + 1));
    }

    private GeneradorExpedientes(Random azar, GeneradorPasajeros pasajeros) {
        this.azar = azar;
        this.pasajeros = pasajeros;
    }

    /** fecha: la fecha del simulador, para decidir qué pasaportes están vencidos. */
    public Expediente generar(LocalDate fecha) {
        Pasajero pasajero = pasajeros.generar();
        Pila<ObjetoMaleta> maleta = azar.nextInt(100) < PROB_MALETA ? generarMaleta() : null;
        return new Expediente(pasajero, generarPasaporte(pasajero, fecha), maleta);
    }

    private Pasaporte generarPasaporte(Pasajero pasajero, LocalDate fecha) {
        String nombre = pasajero.getNombre();
        LocalDate vencimiento = fecha.plusDays(30 + azar.nextInt(3650));
        boolean necesitaVisa = ReglasMigracion.necesitaVisa(pasajero.getNacionalidad());
        boolean tieneVisa = necesitaVisa;

        if (azar.nextInt(100) < PROB_PROBLEMA_PASAPORTE) {
            // "Sin visa" solo es un problema para quien la necesita
            int opciones = necesitaVisa ? 3 : 2;
            switch (azar.nextInt(opciones)) {
                case 0 -> vencimiento = fecha.minusDays(1 + azar.nextInt(1000));
                case 1 -> nombre = cambiarApellido(nombre);
                default -> tieneVisa = false;
            }
        }
        return new Pasaporte(pasajero.getPasaporte(), nombre, pasajero.getNacionalidad(), vencimiento, tieneVisa);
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
        int cantidad = MIN_OBJETOS + azar.nextInt(MAX_OBJETOS - MIN_OBJETOS + 1);
        // Posición al azar del objeto prohibido (si hay), para que no quede siempre arriba o abajo
        int posLeve = azar.nextInt(100) < PROB_OBJETO_LEVE ? azar.nextInt(cantidad) : -1;
        int posGrave = azar.nextInt(100) < PROB_OBJETO_GRAVE ? azar.nextInt(cantidad) : -1;

        Pila<ObjetoMaleta> maleta = new Pila<>();
        for (int i = 0; i < cantidad; i++) {
            if (i == posGrave) {
                maleta.apilar(new ObjetoMaleta(elegir(ReglasMigracion.OBJETOS_GRAVES), ObjetoMaleta.Tipo.PROHIBIDO_GRAVE));
            } else if (i == posLeve) {
                maleta.apilar(new ObjetoMaleta(elegir(ReglasMigracion.OBJETOS_LEVES), ObjetoMaleta.Tipo.PROHIBIDO_LEVE));
            } else {
                maleta.apilar(new ObjetoMaleta(elegir(OBJETOS_PERMITIDOS), ObjetoMaleta.Tipo.PERMITIDO));
            }
        }
        return maleta;
    }

    private String elegir(String[] opciones) {
        return opciones[azar.nextInt(opciones.length)];
    }
}
