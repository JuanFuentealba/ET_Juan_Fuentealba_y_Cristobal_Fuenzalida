package cl.duoc.biblioteca.model;

/**
 * Comportamiento común de los libros que se pueden catalogar (C3).
 */
public interface Catalogable {

    /**
     * Genera una descripción con la información del libro, incorporando
     * las características propias de su tipo.
     *
     * @return ficha del libro en texto
     */
    String generarFicha();
}
