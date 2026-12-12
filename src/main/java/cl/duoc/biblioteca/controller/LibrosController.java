package cl.duoc.biblioteca.controller;

import cl.duoc.biblioteca.exception.BibliotecaException;
import cl.duoc.biblioteca.model.Catalogable;
import cl.duoc.biblioteca.model.Categoria;
import cl.duoc.biblioteca.model.Estado;
import cl.duoc.biblioteca.model.Libro;
import cl.duoc.biblioteca.model.LibroGeneral;
import cl.duoc.biblioteca.model.LibroReferencia;
import cl.duoc.biblioteca.service.BibliotecaService;
import cl.duoc.biblioteca.util.Formato;
import cl.duoc.biblioteca.util.Mensajes;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/**
 * Controlador de la pestaña de libros: registro, consulta, modificación,
 * eliminación, cambios de estado y ficha de cada libro.
 */
public class LibrosController {

    private static final String TIPO_GENERAL = "Libro General";
    private static final String TIPO_REFERENCIA = "Libro de Referencia";
    private static final String FILTRO_TODOS = "Todos";

    /** Acción sobre un libro que puede fallar por una regla de negocio. */
    private interface Accion {
        void ejecutar(Libro libro) throws BibliotecaException;
    }

    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtTitulo;
    @FXML private TextField txtAutor;
    @FXML private TextField txtAnio;
    @FXML private TextField txtPrecio;
    @FXML private TextField txtPaginas;
    @FXML private Label lblClasificacion;
    @FXML private ComboBox<String> cmbClasificacion;
    @FXML private ComboBox<Categoria> cmbCategoria;

    @FXML private Button btnRegistrar;
    @FXML private Button btnModificar;

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroEstado;

    @FXML private TableView<Libro> tblLibros;
    @FXML private TableColumn<Libro, String> colCodigo;
    @FXML private TableColumn<Libro, String> colTitulo;
    @FXML private TableColumn<Libro, String> colAutor;
    @FXML private TableColumn<Libro, Integer> colAnio;
    @FXML private TableColumn<Libro, String> colTipo;
    @FXML private TableColumn<Libro, String> colCategoria;
    @FXML private TableColumn<Libro, String> colEstado;
    @FXML private TableColumn<Libro, Double> colPrecio;
    @FXML private TableColumn<Libro, Double> colReposicion;

    @FXML private Button btnPrestar;
    @FXML private Button btnDevolver;
    @FXML private ComboBox<String> cmbNuevoEstado;
    @FXML private Button btnCambiarEstado;
    @FXML private Button btnFicha;
    @FXML private Button btnEliminar;

    @FXML private Label lblMensaje;

    private final BibliotecaService service = BibliotecaService.getInstance();
    private FilteredList<Libro> filtrados;

    /** Evita reaccionar al combo "Tipo" mientras se carga un libro seleccionado en el formulario. */
    private boolean cargandoFormulario;

    @FXML
    public void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList(TIPO_GENERAL, TIPO_REFERENCIA));
        cmbTipo.valueProperty().addListener((obs, anterior, nuevo) -> alCambiarTipo(nuevo));
        cmbCategoria.setItems(service.getCategorias());
        cmbNuevoEstado.setItems(FXCollections.observableArrayList(Estado.TODOS));

        ObservableList<String> estadosFiltro = FXCollections.observableArrayList(FILTRO_TODOS);
        estadosFiltro.addAll(Estado.TODOS);
        cmbFiltroEstado.setItems(estadosFiltro);
        cmbFiltroEstado.setValue(FILTRO_TODOS);

        configurarTabla();
        configurarFiltro();
        configurarBotones();

        // Se refrescan los datos de la tabla tras cada cambio guardado (estado, categoría, nombres...).
        service.versionProperty().addListener((obs, anterior, nueva) -> tblLibros.refresh());
        limpiarCampos();
    }

    // ------------------------------------------------------------ configuración

    private void configurarTabla() {
        colCodigo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getCodigo()));
        colTitulo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTitulo()));
        colAutor.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAutor()));
        colAnio.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAnioPublicacion()));
        colTipo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTipo()));
        colCategoria.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                c.getValue().getCategoria() == null ? "" : c.getValue().getCategoria().getNombre()));
        colEstado.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEstado()));
        colPrecio.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getPrecio()));
        colReposicion.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().calcularValorReposicion()));

        colAnio.setStyle("-fx-alignment: CENTER-RIGHT;");
        colPrecio.setCellFactory(columna -> celdaPesos());
        colReposicion.setCellFactory(columna -> celdaPesos());
        colEstado.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(String estado, boolean vacia) {
                super.updateItem(estado, vacia);
                setText(vacia ? null : estado);
                setStyle(vacia || estado == null ? "" : estiloEstado(estado));
            }
        });
    }

    private TableCell<Libro, Double> celdaPesos() {
        TableCell<Libro, Double> celda = new TableCell<>() {
            @Override
            protected void updateItem(Double monto, boolean vacia) {
                super.updateItem(monto, vacia);
                setText(vacia || monto == null ? null : Formato.pesos(monto));
            }
        };
        celda.setStyle("-fx-alignment: CENTER-RIGHT;");
        return celda;
    }

    private String estiloEstado(String estado) {
        String color = switch (estado) {
            case Estado.DISPONIBLE -> "#1b7a2b";
            case Estado.PRESTADO -> "#b9770e";
            case Estado.EN_REVISION -> "#1f618d";
            default -> "#7f8c8d";
        };
        return "-fx-font-weight: bold; -fx-text-fill: " + color + ";";
    }

    private void configurarFiltro() {
        filtrados = new FilteredList<>(service.getLibros(), libro -> true);
        SortedList<Libro> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tblLibros.comparatorProperty());
        tblLibros.setItems(ordenados);

        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> aplicarFiltro());
        cmbFiltroEstado.valueProperty().addListener((obs, anterior, nuevo) -> aplicarFiltro());
    }

    private void configurarBotones() {
        ReadOnlyObjectProperty<Libro> seleccion = tblLibros.getSelectionModel().selectedItemProperty();

        // Con un libro seleccionado el formulario está en modo "modificar": no se registra uno nuevo
        // ni se cambian el tipo y el código (el código es inmutable).
        btnRegistrar.disableProperty().bind(seleccion.isNotNull());
        cmbTipo.disableProperty().bind(seleccion.isNotNull());
        txtCodigo.disableProperty().bind(seleccion.isNotNull());

        btnModificar.disableProperty().bind(seleccion.isNull());
        btnPrestar.disableProperty().bind(seleccion.isNull());
        btnDevolver.disableProperty().bind(seleccion.isNull());
        cmbNuevoEstado.disableProperty().bind(seleccion.isNull());
        btnCambiarEstado.disableProperty().bind(seleccion.isNull());
        btnFicha.disableProperty().bind(seleccion.isNull());
        btnEliminar.disableProperty().bind(seleccion.isNull());

        seleccion.addListener((obs, anterior, nuevo) -> {
            if (nuevo != null) {
                cargarEnFormulario(nuevo);
            } else {
                limpiarCampos();
            }
        });
    }

    private void aplicarFiltro() {
        String texto = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();
        String estado = cmbFiltroEstado.getValue();
        boolean todosLosEstados = estado == null || FILTRO_TODOS.equals(estado);

        filtrados.setPredicate(libro ->
                (todosLosEstados || libro.getEstado().equals(estado))
                        && (texto.isEmpty()
                        || libro.getCodigo().toLowerCase().contains(texto)
                        || libro.getTitulo().toLowerCase().contains(texto)
                        || libro.getAutor().toLowerCase().contains(texto)));
    }

    // ---------------------------------------------------------------- acciones

    @FXML
    private void onRegistrar() {
        try {
            exigirCamposObligatorios(true);
            Libro libro = construirLibro(txtCodigo.getText());
            service.registrarLibro(libro, cmbCategoria.getValue());
            aplicarFiltro();
            Mensajes.mostrar(lblMensaje, "«" + libro.getTitulo() + "» (" + libro.getCodigo()
                    + ") registrado correctamente.", true);
            limpiarCampos();
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onModificar() {
        try {
            Libro original = exigirSeleccion();
            exigirCamposObligatorios(false);
            Libro nuevosDatos = construirLibro(original.getCodigo());
            service.modificarLibro(original, nuevosDatos, cmbCategoria.getValue());
            aplicarFiltro();
            Mensajes.mostrar(lblMensaje, "«" + original.getTitulo() + "» (" + original.getCodigo()
                    + ") modificado correctamente.", true);
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onPrestar() {
        ejecutarCambioDeEstado(service::prestar);
    }

    @FXML
    private void onDevolver() {
        ejecutarCambioDeEstado(service::devolver);
    }

    @FXML
    private void onCambiarEstado() {
        String nuevoEstado = cmbNuevoEstado.getValue();
        ejecutarCambioDeEstado(libro -> {
            if (nuevoEstado == null) {
                throw new IllegalArgumentException("Seleccione el nuevo estado.");
            }
            service.cambiarEstado(libro, nuevoEstado);
        });
    }

    @FXML
    private void onVerFicha() {
        try {
            Libro libro = exigirSeleccion();
            if (libro instanceof Catalogable catalogable) {
                TextArea ficha = new TextArea(catalogable.generarFicha());
                ficha.setEditable(false);
                ficha.setStyle("-fx-font-family: monospace;");
                ficha.setPrefColumnCount(48);
                ficha.setPrefRowCount(11);

                Alert dialogo = new Alert(Alert.AlertType.INFORMATION);
                dialogo.setTitle("Ficha del libro");
                dialogo.setHeaderText(null);
                dialogo.getDialogPane().setContent(ficha);
                dialogo.showAndWait();
            }
        } catch (IllegalArgumentException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onEliminar() {
        try {
            Libro libro = exigirSeleccion();
            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Desea eliminar «" + libro.getTitulo() + "» (" + libro.getCodigo() + ")?",
                    ButtonType.OK, ButtonType.CANCEL);
            confirmacion.setHeaderText(null);
            if (confirmacion.showAndWait().filter(boton -> boton == ButtonType.OK).isEmpty()) {
                return;
            }
            service.eliminarLibro(libro);
            Mensajes.mostrar(lblMensaje, "«" + libro.getTitulo() + "» (" + libro.getCodigo()
                    + ") eliminado correctamente.", true);
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onLimpiar() {
        tblLibros.getSelectionModel().clearSelection();
        limpiarCampos();
        lblMensaje.setText("");
    }

    private void ejecutarCambioDeEstado(Accion accion) {
        try {
            Libro libro = exigirSeleccion();
            String estadoAnterior = libro.getEstado();
            accion.ejecutar(libro);
            aplicarFiltro();
            Mensajes.mostrar(lblMensaje, "«" + libro.getTitulo() + "» (" + libro.getCodigo()
                    + "): estado cambiado de «" + estadoAnterior + "» a «" + libro.getEstado() + "».", true);
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    // -------------------------------------------------------------- formulario

    private void alCambiarTipo(String tipo) {
        boolean general = TIPO_GENERAL.equals(tipo);
        lblClasificacion.setText(tipo == null ? "Género / Área:" : general ? "Género:" : "Área de conocimiento:");
        if (cargandoFormulario) {
            return;
        }
        cmbClasificacion.setItems(opcionesClasificacion(tipo));
        cmbClasificacion.setValue(null);
        if (tipo != null) {
            // Se propone el siguiente código libre; el usuario puede cambiarlo antes de registrar.
            txtCodigo.setText(service.siguienteCodigo(general ? LibroGeneral.PREFIJO : LibroReferencia.PREFIJO));
        }
    }

    private ObservableList<String> opcionesClasificacion(String tipo) {
        if (TIPO_GENERAL.equals(tipo)) {
            return FXCollections.observableArrayList(LibroGeneral.GENEROS);
        }
        if (TIPO_REFERENCIA.equals(tipo)) {
            return FXCollections.observableArrayList(LibroReferencia.AREAS);
        }
        return FXCollections.observableArrayList();
    }

    private void cargarEnFormulario(Libro libro) {
        cargandoFormulario = true;
        try {
            String tipo = libro instanceof LibroGeneral ? TIPO_GENERAL : TIPO_REFERENCIA;
            cmbTipo.setValue(tipo);
            cmbClasificacion.setItems(opcionesClasificacion(tipo));
            txtCodigo.setText(libro.getCodigo());
            txtTitulo.setText(libro.getTitulo());
            txtAutor.setText(libro.getAutor());
            txtAnio.setText(String.valueOf(libro.getAnioPublicacion()));
            txtPrecio.setText(String.valueOf(Math.round(libro.getPrecio())));
            txtPaginas.setText(String.valueOf(libro.getNumeroPaginas()));
            cmbClasificacion.setValue(libro.getClasificacion());
            cmbCategoria.setValue(libro.getCategoria());
        } finally {
            cargandoFormulario = false;
        }
    }

    private void limpiarCampos() {
        cmbTipo.setValue(null);
        cmbClasificacion.setItems(FXCollections.observableArrayList());
        cmbClasificacion.setValue(null);
        cmbCategoria.setValue(null);
        txtCodigo.clear();
        txtTitulo.clear();
        txtAutor.clear();
        txtAnio.clear();
        txtPrecio.clear();
        txtPaginas.clear();
    }

    /**
     * Revisa que ningún campo obligatorio esté vacío, en el orden del formulario (C7).
     */
    private void exigirCamposObligatorios(boolean incluirCodigo) {
        String tipo = cmbTipo.getValue();
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de libro es obligatorio.");
        }
        if (incluirCodigo) {
            exigir(txtCodigo, "El código");
        }
        exigir(txtTitulo, "El título");
        exigir(txtAutor, "El autor");
        exigir(txtAnio, "El año de publicación");
        exigir(txtPrecio, "El precio");
        exigir(txtPaginas, "El número de páginas");
        if (cmbClasificacion.getValue() == null) {
            throw new IllegalArgumentException(
                    (TIPO_GENERAL.equals(tipo) ? "El género" : "El área de conocimiento") + " es obligatorio.");
        }
        if (cmbCategoria.getValue() == null) {
            throw new IllegalArgumentException("La categoría es obligatoria.");
        }
    }

    private void exigir(TextField campo, String etiqueta) {
        if (campo.getText() == null || campo.getText().isBlank()) {
            throw new IllegalArgumentException(etiqueta + " es obligatorio.");
        }
    }

    /**
     * Crea un libro con los datos del formulario. El constructor del modelo valida
     * cada dato (año, precio, páginas, listas cerradas, formato del código).
     */
    private Libro construirLibro(String codigo) {
        int anio = leerEntero(txtAnio, "El año de publicación");
        double precio = leerDecimal(txtPrecio, "El precio");
        int paginas = leerEntero(txtPaginas, "El número de páginas");
        String clasificacion = cmbClasificacion.getValue();

        if (TIPO_GENERAL.equals(cmbTipo.getValue())) {
            return new LibroGeneral(codigo, txtTitulo.getText(), txtAutor.getText(),
                    anio, precio, paginas, clasificacion);
        }
        return new LibroReferencia(codigo, txtTitulo.getText(), txtAutor.getText(),
                anio, precio, paginas, clasificacion);
    }

    private Libro exigirSeleccion() {
        Libro libro = tblLibros.getSelectionModel().getSelectedItem();
        if (libro == null) {
            throw new IllegalArgumentException("Seleccione un libro de la tabla.");
        }
        return libro;
    }

    private int leerEntero(TextField campo, String etiqueta) {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(etiqueta + " debe ser un número entero.");
        }
    }

    private double leerDecimal(TextField campo, String etiqueta) {
        // Acepta "12990", "$12.990" o "12990,50": se quitan el símbolo y los puntos de miles.
        String texto = campo.getText().trim().replace("$", "").replace(" ", "")
                .replace(".", "").replace(",", ".");
        try {
            return Double.parseDouble(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(etiqueta + " debe ser un número.");
        }
    }
}
