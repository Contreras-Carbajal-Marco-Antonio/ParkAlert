# ParkAlert

Estacionamiento inteligente en tiempo real. App Android (Kotlin + Jetpack Compose, **MVVM**) con un
**servidor de API REST en Spring Boot** (`backend/parkalert-api`), basada en el prototipo interactivo del proyecto.

## Roles y pantallas

| Rol | Pantalla | Operación |
|-----|----------|-----------|
| Ambos | Login (selector de perfil), Registro, Recuperar contraseña (código por **correo**) | AUTH / CREATE / UPDATE |
| Cliente | **Explorar**: mapa (MapLibre) o lista, búsqueda, filtros *Todos / Calle Gratis / Cocheras* | READ |
| Cliente | Detalle del lugar + **Reservar / Voy para allá** (descuenta un cupo) | CREATE + UPDATE |
| Cliente | **Mi Reserva**: Ya llegué / Finalizar y salir / Cancelar (+1 cupo), editar vehículo, cerrar sesión | UPDATE / DELETE |
| Cliente | **Liberar Calle**: publica un lugar gratuito con la ubicación GPS | CREATE |
| Anfitrión | **Mis Espacios**: Libre/Ocupado, cupos [-]/[+], editar, eliminar, clientes en camino (Dar salida +1) | READ / UPDATE / DELETE |
| Anfitrión | **Publicar / Editar** estacionamiento (Por hora / Tiempo libre / Gratis, GPS) | CREATE / UPDATE |

### Sensores
- **GPS** (`LocationRepository`): ordena los lugares por distancia y captura la ubicación al publicar.
- **Acelerómetro** (`ui/components/MovementDetector.kt`): detecta el patrón de pasos al bajar del auto y pregunta
  *"¿Vas a desocupar tu cajón?"*. El botón **Sensor Mov.** lo simula (útil en el emulador).

### Segundo plano (WorkManager)
- `SyncParkingsWorker`: sincroniza la caché de Room con la API cada 15 min.
- `ReservationNotificationWorker`: notifica al anfitrión cuando un conductor reserva su lugar.

## App Android (arquitectura igual que el proyecto base Memorias)

```
mx.edu.utez.parkalert
├── AppContainer.kt / ParkAlertApplication.kt   -> inyección manual de dependencias
├── data
│   ├── local        -> Room (Parking, Reservation, DAOs) + DataStore (sesión)
│   ├── remote       -> Retrofit (ApiService, RetrofitClient, DTOs)
│   └── repository   -> AuthRepository, ParkingRepository, ReservationRepository, LocationRepository
├── navigation       -> AppRoutes + AppNavGraph (barra inferior según el rol)
├── ui               -> components, screens (9), viewmodels (uno por pantalla)
└── workers          -> WorkManager
```

La URL del servidor está en `RetrofitClient.BASE_URL`:
- Emulador: `http://10.0.2.2:8080/api/v1/` (ya configurada).
- Celular físico: `http://<IP-de-tu-PC>:8080/api/v1/` (misma red Wi-Fi).

## Servidor API REST (Spring Boot 4 + Java 21)

```
backend/parkalert-api/src/main/java/mx/edu/utez/parkalertapi
├── config       -> BCrypt, datos demo
├── controller   -> AuthController, UserController, ParkingController, ReservationController, HostController
├── dto          -> peticiones/respuestas (JSON en snake_case)
├── entity       -> User, Parking, Reservation, PasswordResetCode (JPA)
├── exception    -> errores con formato {"message": "..."}
├── repository   -> Spring Data JPA
├── service      -> AuthService, ParkingService, ReservationService, EmailService (SMTP)
└── util         -> distancia GPS (Haversine)
```

### Ejecutar
```bash
cd backend/parkalert-api
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
./mvnw test                     # pruebas
```
Por defecto usa el perfil **dev** con una base **H2** en `./data` (no hay que instalar nada) y crea los datos
demo del prototipo: `cliente@parkalert.mx` y `admin@parkalert.mx`, contraseña `123`.
Consola de H2: http://localhost:8080/h2-console

### Base de datos real (MySQL) — pendiente
Cuando la BD esté creada se activa el perfil `mysql` (`application-mysql.properties`):
```bash
set DB_URL=jdbc:mysql://localhost:3306/parkalert
set DB_USERNAME=root
set DB_PASSWORD=****
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql
```

### Correo SMTP (código para recuperar contraseña)
1. Con Gmail: activa la verificación en 2 pasos y crea una **contraseña de aplicación**
   (Cuenta de Google → Seguridad → Contraseñas de aplicaciones).
2. Antes de arrancar el servidor define las variables de entorno:
```bash
set MAIL_USERNAME=tucorreo@gmail.com
set MAIL_PASSWORD=abcdefghijklmnop
mvnw.cmd spring-boot:run
```
Otro proveedor: además `MAIL_HOST` y `MAIL_PORT` (por defecto `smtp.gmail.com:587`).
Si `MAIL_USERNAME` está vacío, el servidor **no envía correo** y escribe el código en la consola (modo desarrollo).

El código es de 4 dígitos, se guarda cifrado (BCrypt), vence en 15 minutos, permite 5 intentos y solo se puede
pedir uno nuevo cada 60 segundos.

### Endpoints (`/api/v1`)
| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `auth/login` | Inicia sesión |
| POST | `usuarios` | Registro (cliente o admin) |
| POST | `auth/recovery-code` | Envía el código de 4 dígitos al correo |
| POST | `auth/verify-code` | Valida el código |
| PUT | `usuarios/password` | Restablece la contraseña |
| PUT | `usuarios/{id}/vehiculo` | Actualiza auto y placas |
| GET | `estacionamientos?lat=&lng=` | Lugares abiertos con cupo, ordenados por distancia |
| GET/PUT/DELETE | `estacionamientos/{id}` | Detalle / editar / eliminar |
| POST | `estacionamientos` | Publicar cochera o lugar en calle |
| PUT | `estacionamientos/{id}/estado` | `{"is_open": true}` Libre / Ocupado |
| PUT | `estacionamientos/{id}/cupos` | `{"available_spots": 3}` |
| PUT | `estacionamientos/{id}/reservar` | `{"client_id": 1}` reserva (descuenta un cupo) |
| GET | `reservas?client_id=` | Reservas del cliente |
| PUT/DELETE | `reservas/{id}` | `{"status": "ESTACIONADO"}` / cancelar-finalizar (+1 cupo) |
| GET | `anfitrion/{id}/espacios` | Estacionamientos del anfitrión |
| GET | `anfitrion/{id}/reservas` | Clientes en camino del anfitrión |

> La API aún no usa tokens (JWT); cualquier cliente puede llamar a los endpoints.
