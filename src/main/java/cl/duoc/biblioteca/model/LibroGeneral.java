package cl.duoc.biblioteca.model;

import cl.duoc.biblioteca.util.Formato;

import java.util.List;

/**
 * Libro general de la biblioteca. Código con formato LG-0001.
 * Valor de reposición: precio original más un 10%.
 */
public class LibroGeneral extends Libro implements Catalogable {

    public static final String PREFIJO = "LG";
    public static final int CAPACIDAD_POR_CATEGORIA = 20;
    public static final double RECARGO_REPOSICION = 0.10;
    public static final List<String> GENEROS = List.of("Novela", "Historia", "Ciencia", "Literatura");

    private int numeroPaginas;
    private String genero;

    /**
     * Constructor sin parámetros, requerido para reconstruir objetos desde JSON.
     */
    public LibroGeneral() {
    }

    public LibroGeneral(String codigo, String titulo, String autor, int anioPublicacion,
                        double precio, int numeroPaginas, String genero) {
        super(PREFIJO, codigo, titulo, autor, anioPublicacion, precio);
        setNumeroPaginas(numeroPaginas);
        setGenero(genero);
    }

    @Override
    public int getNumeroPaginas() {
        return numeroPaginas;
    }

    @Override
    public void setNumeroPaginas(int numeroPaginas) {
        this.numeroPaginas = validarPaginas(numeroPaginas);
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = validarOpcion(genero, GENEROS, "El género");
    }

    @Override
    public String getClasificacion() {
        return genero;
    }

    @Override
    public void setClasificacion(String clasificacion) {
        setGenero(clasificacion);
    }

    @Override
    public int getCapacidadPorCategoria() {
        return CAPACIDAD_POR_CATEGORIA;
    }

    @Override
    public double calcularValorReposicion() {
        return getPrecio() * (1 + RECARGO_REPOSICION);
    }

    @Override
    public String getTipo() {
        return "Libro General";
    }

    @Override
    protected void copiarDatosEspecificos(Libro otro) {
        LibroGeneral general = (LibroGeneral) otro;
        this.numeroPaginas = general.numeroPaginas;
        this.genero = general.genero;
    }

    @Override
    public String generarFicha() {
        return fichaComun("FICHA DE LIBRO GENERAL")
                + "Género: " + genero + "\n"
                + "Páginas: " + numeroPaginas + "\n"
                + "Precio: " + Formato.pesos(getPrecio()) + "\n"
                + "Valor de reposición (precio + " + Math.round(RECARGO_REPOSICION * 100) + "%): "
                + Formato.pesos(calcularValorReposicion()) + "\n"
                + "Estado: " + getEstado();
    }
}
