package es.studium.misficheros;

import javax.swing.SwingUtilities;

public final class Principal {

    public static void main(String[] args) {
        // Swing debe crearse en su propio hilo (Event Dispatch Thread)
        SwingUtilities.invokeLater(() -> {
            Modelo modelo = new Modelo();
            Vista vista = new Vista();
            new Controlador(modelo, vista);
            vista.setVisible(true);
        });
    }
}