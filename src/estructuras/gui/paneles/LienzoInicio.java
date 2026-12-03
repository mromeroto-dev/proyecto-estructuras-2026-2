package estructuras.gui.paneles;

import estructuras.datos.ArbolSegmentos;
import estructuras.datos.Arreglo;
import estructuras.datos.ColaCircular;
import estructuras.datos.Grafo;
import estructuras.datos.Grafo.Caminos;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Grupo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Historia.Final;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.event.HierarchyEvent;
import java.awt.geom.AffineTransform;
import javax.swing.Timer;

/**
 * Dibujo de la pantalla de inicio: una infografía animada, con muy poco texto.
 *
 * Arriba, en dos filas, las ocho secciones del recorrido, cada una con su
 * estructura de datos en movimiento (si las tarjetas son chicas, la animación
 * se achica):
 * - Destinos: en el árbol n-ario, la raíz («Destinos») tiene países y cada
 *   país sus aeropuertos; cada búsqueda baja de la raíz al país y del país al aeropuerto.
 * - Índice: en el AVL, tres destinos que llegan en orden alfabético forman
 *   una lista, y una rotación a la izquierda la equilibra (los nodos no
 *   cambian de columna: la rotación conserva el orden).
 * - Rutas: en el grafo ponderado por horas, Dijkstra deja listos los
 *   aeropuertos del más cercano al más lejano y marca la ruta a Madrid;
 *   después se cierra la ruta directa y Dijkstra encuentra otra, con escala.
 * - Pista: en el árbol de segmentos de los cupos libres, la búsqueda de la
 *   primera franja con cupo baja de la raíz hasta su hoja.
 * - Asientos: la matriz del avión gana una fila al final y después la pierde.
 * - Migración: la fila (una cola) avanza hacia la ventanilla, y los objetos
 *   pasan de la maleta a la mesa y de vuelta (dos pilas: el último que entra
 *   es el primero que sale).
 * - Abordaje: cada pasajero entra a la cola de su prioridad, y siempre sale el
 *   del frente de la cola más prioritaria que tenga a alguien.
 * - Vuelo: en la cola circular del radar, los obstáculos entran por el final y
 *   salen por el frente, y los dos van dando la vuelta al arreglo.
 *
 * Abajo, el árbol de la historia: las jornadas una detrás de otra y los
 * finales en que termina. Se arma con los datos de Historia (cuántas jornadas
 * hay, la muestra de cada una y los finales con su condición), así que si la
 * historia cambia, el árbol cambia solo. Mientras se juega marca el camino: lo
 * jugado en verde, la jornada actual en azul y, punteado, el final al que se
 * va encaminando el jugador.
 *
 * Las animaciones solo dependen del reloj, y el reloj solo corre mientras la
 * pantalla se ve.
 */
class LienzoInicio extends PanelLienzo {

    private static final int MARGEN = 20;
    private static final int SEPARACION = 28;       // entre una tarjeta y la siguiente, con la flecha
    private static final int ALTO_TARJETA = 190;
    private static final int ENTRE_FILAS = 14;
    private static final int POR_FILA = 4;          // las ocho tarjetas van en dos filas de cuatro
    private static final int ALTO_ARBOL = 230;      // como mínimo
    private static final int ALTO_ANIMACION = 134;  // el alto para el que están pensadas las animaciones
    private static final int ANCHO_FINAL = 172;
    private static final int ALTO_FINAL = 44;
    private static final int RADIO_JORNADA = 24;
    private static final int ANCHO_BASE = 1100;        // todo está pensado para este ancho...
    private static final double ESCALA_MAXIMA = 1.6;   // ...y en pantallas grandes crece hasta esto
    private static final int ANCHO_MAXIMO = 1300;      // si aun así sobra ancho, se centra

    private static final String[] ETAPAS = {"Destinos", "Índice", "Rutas", "Pista", "Asientos", "Migración", "Abordaje",
        "Vuelo"};
    private static final String[] ESTRUCTURAS = {"Árbol n-ario", "Árbol AVL", "Grafo ponderado", "Árbol de segmentos",
        "Matriz dinámica", "Cola + pila", "Cola con prioridad", "Cola circular"};

    /** El grafo de la animación de rutas: los aeropuertos, dónde van (de 0 a 1) y las rutas con sus horas. */
    private static final String[] AEROPUERTOS_GRAFO = {"BOG", "MIA", "BCN", "MAD"};
    private static final double[][] POSICIONES_GRAFO = {{0.08, 0.80}, {0.36, 0.16}, {0.86, 0.14}, {0.92, 0.72}};
    private static final double[][] RUTAS_GRAFO = {{0, 3, 9.4}, {0, 2, 10.1}, {2, 3, 0.6}, {0, 1, 2.9}, {1, 3, 8.4}};
    /** Dijkstra con todas abiertas y con la ruta directa (la primera) cerrada; la escala suma 1 h. */
    private static final Caminos<Integer> ABIERTAS = dijkstraInicio(false);
    private static final Caminos<Integer> SIN_DIRECTA = dijkstraInicio(true);

    /** El guion de la cola circular del vuelo: true entra uno por el final, false sale el del frente. */
    private static final boolean[] EVENTOS_VUELO = {true, true, true, false, true, true, false, false, true, true, true,
        false, false, false, true, false, false, false};

    /** Los cupos libres de las ocho franjas de la animación de la pista (0 = llena)... */
    private static final int[] CUPOS_INICIO = {2, 0, 0, 1, 0, 4, 0, 3};
    /** ...el árbol de máximos sobre ellos (el de verdad)... */
    private static final ArbolSegmentos ARBOL_INICIO = ArbolSegmentos.deMaximos(CUPOS_INICIO);
    /** ...y desde qué franja se pide salir en cada vuelta (todas llenas: hay que buscar el primer cupo). */
    private static final int[] PEDIDAS_INICIO = {1, 4, 6, 2};
    /** El ancho para el que están pensadas las animaciones (en tarjetas más angostas se achican). */
    private static final int ANCHO_ANIMACION = 210;

    /** El árbol de la animación de destinos: la raíz tiene estos países... */
    private static final String[] PAISES_INICIO = {"Colombia", "México", "España"};
    /** ...y cada país, estos aeropuertos (cada uno tiene los que necesite: el árbol es n-ario). */
    private static final String[][] AEROPUERTOS_INICIO = {{"MDE", "CTG", "CLO"}, {"MEX", "CUN"}, {"MAD", "BCN"}};
    /** Qué aeropuerto busca cada vuelta de la animación: {país, aeropuerto}. */
    private static final int[][] BUSCADOS = {{2, 0}, {0, 2}, {1, 1}, {0, 1}};

    /** El guion del abordaje: k > 0 llega alguien de prioridad k, 0 sale uno, -1 pausa. Termina con la sala vacía. */
    private static final int[] EVENTOS_ABORDAJE = {3, 2, 3, 1, 0, 3, 0, 2, 0, 0, 0, 0, -1};

    private final Historia historia;
    private final Timer reloj = new Timer(33, e -> repaint());

    LienzoInicio(Historia historia) {
        super("");
        this.historia = historia;
        // El reloj solo corre mientras la pantalla se ve
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    reloj.start();
                } else {
                    reloj.stop();
                }
            }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(2 * MARGEN + POR_FILA * 190 + (POR_FILA - 1) * SEPARACION, altoContenido());
    }

    /** Dónde empieza el árbol de la historia: debajo de las dos filas de tarjetas. */
    private static int yArbol() {
        int filas = (ETAPAS.length + POR_FILA - 1) / POR_FILA;
        return MARGEN + filas * ALTO_TARJETA + (filas - 1) * ENTRE_FILAS + 18;
    }

    /** El alto de todo lo que se dibuja (las tarjetas y el árbol), sin agrandar. */
    private static int altoContenido() {
        return yArbol() + ALTO_ARBOL + MARGEN;
    }

    /**
     * Cuánto se agranda (o se achica) todo para que quepa entero, porque la
     * pantalla de inicio no tiene barras de desplazamiento: crece con el ancho
     * desde ANCHO_BASE hasta ESCALA_MAXIMA, pero nunca más de lo que cabe a lo
     * alto (en una pantalla ancha y baja, el alto es el que manda), y si el
     * lienzo es más bajo que el contenido, se achica.
     */
    private double escala() {
        double porAncho = Math.max(1, getWidth() / (double) ANCHO_BASE);
        double porAlto = getHeight() / (double) altoContenido();
        return Math.max(0.5, Math.min(ESCALA_MAXIMA, Math.min(porAncho, porAlto)));
    }

    /** Ancho de lo que se dibuja, ya agrandado: el del lienzo, sin pasar de ANCHO_MAXIMO (si sobra, se centra). */
    private int anchoEscena() {
        return (int) Math.min(getWidth() / escala(), ANCHO_MAXIMO);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        long t = System.currentTimeMillis();
        double f = escala();
        g2.scale(f, f);
        g2.translate((getWidth() / f - anchoEscena()) / 2, 0);
        int altoEscena = (int) (getHeight() / f);
        int ancho = (anchoEscena() - 2 * MARGEN - (POR_FILA - 1) * SEPARACION) / POR_FILA;
        for (int i = 0; i < ETAPAS.length; i++) {
            // La última fila puede tener menos tarjetas: va centrada
            int enSuFila = Math.min(POR_FILA, ETAPAS.length - (i / POR_FILA) * POR_FILA);
            int sangria = (POR_FILA - enSuFila) * (ancho + SEPARACION) / 2;
            int x = MARGEN + sangria + (i % POR_FILA) * (ancho + SEPARACION);
            int yTarjeta = MARGEN + (i / POR_FILA) * (ALTO_TARJETA + ENTRE_FILAS);
            dibujarTarjeta(g2, x, yTarjeta, ancho, ALTO_TARJETA, i + 1, ETAPAS[i], ESTRUCTURAS[i]);
            // Cada animación está pensada para ANCHO_ANIMACION × ALTO_ANIMACION: si no cabe, se achica
            int aw = ancho - 28;
            int ah = ALTO_TARJETA - 46 - 34;
            double escala = Math.min(1.0, Math.min(aw / (double) ANCHO_ANIMACION, ah / (double) ALTO_ANIMACION));
            AffineTransform antes = g2.getTransform();
            g2.translate(x + 14, yTarjeta + 46);
            g2.scale(escala, escala);
            int w = (int) Math.round(aw / escala);
            int h = (int) Math.round(ah / escala);
            switch (i) {
                case 0 -> animarDestinos(g2, 0, 0, w, h, t);
                case 1 -> animarIndice(g2, 0, 0, w, h, t);
                case 2 -> animarRutas(g2, 0, 0, w, h, t);
                case 3 -> animarPista(g2, 0, 0, w, h, t);
                case 4 -> animarAsientos(g2, 0, 0, w, h, t);
                case 5 -> animarMigracion(g2, 0, 0, w, h, t);
                case 6 -> animarAbordaje(g2, 0, 0, w, h, t);
                default -> animarVuelo(g2, 0, 0, w, h, t);
            }
            g2.setTransform(antes);
            if (i % POR_FILA < POR_FILA - 1 && i < ETAPAS.length - 1) {
                int y = yTarjeta + ALTO_TARJETA / 2;
                dibujarFlecha(g2, x + ancho + 5, y, x + ancho + SEPARACION - 5, y);
            }
        }
        dibujarArbol(g2, MARGEN, yArbol(), anchoEscena() - 2 * MARGEN, Math.max(ALTO_ARBOL, altoEscena - yArbol() - MARGEN), t);
    }

    /** Tarjeta blanca con el número y el nombre de la etapa arriba y su estructura abajo. */
    private void dibujarTarjeta(Graphics2D g2, int x, int y, int ancho, int alto, int numero, String nombre,
            String estructura) {
        if (!Sprites.marco(g2, "ui/tarjeta", x, y, ancho, alto)) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, ancho, alto, 12, 12);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, y, ancho, alto, 12, 12);
        }
        if (!Sprites.imagen(g2, "comun/nodo", x + 14, y + 12, 24, 24)) {
            g2.setColor(Tema.PRIMARIO);
            g2.fillOval(x + 14, y + 12, 24, 24);
        }
        g2.setColor(Tema.TEXTO_SOBRE_COLOR);
        g2.setFont(Tema.NEGRITA);
        dibujarTextoCentrado(g2, String.valueOf(numero), x + 26, y + 24);
        g2.setColor(Tema.TEXTO);
        g2.drawString(nombre, x + 46, y + 29);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, estructura, x + ancho / 2, y + alto - 18);
    }

    // --- Destinos: árbol n-ario; cada búsqueda baja de la raíz al país y del país al aeropuerto (2,6 s) ---

    private void animarDestinos(Graphics2D g2, int x, int y, int w, int h, long t) {
        long ciclo = 2600;
        long paso = 420;
        int vuelta = (int) ((t / ciclo) % BUSCADOS.length);
        int paisBuscado = BUSCADOS[vuelta][0];
        int aeropuertoBuscado = BUSCADOS[vuelta][1];
        long enCiclo = t % ciclo;
        int vistos = (int) Math.min(3, enCiclo / paso + 1);   // del camino raíz → país → aeropuerto
        boolean llego = enCiclo >= 3 * paso;

        // La raíz arriba, los países debajo y, debajo de cada país, sus aeropuertos: cada aeropuerto
        // tiene el mismo espacio, y cada país va centrado sobre los suyos
        int xRaiz = x + w / 2;
        int yRaiz = y + 16;
        int yPais = y + 60;
        int yAeropuerto = y + 108;
        int hojas = 0;
        for (String[] hijos : AEROPUERTOS_INICIO) {
            hojas += hijos.length;
        }
        double espacio = w / (double) hojas;
        int[] primeraHoja = new int[PAISES_INICIO.length];
        for (int p = 1; p < PAISES_INICIO.length; p++) {
            primeraHoja[p] = primeraHoja[p - 1] + AEROPUERTOS_INICIO[p - 1].length;
        }
        Stroke anterior = g2.getStroke();
        for (int p = 0; p < PAISES_INICIO.length; p++) {
            int xPais = xPais(x, espacio, primeraHoja[p], AEROPUERTOS_INICIO[p].length);
            boolean ramaVista = p == paisBuscado && vistos >= 2;
            g2.setStroke(new BasicStroke(ramaVista ? 3f : 1.5f));
            g2.setColor(ramaVista ? Tema.ADVERTENCIA : Tema.BORDE);
            g2.drawLine(xRaiz, yRaiz, xPais, yPais);
            String[] hijos = AEROPUERTOS_INICIO[p];
            for (int a = 0; a < hijos.length; a++) {
                int xa = (int) Math.round(x + (primeraHoja[p] + a + 0.5) * espacio);
                boolean hojaVista = ramaVista && a == aeropuertoBuscado && vistos >= 3;
                g2.setStroke(new BasicStroke(hojaVista ? 3f : 1.5f));
                g2.setColor(hojaVista ? Tema.ADVERTENCIA : Tema.BORDE);
                g2.drawLine(xPais, yPais, xa, yAeropuerto);
            }
        }
        g2.setStroke(anterior);

        // La raíz
        boolean raizActual = vistos == 1;
        dibujarCaja(g2, xRaiz - 32, yRaiz - 10, 64, 20, "Destinos", raizActual ? Tema.ADVERTENCIA : Tema.MENU_FONDO,
                Tema.PEQUENA_NEGRITA);
        // Los países y sus aeropuertos
        for (int p = 0; p < PAISES_INICIO.length; p++) {
            int xPais = xPais(x, espacio, primeraHoja[p], AEROPUERTOS_INICIO[p].length);
            int anchoCaja = (int) Math.min(64, AEROPUERTOS_INICIO[p].length * espacio - 4);
            boolean paisActual = p == paisBuscado && vistos == 2;
            dibujarCaja(g2, xPais - anchoCaja / 2, yPais - 10, anchoCaja, 20, PAISES_INICIO[p],
                    paisActual ? Tema.ADVERTENCIA : p == paisBuscado && vistos > 2 ? Tema.MENU_SELECCION : Tema.PRIMARIO,
                    Tema.PEQUENA_NEGRITA);
            String[] hijos = AEROPUERTOS_INICIO[p];
            for (int a = 0; a < hijos.length; a++) {
                int xa = (int) Math.round(x + (primeraHoja[p] + a + 0.5) * espacio);
                boolean esElBuscado = p == paisBuscado && a == aeropuertoBuscado && vistos >= 3;
                Color fondo = esElBuscado ? (llego ? Tema.EXITO : Tema.ADVERTENCIA) : Tema.PANEL;
                g2.setColor(fondo);
                g2.fillOval(xa - 12, yAeropuerto - 12, 24, 24);
                g2.setStroke(new BasicStroke(1.5f));
                g2.setColor(esElBuscado ? fondo : Tema.BORDE);
                g2.drawOval(xa - 12, yAeropuerto - 12, 24, 24);
                g2.setStroke(anterior);
                g2.setFont(Tema.PEQUENA_NEGRITA);
                g2.setColor(esElBuscado ? Color.WHITE : Tema.TEXTO);
                dibujarTextoCentrado(g2, hijos[a], xa, yAeropuerto);
            }
        }
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("¿" + AEROPUERTOS_INICIO[paisBuscado][aeropuertoBuscado] + "?", x, y + 6);
    }

    /** x de un país: el centro del espacio de sus aeropuertos. */
    private static int xPais(int x, double espacio, int primeraHoja, int cuantas) {
        return (int) Math.round(x + (primeraHoja + cuantas / 2.0) * espacio);
    }

    // --- Rutas: grafo ponderado; Dijkstra marca la ruta, se cierra la directa y sale otra (8 s) ---

    /** El grafo de la animación, armado con el Grafo de verdad, y Dijkstra desde BOG. */
    private static Caminos<Integer> dijkstraInicio(boolean sinDirecta) {
        Grafo<Integer> g = new Grafo<>();
        for (int i = 0; i < AEROPUERTOS_GRAFO.length; i++) {
            g.agregarVertice(i);
        }
        for (double[] r : RUTAS_GRAFO) {
            g.agregarArista((int) r[0], (int) r[1], r[2]);
        }
        if (sinDirecta) {
            g.cerrar((int) RUTAS_GRAFO[0][0], (int) RUTAS_GRAFO[0][1]);
        }
        return g.dijkstra(0, 1.0);
    }

    private void animarRutas(Graphics2D g2, int x, int y, int w, int h, long t) {
        long ciclo = 8000;
        long enCiclo = t % ciclo;
        boolean cerrada = enCiclo >= 3600;
        Caminos<Integer> caminos = cerrada ? SIN_DIRECTA : ABIERTAS;
        long desde = cerrada ? 4400 : 0;                 // cuándo empieza este Dijkstra
        long paso = 520;
        int listos = enCiclo < desde ? 0 : (int) Math.min(AEROPUERTOS_GRAFO.length, (enCiclo - desde) / paso + 1);
        boolean conRuta = enCiclo >= desde + AEROPUERTOS_GRAFO.length * paso;
        Arreglo<Integer> orden = caminos.orden();
        Arreglo<Integer> ruta = caminos.camino(3);

        int[] px = new int[AEROPUERTOS_GRAFO.length];
        int[] py = new int[AEROPUERTOS_GRAFO.length];
        for (int i = 0; i < px.length; i++) {
            px[i] = x + 14 + (int) Math.round(POSICIONES_GRAFO[i][0] * (w - 28));
            py[i] = y + 14 + (int) Math.round(POSICIONES_GRAFO[i][1] * (h - 28));
        }
        Stroke anterior = g2.getStroke();
        for (int k = 0; k < RUTAS_GRAFO.length; k++) {
            int a = (int) RUTAS_GRAFO[k][0];
            int b = (int) RUTAS_GRAFO[k][1];
            boolean esLaCerrada = k == 0 && cerrada;
            boolean enRuta = conRuta && seguidos(ruta, a, b);
            if (esLaCerrada) {
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[] {4, 3}, 0));
                g2.setColor(Tema.PELIGRO);
            } else {
                g2.setStroke(new BasicStroke(enRuta ? 3.2f : 1.5f));
                g2.setColor(enRuta ? Tema.ADVERTENCIA : Tema.BORDE);
            }
            g2.drawLine(px[a], py[a], px[b], py[b]);
            g2.setStroke(anterior);
            int mx = (px[a] + px[b]) / 2;
            int my = (py[a] + py[b]) / 2;
            if (esLaCerrada) {
                g2.setColor(Tema.PANEL);
                g2.fillOval(mx - 7, my - 7, 14, 14);
                g2.setColor(Tema.PELIGRO);
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(mx - 3, my - 3, mx + 3, my + 3);
                g2.drawLine(mx - 3, my + 3, mx + 3, my - 3);
                g2.setStroke(anterior);
            } else if (k != 2) { // BCN–MAD es muy corta: su peso no cabe
                g2.setFont(Tema.DIMINUTA);
                g2.setColor(enRuta ? Tema.ADVERTENCIA : Tema.TEXTO_SUAVE);
                dibujarTextoCentrado(g2, Dinero.decimal(RUTAS_GRAFO[k][2]), mx, my - 7);
            }
        }
        for (int i = 0; i < px.length; i++) {
            int lugar = posicion(orden, i);
            boolean listo = lugar >= 0 && lugar < listos;
            boolean actual = lugar == listos - 1 && !conRuta;
            Color fondo = i == 0 ? Tema.PRIMARIO : actual ? Tema.ADVERTENCIA : listo ? Tema.EXITO : Tema.PANEL;
            g2.setColor(fondo);
            g2.fillOval(px[i] - 13, py[i] - 13, 26, 26);
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(i == 0 || listo || actual ? fondo : Tema.BORDE);
            g2.drawOval(px[i] - 13, py[i] - 13, 26, 26);
            g2.setStroke(anterior);
            g2.setFont(Tema.DIMINUTA);
            g2.setColor(i == 0 || listo || actual ? Color.WHITE : Tema.TEXTO);
            dibujarTextoCentrado(g2, AEROPUERTOS_GRAFO[i], px[i], py[i]);
            if (listo) {
                g2.setColor(Tema.TEXTO_SUAVE);
                // Las horas, debajo del nodo (arriba si el nodo está en la mitad de arriba, para no tapar los pesos)
                int yHoras = POSICIONES_GRAFO[i][1] < 0.5 ? py[i] - 20 : py[i] + 21;
                dibujarTextoCentrado(g2, Dinero.decimal(caminos.distancia(i)) + " h", px[i], yHoras);
            }
        }
        g2.setFont(Tema.PEQUENA);
        g2.setColor(cerrada && enCiclo < desde ? Tema.PELIGRO : Tema.TEXTO_SUAVE);
        String texto = cerrada && enCiclo < desde ? "¡Cerrada BOG–MAD!" : conRuta ? "BOG → MAD: "
                + Dinero.decimal(caminos.distancia(3)) + " h" : "Dijkstra…";
        g2.drawString(texto, x + w / 2 - g2.getFontMetrics().stringWidth(texto) / 2, y + h - 2);
    }

    /** Si a y b van seguidos en el camino (en cualquier orden). */
    private static boolean seguidos(Arreglo<Integer> camino, int a, int b) {
        for (int k = 1; k < camino.longitud(); k++) {
            int u = camino.obtener(k - 1);
            int v = camino.obtener(k);
            if (u == a && v == b || u == b && v == a) {
                return true;
            }
        }
        return false;
    }

    // --- Índice: AVL; tres destinos en orden forman una lista y una rotación la equilibra (6 s) ---

    private void animarIndice(Graphics2D g2, int x, int y, int w, int h, long t) {
        String[] codigos = {"BCN", "CLO", "LIM"};
        long p = t % 6000;
        int visibles = p < 900 ? 1 : p < 1800 ? 2 : 3;
        double u = suave(entre0y1((p - 3000) / 700.0));   // la rotación: de la lista al árbol equilibrado
        boolean rotado = u >= 0.5;
        double alfa = p > 5600 ? 1 - (p - 5600) / 400.0 : 1;
        // Cada uno va en su columna (el orden alfabético, que la rotación no cambia) y solo cambia de nivel
        int[] nivelLista = {0, 1, 2};
        int[] nivelEquilibrado = {1, 0, 1};
        int columna = 58;
        int x0 = x + w / 2 - columna;
        int y0 = y + 22;
        int nivel = 40;
        double[] cx = new double[3];
        double[] cy = new double[3];
        for (int i = 0; i < 3; i++) {
            cx[i] = x0 + i * columna;
            cy[i] = y0 + (nivelLista[i] + u * (nivelEquilibrado[i] - nivelLista[i])) * nivel;
        }
        int[] factores = visibles < 3 ? new int[] {-(visibles - 1), 0, 0} : rotado ? new int[] {0, 0, 0} : new int[] {-2, -1, 0};

        Composite antes = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, alfa)));
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Tema.TEXTO_SUAVE);
        // Antes de rotar: BCN → CLO → LIM; después, CLO es el padre de los dos
        int[][] ramas = rotado ? new int[][] {{1, 0}, {1, 2}} : new int[][] {{0, 1}, {1, 2}};
        for (int[] r : ramas) {
            if (r[0] < visibles && r[1] < visibles) {
                g2.drawLine((int) cx[r[0]], (int) cy[r[0]], (int) cx[r[1]], (int) cy[r[1]]);
            }
        }
        g2.setStroke(anterior);
        for (int i = 0; i < visibles; i++) {
            boolean malo = Math.abs(factores[i]) > 1;
            int r = 15;
            g2.setColor(malo ? Tema.PELIGRO : rotado ? Tema.EXITO : Tema.PANEL);
            g2.fillOval((int) cx[i] - r, (int) cy[i] - r, 2 * r, 2 * r);
            g2.setColor(malo ? Tema.PELIGRO : rotado ? Tema.EXITO : Tema.PRIMARIO);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval((int) cx[i] - r, (int) cy[i] - r, 2 * r, 2 * r);
            g2.setStroke(anterior);
            g2.setFont(Tema.PEQUENA_NEGRITA);
            g2.setColor(malo || rotado ? Color.WHITE : Tema.TEXTO);
            dibujarTextoCentrado(g2, codigos[i], (int) cx[i], (int) cy[i]);
            g2.setFont(Tema.DIMINUTA);
            g2.setColor(malo ? Tema.PELIGRO : Tema.TEXTO_SUAVE);
            g2.drawString(String.valueOf(factores[i]), (int) cx[i] + r - 2, (int) cy[i] - r + 2);
        }
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        String texto = visibles < 3 ? "llegan en orden alfabético..."
                : p < 3000 ? "...y queda como una lista: −2"
                : p < 3700 ? "rotación simple a la izquierda" : "equilibrado: altura 2";
        dibujarTextoCentrado(g2, texto, x + w / 2, y + h - 10);
        g2.setComposite(antes);
    }

    // --- Pista: árbol de segmentos; la primera franja con cupo, bajando de la raíz (5 s) ---

    private void animarPista(Graphics2D g2, int x, int y, int w, int h, long t) {
        int vuelta = (int) ((t / 5000) % PEDIDAS_INICIO.length);
        long p = t % 5000;
        int pedida = PEDIDAS_INICIO[vuelta];
        int salida = ARBOL_INICIO.primeroDesde(pedida, libres -> libres > 0);
        Arreglo<Integer> camino = ARBOL_INICIO.caminoDe(salida);
        int vistos = (int) Math.min(camino.longitud(), Math.max(0, (p - 600) / 380 + 1));
        boolean llego = p >= 600 + camino.longitud() * 380L;

        int n = CUPOS_INICIO.length;
        int anchoTotal = Math.min(w - 10, 8 * 34);
        int x0 = x + (w - anchoTotal) / 2;
        double franja = anchoTotal / (double) n;
        int base = y + 50;
        // Las barras: lo ocupado de cada franja (en rojo las llenas)
        for (int i = 0; i < n; i++) {
            int ocupado = 4 - Math.min(4, CUPOS_INICIO[i]);
            int alto = 8 + ocupado * 8;
            int bx = (int) Math.round(x0 + i * franja) + 2;
            g2.setColor(CUPOS_INICIO[i] == 0 ? Tema.PELIGRO : Tema.PRIMARIO);
            g2.fillRect(bx, base - alto, (int) franja - 4, alto);
        }
        g2.setColor(Tema.TEXTO);
        g2.drawLine(x0, base, x0 + anchoTotal, base);
        // La hora pedida y, al terminar la búsqueda, la de salida
        int xPedida = (int) Math.round(x0 + (pedida + 0.5) * franja);
        g2.setColor(Tema.ADVERTENCIA);
        g2.fillPolygon(new int[] {xPedida - 5, xPedida + 5, xPedida}, new int[] {base + 10, base + 10, base + 3}, 3);
        if (llego) {
            int xSalida = (int) Math.round(x0 + (salida + 0.5) * franja);
            g2.setColor(Tema.EXITO);
            g2.fillPolygon(new int[] {xSalida - 5, xSalida + 5, xSalida}, new int[] {base + 10, base + 10, base + 3}, 3);
        }
        // El árbol: cada nodo, una caja tan ancha como su rango, con el mayor cupo libre
        int alto = 15;
        int yArbol = base + 16;
        for (int k = 1; k < 2 * n; k++) {
            int nivel = 31 - Integer.numberOfLeadingZeros(k);
            int bx = (int) Math.round(x0 + ARBOL_INICIO.desdeDe(k) * franja);
            int bw = (int) Math.round((ARBOL_INICIO.hastaDe(k) - ARBOL_INICIO.desdeDe(k) + 1) * franja);
            int by = yArbol + nivel * (alto + 3);
            boolean enCamino = posicion(camino, k) >= 0 && posicion(camino, k) < vistos;
            int valor = ARBOL_INICIO.valorDe(k);
            Color fondo = enCamino ? Tema.EXITO : valor == 0 ? Tema.PELIGRO : Tema.PANEL;
            g2.setColor(fondo);
            g2.fillRoundRect(bx + 1, by, bw - 2, alto, 5, 5);
            g2.setColor(enCamino ? Tema.EXITO : Tema.BORDE);
            g2.drawRoundRect(bx + 1, by, bw - 2, alto, 5, 5);
            g2.setFont(Tema.DIMINUTA);
            g2.setColor(fondo == Tema.PANEL ? Tema.TEXTO : Color.WHITE);
            dibujarTextoCentrado(g2, String.valueOf(valor), bx + bw / 2, by + alto / 2);
        }
    }

    private static int posicion(Arreglo<Integer> lista, int k) {
        for (int i = 0; i < lista.longitud(); i++) {
            if (lista.obtener(i) == k) {
                return i;
            }
        }
        return -1;
    }

    // --- Vuelo: cola circular; entran por el final y salen por el frente, dando la vuelta (un paso cada 0,6 s) ---

    private void animarVuelo(Graphics2D g2, int x, int y, int w, int h, long t) {
        int capacidad = 6;
        int paso = (int) ((t / 600) % (EVENTOS_VUELO.length + 2));   // dos pasos de pausa al final, con la cola vacía
        // Se repite el guion hasta este paso sobre una cola circular de verdad
        ColaCircular<Integer> cola = new ColaCircular<>(capacidad);
        int numero = 0;
        for (int k = 0; k < Math.min(paso, EVENTOS_VUELO.length); k++) {
            if (EVENTOS_VUELO[k]) {
                cola.encolar(++numero);
            } else {
                cola.desencolar();
            }
        }
        int cx = x + w / 2;
        int cy = y + h / 2 - 16;
        int radio = 36;
        Stroke anterior = g2.getStroke();
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Tema.BORDE);
        g2.drawOval(cx - radio, cy - radio, 2 * radio, 2 * radio);
        g2.setStroke(anterior);
        for (int k = 0; k < capacidad; k++) {
            double angulo = -Math.PI / 2 + k * 2 * Math.PI / capacidad;
            int nx = cx + (int) Math.round(radio * Math.cos(angulo));
            int ny = cy + (int) Math.round(radio * Math.sin(angulo));
            Integer dato = cola.enCasilla(k);
            boolean esFrente = dato != null && k == cola.casillaFrente();
            g2.setColor(dato == null ? Tema.CUADRICULA : esFrente ? Tema.ADVERTENCIA : Tema.PRIMARIO);
            g2.fillOval(nx - 12, ny - 12, 24, 24);
            g2.setColor(Tema.BORDE);
            g2.drawOval(nx - 12, ny - 12, 24, 24);
            if (dato != null) {
                g2.setFont(Tema.PEQUENA_NEGRITA);
                g2.setColor(Color.WHITE);
                dibujarTextoCentrado(g2, String.valueOf(dato), nx, ny);
            }
            boolean frente = k == cola.casillaFrente();
            boolean fin = k == cola.casillaFinal();
            if (frente || fin) {
                int ex = cx + (int) Math.round((radio + 30) * Math.cos(angulo));
                int ey = cy + (int) Math.round((radio + 20) * Math.sin(angulo));
                g2.setFont(Tema.DIMINUTA);
                g2.setColor(frente ? Tema.ADVERTENCIA : Tema.EXITO);
                dibujarTextoCentrado(g2, frente && fin ? (cola.esVacia() ? "frente = final" : "llena") : frente ? "frente" : "final",
                        ex, ey);
            }
        }
        g2.setFont(Tema.PEQUENA_NEGRITA);
        g2.setColor(Tema.TEXTO);
        dibujarTextoCentrado(g2, cola.longitud() + "/" + capacidad, cx, cy);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        boolean entra = paso >= 1 && paso <= EVENTOS_VUELO.length && EVENTOS_VUELO[paso - 1];
        String texto = paso == 0 || paso > EVENTOS_VUELO.length ? "el radar del vuelo"
                : entra ? "entra por el final" : "sale por el frente";
        dibujarTextoCentrado(g2, texto, x + w / 2, y + h - 2);
    }

    // --- Asientos: la matriz gana una fila y la pierde (ciclo de 4 s) ---

    private void animarAsientos(Graphics2D g2, int x, int y, int w, int h, long t) {
        int lado = 16;
        int paso = 18;                       // de una fila a la siguiente
        int anchoFila = 6 * lado + 4 * 4 + 12;  // tres asientos, pasillo, tres asientos
        int x0 = x + (w - anchoFila) / 2 - 10;
        int y0 = y + (h - 5 * paso) / 2;
        for (int fila = 0; fila < 4; fila++) {
            dibujarFilaAsientos(g2, x0, y0 + fila * paso, lado, colorDeFila(fila));
        }

        // La quinta fila aparece desde abajo, se queda un rato y se va
        double p = (t % 4000) / 4000.0;
        double alfa;
        double desplazamiento = 0;
        if (p < 0.12) {
            alfa = 0;
        } else if (p < 0.32) {
            alfa = (p - 0.12) / 0.2;
            desplazamiento = (1 - alfa) * 10;
        } else if (p < 0.70) {
            alfa = 1;
        } else if (p < 0.86) {
            alfa = 1 - (p - 0.70) / 0.16;
        } else {
            alfa = 0;
        }
        if (alfa > 0) {
            Composite anterior = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alfa));
            int yNueva = y0 + 4 * paso + (int) Math.round(desplazamiento);
            dibujarFilaAsientos(g2, x0, yNueva, lado, colorDeFila(4));
            boolean entra = p < 0.70;
            g2.setColor(entra ? Tema.EXITO : Tema.PELIGRO);
            g2.fillOval(x0 + anchoFila + 8, yNueva - 2, 16, 16);
            g2.setColor(Color.WHITE);
            g2.setFont(Tema.NEGRITA);
            dibujarTextoCentrado(g2, entra ? "+" : "−", x0 + anchoFila + 16, yNueva + 6);
            g2.setComposite(anterior);
        }
    }

    /** Seis asientos con un pasillo en medio, del color de su zona. */
    private static void dibujarFilaAsientos(Graphics2D g2, int x, int y, int lado, Color color) {
        g2.setColor(color);
        for (int j = 0; j < 6; j++) {
            int xa = x + j * (lado + 4) + (j >= 3 ? 8 : 0);
            g2.fillRoundRect(xa, y, lado, lado - 4, 5, 5);
        }
    }

    /** Adelante lujo, luego asistencia y el resto económica, como en Asientos. */
    private static Color colorDeFila(int fila) {
        Grupo zona = fila == 0 ? Grupo.LUJO : fila == 1 ? Grupo.ASISTENCIA : Grupo.ECONOMICA;
        return LienzoAbordaje.colorDe(zona);
    }

    // --- Migración: la fila avanza (cola) y la maleta pasa a la mesa y vuelve (pilas) ---

    private void animarMigracion(Graphics2D g2, int x, int y, int w, int h, long t) {
        int cy = y + h / 2 - 8;
        int d = 18;
        int paso = 22;

        // La ventanilla y la fila: cada 1,8 s el primero entra a la ventanilla y llega otro al final
        g2.setColor(Tema.MENU_SELECCION);
        g2.fillRoundRect(x, cy - 22, 20, 44, 8, 8);
        long ciclo = 1800;
        long vuelta = t / ciclo;
        double s = suave(entre0y1((t % ciclo) / (double) ciclo / 0.4));
        int xFrente = x + 20 + 8 + d / 2;
        Composite anterior = g2.getComposite();
        for (int k = 0; k < 5; k++) {
            double alfa = k == 0 ? 1 - s : k == 4 ? s : 1;   // el primero se va, el último llega
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alfa));
            dibujarAvatar(g2, (int) Math.round(xFrente + (k - s) * paso), cy, d, colorDePersona(vuelta + k));
        }
        g2.setComposite(anterior);

        // La maleta y la mesa: tres pasos de la maleta a la mesa y tres de vuelta (1,3 s cada uno)
        int anchoObjeto = 28;
        int yBase = cy + 26;                         // las pilas quedan a la altura de la fila
        int xMesa = x + w - anchoObjeto - 4;
        int xMaleta = xMesa - anchoObjeto - 22;
        int[] maleta = {0, 1, 2};   // de abajo hacia arriba
        int enMaleta = 3;
        int[] mesa = new int[3];
        int enMesa = 0;
        long cicloPila = 1300;
        int pasoPila = (int) ((t / cicloPila) % 6);
        for (int i = 0; i < pasoPila; i++) {
            if (i < 3) {
                mesa[enMesa++] = maleta[--enMaleta];
            } else {
                maleta[enMaleta++] = mesa[--enMesa];
            }
        }
        boolean saca = pasoPila < 3;
        int moviendo = saca ? maleta[--enMaleta] : mesa[--enMesa];   // la cima del origen
        dibujarPila(g2, xMaleta, yBase, anchoObjeto, maleta, enMaleta);
        dibujarPila(g2, xMesa, yBase, anchoObjeto, mesa, enMesa);

        double u = suave(entre0y1(((t % cicloPila) / (double) cicloPila - 0.15) / 0.6));
        double xDesde = saca ? xMaleta : xMesa;
        double xHasta = saca ? xMesa : xMaleta;
        double yDesde = yBase - (saca ? enMaleta + 1 : enMesa + 1) * 14;
        double yHasta = yBase - (saca ? enMesa + 1 : enMaleta + 1) * 14;
        int xo = (int) Math.round(xDesde + u * (xHasta - xDesde));
        int yo = (int) Math.round(yDesde + u * (yHasta - yDesde) - Math.sin(Math.PI * u) * 18); // en arco
        g2.setColor(colorDeObjeto(moviendo));
        g2.fillRoundRect(xo, yo, anchoObjeto, 11, 4, 4);

        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, "fila", xFrente + paso * 3 / 2, yBase + 14);
        dibujarTextoCentrado(g2, "maleta", xMaleta + anchoObjeto / 2, yBase + 14);
        dibujarTextoCentrado(g2, "mesa", xMesa + anchoObjeto / 2, yBase + 14);
    }

    /** Una pila de objetos sobre su base: el primero del arreglo es el de abajo. */
    private static void dibujarPila(Graphics2D g2, int x, int yBase, int ancho, int[] objetos, int cuantos) {
        g2.setColor(Tema.BORDE);
        g2.fillRect(x - 3, yBase, ancho + 6, 3);
        for (int i = 0; i < cuantos; i++) {
            g2.setColor(colorDeObjeto(objetos[i]));
            g2.fillRoundRect(x, yBase - (i + 1) * 14, ancho, 11, 4, 4);
        }
    }

    private static Color colorDeObjeto(int i) {
        Color[] colores = {Tema.EXITO, Tema.PRIMARIO, Tema.ADVERTENCIA};
        return colores[i % colores.length];
    }

    /** Las personas de la fila salen de colores distintos, como sus prioridades. */
    private static Color colorDePersona(long i) {
        Grupo[] grupos = {Grupo.ECONOMICA, Grupo.LUJO, Grupo.ECONOMICA, Grupo.ASISTENCIA, Grupo.ECONOMICA, Grupo.LUJO,
            Grupo.ECONOMICA};
        return LienzoAbordaje.colorDe(grupos[(int) (i % grupos.length)]);
    }

    // --- Abordaje: una cola por prioridad; sale el del frente de la más prioritaria ---

    private void animarAbordaje(Graphics2D g2, int x, int y, int w, int h, long t) {
        long duracion = 850;
        int evento = (int) ((t % (EVENTOS_ABORDAJE.length * duracion)) / duracion);
        double q = (t % duracion) / (double) duracion;

        // Cuántos hay en cada cola antes de este evento
        int[] enCola = new int[3];
        for (int i = 0; i < evento; i++) {
            aplicar(EVENTOS_ABORDAJE[i], enCola);
        }
        int ev = EVENTOS_ABORDAJE[evento];
        int sale = ev == 0 ? primeraConGente(enCola) : -1;

        int separacion = (h - 30) / 2;
        int xEntrada = x + 30;
        int xFrente = x + w - 46;
        int paso = 21;
        int xPuerta = x + w - 18;
        g2.setColor(Tema.MENU_FONDO);
        g2.fillRoundRect(xPuerta, y + 2, 12, 2 * separacion + 22, 6, 6);

        Composite anterior = g2.getComposite();
        for (int c = 0; c < 3; c++) {
            Grupo grupo = Grupo.values()[c];
            Color color = LienzoAbordaje.colorDe(grupo);
            int cy = y + 13 + c * separacion;
            g2.setColor(Tema.CUADRICULA);
            g2.fillRoundRect(xEntrada - 4, cy - 12, xFrente - xEntrada + 20, 24, 12, 12);
            // La prioridad de la cola (con un aro si de ahí sale el siguiente)
            if (c == sale) {
                g2.setColor(Tema.TEXTO);
                g2.fillOval(x - 2, cy - 11, 22, 22);
            }
            g2.setColor(color);
            g2.fillOval(x, cy - 9, 18, 18);
            g2.setColor(Color.WHITE);
            g2.setFont(Tema.PEQUENA);
            dibujarTextoCentrado(g2, String.valueOf(grupo.prioridad()), x + 9, cy);

            // Los que esperan; si sale uno de esta cola, los demás se corren hacia el frente
            double corrimiento = c == sale ? suave(entre0y1((q - 0.25) / 0.5)) : 0;
            for (int j = 0; j < enCola[c]; j++) {
                double puesto = j - corrimiento;
                if (c == sale && j == 0) {
                    // El del frente sale hacia la puerta del avión
                    double u = suave(entre0y1(q / 0.6));
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - u)));
                    dibujarAvatar(g2, (int) Math.round(xFrente + u * (xPuerta - xFrente)), cy, 18, color);
                    g2.setComposite(anterior);
                    continue;
                }
                dibujarAvatar(g2, (int) Math.round(xFrente - puesto * paso), cy, 18, color);
            }
            if (ev == grupo.prioridad()) {
                // El que llega entra por la izquierda y se pone al final de su cola
                double u = suave(entre0y1(q / 0.6));
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, u * 3)));
                double xFinal = xFrente - enCola[c] * paso;
                dibujarAvatar(g2, (int) Math.round(xEntrada + u * (xFinal - xEntrada)), cy, 18, color);
                g2.setComposite(anterior);
            }
        }
    }

    private static void aplicar(int evento, int[] enCola) {
        if (evento > 0) {
            enCola[evento - 1]++;
        } else if (evento == 0) {
            enCola[primeraConGente(enCola)]--;
        }
    }

    /** La cola más prioritaria que tiene a alguien (la de asistencia es la 0). */
    private static int primeraConGente(int[] enCola) {
        for (int c = 0; c < enCola.length; c++) {
            if (enCola[c] > 0) {
                return c;
            }
        }
        return -1;
    }

    // --- El árbol de la historia ---

    private void dibujarArbol(Graphics2D g2, int x, int y, int w, int h, long t) {
        if (!Sprites.marco(g2, "ui/tarjeta", x, y, w, h)) {
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, w, h, 12, 12);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, y, w, h, 12, 12);
        }
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Árbol de la historia", x + 16, y + 26);

        int cy = y + h / 2 + 10;
        double pulso = 0.5 + 0.5 * Math.sin(t / 280.0);
        boolean activa = historia.isActiva();
        boolean terminada = activa && historia.getEtapa() == Etapa.FINAL;

        // La raíz
        int xRaiz = x + 20;
        dibujarCaja(g2, xRaiz, cy - 16, 64, 32, "Inicio", Tema.MENU_FONDO);

        // Las jornadas, en fila
        int n = Historia.JORNADAS;
        int xFinales = x + w - 20 - ANCHO_FINAL;
        int xPrimera = xRaiz + 64 + 46 + RADIO_JORNADA;
        int xUltima = xFinales - 70 - RADIO_JORNADA;
        int separacion = n > 1 ? (xUltima - xPrimera) / (n - 1) : 0;
        int xAnterior = xRaiz + 64;
        boolean anteriorJugada = activa;
        for (int k = 1; k <= n; k++) {
            int cx = xPrimera + (k - 1) * separacion;
            int estado = estadoJornada(k);
            dibujarFlecha(g2, xAnterior + 6, cy, cx - RADIO_JORNADA - 6, cy,
                    anteriorJugada && estado > 0 ? Tema.EXITO : Tema.BORDE);
            dibujarJornada(g2, cx, cy, k, estado, pulso);
            xAnterior = cx + RADIO_JORNADA;
            anteriorJugada = estado == 2;
        }

        // Los finales, uno debajo de otro, todos salen de la última jornada
        Final[] finales = Final.values();
        Final alcanzado = terminada ? historia.getFinal() : null;
        Final probable = activa && !terminada ? historia.getFinalProbable() : null;
        int pasoFinal = ALTO_FINAL + 18;
        int yPrimero = cy - (finales.length - 1) * pasoFinal / 2;
        for (int i = 0; i < finales.length; i++) {
            Final f = finales[i];
            int yf = yPrimero + i * pasoFinal;
            dibujarFlecha(g2, xAnterior + 6, cy, xFinales - 6, yf, f == alcanzado ? Tema.EXITO : Tema.BORDE);
            dibujarFinal(g2, xFinales, yf - ALTO_FINAL / 2, f, alcanzado, f == probable, pulso);
        }
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, "según tus aciertos en migración", xFinales + ANCHO_FINAL / 2,
                yPrimero + (finales.length - 1) * pasoFinal + ALTO_FINAL / 2 + 14);
        if (!activa) {
            g2.drawString("Empieza la historia en la sección Historia.", x + 16, y + h - 14);
        }
    }

    /** 2 si la jornada ya se jugó, 1 si es la actual y 0 si falta (o si no se está jugando). */
    private int estadoJornada(int k) {
        if (!historia.isActiva()) {
            return 0;
        }
        int actual = historia.getNumero();
        Etapa etapa = historia.getEtapa();
        if (k < actual || (k == actual && (etapa == Etapa.BALANCE || etapa == Etapa.FINAL))) {
            return 2;
        }
        return k == actual ? 1 : 0;
    }

    /** Una jornada: su número en un círculo y, debajo, su muestra (y la etapa, si es la actual). */
    private void dibujarJornada(Graphics2D g2, int cx, int cy, int k, int estado, double pulso) {
        int r = RADIO_JORNADA;
        if (estado == 1) {
            // La actual late
            Composite anterior = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.15 + 0.25 * pulso)));
            g2.setColor(Tema.PRIMARIO);
            int halo = r + 5 + (int) Math.round(4 * pulso);
            g2.fillOval(cx - halo, cy - halo, 2 * halo, 2 * halo);
            g2.setComposite(anterior);
        }
        if (estado == 0) {
            g2.setColor(Tema.PANEL);
            g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g2.setColor(Tema.BORDE);
            Stroke anterior = g2.getStroke();
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
            g2.setStroke(anterior);
        } else {
            g2.setColor(estado == 2 ? Tema.EXITO : Tema.PRIMARIO);
            g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        }
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(estado == 0 ? Tema.TEXTO_SUAVE : Color.WHITE);
        dibujarTextoCentrado(g2, String.valueOf(k), cx, cy);

        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO);
        dibujarTextoCentrado(g2, "Jornada " + k, cx, cy + r + 14);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, "muestra " + historia.porcentajeMuestra(k) + " %", cx, cy + r + 29);
        if (estado == 1) {
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.PRIMARIO);
            dibujarTextoCentrado(g2, historia.getEtapa().toString(), cx, cy - r - 16);
        }
    }

    /**
     * Un final: su nombre y su condición, con una franja de su color. Si ya se
     * llegó a uno, ese va lleno de su color y los demás apagados; si no, el
     * probable va con el borde punteado.
     */
    private void dibujarFinal(Graphics2D g2, int x, int y, Final f, Final alcanzado, boolean probable, double pulso) {
        Color color = LienzoHistoria.colorDe(f);
        boolean apagado = alcanzado != null && f != alcanzado;
        Stroke anterior = g2.getStroke();
        if (f == alcanzado) {
            Composite c = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.15 + 0.25 * pulso)));
            g2.setColor(color);
            g2.fillRoundRect(x - 6, y - 6, ANCHO_FINAL + 12, ALTO_FINAL + 12, 16, 16);
            g2.setComposite(c);
            g2.setColor(color);
            g2.fillRoundRect(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10);
        } else {
            if (!Sprites.marco(g2, "historia/final", x, y, ANCHO_FINAL, ALTO_FINAL)) {
                g2.setColor(Tema.PANEL);
                g2.fillRoundRect(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10);
            }
            g2.setColor(apagado ? Tema.BORDE : color);
            g2.fillRoundRect(x, y, 7, ALTO_FINAL, 6, 6);
            if (probable) {
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {6f, 5f}, 0f));
                g2.setColor(color);
            } else {
                g2.setColor(Tema.BORDE);
            }
            g2.drawRoundRect(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10);
            g2.setStroke(anterior);
        }
        Color texto = f == alcanzado ? Color.WHITE : apagado ? Tema.TEXTO_SUAVE : Tema.TEXTO;
        g2.setFont(Tema.NEGRITA);
        g2.setColor(texto);
        g2.drawString(f.getTitulo(), x + 16, y + 19);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(f == alcanzado ? Color.WHITE : Tema.TEXTO_SUAVE);
        g2.drawString(f.getCondicion(), x + 16, y + 36);
    }

    // --- Ayudantes ---

    /** Arranca y termina despacio (de 0 a 1). */
    private static double suave(double u) {
        return 0.5 - 0.5 * Math.cos(Math.PI * u);
    }

    /** El progreso de una animación: 0 si todavía no empieza y 1 si ya terminó. */
    private static double entre0y1(double u) {
        return Math.max(0, Math.min(1, u));
    }
}
