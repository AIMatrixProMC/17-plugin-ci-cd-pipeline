# Server Deployment & Monitoring Pipeline

> **Status:** working implementation with tests where applicable. Notes: [IMPLEMENTATION.md](IMPLEMENTATION.md).

> **One-liner:** A CI/CD pipeline that builds plugins, runs unit tests, deploys to a test server, proves behavior with a headless Mineflayer bot, and only then promotes to production.
> **Tier:** DevOps
> **Difficulty:** ★★★★☆
> **Est. time:** 4 weeks part-time
> **Stack:** GitHub Actions + Gradle + JUnit 5 + Testcontainers + Mineflayer (Node) + Docker + Prometheus

## Why this project

The scariest moment on a big SMP is a plugin deploy during peak hours: did the economy command break? Does the auction house still close a sale? Most plugin authors find out *from players*. This pipeline makes "it works" an automated claim: build the jar, run unit tests against a mocked Paper API, spin up a disposable test server with the jar loaded, drive a headless Mineflayer bot through the actual behavior (join, run commands, assert inventory/permission/chat side effects), and only promote to production when the smoke suite passes.

The bot tests are the differentiator. Unit tests can't catch "the command registered but throws on TabComplete," "the GUI opens but the click handler NPEs," or "the join listener silently cancels because of a plugin order issue." The Mineflayer harness joins the real server over the real protocol, executes a scripted scenario, and asserts observable state — a player's balance changed, a sign was created, a message appeared. Failures upload the server log and bot screenshot as artifacts, so triage starts with evidence.

For a server owner, this is deploy confidence at scale: no more Friday-night hotfix roulette, every change promoted through the same gate, and a rollback that's a re-run of a known-good SHA. It proves I can build the unglamorous reliability machinery that big servers run on — the same muscle as the infra-as-code and performance projects, aimed at the plugin release path.

The pipeline is deliberately boring in the best way: every stage is a script you can run locally, every secret lives in a GitHub Environment, and every promotion is traceable to a commit SHA. When an SMP is losing players to a bad economy patch, the fix isn't a better patch — it's knowing before players do.

## Features

- [ ] GitHub Actions workflow: build → unit test → package → deploy-test → smoke → promote
- [ ] Gradle build producing a reproducible shaded jar with a versioned tag per commit
- [ ] Unit test stage with MockBukkit covering commands, listeners, and state logic
- [ ] Ephemeral test server container (Paper, offline-mode, seeded world) torn down per run
- [ ] Mineflayer smoke suite: join server, execute commands, assert observable outcomes
- [ ] Headless-bot scenarios for join, economy transaction, GUI interaction, and permission denial
- [ ] Artifact upload of server logs + bot assertions on failure for fast triage
- [ ] Smoke-suite gating: promote to production only on green, with auto-rollback on failure
- [ ] Canary promote: roll to 1 game server, watch metrics for 10 minutes, then full fleet
- [ ] Prometheus + Grafana deploy dashboard: version, success rate, error-rate delta post-deploy
- [ ] Manual approval gate (`environment: production`) for high-risk changes
- [ ] Release notes auto-generated from merged PR titles per promoted version
- [ ] Gradle build cache + Actions cache keeping repeat builds under 40 s
- [ ] Self-hosted runner option for LAN-isolated test servers

## Architecture

```mermaid
flowchart TD
    PR[Pull Request] --> CI[GitHub Actions: build + JUnit]
    CI --> JAR[Versioned Plugin Jar]
    JAR --> TS[Ephemeral Test Server Container]
    TS --> MF[Headless Mineflayer Bot Suite]
    MF -->|assertions pass| CAN[Canary: 1 Game Server]
    MF -->|fail| ART[Upload logs + artifacts]
    CAN --> GRAFT[Prometheus Gate: error rate flat]
    GRAFT --> PROD[Production Fleet Rollout]
    GRAFT -->|anomaly| RB[Auto-rollback to last SHA]
```

## Tech stack

| Layer | Choice | Why this one |
| --- | --- | --- |
| CI/CD | GitHub Actions with environments | Native gating, artifacts, approval rules |
| Build | Gradle (Kotlin DSL) | Standard for Paper plugins, cached builds |
| Unit tests | JUnit 5 + MockBukkit | Test Paper behavior without a live server |
| Ephemeral server | Dockerized Paper (offline-mode) | Deterministic, fast, disposable per run |
| Smoke tests | Mineflayer on Node 20 | Real protocol client, programmatic assertions |
| Metrics gate | Prometheus + Grafana | Quantified post-deploy error-rate comparison |
| Rollout | `docker compose` rolling replace | Same pattern as infra-as-code project |
| Secrets | GitHub Environments + OIDC | Short-lived creds, no long-lived tokens |

## Repository structure

```text
plugin-ci-cd-pipeline/
├── README.md
├── build.gradle.kts
├── .github/workflows/
│   ├── ci.yml
│   └── promote.yml
├── src/main/java/dev/portfolio/sample/
│   ├── SamplePlugin.java
│   └── command/BalanceCommand.java
├── src/test/java/dev/portfolio/sample/
│   └── BalanceCommandTest.java
├── smoke/
│   ├── package.json
│   ├── runner.js
│   ├── scenarios/
│   │   ├── join.test.js
│   │   ├── economy.test.js
│   │   └── gui.test.js
│   └── helpers/assert.js
├── docker/
│   ├── test-server/Dockerfile
│   └── docker-compose.test.yml
└── scripts/promote.sh
```

## Milestones

- [ ] Week 1: Gradle build + MockBukkit unit tests in CI, artifact upload, green PR gate
- [ ] Week 2: Ephemeral Paper test server container, health-gated startup, log collection
- [ ] Week 3: Mineflayer bot harness — join, command execution, state assertions, failure artifacts
- [ ] Week 4: Canary promote with Prometheus error-rate gate, auto-rollback, approval environment, dashboard

## Benchmarks & metrics

| Metric | Target | How to measure |
| --- | --- | --- |
| PR → test-server ready | < 4 min | Actions timing from push to server healthy |
| Full pipeline (build→smoke) | < 8 min | Workflow run duration, p50 over 50 runs |
| Smoke suite reliability | < 1% flaky across 100 runs | Retry-count tracking, quarantine list |
| Bot scenario coverage | 15+ assertions across 3 scenarios | Counted assertions in report artifact |
| Canary detection → rollback | < 3 min from anomaly to old SHA live | Prometheus rule fire timestamp → deploy job done |
| Production rollout | < 5 min for 10 servers, zero drops | Rolling replace timing + proxy disconnect count |

## Demo & write-up plan

- Demo video: PR goes red because a Mineflayer bot asserts the wrong balance — then the fix turns it green
- Demo video: full pipeline run with a live timer ending in a canary promote and auto-rollback demo
- Demo video: Grafana deploy dashboard showing error rate flat across a rollout
- Demo video: failure artifact — server log + bot assertion side by side for triage
- Blog post: *"Testing Minecraft Plugins With a Bot That Actually Joins the Server"*

## Hiring pitch

> I built a release pipeline where a plugin change is proven by a headless Mineflayer bot joining a real test server before it ever touches production, with canary gating and auto-rollback behind it. If you've ever shipped a hotfix that broke the economy, I can make that class of incident structurally impossible.
