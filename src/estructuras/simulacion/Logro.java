package estructuras.simulacion;

import estructuras.datos.Arreglo;

/**
 * Los logros del juego: cosas raras o cómicas que se descubren jugando. Cada
 * uno tiene un título, una pista (lo único que se ve antes de lograrlo) y lo
 * que se hizo para lograrlo. Esos tres textos se pueden cambiar en
 * recursos/textos/logros.txt, con una sección por logro:
 *
 * <pre>
 * [stack_overflow]
 * titulo = StackOverflowError
 * pista = La maleta es una pila. No abuses.
 * texto = Le metiste y le sacaste cosas a la misma maleta hasta desbordarla.
 * </pre>
 *
 * El nombre de la sección es el del logro en minúsculas (es también el de su
 * sprite, en sprites/logros/). Lo que falte en el archivo queda como está
 * aquí. Cuándo se logra cada uno lo decide VigiaLogros.
 */
public enum Logro {

    // El índice
    /** Llamar al técnico por una sola rotación. */
    COPIAR_Y_PEGAR("Copiar y pegar", "Era una rotación. UNA.",
            "Le pagaste al técnico por una sola rotación. Una IA te la hacía gratis (y mal)."),
    /** Muchas rotaciones a mano en un ciclo. */
    WHILE_TRUE("while (true) rotar();", "El árbol se marea.",
            "Rotaste a mano 12 veces o más en un ciclo. El árbol pidió que pares."),
    /** Los cinco índices, sin técnico. */
    ADELSON("Adelson, Velski y tú", "Cinco árboles, cero técnicos.",
            "Equilibraste a mano el índice de los cinco ciclos. Ya puedes pasar al tablero."),

    // Las rutas
    /** Una ruta con muchas escalas. */
    TRASBORDO("Toca hacer trasbordo", "Dijkstra dijo que era el camino más corto.",
            "Volaste con tres escalas o más. Igualito a ir en SITP."),
    /** Un desvío largo por rutas cerradas. */
    PARO("Hay paro", "Si la arista está cerrada, se busca otra.",
            "Diste un rodeo de 3 horas o más porque la ruta estaba cerrada. Toca por la 30."),
    /** Los cinco ciclos al mismo destino. */
    LISTA_CIRCULAR("Lista circular", "El siguiente del último es el primero.",
            "Fuiste cinco veces a la misma ciudad. destino.siguiente == destino."),
    /** Cinco destinos distintos. */
    HASHSET("HashSet de ciudades", "Sin repetidos.",
            "Cinco ciclos, cinco ciudades y ninguna colisión."),

    // La pista y los asientos
    /** Mucha espera en la pista. */
    PORTAL_NORTE("Portal Norte, 6 p. m.", "Hay filas que no son FIFO: son fe.",
            "Esperaste hora y media o más para despegar. Y sin silla."),
    /** Un avión casi vacío. */
    MATRIZ_DISPERSA("Matriz dispersa", "Casi todo son ceros.",
            "Despegaste con el 15 % de las sillas ocupadas, o menos. Se podía guardar en tripletas."),
    /** Un avión lleno. */
    ARREGLO_LLENO("ArrayIndexOutOfBounds", "Ni uno más.",
            "Despegaste con el 100 % de las sillas ocupadas. El siguiente va de pie."),
    /** Tiquetes carísimos. */
    REVENTA("Reventa de boletas", "Puesto en primera fila, última oferta.",
            "Pusiste un tiquete a dos veces y media su precio de referencia. Ni para ver a Shakira."),
    /** Tiquetes regalados. */
    LOW_COST("Hasta el aire se cobra aparte", "Todo a mitad de precio.",
            "Vendiste todas las clases a la mitad de su referencia, o menos. El baño va con moneda."),

    // Migración
    /** Meter y sacar sin parar. */
    STACK_OVERFLOW("StackOverflowError", "La maleta es una pila. No abuses.",
            "Metiste y sacaste cosas de la misma maleta 20 veces. Faltó el caso base."),
    /** Usar la ventanilla vacía. */
    NULL_POINTER("NullPointerException", "¿Con quién hablas?",
            "Trataste de revisarle la maleta a nadie. pasajero == null."),
    /** Muchos decomisos. */
    GARBAGE_COLLECTOR("Garbage collector", "Alguien tiene que recoger.",
            "Decomisaste 8 objetos o más en un ciclo. Memoria liberada."),
    /** Dejar pasar a quien no debía. */
    COLADO("Colado en TransMilenio", "Se metió por la puerta del medio.",
            "Dejaste pasar a alguien que no debía. Al menos no saltó el torniquete."),
    /** Un ciclo perfecto. */
    SIN_CURVA("5,0 sin curva", "Todo bien a la primera.",
            "No fallaste ni una decisión de migración en un ciclo. El resto del salón te odia."),
    /** Queso y vino. */
    TABLA_DE_QUESOS("Le dieron tabla (de quesos)", "Faltó la música de fondo.",
            "Decomisaste queso y vino en el mismo ciclo. Plan de viernes resuelto."),
    /** El del gato. */
    SCHRODINGER("El gato de Schrödinger", "Hasta abrir la maleta, está y no está.",
            "Le vaciaste la maleta a quien empacó con su gato. El gato no estaba. ¿O sí?"),

    // Los encargos y la DIAN
    /** Todos los favores. */
    LAVADORA("Lavadora de 20 kilos", "Con suavizante y todo.",
            "Dejaste pasar a toda la gente de Atigrardo. Quedó blanquita."),
    /** Ningún favor. */
    CONTRALORIA("La Contraloría te quiere", "A Atigrardo, ni agua.",
            "No le hiciste ni un favor a Atigrardo en toda la partida."),
    /** El soborno. */
    TINTO("Para el tinto", "¿Con azúcar o con sobre?",
            "Le ofreciste algo a la DIAN para que siguiera derecho."),
    /** Declarar. */
    RUT("RUT actualizado", "Da más miedo que el parcial.",
            "Declaraste la plata por tu propia voluntad. Nadie lo había hecho antes."),

    // El vuelo
    /** Dejarle el vuelo al copiloto. */
    TRABAJO_EN_GRUPO("Trabajo en grupo", "Uno hace y todos firman.",
            "Le dejaste el vuelo entero al copiloto. Tu nombre va de primero en la portada."),
    /** Maniobras sin alerta. */
    MACHUCAR("Machucar teclas no es programar", "Las flechas no se gastan. La gasolina sí.",
            "Hiciste 8 maniobras sin alerta o más en un vuelo. Compila, pero nadie sabe por qué."),
    /** Aterrizaje de emergencia. */
    KERNEL_PANIC("Kernel panic", "Pantallazo azul (cielo).",
            "Se vació el tanque en pleno vuelo. ¿Ya probaste apagarlo y volverlo a prender?"),
    /** Reacción rapidísima. */
    LATENCIA("Ping de 1 ms", "Ni con fibra óptica.",
            "Esquivaste un obstáculo en un cuarto de segundo, o menos."),
    /** Cargar de más. */
    POR_SI_ACASO("Por si acaso", "Reservar memoria que no se usa.",
            "Aterrizaste con más de la mitad del combustible que cargaste. malloc(infinito)."),
    /** Llegar justo. */
    COTA_AJUSTADA("Cota ajustada", "Ni un litro de más.",
            "Llegaste sin ayuda del copiloto, con la reserva y menos de 100 litros de sobra. Eso es Θ, no O."),
    /** El profe interviene mucho. */
    LE_DIERON_TABLA("Le dieron tabla", "En el último ciclo se califica.",
            "El profe tuvo que intervenir 4 veces o más. Pasa al tablero a equilibrar ese vuelo."),
    /** El profe no interviene. */
    CINCO_CERO("Profe, ¿me sube a 5,0?", "Que el profe no toque nada.",
            "Volaste el último ciclo sin que el profe interviniera. Está bien para que esté bien."),

    // La partida
    /** Borrar una casilla. */
    RM_RF("rm -rf /", "Sin papelera de reciclaje.",
            "Borraste una partida. Esperemos que hubiera backup."),
    /** Saltarse el tutorial. */
    SIN_PRERREQUISITO("Sin prerrequisito", "Quién necesita el manual.",
            "Te saltaste el tutorial. Así también inscribieron Estructuras sin ver POO."),
    /** Jugar de madrugada. */
    ENTREGA("Entrega: 11:59 p. m.", "El mejor código sale a las tres de la mañana.",
            "Empezaste un ciclo de madrugada. ¿Y el taller ya está?"),
    /** Pausar mucho. */
    THREAD_SLEEP("Thread.sleep(∞)", "¿Otra pausa?",
            "Pausaste 7 veces en un mismo ciclo. Ni el SIA se cae tanto."),
    /** Abrir la consola. */
    HACKER("Hackerman", "Abre la terminal para que vean que sabes.",
            "Entraste a la vista de consola. Faltó la capucha."),
    /** Abrir la historia en la consola. */
    SPOILER("Spoiler alert", "Hay quien lee primero la última página.",
            "Viste el árbol de los finales en la consola. Ahora finge sorpresa."),
    /** Ver los créditos enteros. */
    LECTOR("Leyó los términos y condiciones", "Alguien tenía que llegar al final.",
            "Viste los créditos completos. Sácanos en la foto."),
    /** Un nombre peligroso. */
    BOBBY_TABLES("Bobby Tables", "'); --",
            "Te pusiste un nombre que borra bases de datos. Tu mamá debe estar orgullosa."),
    /** Un nombre con permisos. */
    SUDO("sudo despegar", "Con permisos de administrador.",
            "Entraste como root. Con grandes poderes vienen grandes aerolíneas."),
    /** Un nombre del libro. */
    DEL_CORMEN("Sale en el Cormen", "Ponte el nombre de alguien importante.",
            "Te llamas como alguien que inventó algo de esta materia. O eso dices."),
    /** Quedar en rojo. */
    QUIEBRA("Modelo de negocio: beta", "Números rojos.",
            "La caja quedó en negativo. Se busca inversionista con paciencia."),
    /** Mucha plata. */
    UNICORNIO("Unicornio", "Más plata que usuarios.",
            "La caja pasó de mil millones. Ya te quieren entrevistar en un pódcast."),
    /** Salir del rojo. */
    ROTACION_DOBLE("Rotación doble", "Caer al rojo y volver a subir.",
            "Los libros estaban en rojo y volvieron a los números negros. Ni un AVL se recupera así."),

    // Los finales
    /** Pasar raspando. */
    PAPA("PAPA de 3,0", "Con tres se pasa.",
            "Terminaste con 60, 61 o 62 % de aciertos. Raspando, pero pasaste."),
    /** El final del ascenso. */
    MATRICULA("Matrícula de honor", "Que en migración no se te escape casi nadie.",
            "Llegaste al final del ascenso."),
    /** El final de seguir. */
    PROMEDIO("El promedio del salón", "Ni fu ni fa.",
            "Llegaste al final en que sigues en tu puesto."),
    /** El final del despido. */
    BLOQUEADO("Historia académica bloqueada", "Hay finales peores que perder la materia.",
            "Te despidieron. Puedes pedir reingreso."),
    /** El final del socio. */
    TESTAFERRO("Testaferro certificado", "Firme aquí, aquí y aquí.",
            "Atigrardo te hizo socio. La aerolínea ahora está a tu nombre (y las deudas también)."),
    /** El final de la DIAN. */
    CASA_POR_CARCEL("Casa por cárcel", "La sospecha llegó al tope.",
            "La DIAN selló la aerolínea. Al menos tienes wifi."),
    /** El final de la gerencia. */
    CEO("CEO: Chief Estructuras Officer", "Migración en orden y los libros también.",
            "Te nombraron gerente general. En LinkedIn se ve mejor que en la vida real."),
    /** El final de la quiebra. */
    LEY_1116("Ley 1116", "Reorganización empresarial (sin empresa).",
            "Los libros terminaron en rojo. La Supersociedades te manda saludes."),
    /** Todos los demás. */
    GRADO("Se graduó", "Todos los demás.",
            "Lograste todo. Ya solo falta la tesis.");

    /** Dónde están los textos, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/logros.txt";

    private final String[] respaldo;   // el título, la pista y el texto

    Logro(String titulo, String pista, String texto) {
        respaldo = new String[] {titulo, pista, texto};
    }

    /** Los textos del archivo (se leen la primera vez que se pide uno). */
    private static final class Archivo {
        private static final Secciones SECCIONES = new Secciones(ARCHIVO);
    }

    private String texto(String clave, int k) {
        Arreglo<String> lineas = Archivo.SECCIONES.lineas(name().toLowerCase());
        for (int i = 0; i < lineas.longitud(); i++) {
            int igual = lineas.obtener(i).indexOf('=');
            if (igual > 0 && lineas.obtener(i).substring(0, igual).trim().equalsIgnoreCase(clave)) {
                return lineas.obtener(i).substring(igual + 1).trim();
            }
        }
        return respaldo[k];
    }

    /**
     * Devuelve el título.
     *
     * @return por ejemplo "StackOverflowError"
     */
    public String getTitulo() {
        return texto("titulo", 0);
    }

    /**
     * Devuelve la pista que se ve antes de lograrlo.
     *
     * @return la pista
     */
    public String getPista() {
        return texto("pista", 1);
    }

    /**
     * Devuelve lo que se hizo para lograrlo.
     *
     * @return la descripción
     */
    public String getTexto() {
        return texto("texto", 2);
    }

    /**
     * Busca un logro por su nombre (sin importar mayúsculas).
     *
     * @param nombre por ejemplo "stack_overflow"
     * @return el logro, o null si no hay ninguno con ese nombre
     */
    public static Logro deNombre(String nombre) {
        for (Logro l : values()) {
            if (l.name().equalsIgnoreCase(nombre)) {
                return l;
            }
        }
        return null;
    }
}
