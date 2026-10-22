package estructuras.simulacion;

import estructuras.modelo.Clase;
import estructuras.modelo.Pasajero;
import java.util.Random;

/**
 * Crea pasajeros aleatorios para alimentar la simulación.
 */
public class GeneradorPasajeros {

    private static final String[] NOMBRES = {
        "Ana", "Luis", "Camila", "Andrés", "Valentina", "Santiago", "Laura", "Mateo",
        "Sofía", "Juan", "Daniela", "Carlos", "Mariana", "Felipe", "Isabella", "Diego"
    };
    private static final String[] APELLIDOS = {
        "Gómez", "Rodríguez", "Martínez", "López", "García", "Pérez", "Sánchez", "Ramírez",
        "Torres", "Díaz", "Vargas", "Castro", "Rojas", "Moreno", "Jiménez", "Herrera"
    };
    private static final String[] NACIONALIDADES = {
        "Colombia", "España", "México", "Argentina", "Perú", "Chile", "Ecuador",
        "Estados Unidos", "Brasil", "Francia"
    };

    private final Random azar;

    /** Crea un generador con pasajeros distintos en cada ejecución. */
    public GeneradorPasajeros() {
        this(new Random());
    }

    /**
     * Crea un generador reproducible: con una semilla fija salen siempre los
     * mismos pasajeros, lo que es útil para probar.
     *
     * @param semilla la semilla del generador de números aleatorios
     */
    public GeneradorPasajeros(long semilla) {
        this(new Random(semilla));
    }

    private GeneradorPasajeros(Random azar) {
        this.azar = azar;
    }

    /**
     * Crea un pasajero con nombre, pasaporte, nacionalidad y clase al azar
     * (10 % primera, 20 % ejecutiva, 70 % económica; 8 % con asistencia especial).
     *
     * @return el pasajero nuevo
     */
    public Pasajero generar() {
        String nombre = elegir(NOMBRES) + " " + elegir(APELLIDOS);
        String pasaporte = String.format("PA%07d", azar.nextInt(10_000_000));

        // 10 % primera, 20 % ejecutiva, 70 % económica
        int p = azar.nextInt(100);
        Clase clase = p < 10 ? Clase.PRIMERA : p < 30 ? Clase.EJECUTIVA : Clase.ECONOMICA;
        boolean asistenciaEspecial = azar.nextInt(100) < 8;

        return new Pasajero(nombre, pasaporte, elegir(NACIONALIDADES), clase, asistenciaEspecial);
    }

    private String elegir(String[] opciones) {
        return opciones[azar.nextInt(opciones.length)];
    }
}
