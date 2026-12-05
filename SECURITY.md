# Security

## Public repository policy

This repository is intended to ship **without secrets**.

- Do not commit `local.properties`, `.env`, keystores, or `google-services.json`.
- Release signing should use CI secrets or a local `keystore.properties` (gitignored).
- Pairing keys and clipboard crypto material are generated on-device; they are not baked into source.

## Reporting issues

If you find a vulnerability or accidental credential exposure, open a private security advisory or contact the maintainer—do not post secrets in public Issues.
