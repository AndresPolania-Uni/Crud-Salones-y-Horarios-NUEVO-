package controller;

import model.*;
import service.DatabaseService;
import service.HorarioService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class HorarioController {
    @FXML private TableView<Horario> horarioTable;
    @FXML private TableColumn<Horario, String> colDia;
    @FXML private TableColumn<Horario, String> colHoraInicio;
    @FXML private TableColumn<Horario, String> colHoraFin;
    @FXML private TableColumn<Horario, String> colSalon;
    @FXML private TableColumn<Horario, String> colGrupo;
    @FXML private TableColumn<Horario, String> colMateria;

    @FXML private ComboBox<String> diaComboBox;
    @FXML private ComboBox<String> horaInicioComboBox;
    @FXML private ComboBox<String> horaFinComboBox;
    @FXML private ComboBox<Salon> salonComboBox;
    @FXML private ComboBox<Grupo> grupoComboBox;
    @FXML private ComboBox<Materia> materiaComboBox;

    private DatabaseService databaseService;
    private HorarioService horarioService;
    private ObservableList<Horario> horarioList;

    public HorarioController() {
        this.databaseService = DatabaseService.getInstance();
        this.horarioService = new HorarioService();
    }

    @FXML
    private void initialize() {
        // Configurar tabla
        colDia.setCellValueFactory(new PropertyValueFactory<>("dia"));
        colHoraInicio.setCellValueFactory(new PropertyValueFactory<>("horaInicio"));
        colHoraFin.setCellValueFactory(new PropertyValueFactory<>("horaFin"));
        colSalon.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getSalon().getNombre()));
        colGrupo.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getGrupo().getNombre()));
        colMateria.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getMateria().getNombre()));

        // Configurar ComboBoxes
        diaComboBox.setItems(FXCollections.observableArrayList(databaseService.getDiasSemana()));
        horaInicioComboBox.setItems(FXCollections.observableArrayList(databaseService.getHorasDisponibles()));
        horaFinComboBox.setItems(FXCollections.observableArrayList(databaseService.getHorasDisponibles()));
        salonComboBox.setItems(FXCollections.observableArrayList(databaseService.getSalones()));
        grupoComboBox.setItems(FXCollections.observableArrayList(databaseService.getGrupos()));

        // Configurar cambio de grupo para actualizar materias
        grupoComboBox.setOnAction(event -> actualizarMaterias());

        // Cargar datos
        cargarHorarios();

        // Configurar selección de tabla
        horarioTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> mostrarDetallesHorario(newValue)
        );
    }

    private void actualizarMaterias() {
        Grupo grupoSeleccionado = grupoComboBox.getValue();
        if (grupoSeleccionado != null) {
            materiaComboBox.setItems(FXCollections.observableArrayList(grupoSeleccionado.getMaterias()));
        } else {
            materiaComboBox.setItems(FXCollections.observableArrayList());
        }
    }

    private void cargarHorarios() {
        horarioList = FXCollections.observableArrayList(databaseService.getHorarios());
        horarioTable.setItems(horarioList);
    }

    private void mostrarDetallesHorario(Horario horario) {
        if (horario != null) {
            diaComboBox.setValue(horario.getDia());
            horaInicioComboBox.setValue(horario.getHoraInicio());
            horaFinComboBox.setValue(horario.getHoraFin());
            salonComboBox.setValue(horario.getSalon());
            grupoComboBox.setValue(horario.getGrupo());
            materiaComboBox.setValue(horario.getMateria());
        }
    }

    @FXML
    private void handleAgregarHorario() {
        if (validarCampos()) {
            Horario horario = new Horario(0,
                    diaComboBox.getValue(),
                    horaInicioComboBox.getValue(),
                    horaFinComboBox.getValue(),
                    salonComboBox.getValue(),
                    grupoComboBox.getValue(),
                    materiaComboBox.getValue()
            );

            if (databaseService.agregarHorario(horario)) {
                cargarHorarios();
                limpiarCampos();
                mostrarAlerta("Éxito", "Horario agregado correctamente.", Alert.AlertType.INFORMATION);
            } else {
                mostrarAlerta("Conflicto de Horario",
                        "El salón ya está ocupado en ese horario. Por favor seleccione otro horario o salón.",
                        Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    private void handleActualizarHorario() {
        Horario horarioSeleccionado = horarioTable.getSelectionModel().getSelectedItem();
        if (horarioSeleccionado != null && validarCampos()) {
            // Crear horario temporal para verificar conflicto
            Horario horarioTemporal = new Horario(0,
                    diaComboBox.getValue(),
                    horaInicioComboBox.getValue(),
                    horaFinComboBox.getValue(),
                    salonComboBox.getValue(),
                    grupoComboBox.getValue(),
                    materiaComboBox.getValue()
            );

            // Eliminar temporalmente el horario actual para verificar conflicto
            databaseService.eliminarHorario(horarioSeleccionado.getId());

            if (databaseService.agregarHorario(horarioTemporal)) {
                horarioTemporal.setId(horarioSeleccionado.getId());
                databaseService.actualizarHorario(horarioTemporal);
                cargarHorarios();
                mostrarAlerta("Éxito", "Horario actualizado correctamente.", Alert.AlertType.INFORMATION);
            } else {
                // Revertir eliminación si hay conflicto
                databaseService.agregarHorario(horarioSeleccionado);
                mostrarAlerta("Conflicto de Horario",
                        "El salón ya está ocupado en ese horario. Por favor seleccione otro horario o salón.",
                        Alert.AlertType.ERROR);
            }
        } else {
            mostrarAlerta("Error", "Por favor seleccione un horario para actualizar.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleEliminarHorario() {
        Horario horarioSeleccionado = horarioTable.getSelectionModel().getSelectedItem();
        if (horarioSeleccionado != null) {
            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
            confirmacion.setTitle("Confirmar Eliminación");
            confirmacion.setHeaderText("Eliminar Horario");
            confirmacion.setContentText("¿Está seguro de que desea eliminar este horario?");

            if (confirmacion.showAndWait().get() == ButtonType.OK) {
                databaseService.eliminarHorario(horarioSeleccionado.getId());
                cargarHorarios();
                limpiarCampos();
                mostrarAlerta("Éxito", "Horario eliminado correctamente.", Alert.AlertType.INFORMATION);
            }
        } else {
            mostrarAlerta("Error", "Por favor seleccione un horario para eliminar.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleLimpiar() {
        limpiarCampos();
        horarioTable.getSelectionModel().clearSelection();
    }

    private boolean validarCampos() {
        if (diaComboBox.getValue() == null || horaInicioComboBox.getValue() == null ||
                horaFinComboBox.getValue() == null || salonComboBox.getValue() == null ||
                grupoComboBox.getValue() == null || materiaComboBox.getValue() == null) {
            mostrarAlerta("Error", "Por favor complete todos los campos.", Alert.AlertType.ERROR);
            return false;
        }

        // Validar que la hora de inicio sea antes que la hora de fin
        if (horaInicioComboBox.getValue().compareTo(horaFinComboBox.getValue()) >= 0) {
            mostrarAlerta("Error", "La hora de inicio debe ser anterior a la hora de fin.", Alert.AlertType.ERROR);
            return false;
        }

        return true;
    }

    private void limpiarCampos() {
        diaComboBox.setValue(null);
        horaInicioComboBox.setValue(null);
        horaFinComboBox.setValue(null);
        salonComboBox.setValue(null);
        grupoComboBox.setValue(null);
        materiaComboBox.setValue(null);
    }

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}