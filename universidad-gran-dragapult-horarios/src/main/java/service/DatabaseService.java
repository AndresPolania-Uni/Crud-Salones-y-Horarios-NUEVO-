package service;

import model.*;
import util.FileManager;
import java.util.*;

public class DatabaseService {
    private static DatabaseService instance;
    private List<Usuario> usuarios;
    private List<Salon> salones;
    private List<Grupo> grupos;
    private List<Horario> horarios;
    private int horarioIdCounter = 1;
    private int salonIdCounter = 1;

    private DatabaseService() {
        inicializarDatos();
        cargarDatosPersistentes();
    }

    public static DatabaseService getInstance() {
        if (instance == null) {
            instance = new DatabaseService();
        }
        return instance;
    }

    private void cargarDatosPersistentes() {
        // Cargar datos desde archivos
        try {
            this.salones = FileManager.cargarSalones();
            this.horarios = FileManager.cargarHorarios();

            // Actualizar contadores basados en los datos cargados
            if (!salones.isEmpty()) {
                salonIdCounter = salones.stream().mapToInt(Salon::getId).max().orElse(0) + 1;
            }
            if (!horarios.isEmpty()) {
                horarioIdCounter = horarios.stream().mapToInt(Horario::getId).max().orElse(0) + 1;
            }

            System.out.println("Datos cargados: " + salones.size() + " salones, " + horarios.size() + " horarios");

        } catch (Exception e) {
            System.out.println("Error cargando datos persistentes, se usarán datos por defecto: " + e.getMessage());
            // Si hay error, inicializar con datos por defecto
            this.salones = new ArrayList<>();
            this.horarios = new ArrayList<>();
            inicializarSalonesPorDefecto();
        }
    }

    private void inicializarDatos() {
        // Usuario admin por defecto (siempre se crea)
        usuarios = new ArrayList<>();
        usuarios.add(new Usuario("admin", "admin123", "ADMIN"));

        // Inicializar grupos (siempre se crean)
        grupos = new ArrayList<>();
        inicializarGruposYMaterias();

        // Los salones y horarios ya se inicializaron en cargarDatosPersistentes()
        if (salones == null) {
            salones = new ArrayList<>();
        }
        if (horarios == null) {
            horarios = new ArrayList<>();
        }
    }

    private void inicializarSalonesPorDefecto() {
        // Solo se ejecuta si no hay datos guardados
        System.out.println("Inicializando salones por defecto...");
        for (int i = 1; i <= 10; i++) {
            String tipo = (i <= 7) ? "Teoría" : (i <= 9) ? "Laboratorio" : "Computación";
            salones.add(new Salon(salonIdCounter++, "SALÓN " + i, 30, tipo));
        }
    }

    private void inicializarGruposYMaterias() {
        // Grupo Ingeniería de Software
        List<Materia> materiasIngSoftware = Arrays.asList(
                new Materia("Introducción a la Ingeniería", 4, "Teoría"),
                new Materia("Razonamiento Cuantitativo", 4, "Teoría"),
                new Materia("Física Mecánica", 5, "Teoría"),
                new Materia("Lectoescritura", 3, "Teoría"),
                new Materia("Fundamentos de Electrónica", 4, "Laboratorio")
        );
        grupos.add(new Grupo("Ingeniería de Software", materiasIngSoftware));

        // Grupo Medicina
        List<Materia> materiasMedicina = Arrays.asList(
                new Materia("Anatomía", 6, "Teoría"),
                new Materia("Química", 5, "Laboratorio"),
                new Materia("Primeros Auxilios", 4, "Práctica"),
                new Materia("Histología", 4, "Teoría"),
                new Materia("Psicología Médica", 3, "Teoría")
        );
        grupos.add(new Grupo("Medicina", materiasMedicina));

        // Grupo Derecho
        List<Materia> materiasDerecho = Arrays.asList(
                new Materia("Introducción al Derecho", 4, "Teoría"),
                new Materia("Derecho Civil", 5, "Teoría"),
                new Materia("Economía", 4, "Teoría"),
                new Materia("Sociología", 3, "Teoría"),
                new Materia("Teoría del derecho", 4, "Teoría")
        );
        grupos.add(new Grupo("Derecho", materiasDerecho));

        // Grupo Psicología
        List<Materia> materiasPsicologia = Arrays.asList(
                new Materia("Historia de la Psicología", 4, "Teoría"),
                new Materia("Desarrollo del Comportamiento", 4, "Teoría"),
                new Materia("Fundamentos Biológicos del Comportamiento", 5, "Teoría"),
                new Materia("Psicología de la Percepción y las Emociones", 4, "Teoría"),
                new Materia("Estadística", 4, "Teoría")
        );
        grupos.add(new Grupo("Psicología", materiasPsicologia));
    }

    // Métodos CRUD para Usuarios
    public Usuario autenticarUsuario(String username, String password) {
        for (Usuario usuario : usuarios) {
            if (usuario.getUsername().equals(username) && usuario.getPassword().equals(password)) {
                return usuario;
            }
        }
        return null;
    }

    // Métodos CRUD para Salones
    public List<Salon> getSalones() {
        return new ArrayList<>(salones);
    }

    public void agregarSalon(Salon salon) {
        salon.setId(salonIdCounter++);
        salones.add(salon);
        FileManager.guardarSalones(salones);  // GUARDAR DESPUÉS DE AGREGAR
        System.out.println("Salón agregado y guardado. Total: " + salones.size());
    }

    public void actualizarSalon(Salon salonActualizado) {
        for (int i = 0; i < salones.size(); i++) {
            if (salones.get(i).getId() == salonActualizado.getId()) {
                salones.set(i, salonActualizado);
                break;
            }
        }
        FileManager.guardarSalones(salones);  // GUARDAR DESPUÉS DE ACTUALIZAR
        System.out.println("Salón actualizado y guardado.");
    }

    public void eliminarSalon(int id) {
        salones.removeIf(s -> s.getId() == id);
        FileManager.guardarSalones(salones);  // GUARDAR DESPUÉS DE ELIMINAR
        System.out.println("Salón eliminado y guardado. Total: " + salones.size());
    }

    // Métodos CRUD para Horarios
    public List<Horario> getHorarios() {
        return new ArrayList<>(horarios);
    }

    public boolean agregarHorario(Horario horario) {
        // Verificar conflicto de horarios
        boolean conflicto = horarios.stream().anyMatch(h ->
                h.getSalon().getId() == horario.getSalon().getId() &&
                        h.getDia().equals(horario.getDia()) &&
                        haySuperposicionHoraria(h.getHoraInicio(), h.getHoraFin(),
                                horario.getHoraInicio(), horario.getHoraFin())
        );

        if (!conflicto) {
            horario.setId(horarioIdCounter++);
            horarios.add(horario);
            FileManager.guardarHorarios(horarios);  // GUARDAR DESPUÉS DE AGREGAR
            System.out.println("Horario agregado y guardado. Total: " + horarios.size());
            return true;
        }
        return false;
    }

    public boolean haySuperposicionHoraria(String inicio1, String fin1, String inicio2, String fin2) {
        // Implementar lógica de superposición de horarios
        return !(fin1.compareTo(inicio2) <= 0 || inicio1.compareTo(fin2) >= 0);
    }

    public void actualizarHorario(Horario horarioActualizado) {
        for (int i = 0; i < horarios.size(); i++) {
            if (horarios.get(i).getId() == horarioActualizado.getId()) {
                horarios.set(i, horarioActualizado);
                break;
            }
        }
        FileManager.guardarHorarios(horarios);  // GUARDAR DESPUÉS DE ACTUALIZAR
        System.out.println("Horario actualizado y guardado.");
    }

    public void eliminarHorario(int id) {
        horarios.removeIf(h -> h.getId() == id);
        FileManager.guardarHorarios(horarios);  // GUARDAR DESPUÉS DE ELIMINAR
        System.out.println("Horario eliminado y guardado. Total: " + horarios.size());
    }

    // Getters para grupos
    public List<Grupo> getGrupos() {
        return new ArrayList<>(grupos);
    }

    public List<String> getDiasSemana() {
        return Arrays.asList("Lunes", "Martes", "Miércoles", "Jueves", "Viernes");
    }

    public List<String> getHorasDisponibles() {
        List<String> horas = new ArrayList<>();
        for (int i = 7; i <= 19; i++) {
            horas.add(String.format("%02d:00", i));
        }
        return horas;
    }

    // Método adicional para forzar guardado manual (opcional)
    public void guardarTodo() {
        FileManager.guardarSalones(salones);
        FileManager.guardarHorarios(horarios);
        System.out.println("Todos los datos guardados manualmente.");
    }
}