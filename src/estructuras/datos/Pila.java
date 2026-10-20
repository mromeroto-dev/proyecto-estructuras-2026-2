package estructuras.datos;

/**
 * Pila (LIFO): el último elemento en entrar es el primero en salir.
 *
 * PENDIENTE DE IMPLEMENTAR (módulo de migración).
 * Idea: apoyarse en Lista (insertarAlInicio + eliminarPrimero) o en
 * Arreglo (agregar + borrar al final). Ambas opciones son O(1).
 */
public class Pila<T> {

    /** Pone d encima de la pila. */
    public void apilar(T d) {
        throw new UnsupportedOperationException("Pila.apilar");
    }

    /** Quita y devuelve el elemento de encima. Error si está vacía. */
    public T desapilar() {
        throw new UnsupportedOperationException("Pila.desapilar");
    }

    /** Devuelve el elemento de encima sin quitarlo. Error si está vacía. */
    public T cima() {
        throw new UnsupportedOperationException("Pila.cima");
    }

    /** Devuelve el elemento k contando desde la cima (k = 0 es la cima). Sirve para dibujar. */
    public T obtener(int k) {
        throw new UnsupportedOperationException("Pila.obtener");
    }

    public boolean esVacia() {
        throw new UnsupportedOperationException("Pila.esVacia");
    }

    public int longitud() {
        throw new UnsupportedOperationException("Pila.longitud");
    }
}
