# Architectural Design & Trade-offs (`DESIGN.md`)

Este documento describe las decisiones de arquitectura, los compromisos (*trade-offs*) asumidos y las delimitaciones de alcance implementadas en el desarrollo del microservicio transaccional.

---

## 1. Arquitectura y Patrones de Diseño

El sistema está diseñado bajo un enfoque robusto y tolerante a fallos para operaciones financieras (*money-critical*), garantizando la integridad de los datos mediante los siguientes patrones clave:

* **Transactional Outbox Pattern:** Para evitar la pérdida de eventos ante caídas de la red o del broker de mensajes (RabbitMQ), los eventos de negocio se persisten en una tabla temporal (`outbox_events`) dentro de la **misma transacción de base de datos** que actualiza las cuentas. Un proceso en segundo plano (`@Scheduled`) se encarga de despacharlos de forma asíncrona.
* **Idempotencia:** Implementada mediante una tabla de registros (`idempotency_records`) que almacena las llaves únicas enviadas por el cliente junto con la respuesta previa, previniendo cobros duplicados en caso de reintentos de red.
* **Partida Doble (Double-Entry Bookkeeping):** Todos los movimientos financieros generan registros inmutables de débito y crédito en la tabla `ledger_entries`, sirviendo como la fuente de la verdad para auditorías y procesos de reconciliación.
* **Bloqueo Optimista (Optimistic Locking):** Se utilizó la anotación `@Version` de JPA para manejar la concurrencia en las cuentas (`accounts`), maximizando el rendimiento al evitar bloqueos pesados en base de datos (`locks`) y previniendo condiciones de carrera (*race conditions*) en saldos simultáneos.

---

## 2. Trade-offs (Compromisos Técnicos)

Toda decisión arquitectónica implica equilibrar ventajas y desventajas. Los principales *trade-offs* de esta implementación son:

* **Consistencia Eventual vs. Inmediatez en el Envío de Eventos:**
  * *Ventaja:* Al desacoplar la publicación de mensajes mediante el patrón Outbox, si RabbitMQ deja de estar disponible temporalmente, la API sigue procesando transacciones con normalidad y guardando los eventos de forma segura en la base de datos.
  * *Desventaja:* Los sistemas consumidores externos experimentarán un retraso mínimo (consistencia eventual) en lugar de recibir el evento de forma estrictamente síncrona en el mismo milisegundo.

* **Bloqueo Optimista vs. Bloqueo Pesimista (`SELECT ... FOR UPDATE`):**
  * *Ventaja:* El bloqueo optimista ofrece un excelente rendimiento y escalabilidad bajo cargas moderadas, evitando cuellos de botella en la base de datos.
  * *Desventaja:* Si existe una concurrencia masiva e inusual intentando modificar la misma cuenta al mismo tiempo, el sistema lanzará excepciones de concurrencia que requerirán una política de reintentos a nivel de aplicación.

---

## 3. Alcance Recortado y Justificación (Scope Cutting)

Debido a las restricciones de tiempo inherentes a una prueba técnica y con el fin de priorizar la calidad, solidez y limpieza de los componentes críticos, se tomaron las siguientes decisiones de recorte y oportunidades de mejora identificadas para una versión futura:

* **Mecanismo Avanzado de Reintentos (Dead Letter Queues / Backoff Exponencial):** Se omitió la implementación de políticas complejas de reintento automático con *Backoff* exponencial para los eventos fallidos del Outbox. Se optó por una gestión basada en estados (`PENDING` / `PROCESSED`), la cual cumple de manera directa y transparente con el objetivo de asegurar la salida de los eventos sin sobreingeniería inicial.
* **Capa de Seguridad y Autenticación (OAuth2 / JWT):** No se incluyeron filtros de seguridad ni validación de tokens en los endpoints REST, ya que el enfoque central de la evaluación técnica recae puramente sobre la integridad transaccional del backend, la concurrencia y la consistencia de los datos financieros.
* **Caché y Almacenamiento en NoSQL para Validación de Transacciones:** Para la validación de transacciones ya ejecutadas, se proyecta en una fase posterior integrar MongoDB o una capa de caché en memoria. Esto evitaría consultar directamente a MySQL de forma repetitiva, optimizando costos de recursos e infraestructura dado que NoSQL resulta menos costoso para consultas masivas de auditoría histórica.
* **Optimización en la Auditoría de Balances por Periodos:** En lugar de procesar la totalidad histórica de los movimientos del ledger para la conciliación, el diseño ideal contempla auditar únicamente los movimientos del mes en curso. Esto se lograría calculando el balance inicial del periodo sumando cargos, abonos y contrastándolo contra el saldo actual de forma acotada.
* **Desacoplamiento de Servicios (Microservicios Independientes para Endpoints y Jobs):** Aunque la lógica operativa gira en torno a las transacciones, lo ideal en una arquitectura distribuida madura sería separar el servicio REST de ingesta de pagos y los procesos en segundo plano (*Jobs* de auditoría/reconciliación) en aplicaciones independientes. Esto permitiría escalar horizontalmente la recepción de transacciones sin comprometer los recursos de cómputo dedicados a los procesos pesados en batch.
* **Gestión de Secretos y Perfiles de Spring Boot:** Se omitió la configuración de administradores de secretos externos (como Vault o AWS Secrets Manager) y la separación rigurosa de perfiles (`application-dev.properties`, `application-prod.properties`), utilizando valores directos o de entorno básicos para acelerar el despliegue local de la prueba técnica.