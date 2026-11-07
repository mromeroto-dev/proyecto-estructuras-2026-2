package estructuras.simulacion;

import estructuras.modelo.Clase;
import estructuras.modelo.Figura;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Sexo;
import java.util.Random;

/**
 * Crea pasajeros aleatorios para alimentar la simulación.
 */
public class GeneradorPasajeros {

    // Alternados: mujer, hombre, mujer, hombre... (de la posición sale el sexo del pasajero)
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
    private final Random azarFiguras;   // aparte: así la figura no cambia los pasajeros de una semilla

    /** Crea un generador con pasajeros distintos en cada ejecución. */
    public GeneradorPasajeros() {
        this(new Random(), new Random());
    }

    /**
     * Crea un generador reproducible: con una semilla fija salen siempre los
     * mismos pasajeros, lo que es útil para probar.
     *
     * @param semilla la semilla del generador de números aleatorios
     */
    public GeneradorPasajeros(long semilla) {
        this(new Random(semilla), new Random(semilla + 1));
    }

    private GeneradorPasajeros(Random azar, Random azarFiguras) {
        this.azar = azar;
        this.azarFiguras = azarFiguras;
    }

    /**
     * Crea un pasajero con nombre, pasaporte, nacionalidad y clase al azar
     * (10 % primera, 20 % ejecutiva, 70 % económica; 8 % con asistencia especial).
     * Su figura es una de las de su sexo, también al azar.
     *
     * @return el pasajero nuevo
     */
    public Pasajero generar() {
        int i = azar.nextInt(NOMBRES.length);
        Sexo sexo = i % 2 == 0 ? Sexo.FEMENINO : Sexo.MASCULINO;
        String nombre = NOMBRES[i] + " " + elegir(APELLIDOS);
        String pasaporte = String.format("PA%07d", azar.nextInt(10_000_000));

        // 10 % primera, 20 % ejecutiva, 70 % económica
        int p = azar.nextInt(100);
        Clase clase = p < 10 ? Clase.PRIMERA : p < 30 ? Clase.EJECUTIVA : Clase.ECONOMICA;
        boolean asistenciaEspecial = azar.nextInt(100) < 8;

        Figura figura = new Figura(sexo, 1 + azarFiguras.nextInt(Figura.POR_SEXO));
        return new Pasajero(nombre, pasaporte, elegir(NACIONALIDADES), clase, asistenciaEspecial, figura);
    }

    private String elegir(String[] opciones) {
        return opciones[azar.nextInt(opciones.length)];
    }
}
