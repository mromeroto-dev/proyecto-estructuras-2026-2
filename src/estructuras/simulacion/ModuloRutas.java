package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Grafo;
import estructuras.datos.Grafo.Arista;
import estructuras.datos.Grafo.Caminos;
import estructuras.modelo.Destino;
import estructuras.modelo.Pais;
import estructuras.modelo.Ruta;
import java.util.Random;

/**
 * Módulo de rutas. Estructura principal: grafo ponderado (ver Grafo).
 *
 * Los vértices son los aeropuertos: Bogotá, de donde salen todos los vuelos,
 * y los del catálogo de destinos. Las aristas son las rutas directas de la
 * aerolínea (salen de recursos/textos/rutas.txt; las de siempre, si falta), y
 * cada una pesa las horas que se tarda en volarla: su distancia a la
 * velocidad de crucero. Las de Bogotá usan la distancia del catálogo; las
 * demás, la del círculo máximo entre los dos aeropuertos (ver Destino.kmHasta).
 *
 * La ruta de un vuelo es el camino más corto en horas de Bogotá al destino
 * (Dijkstra), contando una hora en tierra por cada escala. Una ruta se puede
 * cerrar (una tormenta, una huelga...): Dijkstra ya no pasa por ella y busca
 * otro camino, con más escalas o más largo. En el modo historia, cada jornada
 * amanece con algunas rutas cerradas; en el modo libre se cierran y se abren a mano.
 *
 * Nunca se deja al destino del vuelo sin camino: no se cierra una ruta ni se
 * borra un aeropuerto si con eso ya no se puede llegar a él. Los cierres de
 * la historia, además, dejan a todos los aeropuertos con algún camino (se
 * revisa con un recorrido en anchura).
 *
 * El catálogo se puede cambiar en Destinos: un aeropuerto nuevo se une con
 * sus rutas del archivo o, si no tiene, con los tres más cercanos; uno que se
 * borra se lleva sus rutas.
 */
public class ModuloRutas {

    /** El archivo con las rutas directas y los motivos de cierre. */
    public static final String ARCHIVO = "recursos/textos/rutas.txt";
    /** De donde salen todos los vuelos: El Dorado, en Bogotá. */
    public static final Destino ORIGEN = new Destino("Bogotá", "BOG", "Colombia", 0, 4.70, -74.15);
    /** Con cuántos aeropuertos (los más cercanos) se une uno nuevo que no tiene rutas en el archivo. */
    public static final int VECINOS_DE_UNO_NUEVO = 3;
    /** La vuelta al mundo por el ecuador, en km. */
    public static final int VUELTA_AL_MUNDO_KM = 40_075;

    /** Las rutas de siempre, por si falta el archivo: pares de ciudades. */
    private static final String[][] RUTAS = {
        // Colombia
        {"Bogotá", "Medellín"}, {"Bogotá", "Cali"}, {"Bogotá", "Cartagena"}, {"Bogotá", "Santa Marta"},
        {"Bogotá", "San Andrés"}, {"Medellín", "Cartagena"}, {"Medellín", "San Andrés"}, {"Medellín", "Cali"},
        {"Medellín", "Santa Marta"},
        // Centro y Suramérica
        {"Bogotá", "Panamá"}, {"Medellín", "Panamá"}, {"Cartagena", "Panamá"}, {"Bogotá", "Quito"},
        {"Bogotá", "Guayaquil"}, {"Quito", "Guayaquil"}, {"Bogotá", "Lima"}, {"Quito", "Lima"}, {"Lima", "Cusco"},
        {"Lima", "Santiago"}, {"Lima", "Buenos Aires"}, {"Lima", "São Paulo"}, {"Bogotá", "São Paulo"},
        {"Bogotá", "Buenos Aires"}, {"Bogotá", "Santiago"}, {"Santiago", "Buenos Aires"}, {"Buenos Aires", "São Paulo"},
        {"São Paulo", "Río de Janeiro"}, {"Buenos Aires", "Río de Janeiro"},
        // Norteamérica
        {"Bogotá", "Cancún"}, {"Bogotá", "Ciudad de México"}, {"Panamá", "Cancún"}, {"Panamá", "Ciudad de México"},
        {"Ciudad de México", "Cancún"}, {"Ciudad de México", "Guadalajara"}, {"Guadalajara", "Los Ángeles"},
        {"Ciudad de México", "Los Ángeles"}, {"Bogotá", "Los Ángeles"}, {"Bogotá", "Miami"}, {"Panamá", "Miami"},
        {"Medellín", "Miami"}, {"Miami", "Orlando"}, {"Bogotá", "Orlando"}, {"Miami", "Cancún"}, {"Bogotá", "Nueva York"},
        {"Miami", "Nueva York"}, {"Nueva York", "Los Ángeles"}, {"Nueva York", "Toronto"}, {"Nueva York", "Montreal"},
        {"Toronto", "Montreal"}, {"Bogotá", "Toronto"},
        // Sobre el Atlántico
        {"Bogotá", "Madrid"}, {"Bogotá", "Barcelona"}, {"Bogotá", "París"}, {"Miami", "Madrid"}, {"Nueva York", "París"},
        {"Nueva York", "Lisboa"}, {"Montreal", "París"}, {"São Paulo", "Lisboa"}, {"Río de Janeiro", "Lisboa"},
        {"São Paulo", "Madrid"}, {"Ciudad de México", "Madrid"}, {"Lima", "Madrid"},
        // Europa
        {"Madrid", "Barcelona"}, {"Madrid", "Lisboa"}, {"Madrid", "París"}, {"Barcelona", "París"}
    };

    /** Por qué se cierra una ruta, por si falta el archivo. */
    private static final String[] MOTIVOS = {
        "por una tormenta", "por una huelga de controladores aéreos", "por ceniza volcánica",
        "porque cerraron el espacio aéreo", "por un huracán", "por niebla", "por una visita presidencial"
    };

    /**
     * Una ruta cerrada: sus dos puntas y por qué se cerró.
     *
     * @param a      un aeropuerto
     * @param b      el otro
     * @param motivo por qué, por ejemplo "por una tormenta" ("" si se cerró a mano)
     */
    public record Cierre(Destino a, Destino b, String motivo) {

        /**
         * Devuelve las dos ciudades y el motivo, por ejemplo "Bogotá – Madrid, por una tormenta".
         *
         * @return la ruta cerrada y por qué
         */
        @Override
        public String toString() {
            return a.ciudad() + " – " + b.ciudad() + (motivo.isEmpty() ? "" : ", " + motivo);
        }
    }

    private final ModuloDestinos destinos;
    private final Grafo<Destino> grafo = new Grafo<>();
    private final Arreglo<String[]> rutas = new Arreglo<>();     // las del archivo (o las de siempre), por ciudad
    private final Arreglo<String> motivos = new Arreglo<>();
    private final boolean leidoDelArchivo;
    private Arreglo<Cierre> cierres = new Arreglo<>();
    private Caminos<Destino> caminos;   // lo que dejó Dijkstra la última vez; null si el grafo cambió
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    /**
     * Crea el grafo de rutas con los aeropuertos del catálogo y las rutas de recursos/textos/rutas.txt.
     *
     * @param destinos el catálogo de destinos (el grafo lo sigue cuando cambia)
     */
    public ModuloRutas(ModuloDestinos destinos) {
        this(destinos, ARCHIVO);
    }

    /**
     * Crea el grafo de rutas con las rutas de un archivo (si no existe o no
     * trae rutas, con las de siempre).
     *
     * @param destinos el catálogo de destinos
     * @param archivo  de dónde se leen las rutas, o null para usar las de siempre
     */
    public ModuloRutas(ModuloDestinos destinos, String archivo) {
        this.destinos = destinos;
        Arreglo<String> renglones = new Arreglo<>();
        Arreglo<String> delArchivo = new Arreglo<>();
        boolean leido = archivo != null && ArchivoDeTextos.leer(archivo, seccion -> {
            if (seccion.equalsIgnoreCase("rutas")) {
                return renglones;
            }
            return seccion.equalsIgnoreCase("motivos de cierre") ? delArchivo : null;
        });
        for (int k = 0; k < renglones.longitud(); k++) {
            String[] partes = renglones.obtener(k).split(" - | – |—|–", 2);
            if (partes.length == 2 && !partes[0].isBlank() && !partes[1].isBlank()) {
                rutas.agregar(new String[] {partes[0].trim(), partes[1].trim()});
            }
        }
        leidoDelArchivo = leido && rutas.longitud() > 0;
        if (!leidoDelArchivo) {
            for (String[] r : RUTAS) {
                rutas.agregar(r);
            }
        }
        for (int k = 0; k < delArchivo.longitud(); k++) {
            motivos.agregar(delArchivo.obtener(k));
        }
        if (motivos.esVacio()) {
            for (String m : MOTIVOS) {
                motivos.agregar(m);
            }
        }
        grafo.agregarVertice(ORIGEN);
        sincronizar();
        destinos.alCambiar(this::sincronizar);
    }

    /**
     * Registra una acción que se ejecuta cada vez que se cierra o se abre una ruta, o cambia el destino.
     *
     * @param oyente lo que se ejecuta
     */
    public void alCambiar(Runnable oyente) {
        oyentes.agregar(oyente);
    }

    // --- El grafo sigue al catálogo ---

    /**
     * Deja en el grafo los mismos aeropuertos que en el catálogo: quita los que
     * se borraron (con sus rutas y sus cierres) y une los nuevos.
     */
    private void sincronizar() {
        boolean cambio = false;
        // Los que ya no están en el catálogo
        Arreglo<Destino> enGrafo = grafo.vertices();
        for (int k = 0; k < enGrafo.longitud(); k++) {
            Destino v = enGrafo.obtener(k);
            if (!v.equals(ORIGEN) && !v.equals(destinos.buscar(v.ciudad()))) {
                grafo.borrarVertice(v);
                quitarCierresDe(v);
                cambio = true;
            }
        }
        // Los nuevos
        Arreglo<Destino> nuevos = new Arreglo<>();
        Arreglo<Pais> paises = destinos.paises();
        for (int i = 0; i < paises.longitud(); i++) {
            Arreglo<Destino> suyos = destinos.aeropuertosDe(paises.obtener(i));
            for (int j = 0; j < suyos.longitud(); j++) {
                if (!grafo.contiene(suyos.obtener(j))) {
                    grafo.agregarVertice(suyos.obtener(j));
                    nuevos.agregar(suyos.obtener(j));
                }
            }
        }
        if (!nuevos.esVacio()) {
            unir(nuevos);
            cambio = true;
        }
        if (cambio) {
            caminos = null;
        }
    }

    /** Une a los nuevos con sus rutas del archivo; el que no tenga ninguna, con los más cercanos. */
    private void unir(Arreglo<Destino> nuevos) {
        for (int k = 0; k < rutas.longitud(); k++) {
            Destino a = vertice(rutas.obtener(k)[0]);
            Destino b = vertice(rutas.obtener(k)[1]);
            if (a != null && b != null && !a.equals(b) && (esta(nuevos, a) || esta(nuevos, b)) && grafo.arista(a, b) == null) {
                grafo.agregarArista(a, b, horas(a, b));
            }
        }
        for (int k = 0; k < nuevos.longitud(); k++) {
            Destino nuevo = nuevos.obtener(k);
            if (grafo.grado(nuevo) == 0) {
                unirConLosMasCercanos(nuevo);
            }
        }
    }

    /** Une un aeropuerto con los VECINOS_DE_UNO_NUEVO más cercanos (por selección: son pocos). */
    private void unirConLosMasCercanos(Destino nuevo) {
        Arreglo<Destino> otros = grafo.vertices();
        for (int vez = 0; vez < VECINOS_DE_UNO_NUEVO; vez++) {
            Destino mejor = null;
            for (int k = 0; k < otros.longitud(); k++) {
                Destino o = otros.obtener(k);
                if (!o.equals(nuevo) && grafo.arista(nuevo, o) == null
                        && (mejor == null || kmEntre(nuevo, o) < kmEntre(nuevo, mejor))) {
                    mejor = o;
                }
            }
            if (mejor == null) {
                return;
            }
            grafo.agregarArista(nuevo, mejor, horas(nuevo, mejor));
        }
    }

    /** El vértice de una ciudad: Bogotá es el origen; las demás, las del catálogo que ya están en el grafo. */
    private Destino vertice(String ciudad) {
        if (Destino.normalizar(ciudad).equals(ORIGEN.clave())) {
            return ORIGEN;
        }
        Destino d = destinos.buscar(ciudad);
        return d != null && grafo.contiene(d) ? d : null;
    }

    private static boolean esta(Arreglo<Destino> lista, Destino d) {
        for (int k = 0; k < lista.longitud(); k++) {
            if (lista.obtener(k).equals(d)) {
                return true;
            }
        }
        return false;
    }

    // --- Distancias y horas ---

    /**
     * Devuelve los km de un tramo: si una punta es Bogotá, la distancia del
     * catálogo de la otra; si no, la del círculo máximo entre las dos.
     *
     * @param a un aeropuerto
     * @param b otro
     * @return la distancia, en km (al menos 1)
     */
    public static int kmEntre(Destino a, Destino b) {
        if (a.equals(ORIGEN)) {
            return Math.max(1, b.distanciaKm());
        }
        if (b.equals(ORIGEN)) {
            return Math.max(1, a.distanciaKm());
        }
        return Math.max(1, a.kmHasta(b));
    }

    /** Las horas de vuelo de un tramo: el peso de su arista. */
    private static double horas(Destino a, Destino b) {
        return kmEntre(a, b) / (double) Destino.VELOCIDAD_KMH;
    }

    // --- Elegir el destino ---

    /**
     * Elige el destino del vuelo, si hay cómo llegar.
     *
     * @param ciudad el nombre de la ciudad
     * @return la ruta más corta hasta allá
     * @throws IllegalArgumentException si la ciudad no está en el catálogo o es Bogotá
     * @throws IllegalStateException    si todas las rutas para llegar están cerradas
     */
    public Ruta elegirDestino(String ciudad) {
        if (Destino.normalizar(ciudad).equals(ORIGEN.clave())) {
            throw new IllegalArgumentException("Bogotá es de donde salen los vuelos: elige otro destino");
        }
        Destino d = destinos.buscar(ciudad);
        if (d == null) {
            throw new IllegalArgumentException("«" + ciudad + "» no está en el catálogo de destinos");
        }
        Ruta ruta = rutaA(d);
        if (ruta == null) {
            throw new IllegalStateException(sinCamino(d));
        }
        destinos.elegirDestino(d.ciudad());
        avisar();
        return ruta;
    }

    /**
     * Explica por qué no se puede llegar a un destino.
     *
     * @param d el destino
     * @return el motivo, para mostrarlo en pantalla
     */
    public String sinCamino(Destino d) {
        return "No hay cómo llegar a " + d.ciudad() + ": todas sus rutas están cerradas (por el otro lado del mundo serían "
                + String.format("%,d", VUELTA_AL_MUNDO_KM - d.distanciaKm()).replace(',', '.') + " km)";
    }

    /**
     * Devuelve la ruta del vuelo: el camino más corto en horas de Bogotá a su destino.
     *
     * @return la ruta, o null si su destino se quedó sin camino
     */
    public Ruta getRuta() {
        return rutaA(destinos.getDestino());
    }

    /**
     * Devuelve el camino más corto en horas de Bogotá a un aeropuerto, por las rutas abiertas.
     *
     * @param d el aeropuerto
     * @return la ruta, o null si no hay cómo llegar (o es Bogotá, o no está en el grafo)
     */
    public Ruta rutaA(Destino d) {
        return armarRuta(caminos().camino(d));
    }

    /** La ruta de un camino del grafo, con los km de cada tramo (null si no llega a ninguna parte). */
    private static Ruta armarRuta(Arreglo<Destino> camino) {
        if (camino.longitud() < 2) {
            return null;
        }
        int[] km = new int[camino.longitud() - 1];
        for (int i = 0; i < km.length; i++) {
            km[i] = kmEntre(camino.obtener(i), camino.obtener(i + 1));
        }
        return new Ruta(camino, km);
    }

    /**
     * Devuelve la ruta que habría a un aeropuerto si hoy no hubiera ninguna
     * cerrada: sirve para saber cuánto cuesta el desvío.
     *
     * @param d el aeropuerto
     * @return la ruta con todo abierto, o null si ni así hay cómo llegar
     */
    public Ruta rutaSinCierres(Destino d) {
        grafo.abrirTodas();
        Arreglo<Destino> camino = grafo.dijkstra(ORIGEN, Ruta.HORAS_DE_ESCALA).camino(d);
        for (int k = 0; k < cierres.longitud(); k++) {
            grafo.cerrar(cierres.obtener(k).a(), cierres.obtener(k).b());
        }
        return armarRuta(camino);
    }

    /**
     * Devuelve lo que dejó Dijkstra desde Bogotá: la distancia en horas a
     * cada aeropuerto (contando una hora por escala), su previo y el orden en
     * que fue quedando listo. Se vuelve a calcular solo si el grafo cambió.
     *
     * @return los caminos más cortos desde Bogotá
     */
    public Caminos<Destino> caminos() {
        if (caminos == null) {
            caminos = grafo.dijkstra(ORIGEN, Ruta.HORAS_DE_ESCALA);
        }
        return caminos;
    }

    // --- Cerrar y abrir rutas ---

    /**
     * Cierra la ruta directa entre dos ciudades.
     *
     * @param ciudadA una punta
     * @param ciudadB la otra
     * @param motivo  por qué ("" si se cierra a mano)
     * @return el cierre
     * @throws IllegalArgumentException si no hay ruta directa entre ellas, ya estaba cerrada, o el
     *                                  destino del vuelo quedaría sin camino
     */
    public Cierre cerrar(String ciudadA, String ciudadB, String motivo) {
        Arista<Destino> arista = aristaEntre(ciudadA, ciudadB);
        if (arista.isCerrada()) {
            throw new IllegalArgumentException("La ruta " + arista.getA().ciudad() + " – " + arista.getB().ciudad()
                    + " ya está cerrada");
        }
        grafo.cerrar(arista.getA(), arista.getB());
        if (!llegaATodos(destinos.getDestino())) {
            grafo.abrir(arista.getA(), arista.getB());
            throw new IllegalArgumentException("Si se cierra " + arista.getA().ciudad() + " – " + arista.getB().ciudad()
                    + ", no habría cómo llegar a " + destinos.getDestino().ciudad()
                    + ", el destino del vuelo: elige otro destino antes");
        }
        Cierre c = new Cierre(arista.getA(), arista.getB(), motivo == null ? "" : motivo.trim());
        cierres.agregar(c);
        caminos = null;
        avisar();
        return c;
    }

    /**
     * Vuelve a abrir la ruta directa entre dos ciudades.
     *
     * @param ciudadA una punta
     * @param ciudadB la otra
     * @throws IllegalArgumentException si no hay ruta directa entre ellas o no estaba cerrada
     */
    public void abrir(String ciudadA, String ciudadB) {
        Arista<Destino> arista = aristaEntre(ciudadA, ciudadB);
        if (!arista.isCerrada()) {
            throw new IllegalArgumentException("La ruta " + arista.getA().ciudad() + " – " + arista.getB().ciudad()
                    + " no está cerrada");
        }
        grafo.abrir(arista.getA(), arista.getB());
        Arreglo<Cierre> quedan = new Arreglo<>();
        for (int k = 0; k < cierres.longitud(); k++) {
            if (!arista.une(cierres.obtener(k).a(), cierres.obtener(k).b())) {
                quedan.agregar(cierres.obtener(k));
            }
        }
        cierres = quedan;
        caminos = null;
        avisar();
    }

    /** Vuelve a abrir todas las rutas. */
    public void abrirTodas() {
        grafo.abrirTodas();
        cierres = new Arreglo<>();
        caminos = null;
        avisar();
    }

    /**
     * Cierra rutas al azar, como amanece cada jornada de la historia: primero
     * abre todas y después prueba, en desorden, con las que usan los caminos
     * más cortos desde Bogotá (para que el cierre se note) y, si no alcanzan,
     * con las demás. Una ruta solo se cierra si con ella cerrada todavía se
     * llega a todos los aeropuertos.
     *
     * @param cuantas cuántas cerrar
     * @param azar    de dónde salen cuáles y por qué
     * @return cuántas se cerraron (menos que {@code cuantas} si no hay más que se puedan cerrar)
     */
    public int cerrarAlAzar(int cuantas, Random azar) {
        grafo.abrirTodas();
        cierres = new Arreglo<>();
        caminos = null;
        // Las de los caminos más cortos primero; dentro de cada grupo, en desorden
        Caminos<Destino> antes = caminos();
        Arreglo<Arista<Destino>> usadas = new Arreglo<>();
        Arreglo<Arista<Destino>> otras = new Arreglo<>();
        Arreglo<Arista<Destino>> todas = grafo.aristas();
        for (int k = 0; k < todas.longitud(); k++) {
            Arista<Destino> a = todas.obtener(k);
            boolean enUnCamino = a.getA().equals(antes.previo(a.getB())) || a.getB().equals(antes.previo(a.getA()));
            (enUnCamino ? usadas : otras).agregar(a);
        }
        barajar(usadas, azar);
        barajar(otras, azar);
        int cerradas = 0;
        for (int grupo = 0; grupo < 2 && cerradas < cuantas; grupo++) {
            Arreglo<Arista<Destino>> candidatas = grupo == 0 ? usadas : otras;
            for (int k = 0; k < candidatas.longitud() && cerradas < cuantas; k++) {
                Arista<Destino> a = candidatas.obtener(k);
                grafo.cerrar(a.getA(), a.getB());
                if (llegaATodos(null)) {
                    cierres.agregar(new Cierre(a.getA(), a.getB(), motivos.obtener(azar.nextInt(motivos.longitud()))));
                    cerradas++;
                } else {
                    grafo.abrir(a.getA(), a.getB());
                }
            }
        }
        caminos = null;
        avisar();
        return cerradas;
    }

    /**
     * Borra un aeropuerto del catálogo, salvo que sea el destino del vuelo o
     * que sin él ya no se pueda llegar al destino (por ejemplo, la única escala hacia allá).
     *
     * @param ciudad el nombre de la ciudad
     * @return el aeropuerto que se borró
     * @throws IllegalArgumentException si no está, es el destino o sin él el destino quedaría sin camino
     */
    public Destino borrarAeropuerto(String ciudad) {
        Destino d = destinos.buscar(ciudad);
        if (d != null && !d.equals(destinos.getDestino()) && grafo.contiene(d)) {
            // ¿Sin él se sigue llegando al destino? Se prueba cerrando sus rutas un momento
            Arreglo<Arista<Destino>> suyas = grafo.aristasDe(d);
            boolean[] estaba = new boolean[suyas.longitud()];
            for (int k = 0; k < suyas.longitud(); k++) {
                estaba[k] = suyas.obtener(k).isCerrada();
                grafo.cerrar(suyas.obtener(k).getA(), suyas.obtener(k).getB());
            }
            boolean sigue = llegaATodos(destinos.getDestino());
            for (int k = 0; k < suyas.longitud(); k++) {
                if (!estaba[k]) {
                    grafo.abrir(suyas.obtener(k).getA(), suyas.obtener(k).getB());
                }
            }
            if (!sigue) {
                throw new IllegalArgumentException("Sin " + d.ciudad() + " no habría cómo llegar a "
                        + destinos.getDestino().ciudad() + ", el destino del vuelo: elige otro destino antes");
            }
        }
        return destinos.borrar(ciudad);
    }

    // --- Consultas ---

    /**
     * Devuelve el grafo, para recorrerlo y dibujarlo (los cambios se hacen con cerrar, abrir y el catálogo).
     *
     * @return el grafo de rutas
     */
    public Grafo<Destino> getGrafo() {
        return grafo;
    }

    /**
     * Devuelve las rutas cerradas, con su motivo.
     *
     * @return los cierres, en el orden en que se hicieron
     */
    public Arreglo<Cierre> getCierres() {
        return cierres;
    }

    /**
     * Devuelve el cierre de la ruta entre dos aeropuertos.
     *
     * @param a un aeropuerto
     * @param b otro
     * @return el cierre, o null si esa ruta está abierta (o no existe)
     */
    public Cierre cierreDe(Destino a, Destino b) {
        for (int k = 0; k < cierres.longitud(); k++) {
            Cierre c = cierres.obtener(k);
            if (c.a().equals(a) && c.b().equals(b) || c.a().equals(b) && c.b().equals(a)) {
                return c;
            }
        }
        return null;
    }

    /**
     * Indica si las rutas salieron de recursos/textos/rutas.txt (y no son las de siempre).
     *
     * @return true si se leyeron del archivo
     */
    public boolean isLeidoDelArchivo() {
        return leidoDelArchivo;
    }

    /**
     * Devuelve el catálogo de destinos que sigue el grafo.
     *
     * @return el módulo de destinos
     */
    public ModuloDestinos getDestinos() {
        return destinos;
    }

    // --- Ayudantes ---

    /** La arista entre dos ciudades, o un error que dice por qué no hay. */
    private Arista<Destino> aristaEntre(String ciudadA, String ciudadB) {
        Destino a = vertice(ciudadA);
        Destino b = vertice(ciudadB);
        if (a == null || b == null) {
            throw new IllegalArgumentException("«" + (a == null ? ciudadA : ciudadB) + "» no está en el mapa de rutas");
        }
        Arista<Destino> arista = grafo.arista(a, b);
        if (arista == null) {
            throw new IllegalArgumentException("No hay ruta directa entre " + a.ciudad() + " y " + b.ciudad());
        }
        return arista;
    }

    /**
     * Recorre el grafo en anchura desde Bogotá y dice si se llega a un
     * aeropuerto (o, con null, a todos).
     */
    private boolean llegaATodos(Destino cual) {
        Arreglo<Destino> alcanzados = grafo.recorridoEnAnchura(ORIGEN);
        return cual == null ? alcanzados.longitud() == grafo.cantidadVertices() : esta(alcanzados, cual);
    }

    private void quitarCierresDe(Destino d) {
        Arreglo<Cierre> quedan = new Arreglo<>();
        for (int k = 0; k < cierres.longitud(); k++) {
            if (!cierres.obtener(k).a().equals(d) && !cierres.obtener(k).b().equals(d)) {
                quedan.agregar(cierres.obtener(k));
            }
        }
        cierres = quedan;
    }

    private static <T> void barajar(Arreglo<T> a, Random azar) {
        for (int i = a.longitud() - 1; i > 0; i--) {
            int j = azar.nextInt(i + 1);
            T aux = a.obtener(i);
            a.asignar(i, a.obtener(j));
            a.asignar(j, aux);
        }
    }

    private void avisar() {
        for (int k = 0; k < oyentes.longitud(); k++) {
            oyentes.obtener(k).run();
        }
    }
}
