package controller;

import model.Salon;
import service.DatabaseService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class SalonController {
    @FXML private TableView<Salon> salonTable;
    @FXML private TableColumn<Salon, Integer> colId;
    @FXML private TableColumn<Salon, String> colNombre;
    @FXML private TableColumn<Salon, Integer> colCapacidad;
    @FXML private TableColumn<Salon, String> colTipo;

    @FXML private TextField nombreField;
    @FXML private TextField capacidadField;
    @FXML private ComboBox<String> tipoComboBox;

    private DatabaseService databaseService;
    private ObservableList<Salon> salonList;

    public SalonController() {
        this.databaseService = DatabaseService.getInstance();
    }

    @FXML
    private void initialize() {
        // Configurar tabla
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colCapacidad.setCellValueFactory(new PropertyValueFactory<>("capacidad"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));

        // Configurar ComboBox - CARGAR ITEMS DESDE EL CONTROLADOR
        tipoComboBox.setItems(FXCollections.observableArrayList(
                "Teoría", "Laboratorio", "Computación", "Práctica"
        ));

        // Cargar datos
        cargarSalones();

        // Configurar selección de tabla
        salonTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> mostrarDetallesSalon(newValue)
        );
    }

    private void cargarSalones() {
        salonList = FXCollections.observableArrayList(databaseService.getSalones());
        salonTable.setItems(salonList);
    }

    private void mostrarDetallesSalon(Salon salon) {
        if (salon != null) {
            nombreField.setText(salon.getNombre());
            capacidadField.setText(String.valueOf(salon.getCapacidad()));
            tipoComboBox.setValue(salon.getTipo());
        }
    }

    @FXML
    private void handleAgregarSalon() {
        if (validarCampos()) {
            Salon salon = new Salon(0,
                    nombreField.getText(),
                    Integer.parseInt(capacidadField.getText()),
                    tipoComboBox.getValue()
            );

            databaseService.agregarSalon(salon);
            cargarSalones();
            limpiarCampos();
            mostrarAlerta("Éxito", "Salón agregado correctamente.", Alert.AlertType.INFORMATION);
        }
    }

    @FXML
    private void handleActualizarSalon() {
        Salon salonSeleccionado = salonTable.getSelectionModel().getSelectedItem();
        if (salonSeleccionado != null && validarCampos()) {
            salonSeleccionado.setNombre(nombreField.getText());
            salonSeleccionado.setCapacidad(Integer.parseInt(capacidadField.getText()));
            salonSeleccionado.setTipo(tipoComboBox.getValue());

            databaseService.actualizarSalon(salonSeleccionado);
            cargarSalones();
            mostrarAlerta("Éxito", "Salón actualizado correctamente.", Alert.AlertType.INFORMATION);
        } else {
            mostrarAlerta("Error", "Por favor seleccione un salón para actualizar.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleEliminarSalon() {
        Salon salonSeleccionado = salonTable.getSelectionModel().getSelectedItem();
        if (salonSeleccionado != null) {
            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
            confirmacion.setTitle("Confirmar Eliminación");
            confirmacion.setHeaderText("Eliminar Salón");
            confirmacion.setContentText("¿Está seguro de que desea eliminar el salón: " + salonSeleccionado.getNombre() + "?");

            if (confirmacion.showAndWait().get() == ButtonType.OK) {
                databaseService.eliminarSalon(salonSeleccionado.getId());
                cargarSalones();
                limpiarCampos();
                mostrarAlerta("Éxito", "Salón eliminado correctamente.", Alert.AlertType.INFORMATION);
            }
        } else {
            mostrarAlerta("Error", "Por favor seleccione un salón para eliminar.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleLimpiar() {
        limpiarCampos();
        salonTable.getSelectionModel().clearSelection();
    }

    private boolean validarCampos() {
        if (nombreField.getText().isEmpty() || capacidadField.getText().isEmpty() ||
                tipoComboBox.getValue() == null) {
            mostrarAlerta("Error", "Por favor complete todos los campos.", Alert.AlertType.ERROR);
            return false;
        }

        try {
            int capacidad = Integer.parseInt(capacidadField.getText());
            if (capacidad <= 0) {
                mostrarAlerta("Error", "La capacidad debe ser un número positivo.", Alert.AlertType.ERROR);
                return false;
            }
        } catch (NumberFormatException e) {
            mostrarAlerta("Error", "La capacidad debe ser un número válido.", Alert.AlertType.ERROR);
            return false;
        }

        return true;
    }

    private void limpiarCampos() {
        nombreField.clear();
        capacidadField.clear();
        tipoComboBox.setValue(null);
    }

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}