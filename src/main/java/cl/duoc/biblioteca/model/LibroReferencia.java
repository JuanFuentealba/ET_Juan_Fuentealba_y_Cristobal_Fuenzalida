package cl.duoc.biblioteca.model;

import cl.duoc.biblioteca.util.Formato;

import java.util.List;

/**
 * Libro de referencia de la biblioteca. Código con formato LR-0001.
 * Valor de reposición: precio original más un 30%.
 */
public class LibroReferencia extends Libro implements Catalogable {

    public static final String PREFIJO = "LR";
    public static final int CAPACIDAD_POR_CATEGORIA = 10;
    public static final double RECARGO_REPOSICION = 0.30;
    public static final List<String> AREAS = List.of("Ciencias", "Historia", "Tecnología", "Literatura");

    private int numeroPaginas;
    private String areaConocimiento;

    /**
     * Constructor sin parámetros, requerido para reconstruir objetos desde JSON.
     */
    public LibroReferencia() {
    }

    public LibroReferencia(String codigo, String titulo, String autor, int anioPublicacion,
                           double precio, int numeroPaginas, String areaConocimiento) {
        super(PREFIJO, codigo, titulo, autor, anioPublicacion, precio);
        setNumeroPaginas(numeroPaginas);
        setAreaConocimiento(areaConocimiento);
    }

    @Override
    public int getNumeroPaginas() {
        return numeroPaginas;
    }

    @Override
    public void setNumeroPaginas(int numeroPaginas) {
        this.numeroPaginas = validarPaginas(numeroPaginas);
    }

    public String getAreaConocimiento() {
        return areaConocimiento;
    }

    public void setAreaConocimiento(String areaConocimiento) {
        this.areaConocimiento = validarOpcion(areaConocimiento, AREAS, "El área de conocimiento");
    }

    @Override
    public String getClasificacion() {
        return areaConocimiento;
    }

    @Override
    public void setClasificacion(String clasificacion) {
        setAreaConocimiento(clasificacion);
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
        return "Libro de Referencia";
    }

    @Override
    protected void copiarDatosEspecificos(Libro otro) {
        LibroReferencia referencia = (LibroReferencia) otro;
        this.numeroPaginas = referencia.numeroPaginas;
        this.areaConocimiento = referencia.areaConocimiento;
    }

    @Override
    public String generarFicha() {
        return fichaComun("FICHA DE LIBRO DE REFERENCIA")
                + "Área de conocimiento: " + areaConocimiento + "\n"
                + "Páginas: " + numeroPaginas + "\n"
                + "Precio: " + Formato.pesos(getPrecio()) + "\n"
                + "Valor de reposición (precio + " + Math.round(RECARGO_REPOSICION * 100) + "%): "
                + Formato.pesos(calcularValorReposicion()) + "\n"
                + "Estado: " + getEstado();
    }
}
