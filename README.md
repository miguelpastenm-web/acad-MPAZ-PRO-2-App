# MPAZ PRO 2.0 — Aplicación móvil de apoyo didáctico

Aplicación Android en **Kotlin y Jetpack Compose** para la Escuela Escritora Marcela Paz (San Bernardo). Apoya las actividades didácticas y el seguimiento de resultados por Objetivo de Aprendizaje (OA) en Segundo Básico. La app se conecta a tres microservicios Spring Boot que guardan sus datos en MySQL (Docker).

- **Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105), Duoc UC
- **Evaluación:** Evaluación Final Transversal (EFT)
- **Versión:** 2.0.3 (`versionCode` 5)
- **Plataforma:** Android 8.0 (API 26) o superior

---

## Contenido

1. [Problema y solución](#problema-y-solución)
2. [Roles y permisos](#roles-y-permisos)
3. [Funcionalidades](#funcionalidades)
4. [Arquitectura](#arquitectura)
5. [Almacenamiento local y externo](#almacenamiento-local-y-externo)
6. [Recursos nativos y permisos](#recursos-nativos-y-permisos)
7. [API externa Dog CEO](#api-externa-dog-ceo)
8. [Microservicios y endpoints](#microservicios-y-endpoints)
9. [Ejecución desde cero](#ejecución-desde-cero)
10. [Usuarios de prueba](#usuarios-de-prueba)
11. [Pruebas y cobertura](#pruebas-y-cobertura)
12. [APK firmado y almacén de claves](#apk-firmado-y-almacén-de-claves)
13. [Identidad visual](#identidad-visual)
14. [Capturas](#capturas)
15. [Estructura del repositorio](#estructura-del-repositorio)
16. [Limitaciones y mejoras](#limitaciones-y-mejoras)
17. [Autoría](#autoría)

---

## Problema y solución

En el escenario de la escuela, las actividades y evaluaciones se gestionan con guías impresas. Esto genera:

- Alta carga docente para preparar, repartir y corregir actividades.
- Resultados dispersos, sin historial por Objetivo de Aprendizaje.
- Retroalimentación tardía para el estudiante.
- Dificultad para que las familias conozcan el avance.

**MPAZ PRO 2.0** reemplaza ese flujo con cuatro etapas:

1. La **UTP** autoriza los objetivos y sus actividades.
2. El **docente** asigna esos objetivos al curso y define las reglas de evaluación.
3. El **estudiante** resuelve las actividades y recibe retroalimentación inmediata.
4. El **apoderado** sigue el progreso de su estudiante cuando la UTP valida el vínculo.

Es un MVP académico con datos ficticios: la app apoya al docente, no lo reemplaza, y no genera diagnósticos automáticos.

## Roles y permisos

La app abre con un **login** contra `ms-usuarios`. El rol lo define la cuenta, y la sesión queda guardada en el dispositivo (DataStore). Cada pantalla de inicio tiene los botones **Mi perfil** y **Cerrar sesión**.

| Rol | Pantalla de inicio | Qué puede hacer | Qué no puede hacer | Permisos |
|---|---|---|---|---|
| **Jefatura UTP** | Panel UTP | Crear, editar, eliminar y autorizar los OA y actividades de las 4 asignaturas. Aprobar o rechazar las solicitudes de vínculo de apoderados. | Ver resultados de estudiantes. | `GESTIONAR_CONTENIDOS`, `GESTIONAR_USUARIOS`, `VALIDAR_VINCULOS`, `EDITAR_PERFIL` |
| **Docente** | Panel Docente | Elegir su asignatura, asignar al curso los OA autorizados, configurar parámetros de evaluación, ver el rendimiento por OA y generar o exportar el informe pedagógico con su observación. | Crear o editar OA. | `ASIGNAR_OA`, `VER_INFORMES`, `EDITAR_PERFIL` |
| **Estudiante** | Mis asignaturas | Ver solo los OA asignados, resolver desafíos con intentos limitados, escuchar instrucciones, abrir material de aprendizaje y tomar la foto de su credencial. | Ver puntajes, promedios o informes. | `RESOLVER_EVALUACION`, `VER_PROGRESO_PROPIO`, `EDITAR_PERFIL` |
| **Apoderado** | Mis estudiantes | Registrarse, solicitar vínculos con estudiantes y ver en solo lectura el progreso de los estudiantes aprobados por la UTP. | Ver estudiantes no vinculados. | `VER_PROGRESO_VINCULADOS`, `EDITAR_PERFIL` |

Las cuentas de UTP, docentes y estudiantes las crea la UTP (`POST /api/usuarios`). El único registro público es el del apoderado.

## Funcionalidades

### Cuenta y sesión

- **Login** con validación por campo y botón para mostrar u ocultar la contraseña. Los errores se muestran con un mensaje claro: credenciales incorrectas, cuenta pendiente o servidor apagado.
- **Registro de apoderado.** Pide nombre, apellido, correo, contraseña (8 caracteres o más, con una letra y un número), confirmación y correo del estudiante. La cuenta queda **pendiente de validación por la UTP**.
- **Recuperar contraseña en 2 pasos.** No hay servidor de correo, así que la app muestra el código de 6 dígitos que entrega `ms-usuarios` como un correo simulado. El código vence en 10 minutos y sirve una sola vez.
- **Mi perfil** para los 4 roles: edita nombre, apellido y correo, y cambia la contraseña.

### UTP

- **Catálogo curricular.** Desde Panel UTP → asignatura, administra los objetivos (código Mineduc, descripción, autorizado o borrador) y sus actividades de selección múltiple en `ms-contenidos`.
- **Solicitudes de apoderados.** Bandeja con las solicitudes `PENDIENTE`, de la más antigua a la más nueva, con apoderado, estudiante, correo y fecha.
  - **Aprobar** activa la cuenta del apoderado.
  - **Rechazar** pide confirmación.
  - La lista se refresca después de cada acción.

### Docente

- **Objetivos de aprendizaje.** Ve los OA autorizados de su asignatura, marca cuáles asigna al curso y consulta su rendimiento: resultados, promedio y estado.
- **Parámetros de evaluación.** Formulario por asignatura con validaciones desacopladas en `TeacherFormViewModel`. Los campos son nombre, código o correo, máximo de intentos (1 a 5) y fecha límite (`AAAA-MM-DD`, no anterior a hoy), con una confirmación obligatoria.
- **Informe pedagógico general (JSON).** Reúne los resultados de `ms-resultados` y los objetivos de `ms-contenidos`. Incluye:
  - Puntaje global.
  - Desglose por asignatura y OA.
  - Fortalezas y áreas de refuerzo.
  - La observación del docente.

  Se guarda en el almacenamiento privado o se exporta con el gestor de archivos (SAF).

### Estudiante

- El inicio lo saluda con el nombre de su cuenta ("¡Hola, Martina!"), tomado de la sesión.
- Ve sus asignaturas y solo los OA autorizados y asignados. El estado de cada OA es simple: ✓ logrado o en proceso.
- **Desafíos de selección múltiple.** Las alternativas aparecen en orden aleatorio y la retroalimentación es inmediata. El estudiante ve su avance ("Desafío N de M", "Intento N de M") y queda bloqueado al agotar los intentos.
- Al terminar, el resultado se guarda en Room y se envía a `ms-resultados` por cada OA asignado. Si el servidor no responde, Room lo conserva y el estudiante no ve un error.
- **Escuchar instrucción** con Text-to-Speech y **material de aprendizaje** (Dog CEO) en Ciencias Naturales.
- **Credencial escolar** con foto tomada por la cámara.

### Apoderado

- **Mis estudiantes:**
  - Estudiantes con vínculo aprobado.
  - Solicitudes pendientes o rechazadas, con su estado.
  - Botón para pedir un vínculo con otro estudiante.
- **Progreso del estudiante** en solo lectura, por asignatura y OA. Usa la misma regla del docente: **Logrado** (2 resultados o más y promedio de 60 o más), **Refuerzo** o **En proceso**. Antes de mostrarlo, comprueba que el estudiante esté vinculado.
- Si un servicio no responde, la pantalla lo indica:
  - Sin `ms-resultados`, muestra los objetivos sin rendimiento.
  - Sin `ms-contenidos` o `ms-usuarios`, muestra un mensaje de error.

### Regla de aprobación

`ms-resultados` calcula `GET /api/resultados/aprobacion?estudianteId&oaId`:

- Con menos de 2 resultados, el OA queda **En proceso**.
- Con 2 o más, queda **Logrado** si el promedio es 60 o más, y **Refuerzo** si es menor.

La misma función (`estadoRendimiento`) se usa en las vistas del docente y del apoderado.

## Arquitectura

```text
┌────────────────────────── App Android (Kotlin, Compose) ──────────────────────────┐
│  ui/        Pantallas Compose y navegación (por permisos; inicio = usuario.rutaInicio())│
│  viewmodel/ Estado con StateFlow y validaciones (auth, apoderado, utp, teacher, student)│
│  domain/    Usuario abstracto + 4 subclases, Permiso, Rol, Vinculo, AuthException       │
│  data/      Repositorios (interfaces + Retrofit), Room, SharedPreferences, DataStore    │
└───────────────┬───────────────────────┬───────────────────────┬──────────────────────┘
                │ HTTP (10.0.2.2)        │                        │ HTTPS
       ┌────────▼────────┐  ┌───────────▼─────────┐  ┌───────────▼─────────┐  ┌─────────────┐
       │ ms-resultados   │  │ ms-contenidos       │  │ ms-usuarios         │  │ Dog CEO API │
       │ :9081           │  │ :9082               │  │ :9083               │  └─────────────┘
       │ resultadosdb    │  │ contenidosdb        │  │ usuariosdb          │
       │ MySQL :3307     │  │ MySQL :3308         │  │ MySQL :3309         │
       └─────────────────┘  └─────────────────────┘  └─────────────────────┘
```

- **App: MVVM con capa domain.** Las pantallas solo observan el `StateFlow` de su ViewModel. Los ViewModels dependen de repositorios: `UsuariosRepository` y `VinculosRepository` son interfaces, y su implementación usa Retrofit. Esto permite probarlos con MockK.
- **POO en `domain/usuario/`:**
  - `Usuario` es una clase abstracta. `UsuarioUtp`, `UsuarioDocente`, `UsuarioEstudiante` y `UsuarioApoderado` sobrescriben `permisos()` y `rutaInicio()`.
  - La navegación llama a `usuario.rutaInicio()` sin un `when` por rol, y las opciones se muestran con `usuario.tienePermiso(...)`.
  - Los errores son la excepción sellada `AuthException` (`CredencialesInvalidas`, `CuentaPendiente`, `CorreoYaRegistrado`, `CodigoInvalido`, `SinConexion`, `Rechazada`), cada una con su mensaje para la pantalla.
- **Backend: tres microservicios independientes.**
  - Usan Spring Boot 3.3.5 y Java 17, y cada uno es dueño de su base MySQL 8.4.
  - Están organizados en capas: `controller`, `service`, `repository`, `model`, `dto` y `exception`.
  - La app combina sus datos. La única llamada entre servicios es de `ms-resultados` a `ms-usuarios`, para comprobar el vínculo de un apoderado.
  - Cada servicio aplica los permisos del rol que la app envía en las cabeceras de la sesión (ver [Permisos en el backend](#permisos-en-el-backend)).
  - En `ms-usuarios`, `Usuario` también es una clase abstracta con una subclase por rol (herencia `SINGLE_TABLE`). Las contraseñas se guardan con BCrypt.

## Almacenamiento local y externo

| Dónde | Qué guarda | Por qué |
|---|---|---|
| **Room (SQLite)**, tabla `resultados_prueba` y catálogo local | Resultados de cada evaluación e intentos usados por OA. | La evaluación no depende de la red: el resultado queda guardado aunque `ms-resultados` esté apagado, y el control de intentos funciona sin conexión. |
| **SharedPreferences** | Parámetros de evaluación y OA asignados por asignatura, y nombre del perfil del estudiante. | Son pocos datos de configuración, clave-valor y propios del dispositivo. |
| **DataStore Preferences** | Sesión del usuario: id, rol, nombre y correo. | Es asíncrono y seguro para corrutinas. Permite reabrir la app sin pedir el login. |
| **Almacenamiento interno** (`filesDir`) | Foto de la credencial y reportes JSON guardados en memoria local. | Son archivos privados de la app que no necesitan permisos de almacenamiento. |
| **MySQL en Docker** (una base por microservicio) | Catálogo de OA y actividades, resultados de todos los estudiantes, y usuarios con sus vínculos. | Son datos compartidos entre roles y dispositivos. La UTP, el docente, el estudiante y el apoderado deben ver la misma información. |

## Recursos nativos y permisos

| Recurso | Uso | Permiso o mecanismo |
|---|---|---|
| **Cámara** | Foto de la credencial escolar (Mi perfil → Foto de mi credencial). | `android.permission.CAMERA`, solicitado en tiempo de ejecución; `TakePicturePreview`. La cámara se declara como opcional (`required="false"`). |
| **Storage Access Framework** | Exportar el informe JSON a la carpeta que elija el docente. | `CreateDocument`. No necesita permisos de almacenamiento. |
| **Text-to-Speech** | Botón "Escuchar instrucción" en los desafíos. | Motor TTS del sistema en español; declarado en `<queries>` para Android 11+. |
| **Red** | Microservicios locales y Dog CEO. | `android.permission.INTERNET`; tráfico HTTP habilitado para el backend local de desarrollo. |

## API externa Dog CEO

En **Ciencias Naturales**, el botón **Material de aprendizaje** abre una foto aleatoria de un perro con preguntas para observar y describir. `DogCeoApi` consulta `GET https://dog.ceo/api/breeds/image/random`, sin autenticación, y `DogCeoRepository` descarga la imagen. El recurso indica cuando está cargando, permite pedir otra foto y ofrece reintentar si falla. La evaluación no depende de él. [Documentación de Dog CEO](https://dog.ceo/dog-api/documentation/random)

## Microservicios y endpoints

| Servicio | Puerto | Base MySQL | URL en el emulador | Responsabilidad |
|---|---:|---|---|---|
| `ms-resultados` | 9081 | `resultadosdb` (`localhost:3307`) | `http://10.0.2.2:9081/` | Resultados y regla de aprobación. |
| `ms-contenidos` | 9082 | `contenidosdb` (`localhost:3308`) | `http://10.0.2.2:9082/` | Objetivos de aprendizaje y actividades. |
| `ms-usuarios` | 9083 | `usuariosdb` (`localhost:3309`) | `http://10.0.2.2:9083/` | Usuarios, roles, login, recuperación y vínculos de apoderados. |

### Permisos en el backend

Ocultar pantallas en la app no basta: cada microservicio revisa también quién llama.

- **Cabeceras de la sesión.** La app agrega `X-Usuario-Id` y `X-Rol` de la sesión abierta a cada solicitud, con el interceptor de OkHttp `CabecerasSesionInterceptor`.
- **Revisión en cada servicio.** Un `HandlerInterceptor` en el paquete `seguridad` revisa cada solicitud y aplica las reglas de `ReglasAcceso`.
- **Respuestas de error.** Sin cabeceras, el servicio responde **401** "Falta identificar al usuario". Si el rol no permite la operación, responde **403** con el motivo, en el mismo formato `{status, mensaje}`.
- **Rutas públicas.** Solo son públicos el registro, el login y la recuperación de contraseña (`/api/auth/**`).

| Servicio | Operación | UTP | Docente | Estudiante | Apoderado |
|---|---|:-:|:-:|:-:|:-:|
| `ms-contenidos` | Leer objetivos y actividades | ✓ | ✓ | ✓ | ✓ |
| `ms-contenidos` | Crear, editar, autorizar o eliminar objetivos y actividades | ✓ | — | — | — |
| `ms-resultados` | Listar resultados y ver la aprobación de un estudiante | ✓ | ✓ | Solo los propios | Solo de un estudiante vinculado y aprobado |
| `ms-resultados` | Registrar un resultado | — | — | Solo a su nombre | — |
| `ms-resultados` | Obtener, editar o eliminar un resultado por id | ✓ | ✓ | — | — |
| `ms-usuarios` | Registro, login y recuperación | Público | Público | Público | Público |
| `ms-usuarios` | Listar, crear, desactivar y reactivar cuentas | ✓ | — | — | — |
| `ms-usuarios` | Bandeja de vínculos: listar, aprobar y rechazar | ✓ | — | — | — |
| `ms-usuarios` | Editar su perfil y cambiar su contraseña | Solo la propia | Solo la propia | Solo la propia | Solo la propia |
| `ms-usuarios` | Ver un usuario, y los vínculos y estudiantes de un apoderado | Cualquiera | Solo el propio | Solo el propio | Solo el propio |

Para saber si un apoderado puede ver los resultados de un estudiante, `ms-resultados` pregunta a `ms-usuarios` por los estudiantes vinculados y aprobados (`GET /api/usuarios/{apoderadoId}/estudiantes`). Es la única llamada entre servicios: los vínculos son datos de `ms-usuarios`, y copiarlos a otra base los desincronizaría. La URL se configura con `mpaz.usuarios.url`. Si `ms-usuarios` no responde, la consulta del apoderado devuelve **503** con un mensaje claro.

Sin token, las cabeceras no prueban la identidad del usuario. Es un límite declarado del MVP, y el paso siguiente sería firmar la sesión con JWT.

La lista completa de endpoints, con métodos, códigos de respuesta, reglas y ejemplos `curl`, está en **[backend/README.md](backend/README.md)**. Las URL de la app están en `android-app/app/src/main/java/cl/duoc/mpazpro/data/remote/RetrofitClient.kt`. En el emulador, `10.0.2.2` apunta al computador anfitrión. En un teléfono físico, cambia esa dirección por la IP del computador y recompila.

## Ejecución desde cero

### Requisitos

- Git, **JDK 17** y **Docker** con el plugin Compose.
- Android Studio con Android SDK Platform 35, o solo el SDK más un emulador con Android 8.0 (API 26) o superior.
- Conexión a Internet en la primera ejecución, para descargar las dependencias de Gradle y Maven y las imágenes de MySQL.

### 1. Clonar

```bash
git clone https://github.com/miguelpastenm-web/acad-MPAZ-PRO-2-App.git
cd acad-MPAZ-PRO-2-App
```

### 2. Levantar las bases MySQL

Desde `backend/`, levanta los tres contenedores MySQL (`mpaz-db-resultados`, `mpaz-db-contenidos` y `mpaz-db-usuarios`, en los puertos 3307 a 3309):

```bash
cd backend
docker compose up -d
docker compose ps
```

Espera a que los tres aparezcan como `healthy`. No necesitas `.env`: el compose y los servicios usan los mismos valores por defecto (usuario `mpaz`).

### 3. Arrancar los microservicios

Abre una terminal por servicio, desde la raíz del clon. La primera vez, `mvnw` descarga Maven y las dependencias:

```bash
cd backend/ms-resultados && ./mvnw spring-boot:run
```

```bash
cd backend/ms-contenidos && ./mvnw spring-boot:run
```

```bash
cd backend/ms-usuarios && ./mvnw spring-boot:run
```

Con la base vacía, `ms-usuarios` crea los [usuarios de prueba](#usuarios-de-prueba). Para comprobar que los tres responden, consulta como UTP (los servicios exigen las cabeceras de identidad):

```bash
UTP=(-H 'X-Usuario-Id: 3' -H 'X-Rol: UTP')
curl -s "${UTP[@]}" localhost:9081/api/resultados && curl -s "${UTP[@]}" localhost:9082/api/objetivos && curl -s "${UTP[@]}" localhost:9083/api/usuarios
```

Sin Docker, cada servicio también arranca con H2 si agregas `-Dspring-boot.run.profiles=h2`.

### 4. Cargar el catálogo de ejemplo

Con `ms-contenidos` en marcha, carga los datos ficticios: 12 OA, 3 por asignatura (9 autorizados y 3 en borrador), y 18 actividades. El script no repite la carga si ya hay objetivos.

```bash
bash docs/seed-objetivos.sh
```

### 5. Ejecutar la app

- **Android Studio:** abre la carpeta `android-app/`, espera la sincronización de Gradle (Gradle JDK 17), inicia un emulador y presiona **Run**.
- **Terminal:** primero indica dónde está el Android SDK, si no tienes definida la variable `ANDROID_HOME`. Android Studio crea este archivo solo; desde la terminal hay que crearlo:

  ```bash
  echo "sdk.dir=$HOME/Android/Sdk" > android-app/local.properties
  ```

  Luego, con un emulador encendido:

  ```bash
  cd android-app
  ./gradlew installDebug
  ```

  También puedes instalar el APK firmado:

  ```bash
  adb install release/mpaz-pro-release.apk
  ```

  El APK de depuración y el firmado tienen firmas distintas. Para cambiar de uno a otro, desinstala primero la app:

  ```bash
  adb uninstall cl.duoc.mpazpro
  ```

### 6. Recorrido sugerido

1. **UTP** (`utp@mpaz.cl`): revisa los objetivos de una asignatura.
2. **Docente** (`docente@mpaz.cl`): en Ciencias Naturales, asigna los OA y guarda los parámetros de evaluación.
3. **Estudiante** (`estudiante@mpaz.cl`): resuelve dos evaluaciones y ve los OA logrados.
4. **Docente**: abre **Informes y observaciones**, escribe una observación y guarda o exporta el JSON.
5. **Apoderado**:
   1. Crea una cuenta con **Crea tu cuenta**. El login queda pendiente.
   2. Como UTP, apruébala en **Solicitudes de apoderados**.
   3. Entra como apoderado y abre el progreso del estudiante.

### Detener y limpiar

```bash
cd backend
docker compose down
```

Detén los servicios con `Ctrl+C` en cada terminal. `docker compose down -v` borra además los volúmenes, es decir, todos los datos de las tres bases, y no se puede deshacer.

## Usuarios de prueba

`ms-usuarios` los crea al arrancar con la base vacía. Todos usan la contraseña `Mpaz2026`.

| Correo | Rol | Nombre |
|---|---|---|
| `utp@mpaz.cl` | Jefatura UTP | Patricia Soto |
| `docente@mpaz.cl` | Docente | Carolina Muñoz |
| `estudiante@mpaz.cl` | Estudiante (id 1, el estudiante de ejemplo de la app) | Martina Rojas |
| `apoderado@mpaz.cl` | Apoderado, ya vinculado con Martina Rojas | Jorge Rojas |

## Pruebas y cobertura

**App Android:** 344 pruebas unitarias, todas aprobadas. Usan JUnit 4 y 5, Kotest, MockK y kotlinx-coroutines-test, con los servidores simulados.

```bash
cd android-app
./gradlew testDebugUnitTest
./gradlew createDebugUnitTestCoverageReport
./gradlew assembleDebug
```

| Paquete | Pruebas | Cobertura de líneas | Cobertura de instrucciones |
|---|---:|---:|---:|
| `data.repository` | 74 | 92,7 % | 90,9 % |
| `domain.usuario` | 13 | 100 % | 98,8 % |
| `viewmodel.auth` | 48 | 99,4 % | 94,8 % |
| `viewmodel.apoderado` | 19 | 100 % | 87,7 % |
| `viewmodel.utp` | 29 | 98,7 % | 93,5 % |
| `viewmodel.teacher` | 71 | 98,2 % | 93,0 % |
| `viewmodel.student` | 78 | 92,8 % | 84,3 % |

Los paquetes de lógica (`viewmodel`, `data.repository` y `domain.usuario`) superan el 80 %. El total del informe es menor porque incluye las pantallas Compose, que no se cubren con pruebas unitarias JVM. Las rutas de los informes son:

- Pruebas: `android-app/app/build/reports/tests/testDebugUnitTest/index.html`
- Cobertura: `android-app/app/build/reports/coverage/test/debug/index.html`

**Backend:** 167 pruebas JUnit 5 y Mockito, todas aprobadas: 45 en `ms-resultados`, 41 en `ms-contenidos` y 81 en `ms-usuarios`. Incluyen las reglas de permisos de cada servicio (casos permitidos y rechazados) y pruebas HTTP con MockMvc de las respuestas 401, 403 y 503.

```bash
(cd backend/ms-resultados && ./mvnw test)
(cd backend/ms-contenidos && ./mvnw test)
(cd backend/ms-usuarios && ./mvnw test)
```

Evidencias en `docs/capturas/`:

- [Resumen de las 344 pruebas](docs/capturas/test-resultados-344.jpg)
- Cobertura JaCoCo:
  - [total](docs/capturas/jacoco-total.jpg)
  - [`data.repository`](docs/capturas/jacoco-data-repository.jpg)
  - [`domain.usuario`](docs/capturas/jacoco-domain-usuario.jpg)
  - [`viewmodel.auth`](docs/capturas/jacoco-viewmodel-auth.jpg)
  - [`viewmodel.apoderado`](docs/capturas/jacoco-viewmodel-apoderado.jpg)
  - [`viewmodel.utp`](docs/capturas/jacoco-viewmodel-utp.jpg)
  - [`viewmodel.teacher`](docs/capturas/jacoco-viewmodel-teacher.jpg)
  - [`viewmodel.student`](docs/capturas/jacoco-viewmodel-student.jpg)

## APK firmado y almacén de claves

- **APK release firmado:** [`release/mpaz-pro-release.apk`](release/mpaz-pro-release.apk), versión 2.0.3.
- **Almacén de claves:** `android-app/keystore/mpaz-release.jks`, alias `mpaz`. `signingConfigs` en `android-app/app/build.gradle.kts` lo usa en la variante `release`.
- **Certificado:** `CN=Miguel Pasten, OU=Informatica, O=Duoc UC, L=Santiago, ST=RM, C=CL`, SHA-256 `f04a4d29898edc6623cd364eeb68a025fa1730839aa6699c783545fbc2e24dfa`, firma con APK Signature Scheme v2.
- Verificación: [apksigner](docs/capturas/apk-firmado-apksigner.txt) y [keytool](docs/capturas/keystore-jks-keytool.txt).

El almacén y sus claves se versionan porque la entrega académica lo exige. En un proyecto real se mantienen fuera del repositorio.

Para generar el APK otra vez y comprobar su firma (`apksigner` está en Android SDK Build-Tools):

```bash
cd android-app
./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release.apk ../release/mpaz-pro-release.apk
cd ..
apksigner verify --verbose --print-certs release/mpaz-pro-release.apk
keytool -list -v -keystore android-app/keystore/mpaz-release.jks
```

## Identidad visual

La app tiene nombre, ícono y logo propios en lugar de los de plantilla.

- **Nombre:** `MPAZ PRO` (`app_name` en `res/values/strings.xml`), el mismo que usan el login, el informe JSON y esta documentación.
- **Ícono:** un libro abierto (lectura y escritura, por la Escritora Marcela Paz) con una estrella amarilla (el logro de los Objetivos de Aprendizaje).
- **Colores:** fondo `#2258A2` (`AzulPrincipal` del tema), libro blanco y acento `#F5B731`. Son los mismos azules del tema Material 3 de la app, así que el ícono y las pantallas se ven como una sola marca.
- **Ícono adaptativo:** `mipmap-anydpi/ic_launcher.xml` y `ic_launcher_round.xml` combinan `drawable/ic_launcher_background.xml` y `drawable/ic_launcher_foreground.xml`. El dibujo queda dentro de la zona segura de 66 dp, así que se ve completo con cualquier forma de máscara (círculo, cuadrado redondeado, gota). Como `minSdk` es 26, todos los dispositivos usan el ícono vectorial y no hacen falta PNG por densidad.
- **Ícono temático:** `drawable/ic_launcher_monochrome.xml` es la versión de un color que Android 13 o superior usa cuando se activan los íconos temáticos.
- **Logo dentro de la app:** `drawable/logo_mpaz.xml` se muestra en el encabezado del inicio de sesión.

Capturas: [ícono en el launcher](docs/capturas/app-00-icono-launcher.png) y [logo en el login](docs/capturas/app-01-inicio.png).

## Capturas

Las capturas son del emulador Pixel 8, con los tres servicios sobre MySQL en Docker.

**Flujo pedagógico (UTP → docente → estudiante):**

- [app-00 · ícono en el launcher](docs/capturas/app-00-icono-launcher.png)
- [app-01 · login con el logo](docs/capturas/app-01-inicio.png)
- [app-02 · objetivos de la UTP](docs/capturas/app-02-utp-objetivos.png)
- [app-03 · el docente asigna los OA](docs/capturas/app-03-docente-objetivos.png)
- [app-04 · parámetros de evaluación](docs/capturas/app-04-docente-parametros.png)
- [app-05 · inicio del estudiante](docs/capturas/app-05-estudiante-inicio.png)
- [app-06 · material de aprendizaje (Dog CEO)](docs/capturas/app-06-estudiante-material.png)
- [app-07 · desafío con retroalimentación](docs/capturas/app-07-estudiante-actividad.png)
- [app-08 · evaluación guardada](docs/capturas/app-08-estudiante-evaluacion-guardada.png)
- [app-09 · informe del docente](docs/capturas/app-09-docente-informe.png)
- [app-10 · OA logrados del estudiante](docs/capturas/app-10-estudiante-logrado.png)
- [app-11 · observación del docente](docs/capturas/app-11-docente-informe-observacion.png)
- [app-21 · Mi perfil](docs/capturas/app-21-perfil.png)

**Flujo de vínculos (apoderado ↔ UTP):**

- [app-12 · registro pendiente](docs/capturas/app-12-apoderado-registro-pendiente.png)
- [app-13 · login pendiente](docs/capturas/app-13-apoderado-login-pendiente.png)
- [app-14 · Panel UTP con solicitudes](docs/capturas/app-14-utp-inicio-solicitudes.png)
- [app-15 · bandeja de la UTP](docs/capturas/app-15-utp-bandeja-pendiente.png)
- [app-16 · confirmación del rechazo](docs/capturas/app-16-utp-confirmar-rechazo.png)
- [app-17 · vínculo aprobado](docs/capturas/app-17-utp-vinculo-aprobado.png)
- [app-18 · inicio del apoderado](docs/capturas/app-18-apoderado-inicio.png)
- [app-19 · progreso del estudiante](docs/capturas/app-19-apoderado-progreso.png)
- [app-20 · solicitud con un correo inexistente](docs/capturas/app-20-apoderado-solicitar-vinculo.png)

## Estructura del repositorio

```text
acad-MPAZ-PRO-2-App/
├── android-app/                 Proyecto Android (abrir esta carpeta en Android Studio)
│   ├── keystore/                Almacén de claves mpaz-release.jks
│   ├── gradle/libs.versions.toml Versiones de las dependencias
│   └── app/src/
│       ├── main/java/cl/duoc/mpazpro/
│       │   ├── domain/usuario/  Usuario y subclases por rol, Permiso, Rol, Vinculo, AuthException
│       │   ├── data/
│       │   │   ├── local/       Room (database, dao, entities), SharedPreferences, DataStore y reportes
│       │   │   ├── remote/      RetrofitClient, APIs (resultados, contenidos, usuarios, Dog CEO) y dto/
│       │   │   └── repository/  Repositorios local y remotos
│       │   ├── ui/              components/, navigation/, theme/ y screens/ (auth, apoderado, utp, teacher, student)
│       │   └── viewmodel/       auth/, apoderado/, utp/, teacher/ y student/
│       ├── test/                Pruebas unitarias JVM
│       └── androidTest/         Pruebas instrumentadas
├── backend/                     ms-resultados, ms-contenidos, ms-usuarios y docker-compose.yml
├── docs/                        Capturas, evidencias y seed-objetivos.sh
└── release/                     APK release firmado
```

**Tecnologías.** La app usa Kotlin 2.2, Jetpack Compose y Material 3, Navigation Compose, ViewModel y StateFlow, y corrutinas. Para datos usa Room con KSP, DataStore, SharedPreferences, y Retrofit 2.11 con Gson. Se compila con API 35 (mínimo 26), JDK 17, Gradle 8.13 y AGP 8.13.1. El backend usa Spring Boot 3.3.5, Spring Data JPA, Bean Validation, MySQL 8.4 y H2, y BCrypt.

## Limitaciones y mejoras

Limitaciones del MVP:

- La app evalúa a un único estudiante de ejemplo (id 1). La asignación de OA y los parámetros se guardan en el dispositivo del docente.
- No hay token de sesión (JWT). Los servicios aplican los permisos según las cabeceras `X-Usuario-Id` y `X-Rol` que envía la app, pero sin firma no prueban la identidad del usuario.
- El código de recuperación se muestra en la app porque no hay servidor de correo.
- El material de aprendizaje solo existe para Ciencias Naturales.
- La lectura en voz alta depende de que el motor TTS en español esté instalado.

Mejoras posibles:

- Cursos y matrícula reales con varios estudiantes.
- Autenticación con token.
- Avisar al apoderado cuando la UTP resuelve su solicitud.
- Más actividades y material.
- Reportes en PDF.

## Autoría

- **Autor:** Miguel Pasten Medina.
- **Aportes anteriores:** Fabián Aguilar participó en etapas previas del proyecto:
  - Integración de `ms-contenidos` en los flujos docente y estudiante.
  - Recurso educativo con Dog CEO.
  - Pruebas de contenidos y Dog CEO.
  - Documentación inicial del backend.

  Sus commits se conservan en el historial (`git shortlog -sne`).
- **Planificación:** [Tablero Trello MPAZ PRO DSY1105](https://trello.com/b/M2z1OkvY/mpaz-pro-dsy1105).
