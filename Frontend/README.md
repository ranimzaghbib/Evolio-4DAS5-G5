# Evolio frontend

Plain HTML, CSS and JavaScript. No installation needed.

Serve this folder at **http://localhost:5500** (VS Code: right-click
`homepage/index.html` > *Open with Live Server*). IntelliJ's *Open in Browser*
(port 63342) works too. Opening the file directly
still shows the pages, but login does not work that way.

| Folder | Content |
| --- | --- |
| `homepage/` | Home page (`index.html` + `home.css`) |
| `course-service/` | "Mes cours" page: course list, and course detail with `?id=` (`index.html`, `courses.css`, `courses.js`) |
| `user-service/` | "Mon espace": profile, skills, certificates, portfolio, preferences, Learning DNA quiz, user list for admins (`index.html`), and a member's portfolio (`portfolio.html?slug=`) |
| `navbar/` | Reusable navigation bar, with the "Mes cours" dropdown (`navbar.css`, `navbar.js`) |
| `footer/` | Reusable footer (`footer.css`, `footer.js`) |
| `shared/` | Common colors/buttons/logo (`base.css`), scroll animation (`reveal.js`), course API (`courses-api.js`), demo courses (`demo-courses.js`) |

## Courses

`shared/courses-api.js` reads the published courses from `course-service`, through
the Gateway (`GET http://localhost:8090/courses/api/courses`, public). If the service is not running, the
pages fall back to example courses from `shared/demo-courses.js` and show a
"Mode démo" notice. Creating, editing and deleting a course need a login.

## Login and user space

Start MySQL, Keycloak (9090), Eureka (8761), UserService (8081) and the
Gateway (8090).

- `shared/auth.js` handles login and sign-up. The navbar loads it on every
  page. "Connexion" and "Créer un compte" open an Evolio window
  (`shared/login.css`), never the Keycloak page:
  - login: email and password go to Keycloak's token endpoint;
  - sign-up: `POST /users/api/users/register` (Gateway → UserService), which
    creates the account in Keycloak, then logs the user in.
  Useful calls: `EvolioAuth.login()`, `EvolioAuth.register()`,
  `EvolioAuth.user()`, `await EvolioAuth.token()`.
- Keycloak needs a one-time setup for this (see `Backend/keycloak/README.md`).
- `user-service/user-api.js` calls UserService through the Gateway.
- The user is created in the database on the first visit to "Mon espace".

## Use the navbar and footer in a new page

Create a folder next to the others, then add to its HTML page:

```html
<head>
  <link rel="stylesheet" href="../shared/base.css">
  <link rel="stylesheet" href="../navbar/navbar.css">
  <link rel="stylesheet" href="../footer/footer.css">
  <script src="../shared/reveal.js"></script>
  <script src="../shared/demo-courses.js"></script>
  <script src="../shared/courses-api.js"></script>
  <script src="../navbar/navbar.js"></script>
  <script src="../footer/footer.js"></script>
</head>
<body>
  <div class="container">
    <evolio-navbar></evolio-navbar>
    <main><!-- your content --></main>
    <evolio-footer></evolio-footer>
  </div>
</body>
```

Copy the font and icon links from `homepage/index.html` too.
To change the navbar or footer on every page, edit only its `.js` or `.css` file.
