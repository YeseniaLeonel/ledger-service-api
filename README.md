# Ledger & Transaction Microservice

Microservicio backend financiero diseñado con altos estándares de robustez, seguridad transaccional e integridad de datos (*money-critical*), implementando patrones como **Transactional Outbox**, **Idempotencia**, **Partida Doble (Double-Entry Bookkeeping)** y **Bloqueo Optimista**.

---

## 🚀 Requisitos Previos e Infraestructura (Docker)

Para que el servicio funcione correctamente, es necesario levantar las instancias de base de datos MySQL y el broker de mensajes RabbitMQ. Puedes iniciarlos fácilmente mediante contenedores de Docker ejecutando los siguientes comandos en tu terminal:

### 1. Levantar RabbitMQ (con consola de administración)
```bash
docker run -d --name mi-rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management

2. Levantar MySQL (Versión 8.0)
Bash
docker run -d --name mi-mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=llantera8699 mysql:8.0
Nota de Esquema: Las tablas requeridas por el microservicio (como cuentas, ledger, idempotencia y outbox) se crean automáticamente al iniciar la aplicación gracias a la configuración de Spring Boot .

⚙️ Configuración y Ejecución
El servicio se encuentra configurado para ejecutarse en el puerto 8087.

Configuración de Jobs Programados
El Job encargado de reconciliación está programado para ejecutarse en un horario nocturno. Puedes modificar esta frecuencia o expresión Cron directamente en tu archivo application.properties:
Properties
constants.schedule.reconciliation.job=0 0 2 * * *

El Job encargado de auditar la ejecucion correcta de las transacciones:
Para verificar su funcionamiento, asegúrate de tener al menos un registro en la tabla outbox_events con el campo en estado PENDING. El proceso tomará el mensaje, lo enviará a RabbitMQ y actualizará su estado a PROCESSED.

SQL
SELECT * FROM outbox_events WHERE status = 'PENDING';

Registrar una Transacción (Endpoint POST)
Para probar el guardado de una transacción, la validación de idempotencia y la generación de eventos en el Outbox, puedes realizar una petición utilizando cURL o tu cliente HTTP preferido (Postman, Insomnia, etc.):

Bash
curl --location 'http://localhost:8087/api/v1/transaction/save' \
--header 'Content-Type: application/json' \
--data '{
    "account_id": "123456789",
    "amount": 200,
    "currency": "MXN",
    "idempotency_key": "4"
}'


📖 Documentación de la API (Swagger UI)
Una vez que la aplicación esté arriba, puedes explorar, probar y validar el contrato completo de la API directamente desde la interfaz gráfica de Swagger:

🔗 URL de Swagger UI: http://localhost:8087/swagger-ui/index.html#/

🧪 Pruebas y Ejemplos de Uso

