# MPAZ PRO 2.0 · Backend

Backend de la app Android **MPAZ PRO 2.0**, ubicado en la carpeta `backend/` del repositorio [MPAZ-PRO-2-App](../README.md) (DSY1105, Desarrollo de Aplicaciones Móviles).

**Integrantes** · Miguel Pasten Medina y Fabián Aguilar

## Microservicios y arquitectura

Los tres módulos son aplicaciones independientes. Usan Java 17, Spring Boot 3.3.5, Spring Web para la API REST, Jakarta Bean Validation para validar los cuerpos JSON y Spring Data JPA con Hibernate para persistir en MySQL 8.4 (Docker), con H2 en archivo como perfil de respaldo. Maven compila los módulos y ejecuta las pruebas unitarias con JUnit 5 y Mockito.

Cada `controller` recibe solicitudes HTTP y valida los DTO de entrada. La capa `service` aplica las reglas de negocio y usa los `repository` de Spring Data JPA para consultar o guardar las entidades de `model`. Los manejadores de `exception` convierten los errores de validación y de negocio en respuestas HTTP.

| Microservicio | Puerto | Entidades y tablas | Base MySQL (Docker) |
|---|---:|---|---|
| `ms-resultados` | 9081 | `Resultado` → `resultados_prueba` | `resultadosdb` en `localhost:3307` |
| `ms-contenidos` | 9082 | `Objetivo` → `objetivos_aprendizaje`, `Actividad` → `actividades` | `contenidosdb` en `localhost:3308` |
| `ms-usuarios` | 9083 | `Usuario` (y sus subclases por rol) → `usuarios`, `Vinculo` → `vinculos_apoderado`, `CodigoRecuperacion` → `codigos_recuperacion` | `usuariosdb` en `localhost:3309` |

Cada servicio tiene su propia base MySQL, definida en `docker-compose.yml` (contenedores `mpaz-db-resultados`, `mpaz-db-contenidos` y `mpaz-db-usuarios`). Los datos viven en volúmenes de Docker, se conservan entre reinicios e Hibernate actualiza el esquema al arrancar. El perfil `h2` conserva la configuración anterior (H2 en el directorio `data/` de cada módulo y consola en `/h2-console`).

Los servicios no se llaman entre sí, con una sola excepción: para saber si un apoderado puede ver los resultados de un estudiante, `ms-resultados` consulta a `ms-usuarios` (`GET /api/usuarios/{apoderadoId}/estudiantes`), porque los vínculos son datos de `ms-usuarios` y copiarlos en otra base los desincronizaría. La URL se configura con `mpaz.usuarios.url` (variable `USUARIOS_URL`, por defecto `http://localhost:9083`). En resultados, `oaId` se guarda como un identificador positivo sin consultar contenidos. En contenidos, `oaId` de una actividad se comprueba contra los objetivos de su propia base.

## API REST

Los listados devuelven arreglos JSON. Para crear o actualizar un recurso envía `Content-Type: application/json` y los campos del cuerpo descritos abajo. El servidor genera el `id` al crear. Al actualizar, el `id` se toma de la ruta.

### Resultados · puerto 9081

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| GET | `/api/resultados` | Lista resultados. Admite los filtros opcionales `estudianteId` y `oaId`. | 200 |
| GET | `/api/resultados/{id}` | Obtiene un resultado. | 200 |
| POST | `/api/resultados` | Crea un resultado. | 201 |
| PUT | `/api/resultados/{id}` | Actualiza un resultado. | 200 |
| DELETE | `/api/resultados/{id}` | Elimina un resultado. | 204 |

Si se envían ambos filtros, prevalece `estudianteId`, que se compara con `estudianteFicticioId`. En el cuerpo, los cinco campos son obligatorios. `estudianteFicticioId` y `oaId` deben ser enteros positivos, `puntaje` un entero mayor o igual a cero, `intentosUsados` un entero entre 1 y 5 inclusive y `fechaRegistro` un entero largo positivo.

### Objetivos · puerto 9082

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| GET | `/api/objetivos` | Lista objetivos. | 200 |
| GET | `/api/objetivos/{id}` | Obtiene un objetivo. | 200 |
| POST | `/api/objetivos` | Crea un objetivo. | 201 |
| PUT | `/api/objetivos/{id}` | Actualiza un objetivo. | 200 |
| DELETE | `/api/objetivos/{id}` | Elimina un objetivo sin actividades asociadas. | 204 |

`asignaturaId` debe ser un entero positivo. `codigoMineduc` y `descripcion` son obligatorios y no pueden estar en blanco. `autorizado` es opcional. Al crear o actualizar, si se omite o llega como `null`, se guarda como `false`. Intentar eliminar un objetivo con actividades asociadas devuelve HTTP 400.

### Actividades · puerto 9082

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| GET | `/api/actividades` | Lista actividades. Admite el filtro opcional `oaId`. | 200 |
| GET | `/api/actividades/{id}` | Obtiene una actividad. | 200 |
| POST | `/api/actividades` | Crea una actividad. | 201 |
| PUT | `/api/actividades/{id}` | Actualiza una actividad. | 200 |
| DELETE | `/api/actividades/{id}` | Elimina una actividad. | 204 |

`oaId` debe ser un entero positivo y corresponder a un objetivo existente para crear o actualizar una actividad. Un objetivo inexistente en el cuerpo devuelve HTTP 400. `titulo`, `tipoDesafio`, `pregunta` y `respuestaCorrecta` son obligatorios y no pueden estar en blanco. `alternativaIncorrecta1`, `alternativaIncorrecta2` y `alternativaIncorrecta3` son opcionales. Al crear o actualizar, se guarda una cadena vacía por cada alternativa omitida o enviada como `null`.

### Usuarios, roles y vínculos · puerto 9083

Hay cuatro roles: `UTP`, `DOCENTE`, `ESTUDIANTE` y `APODERADO`. `Usuario` es una clase abstracta y cada rol es una subclase (`UsuarioUtp`, `UsuarioDocente`, `UsuarioEstudiante`, `UsuarioApoderado`) que sobrescribe `permisos()`. Todas se guardan en la tabla `usuarios` y la columna `rol` indica la subclase. Las respuestas nunca incluyen la contraseña: devuelven `id`, `nombre`, `apellido`, `correo`, `rol`, `activo` y la lista `permisos` del rol, que la app usa para mostrar u ocultar opciones.

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| POST | `/api/auth/registro` | Registro público, solo para `APODERADO`. Envía además `correoEstudiante`. La cuenta queda inactiva y se crea una solicitud de vínculo `PENDIENTE`. | 201 |
| POST | `/api/auth/login` | Recibe `correo` y `password`. Devuelve el usuario. | 200 |
| POST | `/api/auth/recuperar` | Recibe `correo` y genera un código de 6 dígitos que vence en 10 minutos. | 200 |
| POST | `/api/auth/restablecer` | Recibe `correo`, `codigo` y `passwordNueva`. El código sirve una sola vez. | 204 |
| GET | `/api/usuarios` | Lista usuarios. Admite el filtro opcional `rol`. | 200 |
| GET | `/api/usuarios/{id}` | Obtiene un usuario. | 200 |
| POST | `/api/usuarios` | La UTP crea una cuenta de cualquier rol (`nombre`, `apellido`, `correo`, `password`, `rol`). | 201 |
| PUT | `/api/usuarios/{id}` | Edita el perfil (`nombre`, `apellido`, `correo`). | 200 |
| PUT | `/api/usuarios/{id}/password` | Cambia la contraseña (`passwordActual`, `passwordNueva`). | 204 |
| DELETE | `/api/usuarios/{id}` | Desactiva la cuenta (borrado lógico). | 204 |
| PUT | `/api/usuarios/{id}/activar` | Reactiva la cuenta. | 200 |
| GET | `/api/vinculos` | Bandeja de la UTP. Admite el filtro `estado` (`PENDIENTE`, `APROBADO` o `RECHAZADO`). | 200 |
| PUT | `/api/vinculos/{id}/aprobar` | La UTP aprueba una solicitud pendiente y activa la cuenta del apoderado. | 200 |
| PUT | `/api/vinculos/{id}/rechazar` | La UTP rechaza una solicitud pendiente. | 200 |
| DELETE | `/api/vinculos/{id}` | Elimina un vínculo. | 204 |
| GET | `/api/usuarios/{apoderadoId}/vinculos` | Solicitudes del apoderado con su estado. | 200 |
| POST | `/api/usuarios/{apoderadoId}/vinculos` | El apoderado solicita otro vínculo con `correoEstudiante`. | 201 |
| GET | `/api/usuarios/{apoderadoId}/estudiantes` | Estudiantes con vínculo aprobado: los únicos cuyo progreso ve el apoderado. | 200 |
| POST | `/api/usuarios/{apoderadoId}/estudiantes/{estudianteId}` | La UTP crea un vínculo ya aprobado. | 201 |

Reglas: el correo es único y se guarda en minúscula; la contraseña tiene al menos 8 caracteres, con una letra y un número, y se guarda como hash BCrypt (dependencia `spring-security-crypto`, sin Spring Security completo). Un vínculo solo une un `APODERADO` con un `ESTUDIANTE` y el par no se repite. Solo se aprueba o rechaza una solicitud `PENDIENTE`. Mientras la UTP no la apruebe, el login del apoderado responde 401 con el mensaje "Tu cuenta está pendiente de validación por la UTP". Las cuentas de estudiantes, docentes y UTP las crea la UTP con `POST /api/usuarios`.

Límites del MVP: no hay token de sesión (JWT); el login devuelve el usuario, la app guarda la sesión en el dispositivo y envía su id y su rol en las cabeceras de cada solicitud, y cada servicio aplica los permisos del rol (ver [Permisos por rol](#permisos-por-rol)). Como no hay servidor de correo, `/api/auth/recuperar` devuelve el código en la respuesta y la app lo muestra como simulación del correo.

**Usuarios de prueba.** Si la base está vacía, el servicio crea uno por rol con la contraseña `Mpaz2026`: `estudiante@mpaz.cl` (id 1, el mismo estudiante de ejemplo de la app), `docente@mpaz.cl`, `utp@mpaz.cl` y `apoderado@mpaz.cl`, ya vinculado con el estudiante.

### Permisos por rol

Cada servicio revisa las solicitudes a `/api/**` con un `HandlerInterceptor` (paquete `seguridad`). La app envía en cada solicitud las cabeceras `X-Usuario-Id` y `X-Rol` de la sesión abierta. Sin ellas, la respuesta es **401** "Falta identificar al usuario". Si el rol no permite la operación, la respuesta es **403** con un mensaje que dice por qué. Solo `/api/auth/**` es público.

| Servicio | Operación | UTP | Docente | Estudiante | Apoderado |
|---|---|:-:|:-:|:-:|:-:|
| `ms-contenidos` | Leer objetivos y actividades (GET) | ✓ | ✓ | ✓ | ✓ |
| `ms-contenidos` | Crear, editar, autorizar o eliminar objetivos y actividades | ✓ | — | — | — |
| `ms-resultados` | Listar resultados y ver la aprobación de un estudiante | ✓ | ✓ | Solo los propios | Solo de un estudiante vinculado y aprobado |
| `ms-resultados` | Registrar un resultado (POST) | — | — | Solo a su nombre | — |
| `ms-resultados` | Obtener, editar o eliminar un resultado por id | ✓ | ✓ | — | — |
| `ms-usuarios` | Registro, login y recuperación (`/api/auth/**`) | Público | Público | Público | Público |
| `ms-usuarios` | Listar, crear, desactivar y reactivar cuentas | ✓ | — | — | — |
| `ms-usuarios` | Bandeja de vínculos: listar, aprobar, rechazar, eliminar y crear vínculos directos | ✓ | — | — | — |
| `ms-usuarios` | Editar su perfil y cambiar su contraseña | Solo la propia | Solo la propia | Solo la propia | Solo la propia |
| `ms-usuarios` | Ver un usuario, y los vínculos y estudiantes de un apoderado | Cualquiera | Solo el propio | Solo el propio | Solo el propio |

Para comprobar el vínculo de un apoderado, `ms-resultados` consulta a `ms-usuarios` reenviando la identidad del apoderado. Si `ms-usuarios` no responde, la respuesta es **503**. Sin token, las cabeceras no prueban quién es el usuario: es un límite declarado del MVP, y el paso siguiente sería firmar la sesión con JWT.

### Errores

- **400** si el cuerpo JSON es ilegible, falla una validación del DTO o se infringe una regla de negocio.
- **404** si el recurso identificado en la ruta no existe al consultar, actualizar o eliminar.
- **401** si faltan las cabeceras `X-Usuario-Id` y `X-Rol` (o no son válidas) y, en `ms-usuarios`, si el correo o la contraseña no coinciden o la cuenta está desactivada.
- **403** si el rol no permite la operación.
- **409** (solo `ms-usuarios`) si el correo ya está registrado o el vínculo ya existe.
- **503** (solo `ms-resultados`) si `ms-usuarios` no responde al verificar el vínculo de un apoderado.

Los manejadores devuelven los campos `status` y `mensaje`. Los errores de validación del DTO incluyen además el mapa `errores` por campo. Una eliminación exitosa responde **204** sin cuerpo.

## Clonar y ejecutar

Instala un JDK 17 y Git. Cada módulo incluye su Maven Wrapper (`mvnw`), que descarga Maven en su primera ejecución. Los ejemplos usan Bash o Git Bash en Windows.

Clona el repositorio:

```bash
git clone https://github.com/miguelpastenm-web/MPAZ-PRO-2-App.git
cd MPAZ-PRO-2-App/backend
```

### Variables de entorno

Copia `.env.example` a `.env` y ajusta los valores. `.env` está en `.gitignore` y no se sube al repositorio.

```bash
cp .env.example .env
```

| Variable | Uso |
|---|---|
| `DB_USER` | Usuario de aplicación de las tres bases (por defecto `mpaz`). |
| `DB_PASSWORD` | Clave de ese usuario. |
| `DB_ROOT_PASSWORD` | Clave del usuario `root` de MySQL. |

Docker Compose lee `.env` de la raíz automáticamente. Spring Boot no lo lee: si cambias `DB_USER` o `DB_PASSWORD`, expórtalos en la terminal antes de arrancar cada servicio (`export DB_USER=... DB_PASSWORD=...`). Opcionalmente, `DB_URL` reemplaza la URL JDBC del servicio.

### Levantar las bases de datos

Instala Docker con el plugin Compose. Desde la raíz del clon:

```bash
docker compose up -d
```

Comprueba que las tres estén en estado `healthy`:

```bash
docker compose ps
```

### Arrancar los servicios

Con las bases arriba, abre tres terminales y ejecuta un servicio en cada una:

```bash
cd ms-resultados
./mvnw spring-boot:run
```

```bash
cd ms-contenidos
./mvnw spring-boot:run
```

```bash
cd ms-usuarios
./mvnw spring-boot:run
```

En Windows con PowerShell o CMD, usa `mvnw.cmd` en lugar de `./mvnw`.

### Ver los datos

Con la consola de MySQL dentro del contenedor (usa la clave de `DB_PASSWORD`; el valor por defecto está en `docker-compose.yml`):

```bash
docker exec -it mpaz-db-resultados mysql -umpaz -p resultadosdb -e "SELECT * FROM resultados_prueba;"
docker exec -it mpaz-db-contenidos mysql -umpaz -p contenidosdb -e "SELECT * FROM objetivos_aprendizaje; SELECT * FROM actividades;"
docker exec -it mpaz-db-usuarios mysql -umpaz -p usuariosdb -e "SELECT id, rol, correo, activo FROM usuarios; SELECT * FROM vinculos_apoderado;"
```

Con DBeaver, crea una conexión MySQL por base:

| Servicio | Host | Puerto | Base |
|---|---|---:|---|
| `ms-resultados` | `localhost` | 3307 | `resultadosdb` |
| `ms-contenidos` | `localhost` | 3308 | `contenidosdb` |
| `ms-usuarios` | `localhost` | 3309 | `usuariosdb` |

Usuario y clave: `DB_USER` y `DB_PASSWORD`. Si DBeaver informa `Public Key Retrieval is not allowed`, define en la conexión la propiedad de driver `allowPublicKeyRetrieval=true`.

### Volver a H2

El perfil `h2` usa la base H2 en archivo y no necesita Docker:

```bash
cd ms-resultados
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

```bash
cd ms-contenidos
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

```bash
cd ms-usuarios
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

### Detener o borrar las bases

```bash
docker compose down
```

Detiene y elimina los contenedores, pero **conserva los datos** porque los volúmenes siguen existiendo. El siguiente `docker compose up -d` los recupera.

```bash
docker compose down -v
```

Además elimina los volúmenes (`resultados-data`, `contenidos-data` y `usuarios-data`): **borra todos los datos** de las tres bases y no se puede deshacer.

### Probar los endpoints

Salvo `/api/auth/**`, cada solicitud debe identificar al usuario con las cabeceras `X-Usuario-Id` y `X-Rol` (ver [Permisos por rol](#permisos-por-rol)). Los ejemplos usan los usuarios de prueba: UTP id 3, estudiante id 1 y apoderado id 4.

```bash
UTP=(-H 'X-Usuario-Id: 3' -H 'X-Rol: UTP')
ESTUDIANTE=(-H 'X-Usuario-Id: 1' -H 'X-Rol: ESTUDIANTE')
APODERADO=(-H 'X-Usuario-Id: 4' -H 'X-Rol: APODERADO')
```

Con las bases y los servicios en marcha, crea un objetivo como UTP y sustituye `OA_ID=1` por el `id` devuelto (también si ya había registros en la base). Usa ese valor para crear y filtrar la actividad y el resultado:

```bash
curl -i -X POST http://localhost:9082/api/objetivos "${UTP[@]}" \
  -H 'Content-Type: application/json' \
  -d '{"asignaturaId":1,"codigoMineduc":"LE02 OA 01","descripcion":"Leer palabras","autorizado":true}'

OA_ID=1
curl -i -X POST http://localhost:9082/api/actividades "${UTP[@]}" \
  -H 'Content-Type: application/json' \
  -d "{\"oaId\":$OA_ID,\"titulo\":\"Lectura\",\"tipoDesafio\":\"opcion\",\"pregunta\":\"¿Qué palabra ves?\",\"respuestaCorrecta\":\"casa\"}"

curl -i -X POST http://localhost:9081/api/resultados "${ESTUDIANTE[@]}" \
  -H 'Content-Type: application/json' \
  -d "{\"estudianteFicticioId\":1,\"oaId\":$OA_ID,\"puntaje\":80,\"intentosUsados\":1,\"fechaRegistro\":1700000000000}"

curl -i "http://localhost:9082/api/objetivos/$OA_ID" "${ESTUDIANTE[@]}"
curl -i "http://localhost:9082/api/actividades?oaId=$OA_ID" "${ESTUDIANTE[@]}"
curl -i "http://localhost:9081/api/resultados?estudianteId=1" "${APODERADO[@]}"
curl -i -X DELETE "http://localhost:9082/api/objetivos/$OA_ID" "${UTP[@]}"
```

Las creaciones deben responder 201 y las consultas 200. El último comando comprueba que el objetivo todavía tiene una actividad asociada y debe responder 400.

Para ver los permisos en acción:

```bash
curl -i http://localhost:9082/api/objetivos
curl -i -X POST http://localhost:9082/api/objetivos "${ESTUDIANTE[@]}" \
  -H 'Content-Type: application/json' \
  -d '{"asignaturaId":1,"codigoMineduc":"LE02 OA 09","descripcion":"Prueba","autorizado":true}'
curl -i "http://localhost:9081/api/resultados?estudianteId=2" "${APODERADO[@]}"
```

El primero responde 401 ("Falta identificar al usuario"), el segundo 403 ("Solo la UTP puede modificar el catálogo…") y el tercero 403 ("Ese estudiante no está vinculado a tu cuenta").

Para `ms-usuarios`, con los usuarios de prueba:

```bash
curl -i -X POST http://localhost:9083/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"correo":"utp@mpaz.cl","password":"Mpaz2026"}'

curl -i -X POST http://localhost:9083/api/auth/registro \
  -H 'Content-Type: application/json' \
  -d '{"nombre":"Luis","apellido":"Paz","correo":"luis@mpaz.cl","password":"clave1234","rol":"APODERADO","correoEstudiante":"estudiante@mpaz.cl"}'

curl -i "http://localhost:9083/api/vinculos?estado=PENDIENTE" "${UTP[@]}"
```

El login responde 200 con los permisos de la UTP, el registro 201 y la bandeja muestra la solicitud del nuevo apoderado. Antes de aprobarla, el login de `luis@mpaz.cl` responde 401; después de `curl -i -X PUT http://localhost:9083/api/vinculos/{id}/aprobar "${UTP[@]}"`, responde 200.

### Ejecutar los tests

Desde la raíz del clon, ejecuta las pruebas de cada módulo con su propio directorio de trabajo:

```bash
(cd ms-resultados && ./mvnw test)
(cd ms-contenidos && ./mvnw test)
(cd ms-usuarios && ./mvnw test)
```

### Conectar Android

Desde el emulador de Android Studio, `10.0.2.2` apunta al equipo anfitrión donde se ejecuta el backend. Configura estas URL base en la app:

- Resultados · `http://10.0.2.2:9081/`
- Contenidos · `http://10.0.2.2:9082/`
- Usuarios · `http://10.0.2.2:9083/`

La app agrega las cabeceras `X-Usuario-Id` y `X-Rol` de la sesión con un interceptor de OkHttp (`CabecerasSesionInterceptor`).

El manifiesto Android debe declarar el permiso `android.permission.INTERNET`. Para desarrollo local, la configuración de red de la app debe permitir HTTP sin cifrar hacia el backend, por ejemplo, con `android:usesCleartextTraffic="true"` en el manifiesto de depuración.
