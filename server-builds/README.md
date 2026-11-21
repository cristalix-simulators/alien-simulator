# server-builds

Source of truth for the Kubernetes server-build repositories on git.c7x.dev:

```
server-builds/<branch>/<REALM>/  ->  git.c7x.dev/matswuuu-simulators/alien-simulator/server-builds/<REALM> @ <branch>
```

| This repo branch | Synced dir | Target branch | Contour |
|---|---|---|---|
| `main` | `server-builds/main/*` | `main` | prod (`latest`) |
| `test` | `server-builds/dev/*` | `dev` | test (`release-dev`) |

| Realm | What | Injected by CI |
|---|---|---|
| `YAS` | game server | `plugins/app-plugin.jar` (`:plugin`), `mods/Simulator-mod.jar` (`:mod`) |
| `YASE` | event server | `plugins/app-plugin.jar` (`:event-plugin`), `mods/Simulator-mod.jar` (`:event-mod`) |
| `YASQ` | queue (lobby) | `plugins/app-plugin.jar` extracted from the `core/queue:latest` image |
| `YASS` | core service (`servicesOnly`) | `app.jar` extracted from the `core/simulator-service:latest` image |

The `sync-server-builds` CI job runs `server-builds/sync.sh <REALM> <branch>`. The target repository
content is fully replaced by the directory content (`rsync --delete`), so edit files here, never in the
target repositories. `diamondpaper.jar` and `plugins/bukkit-api.jar` are added by the autoscaler
(`deploy.artifacts`), do not commit them.

`main/*` and `dev/*` differ only in `.cristalix/autoscaler/*.json`. Never copy those files between branches.

## Image env

`sync.sh` appends the env from the realm's autoscaler config to the mirrored `Dockerfile` as `ENV`
instructions, so the env is baked into the image (`runtime.env` for realms, the env of the single service
for `servicesOnly` realms). A container started with a stale or partial env from the autoscaler still has
every variable. Env passed by the autoscaler at runtime overrides the baked value. Keep the autoscaler config
the only place to edit env: the generated block in the target `Dockerfile` is overwritten on every sync. Values
must be single-line strings; the sync fails otherwise. Never put secrets in the autoscaler env, because they
end up in the image config.

## CI/CD variables

There are no fallback values: every variable below is required, and the job or container fails fast if one is missing.

This project (gitlab.com):

| Variable | Purpose |
|---|---|
| `SERVER_BUILDS_URL` | Base URL of the target group, e.g. `https://git.c7x.dev/matswuuu-simulators/alien-simulator/server-builds` |
| `SERVER_BUILDS_TOKEN` | Masked. Group access token on git.c7x.dev with `write_repository`, role allowed to push to protected `main` |
| `CORE_IMAGE_PREFIX` | Registry path of the core images, e.g. `registry.gitlab.com/matswuuu_cristalix/simulators/core` |
| `CORE_REGISTRY_USER`, `CORE_REGISTRY_TOKEN` | Deploy token (`read_registry`) for the core images; the token is masked |

Server-build repositories (git.c7x.dev, group or per-project):

| Variable | Purpose |
|---|---|
| `JVM_OPTS` | Extra JVM flags for every realm and for `YASS`. Realm `-Xmx` is overridden by `_JAVA_OPTIONS` (`memoryMb - 768`), and `-Xms` must not exceed it. `YASS` heap must fit into its `memoryMb` |
| `TOWER_*`, Mongo strings, tokens | Masked, never Hidden |
