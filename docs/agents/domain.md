# Domain Docs

How the engineering skills should consume this repo's domain documentation.

## Before exploring, read these

The domain docs live in the sibling reference repo `ediapo`, not here (see `CLAUDE.md`):

- `/Users/eric.rajoelison/Documents/Professionnal/sideProjects/eDiapo/ediapo/GLOSSARY.md` — vocabulary.
- `/Users/eric.rajoelison/Documents/Professionnal/sideProjects/eDiapo/ediapo/SPEC.md` — MVP scope and integrations; it wins over any conflicting constraint in this repo.
- `docs/adr/` in this repo, if it exists: read ADRs touching the area you work in.

If a file doesn't exist, proceed silently.

## Layout

Single-context. Glossary and spec are in `ediapo`; backend-specific ADRs go in `docs/adr/` here.

## Use the glossary's vocabulary

Use terms exactly as defined (*diapo* = whole deck, *étape*, *slide*, *créateur*, *validateur*, *remarque*, *statut*…) in issue titles, API names, test names and commits. User-facing text is French only.

## Flag ADR conflicts

If your output contradicts an existing ADR, or a decision in `SPEC.md`, surface it explicitly rather than silently overriding.
