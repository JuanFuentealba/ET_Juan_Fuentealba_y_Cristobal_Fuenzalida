package cl.duoc.biblioteca.controller;

import cl.duoc.biblioteca.exception.BibliotecaException;
import cl.duoc.biblioteca.model.Categoria;
import cl.duoc.biblioteca.model.LibroGeneral;
import cl.duoc.biblioteca.model.LibroReferencia;
import cl.duoc.biblioteca.service.BibliotecaService;
import cl.duoc.biblioteca.util.Mensajes;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/**
 * Controlador de la pestaña de categorías (libros-view se encarga de los libros).
 */
public class CategoriasController {

    @FXML private TextField txtNombre;
    @FXML private TextArea txtDescripcion;
    @FXML private Button btnAgregar;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;

    @FXML private TableView<Categoria> tblCategorias;
    @FXML private TableColumn<Categoria, Integer> colId;
    @FXML private TableColumn<Categoria, String> colNombre;
    @FXML private TableColumn<Categoria, String> colDescripcion;
    @FXML private TableColumn<Categoria, String> colTotal;
    @FXML private TableColumn<Categoria, String> colGenerales;
    @FXML private TableColumn<Categoria, String> colReferencia;

    @FXML private Label lblMensaje;

    private final BibliotecaService service = BibliotecaService.getInstance();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getIdCategoria()));
        colNombre.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getNombre()));
        colDescripcion.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getDescripcion()));
        colTotal.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                c.getValue().cantidadLibros() + " / " + Categoria.CAPACIDAD_MAXIMA));
        colGenerales.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                c.getValue().contarActivos(LibroGeneral.class) + " / " + LibroGeneral.CAPACIDAD_POR_CATEGORIA));
        colReferencia.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                c.getValue().contarActivos(LibroReferencia.class) + " / " + LibroReferencia.CAPACIDAD_POR_CATEGORIA));
        colTotal.setSortable(false);
        colGenerales.setSortable(false);
        colReferencia.setSortable(false);
        colId.setStyle("-fx-alignment: CENTER-RIGHT;");
        colTotal.setStyle("-fx-alignment: CENTER;");
        colGenerales.setStyle("-fx-alignment: CENTER;");
        colReferencia.setStyle("-fx-alignment: CENTER;");

        tblCategorias.setItems(service.getCategorias());

        ReadOnlyObjectProperty<Categoria> seleccion = tblCategorias.getSelectionModel().selectedItemProperty();
        btnAgregar.disableProperty().bind(seleccion.isNotNull());
        btnModificar.disableProperty().bind(seleccion.isNull());
        btnEliminar.disableProperty().bind(seleccion.isNull());
        seleccion.addListener((obs, anterior, nueva) -> {
            if (nueva != null) {
                txtNombre.setText(nueva.getNombre());
                txtDescripcion.setText(nueva.getDescripcion());
            } else {
                limpiarCampos();
            }
        });

        // Los conteos cambian cuando se registran, eliminan o retiran libros en la otra pestaña.
        service.versionProperty().addListener((obs, anterior, nueva) -> tblCategorias.refresh());
    }

    @FXML
    private void onAgregar() {
        try {
            Categoria nueva = service.registrarCategoria(txtNombre.getText(), txtDescripcion.getText());
            Mensajes.mostrar(lblMensaje, "Categoría «" + nueva.getNombre() + "» registrada correctamente.", true);
            limpiarCampos();
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onModificar() {
        try {
            Categoria categoria = tblCategorias.getSelectionModel().getSelectedItem();
            if (categoria == null) {
                throw new IllegalArgumentException("Seleccione una categoría de la tabla para modificarla.");
            }
            service.modificarCategoria(categoria, txtNombre.getText(), txtDescripcion.getText());
            Mensajes.mostrar(lblMensaje, "Categoría «" + categoria.getNombre() + "» modificada correctamente.", true);
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onEliminar() {
        try {
            Categoria categoria = tblCategorias.getSelectionModel().getSelectedItem();
            if (categoria == null) {
                throw new IllegalArgumentException("Seleccione una categoría de la tabla para eliminarla.");
            }
            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Desea eliminar la categoría «" + categoria.getNombre() + "»?", ButtonType.OK, ButtonType.CANCEL);
            confirmacion.setHeaderText(null);
            if (confirmacion.showAndWait().filter(boton -> boton == ButtonType.OK).isEmpty()) {
                return;
            }
            service.eliminarCategoria(categoria);
            Mensajes.mostrar(lblMensaje, "Categoría «" + categoria.getNombre() + "» eliminada correctamente.", true);
        } catch (IllegalArgumentException | BibliotecaException e) {
            Mensajes.mostrar(lblMensaje, e.getMessage(), false);
        }
    }

    @FXML
    private void onLimpiar() {
        tblCategorias.getSelectionModel().clearSelection();
        limpiarCampos();
        lblMensaje.setText("");
    }

    private void limpiarCampos() {
        txtNombre.clear();
        txtDescripcion.clear();
    }
}
