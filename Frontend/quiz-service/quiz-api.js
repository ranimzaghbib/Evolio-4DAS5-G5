/* ==========================================================
   Accès à quiz-service — utilisé par les pages Quiz.
   Les appels passent par l'API Gateway (port 8090), qui les transmet
   à quiz-service (port 8085) grâce à Eureka.
   Les cours viennent de shared/courses-api.js (course-service).
   ========================================================== */
(function () {
  const API_URL = 'http://localhost:8090/api';

  async function request(path, options = {}) {
    let res;
    try {
      res = await fetch(API_URL + path, { headers: { 'Content-Type': 'application/json' }, ...options });
    } catch (e) {
      throw new Error("Le service des quiz ne répond pas. Lancez la Gateway (port 8090) et quiz-service (port 8085).");
    }
    if (!res.ok) {
      let message = 'Erreur ' + res.status;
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
