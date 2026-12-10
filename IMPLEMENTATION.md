# Implementation status — Plugin CI/CD Pipeline

## What works now
- `build.yml` builds with Maven on JDK 21, runs tests, and uploads the plugin jar.
- Tag pushes (`v*`) trigger an SSH deploy, restart, and a status-ping smoke test.
- `scripts/StatusPing.java` is a dependency-free status ping (VarInt framing, handshake, JSON check).
- `scripts/smoke-test.sh` retries until the server answers, then fails the job.
- `scripts/deploy.sh` backs up the old jar and rolls back automatically if the smoke test fails.

## Next 5 steps
1. Add a `pom.xml` for the actual plugin (or point the workflow at your existing repo).
2. Replace `systemctl restart paper` with your process manager (Docker Compose, Pterodactyl API, systemd unit name).
3. Add MockBukkit integration tests so gameplay logic is covered, not just compilation.
4. Add a Mineflayer bot that joins and asserts plugins loaded (`/plugins` output) after restart.
5. Publish a GitHub Release with the jar and changelog on every tag.

## Run it
```bash
bash scripts/smoke-test.sh <host> 25565
bash scripts/deploy.sh target/MyPlugin.jar <host> <user>
```

> CI note: the deploy job needs `SSH_PRIVATE_KEY`, `SERVER_HOST`, `SERVER_USER` repository secrets.
