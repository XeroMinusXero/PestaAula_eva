package cl.duoc.prestaaula.reservas.service;

import cl.duoc.prestaaula.reservas.client.EquipoClient;
import cl.duoc.prestaaula.reservas.dto.EquipoRemoto;
import cl.duoc.prestaaula.reservas.dto.ReservaRequest;
import cl.duoc.prestaaula.reservas.exception.RecursoNoEncontradoException;
import cl.duoc.prestaaula.reservas.exception.ReglaNegocioException;
import cl.duoc.prestaaula.reservas.model.EstadoReserva;
import cl.duoc.prestaaula.reservas.model.Reserva;
import cl.duoc.prestaaula.reservas.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reglas de reserva en el servidor. Son las mismas de la app (ReglasReserva.kt), pero aquí
 * la decisión es central: dos teléfonos distintos no pueden reservar el mismo equipo a la misma hora.
 */
@Service
public class ReservaService {

    private final ReservaRepository repository;
    private final EquipoClient equipoClient;

    public ReservaService(ReservaRepository repository, EquipoClient equipoClient) {
        this.repository = repository;
        this.equipoClient = equipoClient;
    }

    public List<Reserva> listar(String docenteCorreo) {
        if (docenteCorreo == null || docenteCorreo.isBlank()) {
            return repository.findAllByOrderByInicioAsc();
        }
        return repository.findByDocenteCorreoOrderByInicioAsc(docenteCorreo.trim().toLowerCase());
    }

    @Transactional
    public Reserva crear(ReservaRequest datos) {
        LocalDateTime inicio = datos.inicio();
        LocalDateTime fin = datos.fin();
        if (!inicio.isBefore(fin)) {
            throw new ReglaNegocioException("El horario es inválido");
        }
        if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
            throw new ReglaNegocioException("La reserva debe estar en un mismo día");
        }
        if (!inicio.isAfter(LocalDateTime.now())) {
            throw new ReglaNegocioException("La reserva debe empezar en el futuro");
        }

        // Consulta al otro microservicio.
        EquipoRemoto equipo = equipoClient.obtener(datos.equipoId());
        if (equipo == null) {
            throw new RecursoNoEncontradoException("El equipo no existe en el inventario");
        }
        if ("EN_MANTENCION".equals(equipo.estado())) {
            throw new ReglaNegocioException("El equipo está en mantención");
        }

        List<Reserva> existentes = repository.findByEquipoIdAndEstado(datos.equipoId(), EstadoReserva.RESERVADO);
        boolean hayChoque = existentes.stream()
                .anyMatch(r -> seSolapan(inicio, fin, r.getInicio(), r.getFin()));
        if (hayChoque) {
            throw new ReglaNegocioException("El equipo ya está reservado en ese horario");
        }

        Reserva reserva = new Reserva(datos.equipoId(), datos.docenteCorreo().trim().toLowerCase(),
                datos.curso().trim(), inicio, fin);
        return repository.save(reserva);
    }

    public Reserva cancelar(Long id) {
        Reserva reserva = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la reserva " + id));
        if (reserva.getEstado() == EstadoReserva.CANCELADO) {
            throw new ReglaNegocioException("La reserva ya estaba cancelada");
        }
        reserva.setEstado(EstadoReserva.CANCELADO);
        return repository.save(reserva);
    }

    public void eliminar(Long id) {
        if (!repository.existsById(id)) {
            throw new RecursoNoEncontradoException("No existe la reserva " + id);
        }
        repository.deleteById(id);
    }

    /**
     * Dos intervalos se solapan si uno empieza antes de que el otro termine.
     * 08:00-08:45 y 08:45-09:30 NO se solapan (uno termina justo cuando empieza el otro).
     */
    public static boolean seSolapan(LocalDateTime inicioA, LocalDateTime finA,
                                    LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && inicioB.isBefore(finA);
    }
}
