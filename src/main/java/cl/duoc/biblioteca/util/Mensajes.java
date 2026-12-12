package cl.duoc.biblioteca.util;

import javafx.scene.control.Label;

/**
 * Muestra mensajes de resultado en la parte inferior de cada vista:
 * verde para operaciones correctas y rojo para errores.
 */
public final class Mensajes {

    private static final String ESTILO_EXITO = "-fx-font-weight: bold; -fx-text-fill: #1b7a2b;";
    private static final String ESTILO_ERROR = "-fx-font-weight: bold; -fx-text-fill: #c0392b;";

    private Mensajes() {
    }

    public static void mostrar(Label etiqueta, String texto, boolean exito) {
        etiqueta.setText(texto);
        etiqueta.setStyle(exito ? ESTILO_EXITO : ESTILO_ERROR);
    }
}
