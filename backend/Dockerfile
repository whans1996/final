# 왜이코드 BE 이미지 (docs/specs/WP-2-deploy-base.md AC1·AC8, A9).
# 빌드는 GitHub Actions(.github/workflows/images.yml)나 개발 PC에서 하고, 4GB VM은 pull만 한다 (R15).
# 실행: deploy/compose.yml. 비밀값은 이미지에 넣지 않고, compose backend environment에 적은 키만 deploy/.env에서 받는다 (R26).

# ── 1단계: JDK 21로 bootJar ──
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# 의존성 층을 소스와 나눠 캐시한다
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon -q dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon -q bootJar -x test \
    && find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} /app.jar \;

# ── 2단계: JRE 21로 실행 ──
FROM eclipse-temurin:21-jre
# compose healthcheck가 컨테이너 안에서 /actuator/health를 본다 (AC11)
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --home-dir /home/app --create-home app \
    && mkdir -p /data/uploads \
    && chown app:app /data/uploads
# application.yml은 ../.env와 ~/.vibenote/.env를 읽는다. 작업 폴더·HOME을 정해 두 경로가 이미지 안에 없게 한다 (AC8, R26)
WORKDIR /opt/vibenote/app
COPY --from=build /app.jar app.jar
USER app
ENV HOME=/home/app \
    UPLOAD_DIR=/data/uploads \
    SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
# 컨테이너 메모리 한도(compose mem_limit)의 70%를 힙으로 쓴다
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
