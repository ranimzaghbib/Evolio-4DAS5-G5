/* ==========================================================
   Connexion Keycloak — window.EvolioAuth
   Chargé par la navbar sur toutes les pages.
   Les mots de passe sont saisis uniquement sur la page Keycloak et
   le jeton reste en mémoire : il n'est jamais écrit dans le navigateur.
   ========================================================== */
(function () {
  const FRONT = new URL('../', document.currentScript.src).href;
  const LIB = 'https://cdn.jsdelivr.net/npm/keycloak-js@26.2.5/lib/keycloak.js';
  const CONFIG = { url: 'http://localhost:9090', realm: 'Evolio', clientId: 'evolio-frontend' };
  const FLAG = 'evolio.connecte'; // indique seulement qu'une session existait

  let kc = null;
  let starting = null;

  const flag = {
    get: () => { try { return localStorage.getItem(FLAG) === '1'; } catch (e) { return false; } },
    set: (on) => { try { if (on) localStorage.setItem(FLAG, '1'); else localStorage.removeItem(FLAG); } catch (e) { /* stockage indisponible */ } }
  };
  const isReturning = () => /[#&]state=/.test(location.hash);

  async function start() {
    if (!location.protocol.startsWith('http')) {
      throw new Error("La connexion ne marche pas en ouvrant le fichier directement. Ouvrez le site avec Live Server : http://localhost:5500.");
    }
    let Keycloak;
    try {
      Keycloak = (await import(LIB)).default;
    } catch (e) {
      throw new Error('Impossible de charger le module de connexion. Vérifiez votre accès à Internet.');
    }

    kc = new Keycloak(CONFIG);
    const options = { pkceMethod: 'S256', checkLoginIframe: false, silentCheckSsoFallback: false };
    if (!isReturning() && flag.get()) {
      options.onLoad = 'check-sso';
      options.silentCheckSsoRedirectUri = FRONT + 'shared/silent-check-sso.html';
    }
    try {
      const connected = await kc.init(options);
      flag.set(connected);
      return connected;
    } catch (e) {
      throw new Error("La connexion a échoué. Vérifiez que Keycloak est lancé (port 9090), puis réessayez. Si l'erreur continue, essayez une fenêtre privée : une extension du navigateur peut bloquer la connexion.");
    }
  }

  /* true si l'utilisateur est connecté. Une seule initialisation par page. */
  function ready() {
    if (!starting) starting = start().catch((e) => { starting = null; throw e; });
    return starting;
  }

  /* Keycloak et le site doivent partager "localhost" pour garder la session entre les pages. */
  const returnUrl = (target) => {
    const url = new URL(target || location.href, location.href);
    if (url.hostname === '127.0.0.1') url.hostname = 'localhost';
    url.hash = '';
    return url.href;
  };

  async function login(target) { await ready(); return kc.login({ redirectUri: returnUrl(target) }); }
  async function register(target) { await ready(); return kc.register({ redirectUri: returnUrl(target) }); }
  async function logout() {
    await ready();
    flag.set(false);
    return kc.logout({ redirectUri: returnUrl(FRONT + 'homepage/index.html') });
  }

  /* Jeton valide pour appeler les services (renouvelé s'il expire bientôt) */
  async function token() {
    const expired = new Error('Votre session a expiré. Reconnectez-vous.');
    expired.status = 401;
    if (!(await ready()) || !kc.authenticated) throw expired;
    try {
      await kc.updateToken(30);
    } catch (e) {
      throw expired;
    }
    return kc.token;
  }

  function user() {
    if (!kc || !kc.authenticated) return null;
    const t = kc.tokenParsed || {};
    const roles = (t.realm_access && t.realm_access.roles) || [];
    return { firstName: t.given_name || '', name: t.name || t.email || '', email: t.email || '', roles, isAdmin: roles.includes('ADMIN') };
  }

  window.EvolioAuth = {
    ready, login, register, logout, token, user,
    account: () => ready().then(() => kc.accountManagement()),
    /* faux : inutile de contacter Keycloak, le visiteur n'est pas connecté */
    mayBeConnected: () => location.protocol.startsWith('http') && (Boolean(starting) || isReturning() || flag.get())
  };
})();
