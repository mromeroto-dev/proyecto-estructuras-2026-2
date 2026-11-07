// Genera las capturas del manual de usuario en docs/latex/manual-usuario/img (a doble resolución).
// Uso, desde la carpeta del proyecto:
//   javac -encoding UTF-8 -d out @<lista de src/**/*.java>   (o ejecutar run.bat una vez)
//   javac -encoding UTF-8 -cp out -d out docs/latex/manual-usuario/herramientas/CapturasManual.java
//   java -cp out CapturasManual docs/latex/manual-usuario/img
// Abre la ventana un momento, la recorre sola y la cierra. Tarda unos segundos en abordaje,
// porque espera a que las animaciones vayan por la mitad para capturarlas.

import estructuras.datos.Pila;
import estructuras.gui.Tema;
import estructuras.gui.VentanaPrincipal;
import estructuras.modelo.Clase;
import estructuras.modelo.Expediente;
import estructuras.modelo.Figura;
import estructuras.modelo.Grupo;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Sexo;
import java.time.LocalDate;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasaporte;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ReglasMigracion;
import estructuras.simulacion.Simulador;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Genera las capturas del manual de usuario (a doble resolución). */
public class CapturasManual {

    static final int ESCALA = 2;
    static String dir;
    static Simulador s;
    static VentanaPrincipal v;

    interface Accion {
        void correr() throws Exception;
    }

    /** Ejecuta la acción en el hilo de Swing y espera a que termine. */
    static void enSwing(Accion accion) throws Exception {
        Exception[] error = {null};
        SwingUtilities.invokeAndWait(() -> {
            try {
                accion.correr();
            } catch (Exception e) {
                error[0] = e;
            }
        });
        if (error[0] != null) {
            throw error[0];
        }
    }

    static AbstractButton buscar(Container c, String texto) {
        for (Component h : c.getComponents()) {
            if (h instanceof AbstractButton b && texto.equals(b.getText()) && b.isShowing()) return b;
            if (h instanceof Container hc) {
                AbstractButton r = buscar(hc, texto);
                if (r != null) return r;
            }
        }
        return null;
    }

    static JComponent buscarClase(Container c, String nombre) {
        for (Component h : c.getComponents()) {
            if (h.getClass().getSimpleName().equals(nombre) && h.isShowing()) return (JComponent) h;
            if (h instanceof Container hc) {
                JComponent r = buscarClase(hc, nombre);
                if (r != null) return r;
            }
        }
        return null;
    }

    static BufferedImage capturar(JComponent c) {
        c.validate();
        BufferedImage img = new BufferedImage(c.getWidth() * ESCALA, c.getHeight() * ESCALA, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.scale(ESCALA, ESCALA);
        c.printAll(g);
        g.dispose();
        return img;
    }

    static void guardar(BufferedImage img, String nombre) throws Exception {
        ImageIO.write(img, "png", new File(dir + "/" + nombre + ".png"));
    }

    /** Dibuja un círculo rojo numerado en (x, y), en coordenadas sin escalar. */
    static void marca(BufferedImage img, int numero, int x, int y) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(ESCALA, ESCALA);
        int r = 12;
        g.setColor(Tema.PELIGRO);
        g.fillOval(x - r, y - r, 2 * r, 2 * r);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(x - r, y - r, 2 * r, 2 * r);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        String t = String.valueOf(numero);
        g.drawString(t, x - fm.stringWidth(t) / 2, y - fm.getHeight() / 2 + fm.getAscent());
        g.dispose();
    }

    static Rectangle en(Component c, JComponent raiz) {
        return SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), raiz);
    }

    /** Expediente armado a mano; los objetos van del fondo a la cima. "tijeras" es leve, el resto permitidos. */
    static Expediente expediente(String nombre, Figura figura, String numero, String pais, Clase clase, LocalDate vence,
            String... objetos) {
        Pasajero p = new Pasajero(nombre, numero, pais, clase, false, figura);
        Pila<ObjetoMaleta> maleta = new Pila<>();
        for (String o : objetos) {
            maleta.apilar(new ObjetoMaleta(o, o.equals("tijeras") ? ObjetoMaleta.Tipo.PROHIBIDO_LEVE : ObjetoMaleta.Tipo.PERMITIDO));
        }
        return new Expediente(p, new Pasaporte(numero, nombre, pais, vence, false), maleta);
    }

    /** true si el pasajero en ventanilla debe ser aprobado (mismas reglas del manual). */
    static boolean debeAprobar(ModuloMigracion m, Expediente e, boolean hayGrave) {
        Pasaporte p = e.getPasaporte();
        return !(p.getVencimiento().isBefore(m.getFecha())
                || !p.getNombre().equals(e.getPasajero().getNombre())
                || (ReglasMigracion.necesitaVisa(p.getNacionalidad()) && !p.isTieneVisa())
                || hayGrave);
    }

    /**
     * Abordaje con el Boeing 737-800. Corre fuera del hilo de Swing y espera entre una
     * captura y otra, porque las llegadas y los abordajes son animaciones con reloj.
     */
    static void capturasAbordaje() throws Exception {
        ModuloAbordaje ab = s.getAbordaje();
        JComponent raiz = (JComponent) v.getContentPane();

        // 1d. Llegan 20 de una vez; después, hasta que el próximo necesite asistencia, y ese se anima
        enSwing(() -> {
            buscar(raiz, "Asientos").doClick();
            buscar(raiz, "Boeing 737-800").doClick();
            buscar(raiz, "Abordaje").doClick();
            buscar(raiz, "Llenar el avión").doClick();
            ab.llegar(20);
            while (ab.porLlegar() > 1 && ab.siguienteEnLlegar().getGrupo() != Grupo.ASISTENCIA) {
                ab.llegar(1);
            }
            buscar(raiz, "Llega 1 pasajero").doClick();
        });
        Thread.sleep(430); // 300 ms quieto en la entrada y luego sube: va por la mitad
        enSwing(() -> guardar(capturar(raiz), "abordaje-llegada"));

        // 1e. Subir 10: a mitad de camino hay varios caminando hacia su asiento
        Thread.sleep(800);
        enSwing(() -> buscar(raiz, "Subir 10 pasajeros").doClick());
        Thread.sleep(1700);
        enSwing(() -> guardar(capturar(raiz), "abordaje-subiendo"));

        // 1f. El lienzo quieto, con sus partes marcadas. Antes (sin animación) suben pasajeros hasta
        // que esté abordando económica, y llegan más hasta que al frente queden dos de mayor
        // prioridad: así se ve que el que llega tarde no va al final (lo que dice el manual)
        Thread.sleep(7000);
        enSwing(() -> {
            while (ab.enEspera() > 1 && ab.getGrupoAbordando() != Grupo.ECONOMICA) {
                ab.abordar(1);
            }
            int llegaron = 0;
            while (ab.porLlegar() > 0
                    && (llegaron < 8 || ab.enEspera() < 2 || ab.enCola(1).getGrupo() == Grupo.ECONOMICA)) {
                ab.llegar(1);
                llegaron++;
            }
            JComponent lienzo = buscarClase(raiz, "LienzoAbordaje");
            int alto = lienzo.getVisibleRect().height;
            BufferedImage img = capturar(lienzo);
            img = img.getSubimage(0, 0, img.getWidth(), alto * ESCALA);
            FontMetrics fmNeg = raiz.getFontMetrics(Tema.NEGRITA);
            FontMetrics fmNor = raiz.getFontMetrics(Tema.NORMAL);
            FontMetrics fmPeq = raiz.getFontMetrics(Tema.PEQUENA);

            // Mismas medidas de LienzoAbordaje y LienzoAvion (6 columnas): la cola mide 104 de
            // ancho, la pasarela 44, el mapa 326 y el fuselaje 18 a cada lado; se centran juntos
            int x0 = Math.max(16, (lienzo.getWidth() - (104 + 44 + 326 + 36)) / 2);
            int yFrente = 165;
            marca(img, 1, 16 + fmNeg.stringWidth("Clase abordando: " + ab.getGrupoAbordando()) + 16, 47);
            String avance = "Por llegar " + ab.porLlegar() + " · en la cola " + ab.enEspera()
                    + " · a bordo " + ab.cantidadAbordados() + " de " + ab.total();
            marca(img, 2, 16 + fmNor.stringWidth(avance) + 16, 69);

            // 3: al final de la leyenda, que se parte en dos líneas si no cabe
            int x = 16, y = 88, fin = 16;
            for (Grupo g : Grupo.values()) {
                String t = g + " (" + ab.contar(g) + ")";
                int ancho = 20 + fmPeq.stringWidth(t);
                if (x > 16 && x + ancho > lienzo.getWidth() - 16) { x = 16; y += 20; }
                fin = x + ancho;
                x += ancho + 16;
            }
            for (String t : new String[] {"Por llegar", "A bordo"}) {
                int ancho = 20 + fmPeq.stringWidth(t);
                if (x > 16 && x + ancho > lienzo.getWidth() - 16) { x = 16; y += 20; }
                fin = x + ancho;
                x += ancho + 16;
            }
            marca(img, 3, fin + 16, y + 7);

            marca(img, 4, x0 + fmNeg.stringWidth("Cola (" + ab.enEspera() + ")") + 16, yFrente - 15);
            marca(img, 5, x0 + 104 + 22, yFrente + 12);                     // pasarela y puerta
            int yEntradaSala = Math.max(yFrente + 5 * 34, alto - 16 - 24);
            int puestos = (yEntradaSala - 10 - 24 - yFrente) / 34 + 1;
            if (ab.enEspera() > puestos) {
                marca(img, 6, x0 + 104 + 18, yFrente + (puestos - 1) * 34 + 12); // "+N más"
            }
            marca(img, 7, x0 + 104 + 18, yEntradaSala + 12);                // entrada a la sala

            // 8, 9 y 10: un asiento por llegar, uno esperando y uno a bordo, en las filas que se ven
            int xMapa = x0 + 104 + 44 + 18;
            int[][] casos = new int[3][];
            for (int i = 0; i < Math.min(ab.filas(), (alto - 196) / 30); i++) {
                for (int j = 0; j < ab.columnas(); j++) {
                    ModuloAbordaje.PasajeroAbordaje p = ab.pasajeroEn(i, j);
                    int caso = !p.haLlegado() ? 0 : p.isABordo() ? 2 : 1;
                    if (casos[caso] == null) casos[caso] = new int[] {i, j};
                }
            }
            for (int c = 0; c < 3; c++) {
                if (casos[c] != null) {
                    int i = casos[c][0], j = casos[c][1];
                    marca(img, 8 + c, xMapa + 30 + j * 46 + (j >= 3 ? 26 : 0) + 40, 196 + i * 30);
                }
            }
            guardar(img, "abordaje-zonas");
        });
    }

    public static void main(String[] args) throws Exception {
        dir = args[0];
        enSwing(() -> {
            s = new Simulador();
            v = new VentanaPrincipal(s);
            v.pack();
            v.setSize(1100, 680);
            v.setVisible(true);
            v.validate();
            JComponent raiz = (JComponent) v.getContentPane();

            // 1. Inicio
            guardar(capturar(raiz), "inicio");

            // 1b. Asientos: portada (sin modelo) y mapa del Airbus A350-900 con la venta calculada
            buscar(raiz, "Asientos").doClick();
            guardar(capturar(raiz), "asientos-portada");
            buscar(raiz, "Airbus A350-900").doClick();
            s.getAsientos().calcularVenta(250000); // sin el diálogo, para la captura
            buscar(raiz, "Crear fila").doClick();
            guardar(capturar(raiz), "asientos-mapa");

            // 1c. Solo la parte de arriba del lienzo de asientos, con sus partes marcadas
            // (mismas medidas de LienzoAsientos: letras en y = 140 y primera fila en y = 156)
            JComponent lienzoAsientos = buscarClase(raiz, "LienzoAsientos");
            BufferedImage mapa = capturar(lienzoAsientos);
            int altoRecorte = 354;
            mapa = mapa.getSubimage(0, 0, mapa.getWidth(), Math.min(mapa.getHeight(), altoRecorte * ESCALA));
            int xMapa = Math.max(34, (lienzoAsientos.getWidth() - 490) / 2); // 9 columnas: mismo cálculo de LienzoAvion
            int anchoModelo = raiz.getFontMetrics(Tema.SUBTITULO).stringWidth("Airbus A350-900");
            int anchoVenta = raiz.getFontMetrics(Tema.NEGRITA).stringWidth("Venta: 324 tiquetes × $250.000 = $81.000.000");
            // Dónde termina la leyenda de las zonas (los mismos textos de LienzoAsientos)
            java.awt.FontMetrics fmZonas = raiz.getFontMetrics(Tema.PEQUENA);
            String[] nombres = {"Lujo", "Asistencia", "Económica"};
            Grupo[] zonas = {Grupo.LUJO, Grupo.ASISTENCIA, Grupo.ECONOMICA};
            int finZonas = 16, primera = 1;
            for (int z = 0; z < 3; z++) {
                int filas = s.getAsientos().filasEn(zonas[z]);
                String rango = filas == 1 ? "fila " + primera : "filas " + primera + "–" + (primera + filas - 1);
                String texto = nombres[z] + ": " + rango + " (" + filas * s.getAsientos().columnas() + ")";
                finZonas += 20 + fmZonas.stringWidth(texto) + 18;
                primera += filas;
            }
            marca(mapa, 1, 16 + anchoModelo + 18, 23);
            marca(mapa, 2, finZonas - 4, 69);                               // zonas
            marca(mapa, 3, 16 + anchoVenta + 18, 93);                       // venta
            marca(mapa, 4, xMapa + 30 + 8 * 46 + 2 * 26 + 40 + 16, 140);  // letras de las columnas
            marca(mapa, 5, xMapa - 8, 156 + 3 * 30 + 12);                  // números de fila
            marca(mapa, 6, xMapa + 30 + 3 * 46 + 10, 156 + 5 * 30 + 12);     // pasillo (entre C y D)
            guardar(mapa, "asientos-zonas");
        });

        capturasAbordaje();

        ModuloMigracion m = s.getMigracion();
        JComponent raiz = (JComponent) v.getContentPane();
        enSwing(() -> {
            // 2. Abrir la sección de migración
            buscar(raiz, "Migración").doClick();

            // 3. Dos pasajeros armados a mano (para que las capturas se entiendan) y otros al azar
            LocalDate hoy = m.getFecha();
            m.llegarAFila(expediente("Isabella Jiménez", new Figura(Sexo.FEMENINO, 4), "PA5925427", "Francia",
                    Clase.EJECUTIVA, hoy.plusYears(5), "cepillo de dientes", "zapatos", "tijeras", "libro", "ropa"));
            m.llegarAFila(expediente("Mateo Rojas", new Figura(Sexo.MASCULINO, 7), "PA3017782", "Colombia",
                    Clase.ECONOMICA, hoy.minusMonths(7), "portátil", "gafas de sol", "cargador"));
            for (int i = 0; i < 6; i++) m.llegaPasajero();
            buscar(raiz, "Llamar siguiente").doClick();
        });
        Thread.sleep(600); // Isabella baja a la ventanilla y la fila avanza
        enSwing(() -> {
            buscar(raiz, "Sacar objeto").doClick();
            buscar(raiz, "Sacar objeto").doClick();
            buscar(raiz, "Sacar objeto").doClick();
            buscar(raiz, "Guardar objeto").doClick();
            BufferedImage ventana = capturar(raiz);
            guardar(ventana, "migracion-revisando");

            // 3b. La misma, con las partes de la ventana marcadas
            JPanel panel = (JPanel) buscarClase(raiz, "PanelMigracion");
            BorderLayout bl = (BorderLayout) panel.getLayout();
            Rectangle menu = en(buscarClase(raiz, "BotonMenu").getParent(), raiz);
            Rectangle controles = en(bl.getLayoutComponent(BorderLayout.WEST), raiz);
            Rectangle lienzoR = en(bl.getLayoutComponent(BorderLayout.CENTER), raiz);
            Rectangle mensaje = en(bl.getLayoutComponent(BorderLayout.SOUTH), raiz);
            Rectangle encabezado = en(bl.getLayoutComponent(BorderLayout.NORTH), raiz);
            BufferedImage partes = capturar(raiz);
            marca(partes, 1, menu.x + menu.width - 22, menu.y + 300);
            int anchoTitulo = raiz.getFontMetrics(Tema.TITULO).stringWidth("Control de migración");
            marca(partes, 2, encabezado.x + anchoTitulo + 22, encabezado.y + 14);
            marca(partes, 3, controles.x + controles.width - 4, controles.y + 4);
            marca(partes, 4, lienzoR.x + lienzoR.width - 4, lienzoR.y + lienzoR.height / 2);
            marca(partes, 5, mensaje.x + 340, mensaje.y + mensaje.height / 2);
            guardar(partes, "ventana-partes");

            // 4. Solo el lienzo, con sus zonas marcadas (mismas medidas de LienzoMigracion)
            JComponent lienzo = buscarClase(raiz, "LienzoMigracion");
            BufferedImage zonas = capturar(lienzo);
            int w = lienzo.getWidth(), h = lienzo.getHeight();
            int col = Math.min(180, (w - 276 - 32) / 2);
            int anchoFila = raiz.getFontMetrics(Tema.NEGRITA).stringWidth("FILA (" + m.personasEnFila() + ")");
            marca(zonas, 1, 16 + anchoFila + 16, 19);         // fila
            marca(zonas, 2, w - 190, 19);                     // marcador
            marca(zonas, 3, 16 + 236 + 2, 114 + 28);          // el pasajero y lo que dice
            marca(zonas, 4, 16 + 236 + 2, 114 + 66 + 12);     // pasaporte y tiquete
            marca(zonas, 5, 276 + col - 4, 99);               // maleta
            marca(zonas, 6, 276 + col + 16 + col - 4, 99);    // mesa
            marca(zonas, 7, 16 + 186, h - 136 + 15);          // manual
            guardar(zonas, "migracion-zonas");

            // 5. Decisión correcta (acierto). Al irse, Isabella reclama por lo que quedó en la mesa
            boolean grave = false;
            while (m.objetosEnMaleta() > 0) {
                ObjetoMaleta o = m.sacarObjeto();
                if (o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_LEVE) m.decomisar();
                grave |= o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_GRAVE;
            }
            m.getConfiguracion().cambiarProbReclamo(100);
            buscar(raiz, debeAprobar(m, m.getEnVentanilla(), grave) ? "Aprobar" : "Rechazar").doClick();
        });
        Thread.sleep(400); // el sello cae grande y se asienta
        enSwing(() -> {
            guardar(capturar(raiz), "migracion-acierto");

            // 6. Aviso: aprobar sin revisar la maleta (Mateo, que trae el pasaporte vencido)
            buscar(raiz, "Llamar siguiente").doClick();
            buscar(raiz, "Aprobar").doClick();
            guardar(capturar(raiz), "migracion-aviso");

            // 7. Decisión equivocada: revisar la maleta y aprobarlo aunque el pasaporte está vencido (sin reclamo)
            while (m.objetosEnMaleta() > 0) m.sacarObjeto();
            m.getConfiguracion().cambiarProbReclamo(0);
            buscar(raiz, "Aprobar").doClick();
        });
        Thread.sleep(400);
        enSwing(() -> {
            guardar(capturar(raiz), "migracion-error");

            // 8. Configuración (valores por defecto), con la ventana más alta para que se vea completa
            m.getConfiguracion().restaurar();
            buscar(raiz, "Configuración").doClick();
            v.setSize(1100, 730);
            v.validate();
            guardar(capturar(raiz), "configuracion");
            v.dispose();
        });
        System.out.println("capturas del manual listas");
        System.exit(0);
    }
}
