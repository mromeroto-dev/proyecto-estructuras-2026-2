package estructuras.simulacion;

import estructuras.datos.Arreglo;
import java.util.Random;

/**
 * Lo que dice el copiloto durante el vuelo. Las líneas salen del archivo
 * recursos/textos/copiloto.txt, para poder cambiarlas sin tocar el código:
 *
 * <pre>
 * # Los renglones que empiezan con # son comentarios
 * [saludo]
 * Buenos días, capitán. Rumbo a {destino}.
 * [al azar]
 * Todo en orden por aquí.
 * </pre>
 *
 * Cada sección es un momento (ver Momento) y cada renglón, una línea
 * posible: se elige una al azar, sin repetir la última. En las líneas se
 * pueden usar comodines entre llaves ({destino}, {parada}, {obstaculo},
 * {lado}, {maniobra}, {litros}, {intervenciones}, {cobro}, {cobrado},
 * {sinalerta}; en el aterrizaje de emergencia, {km}, y en las escalas,
 * {escala}), que se cambian por su valor.
 *
 * Si el archivo no existe, o a una sección le faltan líneas, se usan las de
 * respaldo de esa sección.
 */
public final class DialogosCopiloto {

    /** Dónde está el archivo de las líneas, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/copiloto.txt";

    /** Los momentos en que habla el copiloto: cada uno es una sección del archivo. */
    public enum Momento {
        /** Al despegar. Comodín: {destino}. */
        SALUDO("saludo", "Buenos días, capitán. Rumbo a {destino}: yo vigilo el radar.",
                "Despegue limpio. Próxima parada: {parada}."),
        /** Cada tanto, cuando no pasa nada. Comodín: {destino}. */
        AL_AZAR("al azar", "Todo en orden por aquí.", "¿Ya probó el café de a bordo? Yo tampoco lo recomiendo.",
                "Buen día para volar.", "Los pasajeros van tranquilos."),
        /** Cuando un obstáculo ya se ve. Comodines: {obstaculo}, {lado}, {maniobra}. */
        AVISO("aviso", "¡Atención! {obstaculo} {lado}.", "Ojo: {obstaculo} {lado}.", "Radar: {obstaculo} {lado}."),
        /** Cuando el capitán lo esquiva a tiempo. */
        ESQUIVADO("esquivado", "¡Bien esquivado!", "Limpio, capitán.", "Ni se movió el café."),
        /** Cuando el capitán no reacciona y el copiloto esquiva. Comodines: {obstaculo}, {cobro}, {cobrado}. */
        TARDE("interviene tarde", "¡Mío! Tomo el control... Listo. Eso son {cobro}, capitán.",
                "Se nos venía encima: maniobré yo. Le cobro {cobro}."),
        /** Cuando el capitán gira hacia donde no era y el copiloto corrige. Comodines: {maniobra}, {cobro}. */
        EQUIVOCADA("interviene equivocada", "¡Por ahí no! Había que {maniobra}. Corrijo yo: {cobro}.",
                "Hacia el otro lado, capitán. Ya corregí, y eso se cobra: {cobro}."),
        /** Cuando el capitán maniobra sin alerta y gasta combustible. Comodines: {litros}, {sinalerta}. */
        SIN_ALERTA("sin alerta", "¿Y eso? No había nada. Esa maniobra gastó {litros} L.",
                "Capitán, maniobrar sin motivo gasta combustible: {litros} L."),
        /** Cuando el radar se llena y no cabe otro obstáculo. */
        RADAR_LLENO("radar lleno", "El radar está lleno: no cabe uno más hasta que pasemos alguno.",
                "Radar copado, capitán."),
        /** Cuando las maniobras sin alerta ya se están comiendo la reserva. */
        RESERVA("reserva", "Capitán, con estas maniobras vamos a llegar tocando la reserva.",
                "Ojo con el combustible: ya vamos por la reserva."),
        /** Cuando el combustible ya no alcanza para llegar. */
        SIN_COMBUSTIBLE("sin combustible", "Capitán... con lo que queda no llegamos. Voy buscando dónde aterrizar.",
                "No alcanza el combustible: nos toca un aterrizaje de emergencia."),
        /**
         * En cada escala, después de aterrizar y volver a llenar el tanque.
         * Comodines: {escala} (donde aterrizó), {litros} (lo que se cargó), {parada} y {destino}.
         */
        ESCALA("escala", "Escala en {escala}: tanque lleno otra vez ({litros} L). Seguimos a {parada}.",
                "Aterrizamos en {escala}, cargamos {litros} L y despegamos. Próxima parada: {parada}."),
        /**
         * Cuando se vacía el tanque y el copiloto aterriza en otro aeropuerto.
         * Comodines: {km} y {destino} (aquí, la parada a la que iba: la escala o el destino).
         */
        EMERGENCIA("aterrizaje de emergencia", "¡Tanque vacío! Tomo el control: aterrizaje de emergencia a {km} km de {destino}.",
                "Nos quedamos sin combustible. Bajamos en el aeropuerto más cercano, a {km} km de {destino}."),
        /** Cuando el capitán le deja el vuelo al copiloto. */
        PILOTO_AUTOMATICO("lo deja volar", "Entendido, yo lo llevo. Eso sí: cada maniobra mía se cobra.",
                "Mío el avión. Descanse, capitán."),
        /** Al llegar sin que el copiloto interviniera. Comodín: {destino}. */
        LLEGADA_BIEN("llegada bien", "Aterrizamos en {destino} sin que yo tocara nada. Vuelo perfecto.",
                "{destino} a la vista y ni una intervención. Impecable."),
        /** Al llegar con intervenciones. Comodines: {destino}, {intervenciones}, {cobrado}. */
        LLEGADA_REGULAR("llegada regular", "Llegamos a {destino}. Mis intervenciones suman {cobrado}.",
                "{destino}. Le paso la cuenta de mis maniobras, capitán: {cobrado}."),
        /** Al llegar, si hubo maniobras sin alerta (va después de la línea de llegada). Comodines: {sinalerta}, {litros}. */
        SIN_ALERTA_AL_LLEGAR("sin alerta al llegar", "Y las maniobras sin motivo gastaron {litros} L.",
                "Ojo con las maniobras sin motivo: se fueron {litros} L en eso."),
        /** Cuando se activa su habilidad (ver Habilidad). Comodines: {habilidad}, {segundos}. */
        HABILIDAD("habilidad", "Capitán, déjeme ayudarle: {habilidad}, por {segundos} segundos.",
                "¡{habilidad}! Aproveche estos {segundos} segundos."),
        /**
         * Cuando interviene sin cobrar, por su habilidad: en el período de prueba,
         * o en la recuperación (el obstáculo vuelve al final del radar).
         */
        SIN_COBRO("interviene sin cobro", "Esquivé yo, pero esta no se la cobro.",
                "Tomé el control un segundo. Tranquilo: esta va por mi cuenta."),
        /** Lo que dice en la pantalla de su contratación, al empezar el ciclo: todos los renglones, en orden. Comodín: {nombre}. */
        PRESENTACION("presentacion", "Mucho gusto, capitán. Soy {nombre} y desde hoy vuelo con usted.");

        private final String seccion;
        private final String[] respaldo;

        Momento(String seccion, String... respaldo) {
            this.seccion = seccion;
            this.respaldo = respaldo;
        }

        /**
         * Devuelve el nombre de la sección en el archivo, sin los corchetes.
         *
         * @return por ejemplo "al azar"
         */
        public String seccion() {
            return seccion;
        }
    }

    private final Arreglo<Arreglo<String>> lineas = new Arreglo<>(); // por momento.ordinal()
    private final int[] ultima;      // la última que se dijo de cada momento, para no repetirla
    private boolean leidoDeArchivo;

    /** Lee las líneas del archivo de siempre (ARCHIVO). */
    public DialogosCopiloto() {
        this(ARCHIVO);
    }

    /**
     * Lee las líneas de un archivo. Si no existe o no se puede leer, quedan las de respaldo.
     *
     * @param ruta la ruta del archivo
     */
    public DialogosCopiloto(String ruta) {
        this(ruta, null);
    }

    /**
     * Lee las líneas de un copiloto (ver Copilotos). Lo que no esté en su
     * archivo lo dice con las líneas generales.
     *
     * @param ruta      la ruta de su archivo
     * @param generales las líneas para lo que le falte, o null para usar las de respaldo
     */
    public DialogosCopiloto(String ruta, DialogosCopiloto generales) {
        Momento[] momentos = Momento.values();
        ultima = new int[momentos.length];
        for (int m = 0; m < momentos.length; m++) {
            lineas.agregar(new Arreglo<>());
            ultima[m] = -1;
        }
        leidoDeArchivo = ArchivoDeTextos.leer(ruta, this::seccion);
        for (Momento m : momentos) {
            Arreglo<String> suyas = lineas.obtener(m.ordinal());
            if (suyas.esVacio() && generales != null) {
                lineas.asignar(m.ordinal(), generales.lineas.obtener(m.ordinal()));
            } else if (suyas.esVacio()) {
                for (String linea : m.respaldo) {
                    suyas.agregar(linea);
                }
            }
        }
    }

    /** Las líneas de la sección con ese nombre (sin importar mayúsculas), o null si no es de ningún momento. */
    private Arreglo<String> seccion(String nombre) {
        for (Momento m : Momento.values()) {
            if (m.seccion.equalsIgnoreCase(nombre)) {
                return lineas.obtener(m.ordinal());
            }
        }
        return null; // una sección que no conocemos: sus renglones se saltan
    }

    /**
     * Elige al azar una línea de un momento (distinta de la última que se
     * dijo, si hay más de una) y le cambia los comodines.
     *
     * @param momento    cuándo habla
     * @param azar       de dónde sale la elección
     * @param reemplazos los comodines y sus valores, de a pares: "destino", "Lima", "litros", "380"...
     * @return la línea, lista para mostrar
     */
    public String decir(Momento momento, Random azar, String... reemplazos) {
        Arreglo<String> suyas = lineas.obtener(momento.ordinal());
        int i = azar.nextInt(suyas.longitud());
        if (suyas.longitud() > 1 && i == ultima[momento.ordinal()]) {
            i = (i + 1) % suyas.longitud();
        }
        ultima[momento.ordinal()] = i;
        String linea = suyas.obtener(i);
        for (int k = 0; k + 1 < reemplazos.length; k += 2) {
            linea = linea.replace("{" + reemplazos[k] + "}", reemplazos[k + 1]);
        }
        return linea;
    }

    /**
     * Devuelve cuántas líneas hay para un momento.
     *
     * @param momento el momento
     * @return cuántas líneas tiene (al menos una)
     */
    public int cuantas(Momento momento) {
        return lineas.obtener(momento.ordinal()).longitud();
    }

    /**
     * Devuelve todas las líneas de un momento, en el orden del archivo (por
     * ejemplo, las de la presentación, que se dicen una tras otra).
     *
     * @param momento   cuándo se dicen
     * @param reemplazos los comodines y sus valores, de a pares
     * @return las líneas, con los comodines ya cambiados
     */
    public Arreglo<String> todas(Momento momento, String... reemplazos) {
        Arreglo<String> suyas = lineas.obtener(momento.ordinal());
        Arreglo<String> dichas = new Arreglo<>();
        for (int i = 0; i < suyas.longitud(); i++) {
            String linea = suyas.obtener(i);
            for (int k = 0; k + 1 < reemplazos.length; k += 2) {
                linea = linea.replace("{" + reemplazos[k] + "}", reemplazos[k + 1]);
            }
            dichas.agregar(linea);
        }
        return dichas;
    }

    /**
     * Indica si las líneas se leyeron del archivo (si no, todas son las de respaldo).
     *
     * @return true si el archivo existía y se pudo leer
     */
    public boolean isLeidoDeArchivo() {
        return leidoDeArchivo;
    }
}
