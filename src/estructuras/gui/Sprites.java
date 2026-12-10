package estructuras.gui;

import estructuras.datos.Arreglo;
import estructuras.simulacion.Copilotos;
import estructuras.simulacion.Encargo;
import estructuras.simulacion.Encargos;
import estructuras.simulacion.Flota;
import estructuras.simulacion.Logro;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloVuelo;
import estructuras.simulacion.ObstaculosDelVuelo;
import estructuras.simulacion.ReglasMigracion;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.Window;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * El pixel art de la interfaz: cualquier elemento del catálogo (ver
 * catalogo) se puede reemplazar por un PNG en recursos/sprites/, sin tocar el código.
 * Si el archivo no existe, se dibuja como siempre (cada sitio que dibuja
 * tiene su respaldo), así que la aplicación funciona con todo, con parte o
 * con nada del arte.
 *
 * Hay varias maneras de usar un sprite:
 *
 * - Imagen: se estira al rectángulo que le toca (un ave, un asiento, un
 *   ícono), sin suavizar, para que se vea nítido.
 * - Marco (en nueve trozos): la imagen se parte en 3 × 3; las esquinas no se
 *   estiran, los bordes se estiran a lo largo y el centro, en las dos
 *   direcciones. Así un mismo PNG pequeño sirve para un botón o una tarjeta de
 *   cualquier tamaño.
 * - Mosaico: la imagen se repite para cubrir un fondo.
 * - Fondo: si el dibujo es pequeño (hasta MAXIMO_MOSAICO píxeles por lado),
 *   se repite como un mosaico; si es más grande, es una escena que cubre todo
 *   el rectángulo, sea del tamaño que sea la ventana (ver fondo).
 * - Animación: una tira de cuadros del mismo tamaño, uno al lado del otro,
 *   que se pasan en bucle a CUADROS_POR_SEGUNDO y cubren el rectángulo (ver
 *   animacion).
 * - Paisaje: se ve sin deformarse, con el alto que le toca, y se repite a lo
 *   ancho, una copia sí y otra no al espejo (ver paisaje). Es el cielo y la
 *   tierra del vuelo.
 *
 * Los marcos y los mosaicos se ven a Tema.ESCALA_PIXEL (cada píxel del PNG
 * ocupa esa cantidad de píxeles en pantalla). Los fondos se miden por el
 * tamaño real del dibujo: si el PNG se exportó agrandado (cada píxel del
 * dibujo hecho un cuadrito de 2 × 2, de 6 × 6...), primero se reduce a su
 * tamaño real. Las imágenes se cargan una vez y quedan guardadas; recargar
 * las vuelve a leer (por ejemplo, después de agregar archivos con el
 * programa abierto).
 *
 * En Configuración se elige la apariencia (Tema.setPixelArt): en la clásica,
 * los sprites de la interfaz no se usan y todo se dibuja como siempre; el arte
 * de contenido (los personajes, el copiloto, los objetos y los obstáculos) sí se sigue usando.
 */
public final class Sprites {

    /** Cómo se usa un sprite. */
    public enum Tipo {
        /** Se estira al rectángulo. */
        IMAGEN("imagen"),
        /** Se parte en nueve trozos: las esquinas quedan fijas y el resto se estira. */
        MARCO("marco en 9 trozos"),
        /** Se repite para cubrir un fondo. */
        MOSAICO("mosaico"),
        /** Un fondo: pequeño, se repite; grande, es una escena que lo cubre todo (ver fondo). */
        FONDO("mosaico o escena"),
        /** Una tira de cuadros, uno al lado del otro, que se pasan en bucle y cubren el espacio (ver animacion). */
        ANIMACION("animación"),
        /** Sin deformarse, con el alto que le toca, y repetido a lo ancho, una copia sí y otra no al espejo (ver paisaje). */
        PAISAJE("paisaje a lo ancho");

        private final String nombre;

        Tipo(String nombre) {
            this.nombre = nombre;
        }

        /**
         * Devuelve cómo se usa, en palabras.
         *
         * @return por ejemplo "marco en 9 trozos"
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /**
     * Un elemento de la interfaz que se puede reemplazar por un sprite.
     *
     * @param nombre      el archivo dentro de recursos/sprites/, sin el .png (por ejemplo "obstaculos/aves")
     * @param tipo        cómo se usa
     * @param ancho       el ancho sugerido del PNG, en píxeles
     * @param alto        el alto sugerido del PNG, en píxeles
     * @param descripcion qué es y dónde se ve
     */
    public record Ranura(String nombre, Tipo tipo, int ancho, int alto, String descripcion) {

        /**
         * Devuelve la carpeta del sprite (la primera parte del nombre), que agrupa por sección.
         *
         * @return por ejemplo "vuelo"
         */
        public String grupo() {
            int barra = nombre.indexOf('/');
            return barra < 0 ? "" : nombre.substring(0, barra);
        }
    }

    /**
     * Un fondo de hasta este tamaño (en píxeles del dibujo, por lado) se
     * repite como un mosaico; uno más grande es una escena que cubre todo.
     */
    public static final int MAXIMO_MOSAICO = 128;

    /** A cuántos cuadros por segundo se pasan las animaciones. */
    public static final int CUADROS_POR_SEGUNDO = 10;

    /** Cuántas animaciones puede tener la portada de Asientos (animaciones/asientos_1, _2...). */
    public static final int PORTADAS_ANIMADAS = 4;

    private static final String CARPETA = "recursos/sprites/";
    /** Las carpetas de arte de contenido, que se usan también en la apariencia clásica (ver esContenido). */
    private static final String[] CONTENIDO = {"copiloto/", "objetos/", "obstaculos/", "personajes/", "especiales/", "aviones/",
        "logros/"};
    /** Lo que dice el catálogo de cada fondo, después de su descripción. */
    private static final String DE_FONDO = " Pequeño, se repite; grande (más de " + MAXIMO_MOSAICO
            + " px de lado), es una escena que lo llena todo a cualquier tamaño de ventana.";
    /** Lo que dice el catálogo de cada animación, después de su descripción. */
    private static final String DE_ANIMACION = " Los cuadros van uno al lado del otro, todos del mismo tamaño y con la"
            + " proporción sugerida (cuántos son sale del ancho de la tira), y se pasan en bucle a " + CUADROS_POR_SEGUNDO
            + " por segundo. Se agranda hasta cubrir todo el espacio y lo que sobra se recorta.";
    /** Lo que dice el catálogo de cada paisaje, después de su descripción. */
    private static final String DE_PAISAJE = " No se deforma: se agranda al alto que le toca y se repite a lo ancho, una"
            + " copia sí y otra no al espejo (así las uniones no se notan, aunque los bordes no empaten).";
    /** Hasta qué tamaño de cuadrito se busca, al ver si un fondo se exportó agrandado. */
    private static final int MAXIMO_AGRANDADO = 16;
    private static final Arreglo<Ranura> RANURAS = new Arreglo<>();
    /** Lo ya leído: la imagen, o FALTA si el archivo no existe. */
    private static final Map<String, BufferedImage> CARGADOS = new HashMap<>();
    /** Los fondos ya reducidos a su tamaño real (ver real). */
    private static final Map<String, BufferedImage> REALES = new HashMap<>();
    private static final BufferedImage FALTA = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    static {
        // La interfaz general
        ranura("ui/fondo", Tipo.FONDO, 32, 32, "El fondo de todas las pantallas." + DE_FONDO);
        ranura("ui/fondo_menu", Tipo.FONDO, 32, 32, "El fondo del menú de la izquierda." + DE_FONDO);
        ranura("ui/fondo_lienzo", Tipo.FONDO, 24, 24, "El fondo de las áreas de dibujo (en vez de la cuadrícula)."
                + DE_FONDO);
        ranura("ui/tarjeta", Tipo.MARCO, 12, 12, "El marco de las tarjetas: la columna de botones, el área de dibujo y las de Configuración.");
        ranura("ui/boton", Tipo.MARCO, 12, 12, "Los botones azules.");
        ranura("ui/boton_encima", Tipo.MARCO, 12, 12, "Un botón azul con el mouse encima.");
        ranura("ui/boton_presionado", Tipo.MARCO, 12, 12, "Un botón azul mientras se presiona.");
        ranura("ui/boton_historia", Tipo.MARCO, 12, 12, "Los botones naranjas del juego (el de seguir).");
        ranura("ui/boton_historia_encima", Tipo.MARCO, 12, 12, "Un botón naranja con el mouse encima.");
        ranura("ui/boton_historia_presionado", Tipo.MARCO, 12, 12, "Un botón naranja mientras se presiona.");
        ranura("ui/menu_elegido", Tipo.MARCO, 12, 12, "En el menú, la sección abierta.");
        ranura("ui/menu_encima", Tipo.MARCO, 12, 12, "En el menú, una sección con el mouse encima.");

        ranura("ui/deslizador_riel", Tipo.MARCO, 12, 6, "El riel de los deslizadores de Configuración.");
        ranura("ui/deslizador_lleno", Tipo.MARCO, 12, 6, "La parte llena del riel (hasta la perilla).");
        ranura("ui/deslizador_perilla", Tipo.IMAGEN, 9, 9, "La perilla de los deslizadores.");
        ranura("ui/selector", Tipo.MARCO, 12, 12, "El fondo del selector de ciclo.");
        ranura("ui/selector_elegido", Tipo.MARCO, 12, 12, "La opción elegida del selector.");
        ranura("ui/barra", Tipo.MARCO, 6, 6, "El riel de las barras de desplazamiento.");
        ranura("ui/barra_perilla", Tipo.MARCO, 6, 6, "La parte que se arrastra de las barras de desplazamiento.");
        for (String seccion : new String[] {"inicio", "indice", "destinos", "rutas", "pista", "asientos", "migracion",
            "abordaje", "vuelo", "historia", "configuracion", "menu_del_juego"}) {
            ranura("iconos/" + seccion, Tipo.IMAGEN, 12, 12, "El ícono de la sección en el menú de la consola (se ve a 24 × 24).");
        }

        // Lo que se repite en todos los dibujos
        String[][] cajas = {{"azul", "azules"}, {"verde", "verdes"}, {"naranja", "naranjas"}, {"rojo", "rojas"},
            {"oscuro", "oscuras"}, {"gris", "grises"}};
        for (String[] caja : cajas) {
            ranura("cajas/" + caja[0], Tipo.MARCO, 12, 12, "Las etiquetas y cajas " + caja[1]
                    + " de los dibujos (el texto va encima).");
        }
        ranura("comun/nodo", Tipo.IMAGEN, 16, 16, "Un nodo redondo (el valor va encima).");
        ranura("comun/persona", Tipo.IMAGEN, 16, 16, "La silueta blanca de los pasajeros sin retrato (va sobre el círculo de su color).");

        // El juego: los personajes (de busto o de cuerpo entero; el jugador no se ve), los fondos y la interfaz
        String[][] personajes = {{"millonario", "Atigrardo, el millonario", "200", "200"},
            {"tecnico", "el técnico (explica el tutorial y arregla el índice)", "200", "200"},
            {"profesor", "el profe Jonatan, el que da la clase (aparte de su retrato de copiloto)", "200", "200"},
            {"dian", "quien viene de la DIAN", "200", "200"},
            {"presentadora", "la presentadora del noticiero", "200", "200"}};
        String[][] gestos = {{"normal", "contento", "enojado", "telefono"}, {"normal", "contento"}, {"normal"},
            {"normal"}, {"normal", "contento"}};
        for (int p = 0; p < personajes.length; p++) {
            for (String gesto : gestos[p]) {
                ranura("personajes/" + personajes[p][0] + "_" + gesto, Tipo.IMAGEN, Integer.parseInt(personajes[p][2]),
                        Integer.parseInt(personajes[p][3]), "La historia: " + personajes[p][1] + (gesto.equals("normal") ? "."
                                : " (" + gesto + "; si falta, se usa el normal).") + " De busto, de la cintura para arriba y con"
                                + " el fondo transparente, como los de los copilotos: se ve grande, con la cintura detrás del"
                                + " cuadro de diálogo, como en las novelas visuales. También puede ser de cuerpo entero (más de"
                                + " una vez y media tan alto como ancho), con los pies abajo. No se deforma, y los de una escena"
                                + " se agrandan igual.");
            }
        }
        for (String[] escena : new String[][] {{"menu", "El menú inicial, los créditos y el balance"},
            {"salon", "La historia: el salón de clase"}, {"pasillo", "La historia: el pasillo de la universidad"},
            {"oficina", "La historia: la oficina de la aerolínea"}, {"aeropuerto", "La historia: el aeropuerto"},
            {"noticiero", "La historia: el estudio del noticiero (la presentadora va a la derecha y el titular, abajo a la"
                + " izquierda; la mesa, delante de ella, va en noticiero_frente)"}}) {
            ranura("escenas/" + escena[0], Tipo.FONDO, 320, 180, escena[1] + "." + DE_FONDO);
        }
        ranura("escenas/noticiero_frente", Tipo.IMAGEN, 320, 180, "La historia: lo que va delante de la presentadora del"
                + " noticiero (la mesa), con el resto transparente y del mismo tamaño que escenas/noticiero. Si el fondo tiene"
                + " sprite y este no, no se dibuja nada delante.");
        ranura("animaciones/menu", Tipo.ANIMACION, 300, 200, "La pantalla de título, al abrir el juego: se ve sola, a toda la"
                + " pantalla, hasta el primer clic (o Enter); después queda oscurecida detrás de las casillas. Con ella, el menú"
                + " no usa escenas/menu ni juego/titulo (el título va en la animación). Arriba se recorta poco; lo que sobra"
                + " sale de abajo." + DE_ANIMACION);
        for (int i = 1; i <= PORTADAS_ANIMADAS; i++) {
            ranura("animaciones/asientos_" + i, Tipo.ANIMACION, 200, 200, "La portada de Asientos, antes de elegir modelo:"
                    + " cada vez que vuelve a verse sale al azar una de las que haya (animaciones/asientos_1 a _"
                    + PORTADAS_ANIMADAS + "). Si no hay ninguna, se arma con el cielo, las nubes y el avión de antes."
                    + DE_ANIMACION);
        }
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (Flota.llaveDe(m) != null) {
                ranura(Aviones.animacion(m.nombre()), Tipo.ANIMACION, 200, 200, "Otra portada de Asientos, la del " + m.nombre()
                        + ": sale al azar con las de arriba, pero en el juego solo cuando ya se desbloqueó (con el final «"
                        + Flota.llaveDe(m).getTitulo() + "»); en la vista de consola, siempre." + DE_ANIMACION);
            }
        }
        ranura("escenas/contratacion", Tipo.FONDO, 320, 180, "La contratación del copiloto, al empezar cada ciclo (el copiloto"
                + " va a la izquierda, su ficha a la derecha y el cuadro de diálogo abajo)." + DE_FONDO);
        ranura("juego/sello_contratado", Tipo.IMAGEN, 104, 44, "El sello que cae al contratar al copiloto (se ve a 260 × 110,"
                + " torcido).");
        ranura("juego/titulo", Tipo.IMAGEN, 240, 80, "El título del menú inicial (se ve a 480 × 160).");
        ranura("juego/casilla", Tipo.MARCO, 24, 24, "Una casilla de guardado del menú inicial.");
        ranura("juego/dialogo", Tipo.MARCO, 24, 24, "El papel de los diálogos, del tutorial, de la pausa y del balance.");
        ranura("juego/nombre", Tipo.MARCO, 12, 12, "El letrero con el nombre del que habla.");
        ranura("juego/titular", Tipo.MARCO, 12, 12, "El letrero del titular del noticiero.");
        ranura("juego/fondo", Tipo.FONDO, 32, 32, "Lo que se ve detrás de los puestos." + DE_FONDO);
        ranura("juego/cabecera", Tipo.FONDO, 32, 32, "La franja de arriba del juego." + DE_FONDO);
        ranura("juego/barra", Tipo.FONDO, 32, 32, "La barra de puestos." + DE_FONDO);
        ranura("juego/moneda", Tipo.IMAGEN, 16, 16, "La moneda de la caja.");
        ranura("juego/pantalla", Tipo.MARCO, 24, 24, "El marco del dibujo de cada puesto.");
        ranura("juego/mostrador", Tipo.MARCO, 24, 24, "El mostrador, a la derecha de cada puesto.");
        ranura("juego/cajon", Tipo.MARCO, 24, 24, "El cajón de los negativos.");
        ranura("juego/puesto", Tipo.MARCO, 24, 24, "La barra: el puesto que toca, chiquito (se está viendo otro).");
        ranura("juego/puesto_actual", Tipo.MARCO, 24, 24, "La barra: el puesto que toca, con su nombre.");
        ranura("juego/puesto_hecho", Tipo.MARCO, 24, 24, "La barra: un puesto ya hecho.");
        ranura("juego/puesto_bloqueado", Tipo.MARCO, 24, 24, "La barra: un puesto al que todavía no se llega.");
        for (String icono : new String[] {"indice", "rutas", "pista", "asientos", "migracion", "abordaje", "vuelo"}) {
            ranura("juego/icono_" + icono, Tipo.IMAGEN, 16, 16, "El ícono del puesto, en la barra, en los negativos y en el balance.");
        }
        for (String icono : new String[] {"candado", "chulo", "pausa", "negativos", "basura", "celular"}) {
            ranura("juego/icono_" + icono, Tipo.IMAGEN, 16, 16, "El juego: " + switch (icono) {
                case "candado" -> "un puesto bloqueado.";
                case "chulo" -> "un puesto hecho.";
                case "pausa" -> "el botón de pausa.";
                case "negativos" -> "el botón de los negativos.";
                case "basura" -> "borrar una partida.";
                default -> "el celular que suena en la historia (se ve a 120 × 120).";
            });
        }
        ranura("historia/final", Tipo.MARCO, 12, 12, "El balance: un final que todavía no se alcanza (la raya de su color va encima).");

        // Destinos, índice y pista
        ranura("destinos/mapa", Tipo.IMAGEN, 720, 360, "El mapa del mundo, de −180° a 180° de longitud y de 90° a −90° de latitud (proyección equirectangular).");
        ranura("destinos/pais", Tipo.IMAGEN, 16, 16, "Un país en el mapa (el número de aeropuertos va encima).");
        ranura("destinos/aeropuerto", Tipo.IMAGEN, 16, 16, "Un aeropuerto en el mapa (el código va encima).");
        ranura("destinos/aeropuerto_elegido", Tipo.IMAGEN, 16, 16, "El aeropuerto al que va el vuelo.");
        ranura("indice/nodo", Tipo.IMAGEN, 16, 16, "Un destino del índice, equilibrado (el código va encima).");
        ranura("indice/nodo_rojo", Tipo.IMAGEN, 16, 16, "Un destino del índice, desequilibrado.");
        ranura("indice/nodo_camino", Tipo.IMAGEN, 16, 16, "Un destino del índice en el camino de una búsqueda.");
        ranura("indice/nodo_elegido", Tipo.IMAGEN, 16, 16, "En el índice, el destino del vuelo.");
        ranura("pista/lluvia", Tipo.MOSAICO, 16, 16, "La lluvia sobre las franjas de la pista.");
        ranura("pista/barra", Tipo.MARCO, 6, 6, "Pista: la barra de una franja con cupo.");
        ranura("pista/barra_casi_llena", Tipo.MARCO, 6, 6, "Pista: la barra de una franja a la que le queda un cupo.");
        ranura("pista/barra_llena", Tipo.MARCO, 6, 6, "Pista: la barra de una franja llena.");
        ranura("pista/celda", Tipo.MARCO, 6, 6, "Pista: un nodo del árbol de segmentos (los de color usan las cajas).");

        // Asientos y abordaje
        ranura("asientos/lujo", Tipo.IMAGEN, 16, 16, "Un asiento de lujo, en el mapa y en la leyenda de la ficha; lleva encima su código en blanco. Que se distinga de los otros dos (sin sprite, cada clase tiene su color: este es azul).");
        ranura("asientos/asistencia", Tipo.IMAGEN, 16, 16, "Un asiento de asistencia (sin sprite, naranja).");
        ranura("asientos/economica", Tipo.IMAGEN, 16, 16, "Un asiento de económica (sin sprite, gris).");
        ranura("asientos/fuselaje", Tipo.MARCO, 24, 24, "El fuselaje del avión, alrededor de los asientos (Asientos y Abordaje).");
        ranura("asientos/portada_avion", Tipo.IMAGEN, 60, 21, "El avión de siempre, de perfil y mirando a la derecha: el de los modelos que no tienen el suyo, y uno más de los que salen al azar en la portada de Asientos (antes de elegir modelo). Ahí va a su tamaño, con los píxeles del mismo tamaño que los de la escena, y sube y baja solo.");
        ranura("asientos/portada_avion_luces", Tipo.IMAGEN, 60, 21, "El mismo avión con las luces encendidas: en la portada se alterna con el anterior para que parpadeen.");
        ranura("asientos/portada_nubes", Tipo.IMAGEN, 64, 24, "La portada de Asientos: el mar de nubes de abajo, que se repite a lo ancho y se corre (que el borde izquierdo empate con el derecho).");
        ranura("abordaje/asiento", Tipo.IMAGEN, 16, 16, "Abordaje: un asiento que espera a su pasajero.");
        ranura("abordaje/asiento_vacio", Tipo.IMAGEN, 16, 16, "Abordaje: un asiento en el que nadie viaja.");
        ranura("abordaje/asiento_ocupado", Tipo.IMAGEN, 16, 16, "Abordaje: un asiento con su pasajero ya sentado (el retrato va encima).");

        // Migración
        ranura("migracion/ventanilla", Tipo.MARCO, 12, 12, "Migración: la ventanilla, arriba de la mesa (el pasajero y lo que dice van encima).");
        ranura("migracion/documento", Tipo.MARCO, 12, 12, "Migración: el pasaporte y el tiquete (el encabezado de color va encima).");
        ranura("migracion/mesa", Tipo.MARCO, 24, 24, "Migración: la mesa del oficial, a todo lo ancho (los papeles, la maleta y los objetos van encima).");
        ranura("migracion/maleta", Tipo.MARCO, 24, 24, "Migración: la maleta abierta sobre la mesa (la pila de lo que trae va adentro).");
        ranura("migracion/bandeja", Tipo.MARCO, 12, 12, "Migración: el sitio de la mesa donde se ponen los objetos que se sacan (la pila va encima).");
        ranura("migracion/objeto", Tipo.MARCO, 12, 12, "Migración: la casilla de un objeto ya visto, en la cuadrícula de la maleta o de la mesa (su dibujo y su nombre van encima).");
        ranura("migracion/objeto_oculto", Tipo.MARCO, 12, 12, "Migración: la casilla de un objeto que todavía no se ha sacado de la maleta.");
        ranura("migracion/casilla", Tipo.MARCO, 12, 12, "Migración: una casilla libre de la cuadrícula (2 × 5) de la maleta o de la mesa.");
        ranura("migracion/globo", Tipo.MARCO, 12, 12, "Migración: el globo de lo que dice el pasajero.");
        ranura("migracion/manual", Tipo.MARCO, 12, 12, "Migración: la hoja del manual del oficial, sobre la mesa.");
        ranura("migracion/sello_aprobado", Tipo.IMAGEN, 32, 16, "Migración: el sello de aprobado.");
        ranura("migracion/sello_rechazado", Tipo.IMAGEN, 32, 16, "Migración: el sello de rechazado.");

        // Vuelo
        ranura("vuelo/cielo", Tipo.PAISAJE, 250, 170, "Vuelo: el cielo, del horizonte (abajo) hasta arriba de la ventana."
                + DE_PAISAJE + " Por encima se estira su fila de arriba. También es el cielo de la portada de Asientos"
                + " (si no hay animaciones), estirado.");
        ranura("vuelo/suelo", Tipo.PAISAJE, 250, 170, "Vuelo: la tierra, del horizonte (arriba) hasta abajo de la ventana."
                + DE_PAISAJE + " Por debajo se estira su fila de abajo.");
        ranura("vuelo/nube", Tipo.IMAGEN, 48, 16, "Vuelo: una nube (se ve tres veces más ancha que alta). También las nubes"
                + " de la portada de Asientos (si no hay animaciones), a su tamaño.");
        ranura("vuelo/cabina", Tipo.IMAGEN, 320, 180, "Vuelo: el marco de la cabina, encima de todo (con el centro transparente).");
        ranura("vuelo/tablero", Tipo.FONDO, 32, 32, "Vuelo: el fondo del tablero de abajo." + DE_FONDO);
        ranura("vuelo/flecha", Tipo.MARCO, 12, 12, "Vuelo: una flecha de maniobra apagada.");
        ranura("vuelo/flecha_activa", Tipo.MARCO, 12, 12, "Vuelo: una flecha de maniobra encendida (hay que esquivar).");
        // Los obstáculos del vuelo: uno por obstáculo de recursos/textos/obstaculos.txt
        for (int k = 0; k < ObstaculosDelVuelo.cantidad(); k++) {
            ModuloVuelo.Tipo obstaculo = ObstaculosDelVuelo.obtener(k);
            if (buscar("obstaculos/" + obstaculo.dibujo()) == null) {
                ranura("obstaculos/" + obstaculo.dibujo(), Tipo.IMAGEN, 32, 32, "Vuelo: «" + obstaculo.nombre()
                        + "», un obstáculo" + (ObstaculosDelVuelo.tieneDibujoPropio(obstaculo) ? ""
                                : " (mientras no tenga sprite, se ve como una señal de peligro)") + ".");
            }
        }
        // Los objetos de las maletas: uno por objeto de recursos/textos/objetos.txt
        String[][] objetos = {ReglasMigracion.OBJETOS_PERMITIDOS, ReglasMigracion.OBJETOS_LEVES, ReglasMigracion.OBJETOS_GRAVES};
        String[] tipos = {"permitido", "prohibido leve", "prohibido grave"};
        for (int t = 0; t < objetos.length; t++) {
            for (String objeto : objetos[t]) {
                if (buscar(deObjeto(objeto)) == null) {
                    ranura(deObjeto(objeto), Tipo.IMAGEN, 32, 32, "Migración: «" + objeto + "», un objeto " + tipos[t]
                            + " de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su"
                            + " tamaño (también sirve de 16 × 16).");
                }
            }
        }
        // Los copilotos: uno por ciclo (recursos/textos/copilotos.txt)
        Copilotos copilotos = new Copilotos();
        for (int ciclo = 1; ciclo <= ModuloVuelo.NIVELES; ciclo++) {
            String dibujo = copilotos.de(ciclo).dibujo();
            if (buscar("copiloto/" + dibujo) == null) {
                String quien = copilotos.de(ciclo).nombre() + ", copiloto del ciclo " + ciclo;
                ranura("copiloto/" + dibujo, Tipo.IMAGEN, 200, 200, "Vuelo: " + quien + ". El retrato del tablero, cuadrado"
                        + " (se ve a 112 × 112). Si se quiere uno por gesto: " + dibujo + "_habla, " + dibujo + "_alerta y " + dibujo
                        + "_interviene (el que falte es este).");
                ranura("copiloto/" + dibujo + "_presentacion", Tipo.IMAGEN, 200, 200, "La contratación de " + quien
                        + ", al empezar el ciclo: de la cintura para arriba, con el fondo transparente (se ve grande, a la"
                        + " izquierda, con los píxeles parejos).");
            }
        }
        // Los aviones: cada modelo puede tener el suyo (ver Aviones)
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            String llave = Flota.llaveDe(m) == null ? "" : " Se desbloquea con el final «" + Flota.llaveDe(m).getTitulo() + "».";
            ranura(Aviones.de(m.nombre()), Tipo.IMAGEN, 60, 21, "El " + m.nombre() + " de perfil, mirando a la derecha: en la portada"
                    + " de Asientos (al azar entre los que haya), la ficha del vuelo, el tablero, el menú y los logros. Sin él se usa asientos/portada_avion." + llave);
            ranura(Aviones.de(m.nombre()) + "_luces", Tipo.IMAGEN, 60, 21, "El mismo, con las luces encendidas (en la portada de Asientos, para que parpadeen).");
            ranura(Aviones.de(m.nombre()) + "_fuselaje", Tipo.MARCO, 48, 48, "El " + m.nombre() + " desde arriba: el marco"
                    + " alrededor de los asientos. Sin él se usa asientos/fuselaje.");
        }
        // La gente de Atigrardo y la DIAN (recursos/textos/encargos.txt y dian.txt), y lo que llevan
        Encargos encargos = new Encargos();
        for (int k = 0; k < encargos.getTodos().longitud(); k++) {
            Encargo e = encargos.getTodos().obtener(k);
            if (buscar("especiales/" + e.getEspecial().dibujo()) == null) {
                ranura("especiales/" + e.getEspecial().dibujo(), Tipo.IMAGEN, 32, 32, "Migración: «" + e.getEspecial().nombre()
                        + "», de parte de Atigrardo (ciclo " + e.getCiclo() + ").");
            }
            for (int i = 0; i < e.getIlegales().longitud(); i++) {
                String objeto = e.getIlegales().obtener(i);
                if (buscar(deObjeto(objeto)) == null) {
                    ranura(deObjeto(objeto), Tipo.IMAGEN, 32, 32, "Migración: «" + objeto + "», en la maleta de alguien de parte de"
                            + " Atigrardo.");
                }
            }
        }
        ranura("especiales/dian", Tipo.IMAGEN, 32, 32, "Migración: quien viene de la DIAN, en la fila y en la ventanilla.");
        // Los logros
        ranura("juego/logro", Tipo.MARCO, 24, 24, "La tarjeta de un logro (en la vitrina y cuando se consigue).");
        for (Logro l : Logro.values()) {
            ranura("logros/" + l.name().toLowerCase(), Tipo.IMAGEN, 32, 32, "El logro «" + l.getTitulo() + "». Sin él, una medalla.");
        }
    }

    private Sprites() {
    }

    private static void ranura(String nombre, Tipo tipo, int ancho, int alto, String descripcion) {
        RANURAS.agregar(new Ranura(nombre, tipo, ancho, alto, descripcion));
    }

    /** La ranura con ese nombre, o null. */
    private static Ranura buscar(String nombre) {
        for (int k = 0; k < RANURAS.longitud(); k++) {
            if (RANURAS.obtener(k).nombre().equals(nombre)) {
                return RANURAS.obtener(k);
            }
        }
        return null;
    }

    /**
     * Devuelve el sprite de un objeto de las maletas: objetos/ y su nombre en
     * minúsculas, sin tildes y con _ en vez de espacios ("navaja grande" →
     * "objetos/navaja_grande").
     *
     * @param nombre el nombre del objeto
     * @return el nombre del sprite
     */
    public static String deObjeto(String nombre) {
        String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return "objetos/" + sinTildes.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    // --- Leer ---

    /**
     * Devuelve todos los elementos que se pueden reemplazar, en orden.
     *
     * @return el catálogo
     */
    public static Arreglo<Ranura> catalogo() {
        return RANURAS;
    }

    /**
     * Indica si un marco es oscuro por dentro (por el color de su centro), para
     * saber si lo que se escribe encima va claro u oscuro.
     *
     * @param nombre el archivo dentro de recursos/sprites/, sin el .png
     * @return true si es oscuro; false si es claro, no existe o su centro es transparente
     */
    public static boolean esOscuro(String nombre) {
        BufferedImage img = de(nombre);
        return img != null && esOscuro(img);
    }

    /**
     * Indica si una imagen ya leída es oscura por dentro (ver esOscuro con el nombre).
     *
     * @param img la imagen
     * @return true si es oscura; false si es clara o su centro es transparente
     */
    public static boolean esOscuro(BufferedImage img) {
        int argb = img.getRGB(img.getWidth() / 2, img.getHeight() / 2);
        if (argb >>> 24 < 128) {
            return false;
        }
        int brillo = 299 * (argb >> 16 & 255) + 587 * (argb >> 8 & 255) + 114 * (argb & 255);
        return brillo < 140_000;
    }

    /**
     * Devuelve el sprite de un elemento, leído una sola vez. En la apariencia
     * clásica (ver Tema.isPixelArt) solo da los de CONTENIDO: los de la
     * interfaz se dibujan como siempre.
     *
     * @param nombre el archivo dentro de recursos/sprites/, sin el .png
     * @return la imagen, o null si no existe (o si es de la interfaz y la apariencia es la clásica)
     */
    public static synchronized BufferedImage de(String nombre) {
        if (!Tema.isPixelArt() && !esContenido(nombre)) {
            return null;
        }
        BufferedImage img = CARGADOS.get(nombre);
        if (img == null) {
            img = leer(new File(CARPETA + nombre + ".png"));
            CARGADOS.put(nombre, img == null ? FALTA : img);
        }
        return img == FALTA ? null : img;
    }

    /**
     * Indica si un elemento tiene su sprite.
     *
     * @param nombre el archivo dentro de recursos/sprites/, sin el .png
     * @return true si el PNG existe
     */
    public static boolean hay(String nombre) {
        return de(nombre) != null;
    }

    /**
     * Indica si el PNG de un elemento está en la carpeta, se use o no (en la
     * apariencia clásica, los de la interfaz están pero no se usan).
     *
     * @param nombre el archivo dentro de recursos/sprites/, sin el .png
     * @return true si el archivo existe
     */
    public static boolean existe(String nombre) {
        return new File(CARPETA + nombre + ".png").isFile();
    }

    /**
     * Indica si un sprite es de contenido (el copiloto, los objetos de las
     * maletas y los obstáculos del vuelo): ese arte se usa también en la
     * apariencia clásica, como los retratos de los pasajeros.
     *
     * @param nombre el archivo dentro de recursos/sprites/, sin el .png
     * @return true si es de una carpeta de CONTENIDO
     */
    public static boolean esContenido(String nombre) {
        for (String carpeta : CONTENIDO) {
            if (nombre.startsWith(carpeta)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve cuántos elementos del catálogo tienen su PNG en la carpeta.
     *
     * @return los que hay
     */
    public static int cuantosHay() {
        int hay = 0;
        for (int k = 0; k < RANURAS.longitud(); k++) {
            hay += existe(RANURAS.obtener(k).nombre()) ? 1 : 0;
        }
        return hay;
    }

    /**
     * Olvida lo leído: la próxima vez cada sprite se vuelve a buscar en su
     * archivo (también los retratos de los pasajeros). Después avisa, en el
     * hilo de la interfaz, a los que lo pidieron con alRecargar.
     */
    public static synchronized void recargar() {
        CARGADOS.clear();
        REALES.clear();
        SwingUtilities.invokeLater(() -> {
            Retratos.olvidar();
            for (Runnable aviso : AL_RECARGAR) {
                aviso.run();
            }
        });
    }

    /** A quiénes avisar cuando se vuelven a leer los sprites. */
    private static final CopyOnWriteArrayList<Runnable> AL_RECARGAR = new CopyOnWriteArrayList<>();

    /**
     * Pide un aviso cada vez que se vuelven a leer los sprites (al guardar un
     * PNG o con «Volver a cargar»). El aviso corre en el hilo de la interfaz.
     *
     * @param aviso lo que hay que hacer
     */
    public static void alRecargar(Runnable aviso) {
        AL_RECARGAR.add(aviso);
    }

    /**
     * Deja de avisar (por ejemplo, al cerrar la ventana que lo pidió).
     *
     * @param aviso el mismo que se pasó a alRecargar
     */
    public static void quitarAviso(Runnable aviso) {
        AL_RECARGAR.remove(aviso);
    }

    // --- Ver los cambios al guardar ---

    /**
     * Empieza a vigilar la carpeta de los sprites: cada vez que se guarda,
     * agrega o borra un PNG (por ejemplo, al editarlo con el programa abierto),
     * los vuelve a leer y repinta todas las ventanas, así que el cambio se ve
     * en un momento sin tocar nada. Vigila en un hilo aparte, que no impide
     * cerrar el programa; si la carpeta no existe o no se puede vigilar, no
     * hace nada (queda «Volver a cargar los sprites», en Configuración).
     */
    public static void vigilarCarpeta() {
        Thread hilo = new Thread(Sprites::vigilar, "sprites-al-guardar");
        hilo.setDaemon(true);
        hilo.start();
    }

    private static void vigilar() {
        Path raiz = Paths.get(CARPETA);
        if (!Files.isDirectory(raiz)) {
            return;
        }
        try (WatchService vigia = raiz.getFileSystem().newWatchService()) {
            registrar(vigia, raiz);
            while (true) {
                boolean cambio = revisar(vigia, vigia.take());
                // Los editores guardan en varios pasos: se espera a que se calme antes de volver a leer
                WatchKey otra;
                while ((otra = vigia.poll(300, TimeUnit.MILLISECONDS)) != null) {
                    cambio |= revisar(vigia, otra);
                }
                if (cambio) {
                    recargar();
                    SwingUtilities.invokeLater(() -> {
                        for (Window w : Window.getWindows()) {
                            w.revalidate();
                            w.repaint();
                        }
                    });
                }
            }
        } catch (IOException | InterruptedException | ClosedWatchServiceException e) {
            // Sin vigilancia: los cambios se ven con «Volver a cargar los sprites»
        }
    }

    /** Lee los avisos de una carpeta: true si cambió algún PNG. Las carpetas nuevas también se vigilan. */
    private static boolean revisar(WatchService vigia, WatchKey llave) throws IOException {
        Path carpeta = (Path) llave.watchable();
        boolean cambio = false;
        for (WatchEvent<?> aviso : llave.pollEvents()) {
            if (aviso.kind() == StandardWatchEventKinds.OVERFLOW) {
                cambio = true; // se perdieron avisos: mejor volver a leer
                continue;
            }
            Path archivo = carpeta.resolve((Path) aviso.context());
            if (aviso.kind() == StandardWatchEventKinds.ENTRY_CREATE && Files.isDirectory(archivo)) {
                registrar(vigia, archivo);
                cambio = true;
            } else {
                cambio |= archivo.getFileName().toString().toLowerCase().endsWith(".png");
            }
        }
        llave.reset();
        return cambio;
    }

    /** Vigila una carpeta y todas las que tiene adentro. */
    private static void registrar(WatchService vigia, Path carpeta) throws IOException {
        try (Stream<Path> todo = Files.walk(carpeta)) {
            for (Path p : (Iterable<Path>) todo.filter(Files::isDirectory)::iterator) {
                p.register(vigia, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY,
                        StandardWatchEventKinds.ENTRY_DELETE);
            }
        }
    }

    /**
     * Devuelve un fondo a su tamaño real: si el PNG se exportó agrandado (cada
     * píxel del dibujo es un cuadrito de 2 × 2, 3 × 3... de un solo color), lo
     * reduce para que cada cuadrito vuelva a ser un píxel. Así da igual a qué
     * tamaño se exportó. Se calcula una vez por sprite.
     *
     * @param nombre el archivo dentro de recursos/sprites/, sin el .png
     * @return el dibujo a su tamaño real, o null si no hay sprite
     */
    public static synchronized BufferedImage real(String nombre) {
        BufferedImage img = de(nombre);
        if (img == null) {
            return null;
        }
        BufferedImage real = REALES.get(nombre);
        if (real == null) {
            int cuadrito = tamanoDeCuadrito(img);
            real = cuadrito == 1 ? img : reducir(img, cuadrito);
            REALES.put(nombre, real);
        }
        return real;
    }

    /**
     * Devuelve un dibujo a su tamaño real, como real pero con una imagen ya
     * leída (por ejemplo, para revisarla aunque la apariencia no la use).
     *
     * @param img la imagen
     * @return la misma si no se agrandó; si no, reducida
     */
    public static BufferedImage aTamanoReal(BufferedImage img) {
        int cuadrito = tamanoDeCuadrito(img);
        return cuadrito == 1 ? img : reducir(img, cuadrito);
    }

    /**
     * Devuelve el lado de los cuadritos con que se exportó un dibujo: el mayor
     * b (hasta MAXIMO_AGRANDADO) tal que la imagen está hecha de cuadritos de
     * b × b de un solo color, contados desde la esquina de arriba a la
     * izquierda (el último de cada fila o columna puede quedar cortado).
     *
     * @param img la imagen
     * @return 1 si no se agrandó; 2 si cada píxel del dibujo es un cuadrito de 2 × 2, etc.
     */
    public static int tamanoDeCuadrito(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] p = img.getRGB(0, 0, w, h, null, 0, w);
        for (int b = Math.min(MAXIMO_AGRANDADO, Math.min(w, h) / 2); b >= 2; b--) {
            boolean parejo = true;
            for (int y = 0; y < h && parejo; y++) {
                int fila = (y - y % b) * w;
                for (int x = 0; x < w; x++) {
                    if (p[y * w + x] != p[fila + x - x % b]) {
                        parejo = false;
                        break;
                    }
                }
            }
            if (parejo) {
                return b;
            }
        }
        return 1;
    }

    /** Toma un píxel de cada cuadrito de b × b. */
    private static BufferedImage reducir(BufferedImage img, int b) {
        int w = (img.getWidth() + b - 1) / b;
        int h = (img.getHeight() + b - 1) / b;
        BufferedImage chica = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                chica.setRGB(x, y, img.getRGB(x * b, y * b));
            }
        }
        return chica;
    }

    private static BufferedImage leer(File archivo) {
        if (!archivo.isFile()) {
            return null;
        }
        try {
            return ImageIO.read(archivo);
        } catch (IOException e) {
            System.err.println("No se pudo leer el sprite " + archivo + ": " + e.getMessage());
            return null;
        }
    }

    // --- Dibujar ---

    /**
     * Dibuja un sprite estirado a un rectángulo, sin suavizar.
     *
     * @param g2     el lápiz
     * @param nombre el elemento
     * @param x      x de la esquina superior izquierda
     * @param y      y de la esquina superior izquierda
     * @param ancho  ancho en pantalla
     * @param alto   alto en pantalla
     * @return true si había sprite y se dibujó; false si hay que dibujar el respaldo
     */
    public static boolean imagen(Graphics2D g2, String nombre, int x, int y, int ancho, int alto) {
        BufferedImage img = de(nombre);
        if (img == null) {
            return false;
        }
        Object antes = nitido(g2);
        g2.drawImage(img, x, y, ancho, alto, null);
        restaurar(g2, antes);
        return true;
    }

    /**
     * Dibuja un sprite centrado en un punto, del tamaño dado.
     *
     * @param g2      el lápiz
     * @param nombre  el elemento
     * @param centroX x del centro
     * @param centroY y del centro
     * @param ancho   ancho en pantalla
     * @param alto    alto en pantalla
     * @return true si había sprite y se dibujó
     */
    public static boolean centrado(Graphics2D g2, String nombre, double centroX, double centroY, double ancho, double alto) {
        return imagen(g2, nombre, (int) Math.round(centroX - ancho / 2), (int) Math.round(centroY - alto / 2),
                (int) Math.round(ancho), (int) Math.round(alto));
    }

    /**
     * Dibuja un marco en nueve trozos que llena un rectángulo: las esquinas
     * quedan de su tamaño (a Tema.ESCALA_PIXEL), los bordes se estiran a lo
     * largo y el centro en las dos direcciones.
     *
     * @param g2     el lápiz
     * @param nombre el elemento
     * @param x      x de la esquina superior izquierda
     * @param y      y de la esquina superior izquierda
     * @param ancho  ancho en pantalla
     * @param alto   alto en pantalla
     * @return true si había sprite y se dibujó
     */
    public static boolean marco(Graphics2D g2, String nombre, int x, int y, int ancho, int alto) {
        BufferedImage img = de(nombre);
        if (img == null) {
            return false;
        }
        marco(g2, img, x, y, ancho, alto);
        return true;
    }

    /**
     * Dibuja una imagen ya leída como marco en nueve trozos (ver marco con el
     * nombre), por ejemplo para revisarla aunque la apariencia no la use.
     *
     * @param g2    el lápiz
     * @param img   la imagen
     * @param x     x de la esquina superior izquierda
     * @param y     y de la esquina superior izquierda
     * @param ancho ancho en pantalla
     * @param alto  alto en pantalla
     */
    public static void marco(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] sx = {0, w / 3, w - w / 3, w};
        int[] sy = {0, h / 3, h - h / 3, h};
        int esquinaX = Math.min(ancho / 2, (w / 3) * Tema.ESCALA_PIXEL);
        int esquinaY = Math.min(alto / 2, (h / 3) * Tema.ESCALA_PIXEL);
        int[] dx = {x, x + esquinaX, x + ancho - esquinaX, x + ancho};
        int[] dy = {y, y + esquinaY, y + alto - esquinaY, y + alto};
        Object antes = nitido(g2);
        for (int f = 0; f < 3; f++) {
            for (int c = 0; c < 3; c++) {
                if (dx[c + 1] > dx[c] && dy[f + 1] > dy[f]) {
                    g2.drawImage(img, dx[c], dy[f], dx[c + 1], dy[f + 1], sx[c], sy[f], sx[c + 1], sy[f + 1], null);
                }
            }
        }
        restaurar(g2, antes);
    }

    /**
     * Cubre un rectángulo repitiendo un sprite (a Tema.ESCALA_PIXEL).
     *
     * @param g2     el lápiz
     * @param nombre el elemento
     * @param x      x de la esquina superior izquierda
     * @param y      y de la esquina superior izquierda
     * @param ancho  ancho en pantalla
     * @param alto   alto en pantalla
     * @return true si había sprite y se dibujó
     */
    public static boolean mosaico(Graphics2D g2, String nombre, int x, int y, int ancho, int alto) {
        BufferedImage img = de(nombre);
        if (img == null) {
            return false;
        }
        repetir(g2, img, x, y, ancho, alto);
        return true;
    }

    /**
     * Pinta un fondo en un rectángulo, a su tamaño real (ver real). Si el
     * dibujo es pequeño (hasta MAXIMO_MOSAICO píxeles por lado), se repite
     * como un mosaico, a Tema.ESCALA_PIXEL. Si es más grande, es una escena:
     * se agranda lo justo para cubrir todo el rectángulo y lo que sobra se
     * recorta por los bordes, con la escena centrada. Se agranda a un número
     * entero de píxeles de pantalla por píxel del dibujo (contando la escala
     * de Windows, por ejemplo 125 %), para que todos los píxeles queden del
     * mismo tamaño; si el rectángulo es más pequeño que el dibujo, se ve a su
     * tamaño, recortado. Así la misma escena sirve para cualquier ventana.
     *
     * @param g2     el lápiz
     * @param nombre el elemento
     * @param x      x de la esquina superior izquierda
     * @param y      y de la esquina superior izquierda
     * @param ancho  ancho en pantalla
     * @param alto   alto en pantalla
     * @return true si había sprite y se dibujó
     */
    public static boolean fondo(Graphics2D g2, String nombre, int x, int y, int ancho, int alto) {
        BufferedImage img = real(nombre);
        if (img == null) {
            return false;
        }
        fondo(g2, img, x, y, ancho, alto);
        return true;
    }

    /**
     * Pinta una imagen ya leída como fondo (ver fondo con el nombre); tiene
     * que estar a su tamaño real (ver aTamanoReal).
     *
     * @param g2    el lápiz
     * @param img   la imagen, a su tamaño real
     * @param x     x de la esquina superior izquierda
     * @param y     y de la esquina superior izquierda
     * @param ancho ancho en pantalla
     * @param alto  alto en pantalla
     */
    public static void fondo(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
        if (Math.max(img.getWidth(), img.getHeight()) <= MAXIMO_MOSAICO) {
            repetir(g2, img, x, y, ancho, alto);
        } else {
            cubrir(g2, img, x, y, ancho, alto);
        }
    }

    /**
     * Repite una imagen ya leída a Tema.ESCALA_PIXEL, como mosaico (ver
     * mosaico con el nombre).
     *
     * @param g2    el lápiz
     * @param img   la imagen
     * @param x     x de la esquina superior izquierda
     * @param y     y de la esquina superior izquierda
     * @param ancho ancho en pantalla
     * @param alto  alto en pantalla
     */
    public static void mosaico(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
        repetir(g2, img, x, y, ancho, alto);
    }

    /** Repite la imagen a Tema.ESCALA_PIXEL, con el primer cuadro en (0, 0) del lápiz. */
    private static void repetir(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
        Object antes = nitido(g2);
        java.awt.Paint pintura = g2.getPaint();
        g2.setPaint(new TexturePaint(img, new Rectangle(0, 0, img.getWidth() * Tema.ESCALA_PIXEL,
                img.getHeight() * Tema.ESCALA_PIXEL)));
        g2.fillRect(x, y, ancho, alto);
        g2.setPaint(pintura);
        restaurar(g2, antes);
    }

    /** Agranda la imagen a un múltiplo entero (en píxeles de pantalla) que cubra el rectángulo, centrada y recortada. */
    private static void cubrir(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto) {
        if (ancho <= 0 || alto <= 0) {
            return;
        }
        // Cuántos píxeles de pantalla son un píxel del lápiz (1 con la escala de Windows al 100 %, 1,25 al 125 %...)
        double pantalla = Math.max(0.01, Math.abs(g2.getTransform().getScaleX()));
        double justo = Math.max(ancho * pantalla / img.getWidth(), alto * pantalla / img.getHeight());
        int veces = Math.max(1, (int) Math.ceil(justo - 1e-9));
        double lado = veces / pantalla; // lo que mide un píxel del dibujo, en el lápiz
        double ancho2 = img.getWidth() * lado;
        double alto2 = img.getHeight() * lado;
        // Centrada, y con la esquina en un píxel de pantalla exacto
        double x0 = Math.floor((x + (ancho - ancho2) / 2) * pantalla) / pantalla;
        double y0 = Math.floor((y + (alto - alto2) / 2) * pantalla) / pantalla;

        Shape recorte = g2.getClip();
        g2.clipRect(x, y, ancho, alto);
        Object antes = nitido(g2);
        g2.drawImage(img, new AffineTransform(lado, 0, 0, lado, x0, y0), null);
        restaurar(g2, antes);
        g2.setClip(recorte);
    }

    // --- Animaciones ---

    /**
     * Dibuja el cuadro que toca de una animación (ver Tipo.ANIMACION),
     * cubriendo el rectángulo (ver llenar).
     *
     * @param g2         el lápiz
     * @param nombre     la animación (por ejemplo "animaciones/menu"); tiene que estar en el catálogo
     * @param x          x de la esquina superior izquierda
     * @param y          y de la esquina superior izquierda
     * @param ancho      ancho en pantalla
     * @param alto       alto en pantalla
     * @param segundos   el tiempo que lleva, para saber qué cuadro toca
     * @param alineacion qué se recorta a lo alto, si sobra: 0 solo abajo, 0,5 igual arriba y abajo, 1 solo arriba
     * @return true si había sprite y se dibujó
     */
    public static boolean animacion(Graphics2D g2, String nombre, int x, int y, int ancho, int alto, double segundos,
            double alineacion) {
        Ranura ranura = buscar(nombre);
        BufferedImage tira = ranura == null ? null : real(nombre);
        if (tira == null) {
            return false;
        }
        llenar(g2, cuadro(tira, ranura.ancho(), ranura.alto(), segundos), x, y, ancho, alto, alineacion);
        return true;
    }

    /**
     * Devuelve el ancho de cada cuadro de una tira: el alto de la tira, con la
     * proporción de la ranura.
     *
     * @param tira  la tira, a su tamaño real
     * @param ancho el ancho sugerido de un cuadro (en la ranura)
     * @param alto  el alto sugerido de un cuadro
     * @return el ancho de un cuadro, en píxeles de la tira (al menos 1 y no más que la tira)
     */
    public static int anchoDeCuadro(BufferedImage tira, int ancho, int alto) {
        int lado = (int) Math.round(tira.getHeight() * ancho / (double) alto);
        return Math.max(1, Math.min(tira.getWidth(), lado));
    }

    /**
     * Devuelve cuántos cuadros trae una tira (los que caben enteros).
     *
     * @param tira  la tira, a su tamaño real
     * @param ancho el ancho sugerido de un cuadro
     * @param alto  el alto sugerido de un cuadro
     * @return cuántos cuadros, al menos 1
     */
    public static int cuadros(BufferedImage tira, int ancho, int alto) {
        return Math.max(1, tira.getWidth() / anchoDeCuadro(tira, ancho, alto));
    }

    /**
     * Devuelve el cuadro de una tira que toca en un momento: van a
     * CUADROS_POR_SEGUNDO y, al acabarse, vuelven a empezar.
     *
     * @param tira     la tira, a su tamaño real
     * @param ancho    el ancho sugerido de un cuadro
     * @param alto     el alto sugerido de un cuadro
     * @param segundos el tiempo que lleva la animación
     * @return el cuadro (comparte los píxeles con la tira)
     */
    public static BufferedImage cuadro(BufferedImage tira, int ancho, int alto, double segundos) {
        int lado = anchoDeCuadro(tira, ancho, alto);
        int n = Math.max(1, tira.getWidth() / lado);
        int k = (int) Math.floorMod((long) Math.floor(segundos * CUADROS_POR_SEGUNDO), (long) n);
        return tira.getSubimage(k * lado, 0, lado, tira.getHeight());
    }

    /**
     * Agranda una imagen, sin suavizar, lo justo para cubrir el rectángulo, y
     * recorta lo que sobra. A lo ancho queda centrada; a lo alto, según la
     * alineación. A diferencia de las escenas de fondo, la escala no se
     * redondea: así se recorta lo menos posible (los píxeles pueden quedar de
     * tamaños un poco distintos).
     *
     * @param g2         el lápiz
     * @param img        la imagen
     * @param x          x de la esquina superior izquierda
     * @param y          y de la esquina superior izquierda
     * @param ancho      ancho en pantalla
     * @param alto       alto en pantalla
     * @param alineacion qué se recorta a lo alto, si sobra: 0 solo abajo, 0,5 igual arriba y abajo, 1 solo arriba
     */
    public static void llenar(Graphics2D g2, BufferedImage img, int x, int y, int ancho, int alto, double alineacion) {
        if (ancho <= 0 || alto <= 0) {
            return;
        }
        double escala = Math.max(ancho / (double) img.getWidth(), alto / (double) img.getHeight());
        double ancho2 = img.getWidth() * escala;
        double alto2 = img.getHeight() * escala;
        double x0 = Math.floor(x + (ancho - ancho2) / 2);
        double y0 = Math.floor(y + (alto - alto2) * alineacion);
        Shape recorte = g2.getClip();
        g2.clipRect(x, y, ancho, alto);
        Object antes = nitido(g2);
        g2.drawImage(img, new AffineTransform(escala, 0, 0, escala, x0, y0), null);
        restaurar(g2, antes);
        g2.setClip(recorte);
    }

    /**
     * Devuelve el nombre del catálogo de las animaciones de la portada de
     * Asientos que tienen PNG: las de siempre y las de los modelos que cuentan
     * (ver Aviones.animacion).
     *
     * @param modelos los nombres de los modelos que ya se pueden usar, o null para todos
     * @return por ejemplo {"animaciones/asientos_1", "animaciones/gulfstream_g650er"}; vacío si no hay ninguna
     */
    public static Arreglo<String> portadasAnimadas(String[] modelos) {
        Arreglo<String> hay = new Arreglo<>();
        for (int i = 1; i <= PORTADAS_ANIMADAS; i++) {
            if (hay("animaciones/asientos_" + i)) {
                hay.agregar("animaciones/asientos_" + i);
            }
        }
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            String suya = Aviones.animacion(m.nombre());
            if (hay(suya) && (modelos == null || Aviones.esta(modelos, m.nombre()))) {
                hay.agregar(suya);
            }
        }
        return hay;
    }

    // --- Paisajes ---

    /**
     * Dibuja un paisaje (ver Tipo.PAISAJE): el sprite a su tamaño real,
     * agrandado al alto dado sin deformarse y repetido a lo ancho hasta cubrir
     * de x a x + ancho. La copia del medio queda tal cual y centrada; a cada
     * lado van una sí y otra no al espejo, para que las uniones no se noten
     * aunque los bordes izquierdo y derecho no empaten. Por encima y por
     * debajo se puede cubrir más estirando la primera o la última fila (en el
     * vuelo, para que al ladear no se vea lo de atrás).
     *
     * @param g2     el lápiz
     * @param nombre el paisaje (por ejemplo "vuelo/cielo")
     * @param x      x de la izquierda de lo que hay que cubrir
     * @param y      y de arriba del dibujo
     * @param ancho  ancho de lo que hay que cubrir
     * @param alto   alto del dibujo (el ancho de cada copia sale de su proporción)
     * @param arriba cuánto más se cubre por encima, con la primera fila estirada
     * @param abajo  cuánto más se cubre por debajo, con la última fila estirada
     * @return true si había sprite y se dibujó
     */
    public static boolean paisaje(Graphics2D g2, String nombre, double x, double y, double ancho, double alto,
            double arriba, double abajo) {
        BufferedImage img = real(nombre);
        if (img == null) {
            return false;
        }
        paisaje(g2, img, x, y, ancho, alto, arriba, abajo);
        return true;
    }

    /**
     * Dibuja una imagen ya leída como paisaje (ver paisaje con el nombre),
     * por ejemplo para revisarla aunque la apariencia no la use; tiene que
     * estar a su tamaño real (ver aTamanoReal).
     *
     * @param g2     el lápiz
     * @param img    la imagen, a su tamaño real
     * @param x      x de la izquierda de lo que hay que cubrir
     * @param y      y de arriba del dibujo
     * @param ancho  ancho de lo que hay que cubrir
     * @param alto   alto del dibujo
     * @param arriba cuánto más se cubre por encima, con la primera fila estirada
     * @param abajo  cuánto más se cubre por debajo, con la última fila estirada
     */
    public static void paisaje(Graphics2D g2, BufferedImage img, double x, double y, double ancho, double alto,
            double arriba, double abajo) {
        if (ancho <= 0 || alto <= 0) {
            return;
        }
        int iw = img.getWidth();
        int ih = img.getHeight();
        double copia = iw * alto / ih;
        double centro = x + ancho / 2;
        int lados = (int) Math.ceil(ancho / (2 * copia) - 0.5);
        int y1 = (int) Math.round(y);
        int y2 = (int) Math.round(y + alto);
        int encima = (int) Math.round(y - arriba);
        int debajo = (int) Math.round(y + alto + abajo);
        Object antes = nitido(g2);
        for (int k = -lados; k <= lados; k++) {
            int x1 = (int) Math.round(centro + (k - 0.5) * copia);
            int x2 = (int) Math.round(centro + (k + 0.5) * copia);
            // Al espejo, la imagen se lee de derecha a izquierda
            int sx1 = k % 2 == 0 ? 0 : iw;
            int sx2 = iw - sx1;
            g2.drawImage(img, x1, y1, x2, y2, sx1, 0, sx2, ih, null);
            if (encima < y1) {
                g2.drawImage(img, x1, encima, x2, y1, sx1, 0, sx2, 1, null);
            }
            if (debajo > y2) {
                g2.drawImage(img, x1, y2, x2, debajo, sx1, ih - 1, sx2, ih, null);
            }
        }
        restaurar(g2, antes);
    }

    /**
     * Devuelve el nombre de la caja (cajas/...) que corresponde a un color de Tema, para dibujarCaja.
     *
     * @param color el color de la caja
     * @return por ejemplo "cajas/azul", o null si el color no tiene caja propia
     */
    public static String cajaDe(Color color) {
        if (color.equals(Tema.PRIMARIO) || color.equals(Tema.PRIMARIO_HOVER) || color.equals(Tema.PRIMARIO_PRESIONADO)) {
            return "cajas/azul";
        } else if (color.equals(Tema.EXITO)) {
            return "cajas/verde";
        } else if (color.equals(Tema.ADVERTENCIA) || color.equals(Tema.ACENTO_HOVER) || color.equals(Tema.ACENTO_PRESIONADO)) {
            return "cajas/naranja";
        } else if (color.equals(Tema.PELIGRO)) {
            return "cajas/rojo";
        } else if (color.equals(Tema.MENU_FONDO) || color.equals(Tema.TEXTO) || color.equals(Tema.MENU_SELECCION)) {
            return "cajas/oscuro";
        } else if (color.equals(Tema.TEXTO_SUAVE) || color.equals(Tema.BORDE) || color.equals(Tema.MENU_TEXTO_SUAVE)) {
            return "cajas/gris";
        }
        return null;
    }

    private static Object nitido(Graphics2D g2) {
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return antes;
    }

    private static void restaurar(Graphics2D g2, Object antes) {
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    // --- Plantillas ---

    /**
     * Escribe una plantilla de cada elemento del catálogo en una carpeta (con
     * las mismas subcarpetas que recursos/sprites/): un PNG transparente del
     * tamaño sugerido, con una guía tenue (en los marcos, las líneas de los
     * nueve trozos; en las imágenes y mosaicos, el borde). Sirven para saber el
     * tamaño y el nombre exacto de cada archivo. No pisa nada de recursos/sprites/.
     *
     * @param carpeta dónde escribirlas (se crea si no existe)
     * @return cuántas se escribieron
     * @throws IOException si no se puede escribir
     */
    public static int exportarPlantillas(File carpeta) throws IOException {
        int escritas = 0;
        for (int k = 0; k < RANURAS.longitud(); k++) {
            Ranura r = RANURAS.obtener(k);
            BufferedImage img = new BufferedImage(r.ancho(), r.alto(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(255, 0, 255, 90));
            g.drawRect(0, 0, r.ancho() - 1, r.alto() - 1);
            if (r.tipo() == Tipo.MARCO) {
                g.setColor(new Color(255, 0, 255, 60));
                int tx = r.ancho() / 3;
                int ty = r.alto() / 3;
                g.drawLine(tx, 0, tx, r.alto());
                g.drawLine(r.ancho() - tx, 0, r.ancho() - tx, r.alto());
                g.drawLine(0, ty, r.ancho(), ty);
                g.drawLine(0, r.alto() - ty, r.ancho(), r.alto() - ty);
            }
            g.dispose();
            File archivo = new File(carpeta, r.nombre() + ".png");
            archivo.getParentFile().mkdirs();
            ImageIO.write(img, "png", archivo);
            escritas++;
        }
        return escritas;
    }
}
