package estructuras.gui.paneles;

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
import javax.swing.Timer;

/**
 * Dibujo de la pantalla de inicio: una infografía animada, con muy poco texto.
 *
 * Arriba, las tres etapas del recorrido, cada una con su estructura de datos
 * en movimiento:
 * - Asientos: la matriz del avión gana una fila al final y después la pierde.
 * - Migración: la fila (una cola) avanza hacia la ventanilla, y los objetos
 *   pasan de la maleta a la mesa y de vuelta (dos pilas: el último que entra
 *   es el primero que sale).
 * - Abordaje: cada pasajero entra a la cola de su prioridad, y siempre sale el
 *   del frente de la cola más prioritaria que tenga a alguien.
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
    private static final int ALTO_TARJETA = 214;
    private static final int ALTO_ARBOL = 240;      // como mínimo
    private static final int ANCHO_FINAL = 172;
    private static final int ALTO_FINAL = 44;
    private static final int RADIO_JORNADA = 24;

    private static final String[] ETAPAS = {"Asientos", "Migración", "Abordaje"};
    private static final String[] ESTRUCTURAS = {"Matriz dinámica", "Cola + pila", "Cola con prioridad"};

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
        return new Dimension(2 * MARGEN + 3 * 210 + 2 * SEPARACION, 2 * MARGEN + ALTO_TARJETA + 26 + ALTO_ARBOL);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        long t = System.currentTimeMillis();
        int ancho = (getWidth() - 2 * MARGEN - 2 * SEPARACION) / 3;
        for (int i = 0; i < ETAPAS.length; i++) {
            int x = MARGEN + i * (ancho + SEPARACION);
            dibujarTarjeta(g2, x, MARGEN, ancho, ALTO_TARJETA, i + 1, ETAPAS[i], ESTRUCTURAS[i]);
            int ax = x + 14;
            int ay = MARGEN + 46;
            int aw = ancho - 28;
            int ah = ALTO_TARJETA - 46 - 34;
            switch (i) {
                case 0 -> animarAsientos(g2, ax, ay, aw, ah, t);
                case 1 -> animarMigracion(g2, ax, ay, aw, ah, t);
                default -> animarAbordaje(g2, ax, ay, aw, ah, t);
            }
            if (i < ETAPAS.length - 1) {
                int y = MARGEN + ALTO_TARJETA / 2;
                dibujarFlecha(g2, x + ancho + 5, y, x + ancho + SEPARACION - 5, y);
            }
        }
        int yArbol = MARGEN + ALTO_TARJETA + 26;
        dibujarArbol(g2, MARGEN, yArbol, getWidth() - 2 * MARGEN, Math.max(ALTO_ARBOL, getHeight() - yArbol - MARGEN), t);
    }

    /** Tarjeta blanca con el número y el nombre de la etapa arriba y su estructura abajo. */
    private void dibujarTarjeta(Graphics2D g2, int x, int y, int ancho, int alto, int numero, String nombre,
            String estructura) {
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ancho, alto, 12, 12);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ancho, alto, 12, 12);
        g2.setColor(Tema.PRIMARIO);
        g2.fillOval(x + 14, y + 12, 24, 24);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.NEGRITA);
        dibujarTextoCentrado(g2, String.valueOf(numero), x + 26, y + 24);
        g2.setColor(Tema.TEXTO);
        g2.drawString(nombre, x + 46, y + 29);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, estructura, x + ancho / 2, y + alto - 18);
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
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, w, h, 12, 12);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, w, h, 12, 12);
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
        dibujarTextoCentrado(g2, "muestra " + Historia.porcentajeMuestra(k) + " %", cx, cy + r + 29);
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
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(x, y, ANCHO_FINAL, ALTO_FINAL, 10, 10);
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
