# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this repository is

`ediapo-backend` is the backend of eDiapo, a web tool that builds the slide deck for a Sunday church service, lets a creator edit it, and lets a validator review it before export to PDF. Stack: Java 21, Spring Boot, Maven, PostgreSQL, REST API.

## Read these first

The spec and vocabulary live in the reference repo `ediapo`, not here. Read them before any work:

- `/Users/eric.rajoelison/Documents/Professionnal/sideProjects/eDiapo/ediapo/SPEC.md` — MVP scope, integrations, constraints, what is out of scope.
- `/Users/eric.rajoelison/Documents/Professionnal/sideProjects/eDiapo/ediapo/GLOSSARY.md` — project vocabulary. Use it exactly in code, API names and commits (*diapo* = whole deck, *étape* = one element of the service, *slide* = one page).

(Normally `../ediapo/`; absolute paths are used because this session may run in a git worktree.)

Cross-repo decisions belong in `SPEC.md` in `ediapo`. If a constraint below conflicts with `SPEC.md`, `SPEC.md` wins: fix this file.

## Constraints that are easy to get wrong

Copied from the `ediapo` reference repo.

- The browser never calls YouVersion; the backend does, with the app key from an environment variable that is never committed.
- Bible readings store only the reference (version + book + chapter + verses), not the verse text, pending a read of YouVersion's terms of use.
- The fihirana.org songs API currently returns HTTP 500 and its JSON shape is undocumented: develop against mock data behind an interface.
- No accounts: the role (créateur or validateur) is a plain field, access is by private link.
- User-facing text is French only.

## Three-repo layout

Siblings under `eDiapo/`: `ediapo` (reference), `ediapo-backend` (this repo), `ediapo-frontend` (React, TypeScript, Vite). Claude Code works in one directory at a time: this session only touches the backend.

## Commands

Requires JDK 21 and Docker. Uses the Maven wrapper.

- `docker compose up -d` — start local PostgreSQL (db/user/password `ediapo`, port 5432; override with `DB_URL`, `DB_USER`, `DB_PASSWORD`).
- `./mvnw spring-boot:run` — run the API.
- `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` — run the API with made-up songs (`FakeSongSource`) instead of fihirana.org: no network call to the songs source (PostgreSQL is still needed).
- YouVersion: copy `.env.dev.example` to `.env.dev` (git-ignored) and set `YOUVERSION_APP_KEY`; `/api/bibles` answers 502 without it (the `dev` profile still calls the real YouVersion API, as `SPEC.md` decides). Bruno requests are in `bruno/`.
- `./mvnw test` — run tests. Docker must be running: the diapo endpoint tests start a throwaway PostgreSQL with Testcontainers; the context test (`EdiapoBackendApplicationTests`) still needs the compose database up.
- Schema changes go in `src/main/resources/db/migration` as Flyway migrations (`V<n>__<name>.sql`); Hibernate only validates (`ddl-auto=validate`).

Java package root: `fr.ediapo.backend`, packaged by layer (`controller`, `service`, `client`, `model/dto`, `exception`…): see the `spring-boot-structure` skill in `.claude/skills/`.

## Agent skills

### Issue tracker

Issues and specs are local markdown files under `.scratch/<feature>/` (git-ignored, not on GitHub). See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context; glossary and spec live in the sibling `ediapo` repo. See `docs/agents/domain.md`.
