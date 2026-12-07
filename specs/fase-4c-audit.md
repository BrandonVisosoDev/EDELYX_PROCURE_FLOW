# Especificación — Fase 4c: Auditoría de negocio

**Estado:** Aprobada bajo la instrucción del usuario de completar el MVP.

## Alcance
- Registrar cambios de estado en órdenes, facturas, conciliaciones y pagos.
- Los eventos son append-only desde la API: no hay endpoints para editar o eliminar.
- ADMIN puede consultar el historial paginado, con filtro opcional por tipo e ID de entidad.
- Los módulos producen eventos vía `AuditApi` pública; la escritura se realiza dentro de la transacción de negocio para mantener la operación y la auditoría atómicas.

## Requisitos
- **REQ-001:** Cada evento guarda tipo de entidad, ID, acción, usuario autenticado, timestamp de negocio y detalle no sensible.
- **REQ-002:** Auditar creación/edición/envío/decisión/cancelación de órdenes; alta/edición/conciliación/autorización de facturas; registro/cancelación de pagos.
- **REQ-003:** Exponer consulta paginada solo a `ADMIN`; rechazar filtros incompletos y no ofrecer mutaciones de eventos.
- **REQ-004:** Si la auditoría no se puede persistir, la misma transacción de negocio no se confirma.

## Criterios de aceptación
- Las operaciones relevantes dejan el evento correspondiente con el actor correcto.
- Eventos y operación de negocio se confirman o revierten juntos.
- Un usuario no ADMIN recibe 403; entidad inexistente devuelve lista vacía al filtrar.
