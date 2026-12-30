# Ianus

This project uses [Gradle](https://gradle.org/).
To build and run the application, use the *Gradle* tool window by clicking the Gradle icon in the right-hand toolbar,
or run it directly from the terminal:

* Run `./gradlew run` to build and run the application.
* Run `./gradlew build` to only build the application.
* Run `./gradlew check` to run all checks, including tests.
* Run `./gradlew clean` to clean all build outputs.

Note the usage of the Gradle Wrapper (`./gradlew`).
This is the suggested way to use Gradle in production projects.

[Learn more about the Gradle Wrapper](https://docs.gradle.org/current/userguide/gradle_wrapper.html).

[Learn more about Gradle tasks](https://docs.gradle.org/current/userguide/command_line_interface.html#common_tasks).

This project follows the suggested multi-module setup and consists of the `app` and `utils` subprojects.
The shared build logic was extracted to a convention plugin located in `buildSrc`.

This project uses a version catalog (see `gradle/libs.versions.toml`) to declare and version dependencies
and both a build cache and a configuration cache (see `gradle.properties`).

## Local OIDC test stack (Docker)

`compose.yaml` runs Ianus together with a real OIDC client application
(`oidc-client/`, Node.js + [openid-client](https://github.com/panva/openid-client))
that exercises the full authorization code flow: discovery, PKCE, `state`/`nonce`,
RS256 id_token validation via JWKS, and the UserInfo endpoint.

```bash
# 1. build the boot jar on the host (JDK 17; Gradle 8.14 does not support JDK 25+/27)
JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew :ianus-start:bootJar
# 2. build & start the stack
docker compose up -d --build
# 3. open the client app in a browser
open http://localhost:9009
#    (register an account first at http://localhost:8080/entrypoint/register)
# 4. optional: verify the whole flow non-interactively
./oidc-client/e2e-test.sh
```

Services: Ianus on `http://localhost:8080` (issuer, client `dockerclient` /
secret `secret`, redirect URI `http://localhost:9009/callback`), the OIDC client on
`http://localhost:9009`, PostgreSQL on `localhost:5432` (dbaas/dbaas, volume `ianus-db`).

The Docker images are runtime-only: the jar and `node_modules` are built on the host
(the corporate TLS interception breaks dependency downloads inside containers), then
copied into the images. Rebuild after code changes with
`./gradlew :ianus-start:bootJar && docker compose up -d --build ianus`.