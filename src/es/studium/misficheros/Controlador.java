package es.studium.misficheros;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public final class Controlador implements ActionListener {

    /**
     * Prefijo para distinguir, entre los mensajes que envía la búsqueda,
     * los avisos de "empiezo con esta unidad" de las rutas encontradas.
     */
    private static final String MARCA_UNIDAD = "__UNIDAD__";

    private final Modelo modelo;
    private final Vista vista;
    public Controlador(Modelo modelo, Vista vista) {
        this.modelo = modelo;
        this.vista = vista;

        vista.addBuscarListener(this);
        vista.addResultadosMouseListener(new MouseAdapter() {
            // Usamos mousePressed y no mouseClicked: mouseClicked no se dispara si el
            // ratón se mueve aunque sea un píxel entre pulsar y soltar.
            @Override
            public void mousePressed(MouseEvent e) {
                // getClickCount() == 2 -> es el segundo clic seguido (doble clic)
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    ejecutarLinea(vista.getLineaEn(e.getPoint()));
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // Botón "Buscar"
    // ------------------------------------------------------------------

    /**
     * Se ejecuta al pulsar Buscar (o Intro). Valida la extensión y lanza la
     * búsqueda en todas las unidades en un hilo secundario.
     *
     * @param e evento de la pulsación (no lo necesitamos)
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        String extension = modelo.normalizarExtension(vista.getExtension());
        if (extension.isEmpty()) {
            vista.mostrarAviso("Debes indicar una extensión.");
            return;
        }
        vista.limpiarResultados();
        vista.setBuscando(true);       // desactiva el botón: evita dos búsquedas a la vez
        vista.setEstado("Buscando ficheros ." + extension + " ...");

        // SwingWorker<T, V>:
        //  - T = Integer: lo que devuelve al terminar (el total de ficheros)
        //  - V = String : el tipo de los resultados parciales que va enviando (rutas)
        SwingWorker<Integer, String> buscador = new SwingWorker<>() {

            /**
             * HILO SECUNDARIO. Aquí va el trabajo lento. NUNCA se toca la Vista
             * desde aquí: se envían los datos con publish() y Swing los entrega
             * a process(), que sí se ejecuta en el hilo de la interfaz.
             */
            @Override
            protected Integer doInBackground() {
                int total = 0;
                for (File unidad : modelo.obtenerUnidades()) {           // C:\, D:\ ...
                    publish(MARCA_UNIDAD + unidad.getAbsolutePath());    // aviso de unidad
                    // La lambda "ruta -> publish(ruta)" es el Consumer que el Modelo
                    // llama por cada fichero: el Modelo no sabe nada de SwingWorker.
                    total += modelo.buscarEnUnidad(unidad, extension, ruta -> publish(ruta));
                }
                return total;    // este valor se recoge con get() en done()
            }

            /**
             * HILO DE LA INTERFAZ (EDT). Recibe por lotes lo enviado con publish()
             * y actualiza la ventana. Por eso los resultados aparecen poco a poco.
             */
            @Override
            protected void process(List<String> lineas) {
                for (String linea : lineas) {
                    if (linea.startsWith(MARCA_UNIDAD)) {
                        // Es un aviso de cambio de unidad: lo mostramos en la barra de estado
                        vista.setEstado("Buscando en " + linea.substring(MARCA_UNIDAD.length()) + " ...");
                    } else {
                        // Es una ruta encontrada: la añadimos al área de resultados
                        vista.anadirResultado(linea);
                    }
                }
            }

            /** HILO DE LA INTERFAZ (EDT). Se ejecuta una sola vez, al terminar. */
            @Override
            protected void done() {
                vista.setBuscando(false);                  // reactiva el botón
                try {
                    // get() devuelve lo que retornó doInBackground() (el total)
                    vista.setEstado("Búsqueda terminada: " + get() + " ficheros encontrados.");
                } catch (Exception ex) {
                    vista.setEstado("Error en la búsqueda: " + ex.getMessage());
                }
            }
        };
        buscador.execute();    // arranca el hilo secundario y vuelve enseguida
    }

    // ------------------------------------------------------------------
    // Doble clic sobre un resultado
    // ------------------------------------------------------------------

    /**
     * Ejecuta la ruta pulsada si es un .exe; si no, muestra un aviso.
     * El lanzamiento también va en un SwingWorker, porque el Modelo espera
     * hasta 3 segundos a localizar el PID y no queremos congelar la ventana.
     *
     * @param ruta texto de la línea pulsada (ruta completa del fichero)
     */
    private void ejecutarLinea(String ruta) {
        if (ruta.isEmpty()) {
            return;                                        // doble clic en zona vacía
        }
        if (!modelo.esEjecutable(ruta)) {
            vista.mostrarAviso("Solo se pueden ejecutar ficheros .exe");
            return;
        }
        String nombre = new File(ruta).getName();          // "notepad.exe"
        vista.setEstado("Lanzando " + nombre + " ...");

        // SwingWorker<Long, Void>: devuelve el PID (Long) y no envía resultados parciales
        new SwingWorker<Long, Void>() {

            /** HILO SECUNDARIO: lanza el proceso y busca su PID. */
            @Override
            protected Long doInBackground() throws IOException {
                return modelo.ejecutar(ruta);
            }

            /** HILO DE LA INTERFAZ: muestra el resultado o el error. */
            @Override
            protected void done() {
                try {
                    long pid = get();
                    if (pid > 0) {
                        vista.setEstado("Lanzado " + nombre + " (PID " + pid + ")");
                    } else {
                        vista.setEstado("Lanzado " + nombre
                                + " (PID no disponible: ya ha terminado o se ejecuta como administrador)");
                    }
                } catch (ExecutionException ex) {
                    // Si doInBackground() lanzó una excepción, get() la envuelve en
                    // una ExecutionException; la original se obtiene con getCause()
                    vista.mostrarError("No se ha podido ejecutar:\n" + ruta + "\n\n" + ex.getCause().getMessage());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}