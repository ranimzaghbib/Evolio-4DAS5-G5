# Keycloak (local development)

Requires Docker Desktop. From this folder:

1. Copy `.env.example` to `.env` and choose an admin password.
2. Start: `docker compose up -d --wait`
3. Stop: `docker compose stop`

- Admin console: http://localhost:9090/admin
- Realm: `Evolio`, roles `STUDENT` (default), `TEACHER`, `ADMIN`
- Client: `evolio-frontend` (public, PKCE, direct access grants for the Evolio login window)

The realm file is imported only on the first start. Later edits to it do not
change an existing realm. The admin password in `.env` is also only used on
the first start.

### Evolio login window and sign-up

The site logs users in with its own window, and UserService creates the
accounts. This needs:

- `evolio-frontend`: **Direct access grants** on;
- `evolio-registration`: confidential client with a service account, role
  `realm-management` / `manage-users`, and the `kc-admin-api` client scope
  (Keycloak 26.8.2+ refuses other tokens on the admin API).

A new realm gets this from `import/Evolio-realm.json`. For a realm that
already exists, run once, while Keycloak is running:

```powershell
.\setup-login.ps1
```

The client secret is `KEYCLOAK_REGISTRATION_SECRET` (in `.env` here and in
UserService's environment). The default `evolio-dev-registration-secret` is
for local development only.
