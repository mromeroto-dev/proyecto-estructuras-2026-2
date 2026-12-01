package estructuras.simulacion;

import estructuras.datos.ArbolAVL;
import estructuras.datos.ArbolAVL.Rotacion;
import estructuras.datos.ArbolNario;
import estructuras.datos.Arreglo;
import estructuras.modelo.Destino;
import estructuras.modelo.Lugar;
import estructuras.modelo.Catalogo;
import estructuras.modelo.Pais;
import estructuras.modelo.Vuelo;
import java.util.Random;

/**
 * Módulo de destinos. Estructura principal: árbol n-ario.
 *
 * El catálogo es una jerarquía de tres niveles: la raíz («Destinos») tiene
 * por hijos los países disponibles, y los hijos de cada país son sus aeropuertos. Cada
 * país tiene los aeropuertos que necesite (por eso el árbol es n-ario: un
 * nodo puede tener cualquier cantidad de hijos).
 *
 * Además hay un índice por nombre de ciudad, que es un árbol AVL: buscar
 * una ciudad por su nombre en el árbol n-ario obliga a recorrerlo todo
 * (O(n)), y en el índice baja por un solo camino (O(log n), porque el AVL se
 * mantiene equilibrado aunque los destinos se carguen en orden alfabético).
 *
 * El índice se puede «averiar»: una rama de 5 a 9 destinos (un subárbol) se
 * vuelve a cargar con el equilibrio automático apagado y en un mal orden
 * (ver Averia), y queda desequilibrada; el resto del índice queda igual. Se
 * arregla rotando a mano o con los pasos del técnico (ver ArbolAVL); en cuanto
 * queda equilibrado, se vuelve a encender el equilibrio.
 *
 * El vuelo sale de Bogotá hacia el destino elegido.
 */
public class ModuloDestinos {

    /** En qué mal orden se vuelve a cargar la rama averiada del índice (sin equilibrio). */
    public enum Averia {
        /** Cada uno es el mayor y queda a la derecha del anterior: una lista hacia la derecha. */
        ALFABETICA("en orden alfabético"),
        /** Cada uno es el menor: una lista hacia la izquierda. */
        INVERSA("al revés del alfabeto"),
        /** El menor, el mayor, el segundo menor...: una lista que va y vuelve (pide rotaciones dobles). */
        ZIGZAG("en zigzag"),
        /** Cada vez el menor o el mayor de los que faltan, al azar: una lista con curvas al azar. */
        SALTEADA("saltando de punta a punta"),
        /** En un orden al azar que la deja bien desequilibrada: no queda una lista, pero casi. */
        AL_AZAR("en desorden");

        private final String descripcion;

        Averia(String descripcion) {
            this.descripcion = descripcion;
        }

        /**
         * Devuelve cómo quedó cargada la rama, para mostrarlo en pantalla.
         *
         * @return por ejemplo "en orden alfabético"
         */
        @Override
        public String toString() {
            return descripcion;
        }
    }

    /** Los países, en orden alfabético, con la posición de su nodo en el mapa. */
    private static final Pais[] PAISES = {
        new Pais("Argentina", -35.0, -64.0),
        new Pais("Brasil", -10.0, -52.0),
        new Pais("Canadá", 56.0, -100.0),
        new Pais("Chile", -29.0, -71.0),
        new Pais("Colombia", 4.0, -73.0),
        new Pais("Ecuador", -1.5, -78.5),
        new Pais("España", 40.2, -3.7),
        new Pais("Estados Unidos", 39.0, -98.0),
        new Pais("Francia", 46.6, 2.4),
        new Pais("México", 23.6, -102.5),
        new Pais("Panamá", 8.6, -80.3),
        new Pais("Perú", -9.5, -75.0),
        new Pais("Portugal", 39.6, -11.5)
    };

    /** Los aeropuertos, en orden alfabético (distancias desde Bogotá y coordenadas aproximadas). */
    private static final Destino[] DESTINOS = {
        new Destino("Barcelona", "BCN", "España", 8550, 41.30, 2.08),
        new Destino("Buenos Aires", "EZE", "Argentina", 4660, -34.82, -58.54),
        new Destino("Cali", "CLO", "Colombia", 280, 3.54, -76.38),
        new Destino("Cancún", "CUN", "México", 2280, 21.04, -86.87),
        new Destino("Cartagena", "CTG", "Colombia", 660, 10.44, -75.51),
        new Destino("Ciudad de México", "MEX", "México", 3160, 19.44, -99.07),
        new Destino("Cusco", "CUZ", "Perú", 2000, -13.54, -71.94),
        new Destino("Guadalajara", "GDL", "México", 3640, 20.52, -103.31),
        new Destino("Guayaquil", "GYE", "Ecuador", 990, -2.16, -79.88),
        new Destino("Lima", "LIM", "Perú", 1880, -12.02, -77.11),
        new Destino("Lisboa", "LIS", "Portugal", 7640, 38.77, -9.13),
        new Destino("Los Ángeles", "LAX", "Estados Unidos", 5600, 33.94, -118.41),
        new Destino("Madrid", "MAD", "España", 8030, 40.47, -3.56),
        new Destino("Medellín", "MDE", "Colombia", 215, 6.17, -75.43),
        new Destino("Miami", "MIA", "Estados Unidos", 2430, 25.79, -80.29),
        new Destino("Montreal", "YUL", "Canadá", 4460, 45.47, -73.74),
        new Destino("Nueva York", "JFK", "Estados Unidos", 3990, 40.64, -73.78),
        new Destino("Orlando", "MCO", "Estados Unidos", 2740, 28.43, -81.31),
        new Destino("Panamá", "PTY", "Panamá", 760, 9.07, -79.38),
        new Destino("París", "CDG", "Francia", 8630, 49.01, 2.55),
        new Destino("Quito", "UIO", "Ecuador", 720, -0.13, -78.36),
        new Destino("Río de Janeiro", "GIG", "Brasil", 4520, -22.81, -43.25),
        new Destino("San Andrés", "ADZ", "Colombia", 1200, 12.58, -81.71),
        new Destino("Santa Marta", "SMR", "Colombia", 715, 11.12, -74.23),
        new Destino("Santiago", "SCL", "Chile", 4250, -33.39, -70.79),
        new Destino("São Paulo", "GRU", "Brasil", 4330, -23.43, -46.47),
        new Destino("Toronto", "YYZ", "Canadá", 4360, 43.68, -79.63)
    };

    /** El destino con el que arranca el vuelo. */
    public static final String DESTINO_INICIAL = "Madrid";
    /** De dónde salen los vuelos (no puede ser un destino). */
    public static final String ORIGEN = "Bogotá";
    /** Lo más lejos que puede estar un lugar de Bogotá: media vuelta a la Tierra, en km. */
    public static final int DISTANCIA_MAXIMA = 20_040;

    private final Catalogo raiz = new Catalogo();
    private final ArbolNario<Lugar> catalogo = new ArbolNario<>(raiz);
    private ArbolAVL<Destino> indice = new ArbolAVL<>();
    private Averia averia;                          // null si el índice se cargó equilibrado
    private Arreglo<Destino> zona = new Arreglo<>(); // los destinos de la rama averiada
    private int rotacionesAMano;      // desde la última carga
    private int rotacionesDelTecnico; // simples (una doble cuenta dos), desde la última carga
    private final Vuelo vuelo;
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    /** Crea el catálogo con los países y aeropuertos de siempre, y el vuelo ED2026 de Bogotá a Madrid. */
    public ModuloDestinos() {
        for (Pais p : PAISES) {
            catalogo.agregar(raiz, p);
        }
        for (Destino d : DESTINOS) {
            catalogo.agregar(buscarPais(d.pais()), d);
            indice.insertar(d); // en orden alfabético: el AVL lo mantiene equilibrado
        }
        vuelo = new Vuelo("ED2026", "Bogotá (BOG)", buscar(DESTINO_INICIAL));
    }

    /**
     * Registra una acción que se ejecuta cada vez que cambia el destino del vuelo o el catálogo.
     *
     * @param oyente lo que se ejecuta
     */
    public void alCambiar(Runnable oyente) {
        oyentes.agregar(oyente);
    }

    // --- Recorrer el catálogo por niveles ---

    /**
     * Devuelve la raíz del catálogo.
     *
     * @return la raíz («Destinos»)
     */
    public Catalogo getRaiz() {
        return raiz;
    }

    /**
     * Devuelve los países: los hijos de la raíz (los países disponibles).
     *
     * @return los países, en orden alfabético
     */
    public Arreglo<Pais> paises() {
        Arreglo<Lugar> hijos = catalogo.hijos(raiz);
        Arreglo<Pais> paises = new Arreglo<>();
        for (int i = 0; i < hijos.longitud(); i++) {
            paises.agregar((Pais) hijos.obtener(i));
        }
        return paises;
    }

    /**
     * Devuelve los aeropuertos de un país: sus hijos.
     *
     * @param pais el país
     * @return sus aeropuertos
     */
    public Arreglo<Destino> aeropuertosDe(Pais pais) {
        Arreglo<Lugar> hijos = catalogo.hijos(pais);
        Arreglo<Destino> aeropuertos = new Arreglo<>();
        for (int i = 0; i < hijos.longitud(); i++) {
            aeropuertos.agregar((Destino) hijos.obtener(i));
        }
        return aeropuertos;
    }

    /**
     * Busca un país por su nombre, bajando un nivel desde la raíz.
     *
     * @param nombre el nombre del país (con o sin tildes)
     * @return el país, o null si no está
     */
    public Pais buscarPais(String nombre) {
        String clave = Destino.normalizar(nombre);
        Arreglo<Pais> paises = paises();
        for (int i = 0; i < paises.longitud(); i++) {
            if (Destino.normalizar(paises.obtener(i).nombre()).equals(clave)) {
                return paises.obtener(i);
            }
        }
        return null;
    }

    /**
     * Devuelve el país de un aeropuerto: su padre en el catálogo.
     *
     * @param d el aeropuerto
     * @return su país
     */
    public Pais paisDe(Destino d) {
        return (Pais) catalogo.padre(d);
    }

    /**
     * Devuelve el camino del catálogo hasta un aeropuerto: la raíz («Destinos»), su país y él.
     *
     * @param d el aeropuerto
     * @return el camino desde la raíz (vacío si no está)
     */
    public Arreglo<Lugar> camino(Destino d) {
        return catalogo.camino(d);
    }

    // --- Buscar, elegir, agregar y borrar ---

    /**
     * Busca un destino por el nombre de su ciudad (sin importar tildes ni mayúsculas), en el índice.
     *
     * @param ciudad el nombre de la ciudad
     * @return el destino, o null si no está en el catálogo
     */
    public Destino buscar(String ciudad) {
        return indice.buscar(Destino.buscado(ciudad));
    }

    /**
     * Devuelve cuántos pasos da la búsqueda de una ciudad en el índice.
     *
     * @param ciudad el nombre de la ciudad
     * @return los nodos del índice que se revisan
     */
    public int pasosEnElIndice(String ciudad) {
        return indice.camino(Destino.buscado(ciudad)).longitud();
    }

    /**
     * Elige el destino del vuelo.
     *
     * @param ciudad el nombre de la ciudad
     * @return el destino elegido
     * @throws IllegalArgumentException si la ciudad no está en el catálogo
     */
    public Destino elegirDestino(String ciudad) {
        Destino d = buscar(ciudad);
        if (d == null) {
            throw new IllegalArgumentException("«" + ciudad + "» no está en el catálogo de destinos");
        }
        vuelo.setDestino(d);
        avisar();
        return d;
    }

    /**
     * Agrega un aeropuerto a su país (que ya tiene que estar en el catálogo).
     *
     * @param d el aeropuerto nuevo
     * @throws IllegalArgumentException si su país no está, ya hay un destino con esa ciudad o con ese
     *                                  código, es Bogotá (de ahí salen los vuelos) o la distancia no es posible
     */
    public void agregar(Destino d) {
        Pais pais = buscarPais(d.pais());
        if (pais == null) {
            throw new IllegalArgumentException("«" + d.pais() + "» no está en el catálogo de países");
        }
        if (d.clave().equals(Destino.normalizar(ORIGEN))) {
            throw new IllegalArgumentException("Bogotá es de donde salen todos los vuelos: no puede ser un destino");
        }
        if (buscar(d.ciudad()) != null) {
            throw new IllegalArgumentException(d.ciudad() + " ya está en el catálogo");
        }
        if (d.distanciaKm() <= 0 || d.distanciaKm() > DISTANCIA_MAXIMA) {
            throw new IllegalArgumentException("La distancia desde Bogotá va de 1 a " + DISTANCIA_MAXIMA
                    + " km: ningún lugar de la Tierra está más lejos que eso");
        }
        if (!d.codigo().isEmpty()) {
            Arreglo<Destino> todos = indice.inorden();
            for (int k = 0; k < todos.longitud(); k++) {
                if (todos.obtener(k).codigo().equals(d.codigo())) {
                    throw new IllegalArgumentException("El código " + d.codigo() + " ya es de " + todos.obtener(k).ciudad());
                }
            }
            if (d.codigo().equals("BOG")) {
                throw new IllegalArgumentException("El código BOG es de Bogotá, de donde salen los vuelos");
            }
        }
        Destino conPais = new Destino(d.ciudad(), d.codigo(), pais.nombre(), d.distanciaKm(), d.latitud(), d.longitud());
        catalogo.agregar(pais, conPais);
        indice.insertar(conPais);
        avisar();
    }

    /**
     * Borra un aeropuerto del catálogo (y del índice).
     *
     * @param ciudad el nombre de la ciudad
     * @return el destino que se borró
     * @throws IllegalArgumentException si no está, o si es el destino del vuelo
     */
    public Destino borrar(String ciudad) {
        Destino d = buscar(ciudad);
        if (d == null) {
            throw new IllegalArgumentException("«" + ciudad + "» no está en el catálogo de destinos");
        }
        if (d.equals(vuelo.getDestino())) {
            throw new IllegalArgumentException(d.ciudad() + " es el destino del vuelo: elige otro antes de borrarlo");
        }
        catalogo.borrar(d);
        indice.borrar(d);
        avisar();
        return d;
    }

    // --- Consultas ---

    /**
     * Devuelve el catálogo, para recorrerlo y dibujarlo (los cambios se hacen con agregar y borrar).
     *
     * @return el árbol n-ario: destinos, países y aeropuertos
     */
    public ArbolNario<Lugar> getCatalogo() {
        return catalogo;
    }

    /**
     * Devuelve el índice por nombre de ciudad, para consultarlo y dibujarlo
     * (los cambios se hacen con recargarIndice, rotar y pasoDelTecnico).
     *
     * @return el árbol AVL de los destinos
     */
    public ArbolAVL<Destino> getIndice() {
        return indice;
    }

    // --- La avería del índice y su arreglo ---

    /**
     * Vuelve a cargar el índice equilibrado: los destinos del catálogo en orden
     * alfabético, con el equilibrio automático encendido (el AVL rota mientras tanto).
     */
    public void recargarIndice() {
        indice = nuevoIndiceEquilibrado();
        averia = null;
        zona = new Arreglo<>();
        rotacionesAMano = 0;
        rotacionesDelTecnico = 0;
        avisar();
    }

    private ArbolAVL<Destino> nuevoIndiceEquilibrado() {
        Arreglo<Destino> enOrden = indice.inorden();
        ArbolAVL<Destino> nuevo = new ArbolAVL<>();
        for (int k = 0; k < enOrden.longitud(); k++) {
            nuevo.insertar(enOrden.obtener(k));
        }
        return nuevo;
    }

    /**
     * Avería una rama del índice: parte del índice equilibrado, elige al azar
     * un subárbol de {@code minimo} a {@code maximo} destinos y lo vuelve a
     * cargar en un mal orden, con el equilibrio automático apagado. El resto
     * del índice queda igual.
     *
     * Se arma insertando los destinos en preorden (así sale el mismo árbol),
     * pero con los de la rama, que en el preorden van seguidos, en el mal orden.
     *
     * @param tipo   en qué mal orden se carga la rama
     * @param minimo cuántos destinos tiene la rama, como mínimo
     * @param maximo cuántos destinos tiene la rama, como máximo
     * @param azar   de dónde salen la rama y, si hace falta, el orden
     */
    public void averiarIndice(Averia tipo, int minimo, int maximo, Random azar) {
        ArbolAVL<Destino> sano = nuevoIndiceEquilibrado();
        Arreglo<Destino> pre = sano.preorden();
        // Las ramas que sirven: las que tienen de minimo a maximo destinos (si no hay, la más cercana)
        Arreglo<Destino> sirven = new Arreglo<>();
        Destino cercana = sano.getRaiz();
        int mejor = Integer.MAX_VALUE;
        for (int k = 0; k < pre.longitud(); k++) {
            int t = tamanoDe(sano, pre.obtener(k));
            if (t >= minimo && t <= maximo) {
                sirven.agregar(pre.obtener(k));
            }
            int distancia = t < minimo ? minimo - t : t - maximo;
            if (distancia < mejor) {
                mejor = distancia;
                cercana = pre.obtener(k);
            }
        }
        Destino raizRama = sirven.esVacio() ? cercana : sirven.obtener(azar.nextInt(sirven.longitud()));
        int desde = 0;
        while (!pre.obtener(desde).equals(raizRama)) {
            desde++;
        }
        int tamano = tamanoDe(sano, raizRama);

        // Los de la rama, en orden alfabético, y luego en el mal orden
        Arreglo<Destino> enOrden = new Arreglo<>();
        for (int k = desde; k < desde + tamano; k++) {
            enOrden.agregar(pre.obtener(k));
        }
        ordenar(enOrden);
        Arreglo<Destino> malOrden = desordenar(tipo, enOrden, azar);

        ArbolAVL<Destino> nuevo = new ArbolAVL<>();
        nuevo.setAutomatico(false);
        for (int k = 0; k < desde; k++) {
            nuevo.insertar(pre.obtener(k));
        }
        for (int k = 0; k < malOrden.longitud(); k++) {
            nuevo.insertar(malOrden.obtener(k));
        }
        for (int k = desde + tamano; k < pre.longitud(); k++) {
            nuevo.insertar(pre.obtener(k));
        }
        indice = nuevo;
        averia = tipo;
        zona = enOrden;
        rotacionesAMano = 0;
        rotacionesDelTecnico = 0;
        avisar();
    }

    /** Cuántos destinos tiene el subárbol de un destino. */
    private static int tamanoDe(ArbolAVL<Destino> arbol, Destino d) {
        return d == null ? 0 : 1 + tamanoDe(arbol, arbol.izquierdo(d)) + tamanoDe(arbol, arbol.derecho(d));
    }

    /** Ordena por inserción (son pocos). */
    private static void ordenar(Arreglo<Destino> a) {
        for (int i = 1; i < a.longitud(); i++) {
            Destino d = a.obtener(i);
            int j = i - 1;
            while (j >= 0 && a.obtener(j).compareTo(d) > 0) {
                a.asignar(j + 1, a.obtener(j));
                j--;
            }
            a.asignar(j + 1, d);
        }
    }

    /** Los destinos (en orden alfabético) en el mal orden de la avería. */
    private static Arreglo<Destino> desordenar(Averia tipo, Arreglo<Destino> enOrden, Random azar) {
        int n = enOrden.longitud();
        Arreglo<Destino> salida = new Arreglo<>();
        switch (tipo) {
            case ALFABETICA -> {
                for (int k = 0; k < n; k++) {
                    salida.agregar(enOrden.obtener(k));
                }
            }
            case INVERSA -> {
                for (int k = n - 1; k >= 0; k--) {
                    salida.agregar(enOrden.obtener(k));
                }
            }
            case ZIGZAG, SALTEADA -> {
                // Cada vez, el menor o el mayor de los que faltan: alternando, o al azar
                int bajo = 0;
                int alto = n - 1;
                for (int k = 0; k < n; k++) {
                    boolean elMenor = tipo == Averia.ZIGZAG ? k % 2 == 0 : azar.nextBoolean();
                    salida.agregar(enOrden.obtener(elMenor ? bajo++ : alto--));
                }
            }
            case AL_AZAR -> {
                // Órdenes al azar hasta que uno deje la rama bien desequilibrada (si no, saltando)
                for (int intento = 0; intento < 300; intento++) {
                    Arreglo<Destino> prueba = new Arreglo<>();
                    for (int k = 0; k < n; k++) {
                        prueba.agregar(enOrden.obtener(k));
                    }
                    for (int i = n - 1; i > 0; i--) { // Fisher-Yates
                        int j = azar.nextInt(i + 1);
                        Destino aux = prueba.obtener(i);
                        prueba.asignar(i, prueba.obtener(j));
                        prueba.asignar(j, aux);
                    }
                    ArbolAVL<Destino> rama = new ArbolAVL<>();
                    rama.setAutomatico(false);
                    for (int k = 0; k < n; k++) {
                        rama.insertar(prueba.obtener(k));
                    }
                    if (!rama.estaEquilibrado() && rama.altura() >= n - 2 && rama.altura() < n) {
                        return prueba;
                    }
                }
                return desordenar(Averia.SALTEADA, enOrden, azar);
            }
        }
        return salida;
    }

    /**
     * Rota a mano el índice en el nodo de una ciudad. Si el equilibrio
     * automático estaba encendido, se apaga (rotar a mano lo puede desequilibrar).
     *
     * @param ciudad       la ciudad del nodo
     * @param aLaIzquierda true para subir su hijo derecho, false para subir el izquierdo
     * @return la rotación que se hizo
     * @throws IllegalArgumentException si la ciudad no está o no tiene el hijo que tendría que subir
     */
    public Rotacion<Destino> rotar(String ciudad, boolean aLaIzquierda) {
        Destino d = buscar(ciudad);
        if (d == null) {
            throw new IllegalArgumentException("«" + ciudad + "» no está en el índice");
        }
        Destino sube = aLaIzquierda ? indice.derecho(d) : indice.izquierdo(d);
        if (sube == null) {
            throw new IllegalArgumentException(d.ciudad() + " no tiene hijo " + (aLaIzquierda ? "derecho" : "izquierdo")
                    + ": no hay quién suba, no se puede rotar a la " + (aLaIzquierda ? "izquierda" : "derecha"));
        }
        indice.setAutomatico(false);
        if (aLaIzquierda) {
            indice.rotarIzquierda(d);
        } else {
            indice.rotarDerecha(d);
        }
        rotacionesAMano++;
        avisar();
        return indice.getUltimasRotaciones().obtener(0);
    }

    /**
     * El técnico hace una de las rotaciones que faltan (simple o doble, en el
     * nodo desequilibrado más profundo). Cuando ya no falta ninguna, enciende
     * el equilibrio automático.
     *
     * @return la rotación que hizo, o null si el índice ya estaba equilibrado
     */
    public Rotacion<Destino> pasoDelTecnico() {
        Rotacion<Destino> r = indice.equilibrarUnPaso();
        if (r == null) {
            indice.setAutomatico(true);
        } else {
            rotacionesDelTecnico += r.tipo().rotaciones();
        }
        avisar();
        return r;
    }

    /**
     * Si el índice ya quedó equilibrado (por ejemplo, rotando a mano), enciende
     * el equilibrio automático.
     *
     * @return true si el índice está equilibrado (y el equilibrio, encendido)
     */
    public boolean encenderEquilibrio() {
        if (!indice.estaEquilibrado()) {
            return false;
        }
        if (!indice.isAutomatico()) {
            indice.setAutomatico(true);
            avisar();
        }
        return true;
    }

    /**
     * Devuelve true si el índice está equilibrado como un AVL.
     *
     * @return true si ningún nodo tiene factor de equilibrio de más de 1 (o de menos de −1)
     */
    public boolean indiceEquilibrado() {
        return indice.estaEquilibrado();
    }

    /**
     * Devuelve la altura más baja que puede tener el índice con sus destinos:
     * la de un árbol completo, ⌈log₂(n + 1)⌉.
     *
     * @return la altura mínima (5 con 27 destinos)
     */
    public int alturaMinima() {
        int h = 0;
        while ((1 << h) - 1 < indice.tamano()) {
            h++;
        }
        return h;
    }

    /**
     * Devuelve cuántos niveles de altura le sobran al índice comparado con la altura mínima.
     *
     * @return la altura menos la mínima (0 si es lo más bajo posible)
     */
    public int nivelesDeMas() {
        return Math.max(0, indice.altura() - alturaMinima());
    }

    /**
     * Devuelve en qué mal orden se cargó la rama averiada del índice.
     *
     * @return la avería, o null si el índice se cargó equilibrado
     */
    public Averia getAveria() {
        return averia;
    }

    /**
     * Devuelve los destinos de la rama averiada, en orden alfabético (para
     * acercarse a ella en el dibujo).
     *
     * @return los destinos de la rama, vacío si el índice se cargó equilibrado
     */
    public Arreglo<Destino> getZonaAveriada() {
        return zona;
    }

    /**
     * Devuelve cuántas rotaciones se han hecho a mano desde la última carga.
     *
     * @return las rotaciones a mano
     */
    public int getRotacionesAMano() {
        return rotacionesAMano;
    }

    /**
     * Devuelve cuántas rotaciones simples hizo el técnico desde la última carga (una doble cuenta dos).
     *
     * @return las rotaciones del técnico
     */
    public int getRotacionesDelTecnico() {
        return rotacionesDelTecnico;
    }

    /**
     * Devuelve cuántos aeropuertos tiene el catálogo.
     *
     * @return cuántos aeropuertos tiene el catálogo
     */
    public int cantidadAeropuertos() {
        return indice.tamano();
    }

    /**
     * Devuelve el vuelo, con su destino actual.
     *
     * @return el vuelo
     */
    public Vuelo getVuelo() {
        return vuelo;
    }

    /**
     * Devuelve el destino del vuelo.
     *
     * @return el destino del vuelo
     */
    public Destino getDestino() {
        return vuelo.getDestino();
    }

    private void avisar() {
        for (int i = 0; i < oyentes.longitud(); i++) {
            oyentes.obtener(i).run();
        }
    }
}
