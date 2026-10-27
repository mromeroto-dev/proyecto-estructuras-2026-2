package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.datos.ColaPrioridad;
import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import estructuras.modelo.Clase;
import estructuras.modelo.Pasajero;
import java.util.Random;

/**
 * Módulo 3: abordaje. Estructura principal: cola con prioridad.
 *
 * Basado en el código de abordaje del grupo (claseAbordaje): se llena el
 * avión elegido en el módulo de asientos con un pasajero por asiento, cada
 * uno con un grupo al azar (según ConfiguracionAbordaje). Después los
 * pasajeros van llegando a la sala de abordaje, en el orden de sus
 * asientos, y cada uno entra a la cola con prioridad en el lugar que le
 * corresponde. Suben al avión por prioridad: primero quienes necesitan
 * asistencia, luego clase de lujo y por último económica. Dentro de cada
 * grupo suben en orden de llegada (la ColaPrioridad lo garantiza por sí
 * sola, así que no hace falta guardar el orden aparte).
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
         * Devuelve el grupo que le toca a un pasajero según su tiquete (migración lo muestra).
         *
         * @param p el pasajero
         * @return asistencia si la necesita, lujo si viaja en primera o ejecutiva, y si no, económica
         */
        public static Grupo de(Pasajero p) {
            if (p.isAsistenciaEspecial()) {
                return ASISTENCIA;
            }
            return p.getClase() == Clase.ECONOMICA ? ECONOMICA : LUJO;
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

    /** Un pasajero con su asiento: todavía no llega, espera en la cola o ya está a bordo. */
    public static class PasajeroAbordaje {

        private final int id;
        private final Asiento asiento;
        private final Grupo grupo;
        private boolean llego;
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
         * Devuelve true si ya llegó a la sala de abordaje (está en la cola o ya subió).
         *
         * @return true si ya llegó a la sala de abordaje
         */
        public boolean haLlegado() {
            return llego;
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

    private final Random azar;
    private final ConfiguracionAbordaje configuracion = new ConfiguracionAbordaje();
    private Cola<PasajeroAbordaje> sinLlegar;       // los que todavía no llegan a la sala, en orden de asiento
    private ColaPrioridad<PasajeroAbordaje> cola;   // los que esperan en la sala, en el orden en que van a subir
    private Matriz<PasajeroAbordaje> mapa;          // qué pasajero va en cada asiento
    private Arreglo<PasajeroAbordaje> abordados;    // los que ya subieron, en orden
    private String modelo;                          // nombre del avión que se llenó
    private Grupo grupoAbordando;                   // grupo del último que subió
    private PasajeroAbordaje ultimoEnLlegar;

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
     * cada asiento, con un grupo al azar. Todavía no llegan a la sala (ver
     * llegar). Si ya había pasajeros, empieza de nuevo.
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
        sinLlegar = new Cola<>();
        cola = new ColaPrioridad<>();
        mapa = new Matriz<>(asientos.columnas());
        abordados = new Arreglo<>();
        modelo = asientos.getModelo().nombre();
        grupoAbordando = null;
        ultimoEnLlegar = null;

        int id = 1;
        for (int i = 0; i < asientos.filas(); i++) {
            mapa.agregarFila();
            for (int j = 0; j < asientos.columnas(); j++) {
                PasajeroAbordaje p = new PasajeroAbordaje(id, asientos.obtenerAsiento(i, j), generarGrupo());
                mapa.asignar(i, j, p);
                sinLlegar.encolar(p);
                id++;
            }
        }
        return id - 1;
    }

    /**
     * Hace llegar a la sala hasta {@code cantidad} pasajeros, en el orden de
     * sus asientos. Cada uno entra a la cola con prioridad en el lugar que le
     * corresponde: delante de todos los de menor prioridad y detrás de los
     * de su mismo grupo que llegaron antes.
     *
     * @param cantidad cuántos se quiere que lleguen
     * @return cuántos llegaron de verdad (menos si ya no quedaban)
     * @throws IllegalStateException si no se ha llenado el avión o ya llegaron todos
     */
    public int llegar(int cantidad) {
        if (!hayPasajeros()) {
            throw new IllegalStateException("Primero llena el avión con pasajeros");
        }
        if (sinLlegar.esVacia()) {
            throw new IllegalStateException("Ya llegaron todos los pasajeros");
        }
        int llegaron = 0;
        while (llegaron < cantidad && !sinLlegar.esVacia()) {
            PasajeroAbordaje p = sinLlegar.desencolar();
            p.llego = true;
            cola.encolar(p, p.getGrupo().prioridad());
            ultimoEnLlegar = p;
            llegaron++;
        }
        return llegaron;
    }

    /**
     * Sube al avión hasta {@code cantidad} pasajeros de la sala, siempre el de mayor prioridad primero.
     *
     * @param cantidad cuántos se quieren subir
     * @return cuántos subieron de verdad (menos si ya no quedaban en la sala)
     * @throws IllegalStateException si no se ha llenado el avión, la sala está vacía o ya subieron todos
     */
    public int abordar(int cantidad) {
        if (!hayPasajeros()) {
            throw new IllegalStateException("Primero llena el avión con pasajeros");
        }
        if (cola.esVacia()) {
            throw new IllegalStateException(sinLlegar.esVacia()
                    ? "Todos los pasajeros ya abordaron"
                    : "Nadie espera en la sala: primero tienen que llegar pasajeros");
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

    /** Grupo al azar según la configuración (por defecto 70 % económica, 20 % lujo y 10 % asistencia). */
    private Grupo generarGrupo() {
        int numero = azar.nextInt(100);
        if (numero < configuracion.getProbEconomica()) {
            return Grupo.ECONOMICA;
        } else if (numero < configuracion.getProbEconomica() + configuracion.getProbLujo()) {
            return Grupo.LUJO;
        }
        return Grupo.ASISTENCIA;
    }

    // --- Consultas para la GUI (solo lectura) ---

    /**
     * Devuelve las probabilidades de cada grupo, que se pueden cambiar desde Configuración.
     *
     * @return las probabilidades de cada grupo
     */
    public ConfiguracionAbordaje getConfiguracion() {
        return configuracion;
    }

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
     * Devuelve cuántos pasajeros todavía no llegan a la sala.
     *
     * @return cuántos pasajeros todavía no llegan a la sala
     */
    public int porLlegar() {
        return sinLlegar == null ? 0 : sinLlegar.longitud();
    }

    /**
     * Devuelve cuántos pasajeros esperan en la cola de la sala.
     *
     * @return cuántos pasajeros esperan en la cola de la sala
     */
    public int enEspera() {
        return cola == null ? 0 : cola.longitud();
    }

    /**
     * Devuelve el pasajero que está en el puesto k de la cola, en el orden en que van a subir.
     *
     * @param k el puesto, desde 0 (el frente)
     * @return el pasajero de ese puesto
     * @throws IndexOutOfBoundsException si no hay nadie en ese puesto
     */
    public PasajeroAbordaje enCola(int k) {
        if (cola == null) {
            throw new IndexOutOfBoundsException("La cola está vacía");
        }
        return cola.obtener(k);
    }

    /**
     * Busca en qué puesto de la cola está un pasajero.
     *
     * @param p el pasajero
     * @return su puesto, desde 0 (el frente), o -1 si no está en la cola
     */
    public int posicionEnCola(PasajeroAbordaje p) {
        for (int k = 0; k < enEspera(); k++) {
            if (cola.obtener(k) == p) {
                return k;
            }
        }
        return -1;
    }

    /**
     * Devuelve el próximo pasajero en subir, o null si no hay nadie en la sala.
     *
     * @return el próximo pasajero en subir, o null si no hay nadie en la sala
     */
    public PasajeroAbordaje siguiente() {
        return cola == null || cola.esVacia() ? null : cola.frente();
    }

    /**
     * Devuelve el último pasajero que llegó a la sala, o null si todavía no ha llegado nadie.
     *
     * @return el último pasajero que llegó a la sala, o null si todavía no ha llegado nadie
     */
    public PasajeroAbordaje ultimoEnLlegar() {
        return ultimoEnLlegar;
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
