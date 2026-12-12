package cl.duoc.biblioteca.exception;

/**
 * Error de una regla de negocio de la biblioteca (código repetido, capacidad
 * excedida, cambio de estado no permitido, etc.). El mensaje describe el motivo
 * y está pensado para mostrarse directamente al usuario.
 */
public class BibliotecaException extends Exception {

    public BibliotecaException(String mensaje) {
        super(mensaje);
    }

    public BibliotecaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
