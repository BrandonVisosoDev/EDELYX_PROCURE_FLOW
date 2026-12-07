# Especificación — Fase 4a: Órdenes de compra y aprobaciones

**Estado:** Aprobada e implementada
**Alcance:** Módulo `purchasing`; no incluye facturas, pagos, auditoría ni frontend.

## Decisiones aprobadas
- La orden se guarda como `DRAFT`; el solicitante la envía explícitamente a aprobación.
- Para el MVP basta una aprobación: un usuario `APPROVER` o `ADMIN`, distinto del solicitante, cuyo límite cubra el total. No se requieren aprobaciones secuenciales.
- `ApprovalLimit` se configura por rol mediante operaciones protegidas para `ADMIN`. No se inventan importes iniciales; sin límite elegible la orden no se puede enviar.
- El servidor calcula importes de líneas y total. El identificador de orden también lo genera el sistema.

## Escenarios y requisitos

1. **Solicitante — crear y enviar (P1).** Como `REQUESTER`, puedo preparar una orden con proveedor, departamento, descripción y líneas, corregirla mientras sea borrador y enviarla cuando esté lista.
   - **REQ-001:** Crear órdenes `DRAFT`; asignar solicitante y departamento desde la identidad autenticada.
   - **REQ-002:** Permitir editar solo borradores propios. Validar proveedor activo, descripción, cantidades y precios positivos; calcular `lineTotal` y `totalAmount` en servidor.
   - **REQ-003:** Al enviar, pasar a `PENDING_APPROVAL` solo si existe un rol aprobador configurado cuyo límite cubra el total; de lo contrario, conservar `DRAFT` y explicar el motivo.
2. **Aprobador — decidir (P1).** Como `APPROVER` o `ADMIN` con límite suficiente, puedo consultar órdenes pendientes y aprobarlas o rechazarlas.
   - **REQ-004:** Registrar decisión, aprobador, comentario y fecha en `ApprovalStep`; aprobar cambia a `APPROVED`, rechazar a `REJECTED`. Rechazar requiere motivo.
   - **REQ-005:** Impedir autoaprobación, decisiones de usuarios sin límite suficiente y decisiones sobre órdenes que ya no estén pendientes.
3. **Administración y consulta (P2).** Como `ADMIN`, puedo configurar límites por rol; los usuarios pueden consultar órdenes según su rol y participación.
   - **REQ-006:** Permitir a `ADMIN` consultar y crear/actualizar (upsert) un límite único por rol; rechazar importes negativos y mantener unicidad por rol.
   - **REQ-007:** El solicitante consulta sus órdenes; `APPROVER` consulta la cola pendiente que puede decidir; `ADMIN` consulta todas.
   - **REQ-008:** Permitir cancelar órdenes propias en `DRAFT` o `PENDING_APPROVAL`; no permitir cancelar órdenes aprobadas o rechazadas.

## Entidades y límites
`PurchaseOrder`, `PurchaseOrderLine`, `ApprovalStep`, `ApprovalLimit`; reutilizar `Role`, `User`, `Department` y la consulta pública de proveedores. Las referencias entre módulos son IDs, sin relaciones JPA cruzadas. Estados permitidos: `DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `REJECTED`, `CANCELLED`.

## Criterios de aceptación
- Una orden enviada nunca puede aprobarse por su solicitante ni por encima del límite del aprobador.
- El total persistido coincide exactamente con la suma de las líneas calculadas por el servidor.
- Solo transiciones válidas cambian el estado; cada aprobación o rechazo queda asociada al usuario que decidió.
- Las operaciones no autorizadas responden `403`; datos inválidos `400`; recursos inexistentes `404`; duplicados o transiciones incompatibles `409`.

## Contrato REST implementado
- `GET/POST /api/purchase-orders`, `GET/PUT /api/purchase-orders/{id}`.
- `POST /api/purchase-orders/{id}/submit`, `/approve`, `/reject` y `/cancel`.
- `GET /api/approval-limits` y `PUT /api/approval-limits/{role}` (solo `ADMIN`).

## Supuestos para el MVP
Moneda única; no hay multi-tenancy, pagos ni facturas en esta fase. Se requiere aprobación para toda orden enviada. El límite se evalúa contra el total completo de la orden.
