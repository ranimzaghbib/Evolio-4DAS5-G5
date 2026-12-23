/* ==========================================================
   Accès au community-service via l'API Gateway
   Exposé sur window.EvolioCommunity
   ========================================================== */
(function () {
  /* ---- Configuration (à adapter) ---- */
  const BASE = 'http://localhost:8090/community/api/community'; // port de l'API Gateway
  const USER_KEY = 'user';                            // clé du localStorage remplie au login

  const esc = (v) => String(v ?? '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');

  /* Utilisateur connecté (UUID du MS user) :
     {"id":"3f1c...-uuid","username":"dhia","role":"STUDENT"} (accepte aussi userId / firstName / email) */
  function currentUser() {
    try {
      const u = JSON.parse(localStorage.getItem(USER_KEY) || 'null');
      if (!u) return null;
      const id = u.id ?? u.userId;
      if (id == null) return null;
      const fullName = [u.firstName, u.lastName].filter(Boolean).join(' ');
      return { id: String(id), name: u.username || fullName || u.email || 'Membre', role: String(u.role || '').toUpperCase() };
    } catch (e) { return null; }
  }
  const isAdmin = () => (currentUser()?.role || '').includes('ADMIN');

  /* Appel HTTP ; err.offline = true si la gateway ne répond pas */
  async function request(path, options = {}) {
    let res;
    try {
      res = await fetch(BASE + path, { headers: { 'Content-Type': 'application/json' }, ...options });
    } catch (e) {
      const err = new Error("Le service communauté ne répond pas : lancez la gateway et community-service.");
      err.offline = true;
      throw err;
    }
    if (!res.ok) {
      let msg = '';
      try { msg = (await res.json()).message; } catch (e) { /* pas de JSON */ }
      if (res.status === 401) msg = 'Vous devez être connecté pour faire cette action.';
      if (res.status === 403) msg = msg || "Vous n'avez pas le droit de faire cette action.";
      throw new Error(msg || 'Erreur ' + res.status);
    }
    if (res.status === 204) return null;
    const txt = await res.text();
    return txt ? JSON.parse(txt) : null;
  }
  const body = (o) => JSON.stringify(o);

  window.EvolioCommunity = {
    esc, currentUser, isAdmin,

    formatDate(iso) {
      if (!iso) return '';
      const d = new Date(iso);
      return d.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' })
        + ' · ' + d.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
    },
    stars(n) {
      const r = Math.max(0, Math.min(5, Math.round(n || 0)));
      return '<i class="fa-solid fa-star"></i>'.repeat(r) + '<i class="fa-regular fa-star"></i>'.repeat(5 - r);
    },
    shortId: (id) => String(id).slice(0, 8),

    /* Posts */
    posts: () => request('/posts'),
    post: (id) => request(`/posts/${id}`),
    createPost: (p) => request('/posts', { method: 'POST', body: body(p) }),
    updatePost: (id, p) => request(`/posts/${id}`, { method: 'PUT', body: body(p) }),
    deletePost: (id, userId) => request(`/posts/${id}?userId=${userId}`, { method: 'DELETE' }),

    /* Réponses */
    replies: (postId) => request(`/posts/${postId}/replies`),
    addReply: (postId, r) => request(`/posts/${postId}/replies`, { method: 'POST', body: body(r) }),
    deleteReply: (replyId, userId) => request(`/posts/replies/${replyId}?userId=${userId}`, { method: 'DELETE' }),

    /* Avis */
    reviews: (postId) => request(`/posts/${postId}/reviews`),
    average: (postId) => request(`/posts/${postId}/reviews/average`),
    addReview: (postId, r) => request(`/posts/${postId}/reviews`, { method: 'POST', body: body(r) }),

    /* Signalements (admin) */
    reports: (status) => request('/reports' + (status ? '?status=' + status : '')),
    createReport: (r) => request('/reports', { method: 'POST', body: body(r) }),
    setReportStatus: (id, status, adminId) =>
      request(`/reports/${id}/status?status=${status}&adminId=${adminId}`, { method: 'PUT' })
  };
})();
