package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.ColaPrioridad;
import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import java.util.Random;

/**
 * Módulo 3: abordaje. Estructura principal: cola con prioridad.
 *
 * Basado en el código de abordaje del grupo (claseAbordaje): se llena el
 * avión elegido en el módulo de asientos con un pasajero por asiento, cada
 * uno con un grupo al azar, y los pasajeros suben al avión por prioridad:
 * primero quienes necesitan asistencia, luego clase de lujo y por último
 * económica. Dentro de cada grupo suben en orden de llegada (la
 * ColaPrioridad lo garantiza por sí sola, así que no hace falta guardar el
 * orden aparte).
 */
public class ModuloAbordaje {

    /** Grupo de abordaje de un pasajero, de mayor a menor prioridad. */
    public enum Grupo {
        /** Necesita asistencia: sube primero. */
        ASISTENCIA("Necesita asistencia"),
        /** Clase de lujo: sube segundo. */
        LUJO("Clase de lujo"),
        /** Clase económica: sube de último. */
        ECONOMICA("Clase económica");

        private final String nombre;

        Grupo(String nombre) {
            this.nombre = nombre;
        }

        /**
         * Devuelve la prioridad para la ColaPrioridad (1 sale primero).
         *
         * @return 1 para asistencia, 2 para lujo y 3 para económica
         */
        public int prioridad() {
            return ordinal() + 1;
        }

        /**
         * Devuelve el nombre para mostrar en pantalla.
         *
         * @return el nombre para mostrar en pantalla
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /** Un pasajero sentado en el avión, esperando para subir o ya a bordo. */
    public static class PasajeroAbordaje {

        private final int id;
        private final Asiento asiento;
        private final Grupo grupo;
        private boolean aBordo;

        /**
         * Crea un pasajero que todavía no ha subido.
         *
         * @param id      número del pasajero, desde 1
         * @param asiento el asiento que le corresponde
         * @param grupo   su grupo de abordaje
         */
        public PasajeroAbordaje(int id, Asiento asiento, Grupo grupo) {
            this.id = id;
            this.asiento = asiento;
            this.grupo = grupo;
        }

        /**
         * Devuelve el número del pasajero.
         *
         * @return el número del pasajero
         */
        public int getId() {
            return id;
        }

        /**
         * Devuelve el asiento que le corresponde.
         *
         * @return el asiento que le corresponde
         */
        public Asiento getAsiento() {
            return asiento;
        }

        /**
         * Devuelve su grupo de abordaje.
         *
         * @return su grupo de abordaje
         */
        public Grupo getGrupo() {
            return grupo;
        }

        /**
         * Devuelve true si ya subió al avión.
         *
         * @return true si ya subió al avión
         */
        public boolean isABordo() {
            return aBordo;
        }

        /**
         * Devuelve una descripción, por ejemplo "Pasajero 12 · 2F · Clase de lujo".
         *
         * @return la descripción del pasajero
         */
        @Override
        public String toString() {
            return "Pasajero " + id + " · " + asiento.codigo() + " · " + grupo;
        }
    }

    /** Probabilidad (en %) de que un pasajero sea de clase económica. */
    public static final int PROB_ECONOMICA = 70;
    /** Probabilidad (en %) de que un pasajero sea de clase de lujo. */
    public static final int PROB_LUJO = 20;
    // El resto (10 %) necesita asistencia

    private final Random azar;
    private ColaPrioridad<PasajeroAbordaje> cola;   // los que esperan, en el orden en que van a subir
    private Matriz<PasajeroAbordaje> mapa;          // qué pasajero va en cada asiento
    private Arreglo<PasajeroAbordaje> abordados;    // los que ya subieron, en orden
    private String modelo;                          // nombre del avión que se llenó
    private Grupo grupoAbordando;                   // grupo del último que subió

    /** Crea el módulo sin pasajeros. */
    public ModuloAbordaje() {
        this(new Random());
    }

    /**
     * Crea el módulo con una semilla fija: siempre salen los mismos grupos (útil para probar).
     *
     * @param semilla la semilla del generador de números aleatorios
     */
    public ModuloAbordaje(long semilla) {
        this(new Random(semilla));
    }

    private ModuloAbordaje(Random azar) {
        this.azar = azar;
    }

    /**
     * Llena el avión elegido en el módulo de asientos: crea un pasajero por
     * cada asiento, con un grupo al azar, y los pone en la cola con prioridad.
     * Si ya había pasajeros, empieza de nuevo.
     *
     * @param asientos el módulo de asientos, con el modelo y las filas actuales
     * @return cuántos pasajeros se crearon
     * @throws IllegalStateException si no hay un modelo elegido o el avión no tiene filas
     */
    public int llenarAvion(ModuloAsientos asientos) {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión en la sección Asientos");
        }
        if (asientos.capacidad() == 0) {
            throw new IllegalStateException("El avión no tiene asientos: crea al menos una fila en Asientos");
        }
        cola = new ColaPrioridad<>();
        mapa = new Matriz<>(asientos.columnas());
        abordados = new Arreglo<>();
        modelo = asientos.getModelo().nombre();
        grupoAbordando = null;

        int id = 1;
        for (int i = 0; i < asientos.filas(); i++) {
            mapa.agregarFila();
            for (int j = 0; j < asientos.columnas(); j++) {
                PasajeroAbordaje p = new PasajeroAbordaje(id, asientos.obtenerAsiento(i, j), generarGrupo());
                mapa.asignar(i, j, p);
                cola.encolar(p, p.getGrupo().prioridad());
                id++;
            }
        }
        return id - 1;
    }

    /**
     * Sube al avión hasta {@code cantidad} pasajeros, siempre el de mayor prioridad primero.
     *
     * @param cantidad cuántos se quieren subir
     * @return cuántos subieron de verdad (menos si ya no quedaban)
     * @throws IllegalStateException si no se ha llenado el avión o ya subieron todos
     */
    public int abordar(int cantidad) {
        if (!hayPasajeros()) {
            throw new IllegalStateException("Primero llena el avión con pasajeros");
        }
        if (cola.esVacia()) {
            throw new IllegalStateException("Todos los pasajeros ya abordaron");
        }
        int subieron = 0;
        while (subieron < cantidad && !cola.esVacia()) {
            PasajeroAbordaje p = cola.desencolar();
            p.aBordo = true;
            abordados.agregar(p);
            grupoAbordando = p.getGrupo();
            subieron++;
        }
        return subieron;
    }

    /** Grupo al azar: 70 % económica, 20 % clase de lujo y 10 % necesita asistencia. */
    private Grupo generarGrupo() {
        int numero = azar.nextInt(100);
        if (numero < PROB_ECONOMICA) {
            return Grupo.ECONOMICA;
        } else if (numero < PROB_ECONOMICA + PROB_LUJO) {
            return Grupo.LUJO;
        }
        return Grupo.ASISTENCIA;
    }

    // --- Consultas para la GUI (solo lectura) ---

    /**
     * Devuelve true si ya se llenó el avión con pasajeros.
     *
     * @return true si ya se llenó el avión con pasajeros
     */
    public boolean hayPasajeros() {
        return mapa != null;
    }

    /**
     * Devuelve el nombre del avión que se llenó, o null si todavía no hay pasajeros.
     *
     * @return el nombre del avión que se llenó, o null si todavía no hay pasajeros
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Devuelve cuántas filas tiene el avión que se llenó (0 si no hay pasajeros).
     *
     * @return cuántas filas tiene el avión que se llenó (0 si no hay pasajeros)
     */
    public int filas() {
        return mapa == null ? 0 : mapa.filas();
    }

    /**
     * Devuelve cuántos asientos por fila tiene el avión que se llenó (0 si no hay pasajeros).
     *
     * @return cuántos asientos por fila tiene el avión que se llenó (0 si no hay pasajeros)
     */
    public int columnas() {
        return mapa == null ? 0 : mapa.columnas();
    }

    /**
     * Devuelve el pasajero de un asiento.
     *
     * @param fila    la fila, desde 0
     * @param columna la columna, desde 0
     * @return el pasajero sentado ahí
     * @throws IllegalStateException     si no se ha llenado el avión
     * @throws IndexOutOfBoundsException si el asiento no existe
     */
    public PasajeroAbordaje pasajeroEn(int fila, int columna) {
        if (mapa == null) {
            throw new IllegalStateException("Primero llena el avión con pasajeros");
        }
        return mapa.obtener(fila, columna);
    }

    /**
     * Devuelve cuántos pasajeros hay en total en el avión (0 si no se ha llenado).
     *
     * @return cuántos pasajeros hay en total en el avión (0 si no se ha llenado)
     */
    public int total() {
        return filas() * columnas();
    }

    /**
     * Devuelve cuántos pasajeros ya subieron.
     *
     * @return cuántos pasajeros ya subieron
     */
    public int cantidadAbordados() {
        return abordados == null ? 0 : abordados.longitud();
    }

    /**
     * Devuelve cuántos pasajeros siguen esperando.
     *
     * @return cuántos pasajeros siguen esperando
     */
    public int enEspera() {
        return cola == null ? 0 : cola.longitud();
    }

    /**
     * Devuelve el próximo pasajero en subir, o null si no queda nadie.
     *
     * @return el próximo pasajero en subir, o null si no queda nadie
     */
    public PasajeroAbordaje siguiente() {
        return cola == null || cola.esVacia() ? null : cola.frente();
    }

    /**
     * Devuelve el último pasajero que subió, o null si todavía no ha subido nadie.
     *
     * @return el último pasajero que subió, o null si todavía no ha subido nadie
     */
    public PasajeroAbordaje ultimoAbordado() {
        return cantidadAbordados() == 0 ? null : abordados.obtener(abordados.longitud() - 1);
    }

    /**
     * Devuelve el grupo del último pasajero que subió, o null si todavía no ha subido nadie.
     *
     * @return el grupo del último pasajero que subió, o null si todavía no ha subido nadie
     */
    public Grupo getGrupoAbordando() {
        return grupoAbordando;
    }

    /**
     * Cuenta cuántos pasajeros del avión son de un grupo.
     *
     * @param grupo el grupo
     * @return cuántos pasajeros de ese grupo hay en el avión
     */
    public int contar(Grupo grupo) {
        int c = 0;
        for (int i = 0; i < filas(); i++) {
            for (int j = 0; j < columnas(); j++) {
                if (mapa.obtener(i, j).getGrupo() == grupo) {
                    c++;
                }
            }
        }
        return c;
    }
}
