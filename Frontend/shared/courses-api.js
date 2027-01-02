/* Accès aux cours — utilisé par la navbar ET la page "Mes cours".
   Toutes les requêtes passent par la Gateway (port 8090), qui les envoie à course-service :
   /courses/api/courses -> /api/courses (la Gateway retire le préfixe /courses).
   Lire les cours est public ; créer, modifier et supprimer demandent un jeton.
   Si le service est éteint, on bascule sur les cours d'exemple (shared/demo-courses.js). */
(function () {
  const API_URL = 'http://localhost:8090/courses/api/courses';
  const CATEGORIES_URL = 'http://localhost:8090/courses/api/categories';
  let cache = null;

  /* Catégories (GET /api/categories) : si ça échoute, les cours s'affichent quand même, sans catégorie. */
  async function loadCategories() {
    try {
      const res = await fetch(CATEGORIES_URL);
      if (!res.ok) throw new Error('HTTP ' + res.status);
      const text = await res.text();
      if (!text) return [];
      const data = JSON.parse(text);
      return Array.isArray(data) ? data : [];
    } catch (e) {
      return [];
    }
  }

  async function load() {
    if (cache) return cache;
    cache = (async () => {
      try {
        /* Avec le jeton, course-service renvoie aussi les brouillons et archivés de la personne connectée */
        const headers = {};
        if (window.EvolioAuth && window.EvolioAuth.mayBeConnected()) {
          try { headers.Authorization = 'Bearer ' + await window.EvolioAuth.token(); } catch (e) { /* visiteur */ }
        }
        const ctrl = new AbortController();
        const t = setTimeout(() => ctrl.abort(), 4000);
        const res = await fetch(API_URL, { headers, signal: ctrl.signal });
        clearTimeout(t);
        if (!res.ok) throw new Error('HTTP ' + res.status);
        /* Corps lu en texte puis parsé : évite "Unexpected end of JSON input"
           quand la réponse est vide ou tronquée. */
        const text = await res.text();
        const data = text ? JSON.parse(text) : [];
        const all = Array.isArray(data) ? data : [];
        /* courses : le catalogue (cours publiés). hidden : brouillons et cours archivés,
           affichés seulement à leur formateur (page "Mes cours"). */
        const courses = all.filter((c) => c.status === 'PUBLISHED');
        const hidden = all.filter((c) => c.status !== 'PUBLISHED');
        return { courses, hidden, categories: await loadCategories(), demo: false };
      } catch (e) {
        return { courses: window.EVOLIO_DEMO_COURSES || [], hidden: [], categories: window.EVOLIO_DEMO_CATEGORIES || [], demo: true };
      }
    })();
    return cache;
  }

  /* Invalide le cache : à appeler après création/publication d'un cours
     pour que la liste reflète immédiatement le catalogue réel. */
  function resetCache() {
    cache = null;
  }

  /* Réponses de la Gateway elle-même (sans message de course-service) */
  const MESSAGES = {
    401: 'Votre session a expiré. Reconnectez-vous.',
    403: "Vous n'avez pas le droit de faire cette action.",
    503: 'Le service des cours ne répond pas. Vérifiez que course-service est lancé, puis attendez quelques secondes.'
  };

  /* Écriture dans course-service, avec le jeton de la personne connectée.
     course-service transmet ce jeton à UserService pour vérifier le formateur. */
  async function send(method, path, payload, url = API_URL) {
    const headers = { Authorization: 'Bearer ' + await window.EvolioAuth.token() };
    const isForm = payload instanceof FormData; // un fichier : le navigateur écrit lui-même le Content-Type
    if (payload && !isForm) headers['Content-Type'] = 'application/json';
    let res;
    try {
      res = await fetch(url + path, { method, headers, body: isForm ? payload : payload ? JSON.stringify(payload) : undefined });
    } catch (e) {
      throw new Error('Le service des cours ne répond pas. Vérifiez que la Gateway (port 8090) est lancée.');
    }
    const text = await res.text();
    const body = text ? JSON.parse(text) : null;
    if (!res.ok) {
      const err = new Error(
          (body && (body.detail || body.message)) || MESSAGES[res.status] || (body && body.error) || 'Erreur HTTP ' + res.status
      );
      err.httpStatus = res.status;
      err.fields = (body && body.errors) || {}; // { champ : message }, rempli par course-service
      throw err;
    }
    resetCache();
    return body;
  }

  /* Création d'un cours — POST /api/courses.
     Corps conforme au CourseRequest du backend :
     { title, description, price, level, language, instructorId, categoryId, modules }.
     Retourne l'entité Course créée (id = ObjectId MongoDB sous forme de String). */
  const createCourse = (payload) => send('POST', '', payload);

  /* Modification d'un cours — PUT /api/courses/{id}.
     Même corps que la création ; sans "modules", les modules actuels sont conservés. */
  const updateCourse = (id, payload) => send('PUT', '/' + encodeURIComponent(id), payload);

  /* Suppression d'un cours — DELETE /api/courses/{id} (réponse 204, sans corps). */
  const deleteCourse = (id) => send('DELETE', '/' + encodeURIComponent(id));

  /* Publication d'un cours — PATCH /api/courses/{id}/publish.
     Le backend exige au moins un module. Retourne le cours publié. */
  const publishCourse = (id) => send('PATCH', '/' + encodeURIComponent(id) + '/publish');

  /* Archivage d'un cours — PATCH /api/courses/{id}/archive.
     Le cours n'est plus visible ; course-service envoie CourseUnpublished dans RabbitMQ. */
  const archiveCourse = (id) => send('PATCH', '/' + encodeURIComponent(id) + '/archive');

  /* Désarchivage — PATCH /api/courses/{id}/unarchive. Le cours redevient un brouillon. */
  const unarchiveCourse = (id) => send('PATCH', '/' + encodeURIComponent(id) + '/unarchive');

  /* Catégories — POST, PUT et DELETE /api/categories. Corps : { name, description }.
     Réponse 409 si le nom existe déjà, ou si on supprime une catégorie encore utilisée par un cours. */
  const createCategory = (payload) => send('POST', '', payload, CATEGORIES_URL);
  const updateCategory = (id, payload) => send('PUT', '/' + encodeURIComponent(id), payload, CATEGORIES_URL);
  const deleteCategory = (id) => send('DELETE', '/' + encodeURIComponent(id), null, CATEGORIES_URL);

  /* Fichiers du PC (PDF ou vidéo) — POST /api/courses/files. Retourne l'adresse à mettre dans la ressource. */
  const FILES_PATH = '/api/courses/files/';
  const MAX_FILE_MB = 200;
  async function uploadFile(file) {
    if (file.size > MAX_FILE_MB * 1024 * 1024) throw new Error(`Ce fichier est trop grand (${MAX_FILE_MB} Mo maximum).`);
    const form = new FormData();
    form.append('file', file);
    return (await send('POST', '/files', form)).url;
  }
  const isFile = (url) => String(url || '').startsWith(FILES_PATH);
  /* Adresse à ouvrir : un fichier passe par la Gateway, un lien http reste tel quel */
  const fileUrl = (url) => (isFile(url) ? API_URL + '/files/' + url.slice(FILES_PATH.length) : url);
  /* Fichier d'un brouillon ou d'un cours archivé : il faut envoyer le jeton, un simple lien ne suffit pas */
  async function privateFile(url) {
    const res = await fetch(fileUrl(url), { headers: { Authorization: 'Bearer ' + await window.EvolioAuth.token() } });
    if (!res.ok) throw new Error("Le fichier n'a pas pu être ouvert.");
    return URL.createObjectURL(await res.blob());
  }

  const ICONS = {
    VIDEO: ['fa-circle-play', 'Vidéo'], PDF: ['fa-file-pdf', 'PDF'], DOCUMENT: ['fa-file-lines', 'Document'],
    LINK: ['fa-link', 'Lien'], PRESENTATION: ['fa-display', 'Présentation']
  };

  window.EvolioCourses = {
    API_URL,
    load,
    resetCache,
    createCourse,
    updateCourse,
    deleteCourse,
    publishCourse,
    archiveCourse,
    unarchiveCourse,
    createCategory,
    updateCategory,
    deleteCategory,
    uploadFile,
    isFile,
    fileUrl,
    privateFile,
    resourceMeta: (type) => ICONS[type] || ['fa-file', 'Ressource'],
    /* 0, 1, 2 : cycle de couleurs mint / corail / lavande (classes .tone-0..2) */
    tone: (i) => i % 3,
    esc: (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])),
    /* Nom de la catégorie d'un cours ('' si inconnue) */
    categoryName: (c, categories) => {
      const cat = (categories || []).find((k) => k.id === c.categoryId);
      return cat ? cat.name : '';
    },
    countResources: (c) => (c.modules || []).reduce((n, m) => n + (m.resources || []).length, 0)
  };
})();
