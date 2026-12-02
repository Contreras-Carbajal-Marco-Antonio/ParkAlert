# ParkAlert

## Integrantes del equipo

| Nombre                           | Matrícula  |
|----------------------------------|------------|
| Contreras Carbajal Marco Antonio | 20253DS010 |
| Flores Beltran Daniel Jared      | 20243DS034 |
| Rios Aguilar Dulce Janet         | 20243DS048 |

## Descripción

ParkAlert es una app Android para encontrar y compartir estacionamiento en tiempo real.

- **Cliente (conductor):** ve en un mapa o en una lista los lugares disponibles cerca de él, ordenados por distancia
  (GPS) y puede reservar un lugar. Al llegar marca su llegada y al salir libera el cupo.
- **Anfitrión (dueño de cochera):** publica sus espacios, marca si están libres u ocupados, ajusta los cupos y ve
  a los clientes que van en camino.

La app está hecha en Kotlin con Jetpack Compose y arquitectura MVVM. Usa Room como caché local, Retrofit para
consumir la API REST y WorkManager para sincronizar y enviar notificaciones. Con el acelerómetro detecta cuando el
conductor estacionado empieza a caminar y le ofrece liberar su lugar. El servidor está en Spring Boot y vive en su
propio repositorio:
[backend-parkalert](https://github.com/Contreras-Carbajal-Marco-Antonio/backend-parkalert).

## Ejecución

### App Android
1. Abrir el proyecto en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar el módulo `app` en un emulador o en un celular (Android 13+).
3. La URL de la API se configura en `RetrofitClient.BASE_URL`:
   - Servidor desplegado: `http://82.180.161.33/api/v1/` (configurada por defecto)
   - Servidor local desde el emulador: `http://10.0.2.2:8080/api/v1/`

Usuarios de prueba (contraseña `123`): `cliente@parkalert.mx` y `admin@parkalert.mx`.

### Servidor (repositorio backend-parkalert)
```bash
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```
Arranca en `http://localhost:8080` con una base H2 local y los usuarios de prueba.

## Endpoints (`/api/v1`)

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `auth/login` | Iniciar sesión |
| POST | `usuarios` | Registrar usuario (cliente o anfitrión) |
| POST | `auth/recovery-code` | Enviar al correo el código de recuperación |
| POST | `auth/verify-code` | Validar el código |
| PUT | `usuarios/password` | Restablecer la contraseña |
| PUT | `usuarios/{id}/perfil` | Actualizar perfil: nombre, teléfono y auto (cliente) o negocio (anfitrión) |
| PUT | `usuarios/{id}/vehiculo` | Actualizar solo el auto y las placas |
| GET | `estacionamientos?lat=&lng=` | Lugares disponibles, ordenados por distancia |
| POST | `estacionamientos` | Publicar un estacionamiento (anfitrión) |
| GET / PUT / DELETE | `estacionamientos/{id}` | Ver, editar o eliminar un estacionamiento |
| PUT | `estacionamientos/{id}/estado` | Marcar como libre u ocupado |
| PUT | `estacionamientos/{id}/cupos` | Cambiar los cupos disponibles |
| PUT | `estacionamientos/{id}/reservar` | Reservar un lugar |
| GET | `reservas?client_id=` | Reservas del cliente |
| PUT / DELETE | `reservas/{id}` | Cambiar el estado de la reserva o cancelarla |
| GET | `anfitrion/{id}/espacios` | Espacios del anfitrión |
| GET | `anfitrion/{id}/reservas` | Clientes en camino a los espacios del anfitrión |
