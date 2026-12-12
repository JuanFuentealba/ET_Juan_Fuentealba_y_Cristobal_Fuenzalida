package cl.duoc.biblioteca.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Categoría de libros (C4). Una categoría tiene muchos libros y cada libro
 * pertenece a una sola categoría (relación 1:N).
 * <p>
 * Límites (R2): máximo 30 libros registrados por categoría, sin importar su tipo
 * ni su estado. Los límites por tipo (R3) los define cada subtipo de {@link Libro}.
 */
public class Categoria {

    public static final int CAPACIDAD_MAXIMA = 30;

    private int idCategoria;
    private String nombre;
    private String descripcion;

    /** Libros de la categoría. No se serializa: se reconstruye con el id de cada libro. */
    private transient List<Libro> libros = new ArrayList<>();

    /**
     * Constructor sin parámetros, requerido para reconstruir objetos desde JSON.
     */
    public Categoria() {
    }

    public Categoria(int idCategoria, String nombre, String descripcion) {
        if (idCategoria <= 0) {
            throw new IllegalArgumentException("El id de la categoría debe ser mayor que cero.");
        }
        this.idCategoria = idCategoria;
        setNombre(nombre);
        setDescripcion(descripcion);
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        this.nombre = nombre.trim();
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción de la categoría es obligatoria.");
        }
        this.descripcion = descripcion.trim();
    }

    public List<Libro> getLibros() {
        return Collections.unmodifiableList(libros);
    }

    /**
     * Asocia un libro a esta categoría, quitándolo de la anterior si tenía otra.
     * No valida capacidades: eso lo hace el servicio antes de llamar a este método.
     */
    public void agregarLibro(Libro libro) {
        if (libro == null || libros.contains(libro)) {
            return;
        }
        Categoria anterior = libro.getCategoria();
        if (anterior != null && anterior != this) {
            anterior.quitarLibro(libro);
        }
        libros.add(libro);
        libro.asignarCategoria(this);
    }

    public void quitarLibro(Libro libro) {
        if (libros.remove(libro) && libro.getCategoria() == this) {
            libro.asignarCategoria(null);
        }
    }

    /** Cantidad total de libros registrados, en cualquier estado (R2). */
    public int cantidadLibros() {
        return libros.size();
    }

    /**
     * Cantidad de libros de un tipo que no están en estado final, es decir, no Retirados (R3).
     */
    public long contarActivos(Class<? extends Libro> tipo) {
        return libros.stream()
                .filter(tipo::isInstance)
                .filter(libro -> !libro.estaRetirado())
                .count();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
