package estructuras.modelo;

import java.text.Normalizer;

/**
 * Un destino de la aerolínea, saliendo de Bogotá: un aeropuerto de una
 * ciudad. Se compara por el nombre de la ciudad sin tildes ni mayúsculas (así
 * "bogota" encuentra a "Bogotá"), que es la clave del índice de búsqueda.
 *
 * @param ciudad      el nombre de la ciudad, por ejemplo "Madrid"
 * @param codigo      el código IATA del aeropuerto, por ejemplo "MAD"
 * @param pais        el nombre del país
 * @param distanciaKm la distancia desde Bogotá, en kilómetros (aproximada; 0 solo para Bogotá, el origen)
 * @param latitud     la latitud del aeropuerto, en grados (positiva al norte), para el mapa
 * @param longitud    la longitud del aeropuerto, en grados (negativa al oeste), para el mapa
 */
public record Destino(String ciudad, String codigo, String pais, int distanciaKm, double latitud, double longitud)
        implements Lugar, Comparable<Destino> {

    /** Velocidad de crucero que se usa para calcular las horas de vuelo, en km/h. */
    public static final int VELOCIDAD_KMH = 850;
    /** El radio medio de la Tierra, en km. */
    public static final double RADIO_TIERRA_KM = 6371.0;

    /**
     * Valida los datos del destino.
     *
     * @throws IllegalArgumentException si falta la ciudad, la distancia es negativa o las coordenadas no existen
     */
    public Destino {
        if (ciudad == null || ciudad.isBlank()) {
            throw new IllegalArgumentException("El destino necesita el nombre de la ciudad");
        }
        if (distanciaKm < 0) {
            throw new IllegalArgumentException("La distancia no puede ser negativa");
        }
        if (!(Math.abs(latitud) <= 90) || !(Math.abs(longitud) <= 180)) {
            throw new IllegalArgumentException("Coordenadas inválidas: la latitud va de -90 a 90 y la longitud de -180 a 180");
        }
        ciudad = ciudad.trim();
        codigo = codigo == null ? "" : codigo.trim().toUpperCase();
        pais = pais == null ? "" : pais.trim();
    }

    /**
     * Crea un destino que solo sirve para buscar por el nombre de la ciudad en el índice.
     *
     * @param ciudad el nombre que se busca (con o sin tildes)
     * @return un destino con esa ciudad y lo demás vacío
     */
    public static Destino buscado(String ciudad) {
        return new Destino(ciudad, "", "", 1, 0, 0);
    }

    /**
     * Devuelve el nombre de la ciudad (es el nombre del lugar en el catálogo).
     *
     * @return el nombre de la ciudad
     */
    @Override
    public String nombre() {
        return ciudad;
    }

    /**
     * Devuelve la clave de orden: la ciudad en minúsculas y sin tildes.
     *
     * @return la clave, por ejemplo "bogota" para "Bogotá"
     */
    public String clave() {
        return normalizar(ciudad);
    }

    /**
     * Pasa un nombre a minúsculas y sin tildes, para comparar nombres sin que importen.
     *
     * @param texto el nombre, por ejemplo "São Paulo"
     * @return el nombre normalizado, por ejemplo "sao paulo"
     */
    public static String normalizar(String texto) {
        return Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    /**
     * Devuelve las horas de vuelo a la velocidad de crucero.
     *
     * @return las horas de vuelo, con decimales
     */
    public double horasDeVuelo() {
        return distanciaKm / (double) VELOCIDAD_KMH;
    }

    /**
     * Devuelve la distancia hasta otro aeropuerto por el camino más corto
     * sobre la Tierra (un arco de círculo máximo), con la fórmula del
     * haversine. En el mapa plano ese camino se ve curvo, porque la Tierra es
     * redonda.
     *
     * @param otro el otro aeropuerto
     * @return la distancia, en km redondeados
     */
    public int kmHasta(Destino otro) {
        double la1 = Math.toRadians(latitud);
        double la2 = Math.toRadians(otro.latitud);
        double dLa = la2 - la1;
        double dLo = Math.toRadians(otro.longitud - longitud);
        double h = Math.sin(dLa / 2) * Math.sin(dLa / 2) + Math.cos(la1) * Math.cos(la2) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
        return (int) Math.round(2 * RADIO_TIERRA_KM * Math.asin(Math.min(1, Math.sqrt(h))));
    }

    /**
     * Compara por la clave (la ciudad sin tildes ni mayúsculas).
     *
     * @param otro el otro destino
     * @return negativo, cero o positivo, como compareTo de String
     */
    @Override
    public int compareTo(Destino otro) {
        return clave().compareTo(otro.clave());
    }

    /**
     * Devuelve la ciudad y el código, por ejemplo "Madrid (MAD)".
     *
     * @return la ciudad y el código
     */
    @Override
    public String toString() {
        return codigo.isEmpty() ? ciudad : ciudad + " (" + codigo + ")";
    }
}
