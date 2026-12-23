# Keycloak (local development)

Requires Docker Desktop. From this folder:

1. Copy `.env.example` to `.env` and choose an admin password.
2. Start: `docker compose up -d --wait`
3. Stop: `docker compose stop`

- Admin console: http://localhost:9090/admin
- Realm: `Evolio`, roles `STUDENT` (default), `TEACHER`, `ADMIN`
- Client: `evolio-frontend` (public, PKCE)

The realm file is imported only on the first start. Later edits to it do not
change an existing realm. The admin password in `.env` is also only used on
the first start.
