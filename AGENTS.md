# AGENTS.md — alien-simulator

Minecraft Cristalix server simulator (alien/farming theme). Multi-module Gradle project with a custom framework from `dev.matswuuu.simulator`.

## Agent Behavior

- Always communicate in English.
- Never respond in Chinese or any other language unless the user explicitly requests it.
- Write all code comments, commit messages, documentation, plans, explanations, TODOs, and generated files in English.
- Preserve the existing language of the repository. Do not translate identifiers, comments, or documentation unless explicitly requested.
- If you detect that you have started responding in another language, immediately switch back to English.

## Modules

| Module | Java | Build tool | Entrypoint | Output |
|--------|------|------------|------------|--------|
| `commons` | 8 | plain library | — | jar |
| `mod` | 8 | Cristalix Bundler | `AlienSimulatorMod` | `mod-bundle-<version>.jar` → `Simulator-mod.jar` |
| `plugin` | 25 | ShadowJar | `AlienSimulatorPlugin` | `plugin-<version>.jar` → `Simulator-plugin.jar` |

## Build

```sh
./gradlew :<module>:build          # single module
./gradlew build                    # all modules
```

Plugin and mod depend on `:commons:jar` — building them automatically builds commons first.

## Test

No tests exist. Zero test dependencies. All `src/test/java` directories are empty.

## Credentials (env or gradle.properties)

Key env variables: `REPO_USERNAME`, `REPO_PASSWORD` (private Maven repo at `repo.c7x.dev`), plus `SSH_HOST`, `SSH_USER`, `SSH_PASSPHRASE`, `SSH_IDENTITY`, `SSH_DEST` for deployment.

## Deployment

```sh
./gradlew uploadToDev              # SSH copy to remote dev server
./gradlew uploadToTest             # SSH copy to remote test server
./gradlew uploadToProd             # SSH copy to remote prod server
```

Docker images are built and pushed by GitLab CI/CD (`.gitlab-ci.yml`) on every push. Images land in the GitLab Container Registry:

- `registry.gitlab.com/matswuuu_cristalix/simulators/alien-simulator/game-server:latest`
- `registry.gitlab.com/matswuuu_cristalix/simulators/alien-simulator/event-server:latest`

Required CI/CD variables: `REPO_USERNAME`, `REPO_PASSWORD` (private Maven repo at `repo.c7x.dev`).

The Dockerfile (`docker/plugin/Dockerfile`) builds the plugin jar internally via a Gradle multi-stage build.

Docker compose profiles use env vars `SERVER_PORT`, `REALM_TYPE`, `REALM_ID`, `CONFIG_GIT_URL`, `CONFIG_GIT_BRANCH`, etc.

## Architecture

- **No DI framework.** Manual wiring in `AlienSimulatorModule.registerBeans()` via `new` + constructor args. No `@Inject`, `@Singleton`, or similar annotations anywhere.
- **Custom base classes**: `SimulatorPlugin`, `SimulatorMod`, `SimulatorModule`, `ConfigModule` from `dev.matswuuu.simulator`.
- **Config suppliers** registered in `AlienEventConfigModule` under keys like `simulator.player`, `simulator.egg`, `simulator.alien`.
- **Lombok** is the primary Java annotation library. **Jackson** handles serialization.
- **Plugin** depends on `CoreAPI` (bukkit-api, excludes `custom-blocks`). Mod uses `asyncModLoad = true`.
- **Network messages** defined in `commons` → sent between mod (client) and plugin (server).
