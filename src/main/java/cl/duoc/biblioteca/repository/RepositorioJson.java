package cl.duoc.biblioteca.repository;

import cl.duoc.biblioteca.model.Categoria;
import cl.duoc.biblioteca.model.Libro;
import cl.duoc.biblioteca.model.LibroGeneral;
import cl.duoc.biblioteca.model.LibroReferencia;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Guarda y lee categorías y libros en un archivo JSON usando Gson.
 * <p>
 * Los libros se guardan en dos listas (generales y de referencia) para poder
 * reconstruir cada subtipo sin configuración adicional. Cada libro guarda solo
 * el id de su categoría; la relación se rearma al cargar.
 */
public class RepositorioJson {

    /** Datos leídos del archivo, con la relación categoría-libros ya reconstruida. */
    public record Contenido(List<Categoria> categorias, List<Libro> libros) {
    }

    /** Estructura del archivo JSON. */
    private static class Datos {
        List<Categoria> categorias = new ArrayList<>();
        List<LibroGeneral> librosGenerales = new ArrayList<>();
        List<LibroReferencia> librosReferencia = new ArrayList<>();
    }

    private final Path archivo;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public RepositorioJson(Path archivo) {
        this.archivo = archivo;
    }

    public boolean existe() {
        return Files.exists(archivo);
    }

    public Contenido cargar() throws IOException {
        Datos datos;
        try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            datos = gson.fromJson(lector, Datos.class);
        } catch (JsonParseException e) {
            throw new IOException("El archivo " + archivo + " no tiene un formato JSON válido.", e);
        }
        if (datos == null) {
            throw new IOException("El archivo " + archivo + " está vacío.");
        }

        List<Categoria> categorias = datos.categorias == null ? new ArrayList<>() : datos.categorias;
        List<Libro> libros = new ArrayList<>();
        if (datos.librosGenerales != null) {
            libros.addAll(datos.librosGenerales);
        }
        if (datos.librosReferencia != null) {
            libros.addAll(datos.librosReferencia);
        }
        libros.sort(Comparator.comparing(Libro::getCodigo));

        for (Libro libro : libros) {
            Categoria categoria = categorias.stream()
                    .filter(c -> c.getIdCategoria() == libro.getIdCategoria())
                    .findFirst()
                    .orElseThrow(() -> new IOException("El libro " + libro.getCodigo()
                            + " pertenece a una categoría que no existe (id " + libro.getIdCategoria() + ")."));
            categoria.agregarLibro(libro);
        }
        return new Contenido(categorias, libros);
    }

    public void guardar(Collection<Categoria> categorias, Collection<Libro> libros) throws IOException {
        Datos datos = new Datos();
        datos.categorias.addAll(categorias);
        for (Libro libro : libros) {
            if (libro instanceof LibroGeneral general) {
                datos.librosGenerales.add(general);
            } else if (libro instanceof LibroReferencia referencia) {
                datos.librosReferencia.add(referencia);
            }
        }

        Path carpeta = archivo.toAbsolutePath().getParent();
        if (carpeta != null) {
            Files.createDirectories(carpeta);
        }
        Files.writeString(archivo, gson.toJson(datos), StandardCharsets.UTF_8);
    }
}
