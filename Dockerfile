# ==============================================================================
# Estagio 1: Build do WAR com Maven
# ==============================================================================
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline || true

COPY src ./src
RUN mvn -B clean package -DskipTests

# ==============================================================================
# Estagio 2: Imagem final baseada em WildFly 26
# ==============================================================================
FROM quay.io/wildfly/wildfly:26.1.3.Final-jdk17

USER root

ARG POSTGRES_JDBC_VERSION=42.7.3
ADD https://jdbc.postgresql.org/download/postgresql-${POSTGRES_JDBC_VERSION}.jar \
    /opt/jboss/wildfly/drivers/postgresql.jar

COPY wildfly-config/configure-datasource.cli /opt/jboss/configure-datasource.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/opt/jboss/configure-datasource.cli

COPY --from=build /build/target/erp-simplificado.war /opt/jboss/wildfly/standalone/deployments/

RUN mkdir -p /opt/erp/uploads/produtos && \
    chown -R jboss:jboss /opt/jboss/wildfly/standalone/deployments \
    /opt/jboss/wildfly/drivers \
    /opt/jboss/wildfly/standalone/configuration \
    /opt/erp

USER jboss

EXPOSE 8080 9990

CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0", "-c", "standalone-full.xml"]
