package estructuras.datos;

/**
 * Cola circular: una cola (el primero en entrar es el primero en salir) sobre
 * un arreglo de tamaño fijo, en el que el frente y el final van dando la
 * vuelta.
 *
 * En una cola sobre un arreglo común, sacar el primero obligaría a correr
 * todos los demás un puesto: O(n). Aquí no se corre nada: solo avanza el
 * índice del frente. Y cuando un índice llega al final del arreglo, vuelve al
 * principio (con el residuo de la división por la capacidad), así que los
 * puestos que se desocupan adelante se vuelven a usar. Encolar y desencolar
 * son O(1), y no se pide memoria nueva nunca.
 *
 * A cambio, la capacidad es fija: si está llena, no se puede encolar hasta
 * que salga alguien.
 *
 * @param <T> el tipo de los elementos que guarda
 */
public class ColaCircular<T> {

    private final T[] datos;
    private int frente;   // la casilla del primero
    private int n;        // cuántos hay

    /**
     * Crea una cola circular vacía.
     *
     * @param capacidad cuántos elementos caben, como máximo
     * @throws IllegalArgumentException si la capacidad no es positiva
     */
    @SuppressWarnings("unchecked")
    public ColaCircular(int capacidad) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad tiene que ser positiva");
        }
        datos = (T[]) new Object[capacidad];
        frente = 0;
        n = 0;
    }

    /**
     * Agrega d al final de la cola: en la casilla que sigue a la del último,
     * dando la vuelta si hace falta. O(1).
     *
     * @param d el elemento que se encola
     * @throws IllegalStateException si la cola está llena
     */
    public void encolar(T d) {
        if (esLlena()) {
            throw new IllegalStateException("La cola circular está llena");
        }
        datos[(frente + n) % datos.length] = d;
        n++;
    }

    /**
     * Quita y devuelve el primero de la cola: el frente avanza una casilla,
     * dando la vuelta si hace falta. O(1).
     *
     * @return el elemento que estaba al frente
     * @throws IllegalStateException si la cola está vacía
     */
    public T desencolar() {
        verificarNoVacia();
        T d = datos[frente];
        datos[frente] = null; // para que el recolector de basura lo pueda liberar
        frente = (frente + 1) % datos.length;
        n--;
        return d;
    }

    /**
     * Devuelve el primero sin quitarlo.
     *
     * @return el elemento del frente
     * @throws IllegalStateException si la cola está vacía
     */
    public T frente() {
        verificarNoVacia();
        return datos[frente];
    }

    /**
     * Devuelve el elemento k contando desde el frente, sin quitarlo. O(1).
     *
     * @param k la posición desde el frente (k = 0 es el frente)
     * @return el elemento en esa posición
     * @throws IndexOutOfBoundsException si la posición k no existe
     */
    public T obtener(int k) {
        if (k < 0 || k >= n) {
            throw new IndexOutOfBoundsException("Posición " + k + " fuera de la cola (tiene " + n + ")");
        }
        return datos[(frente + k) % datos.length];
    }

    /**
     * Devuelve true si la cola no tiene elementos.
     *
     * @return true si la cola no tiene elementos
     */
    public boolean esVacia() {
        return n == 0;
    }

    /**
     * Devuelve true si no cabe ni uno más.
     *
     * @return true si la cola tiene tantos elementos como su capacidad
     */
    public boolean esLlena() {
        return n == datos.length;
    }

    /**
     * Devuelve la cantidad de elementos de la cola.
     *
     * @return la cantidad de elementos de la cola
     */
    public int longitud() {
        return n;
    }

    /**
     * Devuelve cuántos elementos caben.
     *
     * @return la capacidad, que no cambia
     */
    public int capacidad() {
        return datos.length;
    }

    // --- Para dibujar el arreglo de adentro ---

    /**
     * Devuelve en qué casilla del arreglo está el frente.
     *
     * @return la casilla del primero, de 0 a capacidad − 1
     */
    public int casillaFrente() {
        return frente;
    }

    /**
     * Devuelve en qué casilla del arreglo entraría el próximo que se encole.
     *
     * @return la casilla que sigue a la del último, de 0 a capacidad − 1
     */
    public int casillaFinal() {
        return (frente + n) % datos.length;
    }

    /**
     * Devuelve lo que hay en una casilla del arreglo.
     *
     * @param casilla la casilla, de 0 a capacidad − 1
     * @return el elemento, o null si la casilla está libre
     * @throws IndexOutOfBoundsException si la casilla no existe
     */
    public T enCasilla(int casilla) {
        if (casilla < 0 || casilla >= datos.length) {
            throw new IndexOutOfBoundsException("Casilla " + casilla + " fuera del arreglo (tiene " + datos.length + ")");
        }
        return datos[casilla];
    }

    private void verificarNoVacia() {
        if (esVacia()) {
            throw new IllegalStateException("La cola circular está vacía");
        }
    }
}
