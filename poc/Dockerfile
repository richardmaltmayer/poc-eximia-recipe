# ---------- Build da recipe ----------
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace

# Copia recipe e compila
COPY ../recipe-poc /workspace/recipe-poc
RUN mvn -q -f recipe-poc/pom.xml -DskipTests install

# ---------- Runner para aplicar no sample-grails-app ----------
FROM maven:3.9-eclipse-temurin-17

WORKDIR /workspace/sample-grails-app
COPY ../sample-grails-app /workspace/sample-grails-app

# Copia o repositório Maven do estágio anterior
COPY --from=build /root/.m2 /root/.m2

# Define variável da versão do plugin
ARG REWRITE_PLUGIN_VERSION=5.25.0
ENV REWRITE_PLUGIN_VERSION=${REWRITE_PLUGIN_VERSION}

# Executa o OpenRewrite
CMD ["bash", "-lc", "mvn -q org.openrewrite.maven:rewrite-maven-plugin:${REWRITE_PLUGIN_VERSION}:run -Drewrite.activeRecipes=com.eximia.grails.ReplaceAssociationIdAccess && echo '✔ Transformação concluída. Verifique os arquivos em /workspace/sample-app'"]
