package estructuras.simulacion;

import estructuras.datos.ArbolBinarioBusqueda;
import estructuras.datos.ArbolNario;
import estructuras.datos.Arreglo;
import estructuras.modelo.Destino;
import estructuras.modelo.Lugar;
import estructuras.modelo.Mundo;
import estructuras.modelo.Pais;
import estructuras.modelo.Vuelo;

/**
 * Módulo de destinos. Estructura principal: árbol n-ario.
 *
 * El catálogo es una jerarquía de tres niveles: la raíz es el mundo, sus
 * hijos son los países y los hijos de cada país son sus aeropuertos. Cada
 * país tiene los aeropuertos que necesite (por eso el árbol es n-ario: un
 * nodo puede tener cualquier cantidad de hijos).
 *
 * Además hay un índice por nombre de ciudad, que es un árbol binario de
 * búsqueda: buscar una ciudad por su nombre en el árbol n-ario obliga a
 * recorrerlo todo (O(n)), y en el índice baja por un solo camino (O(log n),
 * porque los destinos se insertan por medianas y queda equilibrado).
 *
 * El vuelo sale de Bogotá hacia el destino elegido.
 */
public class ModuloDestinos {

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
        new Destino("Cali", "CLO", "Colombia", 300, 3.54, -76.38),
        new Destino("Cancún", "CUN", "México", 2410, 21.04, -86.87),
        new Destino("Cartagena", "CTG", "Colombia", 660, 10.44, -75.51),
        new Destino("Ciudad de México", "MEX", "México", 3160, 19.44, -99.07),
        new Destino("Cusco", "CUZ", "Perú", 2000, -13.54, -71.94),
        new Destino("Guadalajara", "GDL", "México", 3640, 20.52, -103.31),
        new Destino("Guayaquil", "GYE", "Ecuador", 860, -2.16, -79.88),
        new Destino("Lima", "LIM", "Perú", 1880, -12.02, -77.11),
        new Destino("Lisboa", "LIS", "Portugal", 7640, 38.77, -9.13),
        new Destino("Los Ángeles", "LAX", "Estados Unidos", 5600, 33.94, -118.41),
        new Destino("Madrid", "MAD", "España", 8030, 40.47, -3.56),
        new Destino("Medellín", "MDE", "Colombia", 215, 6.17, -75.43),
        new Destino("Miami", "MIA", "Estados Unidos", 2430, 25.79, -80.29),
        new Destino("Montreal", "YUL", "Canadá", 4460, 45.47, -73.74),
        new Destino("Nueva York", "JFK", "Estados Unidos", 3990, 40.64, -73.78),
        new Destino("Orlando", "MCO", "Estados Unidos", 2620, 28.43, -81.31),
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

    private final Mundo mundo = new Mundo();
    private final ArbolNario<Lugar> catalogo = new ArbolNario<>(mundo);
    private final ArbolBinarioBusqueda<Destino> indice = new ArbolBinarioBusqueda<>();
    private final Vuelo vuelo;
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    /** Crea el catálogo con los países y aeropuertos de siempre, y el vuelo ED2026 de Bogotá a Madrid. */
    public ModuloDestinos() {
        for (Pais p : PAISES) {
            catalogo.agregar(mundo, p);
        }
        for (Destino d : DESTINOS) {
            catalogo.agregar(buscarPais(d.pais()), d);
        }
        indexarPorMedianas(0, DESTINOS.length - 1);
        vuelo = new Vuelo("ED2026", "Bogotá (BOG)", buscar(DESTINO_INICIAL));
    }

    /** Mete en el índice primero el destino del medio y luego, igual, cada mitad: así queda equilibrado. */
    private void indexarPorMedianas(int desde, int hasta) {
        if (desde > hasta) {
            return;
        }
        int medio = (desde + hasta) / 2;
        indice.insertar(DESTINOS[medio]);
        indexarPorMedianas(desde, medio - 1);
        indexarPorMedianas(medio + 1, hasta);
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
     * @return el mundo
     */
    public Mundo getMundo() {
        return mundo;
    }

    /**
     * Devuelve los países: los hijos del mundo.
     *
     * @return los países, en orden alfabético
     */
    public Arreglo<Pais> paises() {
        Arreglo<Lugar> hijos = catalogo.hijos(mundo);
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
     * Busca un país por su nombre, bajando un nivel desde el mundo.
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
     * Devuelve el camino del catálogo hasta un aeropuerto: el mundo, su país y él.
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
     * @throws IllegalArgumentException si su país no está o ya hay un destino con esa ciudad
     */
    public void agregar(Destino d) {
        Pais pais = buscarPais(d.pais());
        if (pais == null) {
            throw new IllegalArgumentException("«" + d.pais() + "» no está en el catálogo de países");
        }
        if (buscar(d.ciudad()) != null) {
            throw new IllegalArgumentException(d.ciudad() + " ya está en el catálogo");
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
     * @return el árbol n-ario: mundo, países y aeropuertos
     */
    public ArbolNario<Lugar> getCatalogo() {
        return catalogo;
    }

    /**
     * Devuelve el índice por nombre de ciudad, para consultarlo.
     *
     * @return el árbol binario de búsqueda de los destinos
     */
    public ArbolBinarioBusqueda<Destino> getIndice() {
        return indice;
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
