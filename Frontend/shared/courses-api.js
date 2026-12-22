/* Accès aux cours — utilisé par la navbar ET la page "Mes cours".
   Lit course-service (GET /api/courses). Si le service est éteint,
   bascule sur les cours d'exemple (shared/demo-courses.js).
   Pour passer par la Gateway : API_URL = 'http://localhost:8090/courses/api/courses'. */
(function () {
  const API_URL = 'http://localhost:8082/api/courses';
  let cache = null;

  /* Catégories (GET /api/categories) : si ça échoue, les cours s'affichent quand même, sans catégorie. */
  async function loadCategories() {
    try {
      const res = await fetch(API_URL.replace(/\/courses$/, '/categories'));
      if (!res.ok) throw new Error('HTTP ' + res.status);
      const data = await res.json();
      return Array.isArray(data) ? data : [];
    } catch (e) {
      return [];
    }
  }

  async function load() {
    if (cache) return cache;
    cache = (async () => {
      try {
        const ctrl = new AbortController();
        const t = setTimeout(() => ctrl.abort(), 4000);
        const res = await fetch(API_URL, { signal: ctrl.signal });
        clearTimeout(t);
        if (!res.ok) throw new Error('HTTP ' + res.status);
        const data = await res.json();
        const list = (Array.isArray(data) ? data : []).filter((c) => c.status === 'PUBLISHED');
        return { courses: list, categories: await loadCategories(), demo: false };
      } catch (e) {
        return { courses: window.EVOLIO_DEMO_COURSES || [], categories: window.EVOLIO_DEMO_CATEGORIES || [], demo: true };
      }
    })();
    return cache;
  }

  const ICONS = {
    VIDEO: ['fa-circle-play', 'Vidéo'], PDF: ['fa-file-pdf', 'PDF'], DOCUMENT: ['fa-file-lines', 'Document'],
    LINK: ['fa-link', 'Lien'], PRESENTATION: ['fa-display', 'Présentation']
  };

  window.EvolioCourses = {
    API_URL,
    load,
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
