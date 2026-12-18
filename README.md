# Room Booking

ParaOn Academy · RB · Rooms and scheduling

A three-week software engineering lab for programming students. The exercises run locally with synthetic data. Work through one application, in order, without AI assistance.

[15-day lab guide](docs/LABS.md) · [Product requirements](docs/SPEC.md) · [Contributing](CONTRIBUTING.md)

## Make your private copy

Do not fork this repository: a fork of a public repository is public. Choose **Use this template → Create a new
repository**, set the owner your mentor names, choose **Private**, and add your mentor as a collaborator.
Clone your private copy and work only there. Reading this starter needs no GitHub organization membership.

## Start here

You need JDK 17 or newer, Node 22.13 or newer with npm, Git, and Docker with Compose 2.23.1 or newer
(`docker compose version`; older Compose cannot read the inline database setup). Allow about 3 GB of disk
for images and caches and 8 GB of RAM. The first run downloads the MySQL image, Maven and npm packages,
which takes 5–15 minutes on a classroom connection. Run every command from the repository root unless a step says otherwise.

~~~sh
docker compose up -d --wait db
cd backend
./mvnw spring-boot:run
~~~

In a second terminal from the root run

~~~sh
cd frontend
npm ci
npm run dev
~~~

On Windows use `mvnw.cmd` in place of `./mvnw`. Open http://127.0.0.1:5213. Pick Acacia and trace the example from the Network panel through `Example.java` to MySQL. Switch to Bamboo and confirm the company changes. The API listens at 127.0.0.1:8113 and MySQL at 127.0.0.1:34063.

## What to build

Compare half-open intervals in integer minutes. Sum confirmed minutes by room using integer minute inputs. Enforce one window per room and weekday and start before end. Reject excess attendance. Check the supplied list of confirmed intervals for overlap on confirmation. Adjacent times are valid. Invoke the supplied confirmation writer.

**Check your result** • A 09:00–10:00 meeting allows 10:00–11:00 and conflicts with 09:45–10:15.

This is a starter. The fixture schema and local identity picker help you explore a running system. The directory and workflow tasks are deliberately incomplete. An HTTP 501 with an exercise ID marks a task. Keep your new DDL in the scratch database until the migration exercise. Do not edit applied migrations.

## Local data

The account picker simulates sessions. It is not real authentication. This is a local-only classroom app. Never expose it to a network or load customer data. Credentials in Compose work only on the disposable database. The application migrates three separate catalogs on startup. Scratch is for your SQL drills.

~~~sh
# type SQL by hand in the scratch catalog (type exit to leave)
docker compose exec db sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u learner scratch'

# run a whole SQL file in the scratch catalog
docker compose exec -T db sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u learner scratch' < database/practice/T05-relationship-fixtures.sql
~~~

Both use the demo password already stored in the database container, so you type no password. Replace `scratch` with another catalog name when needed. Do not use `mysql -p` with a file: without a terminal it reads the password from the file and fails with "Access denied". On Windows, run these commands in Git Bash; if it says "the input device is not a TTY", put `winpty` in front of the first one. To stop while retaining data, use `docker compose stop`. For a full reset, stop the API, back up any scratch work, then run `docker compose down -v` from this repo only. This destroys this lab's database including scratch. Start again with the commands above.

## Verify your setup

From backend, run `./mvnw test` for unit tests or `LAB_MYSQL=1 ./mvnw test` for integration tests with Compose running. On PowerShell set `$env:LAB_MYSQL="1"` first. One disabled T04 test is deliberately left for you to implement.

From frontend, run `npm run lint`, `npm run test:run` and `npm run build`. Run `npx playwright install chromium` once (about 100 MB), then `npm run test:e2e`. With the database up, the browser test starts the API and Vite if they are not already running, then switches companies twice. For installed Chrome use `PW_CHANNEL=chrome npm run test:e2e`.

The starter provides the session switcher and the Example tab. See `frontend/src/exercises.jsx` for the three page entry points and `backend/src/main/java/academy/Rules.java` for your first predicate. The reference tables keep the lab runnable. For T07, add a new V3 migration that creates a practice table with a new name, such as practice_directory, and map an entity to it. Never recreate or edit a reference table and never edit V1 or V2. From T09 your handlers use the reference directory table. Instructor assessments are separate from this public repository.

## When something breaks

- **Startup says "Found more than one migration with version"** • A deleted or renamed migration is still in `backend/target`. Run `./mvnw clean` from backend and start again.
- **Startup says "Detected failed migration"** • Fix or delete the broken file, then run `scripts/repair-migrations.sh`. It clears the failed history row and keeps your data and scratch work. Do not use `docker compose down -v` for this.
- **Port already in use** • Another copy of this lab is running. Stop it, or check with `lsof -i :8113` (macOS, Linux) or `netstat -ano | findstr 8113` (Windows).

## Lab kit

| Ticket | Supplied | Where |
| --- | --- | --- |
| T03 | Disposable practice remote with two author clones and a seeded mistake | `scripts/practice-remote.sh` |
| T05 | Relationship and workflow fixtures for your scratch DDL | `database/practice/T05-relationship-fixtures.sql` |
| T06 | Synthetic dump to restore into the sandbox catalog | `database/practice/T06-sandbox-dump.sql` |
| T09–T10 | Request DTO, error envelope with field errors, paging helper | `TrainingApi.java`, `Problem.java`, `Support.java` |
| T17 | Fixture reset and builders, two-client HTTP harness | `LabData.java`, `Fixtures.java`, `TwoClients.java` |
| T18 | Prepared login for Playwright | `frontend/e2e/lab.js` |
| T20, T23 | Prepared overlap race, adjacent-booking, rollback and role checks, disabled until your ticket | `DecisionChecksTest.java` |
| T26 | Local release image, health check, backup and recovery | `scripts/release.sh`, `scripts/recover.sh`, `scripts/counts.sh` |

The release rehearsal runs a container on 127.0.0.1:8123 beside your dev API and keeps its log and backups in `release/`, which Git ignores. It never deploys anywhere else.
