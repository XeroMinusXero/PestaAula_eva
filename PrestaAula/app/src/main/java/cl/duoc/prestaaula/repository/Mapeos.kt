package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.EquipoBody
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.PrestamoDto
import cl.duoc.prestaaula.data.room.EquipoEntity
import cl.duoc.prestaaula.data.room.PrestamoEntity
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.model.aBd
import cl.duoc.prestaaula.model.desdeBd
import cl.duoc.prestaaula.model.desdeServidor

/* Conversiones: JSON del servidor (DTO) -> Room (Entity) -> pantallas (modelo). */

internal fun EquipoDto.aEntidad() = EquipoEntity(
    id = id, codigoInterno = codigoInterno, tipo = tipo, marca = marca,
    estado = estado, ubicacion = ubicacion, remotoId = remotoId
)

internal fun EquipoEntity.aModelo() = Equipo(
    id = id, codigoInterno = codigoInterno, tipo = tipo, marca = marca,
    estado = runCatching { EstadoEquipo.valueOf(estado) }.getOrDefault(EstadoEquipo.EN_MANTENCION),
    ubicacion = ubicacion, remotoId = remotoId
)

internal fun Equipo.aBody() = EquipoBody(
    codigoInterno = codigoInterno.trim().uppercase(),
    tipo = tipo.trim(),
    marca = marca.trim(),
    ubicacion = ubicacion?.trim()?.ifBlank { null }
)

internal fun PrestamoDto.aEntidad() = PrestamoEntity(
    id = id,
    equipoId = equipoId,
    equipoDescripcion = equipoDescripcion ?: "Equipo $equipoId",
    equipoTipo = equipoTipo.orEmpty(),
    docenteId = docenteId,
    docenteNombre = docenteNombre ?: "Docente $docenteId",
    curso = curso.orEmpty(),
    inicio = inicio.desdeServidor().aBd(),
    fin = fin.desdeServidor().aBd(),
    retiro = retiro?.desdeServidor()?.aBd(),
    devolucion = devolucion?.desdeServidor()?.aBd(),
    estado = estado,
    estadoDevolucion = estadoDevolucion,
    observaciones = observaciones.orEmpty(),
    tieneFoto = tieneFoto,
    confirmaRetiro = confirmaRetiro?.desdeServidor()?.aBd(),
    confirmaDevolucion = confirmaDevolucion?.desdeServidor()?.aBd()
)

internal fun PrestamoEntity.aModelo() = Prestamo(
    id = id, equipoId = equipoId, docenteId = docenteId, curso = curso,
    inicio = inicio.desdeBd(), fin = fin.desdeBd(),
    retiro = retiro?.desdeBd(), devolucion = devolucion?.desdeBd(),
    estado = runCatching { EstadoPrestamo.valueOf(estado) }.getOrDefault(EstadoPrestamo.CANCELADO),
    estadoDevolucion = estadoDevolucion?.let { e -> runCatching { EstadoDevolucion.valueOf(e) }.getOrNull() },
    observaciones = observaciones, tieneFoto = tieneFoto,
    confirmacionRetiroDocente = confirmaRetiro?.desdeBd(),
    confirmacionDevolucionDocente = confirmaDevolucion?.desdeBd()
)

internal fun PrestamoEntity.aDetalle() = PrestamoDetalle(
    prestamo = aModelo(),
    equipoDescripcion = equipoDescripcion,
    docenteNombre = docenteNombre,
    equipoTipo = equipoTipo
)
