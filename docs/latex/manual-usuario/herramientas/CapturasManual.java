// Genera las capturas del manual de usuario en docs/latex/manual-usuario/img (a doble resolución).
// Uso, desde la carpeta del proyecto:
//   javac -encoding UTF-8 -d out @<lista de src/**/*.java>   (o ejecutar run.bat una vez)
//   javac -encoding UTF-8 -cp out -d out docs/latex/manual-usuario/herramientas/CapturasManual.java
//   java -cp out CapturasManual docs/latex/manual-usuario/img
// Abre la ventana un momento, la recorre sola y la cierra.

import estructuras.datos.Pila;
import estructuras.gui.Tema;
import estructuras.gui.VentanaPrincipal;
import estructuras.modelo.Clase;
import estructuras.modelo.Expediente;
import estructuras.modelo.Pasajero;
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
    static Expediente expediente(String nombre, String numero, String pais, LocalDate vence, String... objetos) {
        Pasajero p = new Pasajero(nombre, numero, pais, Clase.ECONOMICA, false);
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

    public static void main(String[] args) throws Exception {
        dir = args[0];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Simulador s = new Simulador();
                ModuloMigracion m = s.getMigracion();
                VentanaPrincipal v = new VentanaPrincipal(s);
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
                JComponent lienzoAsientos = buscarClase(raiz, "LienzoAsientos");
                BufferedImage mapa = capturar(lienzoAsientos);
                int altoRecorte = 330;
                mapa = mapa.getSubimage(0, 0, mapa.getWidth(), Math.min(mapa.getHeight(), altoRecorte * ESCALA));
                int xMapa = Math.max(34, (lienzoAsientos.getWidth() - 490) / 2); // 9 columnas: mismo cálculo de LienzoAsientos
                int anchoModelo = raiz.getFontMetrics(Tema.SUBTITULO).stringWidth("Airbus A350-900");
                int anchoVenta = raiz.getFontMetrics(Tema.NEGRITA).stringWidth("Venta: 324 tiquetes × $250.000 = $81.000.000");
                marca(mapa, 1, 16 + anchoModelo + 18, 23);
                marca(mapa, 2, 16 + anchoVenta + 18, 67);
                marca(mapa, 3, xMapa + 30 + 8 * 46 + 2 * 26 + 40 + 16, 116);  // letras de las columnas
                marca(mapa, 4, xMapa - 8, 132 + 3 * 30 + 12);                  // números de fila
                marca(mapa, 5, xMapa + 30 + 3 * 46 + 10, 132 + 5 * 30 + 12);     // pasillo (entre C y D)
                guardar(mapa, "asientos-zonas");

                // 1d. Abordaje con el Boeing 737-800: recién lleno y a mitad del abordaje
                buscar(raiz, "Boeing 737-800").doClick();
                buscar(raiz, "Abordaje").doClick();
                buscar(raiz, "Llenar el avión").doClick();
                guardar(capturar(raiz), "abordaje-lleno");
                buscar(raiz, "Subir 10 pasajeros").doClick();
                buscar(raiz, "Subir 10 pasajeros").doClick();
                buscar(raiz, "Subir 10 pasajeros").doClick();
                guardar(capturar(raiz), "abordaje-subiendo");

                // 1e. La parte de arriba del lienzo de abordaje, con sus partes marcadas
                ModuloAbordaje ab = s.getAbordaje();
                JComponent lienzoAbordaje = buscarClase(raiz, "LienzoAbordaje");
                BufferedImage arriba = capturar(lienzoAbordaje);
                arriba = arriba.getSubimage(0, 0, arriba.getWidth(), Math.min(arriba.getHeight(), 300 * ESCALA));
                java.awt.FontMetrics fmNeg = raiz.getFontMetrics(Tema.NEGRITA);
                java.awt.FontMetrics fmNor = raiz.getFontMetrics(Tema.NORMAL);
                marca(arriba, 1, 16 + raiz.getFontMetrics(Tema.SUBTITULO).stringWidth(ab.getModelo()) + 18, 23);
                marca(arriba, 2, 16 + fmNeg.stringWidth("Clase abordando: " + ab.getGrupoAbordando()) + 16, 47);
                String avance = "A bordo " + ab.cantidadAbordados() + " de " + ab.total() + " · esperan " + ab.enEspera()
                        + (ab.siguiente() == null ? "" : " · sigue: " + ab.siguiente());
                marca(arriba, 3, Math.min(lienzoAbordaje.getWidth() - 14, 16 + fmNor.stringWidth(avance) + 16), 69);
                marca(arriba, 4, 40, 118); // debajo del comienzo de la leyenda
                // 5: un asiento que espera y 6: uno a bordo, buscados en las primeras filas
                int xMapaAb = Math.max(34, (lienzoAbordaje.getWidth() - 324) / 2); // 6 columnas: ancho del mapa 324
                int[] espera = null, aBordo = null;
                for (int i = 0; i < 4 && (espera == null || aBordo == null); i++) {
                    for (int j = 0; j < 6; j++) {
                        ModuloAbordaje.PasajeroAbordaje p = ab.pasajeroEn(i, j);
                        if (p.isABordo() && aBordo == null) aBordo = new int[] {i, j};
                        if (!p.isABordo() && espera == null) espera = new int[] {i, j};
                    }
                }
                for (int[][] caso : new int[][][] {{espera, {5}}, {aBordo, {6}}}) {
                    if (caso[0] != null) {
                        int i = caso[0][0], j = caso[0][1];
                        int xs = xMapaAb + 30 + j * 46 + (j >= 3 ? 26 : 0);
                        marca(arriba, caso[1][0], xs + 40, 156 + i * 30);
                    }
                }
                guardar(arriba, "abordaje-zonas");

                // 2. Abrir la sección de migración
                buscar(raiz, "Migración").doClick();

                // 3. Dos pasajeros armados a mano (para que las capturas se entiendan) y otros al azar
                LocalDate hoy = m.getFecha();
                m.llegarAFila(expediente("Isabella Jiménez", "PA5925427", "Francia", hoy.plusYears(5),
                        "cepillo de dientes", "zapatos", "tijeras", "libro", "ropa"));
                m.llegarAFila(expediente("Mateo Rojas", "PA3017782", "Colombia", hoy.minusMonths(7),
                        "portátil", "gafas de sol", "cargador"));
                for (int i = 0; i < 6; i++) m.llegaPasajero();
                buscar(raiz, "Llamar siguiente").doClick();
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

                // 4. Solo el lienzo, con sus zonas marcadas
                JComponent lienzo = buscarClase(raiz, "LienzoMigracion");
                BufferedImage zonas = capturar(lienzo);
                int w = lienzo.getWidth(), h = lienzo.getHeight();
                int col = Math.min(180, (w - 276 - 32) / 2);
                marca(zonas, 1, 108, 19);                    // fila
                marca(zonas, 2, w - 190, 19);                // marcador
                marca(zonas, 3, 16 + 236, 114);              // ventanilla
                marca(zonas, 4, 276 + col - 4, 99);          // maleta
                marca(zonas, 5, 276 + col + 16 + col - 4, 99); // mesa
                marca(zonas, 6, 16 + 186, h - 136 + 15);     // manual
                guardar(zonas, "migracion-zonas");

                // 5. Decisión correcta (acierto)
                boolean grave = false;
                while (m.objetosEnMaleta() > 0) {
                    ObjetoMaleta o = m.sacarObjeto();
                    if (o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_LEVE) m.decomisar();
                    grave |= o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_GRAVE;
                }
                buscar(raiz, debeAprobar(m, m.getEnVentanilla(), grave) ? "Aprobar" : "Rechazar").doClick();
                guardar(capturar(raiz), "migracion-acierto");

                // 6. Aviso: aprobar sin revisar la maleta (Mateo, que trae el pasaporte vencido)
                buscar(raiz, "Llamar siguiente").doClick();
                buscar(raiz, "Aprobar").doClick();
                guardar(capturar(raiz), "migracion-aviso");

                // 7. Decisión equivocada: revisar la maleta y aprobarlo aunque el pasaporte está vencido
                while (m.objetosEnMaleta() > 0) m.sacarObjeto();
                buscar(raiz, "Aprobar").doClick();
                guardar(capturar(raiz), "migracion-error");

                // 8. Configuración (valores por defecto)
                buscar(raiz, "Configuración").doClick();
                guardar(capturar(raiz), "configuracion");
                v.dispose();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        System.out.println("capturas del manual listas");
        System.exit(0);
    }
}
