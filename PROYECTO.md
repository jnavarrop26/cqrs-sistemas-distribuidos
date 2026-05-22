# Sistema de Check-in con CQRS — Spring Boot + Apache Kafka

## Descripción general

Este proyecto implementa el patrón **CQRS (Command Query Responsibility Segregation)** sobre una arquitectura de microservicios construida con **Spring Boot**. El caso de uso es el registro de ingresos a un evento masivo: un comprador adquiere su boleta, el sistema la registra, la distribuye a través de Kafka y cada servicio consumidor actúa de forma completamente independiente.

La separación entre escritura y lectura es total. Ningún componente se comunica directamente con otro — toda la coordinación ocurre a través del broker **Apache Kafka**.

---

## Stack tecnológico

| Capa | Tecnología | Infraestructura |
|---|---|---|
| Framework | Spring Boot 3.x | Local |
| Broker de mensajes | Apache Kafka | Contenedor Docker |
| Base de datos Command | PostgreSQL | Neon (cloud) |
| Base de datos Query | MongoDB | Atlas o instancia existente |
| Caché / Detección | Redis | Local o contenedor |
| Generación de ID | `java.util.UUID` | — |
| Vistas HTML | Thymeleaf | — |
| Lenguaje | Java 17+ | — |

---

## Infraestructura y conexiones

### Apache Kafka — Docker

Kafka corre en un contenedor Docker. La configuración del broker en cada microservicio Spring Boot apunta al contenedor. Si los microservicios corren fuera de Docker (directo en la JVM local):

```properties
# application.properties — todos los microservicios
spring.kafka.bootstrap-servers=localhost:9092
```

Si en algún momento los microservicios también se conteinerizan en la misma red Docker:

```properties
spring.kafka.bootstrap-servers=kafka:9092
```

### PostgreSQL — Neon

La base de datos del Componente 1 está alojada en **Neon**, una base de datos PostgreSQL serverless en la nube. La cadena de conexión para el `application.properties` del Check-in Service tiene la siguiente forma:

```properties
# Componente 1 — Check-in Service
spring.datasource.url=jdbc:postgresql://<host>.neon.tech/<dbname>?sslmode=require
spring.datasource.username=<usuario>
spring.datasource.password=<password>
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
```

### MongoDB — conexión existente

La base de datos del Componente 2 ya cuenta con una conexión establecida. La configuración en el `application.properties` del Event Viewer:

```properties
# Componente 2 — Event Viewer
spring.data.mongodb.uri=mongodb+srv://<usuario>:<password>@<cluster>.mongodb.net/<dbname>
spring.data.mongodb.database=<dbname>
```

---

## Tabla SQL única

Toda la información de una compra se persiste en una sola tabla en PostgreSQL. El `boleta_id` es generado por Java usando `UUID.randomUUID()` — nunca existe antes del registro, se crea como consecuencia de una compra exitosa.

```sql
CREATE TABLE checkins (
    boleta_id    VARCHAR(36)  PRIMARY KEY,
    nombre       VARCHAR(100) NOT NULL,
    cedula       VARCHAR(12)  NOT NULL,
    correo       VARCHAR(100) NOT NULL,
    telefono     VARCHAR(10)  NOT NULL,
    ciudad       VARCHAR(50)  NOT NULL,
    puerta       SMALLINT     NOT NULL,
    tipo         VARCHAR(20)  NOT NULL,
    ingresado_en TIMESTAMP    DEFAULT NOW()
);
```

---

## Componente 1 — Check-in Service (Command)

### Responsabilidad

Es el único punto de entrada del sistema. Recibe las solicitudes de compra, valida los datos, genera el ID de la boleta, persiste el registro y publica el evento en Kafka. **No expone endpoints de lectura.**

### Tecnología

- **Spring Boot** con Spring Web y Spring Data JPA
- **PostgreSQL en Neon** como base de datos transaccional (cloud, serverless)
- **Spring Kafka** para publicación de eventos

### Endpoint

```
POST /checkins
Content-Type: application/json
```

**Cuerpo de la petición:**
```json
{
  "nombre":   "Ana Torres",
  "cedula":   "1023456789",
  "correo":   "ana@correo.com",
  "telefono": "3001234567",
  "ciudad":   "Bogotá",
  "puerta":   3,
  "tipo":     "GENERAL"
}
```

**Respuesta exitosa (`201 Created`):**
```json
{
  "boleta_id":    "550e8400-e29b-41d4-a716-446655440000",
  "ingresado_en": "2025-05-21T19:42:00Z"
}
```

### Flujo interno

1. Recibe el `POST` con los datos del comprador.
2. Valida que todos los campos tengan formato correcto (cédula y teléfono solo numéricos, correo con formato válido, ciudad no vacía).
3. Genera el ID de la boleta: `UUID boletaId = UUID.randomUUID();`
4. Persiste el registro completo en PostgreSQL dentro de una transacción.
5. Publica el evento en el tópico `checkin.events` de Kafka.
6. Responde `201 Created` con el `boleta_id` generado.

### Generación del ID

```java
import java.util.UUID;

public class CheckinService {

    public CheckinResponseDTO registrar(CheckinRequestDTO request) {
        UUID boletaId = UUID.randomUUID();
        // persistir y publicar...
        return new CheckinResponseDTO(boletaId.toString());
    }
}
```

### Evento publicado en Kafka

```json
{
  "boleta_id":    "550e8400-e29b-41d4-a716-446655440000",
  "nombre":       "Ana Torres",
  "cedula":       "1023456789",
  "correo":       "ana@correo.com",
  "telefono":     "3001234567",
  "ciudad":       "Bogotá",
  "puerta":       3,
  "tipo":         "GENERAL",
  "ingresado_en": "2025-05-21T19:42:00Z"
}
```

### Principio CQRS aplicado

Este componente **solo escribe**. No tiene ningún `GET`. Si alguien necesita consultar los ingresos, debe hacerlo a través del Componente 2.

---

## Componente 2 — Event Viewer (Query)

### Responsabilidad

Mantener una vista actualizada de todos los ingresos y servirla bajo demanda. Su única fuente de datos es el tópico `checkin.events` de Kafka — nunca recibe escrituras directas ni conoce al Componente 1.

### Tecnología

- **Spring Boot** con Spring Web y Spring Data MongoDB
- **MongoDB** como base de datos optimizada para lectura (conexión ya disponible)
- **Spring Kafka** para consumo de eventos

### Endpoints

```
GET /events
GET /events?ciudad=Bogotá
GET /events?tipo=VIP
GET /events?puerta=3
```

### Flujo interno

1. Un listener de Kafka escucha continuamente el tópico `checkin.events`.
2. Por cada mensaje recibido, inserta o actualiza un documento en MongoDB.
3. Cuando llega una petición `GET /events`, consulta MongoDB y devuelve la lista.

Los pasos 1–2 ocurren en background de forma permanente. El paso 3 es independiente y siempre responde desde datos ya precalculados.

### Documento en MongoDB

```json
{
  "_id":          "550e8400-e29b-41d4-a716-446655440000",
  "nombre":       "Ana Torres",
  "cedula":       "1023456789",
  "correo":       "ana@correo.com",
  "telefono":     "3001234567",
  "ciudad":       "Bogotá",
  "puerta":       3,
  "tipo":         "GENERAL",
  "ingresado_en": "2025-05-21T19:42:00Z"
}
```

### Principio CQRS aplicado

Este componente **solo lee**. No acepta `POST`, `PUT` ni `DELETE`. Su base de datos es completamente independiente de PostgreSQL — puede borrarse y reconstruirse desde cero reprocesando los eventos almacenados en Kafka.

---

## Componente 3 — Duplicate Detector

### Responsabilidad

Detectar si una cédula intenta ingresar más de una vez al evento. Aplica una única regla: si la cédula ya fue vista en `checkin.events`, publica una alerta en `fraud.alerts`. No valida identidad, no verifica pagos, no hace nada más.

### Tecnología

- **Spring Boot** con Spring Kafka
- **Redis** como caché en memoria para verificación de duplicados

### Flujo interno

1. Un listener de Kafka consume el tópico `checkin.events`.
2. Extrae la cédula del evento recibido.
3. Ejecuta `SETNX cedula:<numero> 1` en Redis.
    - Redis devuelve `1` → primera vez, ingreso válido, no hace nada.
    - Redis devuelve `0` → cédula ya existe, publica alerta en `fraud.alerts`.
4. Al crear la llave, asigna un TTL igual a la duración del evento (configurable).

### Operación en Redis

```
SETNX cedula:1023456789 1
EXPIRE cedula:1023456789 14400   ← TTL de 4 horas (duración del evento)
```

### Alerta publicada en `fraud.alerts`

```json
{
  "boleta_id":  "550e8400-e29b-41d4-a716-446655440000",
  "cedula":     "1023456789",
  "nombre":     "Ana Torres",
  "motivo":     "ingreso duplicado",
  "timestamp":  "2025-05-21T20:15:00Z"
}
```

### Principio CQRS aplicado

Este componente es un consumidor autónomo. No sabe nada del Componente 1 ni del 2. Puede apagarse y volver a encender sin que los otros lo noten. Demuestra que Kafka permite múltiples consumidores independientes sobre el mismo flujo de eventos.

---

## Tópicos de Kafka

| Tópico | Productor | Consumidores |
|---|---|---|
| `checkin.events` | Check-in Service | Event Viewer, Duplicate Detector |
| `fraud.alerts` | Duplicate Detector | (disponible para futuros consumidores) |

---

## Flujo completo

```
Comprador llena formulario
        ↓
POST /checkins → Check-in Service
        ↓
Valida datos → Genera UUID → Persiste en PostgreSQL
        ↓
Publica en checkin.events (Kafka)
        ↓
   ┌────┴────┐
   ↓         ↓
Event     Duplicate
Viewer    Detector
(MongoDB) (Redis)
   ↓         ↓
GET /events  fraud.alerts
```

---

## Principio central de CQRS en este sistema

Ningún componente habla directamente con otro. El Command escribe en PostgreSQL y publica en Kafka. El Query escucha Kafka y construye su propia base de datos. El Detector escucha Kafka y actúa de forma autónoma. Si el Componente 2 o el 3 fallan, el Componente 1 sigue registrando compras sin enterarse. Cada servicio puede escalar, desplegarse y fallar de forma completamente independiente.

---

## Vistas HTML con Thymeleaf

Se crean dos vistas HTML usando **Thymeleaf** como motor de plantillas, integrado directamente en Spring Boot mediante la dependencia `spring-boot-starter-thymeleaf`. Cada vista corresponde a uno de los dos lados del patrón CQRS.

### Dependencia Maven

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-thymeleaf</artifactId>
</dependency>
```

---

### Vista 1 — Formulario de compra de boleta

**Ruta:** `src/main/resources/templates/compra.html`
**Corresponde a:** Componente 1 — Check-in Service (Command)
**URL:** `GET /compra`

Esta vista presenta el formulario con los datos del comprador. Al enviarlo hace un `POST /checkins` al Check-in Service. Si el registro es exitoso, Thymeleaf renderiza el UUID generado como confirmación en la misma página.

**Campos del formulario:**

| Campo | Tipo HTML | Validación |
|---|---|---|
| Nombre completo | `text` | Requerido |
| Cédula | `text` | Solo números, requerido |
| Correo electrónico | `email` | Formato válido, requerido |
| Teléfono | `text` | Solo números, requerido |
| Ciudad | `select` | Requerido |
| Puerta de ingreso | `select` | Requerido |
| Tipo de boleta | `select` | Requerido |

**Controlador asociado:**

```java
@Controller
public class CompraController {

    @GetMapping("/compra")
    public String mostrarFormulario(Model model) {
        model.addAttribute("checkinForm", new CheckinRequestDTO());
        return "compra";
    }

    @PostMapping("/checkins")
    public String registrarCompra(@ModelAttribute CheckinRequestDTO form, Model model) {
        CheckinResponseDTO respuesta = checkinService.registrar(form);
        model.addAttribute("boletaId", respuesta.getBoletaId());
        model.addAttribute("nombre", form.getNombre());
        return "compra";
    }
}
```

**Fragmento Thymeleaf del formulario:**

```html
<form th:action="@{/checkins}" th:object="${checkinForm}" method="post">
    <input type="text"  th:field="*{nombre}"   placeholder="Nombre completo" required />
    <input type="text"  th:field="*{cedula}"   placeholder="Cédula"          required />
    <input type="email" th:field="*{correo}"   placeholder="Correo"          required />
    <input type="text"  th:field="*{telefono}" placeholder="Teléfono"        required />
    <select th:field="*{ciudad}">
        <option value="">Selecciona ciudad...</option>
        <option value="Bogotá">Bogotá</option>
        <option value="Medellín">Medellín</option>
        <option value="Cali">Cali</option>
    </select>
    <select th:field="*{puerta}">
        <option value="1">Puerta 1 — Norte</option>
        <option value="2">Puerta 2 — Sur</option>
        <option value="3">Puerta 3 — Este</option>
        <option value="4">Puerta 4 — Oeste</option>
    </select>
    <select th:field="*{tipo}">
        <option value="GENERAL">General</option>
        <option value="VIP">VIP</option>
        <option value="PALCO">Palco</option>
        <option value="ESTUDIANTE">Estudiante</option>
    </select>
    <button type="submit">Registrar compra</button>
</form>

<!-- Confirmación: aparece solo si el registro fue exitoso -->
<div th:if="${boletaId}">
    <p>Compra registrada exitosamente.</p>
    <p>ID de boleta: <strong th:text="${boletaId}"></strong></p>
    <p>Titular: <span th:text="${nombre}"></span></p>
</div>
```

---

### Vista 2 — Listado de ingresos registrados

**Ruta:** `src/main/resources/templates/eventos.html`
**Corresponde a:** Componente 2 — Event Viewer (Query)
**URL:** `GET /eventos`

Esta vista consume el endpoint `GET /events` del Event Viewer y renderiza la lista de ingresos registrados en una tabla HTML. Los datos vienen de MongoDB, no de PostgreSQL. Thymeleaf itera sobre la lista de eventos y construye la tabla dinámicamente.

**Controlador asociado:**

```java
@Controller
public class EventosController {

    @GetMapping("/eventos")
    public String listarEventos(Model model) {
        List<CheckinEventDTO> eventos = eventViewerService.obtenerTodos();
        model.addAttribute("eventos", eventos);
        model.addAttribute("total", eventos.size());
        return "eventos";
    }
}
```

**Fragmento Thymeleaf de la tabla:**

```html
<p>Total de ingresos: <strong th:text="${total}"></strong></p>

<table>
    <thead>
        <tr>
            <th>ID boleta</th>
            <th>Nombre</th>
            <th>Cédula</th>
            <th>Ciudad</th>
            <th>Tipo</th>
            <th>Puerta</th>
            <th>Ingresado en</th>
        </tr>
    </thead>
    <tbody>
        <tr th:each="evento : ${eventos}">
            <td th:text="${evento.boletaId}"></td>
            <td th:text="${evento.nombre}"></td>
            <td th:text="${evento.cedula}"></td>
            <td th:text="${evento.ciudad}"></td>
            <td th:text="${evento.tipo}"></td>
            <td th:text="${evento.puerta}"></td>
            <td th:text="${evento.ingresadoEn}"></td>
        </tr>
    </tbody>
</table>

<!-- Mensaje si no hay registros -->
<p th:if="${#lists.isEmpty(eventos)}">No hay ingresos registrados aún.</p>
```

---

### Estructura de carpetas Thymeleaf

```
src/
└── main/
    ├── java/
    │   └── com.ejemplo.cqrs/
    │       ├── command/
    │       │   └── CompraController.java
    │       └── query/
    │           └── EventosController.java
    └── resources/
        └── templates/
            ├── compra.html     ← Vista formulario (Command)
            └── eventos.html    ← Vista listado    (Query)
```