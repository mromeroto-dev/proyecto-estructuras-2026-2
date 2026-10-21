package estructuras.datos;

/**
 * Pila (LIFO): el último elemento en entrar es el primero en salir.
 *
 * Usa por dentro una Lista: se mete y se saca siempre por el inicio
 * (la cabeza de la lista es la cima de la pila), así ambas operaciones
 * son O(1). La Lista es privada para que nadie pueda insertar o borrar
 * en la mitad: desde afuera solo se ve la cima.
 */
public class Pila<T> {

    private final Lista<T> lista = new Lista<>();

    /** Pone d encima de la pila. */
    public void apilar(T d) {
        lista.insertarAlInicio(d);
    }

    /** Quita y devuelve el elemento de encima. Error si está vacía. */
    public T desapilar() {
        verificarNoVacia();
        return lista.eliminarPrimero();
    }

    /** Devuelve el elemento de encima sin quitarlo. Error si está vacía. */
    public T cima() {
        verificarNoVacia();
        return lista.obtener(0);
    }

    /** Devuelve el elemento k contando desde la cima (k = 0 es la cima). Sirve para dibujar. */
    public T obtener(int k) {
        return lista.obtener(k);
    }

    public boolean esVacia() {
        return lista.esVacia();
    }

    public int longitud() {
        return lista.longitud();
    }

    private void verificarNoVacia() {
        if (esVacia()) {
            throw new IllegalStateException("La pila está vacía");
        }
    }
}
