CREATE TABLE diapo (
    id            BIGSERIAL PRIMARY KEY,
    -- Private link: the only identifier the API exposes.
    lien          VARCHAR(64)  NOT NULL UNIQUE,
    titre         VARCHAR(200) NOT NULL,
    liturgie      INTEGER      NOT NULL CHECK (liturgie BETWEEN 1 AND 4),
    date_culte    DATE         NOT NULL,
    couleur_theme VARCHAR(7)   NOT NULL CHECK (couleur_theme ~ '^#[0-9A-F]{6}$'),
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL
);
