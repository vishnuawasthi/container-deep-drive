# Update package lists and install OpenJDK 17 and PostgreSQL client
FROM ubuntu:latest

# Base image: use the official Ubuntu image as a minimal base
# - Using an official LTS-like distro allows installing OpenJDK and Postgres packages

RUN apt-get update \
    && apt-get install -y locales \
    && rm -rf /var/lib/apt/lists/* \
    && localedef -i en_US -c -f UTF-8 -A /usr/share/locale/locale.alias en_US.UTF-8

# Configure locale to UTF-8 for consistent string handling inside container
ENV LANG en_US.utf8

# Set environment variables for Java (used by the application)
ENV JAVA_HOME /usr/lib/jvm/java-17-openjdk-amd64
ENV PATH $JAVA_HOME/bin:$PATH

# Install OpenJDK 17 and PostgreSQL client packages
# - openjdk-17-jdk: required to run the Spring Boot jar
# - postgresql & postgresql-contrib: install Postgres server/client utilities
RUN apt-get update \
    && apt-get install -y \
       openjdk-17-jdk \
       postgresql \
       postgresql-contrib \
       vim \
       less \
       coreutils \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/*

# Verify Java installation (prints version during image build)
RUN java -version

# Create directories and set ownership for Postgres runtime files
# - /var/run/postgresql is used by the Postgres service for sockets and runtime files
RUN mkdir -p /var/run/postgresql \
    && chown -R postgres:postgres /var/run/postgresql \
    && chown -R postgres:postgres /var/lib/postgresql

# Copy the application JAR into the image
# We expect the Maven build to produce the jar at target/... before building the image
COPY ./target/container-deep-drive-0.0.1-SNAPSHOT.jar /app/Services/

# Set working directory for all subsequent commands
WORKDIR /app/Services

# Create an initialization/startup script inside the image
# - Starts Postgres inside the container
# - Configures the 'postgres' user (password + privileges)
# - Creates the database if missing and grants privileges
# - Starts the Spring Boot application with logging file configured
RUN echo '#!/bin/bash\n\
/etc/init.d/postgresql start\n\
sleep 5\n\
# Set/alter the postgres user's password to "root" (idempotent)\n\
su - postgres -c "psql -c \"ALTER USER postgres WITH PASSWORD '\''root'\'';\""\n\
# Ensure postgres has privilege to create DBs and roles\n\
su - postgres -c "psql -c \"ALTER USER postgres CREATEDB CREATEROLE;\""\n\
# Create the application database only if it does not exist\n\
su - postgres -c "psql -tc \"SELECT 1 FROM pg_database WHERE datname = '\''container_db'\'' LIMIT 1;\" | grep -q 1 || psql -c \"CREATE DATABASE container_db OWNER postgres;\""\n\
# Grant full privileges to the postgres user on the application DB\n\
su - postgres -c "psql -d container_db -c \"GRANT ALL PRIVILEGES ON SCHEMA public TO postgres;\""\n\
su - postgres -c "psql -d container_db -c \"GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO postgres;\""\n\
su - postgres -c "psql -d container_db -c \"GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO postgres;\""\n\
# Ensure future objects created in the schema inherit the privileges\n\
su - postgres -c "psql -d container_db -c \"ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO postgres;\""\n\
su - postgres -c "psql -d container_db -c \"ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO postgres;\""\n\
# Start the Spring Boot application and pass the log file path as a JVM system property\n\
exec java -Dlogging.file.name=/app/Services/logs/container-deep-drive.log -jar container-deep-drive-0.0.1-SNAPSHOT.jar\n\
' > /app/Services/start.sh && chmod +x /app/Services/start.sh

# Declare logs directory as a volume so the host can mount it (bind or named volume)
VOLUME ["/app/Services/logs"]

# Expose application and DB ports (for debugging or host access)
EXPOSE 8090 5432

# Default command: run the initialization/start script that brings up Postgres and the app
CMD ["/app/Services/start.sh"]