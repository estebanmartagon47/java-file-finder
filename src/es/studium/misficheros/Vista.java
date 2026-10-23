package es.studium.misficheros;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.awt.event.ActionListener;
import java.awt.event.MouseListener;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.text.BadLocationException;

public final class Vista extends JFrame {

    private static final long serialVersionUID = 1L;

    // ------------------------------------------------------------------
    // Componentes de la ventana
    // ------------------------------------------------------------------

    private final JTextArea txaResultados = new JTextArea();
    private final JTextField txtExtension = new JTextField(20);
    private final JButton btnBuscar = new JButton("Buscar");

    /** Barra de estado: indica la unidad que se recorre, el total o el PID lanzado. */
    private final JLabel lblEstado =
            new JLabel("Introduce una extensión (por ejemplo: dll, exe, txt) y pulsa Buscar.");

   
    public Vista() {
        super("Mis Ficheros");                              // título de la ventana
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);     // al cerrar, termina el programa
        setSize(700, 500);                                  // tamaño inicial
        setMinimumSize(new Dimension(500, 350));            // no se puede hacer más pequeña
        setLocationRelativeTo(null);                        // null = centrada en la pantalla

        // --- Área de resultados ---
        txaResultados.setEditable(false);                   // solo lectura: el usuario no escribe
        txaResultados.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13)); // letra de ancho fijo
        // JScrollPane añade barras de desplazamiento (habrá miles de resultados)
        JScrollPane scroll = new JScrollPane(txaResultados);

        // --- Panel inferior: tres filas centradas una debajo de otra ---
        // FlowLayout coloca los componentes en fila, centrados (o a la izquierda)
        JPanel pnlCampo = new JPanel(new FlowLayout(FlowLayout.CENTER));
        pnlCampo.add(txtExtension);
        JPanel pnlBoton = new JPanel(new FlowLayout(FlowLayout.CENTER));
        pnlBoton.add(btnBuscar);
        JPanel pnlEstado = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pnlEstado.add(lblEstado);

        // BoxLayout en el eje Y apila los tres paneles verticalmente
        JPanel pnlInferior = new JPanel();
        pnlInferior.setLayout(new BoxLayout(pnlInferior, BoxLayout.Y_AXIS));
        pnlInferior.add(pnlCampo);
        pnlInferior.add(pnlBoton);
        pnlInferior.add(pnlEstado);

        // --- Panel principal ---
        // BorderLayout: el CENTER ocupa todo el espacio libre (el área de resultados
        // crece al agrandar la ventana) y el SOUTH solo lo que necesita.
        JPanel pnlPrincipal = new JPanel(new BorderLayout(10, 10));  // 10 px de separación
        pnlPrincipal.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // margen
        pnlPrincipal.add(scroll, BorderLayout.CENTER);
        pnlPrincipal.add(pnlInferior, BorderLayout.SOUTH);

        setContentPane(pnlPrincipal);
        getRootPane().setDefaultButton(btnBuscar);          // pulsar Intro = pulsar Buscar
    }
   
    public void addBuscarListener(ActionListener listener) {
        btnBuscar.addActionListener(listener);
    }

    /**
     * Registra quién atenderá los clics de ratón sobre el área de resultados
     */
    public void addResultadosMouseListener(MouseListener listener) {
        txaResultados.addMouseListener(listener);
    }

    // Lectura de datos de la ventana

    public String getExtension() {
        return txtExtension.getText();
    }

    /**
     * Averigua qué línea del área de resultados está bajo el ratón,
     * la resalta y devuelve su texto (la ruta del fichero).
     *
     * @param punto posición del ratón dentro del área de texto
     * @return la ruta de esa línea, o cadena vacía si no se puede obtener
     */
    public String getLineaEn(Point punto) {
        try {
            // 1. Convierte la posición en píxeles en una posición dentro del texto
            int posicion = txaResultados.viewToModel2D(punto);
            // 2. ¿En qué número de línea está esa posición?
            int linea = txaResultados.getLineOfOffset(posicion);
            // 3. ¿Dónde empieza y dónde acaba esa línea dentro del texto?
            int inicio = txaResultados.getLineStartOffset(linea);
            int fin = txaResultados.getLineEndOffset(linea);
            // 4. La seleccionamos para que el usuario vea qué ha pulsado
            txaResultados.select(inicio, fin);
            // 5. Devolvemos su texto sin el salto de línea final
            return txaResultados.getText(inicio, fin - inicio).trim();
        } catch (BadLocationException ex) {
            // Posición fuera del texto (por ejemplo, área vacía)
            return "";
        }
    }

    // ------------------------------------------------------------------
    // Actualización de lo que se ve
    // ------------------------------------------------------------------

    /** Borra todos los resultados del área de texto. */
    public void limpiarResultados() {
        txaResultados.setText("");
    }

    /**
     * Añade una ruta al final del área de resultados.
     *
     * @param ruta ruta completa del fichero encontrado
     */
    public void anadirResultado(String ruta) {
        txaResultados.append(ruta + "\n");
    }

    /**
     * Cambia el mensaje de la barra de estado.
     *
     * @param texto mensaje a mostrar
     */
    public void setEstado(String texto) {
        lblEstado.setText(texto);
    }

    /**
     * Activa o desactiva el botón Buscar, para que no se lancen
     * dos búsquedas a la vez.
     *
     * @param buscando true mientras hay una búsqueda en curso
     */
    public void setBuscando(boolean buscando) {
        btnBuscar.setEnabled(!buscando);
    }

    /**
     * Muestra un cuadro de diálogo de aviso (icono amarillo).
     *
     * @param mensaje texto del aviso
     */
    public void mostrarAviso(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Muestra un cuadro de diálogo de error (icono rojo).
     *
     * @param mensaje texto del error
     */
    public void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }
}