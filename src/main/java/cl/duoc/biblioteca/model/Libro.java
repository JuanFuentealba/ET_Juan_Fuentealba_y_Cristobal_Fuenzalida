package cl.duoc.biblioteca.model;

import cl.duoc.biblioteca.exception.BibliotecaException;

import java.time.Year;
import java.util.List;

/**
 * Representa a cualquier libro de la Biblioteca Central (C1).
 * Define los datos comunes y delega en cada tipo de libro el cálculo del
 * valor de reposición (C2) y sus datos particulares.
 * <p>
 * El código es único e inmutable (C5): se valida al crear el libro y no existe
 * ningún método para modificarlo. El estado solo cambia mediante
 * {@link #cambiarEstado(String)}, que respeta las transiciones permitidas (C6).
 */
public abstract class Libro {

    public static final int ANIO_MINIMO = 1450;
    public static final int PAGINAS_MINIMAS = 1;
    public static final int PAGINAS_MAXIMAS = 2000;

    private String codigo;
    private String titulo;
    private String autor;
    private int anioPublicacion;
    private double precio;
    private String estado;

    /** Identificador de la categoría; es lo que se guarda en el JSON. */
    private int idCategoria;
    /** Categoría a la que pertenece (relación N:1). No se serializa. */
    private transient Categoria categoria;

    /**
     * Constructor sin parámetros, requerido para reconstruir objetos desde JSON.
     */
    protected Libro() {
    }

    /**
     * @param prefijo prefijo que debe tener el código según el tipo de libro ("LG" o "LR")
     */
    protected Libro(String prefijo, String codigo, String titulo, String autor,
                    int anioPublicacion, double precio) {
        this.codigo = validarCodigo(prefijo, codigo);
        setTitulo(titulo);
        setAutor(autor);
        setAnioPublicacion(anioPublicacion);
        setPrecio(precio);
        this.estado = Estado.DISPONIBLE;
    }

    // ------------------------------------------------------------------ datos

    public String getCodigo() {
        return codigo;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = exigirTexto(titulo, "El título");
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = exigirTexto(autor, "El autor");
    }

    public int getAnioPublicacion() {
        return anioPublicacion;
    }

    public void setAnioPublicacion(int anioPublicacion) {
        int anioActual = Year.now().getValue();
        if (anioPublicacion < ANIO_MINIMO || anioPublicacion > anioActual) {
            throw new IllegalArgumentException("El año de publicación debe estar entre "
                    + ANIO_MINIMO + " y " + anioActual + ".");
        }
        this.anioPublicacion = anioPublicacion;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        if (!(precio > 0) || Double.isInfinite(precio)) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }
        this.precio = precio;
    }

    public String getEstado() {
        return estado;
    }

    public boolean estaRetirado() {
        return Estado.RETIRADO.equals(estado);
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    /**
     * Solo la usa {@link Categoria} para mantener la relación en ambos sentidos.
     */
    void asignarCategoria(Categoria categoria) {
        this.categoria = categoria;
        this.idCategoria = categoria == null ? 0 : categoria.getIdCategoria();
    }

    // ----------------------------------------------------------------- estados

    /**
     * Cambia el estado del libro validando que la transición esté permitida (C6, C7).
     *
     * @throws BibliotecaException si el estado no existe, el libro ya está Retirado
     *                             o la transición no está permitida
     */
    public void cambiarEstado(String nuevoEstado) throws BibliotecaException {
        if (!Estado.esValido(nuevoEstado)) {
            throw new BibliotecaException("El estado «" + nuevoEstado + "» no existe. Estados válidos: "
                    + String.join(", ", Estado.TODOS) + ".");
        }
        if (estaRetirado()) {
            throw new BibliotecaException("«" + titulo + "» (" + codigo + ") está Retirado. "
                    + "Retirado es un estado definitivo y no admite cambios.");
        }
        if (estado.equals(nuevoEstado)) {
            throw new BibliotecaException("«" + titulo + "» (" + codigo + ") ya se encuentra en estado «"
                    + estado + "».");
        }
        if (!Estado.transicionPermitida(estado, nuevoEstado)) {
            throw new BibliotecaException("Cambio de estado no permitido: de «" + estado + "» a «"
                    + nuevoEstado + "». Desde «" + estado + "» solo se puede pasar a: "
                    + String.join(", ", Estado.destinosDesde(estado)) + ".");
        }
        this.estado = nuevoEstado;
    }

    /**
     * Presta el libro. Solo se pueden prestar libros Disponibles.
     */
    public void prestar() throws BibliotecaException {
        if (!Estado.DISPONIBLE.equals(estado)) {
            throw new BibliotecaException("No se puede prestar «" + titulo + "» (" + codigo
                    + "): su estado es «" + estado + "» y solo se pueden prestar libros Disponibles.");
        }
        cambiarEstado(Estado.PRESTADO);
    }

    /**
     * Registra la devolución del libro. Solo se pueden devolver libros Prestados.
     */
    public void devolver() throws BibliotecaException {
        if (!Estado.PRESTADO.equals(estado)) {
            throw new BibliotecaException("No se puede registrar la devolución de «" + titulo + "» ("
                    + codigo + "): su estado es «" + estado + "» y no se encuentra Prestado.");
        }
        cambiarEstado(Estado.DISPONIBLE);
    }

    // ------------------------------------------------------------ modificación

    /**
     * Copia los datos modificables de otro libro validado del mismo tipo.
     * El código no se puede modificar, por lo que debe ser el mismo.
     */
    public void actualizarDatos(Libro otro) {
        if (otro == null || otro.getClass() != getClass()) {
            throw new IllegalArgumentException("Los datos nuevos deben corresponder al mismo tipo de libro.");
        }
        if (!codigo.equals(otro.codigo)) {
            throw new IllegalArgumentException("No se permite modificar el código de un libro.");
        }
        this.titulo = otro.titulo;
        this.autor = otro.autor;
        this.anioPublicacion = otro.anioPublicacion;
        this.precio = otro.precio;
        copiarDatosEspecificos(otro);
    }

    /** Copia los datos propios de cada subtipo (páginas, género o área). */
    protected abstract void copiarDatosEspecificos(Libro otro);

    // ---------------------------------------------------- comportamiento por tipo

    /**
     * Calcula el valor de reposición según las reglas de cada tipo de libro (C2).
     */
    public abstract double calcularValorReposicion();

    /** Nombre del tipo de libro ("Libro General" o "Libro de Referencia"). */
    public abstract String getTipo();

    public abstract int getNumeroPaginas();

    public abstract void setNumeroPaginas(int numeroPaginas);

    /** Género (libro general) o área de conocimiento (libro de referencia). */
    public abstract String getClasificacion();

    public abstract void setClasificacion(String clasificacion);

    /** Máximo de libros activos de este tipo por categoría (R3). */
    public abstract int getCapacidadPorCategoria();

    // ----------------------------------------------------------------- ayudas

    /** Primeras líneas de la ficha, comunes a todos los tipos de libro. */
    protected String fichaComun(String encabezado) {
        String nombreCategoria = categoria == null ? "Sin categoría" : categoria.getNombre();
        return encabezado + "\n"
                + "----------------------------------------\n"
                + "Código: " + codigo + "\n"
                + "Título: " + titulo + "\n"
                + "Autor: " + autor + "\n"
                + "Año de publicación: " + anioPublicacion + "\n"
                + "Categoría: " + nombreCategoria + "\n";
    }

    protected static String exigirTexto(String valor, String etiqueta) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(etiqueta + " es obligatorio.");
        }
        return valor.trim();
    }

    protected static int validarPaginas(int numeroPaginas) {
        if (numeroPaginas < PAGINAS_MINIMAS || numeroPaginas > PAGINAS_MAXIMAS) {
            throw new IllegalArgumentException("El número de páginas debe estar entre "
                    + PAGINAS_MINIMAS + " y " + PAGINAS_MAXIMAS + ".");
        }
        return numeroPaginas;
    }

    /**
     * Valida que el valor pertenezca a una lista cerrada y devuelve la forma oficial de la opción.
     */
    protected static String validarOpcion(String valor, List<String> opciones, String etiqueta) {
        String texto = exigirTexto(valor, etiqueta);
        for (String opcion : opciones) {
            if (opcion.equalsIgnoreCase(texto)) {
                return opcion;
            }
        }
        throw new IllegalArgumentException(etiqueta + " «" + texto + "» no es válido. Opciones: "
                + String.join(", ", opciones) + ".");
    }

    private static String validarCodigo(String prefijo, String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException("El código es obligatorio.");
        }
        String limpio = codigo.trim().toUpperCase();
        if (!limpio.matches("^" + prefijo + "-\\d{4}$")) {
            throw new IllegalArgumentException("El código «" + limpio + "» no es válido. "
                    + "Debe tener el formato " + prefijo + "-0001 (prefijo " + prefijo + ", guion y 4 dígitos).");
        }
        return limpio;
    }

    @Override
    public String toString() {
        return codigo + " - " + titulo;
    }
}
