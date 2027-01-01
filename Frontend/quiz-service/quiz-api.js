/* ==========================================================
   Accès à quiz-service — utilisé par les pages Quiz.
   Les appels passent par l'API Gateway (port 8090, route /quizzes/**), qui les transmet
   à quiz-service (port 8089) grâce à Eureka.
   Les cours viennent de shared/courses-api.js (course-service).
   ========================================================== */
(function () {
  const API_URL = 'http://localhost:8090/quizzes/api'; // Gateway : /quizzes/** -> QUIZ-SERVICE (StripPrefix=1)

  /* Jeton Keycloak de la personne connectée (shared/auth.js).
     La Gateway refuse les appels sans jeton (401). */
  async function authHeader() {
    try {
      return { Authorization: 'Bearer ' + await window.EvolioAuth.token() };
    } catch (e) {
      window.EvolioAuth.login(); // ouvre la fenêtre de connexion Evolio
      throw new Error('Connectez-vous pour accéder aux quiz.');
    }
  }

  async function request(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(await authHeader()) };
    let res;
    try {
      res = await fetch(API_URL + path, { ...options, headers });
    } catch (e) {
      throw new Error("Le service des quiz ne répond pas. Lancez la Gateway (port 8090) et quiz-service (port 8089).");
    }
    if (!res.ok) {
      let message = res.status === 401 ? 'Votre session a expiré. Reconnectez-vous.'
        : res.status === 403 ? "Vous n'avez pas le droit de faire cette action."
        : 'Erreur ' + res.status;
      try {
        const body = await res.json();
        if (body.message) message = body.message;
      } catch (e) { /* corps vide */ }
      throw new Error(message);
    }
    return res.status === 204 ? null : res.json();
  }

  const json = (method, body) => ({ method, body: JSON.stringify(body) });

  /* Identifiant de l'étudiant : saisi sur la page en attendant Keycloak */
  function readStudentId() {
    try { return Number(localStorage.getItem('evolio.studentId')) || 1; } catch (e) { return 1; }
  }
  function saveStudentId(id) {
    try { localStorage.setItem('evolio.studentId', String(id)); } catch (e) { /* stockage indisponible */ }
  }

  window.EvolioQuiz = {
    API_URL,
    list: (courseId) => request('/quizzes' + (courseId ? '?courseId=' + encodeURIComponent(courseId) : '')),
    get: (id) => request('/quizzes/' + id),
    play: (id) => request('/quizzes/' + id + '/play'),
    create: (quiz) => request('/quizzes', json('POST', quiz)),
    update: (id, quiz) => request('/quizzes/' + id, json('PUT', quiz)),
    remove: (id) => request('/quizzes/' + id, { method: 'DELETE' }),
    submit: (id, userId, answers) => request('/quizzes/' + id + '/attempts', json('POST', { userId, answers })),
    attempts: (params) => request('/attempts?' + new URLSearchParams(params)),
    totalPoints: (questions) => (questions || []).reduce((n, q) => n + (q.points || 0), 0),
    readStudentId,
    saveStudentId
  };
})();
