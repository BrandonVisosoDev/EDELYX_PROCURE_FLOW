# Especificación — Fase 4b: Facturas, conciliación y pagos

**Estado:** Aprobada bajo la instrucción del usuario de completar el MVP
**Módulo:** `payables`; moneda única; sin impuestos, archivos ni pagos automáticos.

## Decisiones para MVP
- `TREASURY` opera facturas y pagos; `ADMIN` puede consultar y administrar el flujo.
- Una factura se asocia a una orden `APPROVED` del mismo proveedor. Para evitar duplicar compromisos, se permite una factura por orden y el número de factura es único por proveedor.
- El servidor calcula el total desde las partidas. La conciliación compara el total facturado con el total aprobado de la orden, sin tolerancia; se conserva el desglose de partidas para consulta.
- Una factura `MISMATCHED` puede corregirse y conciliarse otra vez. Tras autorizarla para pago, sus datos quedan inmutables.
- Se permiten pagos manuales parciales; no se puede exceder el saldo. Al cubrir el total, el estado es `PAID`. Cancelar un pago revierte el saldo y devuelve la factura a `APPROVED_FOR_PAYMENT` cuando queda saldo pendiente.

## Requisitos
- **REQ-001 Registro:** crear y consultar facturas paginadas; validar fechas, partidas, proveedor activo, orden aprobada y unicidad. El total se calcula en servidor.
- **REQ-002 Corrección:** editar solo `REGISTERED` o `MISMATCHED`; al editar, reiniciar a `REGISTERED` y preservar el historial de conciliación.
- **REQ-003 Conciliación:** guardar cada resultado (`MATCHED`/`MISMATCHED`), diferencia firmada, detalle y fecha; solo igualdad exacta habilita pago.
- **REQ-004 Pago:** solo `MATCHED` puede pasar a `APPROVED_FOR_PAYMENT`; Tesorería registra pagos manuales (`TRANSFER`, `CHECK`, `CASH`) y puede cancelar registros, manteniendo el saldo consistente.
- **REQ-005 Permisos:** operaciones restringidas a `TREASURY`/`ADMIN`; errores siguen 400/401/403/404/409. Referencias entre módulos son IDs y las verificaciones pasan por APIs públicas.

## API
- `/api/invoices`: GET paginado, POST crear, GET/PUT `/{id}`, POST `/{id}/match`, POST `/{id}/approve-for-payment`.
- `/api/invoices/{id}/payments`: GET historial y POST registrar pago.
- `/api/payments/{id}/cancel`: cancelar pago registrado.
- `/api/purchase-orders/approved`: lista paginada de órdenes aprobadas para seleccionar en factura.
- Facturas visibles a Tesorería/Admin; ADMIN puede ver todas. Solo Treasury/Admin opera facturas.

## Criterios de aceptación
- Totales calculados por servidor; una factura no cruza proveedores ni excede el total aprobado.
- Una diferencia no conciliada no se puede autorizar ni pagar.
- La suma de pagos activos nunca excede la factura; estado y saldo se actualizan transaccionalmente.
- Historiales de conciliación y pagos conservan trazabilidad; transiciones incompatibles responden 409.
