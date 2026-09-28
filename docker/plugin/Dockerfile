ARG MODULE
ARG MOD
ARG REPO_ID=c7x-repo

FROM maven:3.9-eclipse-temurin-25-alpine AS dependencies-pull
ARG REPO_ID
WORKDIR /dependencies
COPY docker/plugin/runtime-dependencies.pom pom.xml
RUN --mount=type=secret,id=repo_user,env=C7X_USERNAME \
    --mount=type=secret,id=repo_password,env=C7X_PASSWORD \
    mkdir -p /root/.m2 \
    && echo \
        "<settings>\
          <servers>\
              <server>\
                  <id>${REPO_ID}</id>\
                  <username>${C7X_USERNAME}</username>\
                  <password>${C7X_PASSWORD}</password>\
              </server>\
          </servers>\
       </settings>" > /root/.m2/settings.xml \
    && mvn dependency:resolve --no-transfer-progress
RUN mvn dependency:copy-dependencies -DoutputDirectory=libs -DstripVersion=true --no-transfer-progress

FROM gradle:9-jdk25 AS build
ARG MODULE
ARG MOD
WORKDIR /plugin
COPY gradle/ gradle/
COPY gradlew gradlew
COPY gradlew.bat gradlew.bat
COPY settings.gradle.kts build.gradle.kts gradle.properties deployment.gradle ./
COPY commons/ commons/
COPY mod/ mod/
COPY plugin/ plugin/
COPY event-commons/ event-commons/
COPY event-mod/ event-mod/
COPY event-plugin/ event-plugin/
RUN chmod +x gradlew
# The bundler runs `git rev-parse` to stamp the mod version (mod.properties gets a
# +<hash> suffix), and it does so at task-creation time, so the build fails outright
# without a repository. Copied last so it only invalidates the Gradle layer, and it
# never reaches the runtime stage.
COPY .git/ .git/
RUN --mount=type=secret,id=repo_user,env=C7X_USERNAME \
    --mount=type=secret,id=repo_password,env=C7X_PASSWORD \
    ./gradlew :${MODULE}:build :${MOD}:bundle --no-daemon --parallel

FROM eclipse-temurin:25-jre-alpine AS runtime

ARG MODULE
ARG MOD

RUN apk add --no-cache libgcc

WORKDIR /server
COPY docker/plugin/entrypoint.sh entrypoint.sh
COPY docker/plugin/jvm.options jvm.options
COPY ${MODULE}/server-config/ ./
COPY --from=dependencies-pull /dependencies/libs/diamondpaper-*.jar paper.jar
COPY --from=dependencies-pull /dependencies/libs/bukkit-api-*.jar ./plugins/CoreAPI.jar
COPY --from=build /plugin/${MODULE}/build/libs/ /plugin/dist/
# build/libs also holds *-thin.jar (intermediate consumed by event-plugin) and
# *-sources.jar, neither of which is deployable. Copying build/libs/*.jar directly
# would match all of them, so select the single real jar and fail loudly otherwise.
RUN set -eux; \
    rm -f /plugin/dist/*-thin.jar /plugin/dist/*-sources.jar; \
    count=$(find /plugin/dist -maxdepth 1 -name '*.jar' | wc -l); \
    if [ "$count" -ne 1 ]; then \
        echo "expected exactly 1 plugin jar in /plugin/dist, found $count" >&2; \
        find /plugin/dist -maxdepth 1 -name '*.jar' >&2; \
        exit 1; \
    fi; \
    mv /plugin/dist/*.jar /server/plugins/app-plugin.jar; \
    rmdir /plugin/dist /plugin
COPY --from=build /plugin/${MOD}/build/libs/${MOD}-bundle-*.jar ./mods/Simulator-mod.jar

RUN chmod +x entrypoint.sh

ENTRYPOINT ["./entrypoint.sh"]
