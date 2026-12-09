CREATE TABLE etape (
    id        BIGSERIAL PRIMARY KEY,
    -- Public identifier of the étape inside its diapo: the internal id never leaves the backend.
    reference UUID        NOT NULL UNIQUE,
    diapo_id  BIGINT      NOT NULL REFERENCES diapo (id) ON DELETE CASCADE,
    type      VARCHAR(32) NOT NULL CHECK (type IN ('chant', 'lecture-biblique', 'declaration-foi', 'priere',
                                                   'image', 'nouvelles', 'slide-libre')),
    -- 1-based, renumbered without gaps. No unique constraint: concurrent saves are last-write-wins.
    position  INTEGER     NOT NULL CHECK (position >= 1),
    -- Structured content, shape depends on the type and is validated by the service.
    contenu   JSONB       NOT NULL
);

CREATE INDEX etape_diapo_position_idx ON etape (diapo_id, position);
