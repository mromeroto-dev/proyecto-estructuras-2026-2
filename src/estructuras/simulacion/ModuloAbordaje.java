package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.datos.ColaPrioridad;
import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import estructuras.modelo.Figura;
import estructuras.modelo.Grupo;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Sexo;
import java.util.Random;

/**
 * Módulo 3: abordaje. Estructura principal: cola con prioridad.
 *
 * Basado en el código de abordaje del grupo (claseAbordaje): se llena el
 * avión elegido en el módulo de asientos con un pasajero por asiento, y el
 * grupo de cada uno es la zona de su asiento (lujo, asistencia o económica).
 * Después los pasajeros van llegando a la sala de abordaje en desorden, como
 * en un aeropuerto, y cada uno entra a la cola con prioridad de su grupo.
 * Suben al avión por prioridad: primero quienes necesitan asistencia, luego
 * clase de lujo y por último económica. Dentro de cada grupo suben en orden
 * de llegada (la ColaPrioridad lo garantiza por sí sola, así que no hace
 * falta guardar el orden aparte).
 *
 * En el modo historia el avión no se llena entero: viajan solo los del
 * manifiesto de la jornada (ver Jornada), y los demás asientos van vacíos.
 */
public class ModuloAbordaje {

    /** Un pasajero con su asiento: todavía no llega, espera en la cola o ya está a bordo. */
    public static class PasajeroAbordaje {

        private final Asiento asiento;
        private final Grupo grupo;
        private final Figura figura;
        private final String nombre;  // null si no se sabe (en el modo libre nadie tiene nombre)
        private int numero;           // orden de llegada a la sala, desde 1 (0 mientras no llega)
        private boolean aBordo;

        /**
         * Crea un pasajero sin nombre que todavía no llega a la sala.
         *
         * @param asiento el asiento que le corresponde
         * @param grupo   su grupo de abordaje (la zona de su asiento)
         * @param figura  el dibujo que lo representa
         */
        public PasajeroAbordaje(Asiento asiento, Grupo grupo, Figura figura) {
            this(asiento, grupo, figura, null);
        }

        /**
         * Crea un pasajero que todavía no llega a la sala.
         *
         * @param asiento el asiento que le corresponde
         * @param grupo   su grupo de abordaje (la zona de su asiento)
         * @param figura  el dibujo que lo representa
         * @param nombre  su nombre, o null si no se sabe
         */
        public PasajeroAbordaje(Asiento asiento, Grupo grupo, Figura figura, String nombre) {
            this.asiento = asiento;
            this.grupo = grupo;
            this.figura = figura;
            this.nombre = nombre;
        }

        /**
         * Devuelve el número del pasajero, que es su orden de llegada a la sala.
         *
         * @return el número del pasajero, desde 1, o 0 si todavía no llega
         */
        public int getNumero() {
            return numero;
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
         * Devuelve el dibujo que lo representa.
         *
         * @return el dibujo que lo representa
         */
        public Figura getFigura() {
            return figura;
        }

        /**
         * Devuelve su nombre, o null si no se sabe.
         *
         * @return su nombre, o null si no se sabe
         */
        public String getNombre() {
            return nombre;
        }

        /**
         * Devuelve true si ya llegó a la sala de abordaje (está en la cola o ya subió).
         *
         * @return true si ya llegó a la sala de abordaje
         */
        public boolean haLlegado() {
            return numero > 0;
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
         * Devuelve una descripción, por ejemplo "Pasajero 12 · 2F · Clase de lujo",
         * o "Asiento 2F · Clase de lujo" si todavía no llega. Si tiene nombre, va
         * después del número: "Pasajero 12 (Ana Gómez) · 2F · Clase de lujo".
         *
         * @return la descripción del pasajero
         */
        @Override
        public String toString() {
            String quien = nombre == null ? "" : " (" + nombre + ")";
            if (!haLlegado()) {
                return "Asiento " + asiento.codigo() + quien + " · " + grupo;
            }
            return "Pasajero " + numero + quien + " · " + asiento.codigo() + " · " + grupo;
        }
    }

    private final Random azar;
    private final Random azarFiguras;               // aparte: así la figura no cambia el orden de llegada de una semilla
    private Cola<PasajeroAbordaje> sinLlegar;      // los que todavía no llegan a la sala, en el orden en que van a llegar
    private ColaPrioridad<PasajeroAbordaje> cola;   // los que esperan en la sala, una cola por grupo
    private Matriz<PasajeroAbordaje> mapa;          // qué pasajero va en cada asiento (null si va vacío)
    private Arreglo<PasajeroAbordaje> abordados;    // los que ya subieron, en orden
    private String modelo;                          // nombre del avión que se llenó
    private int total;                              // cuántos pasajeros tiene el avión
    private Grupo grupoAbordando;                   // grupo del último que subió
    private PasajeroAbordaje ultimoEnLlegar;
    private int llegados;                           // cuántos han llegado (para numerarlos)

    /** Crea el módulo sin pasajeros. */
    public ModuloAbordaje() {
        this(new Random(), new Random());
    }

    /**
     * Crea el módulo con una semilla fija: siempre llegan en el mismo orden (útil para probar).
     *
     * @param semilla la semilla del generador de números aleatorios
     */
    public ModuloAbordaje(long semilla) {
        this(new Random(semilla), new Random(semilla + 1));
    }

    /**
     * Vuelve a empezar el azar del orden de llegada desde una semilla.
     *
     * @param semilla la semilla
     */
    public void sembrar(long semilla) {
        azar.setSeed(semilla);
        azarFiguras.setSeed(semilla + 1);
    }

    private ModuloAbordaje(Random azar, Random azarFiguras) {
        this.azar = azar;
        this.azarFiguras = azarFiguras;
    }

    /**
     * Llena el avión elegido en el módulo de asientos: crea un pasajero por
     * cada asiento, del grupo de la zona de ese asiento y con una figura al
     * azar, y decide al azar en qué orden van a llegar a la sala. Todavía no
     * llega nadie (ver llegar).
     * Si ya había pasajeros, empieza de nuevo.
     *
     * @param asientos el módulo de asientos, con el modelo, las filas y las zonas actuales
     * @return cuántos pasajeros se crearon
     * @throws IllegalStateException si no hay un modelo elegido o el avión no tiene filas
     */
    public int llenarAvion(ModuloAsientos asientos) {
        empezarAvion(asientos);
        Arreglo<PasajeroAbordaje> todos = new Arreglo<>();
        for (int i = 0; i < asientos.filas(); i++) {
            for (int j = 0; j < asientos.columnas(); j++) {
                Sexo sexo = azarFiguras.nextBoolean() ? Sexo.FEMENINO : Sexo.MASCULINO;
                Figura figura = new Figura(sexo, 1 + azarFiguras.nextInt(Figura.POR_SEXO));
                PasajeroAbordaje p = new PasajeroAbordaje(asientos.obtenerAsiento(i, j), asientos.zonaDe(i), figura);
                mapa.asignar(i, j, p);
                todos.agregar(p);
            }
        }
        sortearLlegada(todos);
        return todos.longitud();
    }

    /**
     * Llena el avión solo con los pasajeros de un manifiesto (la lista de
     * quienes viajan, cada uno con su asiento); los demás asientos van vacíos.
     * Cada pasajero conserva su nombre y su figura, y su grupo es la zona de
     * su asiento. Como en llenarAvion, se sortea el orden de llegada y todavía
     * no llega nadie. Lo usa el modo historia.
     *
     * @param asientos   el módulo de asientos, con el modelo, las filas y las zonas actuales
     * @param manifiesto los pasajeros que viajan, cada uno con un asiento distinto
     * @return cuántos pasajeros se crearon (los del manifiesto)
     * @throws IllegalStateException    si no hay un modelo elegido o el avión no tiene filas
     * @throws IllegalArgumentException si un pasajero no tiene asiento, su asiento no existe o se repite
     */
    public int llenarAvion(ModuloAsientos asientos, Arreglo<Pasajero> manifiesto) {
        empezarAvion(asientos);
        Arreglo<PasajeroAbordaje> todos = new Arreglo<>();
        for (int k = 0; k < manifiesto.longitud(); k++) {
            Pasajero pasajero = manifiesto.obtener(k);
            Asiento asiento = pasajero.getAsiento();
            if (asiento == null || asiento.getFila() >= asientos.filas() || asiento.getColumna() >= asientos.columnas()) {
                throw new IllegalArgumentException(pasajero.getNombre() + " no tiene un asiento de este avión");
            }
            if (mapa.obtener(asiento.getFila(), asiento.getColumna()) != null) {
                throw new IllegalArgumentException("El asiento " + asiento + " está dos veces en el manifiesto");
            }
            PasajeroAbordaje p = new PasajeroAbordaje(asiento, asientos.zonaDe(asiento.getFila()), pasajero.getFigura(),
                    pasajero.getNombre());
            mapa.asignar(asiento.getFila(), asiento.getColumna(), p);
            todos.agregar(p);
        }
        sortearLlegada(todos);
        return todos.longitud();
    }

    /**
     * Saca a todos los pasajeros: el módulo queda como al crearlo, sin avión
     * lleno. Lo usa el modo historia al empezar cada jornada.
     */
    public void vaciar() {
        sinLlegar = null;
        cola = null;
        mapa = null;
        abordados = null;
        modelo = null;
        total = 0;
        grupoAbordando = null;
        ultimoEnLlegar = null;
        llegados = 0;
    }

    /** Deja el avión con todos sus asientos vacíos y nadie en la sala. */
    private void empezarAvion(ModuloAsientos asientos) {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión en la sección Asientos");
        }
        if (asientos.capacidad() == 0) {
            throw new IllegalStateException("El avión no tiene asientos: crea al menos una fila en Asientos");
        }
        vaciar();
        cola = new ColaPrioridad<>(Grupo.values().length);
        mapa = new Matriz<>(asientos.columnas());
        for (int i = 0; i < asientos.filas(); i++) {
            mapa.agregarFila();
        }
        abordados = new Arreglo<>();
        modelo = asientos.getModelo().nombre();
    }

    /** Sortea el orden en que van a llegar los pasajeros y los pone en la cola de los que no han llegado. */
    private void sortearLlegada(Arreglo<PasajeroAbordaje> todos) {
        // Orden de llegada al azar (Fisher-Yates): de atrás hacia adelante, cada uno se
        // intercambia con uno de los que están antes de él o consigo mismo
        for (int i = todos.longitud() - 1; i > 0; i--) {
            int j = azar.nextInt(i + 1);
            PasajeroAbordaje aux = todos.obtener(i);
            todos.asignar(i, todos.obtener(j));
            todos.asignar(j, aux);
        }
        sinLlegar = new Cola<>();
        for (int i = 0; i < todos.longitud(); i++) {
            sinLlegar.encolar(todos.obtener(i));
        }
        total = todos.longitud();
    }

    /**
     * Hace llegar a la sala hasta {@code cantidad} pasajeros, en el orden que
     * se sorteó al llenar el avión. Cada uno recibe su número de llegada y
     * entra al final de la cola de su grupo, así que queda delante de todos
     * los de menor prioridad y detrás de los de su grupo que llegaron antes.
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
            llegados++;
            p.numero = llegados;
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
     * @return el pasajero de ese asiento, o null si el asiento va vacío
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
        return total;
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
     * Devuelve el próximo pasajero en llegar a la sala, o null si ya llegaron todos.
     *
     * @return el próximo pasajero en llegar a la sala, o null si ya llegaron todos
     */
    public PasajeroAbordaje siguienteEnLlegar() {
        return sinLlegar == null || sinLlegar.esVacia() ? null : sinLlegar.frente();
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
                PasajeroAbordaje p = mapa.obtener(i, j);
                if (p != null && p.getGrupo() == grupo) {
                    c++;
                }
            }
        }
        return c;
    }
}
