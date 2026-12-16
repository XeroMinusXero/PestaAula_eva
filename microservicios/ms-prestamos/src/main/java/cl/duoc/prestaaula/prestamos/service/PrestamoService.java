package cl.duoc.prestaaula.prestamos.service;

import cl.duoc.prestaaula.prestamos.client.EquipoClient;
import cl.duoc.prestaaula.prestamos.client.FeriadoClient;
import cl.duoc.prestaaula.prestamos.client.UsuarioClient;
import cl.duoc.prestaaula.prestamos.dto.DevolucionRequest;
import cl.duoc.prestaaula.prestamos.dto.EquipoRemoto;
import cl.duoc.prestaaula.prestamos.dto.ReservaRequest;
import cl.duoc.prestaaula.prestamos.dto.UsuarioRemoto;
import cl.duoc.prestaaula.prestamos.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.prestamos.exception.ReglaNegocioException;
import cl.duoc.prestaaula.prestamos.model.EstadoDevolucion;
import cl.duoc.prestaaula.prestamos.model.EstadoPrestamo;
import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.repository.PrestamoRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reglas del préstamo. Aquí viven todas las validaciones: la app solo muestra el mensaje
 * que devuelve este servicio, así todos los teléfonos siguen las mismas reglas.
 */
@Service
public class PrestamoService {

    private static final List<EstadoPrestamo> VIGENTES = List.of(EstadoPrestamo.RESERVADO, EstadoPrestamo.RETIRADO);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Una foto comprimida por la app pesa ~100 KB en Base64; 1,5 MB es un límite holgado. */
    static final int MAX_FOTO = 1_500_000;

    private final PrestamoRepository repository;
    private final EquipoClient equipos;
    private final UsuarioClient usuarios;
    private final FeriadoClient feriados;
    private final Clock reloj;

    public PrestamoService(PrestamoRepository repository, EquipoClient equipos, UsuarioClient usuarios,
                           FeriadoClient feriados, Clock reloj) {
        this.repository = repository;
        this.equipos = equipos;
        this.usuarios = usuarios;
        this.feriados = feriados;
        this.reloj = reloj;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).withNano(0);
    }

    /**
     * Crear una reserva. Orden de validación:
     * 1) datos básicos, 2) feriado, 3) rol docente, 4) bloques válidos y dentro de su horario,
     * 5) equipo disponible, 6) sin choque con otra reserva.
     * synchronized: dos teléfonos que reservan el mismo equipo a la vez no pueden pasar ambos.
     */
    public synchronized Prestamo crear(ReservaRequest datos) {
        LocalDateTime inicio = datos.inicio().withSecond(0).withNano(0);
        LocalDateTime fin = datos.fin().withSecond(0).withNano(0);
        if (!inicio.isBefore(fin)) throw new ReglaNegocioException("El horario es inválido");
        if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
            throw new ReglaNegocioException("La reserva debe estar en un mismo día");
        }
        if (!inicio.isAfter(ahora())) {
            throw new ReglaNegocioException("El horario elegido ya comenzó. Elige un bloque posterior");
        }

        Optional<String> feriado = feriados.feriadoEn(inicio.toLocalDate());
        if (feriado.isPresent()) {
            throw new ReglaNegocioException("El " + inicio.format(FECHA) + " es feriado ("
                    + feriado.get() + "). No hay clases.");
        }

        UsuarioRemoto docente = usuarios.obtener(datos.docenteId());
        if (!"DOCENTE".equals(docente.rol())) {
            throw new ReglaNegocioException("Solo los docentes pueden reservar");
        }

        int desde = BloquesHorarios.indiceInicio(inicio.toLocalTime());
        int hasta = BloquesHorarios.indiceFin(fin.toLocalTime());
        if (desde < 0 || hasta < desde) throw new ReglaNegocioException("Usa bloques escolares válidos");
        int dia = inicio.getDayOfWeek().getValue();
        Set<Integer> asignados = usuarios.horario(datos.docenteId()).stream()
                .filter(b -> b.diaSemana() == dia)
                .map(b -> b.bloque())
                .collect(Collectors.toSet());
        for (int b = desde; b <= hasta; b++) {
            if (!asignados.contains(b)) {
                throw new ReglaNegocioException(
                        "Ese horario no figura en tu disponibilidad docente. Configúralo en Mi horario");
            }
        }

        EquipoRemoto equipo = equipos.obtener(datos.equipoId());
        if (!"DISPONIBLE".equals(equipo.estado())) {
            throw new ReglaNegocioException("El equipo está prestado o en mantención");
        }
        List<Prestamo> vigentes = repository.findByEquipoIdAndEstadoIn(datos.equipoId(), VIGENTES);
        if (ReglasReserva.hayChoque(inicio, fin, vigentes)) {
            throw new ReglaNegocioException("El equipo ya está reservado o permanece prestado");
        }

        Prestamo p = new Prestamo();
        p.setEquipoId(equipo.id());
        p.setEquipoDescripcion(equipo.descripcion());
        p.setEquipoTipo(equipo.tipo());
        p.setDocenteId(docente.id());
        p.setDocenteNombre(docente.nombre());
        p.setCurso(datos.curso().trim());
        p.setInicio(inicio);
        p.setFin(fin);
        p.setEstado(EstadoPrestamo.RESERVADO);
        return repository.save(p);
    }

    public Prestamo obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El préstamo no existe"));
    }

    /** Filtros opcionales: por docente, por equipo o solo los vigentes. Sin filtros: todos. */
    public List<Prestamo> listar(Long docenteId, Long equipoId, boolean soloActivos) {
        if (docenteId != null) return repository.findByDocenteIdOrderByInicioDesc(docenteId);
        if (equipoId != null) return repository.findByEquipoIdOrderByInicioDesc(equipoId);
        if (soloActivos) return repository.findByEstadoInOrderByInicioAsc(VIGENTES);
        return repository.findAllByOrderByInicioDesc();
    }

    public Prestamo cancelar(Long id, Long docenteId) {
        Prestamo p = obtener(id);
        if (!p.getDocenteId().equals(docenteId) || p.getEstado() != EstadoPrestamo.RESERVADO) {
            throw new ReglaNegocioException("Solo se pueden cancelar reservas vigentes");
        }
        p.setEstado(EstadoPrestamo.CANCELADO);
        return repository.save(p);
    }

    /** El encargado CRA entrega el equipo: la reserva pasa a RETIRADO y el equipo a PRESTADO. */
    public synchronized Prestamo entregar(Long id) {
        Prestamo p = obtener(id);
        if (p.getEstado() != EstadoPrestamo.RESERVADO) {
            throw new ReglaNegocioException("Solo se puede entregar una reserva vigente");
        }
        equipos.entregar(p.getEquipoId());
        p.setEstado(EstadoPrestamo.RETIRADO);
        p.setRetiro(ahora());
        return repository.save(p);
    }

    public Prestamo confirmarRetiro(Long id, Long docenteId) {
        Prestamo p = obtener(id);
        if (!p.getDocenteId().equals(docenteId) || p.getEstado() != EstadoPrestamo.RETIRADO
                || p.getConfirmaRetiro() != null) {
            throw new ReglaNegocioException("Solo puedes confirmar un retiro propio y pendiente");
        }
        p.setConfirmaRetiro(ahora());
        return repository.save(p);
    }

    public Prestamo confirmarDevolucion(Long id, Long docenteId) {
        Prestamo p = obtener(id);
        if (!p.getDocenteId().equals(docenteId) || p.getEstado() != EstadoPrestamo.RETIRADO
                || p.getConfirmaRetiro() == null || p.getConfirmaDevolucion() != null) {
            throw new ReglaNegocioException("Primero debes confirmar el retiro del equipo");
        }
        p.setConfirmaDevolucion(ahora());
        return repository.save(p);
    }

    /**
     * El encargado CRA recibe el equipo. Si vuelve con detalles o dañado, el equipo queda
     * EN_MANTENCION y se cancelan sus reservas pendientes.
     */
    public synchronized Prestamo devolver(Long id, DevolucionRequest datos) {
        Prestamo p = obtener(id);
        if (p.getEstado() != EstadoPrestamo.RETIRADO) {
            throw new ReglaNegocioException("Solo se puede recibir un equipo que fue entregado");
        }
        if (p.getConfirmaDevolucion() == null) {
            throw new ReglaNegocioException("El docente debe confirmar la devolución antes de recibirla");
        }
        String observaciones = datos.observaciones() == null ? "" : datos.observaciones().trim();
        boolean conProblemas = datos.estadoDevolucion() != EstadoDevolucion.BUEN_ESTADO;
        if (conProblemas && observaciones.length() < 5) {
            throw new ReglaNegocioException("Describe la incidencia (mínimo 5 caracteres)");
        }
        String foto = datos.fotoBase64();
        if (foto != null && foto.length() > MAX_FOTO) {
            throw new ReglaNegocioException("La foto es demasiado grande");
        }

        equipos.recibir(p.getEquipoId(), conProblemas);
        p.setEstado(EstadoPrestamo.DEVUELTO);
        p.setDevolucion(ahora());
        p.setEstadoDevolucion(datos.estadoDevolucion());
        p.setObservaciones(observaciones);
        p.setFoto(foto == null || foto.isBlank() ? null : foto);
        Prestamo guardado = repository.save(p);

        if (conProblemas) {
            List<Prestamo> pendientes = repository.findByEquipoIdAndEstado(p.getEquipoId(), EstadoPrestamo.RESERVADO);
            pendientes.forEach(r -> r.setEstado(EstadoPrestamo.CANCELADO));
            repository.saveAll(pendientes);
        }
        return guardado;
    }

    /**
     * El encargado CRA dejó el equipo en mantención o lo eliminó del inventario:
     * sus reservas pendientes se cancelan. Devuelve cuántas se cancelaron.
     */
    public int cancelarReservasDeEquipo(Long equipoId) {
        List<Prestamo> pendientes = repository.findByEquipoIdAndEstado(equipoId, EstadoPrestamo.RESERVADO);
        pendientes.forEach(r -> r.setEstado(EstadoPrestamo.CANCELADO));
        repository.saveAll(pendientes);
        return pendientes.size();
    }

    public String foto(Long id) {
        Prestamo p = obtener(id);
        if (!p.isTieneFoto()) throw new RecursoNoEncontradoException("Ese préstamo no tiene foto");
        return p.getFoto();
    }
}
