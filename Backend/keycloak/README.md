# Keycloak (local development)

Requires Docker Desktop.

**Démarrer Evolio** (depuis la racine du projet) :

```powershell
.\start-evolio.ps1
```

Le script lance Docker Desktop si besoin, démarre Keycloak et Mailpit, attend que
Keycloak soit prêt (`/health/ready`), vérifie le realm `Evolio` et MySQL, puis indique
si Eureka, UserService et la Gateway tournent (`-Services` les lance aussi).
Arrêter : `.\stop-evolio.ps1` (conteneurs et données conservés).

- `restart: unless-stopped` : Keycloak redémarre tout seul quand Docker Desktop démarre.
  Pour qu'il revienne aussi après un redémarrage du PC, activez dans Docker Desktop :
  Settings > General > « Start Docker Desktop when you sign in to your computer ».
- Ne jamais lancer `docker compose down -v` : cela supprime le volume `keycloak-data`
  (realm, utilisateurs, rôles).

À la main, depuis ce dossier : copier `.env.example` en `.env`, puis
`docker compose up -d --wait` (démarrer) et `docker compose stop` (arrêter).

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

## Mot de passe oublié (emails)

UserService envoie le lien « mot de passe oublié » par email (SMTP).

- **En local** : `docker compose up -d` démarre aussi **Mailpit**, une fausse boîte mail.
  Tous les emails y arrivent (rien ne part sur Internet) : http://localhost:8025
- **Avec un vrai serveur d'emails (Brevo ou Gmail)** : copier `Backend/UserService/mail.properties.example`
  en `mail.properties`, remplir un des deux blocs, relancer UserService. Ce fichier est ignoré par git.
  (Les variables d'environnement `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`,
  `MAIL_STARTTLS`, `MAIL_FROM` marchent aussi, par exemple sur un serveur.)
- `FRONTEND_URL` (par défaut `http://localhost:5500`) sert à construire le lien de l'email.

Le lien est valable 30 minutes, ne sert qu'une fois, et seule son empreinte SHA-256 est gardée en base
(table `password_reset_tokens`). La réponse est la même que l'email ait un compte ou non.
