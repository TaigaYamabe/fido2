-- DDL for webauthn_credentials table
-- Stores registered FIDO2/WebAuthn authenticator credentials per user.
-- The private key NEVER leaves the authenticator; only the public key is stored here.

CREATE TABLE IF NOT EXISTS webauthn_credentials (
    id            BIGSERIAL       PRIMARY KEY,
    user_id       BIGINT          NOT NULL,
    credential_id TEXT            NOT NULL,   -- Base64URL encoded credential ID
    public_key    TEXT            NOT NULL,   -- Base64URL encoded COSE public key bytes
    sign_count    BIGINT          NOT NULL DEFAULT 0,
    transports    VARCHAR(255),               -- Comma-separated transport hints (usb,nfc,ble,internal)
    created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_webauthn_credentials_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_webauthn_credentials_credential_id UNIQUE (credential_id)
);

CREATE INDEX IF NOT EXISTS idx_webauthn_credentials_user_id      ON webauthn_credentials (user_id);
CREATE INDEX IF NOT EXISTS idx_webauthn_credentials_credential_id ON webauthn_credentials (credential_id);
