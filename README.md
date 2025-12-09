# container-deep-drive — Dockerfile and Compose Explanation

This README explains each step of the `Dockerfile` used to build the application image, the `docker-compose.yml` used to run the app + PostgreSQL locally, and how logging is configured to persist logs to the host.

---

## Dockerfile — step-by-step explanation

Below is a line-by-line explanation of the `Dockerfile` in this project. The Dockerfile is responsible for building a container image that contains both PostgreSQL (server) and the Spring Boot application JAR. Running the image will start PostgreSQL and then the Spring Boot app.

1. `FROM ubuntu:latest`
   - Base image: uses Ubuntu as a minimal base. We install system packages on top of it.

2. Locale installation:
   ```dockerfile
   RUN apt-get update \
       && apt-get install -y locales \
       && rm -rf /var/lib/apt/lists/* \
       && localedef -i en_US -c -f UTF-8 -A /usr/share/locale/locale.alias en_US.UTF-8
   ```
   - Installs locale utilities and sets up `en_US.UTF-8` to ensure consistent encoding for Java and system utilities.

3. `ENV LANG en_US.utf8`
   - Ensures the container uses UTF-8 encoding.

4. Java environment variables:
   ```dockerfile
   ENV JAVA_HOME /usr/lib/jvm/java-17-openjdk-amd64
   ENV PATH $JAVA_HOME/bin:$PATH
   ```
   - Points `JAVA_HOME` to the JDK install path and exposes `java` on `PATH`.

5. Install OpenJDK 17 and PostgreSQL server/client utilities:
   ```dockerfile
   RUN apt-get update \
       && apt-get install -y openjdk-17-jdk postgresql postgresql-contrib \
       && apt-get clean \
       && rm -rf /var/lib/apt/lists/*
   ```
   - Installs `openjdk-17-jdk` for running the Spring Boot JAR.
   - Installs `postgresql` and `postgresql-contrib` so the container can run a local Postgres server.

6. `RUN java -version`
   - Verification step during the build to show the Java version in build logs.

7. Prepare Postgres runtime directories and set ownership:
   ```dockerfile
   RUN mkdir -p /var/run/postgresql \
       && chown -R postgres:postgres /var/run/postgresql \
       && chown -R postgres:postgres /var/lib/postgresql
   ```
   - Ensures the Postgres server has correct directories and permissions at runtime.

8. Copy application JAR:
   ```dockerfile
   COPY ./target/container-deep-drive-0.0.1-SNAPSHOT.jar /app/Services/
   ```
   - Copies the Spring Boot fat JAR produced by `mvn package` into the image.

9. Set working directory:
   ```dockerfile
   WORKDIR /app/Services
   ```
   - Ensures subsequent commands run from `/app/Services`.

10. Create initialization/start script (start.sh):
    - The script does the following in order:
      - Starts PostgreSQL inside the container using init.d scripts
      - Waits briefly for the server to become available
      - Alters the `postgres` user's password to `root` (idempotent)
      - Grants `CREATEDB` and `CREATEROLE` to `postgres`
      - Checks whether the `container_db` database exists; if not, creates it and makes `postgres` the owner
      - Grants privileges on schema, tables and sequences; sets default privileges for future objects
      - Starts the Spring Boot application and passes `-Dlogging.file.name=/app/Services/logs/container-deep-drive.log` to the JVM so the logging configuration picks the correct file path

    - Note: the script is created as a single `RUN echo '...' > /app/Services/start.sh` line during the image build and is marked executable.

11. `VOLUME ["/app/Services/logs"]`
    - Declares the logs directory as a mount point. This helps signal where logs should live inside the image. When running the image you should bind/mount a host directory (for example `./logs`) to this path so logs persist outside the container.

12. `EXPOSE 8090 5432`
    - Declares ports that the container listens on:
      - `8090` is the Spring Boot HTTP port (as configured in `application.yml`)
      - `5432` is the PostgreSQL default port
    - `EXPOSE` is documentation and does not publish ports by itself — use `-p` or `docker-compose` to map ports to the host.

13. `CMD ["/app/Services/start.sh"]`
    - Default command executed when the container starts: runs the initialization script which starts Postgres then the Spring Boot application.

---

## docker-compose.yml — annotated overview

`docker-compose.yml` is used for local development to run Postgres and the application together with properly wired environment variables and volumes.

Key points in `docker-compose.yml`:

- `postgres` service:
  - Uses `postgres:16` official image.
  - Environment variables `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` are used by the image to initialize the DB if data directory is empty.
  - A named volume (`postgres_data`) is mounted at `/var/lib/postgresql/data` to persist database data.
  - `./init-db.sql` is mounted into `/docker-entrypoint-initdb.d/` so Postgres will run it at first startup (only when the data dir is empty).
  - Healthcheck uses `pg_isready` to detect readiness before the app attempts connections.

- `app` service:
  - `build: .` builds the image using the `Dockerfile` in the repo root.
  - Environment values prefixed `SPRING_DATASOURCE_*` are read by Spring Boot as datasource properties.
  - `LOGGING_FILE_NAME` env var is provided so the app/container has a consistent log file path available as `logging.file.name`.
  - `volumes: - ./logs:/app/Services/logs` maps the host `./logs` directory into the container path where the app writes logs, ensuring logs persist on the host and are easy to inspect during development.
  - `depends_on` with `condition: service_healthy` ensures docker-compose waits for Postgres readiness as indicated by the healthcheck.

---

## Docker ports

By design, Docker containers are isolated and their internal ports are not reachable from the host unless you publish (map) them. Use `-p`/`--publish` with `docker run` or the `ports` section in `docker-compose.yml` to map a container port to a host port so external traffic can reach the containerized application. A single container can have multiple published ports when it needs to expose several services.

Docker Compose simplifies port mapping for multi-container apps by keeping mappings in `docker-compose.yml`. Compose reads the `ports` entries and creates containers with the requested host-to-container mappings, avoiding ad-hoc `-p` usage and making service wiring repeatable.

EXPOSE vs PUBLISH (short)
- `EXPOSE`: a Dockerfile instruction that documents which ports the image *intends* to use. It does not make a port available on the host.
- `PUBLISH` (`-p` or `ports` in Compose): the actual host-to-container mapping that allows external access.

Examples

Basic `docker run` syntax (map host port to container port):

```powershell
docker run -p <host_port>:<container_port> <image_name>
```

Example — map container port 80 to host port 8080:

```powershell
docker run -p 8080:80 <your_web_server_image>
```

Multiple published ports:

```powershell
docker run -p 8080:80 -p 4433:443 <your_app_image>
```

Docker Compose `ports` example:

```yaml
services:
   web:
      image: <your_web_server_image>
      ports:
         - "8080:80"
   db:
      image: <your_database_image>
```

EXPOSE in a Dockerfile (documentation only):

```dockerfile
# ... other Dockerfile instructions
EXPOSE 80
```

Key considerations (short):
- Port conflicts: ensure a chosen host port is not already in use on the host.
- Firewall: open/allow the published ports on remote servers as needed.
- Security: publishing ports makes services reachable from outside; use reverse proxies, network restrictions, or authentication to protect services in production.

---

## Logging configuration summary

## Web servers

Docker simplifies web server deployment by packaging servers in containers for consistent runtime, isolation, and easy scaling. Below are five popular web servers used in Docker environments, what technology they commonly host, and why they are useful.

- Nginx
 - **Nginx**
   - What it is: A lightweight, high-performance HTTP server, reverse proxy, and load balancer.
   - Technologies hosted: static sites, PHP (via PHP-FPM), Python apps (proxy to Gunicorn/uWSGI), Java apps (reverse-proxy to app servers), microservices.
   - Common uses: reverse proxy, TLS termination, load balancing, serving static assets, and caching. Chosen for high concurrency and low resource usage.

- Apache HTTP Server
 - **Apache HTTP Server**
   - What it is: A mature, modular web server with wide ecosystem support.
   - Technologies hosted: PHP applications (WordPress, Drupal), CGI apps, static sites, reverse proxying to backend app servers (Tomcat, Node, etc.).
   - Common uses: traditional LAMP stack deployments, fine-grained module-based customization, and legacy applications that rely on `.htaccess` behavior.

- Caddy
 - **Caddy**
   - What it is: A modern web server focused on simplicity and automatic HTTPS.
   - Technologies hosted: static sites, microservices (acting as reverse proxy), small web apps across languages (Go, Python, Node, etc.).
   - Common uses: easy HTTPS setup (auto TLS), simple configuration for microservices and dev environments, and reverse-proxying with HTTP/2 support.

- Lighttpd
 - **Lighttpd**
   - What it is: A small, fast web server optimized for low memory and CPU usage.
   - Technologies hosted: static sites, small PHP or lightweight dynamic apps, embedded or resource-constrained deployments.
   - Common uses: high-performance static content serving when resources are limited, and simple reverse-proxy tasks.

- Apache Tomcat
 - **Apache Tomcat**
   - What it is: A servlet container for Java web applications (Servlets, JSP, and Jakarta EE components).
   - Technologies hosted: Java web apps packaged as WARs (Servlet-based frameworks), sometimes used behind Nginx/Apache for TLS and static content.
   - Common uses: running Java web applications (Spring, Jakarta EE), serving servlet-based apps with integration hooks for authentication and clustering.

Why these matter in Docker
- Flexibility: different servers suit different workloads — Nginx for high-concurrency reverse proxying, Tomcat for Java servlets, Apache for PHP-rich stacks.
- Isolation & scaling: containers let you run each server in its own environment and scale them independently with orchestration tools.
- Maintainability: standardized images and configuration files make deployments reproducible across environments.

Pick the server that fits your app's footprint: static assets and reverse-proxying favor Nginx/Caddy, PHP apps often use Apache or Nginx+PHP-FPM, and Java servlet apps commonly run on Tomcat (or embedded servers in Spring Boot).

- `log4j2.xml` uses the JVM system property `logging.file.name` (or falls back to `logs/application.log`) to determine the target file for the rolling appender.
- The Dockerfile startup script passes `-Dlogging.file.name=/app/Services/logs/container-deep-drive.log` to the JVM so logs are written under `/app/Services/logs` inside the container.
- `docker-compose.yml` mounts your host `./logs` directory into the container path, so logs end up in the project's `logs/` folder on the host.
- Rolling policy: time-based (daily) and size-based (10 MB) with compression and up to 30 archived files.

---

## How to run

1. Build the JAR locally:

```powershell
mvn clean package -DskipTests
```

2. Run with Docker Compose (recommended for local dev):

```powershell
# from project root
docker-compose up --build
```

3. Run with `docker run` (manual approach):

The container writes logs to `/app/Services/logs` internally. To persist logs on your host machine, you must provide a proper volume mount using `-v`. On Windows, use an absolute path or the current directory.

Common volume mount options for Windows:

```powershell
# Option 1: Absolute path (create C:\logs directory first)
docker run -d -p 8090:8090 -v C:\logs:/app/Services/logs docker-deep-drive:latest

# Option 2: Relative path using current directory (from any path)
docker run -d -p 8090:8090 -v ${PWD}\logs:/app/Services/logs docker-deep-drive:latest

# Option 3: Project directory (recommended)
docker run -d -p 8090:8090 -v d:\PracticeLab\container-deep-drive\logs:/app/Services/logs docker-deep-drive:latest
```

**Important notes:**
- On Windows, use backslashes (`\`) or escape them (`\\`) in paths.
- The host directory must exist before running the container, or use `docker-compose` (which creates it automatically).
- Without the `-v` flag or with an invalid path, logs will be written inside the container and lost when it stops.

Verify logs are being written:

```powershell
# Check if the container is running
docker ps

# View container startup logs
docker logs <container_id>

# List files in the host logs directory (example for Option 1)
ls C:\logs

# View the active log file
type C:\logs\container-deep-drive.log
# or use 'less' inside the container
docker exec <container_id> less /app/Services/logs/container-deep-drive.log
```

4. Or build and run the image directly (manually mount the logs folder):

```powershell
docker build -t container-deep-drive:local .
docker run -p 8090:8090 -v ${PWD}\logs:/app/Services/logs -e LOGGING_FILE_NAME=/app/Services/logs/container-deep-drive.log container-deep-drive:local
```

- Check logs on the host at: `./logs/container-deep-drive.log` (or the active rolling files in that directory).

---

## Swagger / OpenAPI — URLs and how it works

Where to find the API docs
- Swagger UI (interactive HTML):
   - http://localhost:8090/swagger-ui/index.html
   - This shows an interactive API explorer generated by SpringDoc from your controller definitions.
- OpenAPI JSON (machine-readable):
   - http://localhost:8090/v3/api-docs
   - Returns the OpenAPI specification in JSON format.
- Grouped OpenAPI (if grouping is used):
   - Example: http://localhost:8090/v3/api-docs/api (depends on the group name; this project registers group `api`)

How it works (high level)
- We use SpringDoc (`springdoc-openapi-starter-webmvc-ui`) which scans your Spring MVC controllers and builds an OpenAPI model from the
   controller method signatures, request/response types and any OpenAPI annotations you add (e.g., `@Operation`, `@Parameter`).
- The `OpenApiConfig` class in `src/main/java/com/app/config/OpenApiConfig.java` customizes the global API metadata (title, version,
   contact, license) and registers a `GroupedOpenApi` that restricts scanning to `com.app.controllers` so only your application API
   controllers appear in the generated docs.
- At runtime SpringDoc exposes endpoints under `/v3/api-docs` and serves the Swagger UI under `/swagger-ui/index.html`.

Configuration and customization
- Default properties you can use in `application.yml` or as environment variables:
   - `springdoc.swagger-ui.path` — change the UI path (default `/swagger-ui/index.html`).
   - `springdoc.api-docs.path` — change the OpenAPI JSON path (default `/v3/api-docs`).
   - `springdoc.packagesToScan` or `GroupedOpenApi` — control which packages/controllers are included.
- In this project, `OpenApiConfig` already configures the group and metadata; you can add method-level `@Operation` annotations to
   add descriptions, response examples, and parameter docs.

Accessing Swagger when running in Docker
- The compose setup maps port `8090` to the host. While `docker-compose` is running, open:
   - http://localhost:8090/swagger-ui/index.html
- If you run the image directly, ensure the container's port 8090 is published (e.g., `-p 8090:8090`).

Security and production considerations
- By default the OpenAPI endpoints are public. For production:
   - Restrict access (reverse proxy auth, Basic auth, or Spring Security on the endpoints).
   - Disable or restrict the Swagger UI in production profiles by using `spring.profiles.active` or conditional configuration.
   - Consider exposing only the machine-readable spec to trusted networks, or push the spec into an API management system.

Troubleshooting
- If the UI shows no operations:
   - Ensure controllers are in `com.app.controllers` (or update `OpenApiConfig`'s package to scan the right package).
   - Check the application log for SpringDoc startup messages and any exceptions that prevented scanning.
- If the UI is unreachable in Docker:
   - Confirm the container is running and port `8090` is mapped to the host (`docker ps` and `docker-compose ps`).
   - If behind a proxy (nginx), ensure the proxy forwards requests to `/swagger-ui/` and rewrites paths if needed.

---

## Notes & troubleshooting

- On first run the Postgres official image initializes the DB using `POSTGRES_*` variables only if the data directory is empty. If you change credentials in `docker-compose.yml` after the DB has been created, remove the `postgres_data` volume to force reinitialization.

- The Dockerfile includes a Postgres server to allow running the app as a single self-contained image. For development, `docker-compose` providing Postgres as a separate container is typically more maintainable.

- If you encounter permission issues writing to `./logs` on Windows, ensure the host folder exists and the Docker Desktop VM has access to the path. We created the `logs` folder during setup.

If you'd like, I can also:
- Add a small entrypoint script file to the repository instead of echoing it during build (easier to read and maintain).
- Add cleanup rules in `log4j2.xml` to delete archives older than N days.

## Using editors and pagers inside the running container

You can install `vi`, `less`, and ensure `head`/`tail` are available in the image (the `Dockerfile` in this repo installs them). While the app is running via `docker-compose`, you can exec into the `app` service to edit or view files and follow logs.

Examples (PowerShell):

```powershell
# open an interactive shell in the running app container
docker-compose exec app bash

# edit a file with vi inside the container
docker-compose exec app vi /app/Services/start.sh

# view the log file with less (paged view)
docker-compose exec app less /app/Services/logs/container-deep-drive.log

# follow the log (tail -f) and show last 200 lines
docker-compose exec app tail -n 200 -f /app/Services/logs/container-deep-drive.log

# show the first 50 lines of the log
docker-compose exec app head -n 50 /app/Services/logs/container-deep-drive.log
```

Notes:
- `docker-compose exec` runs a command inside a running service container (the service must be up).
- If you prefer an interactive TTY, add `-T` or use `docker-compose exec -T app bash` from non-Windows shells; in PowerShell the examples above give an interactive prompt.
- If `vi` is not present for some reason, `less` can be used to view files and `cat` to quickly print them.

## About the `VOLUME ["/app/Services/logs"]` instruction

Purpose
- The `VOLUME ["/app/Services/logs"]` line in the `Dockerfile` declares a mount point inside the image where log files should live.
- It documents and signals the intended location for persisted data (logs) and tells Docker that this path is expected to be a volume.

How it works (behavior)
- The `VOLUME` instruction in a `Dockerfile` is metadata for the image. It does not automatically create a directory on your host — it marks `/app/Services/logs` inside the container as a mount point.
- When you run a container from that image:
   - If you do nothing, Docker will create an anonymous volume for that path (data persists, but is not easily accessible from the host).
   - If you bind-mount a host directory (recommended for dev), files written to `/app/Services/logs` are stored on the host directory you mapped.
   - If you mount a named volume, Docker stores the data in the Docker-managed volume location on the host.

Recommended usage
- For development, bind-mount the project `./logs` directory so you can easily inspect logs on the host:

   ```powershell
   docker run -p 8090:8090 -v ${PWD}/logs:/app/Services/logs container-deep-drive:local
   ```

   Or with compose (already configured):

   ```powershell
   docker-compose up --build
   ```

- For production, use a named volume or central logging/aggregation solution instead of a host bind-mount.

Important details and caveats
- Declaring `VOLUME` in the Dockerfile does not create the directory on your host — create the host `logs/` folder (we created it in the project root) or mount it at runtime.
- If you change credentials or initialization SQL and the Postgres data volume already exists, the container's init scripts will not re-run. Remove or re-create the named volume to force reinitialization.
- On Windows, bind-mounts can have permission/ownership differences. If you see permission issues, ensure Docker Desktop has file sharing for the path and consider adjusting file ACLs or running the container process as a different user.

How this repository uses it
- The `Dockerfile` declares the `VOLUME` and the `start.sh` passes `-Dlogging.file.name=/app/Services/logs/container-deep-drive.log` to the JVM so Log4j writes logs to the mount point.
- `docker-compose.yml` maps the host `./logs` directory to `/app/Services/logs`, so logs are accessible at `d:\\PracticeLab\\container-deep-drive\\logs` on your host.

# Option 1: Use absolute path with drive letter (recommended for Windows)
docker run -d -p 8090:8090 -v C:\logs:/app/Services/logs docker-deep-drive:latest

# Option 2: Use current directory (relative path)
docker run -d -p 8090:8090 -v ${PWD}\logs:/app/Services/logs docker-deep-drive:latest

# Option 3: Use your project directory explicitly
docker run -d -p 8090:8090 -v d:\PracticeLab\container-deep-drive\logs:/app/Services/logs docker-deep-drive:latest

Troubleshooting permissions
- If the container cannot write to the mounted host directory, check:
   - The host directory exists and Docker has permission to access it.
   - On Linux, check ownership and ACLs; you may need to chown/chmod the directory for the container user.
   - On Windows, ensure Docker Desktop file sharing is enabled for the drive/path.

When to avoid `VOLUME` in the Dockerfile
- If you always provide an explicit bind mount or named volume via `docker run` or `docker-compose`, the `VOLUME` instruction is optional — it's primarily a helpful hint and fallback.

---

## Data Persistence in Docker Containers

Docker provides three primary mechanisms to persist and share data: **volumes**, **bind mounts**, and **tmpfs mounts**. Each serves different use cases and offers distinct benefits and trade-offs.

### Overview of Storage Types

| Storage Type | Location | Persistence | Best For |
|---|---|---|---|
| **Volumes** | Docker-managed (`/var/lib/docker/volumes/` on Linux) | Persistent across container lifecycle | Databases, production data, backups |
| **Bind Mounts** | Any host location | Persistent if host files exist | Development, config files, source code |
| **tmpfs** | Host system memory | Lost when container stops | Temporary data, caches, sensitive data |

### Docker Volumes

**Volumes** are the preferred mechanism for persistent data in Docker. Docker manages them independently of the host filesystem, ensuring data portability and consistency.

Key features:
- **Persistence**: Data outlives container stops/removals/replacements
- **Portability**: Easy to backup, migrate, or share between containers
- **Management**: Control via Docker CLI or API
- **Cross-platform**: Consistent behavior on Linux and Windows
- **Performance**: Better performance on Docker Desktop than bind mounts on Mac/Windows

Creating and managing volumes:

```powershell
# Create a new volume named "db-data"
docker volume create db-data

# Attach volume to a container
docker run -d --name my-db -v db-data:/var/lib/mysql mysql:8.0

# List all volumes
docker volume ls

# Inspect volume details (mount point, driver, etc.)
docker volume inspect db-data

# Remove a volume (WARNING: data is destroyed)
docker volume rm db-data
```

Real-world use cases:
- **Databases**: Store database files persistently (MySQL, PostgreSQL data directories)
- **Web Server Content**: Store uploads, website files, or user-generated content
- **Application Logs**: Persist application logs for analysis and debugging
- **Backups**: Easy to backup volume data by mounting to a backup container

Example with docker-compose:

```yaml
version: '3.8'
services:
  postgres:
    image: postgres:16
    volumes:
      - postgres_data:/var/lib/postgresql/data
    environment:
      POSTGRES_PASSWORD: root

volumes:
  postgres_data:
    driver: local
```

### Bind Mounts

**Bind mounts** directly link a host file or directory to a container path. Unlike volumes, they are not managed by Docker and can point to any location on the host system.

Key features:
- **Direct Access**: Changes on host are immediately visible in container and vice versa
- **Flexibility**: Mount any host location, including system files or project directories
- **Development Friendly**: Edit code on host and see changes in running container instantly
- **Less Isolation**: Changes in container directly impact host files

Common bind mount examples:

```powershell
# Mount current directory to /app inside container
docker run -d --name my-app -v ${PWD}:/app my-image

# Mount a single configuration file
docker run -d --name my-app -v C:\config\app.conf:/etc/app.conf my-image

# Using --mount flag (more explicit)
docker run -d --name my-app `
  --mount type=bind,source="${PWD}",target=/app `
  my-image
```

Real-world use cases:
- **Development**: Mount source code for live development and testing
- **Configuration Files**: Share host config files into container for customization
- **Log Access**: Mount host logs directory for easy inspection
- **Shared Resources**: Mount host data directories for analysis or processing

Example with docker-compose:

```yaml
version: '3.8'
services:
  app:
    build: .
    volumes:
      - ./src:/app/src                 # Mount source code
      - ./config:/etc/app/config       # Mount config directory
      - ./logs:/app/logs               # Mount logs directory
    ports:
      - "8090:8090"
```

### tmpfs Mounts (Linux) and Named Pipes (Windows)

**tmpfs mounts** (Linux) and **named pipes** (Windows) store data in host system memory, providing ultra-fast access but no persistence.

Key features:
- **Performance**: Extremely fast read/write from memory
- **No Persistence**: Data is lost when container stops or host reboots
- **Security**: Sensitive data never touches disk
- **Temporary**: Ideal for caches, temporary files, and session data

Using tmpfs mounts:

```powershell
# Create a tmpfs mount for temporary data (Linux)
docker run -d --name my-app --tmpfs /tmp my-image

# With size limit (max 100MB in memory)
docker run -d --name my-app --tmpfs /tmp:size=100m my-image

# Using --mount flag for clarity
docker run -d --name my-app `
  --mount type=tmpfs,destination=/cache,tmpfs-size=50m `
  my-image
```

Example with docker-compose:

```yaml
version: '3.8'
services:
  app:
    image: my-app:latest
    tmpfs:
      - /tmp
      - /cache:size=100m
```

Common use cases:
- **Application Caches**: Store frequently accessed data in memory for speed
- **Session Storage**: Hold user session data temporarily during container runtime
- **Sensitive Data**: Process sensitive information without writing to disk
- **Temporary Files**: Store temporary build artifacts or processing files

### When to Use Each Approach

**Use Volumes when:**
- You need persistent data that survives container restarts
- Running databases or stateful applications
- Multiple containers need to share data
- You need easy backup/migration of data
- Production deployments where data integrity is critical

**Use Bind Mounts when:**
- Developing locally and need live code/config updates
- Sharing configuration files from host to container
- Working with host-native tools and source code
- Debugging application behavior with host file access
- Development and testing workflows

**Use tmpfs when:**
- You need extremely fast temporary storage
- Storing non-critical data like caches or session info
- Sensitive data that should never touch disk
- Memory-constrained scenarios where speed outweighs persistence
- High-performance in-memory databases or analytics tools

### Best Practices

- **Production**: Always use volumes for stateful data, never rely on container filesystem
- **Development**: Use bind mounts for source code and config; tmpfs for caches
- **Backups**: Regularly backup volume data using `docker run` with a backup container
- **Performance**: On Docker Desktop (Mac/Windows), prefer volumes over bind mounts for I/O-heavy operations
- **Security**: Use volumes for sensitive data (databases, keys) rather than bind mounts to the host
- **Documentation**: Always document which storage mechanism is used for each service in your `docker-compose.yml`

---

## docker run — Comprehensive Options Reference

The `docker run` command creates and starts a new container from an image. Below is a complete reference of the most important options, grouped by function, with examples and practical combinations.

### Core Control / Lifecycle

- **`-d`, `--detach`** — run container in background (daemon mode)
  - `docker run -d nginx`

- **`--rm`** — remove container automatically after it exits
  - `docker run --rm alpine echo hi`

- **`--name <name>`** — assign a container name
  - `docker run --name mynginx -d nginx`

- **`-it` or `-i -t`** — interactive and pseudo-TTY for interactive shells
  - `docker run -it ubuntu bash`

### Ports and Networking

- **`-p <host_port>:<container_port>`** — map container port to host port
  - `docker run -p 8080:80 nginx`

- **`-P`, `--publish-all`** — map all exposed ports to random host ports
  - `docker run -P nginx`

- **`--network <network>`** — connect to a Docker network
  - `docker run --network my-net --name app myapp`

- **`--net=host`** — use host network namespace (no port mapping overhead)
  - `docker run --net=host mytool`

- **`--add-host <name>:<ip>`** — add entry to container /etc/hosts
  - `docker run --add-host db.local:192.168.1.5 myapp`

### Volumes and Mounts

- **`-v <src>:<dst>[:ro]`** — bind mount or named volume (shorthand)
  - `docker run -v my-vol:/var/lib/postgresql/data postgres`
  - `docker run -v /home/me/site:/usr/share/nginx/html nginx`
  - `docker run -v /data:/data:ro myapp` (read-only)

- **`--mount type=bind,source=<src>,target=<dst>[,readonly]`** — explicit bind mount (recommended)
  - `docker run --mount type=bind,source=/home/me/site,target=/usr/share/nginx/html,readonly nginx`

- **`--mount type=volume,source=<vol>,target=<dst>`** — named volume
  - `docker run --mount type=volume,source=pgdata,target=/var/lib/postgresql/data postgres`

- **`--tmpfs <containerpath>[:size=...]`** — tmpfs mount (in-memory, no persistence)
  - `docker run --tmpfs /tmp:size=50m myapp`

### Environment and Configuration

- **`-e KEY=VALUE`** — set environment variable
  - `docker run -e POSTGRES_PASSWORD=secret postgres`

- **`--env-file <file>`** — load environment variables from a file
  - `docker run --env-file ./prod.env myapp`

- **`-l, --label KEY=VALUE`** — attach metadata label
  - `docker run --label env=production myapp`

### Resource Limits (CPU / Memory)

- **`--memory, -m <value>`** — memory limit (e.g., `512m`, `2g`)
  - `docker run --memory=512m myapp`

- **`--cpus <value>`** — limit CPU cores (e.g., `1.5`)
  - `docker run --cpus=1.5 myapp`

- **`--cpuset-cpus <list>`** — pin to specific CPU cores
  - `docker run --cpuset-cpus=0,1 myapp`

### Restart Policies

- **`--restart <policy>`** — restart policy: `no`, `always`, `unless-stopped`, `on-failure[:max]`
  - `docker run --restart unless-stopped postgres`
  - `docker run --restart on-failure:3 myapp` (restart max 3 times on failure)

### Security and Privileges

- **`-u, --user <uid|user[:group]>`** — run as specific user
  - `docker run -u 1000:1000 myapp`

- **`--privileged`** — give extended privileges (use with caution)
  - `docker run --privileged my-privileged-app`

- **`--cap-add <capability>`** — add specific Linux capability
  - `docker run --cap-add=NET_ADMIN mytool`

- **`--cap-drop <capability>`** — drop a capability
  - `docker run --cap-drop=MKNOD myapp`

- **`--read-only`** — mount root filesystem as read-only (use volumes for writes)
  - `docker run --read-only -v mydata:/var/lib/myapp myapp`

### Logging

- **`--log-driver <driver>`** — logging driver (json-file, syslog, journald, awslogs, gelf)
  - `docker run --log-driver=syslog myapp`

- **`--log-opt key=value`** — logging options
  - `docker run --log-opt max-size=10m --log-opt max-file=3 myapp`

### Health Checks

- **`--health-cmd '<cmd>'`** — command to run for healthcheck
  - `--health-cmd='curl -f http://localhost:80/ || exit 1'`

- **`--health-interval <duration>`** — interval between healthchecks
  - `--health-interval=30s`

- **`--health-retries <n>`** — retries before marking unhealthy
  - `--health-retries=3`

- **`--health-timeout <duration>`** — timeout for healthcheck
  - `--health-timeout=5s`

- Full example:
  ```bash
  docker run -d --name web \
    --health-cmd='curl -f http://localhost:80/health || exit 1' \
    --health-interval=30s --health-retries=3 --health-timeout=5s \
    nginx
  ```

### Working Directory and User

- **`-w, --workdir <path>`** — set working directory
  - `docker run -w /app myapp`

- **`--entrypoint <cmd>`** — override image entrypoint
  - `docker run --entrypoint /bin/sh myapp`

### Advanced / Miscellaneous

- **`--hostname <name>`** — set container hostname
  - `docker run --hostname myhost myapp`

- **`--ulimit <name>=<soft>:<hard>`** — set ulimit values
  - `docker run --ulimit nofile=1024:4096 myapp`

- **`--pid host`** — share host PID namespace
- **`--ipc host`** — share IPC namespace
- **`--device <host>:<container>`** — map a host device
  - `docker run --device /dev/ttyUSB0:/dev/ttyUSB0 myapp`

### Practical Example Combinations

**A) Simple web server with port mapping and bind mount (read-only)**
```bash
docker run -d --name web \
  -p 8080:80 \
  --mount type=bind,source=/home/me/site,target=/usr/share/nginx/html,readonly \
  nginx:latest
```

**B) Database (PostgreSQL) with named volume, environment variables, and restart**
```bash
docker run -d --name pg \
  -e POSTGRES_PASSWORD=secret \
  -v pgdata:/var/lib/postgresql/data \
  --restart unless-stopped \
  postgres:16
```

**C) Development container with bind mount, working directory, and user mapping**
```bash
docker run -it --rm --name dev \
  -v ${PWD}:/workspace \
  -w /workspace \
  -u $(id -u):$(id -g) \
  python:3.11 bash
```

**D) Container with limited resources and custom logging**
```bash
docker run -d --name worker \
  --memory=512m --cpus=1.0 \
  --log-driver=json-file --log-opt max-size=10m --log-opt max-file=3 \
  myworker:latest
```

**E) One-shot ephemeral job (build/test)**
```bash
docker run --rm \
  -v ${PWD}:/src \
  -w /src \
  maven:3.8-jdk-17 \
  mvn -q test
```

**F) Read-only container with temporary writable directory**
```bash
docker run -d --read-only \
  --tmpfs /tmp:rw,size=100m \
  -v mydata:/var/lib/myapp \
  myapp:secure
```

**G) Container with custom DNS and hostname**
```bash
docker run -d --hostname myapp.local \
  --add-host db.local:192.168.1.5 \
  --dns 8.8.8.8 \
  myapp
```

### Common Flag Combinations (Patterns)

- **Development**: `docker run -it -v ${PWD}:/app -w /app -u $(id -u):$(id -g) IMAGE bash`
- **Service/Daemon**: `docker run -d --name NAME -p HOST:CONTAINER -v vol:/data -e KEY=VALUE --restart unless-stopped IMAGE`
- **One-shot job**: `docker run --rm -v host:/data IMAGE cmd`
- **Debug**: `docker run -it --privileged --cap-add=SYS_ADMIN IMAGE bash` (caution: broad access)

### Tips, Pitfalls, and Best Practices

- **Use `--mount` over `-v`** for clarity and control; `-v` can be ambiguous (is `myvol` a named volume or a host path?).
- **Use `--rm`** for containers you don't need to retain; else stopped containers accumulate.
- **Named volumes** are preferred for databases on Docker Desktop (Mac/Windows) because bind mounts have I/O overhead.
- **Avoid `--privileged`** in production; use `--cap-add` and `--cap-drop` for granular permission control.
- **Use `--restart`** for services that should auto-recover; combine with orchestration tools (Kubernetes, Swarm) for robustness.
- **For GPU support**, use `--gpus 'device=0'` (requires NVIDIA Docker runtime).
- **Logging**: Always set `--log-opt max-size` and `--log-file` to prevent disk space issues.

---

_If you want, I can also add a small `start.sh` file into the repository (instead of echoing the script in the Dockerfile) — that makes the init script easier to review and maintain._
