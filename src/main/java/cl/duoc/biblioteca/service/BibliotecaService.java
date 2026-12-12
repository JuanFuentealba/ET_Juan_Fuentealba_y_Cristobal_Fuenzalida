package cl.duoc.biblioteca.service;

import cl.duoc.biblioteca.exception.BibliotecaException;
import cl.duoc.biblioteca.model.Categoria;
import cl.duoc.biblioteca.model.Estado;
import cl.duoc.biblioteca.model.Libro;
import cl.duoc.biblioteca.model.LibroGeneral;
import cl.duoc.biblioteca.model.LibroReferencia;
import cl.duoc.biblioteca.repository.RepositorioJson;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Reglas de negocio de la biblioteca: registro, consulta, modificación y
 * eliminación de libros y categorías, control de capacidad (R2, R3), códigos
 * únicos (C5), estados (C6) y persistencia en JSON.
 * <p>
 * Todas las vistas comparten la misma instancia ({@link #getInstance()}), de modo que
 * un cambio hecho en una pestaña se refleja de inmediato en la otra.
 */
public class BibliotecaService {

    private static final BibliotecaService INSTANCIA =
            new BibliotecaService(Path.of("datos", "biblioteca.json"));

    private final RepositorioJson repositorio;
    private final ObservableList<Categoria> categorias = FXCollections.observableArrayList();
    private final ObservableList<Libro> libros = FXCollections.observableArrayList();
    private final ObservableList<Categoria> categoriasSoloLectura =
            FXCollections.unmodifiableObservableList(categorias);
    private final ObservableList<Libro> librosSoloLectura =
            FXCollections.unmodifiableObservableList(libros);

    /** Aumenta con cada cambio guardado; las vistas lo observan para refrescar sus tablas. */
    private final IntegerProperty version = new SimpleIntegerProperty();

    public static BibliotecaService getInstance() {
        return INSTANCIA;
    }

    public BibliotecaService(Path archivoDatos) {
        this.repositorio = new RepositorioJson(archivoDatos);
        cargarDatos();
    }

    public ObservableList<Libro> getLibros() {
        return librosSoloLectura;
    }

    public ObservableList<Categoria> getCategorias() {
        return categoriasSoloLectura;
    }

    public ReadOnlyIntegerProperty versionProperty() {
        return version;
    }

    // ------------------------------------------------------------------ libros

    /**
     * Registra un libro nuevo en una categoría. Valida código único, y antes de
     * registrar comprueba la capacidad de la categoría (R2) y por tipo (R3).
     */
    public void registrarLibro(Libro libro, Categoria categoria) throws BibliotecaException {
        if (libro == null) {
            throw new BibliotecaException("No hay datos del libro para registrar.");
        }
        if (categoria == null) {
            throw new BibliotecaException("Debe seleccionar la categoría del libro.");
        }
        if (existeCodigo(libro.getCodigo())) {
            throw new BibliotecaException("El código «" + libro.getCodigo()
                    + "» ya está registrado. Los códigos deben ser únicos.");
        }
        verificarCapacidad(categoria, libro);

        categoria.agregarLibro(libro);
        libros.add(libro);
        guardar();
    }

    /**
     * Modifica un libro existente con los datos de {@code nuevosDatos}, que ya fue
     * validado al construirse. El código no se puede cambiar. Si el libro cambia de
     * categoría, se comprueba la capacidad de la categoría de destino.
     */
    public void modificarLibro(Libro original, Libro nuevosDatos, Categoria categoria) throws BibliotecaException {
        exigirExistente(original);
        if (nuevosDatos == null) {
            throw new BibliotecaException("No hay datos nuevos para modificar el libro.");
        }
        if (categoria == null) {
            throw new BibliotecaException("Debe seleccionar la categoría del libro.");
        }
        if (!original.getCodigo().equals(nuevosDatos.getCodigo())) {
            throw new BibliotecaException("No se permite modificar el código de un libro.");
        }

        boolean cambiaCategoria = original.getCategoria() != categoria;
        if (cambiaCategoria) {
            verificarCapacidad(categoria, original);
        }
        original.actualizarDatos(nuevosDatos);
        if (cambiaCategoria) {
            categoria.agregarLibro(original);
        }
        guardar();
    }

    public void prestar(Libro libro) throws BibliotecaException {
        exigirExistente(libro);
        libro.prestar();
        guardar();
    }

    public void devolver(Libro libro) throws BibliotecaException {
        exigirExistente(libro);
        libro.devolver();
        guardar();
    }

    public void cambiarEstado(Libro libro, String nuevoEstado) throws BibliotecaException {
        exigirExistente(libro);
        libro.cambiarEstado(nuevoEstado);
        guardar();
    }

    public void eliminarLibro(Libro libro) throws BibliotecaException {
        exigirExistente(libro);
        if (Estado.PRESTADO.equals(libro.getEstado())) {
            throw new BibliotecaException("No se puede eliminar «" + libro.getTitulo() + "» ("
                    + libro.getCodigo() + ") porque está Prestado. Registre primero su devolución.");
        }
        if (libro.getCategoria() != null) {
            libro.getCategoria().quitarLibro(libro);
        }
        libros.remove(libro);
        guardar();
    }

    /**
     * Sugiere el siguiente código libre para un prefijo, por ejemplo LG-0005.
     */
    public String siguienteCodigo(String prefijo) {
        int maximo = libros.stream()
                .map(Libro::getCodigo)
                .filter(codigo -> codigo.startsWith(prefijo + "-"))
                .mapToInt(codigo -> Integer.parseInt(codigo.substring(prefijo.length() + 1)))
                .max()
                .orElse(0);
        return String.format("%s-%04d", prefijo, maximo + 1);
    }

    public boolean existeCodigo(String codigo) {
        return libros.stream().anyMatch(libro -> libro.getCodigo().equalsIgnoreCase(codigo));
    }

    // -------------------------------------------------------------- categorías

    public Categoria registrarCategoria(String nombre, String descripcion) throws BibliotecaException {
        Categoria nueva = new Categoria(siguienteIdCategoria(), nombre, descripcion);
        verificarNombreUnico(nueva.getNombre(), null);
        categorias.add(nueva);
        guardar();
        return nueva;
    }

    public void modificarCategoria(Categoria categoria, String nombre, String descripcion)
            throws BibliotecaException {
        if (categoria == null || !categorias.contains(categoria)) {
            throw new BibliotecaException("La categoría seleccionada no existe.");
        }
        // Se valida primero con una copia para no dejar la categoría a medio modificar.
        Categoria validada = new Categoria(categoria.getIdCategoria(), nombre, descripcion);
        verificarNombreUnico(validada.getNombre(), categoria);

        categoria.setNombre(validada.getNombre());
        categoria.setDescripcion(validada.getDescripcion());
        // Reemplazar el elemento por sí mismo avisa a los combos y tablas que muestran el nombre.
        categorias.set(categorias.indexOf(categoria), categoria);
        guardar();
    }

    public void eliminarCategoria(Categoria categoria) throws BibliotecaException {
        if (categoria == null || !categorias.contains(categoria)) {
            throw new BibliotecaException("La categoría seleccionada no existe.");
        }
        if (categoria.cantidadLibros() > 0) {
            throw new BibliotecaException("No se puede eliminar la categoría «" + categoria.getNombre()
                    + "» porque tiene " + categoria.cantidadLibros() + " libro(s) asociado(s).");
        }
        categorias.remove(categoria);
        guardar();
    }

    // ------------------------------------------------------------------ reglas

    /**
     * Comprueba la capacidad antes de registrar un libro en una categoría:
     * R2 (máximo 30 libros en total, en cualquier estado) y
     * R3 (máximo por tipo, sin contar los Retirados).
     */
    private void verificarCapacidad(Categoria categoria, Libro libro) throws BibliotecaException {
        if (categoria.cantidadLibros() >= Categoria.CAPACIDAD_MAXIMA) {
            throw new BibliotecaException("La categoría «" + categoria.getNombre() + "» ya tiene "
                    + categoria.cantidadLibros() + " libros registrados, que es el máximo permitido ("
                    + Categoria.CAPACIDAD_MAXIMA + "). Se cuentan todos los libros, incluso los Retirados.");
        }
        if (!libro.estaRetirado()) {
            long activos = categoria.contarActivos(libro.getClass());
            if (activos >= libro.getCapacidadPorCategoria()) {
                throw new BibliotecaException("La categoría «" + categoria.getNombre() + "» ya tiene "
                        + activos + " libros de tipo «" + libro.getTipo() + "», que es el máximo por categoría ("
                        + libro.getCapacidadPorCategoria() + "). Los libros Retirados no se cuentan.");
            }
        }
    }

    private void exigirExistente(Libro libro) throws BibliotecaException {
        if (libro == null || !libros.contains(libro)) {
            throw new BibliotecaException("El libro seleccionado no existe.");
        }
    }

    private void verificarNombreUnico(String nombre, Categoria excepto) throws BibliotecaException {
        boolean repetido = categorias.stream()
                .anyMatch(c -> c != excepto && c.getNombre().equalsIgnoreCase(nombre));
        if (repetido) {
            throw new BibliotecaException("Ya existe una categoría llamada «" + nombre + "».");
        }
    }

    private int siguienteIdCategoria() {
        return categorias.stream().mapToInt(Categoria::getIdCategoria).max().orElse(0) + 1;
    }

    // ------------------------------------------------------------- persistencia

    private void guardar() throws BibliotecaException {
        version.set(version.get() + 1);
        try {
            repositorio.guardar(categorias, libros);
        } catch (IOException e) {
            throw new BibliotecaException("Los cambios se aplicaron, pero no se pudieron guardar en el "
                    + "archivo JSON: " + e.getMessage(), e);
        }
    }

    private void cargarDatos() {
        if (repositorio.existe()) {
            try {
                RepositorioJson.Contenido contenido = repositorio.cargar();
                categorias.setAll(contenido.categorias());
                libros.setAll(contenido.libros());
                return;
            } catch (IOException e) {
                System.err.println("No se pudo leer el archivo de datos; se usarán los datos de ejemplo. "
                        + e.getMessage());
            }
        }
        sembrarDatosEjemplo();
    }

    /**
     * Datos ficticios iniciales (C8): no corresponden a libros, autores ni bibliotecas reales.
     */
    private void sembrarDatosEjemplo() {
        try {
            Categoria narrativa = new Categoria(1, "Narrativa", "Novelas, cuentos y obras de ficción.");
            Categoria ciencia = new Categoria(2, "Ciencia y tecnología",
                    "Divulgación científica, atlas y obras técnicas.");
            Categoria historia = new Categoria(3, "Historia y sociedad",
                    "Crónicas, estudios históricos y obras sobre la sociedad.");
            categorias.addAll(narrativa, ciencia, historia);

            agregarEjemplo(new LibroGeneral("LG-0001", "Los faroles de Alba Norte", "Marta Quiroga Lemus",
                    2015, 12990, 320, "Novela"), narrativa);
            agregarEjemplo(new LibroGeneral("LG-0002", "Crónicas del valle seco", "Iván Barrientos Soto",
                    2009, 9990, 410, "Historia"), historia);
            agregarEjemplo(new LibroGeneral("LG-0003", "El ritmo de los átomos", "Camila Fuentealba Rojas",
                    2018, 14990, 280, "Ciencia"), ciencia).prestar();
            agregarEjemplo(new LibroGeneral("LG-0004", "Versos de la costa gris", "Tomás Valdebenito Paz",
                    2002, 8990, 150, "Literatura"), narrativa).cambiarEstado(Estado.EN_REVISION);
            agregarEjemplo(new LibroReferencia("LR-0001", "Atlas ilustrado de ecosistemas",
                    "Colectivo Editorial Aurora Sur", 2020, 45990, 900, "Ciencias"), ciencia);
            agregarEjemplo(new LibroReferencia("LR-0002", "Diccionario de términos informáticos",
                    "Rodrigo Sepúlveda Mena", 2021, 32990, 1200, "Tecnología"), ciencia);
            agregarEjemplo(new LibroReferencia("LR-0003", "Enciclopedia de la historia regional",
                    "Patricia Olivares Cid", 2012, 54990, 1800, "Historia"), historia);

            guardar();
        } catch (BibliotecaException e) {
            System.err.println("No se pudieron guardar los datos de ejemplo: " + e.getMessage());
        }
    }

    private Libro agregarEjemplo(Libro libro, Categoria categoria) {
        categoria.agregarLibro(libro);
        libros.add(libro);
        return libro;
    }
}
