package estructuras.datos;

/**
 * Cola con prioridad: sale primero el elemento de mayor prioridad.
 *
 * Contrato que debe cumplir la implementación:
 * - Un número de prioridad MENOR significa MAYOR prioridad (1 sale antes que 4).
 * - Con la misma prioridad se respeta el orden de llegada (como una cola normal).
 *
 * PENDIENTE DE IMPLEMENTAR (módulo de abordaje).
 */
public class ColaPrioridad<T> {

    private static class Nodo<T> {
        T dato;
        int prioridad;
        Nodo<T> siguiente;

        Nodo(T dato, int prioridad) {
            this.dato = dato;
            this.prioridad = prioridad;
        }
    }

    private Nodo<T> primero;
    private int tamaño;

    /** Agrega d con la prioridad dada. */
    public void encolar(T d, int prioridad) {
        Nodo<T> nuevo = new Nodo<>(d, prioridad);

        if (primero==null || prioridad < primero.prioridad) { // primero es vacio  o el nuevo tiene mayor prioridad
            nuevo.siguiente = primero;
            primero = nuevo;
        }else {
            Nodo<T> actual = primero;
            while (actual.siguiente != null && actual.siguiente.prioridad <= prioridad) { //avanza hasta el ultimo noto con prioridad <= al nuevo nodo
                actual = actual.siguiente;
            }
            nuevo.siguiente = actual.siguiente;
            actual.siguiente = nuevo;
        }
        tamaño++;
    }

    /** Quita y devuelve el de mayor prioridad. Error si está vacía. */
    public T desencolar() {
        if (esVacia()){throw new IllegalStateException("La cola está vacía");}
        T dato = primero.dato;
        primero = primero.siguiente;
        tamaño--;
        return dato;
    }

    /** Devuelve el de mayor prioridad sin quitarlo. Error si está vacía. */
    public T frente() {
        if (esVacia()){throw new IllegalStateException("La cola está vacía");}
        return primero.dato;
    }

    /** Devuelve el elemento k en el orden en que van a salir (k = 0 es el frente). Sirve para dibujar. */
    public T obtener(int k) {
        if (k < 0 || k >= tamaño) {
            throw new IndexOutOfBoundsException("Índice " + k + " fuera de limite");}

            Nodo<T> actual = primero;
            for (int i = 0; i<k; i++){
                actual = actual.siguiente;
            }
            return actual.dato;
    }

    public boolean esVacia() {
        return primero == null;
    }

    public int longitud() {
        return tamaño;
    }
}
