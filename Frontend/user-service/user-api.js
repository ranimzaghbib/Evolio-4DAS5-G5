/* ==========================================================
   Accès à UserService, en passant par la Gateway (port 8090).
   Dépend de : shared/auth.js
   ========================================================== */
(function () {
  const API_URL = 'http://localhost:8090/users/api';

  /* Messages du serveur écrits en anglais */
  const MESSAGES = {
    'This account is disabled': 'Ce compte est désactivé. Contactez un administrateur.',
    'Email already used by another account': 'Cet email est déjà utilisé par un autre compte.',
    'The photo must be at most 2 MB': 'La photo ne doit pas dépasser 2 Mo.',
    'The photo must be a JPEG, PNG, WEBP or GIF image': 'La photo doit être une image JPEG, PNG, WEBP ou GIF.'
  };

  function fail(status, message) {
    const error = new Error(message);
    error.status = status;
    return error;
  }

  async function readError(res) {
    let body = {};
    try { body = await res.json(); } catch (e) { /* corps vide */ }
    if (res.status === 401) return fail(401, 'Votre session a expiré. Reconnectez-vous.');
    if (res.status === 503) return fail(503, body.message || "UserService n'est pas disponible. Lancez-le (port 8081) et attendez quelques secondes.");
    if (body.details) return fail(res.status, Object.values(body.details).join(' '));
    if (res.status === 403 && !MESSAGES[body.message]) return fail(403, "Vous n'avez pas le droit de faire cette action.");
    if (res.status >= 500 || !body.message) return fail(res.status, 'Une erreur est survenue (' + res.status + ').');
    return fail(res.status, MESSAGES[body.message] || body.message);
  }

  async function request(path, method = 'GET', body) {
    const headers = { Authorization: 'Bearer ' + await window.EvolioAuth.token() };
    const isForm = body instanceof FormData; // fichier : le navigateur choisit l'en-tête
    if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';
    let res;
    try {
      res = await fetch(API_URL + path, { method, headers, body: body === undefined || isForm ? body : JSON.stringify(body) });
    } catch (e) {
      throw fail(0, 'Le serveur ne répond pas. Vérifiez que la Gateway est lancée (port 8090).');
    }
    if (!res.ok) throw await readError(res);
    return res.status === 204 ? null : res.json();
  }

  /* null si la ressource n'existe pas encore */
  const optional = (path) => request(path).catch((e) => { if (e.status === 404) return null; throw e; });
  const id = encodeURIComponent;

  window.EvolioUser = {
    me: () => request('/users/me'),
    users: () => request('/users'),
    removeUser: (userId) => request('/users/' + id(userId), 'DELETE'),

    profile: (userId) => optional('/users/' + id(userId) + '/profile'),
    saveProfile: (userId, data, exists) => request('/users/' + id(userId) + '/profile', exists ? 'PUT' : 'POST', data),

    /* photo envoyée depuis l'ordinateur ; renvoie le profil à jour */
    uploadPhoto: (userId, file) => {
      const form = new FormData();
      form.append('file', file);
      return request('/users/' + id(userId) + '/photo', 'PUT', form);
    },
    removePhoto: (userId) => request('/users/' + id(userId) + '/photo', 'DELETE'),
    /* les photos envoyées sont servies par UserService (chemin "/api/...") */
    photoSrc: (url) => (url && url.startsWith('/api/') ? API_URL.replace(/\/api$/, '') + url : url),

    preferences: (userId) => optional('/users/' + id(userId) + '/preferences'),
    savePreferences: (userId, data, exists) => request('/users/' + id(userId) + '/preferences', exists ? 'PUT' : 'POST', data),

    skills: (userId) => request('/skills/user/' + id(userId)),
    saveSkill: (userId, data, skillId) => skillId ? request('/skills/' + id(skillId), 'PUT', data) : request('/skills/user/' + id(userId), 'POST', data),
    removeSkill: (skillId) => request('/skills/' + id(skillId), 'DELETE'),

    endorsements: (skillId) => request('/skills/' + id(skillId) + '/endorsements'),
    /* l'auteur est la personne connectée (lu dans le jeton par le serveur) */
    endorse: (skillId, comment) => request('/skills/' + id(skillId) + '/endorsements', 'POST', { comment }),
    removeEndorsement: (endorsementId) => request('/endorsements/' + id(endorsementId), 'DELETE'),

    certificates: (userId) => request('/certificates/user/' + id(userId)),
    saveCertificate: (userId, data, certificateId) => certificateId ? request('/certificates/' + id(certificateId), 'PUT', data) : request('/certificates/user/' + id(userId), 'POST', data),
    removeCertificate: (certificateId) => request('/certificates/' + id(certificateId), 'DELETE'),

    portfolio: (userId) => optional('/portfolios/user/' + id(userId)),
    publicPortfolio: (slug) => optional('/portfolios/public/' + id(slug)),
    savePortfolio: (userId, data, portfolioId) => portfolioId ? request('/portfolios/' + id(portfolioId), 'PUT', data) : request('/portfolios/user/' + id(userId), 'POST', data),
    removePortfolio: (portfolioId) => request('/portfolios/' + id(portfolioId), 'DELETE'),

    learningProfile: (userId) => optional('/users/' + id(userId) + '/learning-profile'),
    submitQuiz: (userId, answers) => request('/users/' + id(userId) + '/learning-profile', 'POST', { answers }),

    /* Assistant IA (Ollama) : history = [{ role: 'user' | 'assistant', content }] */
    chat: (question, history) => request('/ai/chat', 'POST', { question, history })
  };
})();
