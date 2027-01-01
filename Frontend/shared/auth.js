/* ==========================================================
   Connexion — window.EvolioAuth
   Chargé par la navbar sur toutes les pages.

   Connexion et inscription se font dans une fenêtre Evolio (jamais
   sur la page Keycloak) :
   - connexion : email + mot de passe envoyés à Keycloak, qui renvoie
     les jetons (client evolio-frontend, "direct access grants") ;
   - inscription : UserService crée le compte dans Keycloak
     (POST /api/users/register), puis la connexion se fait seule.

   Le jeton d'accès reste en mémoire. Seul le jeton de renouvellement
   est gardé (sessionStorage, ou localStorage avec « Se souvenir de moi »)
   pour rester connecté d'une page à l'autre.
   ========================================================== */
(function () {
  const FRONT = new URL('../', document.currentScript.src).href;
  const CONFIG = { url: 'http://localhost:9090', realm: 'Evolio', clientId: 'evolio-frontend' };
  const REGISTER_URL = 'http://localhost:8090/users/api/users/register'; // via la Gateway
  const PASSWORD_URL = 'http://localhost:8090/users/api/users/password';  // mot de passe oublié
  const OIDC = CONFIG.url + '/realms/' + CONFIG.realm + '/protocol/openid-connect';
  const KEY = 'evolio.session';

  /* ---------------- disponibilité de Keycloak ----------------
     Après un redémarrage de Docker, Keycloak met environ 20 s à être prêt.
     Pendant ce temps le navigateur ne peut pas le joindre : on attend qu'il
     réponde (au plus 60 s) au lieu d'afficher tout de suite une erreur. */
  const DISCOVERY = CONFIG.url + '/realms/' + CONFIG.realm + '/.well-known/openid-configuration';
  const KEYCLOAK_WAIT_MS = 60000;
  const UNREACHABLE = 'Le service de connexion (Keycloak, port 9090) est injoignable. Ouvrez Docker Desktop, puis lancez Evolio : .\\start-evolio.ps1';
  const NO_REALM = 'Keycloak répond, mais le realm « Evolio » est introuvable. Vérifiez Backend/keycloak/import.';
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

  /* 'up' (prêt) | 'starting' (répond mais pas encore prêt) | 'down' (injoignable) | 'norealm' */
  async function probeKeycloak() {
    try {
      const res = await fetch(DISCOVERY, { cache: 'no-store' });
      if (res.ok) return 'up';
      return res.status === 404 ? 'norealm' : 'starting';
    } catch (e) {
      return 'down';
    }
  }

  /* Résout quand Keycloak est prêt, échoue après KEYCLOAK_WAIT_MS.
     onWait(secondes écoulées) est appelé pendant l'attente. Une seule attente partagée. */
  let waitingKeycloak = null;
  const waitListeners = new Set();
  function keycloakReady(onWait) {
    if (!waitingKeycloak) {
      waitingKeycloak = (async () => {
        const startedAt = Date.now();
        for (;;) {
          const state = await probeKeycloak();
          if (state === 'up') return;
          if (state === 'norealm') throw new Error(NO_REALM);
          const elapsed = Date.now() - startedAt;
          if (elapsed > KEYCLOAK_WAIT_MS) throw new Error(UNREACHABLE);
          waitListeners.forEach((fn) => fn(Math.round(elapsed / 1000)));
          await sleep(2000);
        }
      })().finally(() => { waitingKeycloak = null; waitListeners.clear(); });
    }
    if (onWait) waitListeners.add(onWait);
    return waitingKeycloak;
  }

  let access = null;   // { token, exp, parsed }
  let refreshing = null;
  let starting = null;

  /* ---------------- stockage du jeton de renouvellement ---------------- */
  const store = {
    get() {
      try { return localStorage.getItem(KEY) || sessionStorage.getItem(KEY); } catch (e) { return null; }
    },
    set(refreshToken, remember) {
      try {
        store.clear();
        (remember ? localStorage : sessionStorage).setItem(KEY, refreshToken);
      } catch (e) { /* stockage indisponible : connexion valable pour cette page */ }
    },
    /* garde le même emplacement lors d'un renouvellement */
    update(refreshToken) {
      try {
        if (localStorage.getItem(KEY)) localStorage.setItem(KEY, refreshToken);
        else sessionStorage.setItem(KEY, refreshToken);
      } catch (e) { /* idem */ }
    },
    clear() {
      try { localStorage.removeItem(KEY); sessionStorage.removeItem(KEY); } catch (e) { /* idem */ }
    }
  };

  const decode = (jwt) => {
    const part = jwt.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const bytes = Uint8Array.from(atob(part), (c) => c.charCodeAt(0));
    return JSON.parse(new TextDecoder().decode(bytes));
  };

  function keep(tokens, remember) {
    const parsed = decode(tokens.access_token);
    access = { token: tokens.access_token, exp: parsed.exp * 1000, parsed };
    if (tokens.refresh_token) {
      if (remember === undefined) store.update(tokens.refresh_token);
      else store.set(tokens.refresh_token, remember);
    }
  }

  function forget() {
    access = null;
    store.clear();
  }

  const checkProtocol = () => {
    if (!location.protocol.startsWith('http')) {
      throw new Error("La connexion ne marche pas en ouvrant le fichier directement. Ouvrez le site avec Live Server : http://localhost:5500.");
    }
  };

  /* Appel au point d'accès "token" de Keycloak */
  async function tokenRequest(params) {
    let res;
    for (let attempt = 0; !res; attempt++) {
      try {
        res = await fetch(OIDC + '/token', {
          method: 'POST',
          headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
          body: new URLSearchParams({ client_id: CONFIG.clientId, ...params })
        });
      } catch (e) {
        if (attempt) throw new Error(UNREACHABLE);
        await keycloakReady(); // Keycloak démarre peut-être : on attend qu'il soit prêt, puis on réessaie une fois
      }
    }
    const data = await res.json().catch(() => ({}));
    if (res.ok) return data;

    const description = data.error_description || '';
    let message = 'La connexion a échoué. Réessayez dans un instant.';
    if (data.error === 'invalid_grant' && /credentials/i.test(description)) message = 'Email ou mot de passe incorrect.';
    else if (/disabled/i.test(description)) message = 'Ce compte est désactivé. Contactez un administrateur.';
    else if (/not fully set up/i.test(description)) message = 'Votre compte doit être finalisé. Contactez un administrateur.';
    else if (data.error === 'unauthorized_client') message = "La connexion par formulaire n'est pas activée dans Keycloak (client evolio-frontend → « Direct access grants »).";
    else if (data.error === 'invalid_grant') message = 'Votre session a expiré. Reconnectez-vous.';
    const error = new Error(message);
    error.status = res.status;
    error.code = data.error;
    throw error;
  }

  async function start() {
    checkProtocol();
    const saved = store.get();
    if (!saved) return false;
    try {
      keep(await tokenRequest({ grant_type: 'refresh_token', refresh_token: saved }));
      return true;
    } catch (e) {
      if (e.status) { forget(); return false; } // session terminée côté Keycloak
      throw e;                                   // Keycloak injoignable
    }
  }

  /* true si l'utilisateur est connecté. Une seule vérification par page. */
  function ready() {
    if (!starting) starting = start().catch((e) => { starting = null; throw e; });
    return starting;
  }

  /* Connexion avec email + mot de passe */
  async function signIn(email, password, remember) {
    checkProtocol();
    const tokens = await tokenRequest({ grant_type: 'password', username: email, password, scope: 'openid' });
    keep(tokens, remember);
    starting = Promise.resolve(true);
    return user();
  }

  /* Messages de UserService (en anglais) → français */
  const REGISTER_MESSAGES = {
    'Email already used by another account': 'Un compte existe déjà avec cet email. Connectez-vous.',
    'This password is not accepted. Use at least 8 characters': 'Ce mot de passe est refusé : utilisez au moins 8 caractères.',
    'Some information is not valid': 'Certaines informations ne sont pas valides.',
    'Account creation is not available right now': "La création de compte est indisponible. Vérifiez que Keycloak est lancé et configuré (Backend/keycloak/setup-login.ps1)."
  };
  const FIELD_MESSAGES = { firstName: 'Prénom invalide.', lastName: 'Nom invalide.', email: 'Adresse email invalide.', password: 'Le mot de passe doit contenir au moins 8 caractères.' };

  /* Création du compte, puis connexion */
  async function signUp({ firstName, lastName, email, password }) {
    checkProtocol();
    let res;
    try {
      res = await fetch(REGISTER_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ firstName, lastName, email, password })
      });
    } catch (e) {
      throw new Error('Le serveur ne répond pas. Vérifiez que la Gateway (8090) et UserService (8081) sont lancés.');
    }
    if (!res.ok) {
      const body = await res.json().catch(() => ({}));
      let message = REGISTER_MESSAGES[body.message];
      if (!message && body.details) message = Object.keys(body.details).map((k) => FIELD_MESSAGES[k] || body.details[k]).join(' ');
      if (!message && (res.status === 401 || res.status === 403)) message = "La Gateway refuse l'inscription : redémarrez-la pour charger la nouvelle configuration (port 8090).";
      if (!message && res.status === 503) message = "UserService n'est pas disponible. Lancez-le (port 8081) et attendez quelques secondes.";
      const error = new Error(message || 'La création du compte a échoué (' + res.status + ').');
      error.status = res.status;
      error.field = res.status === 409 ? 'email' : (body.details && Object.keys(body.details)[0]);
      throw error;
    }
    return signIn(email, password, true);
  }

  /* ---------------- mot de passe oublié (UserService, sans connexion) ---------------- */
  const PASSWORD_MESSAGES = {
    'This reset link is invalid or has expired': 'Ce lien n\'est plus valable : il a expiré ou a déjà servi. Demandez-en un nouveau.',
    'This password is not accepted. Use at least 8 characters': 'Ce mot de passe est refusé : utilisez au moins 8 caractères.',
    'Emails cannot be sent right now': "L'email n'a pas pu être envoyé. Réessayez dans quelques minutes ; si cela continue, l'administrateur doit vérifier le serveur d'emails (mail.properties ou Mailpit).",
    'Password reset is not available right now': 'La réinitialisation est indisponible. Vérifiez que Keycloak est lancé et configuré (Backend/keycloak/setup-login.ps1).'
  };

  async function passwordCall(path, body) {
    checkProtocol();
    let res;
    try {
      res = await fetch(PASSWORD_URL + path, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
    } catch (e) {
      throw new Error('Le serveur ne répond pas. Vérifiez que la Gateway (8090) et UserService (8081) sont lancés.');
    }
    if (res.ok) return res.status === 200 ? res.json() : null;
    const data = await res.json().catch(() => ({}));
    let message = PASSWORD_MESSAGES[data.message];
    if (!message && data.details) message = Object.keys(data.details).map((k) => FIELD_MESSAGES[k] || data.details[k]).join(' ');
    if (!message && (res.status === 401 || res.status === 403)) message = 'La Gateway refuse la demande : redémarrez-la pour charger la nouvelle configuration (port 8090).';
    if (!message && res.status === 503) message = "UserService n'est pas disponible. Lancez-le (port 8081) et attendez quelques secondes.";
    const error = new Error(message || 'La demande a échoué (' + res.status + ').');
    error.status = res.status;
    throw error;
  }
  const forgotPassword = (email) => passwordCall('/forgot', { email });
  const checkResetToken = (token) => passwordCall('/check', { token }).then((r) => Boolean(r && r.valid));
  const resetPassword = (token, password) => passwordCall('/reset', { token, password });

  const returnUrl = (target) => {
    const url = new URL(target || location.href, location.href);
    if (url.hostname === '127.0.0.1') url.hostname = 'localhost';
    url.hash = '';
    return url.href;
  };

  /* Ouvrent la fenêtre ; après succès, vont vers target (ou rechargent la page).
     options.notice : message d'information affiché en haut du formulaire */
  async function login(target, options = {}) {
    checkProtocol();
    // options.view = 'forgot' : ouvre directement « Mot de passe oublié »
    if (await openDialog(options.view === 'forgot' ? 'forgot' : 'login', options.notice)) location.assign(returnUrl(target));
  }
  async function register(target, options = {}) {
    checkProtocol();
    if (await openDialog('register', options.notice)) location.assign(returnUrl(target));
  }

  async function logout() {
    const saved = store.get();
    forget();
    starting = Promise.resolve(false);
    if (saved) {
      try {
        await fetch(OIDC + '/logout', {
          method: 'POST',
          headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
          body: new URLSearchParams({ client_id: CONFIG.clientId, refresh_token: saved })
        });
      } catch (e) { /* Keycloak injoignable : la session expirera seule */ }
    }
    location.assign(returnUrl(FRONT + 'homepage/index.html'));
  }

  /* Jeton valide pour appeler les services (renouvelé s'il expire bientôt) */
  async function token() {
    const expired = new Error('Votre session a expiré. Reconnectez-vous.');
    expired.status = 401;
    if (!(await ready()) || !access) throw expired;
    if (access.exp - Date.now() > 30000) return access.token;

    const saved = store.get();
    if (!saved) { forget(); throw expired; }
    if (!refreshing) {
      refreshing = tokenRequest({ grant_type: 'refresh_token', refresh_token: saved })
        .then((t) => keep(t))
        .finally(() => { refreshing = null; });
    }
    try {
      await refreshing;
    } catch (e) {
      if (e.status) forget();
      throw expired;
    }
    return access.token;
  }

  function user() {
    if (!access) return null;
    const t = access.parsed;
    const roles = (t.realm_access && t.realm_access.roles) || [];
    return { firstName: t.given_name || '', name: t.name || t.email || '', email: t.email || '', roles, isAdmin: roles.includes('ADMIN') };
  }

  /* ==========================================================
     Fenêtre de connexion / inscription
     ========================================================== */
  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  (function loadStyles() {
    if (document.getElementById('evl-styles')) return;
    const link = document.createElement('link');
    link.id = 'evl-styles';
    link.rel = 'stylesheet';
    link.href = FRONT + 'shared/login.css';
    document.head.append(link);
  })();

  const eyeButton = '<button type="button" class="evl-eye" aria-label="Afficher le mot de passe" aria-pressed="false"><i class="fa-regular fa-eye"></i></button>';
  const field = (id, label, icon, attrs, extra = '') => `
    <div class="evl-field">
      <label for="${id}">${label}</label>
      <div class="evl-input">
        <i class="${icon}" aria-hidden="true"></i>
        <input id="${id}" ${attrs}>
        ${extra}
      </div>
    </div>`;

  const VIEWS = {
    login: {
      sideTitle: 'Heureux de vous <span>revoir.</span>',
      sideText: 'Reprenez là où vous vous étiez arrêté : vos cours, vos quiz et votre progression vous attendent.',
      title: 'Connexion',
      sub: 'Connectez-vous à votre espace Evolio.',
      fields: () =>
        field('evl-email', 'Email', 'fa-regular fa-envelope', 'name="email" type="email" autocomplete="username" placeholder="vous@exemple.com" maxlength="254" required') +
        field('evl-password', 'Mot de passe', 'fa-solid fa-lock', 'name="password" type="password" autocomplete="current-password" placeholder="Votre mot de passe" required', eyeButton) +
        `<span class="evl-caps evl-caps-line" hidden><i class="fa-solid fa-arrow-up" aria-hidden="true"></i> Majuscules activées</span>
        <div class="evl-row">
          <label class="evl-check"><input type="checkbox" name="remember" checked> Se souvenir de moi</label>
          <a href="#" class="evl-link evl-forgot" data-switch="forgot">Mot de passe oublié ?</a>
        </div>`,
      submit: 'Se connecter',
      busy: 'Connexion…',
      foot: 'Pas encore de compte ? <a href="#" class="evl-link" data-switch="register">Créer un compte</a>'
    },
    register: {
      sideTitle: 'Votre prochain chapitre <span>commence ici.</span>',
      sideText: 'Créez votre compte en quelques secondes et commencez à apprendre à votre rythme.',
      title: 'Créer un compte',
      sub: 'Rejoignez plus de 12 000 esprits curieux.',
      fields: () =>
        `<div class="evl-pair">
          ${field('evl-first', 'Prénom', 'fa-regular fa-user', 'name="firstName" autocomplete="given-name" placeholder="Ranim" maxlength="100" required')}
          ${field('evl-last', 'Nom', 'fa-regular fa-user', 'name="lastName" autocomplete="family-name" placeholder="Ben Ali" maxlength="100" required')}
        </div>` +
        field('evl-email', 'Email', 'fa-regular fa-envelope', 'name="email" type="email" autocomplete="email" placeholder="vous@exemple.com" maxlength="254" required') +
        field('evl-password', 'Mot de passe', 'fa-solid fa-lock', 'name="password" type="password" autocomplete="new-password" placeholder="8 caractères minimum" minlength="8" maxlength="128" required', eyeButton) +
        `<div class="evl-strength" aria-hidden="true"><span></span><span></span><span></span><span></span></div>
        <p class="evl-hint" id="evl-hint">Au moins 8 caractères. Mélangez lettres, chiffres et symboles.</p>` +
        field('evl-confirm', 'Confirmer le mot de passe', 'fa-solid fa-lock', 'name="confirm" type="password" autocomplete="new-password" placeholder="Retapez le mot de passe" maxlength="128" required') +
        '<span class="evl-caps" hidden><i class="fa-solid fa-arrow-up" aria-hidden="true"></i> Majuscules activées</span>',
      submit: 'Créer mon compte',
      busy: 'Création du compte…',
      foot: 'Déjà un compte ? <a href="#" class="evl-link" data-switch="login">Se connecter</a>'
    },
    forgot: {
      sideTitle: 'Un oubli, <span>ça arrive.</span>',
      sideText: 'Indiquez votre email : vous recevrez un lien pour choisir un nouveau mot de passe, en toute sécurité.',
      title: 'Mot de passe oublié',
      sub: 'Nous vous enverrons un lien valable 30 minutes.',
      fields: () =>
        field('evl-email', 'Email du compte', 'fa-regular fa-envelope', 'name="email" type="email" autocomplete="email" placeholder="vous@exemple.com" maxlength="254" required'),
      submit: 'Envoyer le lien',
      busy: 'Envoi…',
      foot: '<a href="#" class="evl-link" data-switch="login"><i class="fa-solid fa-arrow-left" aria-hidden="true"></i> Retour à la connexion</a>'
    }
  };

  /* 0 à 4 selon la variété du mot de passe */
  const strength = (p) => !p ? 0 : Math.min(4,
    (p.length >= 8) + (p.length >= 12) + (/[a-z]/.test(p) && /[A-Z]/.test(p)) + /\d/.test(p) + /[^A-Za-z0-9]/.test(p)) || 1;
  const STRENGTH = ['', 'Faible', 'Moyen', 'Bon', 'Excellent'];

  let openPromise = null;

  /* Résout true après connexion, false si l'utilisateur ferme la fenêtre */
  function openDialog(mode, notice) {
    if (openPromise) return openPromise;
    openPromise = new Promise((resolve) => {
      const dialog = document.createElement('dialog');
      dialog.className = 'evl-dialog';
      dialog.setAttribute('aria-labelledby', 'evl-title');
      dialog.innerHTML = `
        <div class="evl-card">
          <aside class="evl-side" aria-hidden="true">
            <span class="logo">evolio<span class="logo-dot"></span></span>
            <div><h2></h2><p></p></div>
            <ul class="evl-perks">
              <li><i class="fa-solid fa-chart-line"></i> Suivez votre progression</li>
              <li><i class="fa-solid fa-award"></i> Gagnez des certificats</li>
              <li><i class="fa-solid fa-briefcase"></i> Construisez votre portfolio</li>
            </ul>
          </aside>
          <div class="evl-main">
            <button type="button" class="evl-close" aria-label="Fermer"><i class="fa-solid fa-xmark"></i></button>
            <div class="evl-view"></div>
          </div>
        </div>`;

      const card = dialog.querySelector('.evl-card');
      const view = dialog.querySelector('.evl-view');
      let success = false;
      let closed = false;

      /* Le formulaire reste bloqué tant que Keycloak n'est pas prêt */
      let kc = 'checking';   // checking | up | waiting | down
      let kcMessage = '';
      let kcSeconds = 0;
      function applyGate() {
        const box = view.querySelector('.evl-wait');
        const submit = view.querySelector('form .evl-submit');
        if (!box || !submit) return; // vue « email envoyé »
        if (kc === 'up') {
          box.hidden = true;
          if (submit.dataset.gate) { submit.disabled = false; delete submit.dataset.gate; }
          return;
        }
        submit.disabled = true;
        submit.dataset.gate = '1';
        if (kc === 'checking') { box.hidden = true; return; } // vérification rapide : rien à afficher
        box.hidden = false;
        box.classList.toggle('is-down', kc === 'down');
        if (kc === 'down') {
          box.innerHTML = `<i class="fa-solid fa-plug-circle-xmark" aria-hidden="true"></i>
            <span>${esc(kcMessage)} <button type="button" class="evl-link evl-retry">Réessayer</button></span>`;
          box.querySelector('.evl-retry').addEventListener('click', gate);
        } else if (!box.querySelector('.evl-wait-time')) {
          box.innerHTML = `<i class="fa-solid fa-circle-notch fa-spin" aria-hidden="true"></i>
            <span><strong>Le service de connexion démarre…</strong> Le formulaire s'activera tout seul dès qu'il sera prêt (environ 20 secondes).
            <span class="evl-wait-time" aria-hidden="true"></span></span>`;
        }
        const time = box.querySelector('.evl-wait-time');
        if (time) time.textContent = kcSeconds ? kcSeconds + ' s' : '';
      }
      async function gate() {
        kc = 'checking';
        applyGate();
        if (await probeKeycloak() === 'up') { kc = 'up'; return applyGate(); }
        kc = 'waiting';
        kcSeconds = 0;
        applyGate();
        try {
          await keycloakReady((s) => { if (!closed && kc === 'waiting') { kcSeconds = s; applyGate(); } });
          kc = 'up';
        } catch (e) {
          kc = 'down';
          kcMessage = e.message;
        }
        if (!closed) applyGate();
      }

      function show(name, keep = {}) {
        mode = name;
        const v = VIEWS[name];
        dialog.querySelector('.evl-side h2').innerHTML = v.sideTitle;
        dialog.querySelector('.evl-side p').textContent = v.sideText;
        view.innerHTML = `
          <h1 id="evl-title">${v.title}</h1>
          <p class="evl-sub">${v.sub}</p>
          ${notice ? `<div class="evl-notice" role="status"><i class="fa-solid fa-circle-info" aria-hidden="true"></i><span>${esc(notice)}</span></div>` : ''}
          <form novalidate>
            <div class="evl-wait" role="status" hidden></div>
            <div class="evl-error" role="alert" hidden><i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i><span></span></div>
            ${v.fields()}
            <button type="submit" class="btn btn-primary evl-submit">${v.submit} <i class="fa-solid fa-arrow-right" aria-hidden="true"></i></button>
          </form>
          <p class="evl-foot">${v.foot}</p>`;
        view.classList.remove('is-entering');
        void view.offsetWidth;
        view.classList.add('is-entering');
        bind(v);
        const email = view.querySelector('#evl-email');
        if (keep.email) email.value = keep.email;
        (view.querySelector(keep.email ? '#evl-password' : 'input') || email).focus();
      }

      function bind(v) {
        const $ = (s) => view.querySelector(s);
        const form = $('form');
        const errorBox = $('.evl-error');
        const submit = $('.evl-submit');
        const password = $('#evl-password');
        const eye = $('.evl-eye');
        const caps = $('.evl-caps');

        const showError = (message, input) => {
          errorBox.hidden = false;
          errorBox.querySelector('span').textContent = message;
          view.querySelectorAll('.evl-field').forEach((f) => f.classList.remove('is-invalid'));
          if (input) { input.closest('.evl-field').classList.add('is-invalid'); input.focus(); }
          card.classList.remove('is-shaking');
          void card.offsetWidth; // relance l'animation
          card.classList.add('is-shaking');
        };

        if (eye) eye.addEventListener('click', () => {
          const visible = password.type === 'password';
          view.querySelectorAll('input[name="password"], input[name="confirm"]').forEach((i) => { i.type = visible ? 'text' : 'password'; });
          eye.setAttribute('aria-pressed', String(visible));
          eye.setAttribute('aria-label', visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
          eye.firstElementChild.className = visible ? 'fa-regular fa-eye-slash' : 'fa-regular fa-eye';
          password.focus();
        });

        view.querySelectorAll('input[type="password"]').forEach((i) => i.addEventListener('keyup', (e) => {
          caps.hidden = !e.getModifierState?.('CapsLock');
        }));
        view.querySelectorAll('.evl-input input').forEach((i) => i.addEventListener('input', () => i.closest('.evl-field').classList.remove('is-invalid')));

        const meter = $('.evl-strength');
        if (meter) {
          password.addEventListener('input', () => {
            const level = strength(password.value);
            meter.dataset.level = level;
            $('#evl-hint').textContent = level ? 'Sécurité : ' + STRENGTH[level] + (password.value.length < 8 ? ' — encore ' + (8 - password.value.length) + ' caractère(s)' : '') : 'Au moins 8 caractères. Mélangez lettres, chiffres et symboles.';
          });
        }

        view.querySelectorAll('[data-switch]').forEach((link) => link.addEventListener('click', (e) => {
          e.preventDefault();
          show(e.currentTarget.dataset.switch, { email: $('#evl-email').value.trim() });
        }));

        const resetButton = () => {
          submit.disabled = false;
          submit.innerHTML = v.submit + ' <i class="fa-solid fa-arrow-right" aria-hidden="true"></i>';
        };

        /* Mot de passe oublié : même message, que le compte existe ou non */
        async function sendResetLink(email) {
          submit.disabled = true;
          submit.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin" aria-hidden="true"></i> ' + v.busy;
          try {
            await forgotPassword(email);
          } catch (err) {
            resetButton();
            return showError(err.message, err.status === 400 ? input('email') : null);
          }
          view.innerHTML = `
            <div class="evl-sent" role="status">
              <span class="evl-sent-ico" aria-hidden="true"><i class="fa-regular fa-envelope-open"></i></span>
              <h1 id="evl-title">Vérifiez votre boîte mail</h1>
              <p>Si un compte Evolio existe pour <strong>${esc(email)}</strong>, un email avec un lien de réinitialisation vient de lui être envoyé.</p>
              <p class="evl-sent-hint">Le lien est valable 30 minutes. Pensez à regarder dans les courriers indésirables.</p>
              <button type="button" class="btn btn-primary evl-submit" data-switch="login">Retour à la connexion <i class="fa-solid fa-arrow-right" aria-hidden="true"></i></button>
            </div>`;
          view.querySelector('[data-switch]').addEventListener('click', () => show('login', { email }));
          view.querySelector('button').focus();
        }
        const input = (name) => form.elements[name];
        applyGate();

        form.addEventListener('submit', async (e) => {
          e.preventDefault();
          const data = Object.fromEntries(new FormData(form));
          data.email = data.email.trim();

          if (mode === 'register') {
            data.firstName = data.firstName.trim();
            data.lastName = data.lastName.trim();
            if (!data.firstName) return showError('Saisissez votre prénom.', input('firstName'));
            if (!data.lastName) return showError('Saisissez votre nom.', input('lastName'));
          }
          if (!data.email) return showError('Saisissez votre email.', input('email'));
          if (!input('email').checkValidity()) return showError("Cette adresse email n'est pas valide.", input('email'));
          if (mode === 'forgot') return sendResetLink(data.email);
          if (!data.password) return showError('Saisissez votre mot de passe.', input('password'));
          if (mode === 'register') {
            if (data.password.length < 8) return showError('Le mot de passe doit contenir au moins 8 caractères.', input('password'));
            if (data.password !== data.confirm) return showError('Les deux mots de passe ne sont pas identiques.', input('confirm'));
          }

          submit.disabled = true;
          submit.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin" aria-hidden="true"></i> ' + v.busy;
          try {
            const u = mode === 'register' ? await signUp(data) : await signIn(data.email, data.password, Boolean(data.remember));
            success = true;
            submit.innerHTML = `<i class="fa-solid fa-check" aria-hidden="true"></i> Bienvenue${u && u.firstName ? ', ' + esc(u.firstName) : ''} !`;
            setTimeout(() => dialog.close(), 600);
          } catch (err) {
            resetButton();
            if (mode === 'login') {
              input('password').value = '';
              showError(err.message, err.code === 'invalid_grant' ? input('password') : null);
            } else if (err.status === 409) {
              showError(err.message, input('email'));
            } else {
              showError(err.message, err.field && input(err.field));
            }
          }
        });
      }

      dialog.querySelector('.evl-close').addEventListener('click', () => dialog.close());
      dialog.addEventListener('mousedown', (e) => { if (e.target === dialog) dialog.close(); }); // clic hors de la carte
      dialog.addEventListener('close', () => {
        closed = true;
        dialog.remove();
        openPromise = null;
        resolve(success);
      });

      document.body.append(dialog);
      dialog.showModal();
      show(mode);
      gate();
    });
    return openPromise;
  }

  window.EvolioAuth = {
    ready, login, register, logout, token, user, signIn, signUp,
    forgotPassword, checkResetToken, resetPassword,
    account: () => { location.assign(CONFIG.url + '/realms/' + CONFIG.realm + '/account'); return Promise.resolve(); },
    /* faux : inutile de contacter Keycloak, le visiteur n'est pas connecté */
    mayBeConnected: () => location.protocol.startsWith('http') && (Boolean(starting) || Boolean(store.get()))
  };
})();
