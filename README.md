# MPAZ PRO 2.0 — Aplicación móvil de apoyo didáctico

Aplicación móvil Android desarrollada en **Kotlin y Jetpack Compose** para el apoyo pedagógico, la realización de actividades didácticas y el seguimiento de resultados por Objetivos de Aprendizaje (OA) en Segundo Básico de la Escuela Escritora Marcela Paz, ubicada en San Bernardo.

- **Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105)
- **Institución:** Duoc UC
- **Evaluación:** Evaluaciones Parciales 4 y 5
- **Plataforma:** Android
- **Modalidad:** Aplicación Android con persistencia local (Room) e integración con microservicios Spring Boot ejecutados en el computador

---

## Integrantes del Equipo

- **Miguel Pastén**
- **Fabián Aguilar**

---

## Planificación y Gestión del Proyecto

El proyecto se desarrolla mediante una metodología de trabajo colaborativo, utilizando herramientas de planificación y control de versiones.

- **Tablero de Planificación (Trello):** [Tablero Trello - MPAZ PRO DSY1105](https://trello.com/b/M2z1OkvY/mpaz-pro-dsy1105)
- **Repositorio Android:** [MPAZ PRO 2 App](https://github.com/miguelpastenm-web/MPAZ-PRO-2-App)
- **Estrategia de Versionamiento:** Flujo de trabajo mediante ramas independientes, commits descriptivos e integración de cambios.
- **Convención de Commits:** Uso de prefijos como `feat`, `fix`, `chore`, `docs` y `refactor`.

La utilización de GitHub y Trello permite registrar el avance del proyecto, organizar las tareas y evidenciar la participación de los integrantes.

---

## Contexto Escolar y Problemática

La **Escuela Escritora Marcela Paz** es un establecimiento público, gratuito e inclusivo ubicado en San Bernardo, que atiende a estudiantes desde Pre-Kínder hasta 8.º Básico.

### Diagnóstico de la Situación Actual

En el escenario planteado, las actividades y evaluaciones de las asignaturas principales se gestionan mediante guías impresas. Esta modalidad presenta dificultades como:

- Alta carga de trabajo docente en la preparación, distribución y corrección de actividades.
- Dificultad para consolidar resultados y mantener un historial organizado por Objetivo de Aprendizaje.
- Limitaciones para ofrecer retroalimentación inmediata al estudiante.
- Necesidad de interfaces sencillas y apoyos pedagógicos adecuados para estudiantes que se encuentran en etapas iniciales de lectura.

### Solución Desarrollada (MVP)

**MPAZ PRO 2.0** propone una solución móvil que permite consultar actividades didácticas, responder preguntas de selección múltiple, recibir retroalimentación inmediata y almacenar resultados por Objetivo de Aprendizaje.

La aplicación incorpora formularios para configurar parámetros de evaluación, material de aprendizaje por asignatura, un informe pedagógico general y acceso a recursos nativos del dispositivo.

La app conserva en el dispositivo los parámetros de evaluación, los objetivos asignados y los resultados de las evaluaciones. Utiliza microservicios locales para el catálogo curricular y los resultados, y consulta Dog CEO para el material de aprendizaje de Ciencias Naturales.

Para fines académicos y de demostración, se utilizan actividades precargadas e identificadores de estudiantes simulados.

### Inicio de sesión, roles y usuarios de prueba

La app abre con un **login** contra `ms-usuarios` (`http://10.0.2.2:9083/`). El rol lo define la cuenta: ya no hay una pantalla para elegir perfil. La sesión se guarda en el dispositivo con DataStore, así que al volver a abrir la app se entra directo al inicio del usuario. Cada pantalla de inicio tiene en la barra superior los botones **Mi perfil** y **Cerrar sesión**.

| Rol | Pantalla de inicio | Permisos |
|---|---|---|
| Jefatura UTP | Panel UTP (con la bandeja de solicitudes de apoderados) | Gestionar contenidos, gestionar usuarios, validar vínculos y editar perfil. |
| Docente | Panel Docente | Asignar OA, ver informes y editar perfil. |
| Estudiante | Mis asignaturas | Resolver evaluaciones, ver su propio progreso y editar perfil. |
| Apoderado | Mis estudiantes | Ver el progreso de sus estudiantes vinculados y editar perfil. |

Usuarios de prueba (los crea `ms-usuarios` con la base vacía), todos con la contraseña `Mpaz2026`:

| Correo | Rol |
|---|---|
| `utp@mpaz.cl` | Jefatura UTP |
| `docente@mpaz.cl` | Docente |
| `estudiante@mpaz.cl` | Estudiante (id 1, el mismo estudiante de ejemplo de la app) |
| `apoderado@mpaz.cl` | Apoderado, ya vinculado con el estudiante |

Pantallas de cuenta:

- **Login.** Correo y contraseña con validación por campo, botón para mostrar u ocultar la contraseña y enlaces a registro y recuperación. Los errores del servidor se muestran con un mensaje claro: credenciales incorrectas, cuenta pendiente o servidor apagado.
- **Registro de apoderado.** Es el único registro público. Pide nombre, apellido, correo, contraseña (8 caracteres o más, con una letra y un número), confirmación y el correo del estudiante. La cuenta queda **pendiente de validación por la UTP**: hasta que la UTP apruebe el vínculo, el login responde "Tu cuenta está pendiente de validación por la UTP". Las cuentas de UTP, docentes y estudiantes las crea la UTP.
- **Recuperar contraseña.** Paso 1: el correo. Paso 2: el código de 6 dígitos y la nueva contraseña. Como el MVP no tiene servidor de correo, la app muestra el código que devuelve `ms-usuarios` como un correo simulado; vence en 10 minutos y sirve una sola vez.
- **Mi perfil.** Disponible para los cuatro roles: edita nombre, apellido y correo, y cambia la contraseña con la actual. El estudiante tiene además el acceso a la foto de su credencial (cámara).

### Apoderado y bandeja de la UTP

El flujo de vínculos es **Registro del apoderado → Aprobación de la UTP → Seguimiento del apoderado**:

1. El apoderado crea su cuenta e indica el correo del estudiante. La cuenta queda inactiva y la solicitud, `PENDIENTE`.
2. La UTP entra a **Panel UTP → Solicitudes de apoderados**. La bandeja muestra cada solicitud pendiente, de la más antigua a la más nueva, con el apoderado, el estudiante, su correo y la fecha. **Aprobar** activa la cuenta del apoderado. **Rechazar** pide confirmación. Después de cada acción la lista se refresca. La opción solo aparece con el permiso `VALIDAR_VINCULOS`.
3. El apoderado inicia sesión y llega a **Mis estudiantes**:
   - **Estudiantes vinculados:** solo los que tienen vínculo `APROBADO` (`GET /api/usuarios/{id}/estudiantes`).
   - **Mis solicitudes:** las que siguen pendientes o fueron rechazadas, con su estado.
   - **Solicitar vínculo con otro estudiante:** pide el correo del estudiante y crea una solicitud nueva para la UTP.
4. Al tocar un estudiante se abre su **progreso en solo lectura**, agrupado por asignatura y objetivo. Los nombres de los objetivos vienen de `ms-contenidos` y el estado de `ms-resultados`. Se usa la misma regla que ve el docente: **Logrado** (2 resultados o más y promedio de 60 o más), **Refuerzo** o **En proceso**. Se muestran los objetivos autorizados y los que ya tienen resultados del estudiante.

Estas pantallas exigen el permiso `VER_PROGRESO_VINCULADOS`, y el detalle además comprueba que el estudiante esté vinculado al apoderado. Si un servicio no responde, la app lo indica:

- Sin `ms-usuarios`, no se puede verificar el vínculo.
- Sin `ms-contenidos`, no se pueden mostrar los objetivos.
- Sin `ms-resultados`, se muestran los objetivos con el aviso de que falta el rendimiento.

`VinculosRepository` es una interfaz; su implementación es `VinculosRemoteRepository`. Los ViewModels son `ApoderadoInicioViewModel`, `ProgresoEstudianteViewModel` y `BandejaVinculosViewModel`.

#### Diseño orientado a objetos

En `domain/usuario/`: `Usuario` es una clase abstracta y cada rol es una subclase (`UsuarioUtp`, `UsuarioDocente`, `UsuarioEstudiante`, `UsuarioApoderado`) que sobrescribe `permisos()` y `rutaInicio()`. La navegación llama a `usuario.rutaInicio()` sin preguntar por el rol, y las pantallas consultan `usuario.tienePermiso(...)`. Los errores llegan como la excepción sellada `AuthException` (`CredencialesInvalidas`, `CuentaPendiente`, `CorreoYaRegistrado`, `CodigoInvalido`, `SinConexion`), cada una con el texto que se muestra en pantalla. `UsuariosRepository` es una interfaz; su implementación con Retrofit es `UsuariosRemoteRepository`.

### Perfiles y flujo

Cada perfil tiene su propio grafo de navegación y su pantalla de inicio. El flujo del caso es **Autorización UTP → Asignación Docente → Ejecución Estudiante**:

| Perfil | Qué hace | Qué no hace |
|---|---|---|
| **Jefatura UTP** | Elige una de las 4 asignaturas y crea, edita y autoriza sus objetivos de aprendizaje (OA) y actividades. | No ve resultados de alumnos. |
| **Docente** | Elige su asignatura al entrar. Ve los OA autorizados por UTP, marca cuáles asigna al curso y consulta el rendimiento por OA (intentos, promedio y *Logrado* / *Refuerzo*). Configura parámetros de evaluación y exporta informes con su observación. | No crea ni edita OA. |
| **Estudiante** | Ve sus asignaturas y solo los OA que el docente asignó. Resuelve las actividades y ve un estado simple por OA (✓ logrado / en proceso). | No ve puntajes, promedios ni informes. |

Detalles del flujo:

- **Asignación.** Un OA asignado es un OA autorizado de la asignatura que el docente marcó. La selección se guarda en SharedPreferences, por asignatura, junto a los parámetros de evaluación.
- **Resultados.** Al terminar una evaluación, la app guarda el resultado en Room y, además, intenta enviarlo a `ms-resultados` por cada OA asignado. Si el servidor no responde, el estudiante no ve ningún error y Room conserva el resultado.
- **Estado del OA.** El docente y el estudiante consultan `GET /api/resultados/aprobacion?estudianteId=X&oaId=Y`. El servidor responde `intentos`, `promedio` y `aprobado`, con una regla simple: al menos 2 resultados y promedio de puntaje de 60 o más. El estudiante solo recibe el resultado como ✓ o "en proceso".
- **Alcance.** Es un MVP con datos ficticios. La app apoya al docente y no lo reemplaza; no genera diagnósticos automáticos.

---

## Tecnologías Utilizadas

- **Lenguaje de programación:** Kotlin.
- **Plataforma:** Android.
- **SDK de Android.** API 35 para compilar y como destino. API 26 (Android 8.0) como mínimo.
- **Interfaz de usuario.** Jetpack Compose, Material 3 y Navigation Compose.
- **Arquitectura:** MVVM (Model-View-ViewModel) con separación de responsabilidades.
- **Persistencia local.** Room sobre SQLite, con KSP para generar las implementaciones.
- **Preferencias locales:** SharedPreferences.
- **Estado de la interfaz.** AndroidX Lifecycle y ViewModel con `StateFlow`.
- **Concurrencia:** Kotlin Coroutines.
- **Red.** Retrofit 2.11 con Gson y OkHttp.
- **Backend local:** Spring Boot 3 (Java 17) con MySQL en Docker (perfil `h2` opcional), carpeta [`backend/`](backend/) de este mismo repositorio.
- **Pruebas.** JUnit 4 y JUnit 5, Kotest, MockK y kotlinx-coroutines-test. El módulo declara AndroidX Test, Espresso y Compose UI Test para las pruebas instrumentadas.
- **Cobertura:** JaCoCo (reporte de Android Gradle Plugin).
- **Acceso a datos:** DAO y patrón Repository.
- **Animaciones:** AnimatedVisibility, transiciones Fade/Slide y animateContentSize.
- **Recursos nativos:** Cámara del dispositivo y Storage Access Framework (SAF).
- **Control de versiones:** Git y GitHub.
- **Planificación del trabajo:** Trello.
- **Entorno de desarrollo:** Android Studio.
- **Compilación.** JDK 17, Gradle Wrapper 8.13 y Android Gradle Plugin 8.13.1. Las versiones de las dependencias están en [gradle/libs.versions.toml](gradle/libs.versions.toml).

---

## Funcionalidades Principales Implementadas

### 1. Gestión de Actividades Curriculares

La aplicación incorpora actividades didácticas para cuatro asignaturas de Segundo Básico:

- Lenguaje y Comunicación.
- Matemática.
- Ciencias Naturales.
- Historia y Geografía.

El catálogo que usa el estudiante viene de `ms-contenidos`; Room conserva sus tablas y las ocho actividades precargadas, pero la pantalla del estudiante ya no las muestra. En **Jefatura UTP → asignatura**, la UTP puede listar, crear, editar y eliminar los objetivos de la asignatura seleccionada y las actividades de cada objetivo. También cambia la autorización del objetivo. El catálogo se guarda en `ms-contenidos`.

### 2. Formularios con Validaciones Desacopladas

El formulario docente permite ingresar y configurar:

- Asignatura a evaluar (la que el docente elige al entrar; los parámetros se guardan por asignatura).
- Nombre del docente.
- Código o identificador institucional.
- Máximo de intentos permitido, entre 1 y 5.
- Fecha límite de rendición.
- Confirmación de los parámetros mediante Checkbox.

La validación se encuentra centralizada en `TeacherFormViewModel`, separando la lógica de negocio de los componentes visuales.

Se implementaron las siguientes verificaciones:

- Campos obligatorios.
- Longitud mínima del nombre y código docente.
- Valores numéricos dentro del rango permitido.
- Formato de fecha `AAAA-MM-DD`.
- Rechazo de fechas inexistentes o anteriores a la fecha actual.
- Confirmación obligatoria antes de aceptar los parámetros.

Cuando existen errores, los campos muestran mensajes específicos e indicadores visuales. Cuando los datos son válidos, aparece una confirmación mediante una animación.

El estudiante solo puede evaluarse en una asignatura con parámetros guardados; sin ellos ve "Tu docente aún no habilitó esta evaluación". El máximo de intentos se aplica al estudiante simulado y la fecha límite se valida al guardar y se muestra al estudiante. Si el docente guarda los parámetros sin haber asignado objetivos, el formulario lo avisa.

### 3. Actividades Interactivas para Estudiantes

La pantalla `StudentActivityScreen` consulta en `ms-contenidos` las actividades de los objetivos autorizados por UTP y asignados por el docente en la asignatura. Si no hay conexión muestra "No se pudo conectar. Intenta de nuevo."; si un objetivo no tiene actividades, lo indica y el botón de la asignatura se deshabilita cuando ningún objetivo las tiene.

Sus características incluyen:

- Presentación de preguntas de selección múltiple.
- Alternativas de respuesta según las opciones disponibles en cada actividad.
- Distribución aleatoria de las alternativas mediante `shuffled()`.
- Verificación de la respuesta seleccionada.
- Retroalimentación visual inmediata.
- Indicador de avance entre actividades.
- Navegación progresiva entre desafíos.
- Objetivo que se está evaluando y texto "Intento N de M" durante la evaluación.
- Posibilidad de iniciar una nueva evaluación al finalizar, solo si quedan intentos.
- Bloqueo con "Ya usaste tus intentos disponibles" cuando se alcanza el máximo. Los intentos usados se muestran como "Intentos usados: K de M" y nunca superan el máximo, aunque el docente lo baje después.
- Saludo neutro "¡Hola, estudiante!" hasta que el estudiante personaliza su perfil.

Las respuestas se registran temporalmente durante la evaluación y luego se envían al ViewModel para calcular los resultados.

### 4. Material de aprendizaje por asignatura

Cada tarjeta de asignatura del estudiante tiene el botón **Material de aprendizaje**, independiente de "Iniciar Desafío".

- En **Ciencias Naturales** abre el recurso de observación de perros (Dog CEO): foto aleatoria, preguntas para observar y describir, y botón para ver otro perro.
- En las demás asignaturas el botón está deshabilitado y dice "Material de aprendizaje: disponible próximamente".

La evaluación ya no incluye el recurso ni la ayuda guiada. Si Dog CEO falla, el recurso muestra un mensaje y permite reintentar.

### 5. Arquitectura MVVM y Persistencia con Room

El proyecto utiliza una estructura modular que separa la interfaz de usuario, la lógica de presentación y el almacenamiento.

Las principales entidades utilizadas son:

- `DocenteEntity`
- `ObjetivoAprendizajeEntity`
- `ActividadEntity`
- `ResultadoPruebaEntity`

Entre los componentes relevantes se encuentran:

- **AppDatabase:** Configuración principal de Room.
- **DAO:** Interfaces para ejecutar operaciones sobre las tablas.
- **AppRepository:** Centraliza las operaciones de acceso a datos.
- **StudentActivityViewModel:** Administra la carga de actividades, respuestas y resultados.
- **TeacherFormViewModel:** Gestiona el estado y las validaciones del formulario docente.

Para administrar cambios en la estructura de la base de datos se implementó `MIGRATION_1_2`, que incorpora tres columnas de alternativas incorrectas a las actividades existentes sin eliminar sus registros.

### 6. Registro y Persistencia de Resultados

Al finalizar una evaluación, la aplicación:

1. Comprueba que las actividades estén respondidas.
2. Agrupa las preguntas según su Objetivo de Aprendizaje.
3. Calcula los aciertos por objetivo.
4. Obtiene el porcentaje de logro correspondiente.
5. Guarda los resultados mediante el repositorio y Room, y los envía a `ms-resultados` por cada objetivo asignado (si el servidor no responde, Room los conserva y el estudiante no ve error).

Los resultados se almacenan en la tabla `resultados_prueba` y contienen:

- Identificador del registro.
- Identificador ficticio del estudiante.
- Identificador del Objetivo de Aprendizaje.
- Puntaje obtenido.
- Campo de intentos utilizados.
- Fecha de registro.

Se utiliza una operación de inserción múltiple para guardar conjuntamente los resultados de una evaluación.

Los registros permanecen almacenados después de cerrar y volver a abrir la aplicación.

Room registra el número de intento por objetivo para el estudiante simulado. Los resultados e intentos de las actividades remotas se agrupan por el objetivo local de cada asignatura.

### 7. Informe pedagógico general (perfil docente)

Desde **Docente → Informes y observaciones** (siempre disponible, sin elegir asignatura) se genera un informe JSON general del estudiante. Reúne los resultados de `ms-resultados` y los objetivos de `ms-contenidos`.

El informe incluye:

- Establecimiento, comuna, nivel y curso.
- **Puntaje global:** promedio de todos los resultados del estudiante.
- **Desglose por asignatura:** para cada objetivo con resultados, los resultados registrados, el promedio y el estado (*Logrado*, *Refuerzo* o *En proceso*).
- **Fortalezas:** objetivos logrados.
- **Áreas de refuerzo:** objetivos con 2 o más resultados y promedio menor a 60.
- **Observación del docente:** texto libre que el docente escribe antes de guardar o exportar.

El estado se calcula con la misma regla simple que `/api/resultados/aprobacion`: menos de 2 resultados es *En proceso*; con 2 o más, *Logrado* si el promedio es 60 o más y *Refuerzo* si es menor. La clasificación no es un diagnóstico automático: apoya la revisión del docente. Si los servicios no responden, la pantalla lo informa y permite reintentar.

### 8. Almacenamiento y Exportación de Reportes

MPAZ PRO incorpora dos mecanismos de almacenamiento:

**Almacenamiento privado de la aplicación**

Permite generar y guardar reportes JSON dentro del almacenamiento interno de Android.

**Exportación mediante Storage Access Framework (SAF)**

Permite seleccionar una ubicación y guardar el documento mediante el gestor de archivos del dispositivo.

Ambos guardan el informe pedagógico general descrito en la sección 7, con el nombre de archivo que elige el docente.

Ambos métodos fueron probados durante el desarrollo.

### 9. Integración de Recursos Nativos

Se implementó acceso a recursos nativos de Android:

**Cámara del dispositivo**

La aplicación permite capturar una fotografía para el perfil y conservarla en el almacenamiento privado de la aplicación.

**Storage Access Framework**

Se utiliza para exportar reportes JSON a ubicaciones seleccionadas por el usuario.

Estas funcionalidades utilizan mecanismos nativos de Android y contratos de actividad.

### 10. Interfaz Adaptada y Animaciones

La interfaz utiliza componentes de Material Design 3 con un diseño orientado a facilitar la navegación y la lectura.

Entre los elementos implementados se encuentran:

- Tipografías legibles.
- Botones amplios.
- Indicadores de carga.
- Mensajes de error y confirmación.
- Retroalimentación mediante colores e iconos.
- Animaciones de entrada y salida.
- Diálogo del material de aprendizaje.
- Transiciones visuales entre actividades.

Se utilizan componentes como `AnimatedVisibility`, `CircularProgressIndicator` y `animateContentSize`.

El botón **Escuchar Instrucción** usa Text-to-Speech de Android cuando el motor admite español.

---

## Microservicios y configuración del emulador

Los tres servicios son aplicaciones Spring Boot 3 (Java 17), cada uno con su propia base MySQL en Docker (el perfil `h2` permite ejecutarlos sin Docker). El código y los contratos están en [`backend/`](backend/) (ver [backend/README.md](backend/README.md)).

| Servicio | URL base en el emulador | Rutas que consume Android |
|---|---|---|
| `ms-resultados` | `http://10.0.2.2:9081/` | `/api/resultados` (GET y POST), `/api/resultados/{id}` (GET, PUT y DELETE) y `/api/resultados/aprobacion?estudianteId&oaId` (GET). El listado admite `estudianteId` u `oaId` como filtros. |
| `ms-contenidos` | `http://10.0.2.2:9082/` | `/api/objetivos` y `/api/actividades` (GET y POST), y sus rutas `/{id}` (GET, PUT y DELETE). El listado de actividades admite el filtro `oaId`. |
| `ms-usuarios` | `http://10.0.2.2:9083/` | `/api/auth/registro`, `/api/auth/login`, `/api/auth/recuperar` y `/api/auth/restablecer` (POST); `/api/usuarios` y `/api/usuarios/{id}` (perfil y gestión de cuentas); `/api/vinculos` (bandeja de la UTP) y `/api/usuarios/{apoderadoId}/estudiantes`. Detalle en [backend/README.md](backend/README.md). |

Las URL están definidas en `android-app/app/src/main/java/cl/duoc/mpazpro/data/remote/RetrofitClient.kt`. En el emulador estándar, `10.0.2.2` apunta al equipo anfitrión. En un teléfono físico conectado a la misma red, sustituye `10.0.2.2` por la IP del anfitrión en las dos URL locales y recompila. El manifiesto declara el permiso `INTERNET` y permite el tráfico HTTP de desarrollo.

Instala JDK 17 en el anfitrión. Cada servicio incluye su Maven Wrapper (`mvnw`), que descarga Maven la primera vez. Desde la raíz del repositorio, ejecuta cada servicio desde su propia carpeta, en terminales distintas.

Terminal de resultados (9081)

```bash
cd backend/ms-resultados
./mvnw spring-boot:run
```

Terminal de contenidos (9082)

```bash
cd backend/ms-contenidos
./mvnw spring-boot:run
```

Terminal de usuarios (9083)

```bash
cd backend/ms-usuarios
./mvnw spring-boot:run
```

Para usar MySQL, levanta primero las bases desde `backend/` con `docker compose up -d` y luego arranca los tres servicios. Al iniciar con la base vacía, `ms-usuarios` crea un usuario de prueba por rol (`utp@mpaz.cl`, `docente@mpaz.cl`, `estudiante@mpaz.cl` y `apoderado@mpaz.cl`, todos con la contraseña `Mpaz2026`). Para usar H2 sin Docker, agrega `-Dspring-boot.run.profiles=h2` al comando de cada servicio.

Con `ms-contenidos` en marcha, carga objetivos y actividades de ejemplo (datos ficticios, 3 objetivos por asignatura, autorizados con 2 actividades cada uno; queda 1 en borrador por asignatura, salvo Ciencias Naturales, que tiene los 3 autorizados). El script no repite la carga si el catálogo ya tiene objetivos:

```bash
bash docs/seed-objetivos.sh
```

Luego prueba el flujo en el emulador: entra como **Jefatura UTP** para revisar o autorizar objetivos, como **Docente** para asignarlos al curso y como **Estudiante** para resolverlos.

- Desde **Jefatura UTP**, la UTP administra el catálogo de `ms-contenidos`.
- Desde **Docente → Objetivos de aprendizaje**, el docente ve los OA autorizados de su asignatura, los asigna y consulta el rendimiento que calcula `ms-resultados` (solo lectura).
- El estudiante recibe las actividades de los objetivos autorizados y asignados, y sus resultados se envían a `ms-resultados`.
- Los repositorios remotos exponen los errores HTTP y de conexión a sus ViewModels. En contenidos, el mensaje del servidor se muestra cuando está disponible para HTTP 400 o 404.

## API externa Dog CEO

En **Ciencias Naturales**, el botón **Material de aprendizaje** muestra una foto aleatoria con preguntas para observar y describir al animal. El recurso indica cuándo está cargando, permite solicitar otra foto y ofrece reintentar si ocurre un error; la evaluación no depende de él.

`DogCeoApi` consulta `GET https://dog.ceo/api/breeds/image/random` sin autenticación. `DogCeoRepository` usa la URL devuelta para descargar la foto desde `images.dog.ceo` y el ViewModel prepara la imagen para Compose. El recurso necesita acceso a Internet y funciona independientemente de los microservicios locales. [Documentación de Dog CEO](https://dog.ceo/dog-api/documentation/random)

## Estructura general del proyecto

Las pantallas Compose observan estados publicados por los ViewModels. `AppRepository` accede a Room mediante sus DAO. Los repositorios remotos utilizan Retrofit con Gson para consultar cada servicio. Las preferencias de evaluación y perfil usan SharedPreferences, y la sesión del usuario usa DataStore.

```text
MPAZ-PRO-2-App/
├── android-app/              Proyecto Android (abrir esta carpeta en Android Studio)
│   ├── keystore/             Almacén de claves mpaz-release.jks
│   └── app/
│       ├── src/main/
│       │   ├── AndroidManifest.xml
│       │   └── java/cl/duoc/mpazpro/
│       │       ├── MainActivity.kt
│       │       ├── domain/usuario/    Usuario y sus subclases por rol, Permiso, Rol, Vinculo y AuthException
│       │       ├── data/
│       │       │   ├── local/         Base de datos, preferencias y almacenamiento de reportes
│       │       │   ├── remote/        RetrofitClient, interfaces de API y dto/
│       │       │   └── repository/    AppRepository y repositorios de cada API
│       │       ├── ui/
│       │       │   ├── components/    Campos validados, campo de contraseña, acciones de sesión y lector de instrucciones
│       │       │   ├── navigation/    Rutas y grafo de navegación
│       │       │   ├── screens/       Pantallas auth/ (login, registro, recuperar y perfil), apoderado/, student/, teacher/ y utp/ (incluye la bandeja de vínculos)
│       │       │   └── theme/         Colores, tipografía y tema
│       │       └── viewmodel/         Estados y lógica de presentación
│       ├── src/test/                 Pruebas unitarias JVM
│       └── src/androidTest/          Pruebas instrumentadas
├── backend/                  Microservicios Spring Boot y docker-compose.yml
│   ├── ms-contenidos/        Objetivos y actividades (puerto 9082)
│   ├── ms-resultados/        Resultados y aprobación (puerto 9081)
│   └── ms-usuarios/          Usuarios, roles, login y vínculos de apoderados (puerto 9083)
├── docs/                     Capturas, evidencias y script de datos de ejemplo
└── release/                  APK firmado
```

## Instrucciones de Instalación y Ejecución

### Requisitos Previos

- Android Studio compatible con Android Gradle Plugin 8.13.1.
- Java Development Kit (JDK) 17.
- Android SDK Platform 35 instalado. Instala también Android SDK Build-Tools si vas a usar `apksigner`.
- Dispositivo físico o emulador con Android 8.0 (API 26) o superior.
- Conexión a Internet para descargar las dependencias durante la sincronización inicial de Gradle.

### Pasos para Clonar y Ejecutar

1. Clonar el repositorio:

   ```bash
   git clone --branch main https://github.com/miguelpastenm-web/MPAZ-PRO-2-App.git
   cd MPAZ-PRO-2-App
   ```

2. Abrir Android Studio y seleccionar **Open**.

3. Seleccionar la carpeta `android-app/` dentro del repositorio clonado.

4. Esperar la sincronización de Gradle.

5. Verificar que **Gradle JDK** esté configurado para utilizar JDK 17.

6. Crear o iniciar un dispositivo virtual mediante **Device Manager**, o conectar un dispositivo físico Android.

7. Para probar las pantallas remotas, inicia los servicios correspondientes en el anfitrión. Luego selecciona la configuración de ejecución `app`.

8. Presionar **Run** o utilizar `Shift + F10`.

9. Conceder los permisos necesarios cuando se utilicen recursos del dispositivo, como la cámara.

## Pruebas unitarias y compilación

Desde la carpeta `android-app/`, ejecuta los siguientes comandos con el Gradle Wrapper. En Windows, usa `gradlew.bat` en lugar de `./gradlew`.

```bash
cd android-app
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

- **Pruebas unitarias.** Los resultados XML quedan en `android-app/app/build/test-results/testDebugUnitTest/` y el informe HTML en `android-app/app/build/reports/tests/testDebugUnitTest/index.html`. La suite incluye pruebas de ambos microservicios y Dog CEO con respuestas simuladas.
- **APK de depuración.** El archivo queda en `android-app/app/build/outputs/apk/debug/app-debug.apk`.
- **Pruebas instrumentadas.** Ejecuta `./gradlew connectedDebugAndroidTest` con un emulador iniciado o un teléfono conectado.
- **Cobertura JaCoCo.** Ejecuta `./gradlew createDebugUnitTestCoverageReport`. El informe HTML queda en `android-app/app/build/reports/coverage/test/debug/index.html`.

## Capturas y evidencias de ejecución

Las evidencias están en `docs/capturas/`:

- [Resumen de las 214 pruebas unitarias](docs/capturas/test-resultados-214.jpg), todas aprobadas.
- Cobertura JaCoCo de la suite actual: [total](docs/capturas/jacoco-total.jpg), [`data.repository`](docs/capturas/jacoco-data-repository.jpg), [`viewmodel.student`](docs/capturas/jacoco-viewmodel-student.jpg) y [`viewmodel.teacher`](docs/capturas/jacoco-viewmodel-teacher.jpg).
- Capturas de la app en el emulador, con los servicios locales sobre MySQL en Docker y la base recién creada (dos evaluaciones completas del estudiante):
  [inicio](docs/capturas/app-01-inicio.png),
  [UTP](docs/capturas/app-02-utp-objetivos.png),
  [objetivos del docente](docs/capturas/app-03-docente-objetivos.png),
  [parámetros del docente](docs/capturas/app-04-docente-parametros.png),
  [inicio del estudiante](docs/capturas/app-05-estudiante-inicio.png),
  [material de aprendizaje](docs/capturas/app-06-estudiante-material.png),
  [actividad](docs/capturas/app-07-estudiante-actividad.png),
  [evaluación guardada](docs/capturas/app-08-estudiante-evaluacion-guardada.png),
  [objetivos logrados del estudiante](docs/capturas/app-10-estudiante-logrado.png),
  [informe del docente](docs/capturas/app-09-docente-informe.png) y
  [observación del docente](docs/capturas/app-11-docente-informe-observacion.png).
  Estas capturas son anteriores al login: la primera muestra la antigua pantalla de elección de perfil.
- Flujo de vínculos en el emulador, con los tres servicios sobre MySQL en Docker:
  [registro del apoderado pendiente](docs/capturas/app-12-apoderado-registro-pendiente.png),
  [login con la cuenta pendiente](docs/capturas/app-13-apoderado-login-pendiente.png),
  [panel UTP con la opción de solicitudes](docs/capturas/app-14-utp-inicio-solicitudes.png),
  [bandeja de la UTP](docs/capturas/app-15-utp-bandeja-pendiente.png),
  [confirmación del rechazo](docs/capturas/app-16-utp-confirmar-rechazo.png),
  [vínculo aprobado](docs/capturas/app-17-utp-vinculo-aprobado.png),
  [inicio del apoderado](docs/capturas/app-18-apoderado-inicio.png),
  [progreso del estudiante](docs/capturas/app-19-apoderado-progreso.png) y
  [solicitud de vínculo con un correo inexistente](docs/capturas/app-20-apoderado-solicitar-vinculo.png).
- Verificación de la firma del APK ([apksigner](docs/capturas/apk-firmado-apksigner.txt)) y datos del almacén de claves ([keytool](docs/capturas/keystore-jks-keytool.txt)).

Las capturas de pruebas y de JaCoCo corresponden a la suite de 214 pruebas. En la revisión `c635612` se ejecutaron 81 pruebas unitarias, todas aprobadas, incluidas las de contenidos y Dog CEO. Tras la separación por perfiles la suite suma 103 pruebas unitarias: se añadieron las del ViewModel docente (filtro por asignatura y autorización, estados, asignación y rendimiento), las del ViewModel del estudiante (sin promedio ni puntaje), la asignación en SharedPreferences, la consulta de aprobación y el envío de resultados. Con el login y los perfiles de usuario la suite suma 295 pruebas unitarias, todas aprobadas: se añadieron las de las subclases de `Usuario` y sus permisos, `UsuariosRemoteRepository` y los ViewModels de login, registro, recuperación y perfil. Con el inicio del apoderado y la bandeja de la UTP la suite llega a 334 pruebas, todas aprobadas: se añadieron las de `VinculosRemoteRepository`, `ApoderadoInicioViewModel`, `ProgresoEstudianteViewModel` y `BandejaVinculosViewModel`. La cobertura de líneas e instrucciones es superior al 80 % en los paquetes `viewmodel` (y sus subpaquetes `apoderado`, `auth`, `student`, `teacher` y `utp`), `data.repository` y `domain.usuario`, medida con `createDebugUnitTestCoverageReport`.

## APK firmado

El repositorio incluye el [APK release firmado](release/mpaz-pro-release.apk) y el almacén de claves `android-app/keystore/mpaz-release.jks` (alias `mpaz`). La configuración `signingConfigs` de `android-app/app/build.gradle.kts` los usa en la variante `release`. Se versionan por requisito de la entrega académica; en un proyecto real, el almacén y sus credenciales se mantienen fuera del repositorio.

Para generar un APK con los cambios actuales:

```bash
cd android-app
./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release.apk ../release/mpaz-pro-release.apk
```

Para comprobar la firma del APK y el almacén, usa `apksigner` de Android SDK Build-Tools y `keytool`:

```bash
apksigner verify --verbose release/mpaz-pro-release.apk
keytool -list -v -keystore android-app/keystore/mpaz-release.jks
```

## Pruebas Funcionales Realizadas

Durante el desarrollo se efectuaron pruebas en un emulador Android, incluyendo:

- Compilación del proyecto después de integrar las ramas de trabajo.
- Carga de actividades desde `ms-contenidos` según los objetivos asignados.
- Presentación de preguntas y alternativas.
- Retroalimentación para respuestas correctas e incorrectas.
- Registro de resultados de evaluación en SQLite.
- Validación de campos obligatorios del formulario docente.
- Rechazo de intentos fuera del rango permitido.
- Validación de fechas inexistentes y anteriores a la fecha actual.
- Funcionamiento del Checkbox de confirmación.
- Bloqueo por máximo de intentos y visualización de "Intento N de M".
- Material de aprendizaje en Ciencias Naturales y botón deshabilitado en las demás asignaturas.
- Guardado de preferencias mediante SharedPreferences.
- Generación del informe pedagógico general en JSON a partir de `ms-resultados` y `ms-contenidos`.
- Almacenamiento privado de reportes.
- Exportación de documentos mediante SAF.
- Captura y almacenamiento de fotografías de perfil.

Estas pruebas permitieron comprobar el funcionamiento de las características principales implementadas en el MVP.

---

## Limitaciones de la Versión Actual

Por tratarse de un proyecto académico desarrollado como MVP, existen aspectos que pueden ampliarse en futuras versiones:

- La identificación de estudiantes utiliza registros simulados.
- Sin parámetros del docente, el estudiante no puede evaluarse en esa asignatura. Los intentos se cuentan sobre el estudiante simulado.
- El material de aprendizaje solo existe para Ciencias Naturales.
- El catálogo remoto depende de la autorización del objetivo y de las actividades asociadas a él.
- La lectura en voz alta de las instrucciones depende del motor Text-to-Speech y del idioma español instalados en el dispositivo; si no están disponibles, no se reproduce.
- Los reportes representan los resultados efectivamente almacenados, pero no disponen de información real de matrícula del establecimiento.
- El sistema puede ampliarse con gestión integral de usuarios, cursos y evaluaciones.

---

## Posibles Mejoras Futuras

- Avisar al apoderado por correo o notificación cuando la UTP resuelve su solicitud.
- Registrar estudiantes y cursos reales.
- Incorporar el control de la fecha límite a la rendición de evaluaciones.
- Ampliar la cantidad de actividades y objetivos de aprendizaje.
- Generar reportes adicionales en PDF.
- Incorporar nuevas visualizaciones del progreso académico.

---

## Conclusión

**MPAZ PRO 2.0** integra herramientas de desarrollo móvil Android para ofrecer una experiencia didáctica interactiva y un registro de resultados académicos que combina almacenamiento local y microservicios.

El proyecto permite demostrar el uso de **Kotlin, Jetpack Compose, arquitectura MVVM, Room Database, StateFlow, validaciones desacopladas, recursos nativos y trabajo colaborativo mediante GitHub y Trello**.

La incorporación de perfiles diferenciados, evaluaciones con intentos controlados y un informe JSON basado en resultados reales constituye una base funcional para continuar desarrollando herramientas digitales de apoyo educativo.
