package estructuras.modelo;

import estructuras.datos.Arreglo;

/**
 * La ruta de un vuelo: del origen (Bogotá) al destino, con sus escalas. Cada
 * tramo va de una parada a la siguiente; en cada escala el avión aterriza,
 * vuelve a llenar el tanque con lo que se cargó en Bogotá y sigue. Por eso
 * al avión le tiene que alcanzar para el tramo más largo, no para toda la ruta.
 *
 * Una ruta directa tiene un solo tramo, con la distancia del catálogo.
 */
public final class Ruta {

    /** Lo que dura cada escala en tierra (aterrizar, cargar combustible y volver a despegar), en horas. */
    public static final double HORAS_DE_ESCALA = 1.0;

    private final Destino[] paradas;
    private final int[] km;

    /**
     * Crea una ruta con sus paradas y la distancia de cada tramo.
     *
     * @param paradas del origen al destino (al menos dos, sin repetir)
     * @param km      la distancia de cada tramo, en km (uno menos que las paradas, todos positivos)
     * @throws IllegalArgumentException si faltan paradas, una se repite o un tramo no tiene distancia
     */
    public Ruta(Arreglo<Destino> paradas, int[] km) {
        if (paradas.longitud() < 2) {
            throw new IllegalArgumentException("Una ruta va de un lugar a otro: necesita al menos dos paradas");
        }
        if (km.length != paradas.longitud() - 1) {
            throw new IllegalArgumentException("Cada tramo necesita su distancia");
        }
        this.paradas = new Destino[paradas.longitud()];
        for (int i = 0; i < this.paradas.length; i++) {
            this.paradas[i] = paradas.obtener(i);
            for (int j = 0; j < i; j++) {
                if (this.paradas[j].equals(this.paradas[i])) {
                    throw new IllegalArgumentException("La ruta pasa dos veces por " + this.paradas[i].ciudad());
                }
            }
        }
        this.km = km.clone();
        for (int k : this.km) {
            if (k <= 0) {
                throw new IllegalArgumentException("Cada tramo tiene que tener más de 0 km");
            }
        }
    }

    /**
     * Crea la ruta directa de un origen a un destino, con la distancia del catálogo.
     *
     * @param origen  de dónde sale (Bogotá)
     * @param destino a dónde va
     * @return la ruta de un solo tramo
     */
    public static Ruta directa(Destino origen, Destino destino) {
        Arreglo<Destino> paradas = new Arreglo<>();
        paradas.agregar(origen);
        paradas.agregar(destino);
        return new Ruta(paradas, new int[] {destino.distanciaKm()});
    }

    /**
     * Devuelve de dónde sale la ruta.
     *
     * @return la primera parada
     */
    public Destino origen() {
        return paradas[0];
    }

    /**
     * Devuelve a dónde llega la ruta.
     *
     * @return la última parada
     */
    public Destino destino() {
        return paradas[paradas.length - 1];
    }

    /**
     * Devuelve una parada.
     *
     * @param i de 0 (el origen) a cantidadParadas() - 1 (el destino)
     * @return la parada
     */
    public Destino parada(int i) {
        return paradas[i];
    }

    /**
     * Devuelve cuántas paradas tiene, contando el origen y el destino.
     *
     * @return las paradas
     */
    public int cantidadParadas() {
        return paradas.length;
    }

    /**
     * Devuelve cuántos tramos tiene (uno menos que las paradas).
     *
     * @return los tramos
     */
    public int tramos() {
        return km.length;
    }

    /**
     * Devuelve cuántas escalas hace: las paradas que no son ni el origen ni el destino.
     *
     * @return las escalas (0 si es directa)
     */
    public int escalas() {
        return km.length - 1;
    }

    /**
     * Indica si la ruta es directa (sin escalas).
     *
     * @return true si tiene un solo tramo
     */
    public boolean esDirecta() {
        return km.length == 1;
    }

    /**
     * Indica si la ruta pasa por un lugar (como origen, escala o destino).
     *
     * @param d el lugar
     * @return true si es una de sus paradas
     */
    public boolean pasaPor(Destino d) {
        for (Destino p : paradas) {
            if (p.equals(d)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si la ruta usa el tramo entre dos lugares (en cualquier sentido).
     *
     * @param a un lugar
     * @param b otro
     * @return true si van seguidos en la ruta
     */
    public boolean usaTramo(Destino a, Destino b) {
        for (int i = 0; i < km.length; i++) {
            if (paradas[i].equals(a) && paradas[i + 1].equals(b) || paradas[i].equals(b) && paradas[i + 1].equals(a)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve la distancia de un tramo.
     *
     * @param i el tramo, de 0 a tramos() - 1 (va de parada(i) a parada(i + 1))
     * @return los km del tramo
     */
    public int kmTramo(int i) {
        return km[i];
    }

    /**
     * Devuelve las horas de vuelo de un tramo, a la velocidad de crucero.
     *
     * @param i el tramo
     * @return las horas del tramo
     */
    public double horasTramo(int i) {
        return km[i] / (double) Destino.VELOCIDAD_KMH;
    }

    /**
     * Devuelve la distancia que se vuela en toda la ruta.
     *
     * @return la suma de los tramos, en km
     */
    public int kmTotal() {
        int total = 0;
        for (int k : km) {
            total += k;
        }
        return total;
    }

    /**
     * Devuelve las horas en el aire (sin las escalas).
     *
     * @return la suma de las horas de los tramos
     */
    public double horasDeVuelo() {
        return kmTotal() / (double) Destino.VELOCIDAD_KMH;
    }

    /**
     * Devuelve lo que dura el viaje de puerta a puerta: las horas de vuelo
     * más una hora en tierra por escala (es el peso que minimiza Dijkstra).
     *
     * @return las horas de vuelo más las de las escalas
     */
    public double horasTotales() {
        return horasDeVuelo() + escalas() * HORAS_DE_ESCALA;
    }

    /**
     * Devuelve el tramo más largo: el que decide si al avión le alcanza el tanque.
     *
     * @return su número, de 0 a tramos() - 1
     */
    public int tramoMasLargo() {
        int mayor = 0;
        for (int i = 1; i < km.length; i++) {
            if (km[i] > km[mayor]) {
                mayor = i;
            }
        }
        return mayor;
    }

    /**
     * Devuelve los km del tramo más largo.
     *
     * @return los km del tramo más largo
     */
    public int kmTramoMasLargo() {
        return km[tramoMasLargo()];
    }

    /**
     * Devuelve los códigos de las paradas, por ejemplo "BOG → MIA → MAD".
     *
     * @return los códigos separados por flechas
     */
    public String codigos() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paradas.length; i++) {
            sb.append(i == 0 ? "" : " → ").append(paradas[i].codigo().isEmpty() ? paradas[i].ciudad() : paradas[i].codigo());
        }
        return sb.toString();
    }

    /**
     * Devuelve las ciudades de las paradas, por ejemplo "Bogotá → Miami → Madrid".
     *
     * @return las ciudades separadas por flechas
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paradas.length; i++) {
            sb.append(i == 0 ? "" : " → ").append(paradas[i].ciudad());
        }
        return sb.toString();
    }
}
