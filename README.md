# Vértice

Concesionario ficticio con tres modelos eléctricos. La aplicación permite comparar el Alba GT, el Bruma X y el Cima S y solicitar una prueba de conducción. Cada envío válido guarda una solicitud con la fecha preferida. La confirmación de cita y el envío de correos quedan fuera de esta aplicación.

## Ejecutar en local

Necesitas un JDK 21 con `JAVA_HOME` configurado. El proyecto utiliza [Spring Boot](https://spring.io/projects/spring-boot/) 4.2.1. El wrapper descarga Apache Maven 3.9.16 y comprueba su suma SHA-256. La primera compilación necesita conexión a Maven Central.

En PowerShell, desde la raíz del proyecto, ejecuta

```powershell
.\mvnw.cmd clean verify
java -jar target/concesionario-1.0.0.jar
```

En Linux o macOS usa `sh mvnw clean verify` y después el mismo comando de Java. También puedes iniciar el proyecto con `.\mvnw.cmd spring-boot:run`.

Abre [Vértice](http://127.0.0.1:8082/). El servidor escucha en la interfaz local y permite cambiar el puerto con la variable `PORT`. Usa datos ficticios en el perfil predeterminado `demo`. Las solicitudes se guardan en memoria en H2 y se pierden al detener el proceso con `Ctrl+C`.

## Exportar el catálogo estático

Con Node.js instalado, ejecuta `node tools/exportar.cjs` en la raíz. El resultado se escribe en `dist/`. Esta versión permite explorar el catálogo sin Java ni base de datos. Para guardar solicitudes necesitas la aplicación Spring Boot.

## API y privacidad

| Método | Ruta | Respuesta |
| --- | --- | --- |
| GET | `/api/estado` | `demo` indica si se usa la base temporal. |
| GET | `/api/modelos` | Lista de nombres de modelos disponibles. |
| GET | `/api/csrf` | Nombre de cabecera y token para la sesión actual. |
| POST | `/api/pruebas` | HTTP 201 y un mensaje de recepción sin datos personales. |

La página solicita primero un token de [protección CSRF de Spring Security](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) y envía el JSON desde el mismo origen, con la cookie de sesión y la cabecera `X-CSRF-TOKEN`. El servidor devuelve 403 si la sesión y el token no coinciden y 400 si los datos son incorrectos.

| Campo | Validación |
| --- | --- |
| `nombre`, `apellidos` | De 1 a 60 caracteres. Se admiten letras con acentos, espacios, guiones, puntos y apóstrofos. |
| `correo` | Dirección de correo de hasta 150 caracteres. |
| `modelo` | Uno de los valores de `/api/modelos`. |
| `fecha` | Fecha `AAAA-MM-DD` desde mañana hasta 90 días a partir de hoy, inclusive, según el calendario local del servidor. |

La API rechaza los campos adicionales. Cada solicitud se guarda en `solicitud_prueba` sin NIF y sin crear una cuenta. La entidad histórica `Usuario` mantiene su tabla `usuario` y su identificador JPA. Las solicitudes y los usuarios no tienen rutas públicas de lectura.

## Persistencia en MySQL

1. Crea una base de datos para Vértice. Revisa y aplica una vez [mysql.sql](src/main/resources/mysql.sql) con una cuenta autorizada. El script crea únicamente las tablas que falten.
2. Configura las variables de entorno `DB_NAME`, `DB_USER` y `DB_PASSWORD`. Los valores predeterminados de `DB_HOST` y `DB_PORT` son `127.0.0.1` y `3306`. Mantén las credenciales fuera del repositorio y renueva las que se hayan publicado en versiones anteriores.
3. Ejecuta `java -jar target/concesionario-1.0.0.jar --spring.profiles.active=mysql`. Este perfil valida el esquema al arrancar. La cuenta de la aplicación necesita poder consultar los metadatos de las tablas e insertar solicitudes.

Las pruebas de `clean verify` usan H2. Verifican los límites del formulario, la protección de sesión, la privacidad de las respuestas y la generación del identificador de usuario.
