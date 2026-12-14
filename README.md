# Spring-Boot-tienda

Migracion de la tienda de mascotas **Pet Shop** (proyecto Symfony `symfony-tienda`) a
**Spring Boot**. Mantiene el mismo diseno, las mismas paginas, el carrito por sesion,
la autenticacion y el panel de administracion.

## Tecnologias

| Capa | Symfony original | Spring Boot |
|------|------------------|-------------|
| Lenguaje | PHP 8.1 | Java 17 |
| Framework | Symfony 6.4 | Spring Boot 3.5.16 |
| Vistas | Twig | Thymeleaf |
| Persistencia | Doctrine ORM + MySQL | Spring Data JPA + PostgreSQL |
| Seguridad | Symfony Security | Spring Security |
| Panel admin | EasyAdmin | Controladores + vistas propias |
| Build | Composer | Maven (wrapper incluido) |

## Funcionalidades migradas

- Pagina de inicio, About, Services, Pricing, Team, Testimonial, Contact y Blog.
- Listado de productos con carrusel, ficha de producto (modal con AJAX) y API `GET /api/productos/{id}`.
- Carrito de la compra guardado en sesion:
  - anadir producto (`POST /cart/add`),
  - actualizar cantidad (`PATCH /cart/update`),
  - eliminar producto (`DELETE /cart/delete`),
  - vista del carrito con total y numero de articulos.
- Registro de usuarios con validacion (email, contrasena minima de 6 caracteres y aceptacion de terminos).
- Login con email/contrasena, "remember me", logout y proteccion del panel de administracion con `ROLE_ADMIN`.
- Panel de administracion:
  - dashboard con contadores,
  - CRUD de productos,
  - CRUD de miembros del equipo,
  - subida de imagenes (se guardan en `data/img` y se sirven en `/img/**`).
- Datos de ejemplo cargados automaticamente la primera vez.

## Requisitos

- Java 17 o superior.
- No hace falta instalar Maven: el proyecto incluye `mvnw` / `mvnw.cmd`.
- PostgreSQL 14 o superior (o Docker para levantar el contenedor incluido).

## Como ejecutar

1. Levanta PostgreSQL. La forma mas rapida es con el `docker-compose.yml` incluido:

   ```bash
   docker compose up -d
   ```

   Tambien puedes usar un PostgreSQL ya instalado y crear la base de datos a mano
   (ver el apartado [Base de datos](#base-de-datos)).

2. Arranca la aplicacion:

   ```bash
   ./mvnw spring-boot:run
   ```

En Windows:

```bat
mvnw.cmd spring-boot:run
```

La aplicacion queda disponible en:

- Tienda: <http://localhost:8080/>
- Login: <http://localhost:8080/login>
- Registro: <http://localhost:8080/register>
- Panel admin: <http://localhost:8080/admin>

Para generar el jar ejecutable:

```bash
./mvnw clean package
java -jar target/spring-boot-tienda-1.0.0.jar
```

## Usuarios de prueba

| Email | Contrasena | Rol |
|-------|------------|-----|
| `admin@tienda.com` | `admin123` | `ROLE_ADMIN` + `ROLE_USER` |
| `user@tienda.com` | `user123` | `ROLE_USER` |

Se crean automaticamente si la tabla de usuarios esta vacia.

## Estructura del proyecto

```
Spring-Boot-tienda/
├── pom.xml
├── docker-compose.yml   # PostgreSQL 17 listo para usar
├── mvnw / mvnw.cmd
├── src/main/java/com/carcasbla/tienda/
│   ├── TiendaApplication.java
│   ├── config/          # Seguridad, recursos estaticos y datos de ejemplo
│   ├── controller/      # Paginas, productos, carrito, API, registro...
│   │   └── admin/       # Dashboard y CRUD del panel
│   ├── dto/             # Formularios y lineas de carrito
│   ├── model/           # Entidades Product, Team y User
│   ├── repository/      # Repositorios Spring Data JPA
│   └── service/         # Carrito, productos, equipo, usuarios e imagenes
├── src/main/resources/
│   ├── application.properties
│   ├── static/          # CSS, JS, imagenes y librerias del tema
│   └── templates/       # Vistas Thymeleaf (tienda y admin)
└── src/test/java/...    # Tests de contexto, paginas, API y carrito
```

## Rutas principales

| Metodo | Ruta | Descripcion |
|--------|------|-------------|
| GET | `/` | Inicio |
| GET | `/about`, `/service`, `/price`, `/team`, `/testimonial`, `/contact` | Paginas informativas |
| GET | `/product` | Listado de productos |
| GET | `/blog`, `/detail` | Blog y detalle |
| GET | `/cart` | Ver carrito |
| POST | `/cart/add` | Anadir producto (JSON) |
| PATCH | `/cart/update` | Actualizar cantidad (JSON) |
| DELETE | `/cart/delete` | Eliminar producto (JSON) |
| GET | `/api/productos/{id}` | Producto en JSON |
| GET/POST | `/register` | Registro |
| GET | `/login` | Formulario de login |
| GET | `/logout` | Cerrar sesion |
| GET | `/admin` | Dashboard (solo `ROLE_ADMIN`) |
| GET/POST | `/admin/products...` | CRUD de productos |
| GET/POST | `/admin/team...` | CRUD del equipo |

## Base de datos

La aplicacion usa **PostgreSQL**. La configuracion por defecto esta en
`src/main/resources/application.properties`:

| Propiedad | Valor por defecto |
|-----------|-------------------|
| URL | `jdbc:postgresql://localhost:5432/tienda` |
| Usuario | `tienda` |
| Contrasena | `tienda` |

Se pueden cambiar con las variables de entorno `DB_URL`, `DB_USER` y `DB_PASSWORD`:

```bash
DB_URL=jdbc:postgresql://otro-host:5432/tienda DB_USER=usuario DB_PASSWORD=clave ./mvnw spring-boot:run
```

### Opcion 1: Docker (recomendada)

El `docker-compose.yml` incluido crea la base de datos `tienda`, el usuario
`tienda` y la contrasena `tienda`:

```bash
docker compose up -d
```

### Opcion 2: PostgreSQL instalado

Crea el usuario y la base de datos:

```sql
CREATE USER tienda WITH PASSWORD 'tienda';
CREATE DATABASE tienda OWNER tienda;
```

Hibernate (`spring.jpa.hibernate.ddl-auto=update`) crea las tablas automaticamente
y `DataSeeder` inserta los productos, el equipo y los usuarios de ejemplo la primera
vez que arranca la aplicacion.

> H2 solo se usa en los tests automatizados (base de datos en memoria), por lo que
> `./mvnw test` no necesita un PostgreSQL en marcha.

## Imagenes

- Las imagenes del tema estan en `src/main/resources/static/img`.
- Las imagenes subidas desde el panel se guardan en `data/img` (configurable con
  `app.upload-dir`).
- Ambas se sirven bajo la misma ruta `/img/**`.

## Tests

```bash
./mvnw test
```

Incluyen la carga del contexto, la pagina de inicio, la pagina de productos, la API,
el flujo del carrito y la proteccion del panel de administracion. Los tests usan H2
en memoria, no PostgreSQL.
