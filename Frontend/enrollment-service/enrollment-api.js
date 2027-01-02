/* ==========================================================
   enrollment-api.js — Accès à enrollment-service via Gateway.
   Toutes les requêtes passent par : http://localhost:8090/enrollments/api
   Ne jamais appeler le port 8084 directement.

   Gestion de l'identité apprenant :
     - UUID stocké dans localStorage sous la clé 'evolio.learnerId'.
     - Distinct de 'evolio.studentId' (quiz-service, entier).
     - Validé côté client avant persistance.
   ========================================================== */
(function () {
  const API_URL = 'http://localhost:8090/enrollments/api';

  /* ----------------------------------------------------------
     Utilitaire de validation d'identifiant de cours.
     Accepte :
       - UUID RFC 4122  : 8-4-4-4-12 hex (ex. aaaaaaaa-…)
       - ObjectId MongoDB : 24 caractères hex (ex. 6b3031485f382e7b248c5740)
  ---------------------------------------------------------- */
  function isValidUUID(s) {
    const v = String(s || '');
    return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(v);
  }

  function isValidCourseId(s) {
    const v = String(s || '');
    // UUID RFC 4122
    if (/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(v)) return true;
    // ObjectId MongoDB (24 hex)
    if (/^[0-9a-f]{24}$/i.test(v)) return true;
    return false;
  }

  /* ----------------------------------------------------------
     Identité apprenant — localStorage 'evolio.learnerId'
  ---------------------------------------------------------- */
  function readLearnerId() {
    try { return localStorage.getItem('evolio.learnerId') || null; } catch (e) { return null; }
  }

  function saveLearnerId(id) {
    try { localStorage.setItem('evolio.learnerId', String(id)); } catch (e) { /* stockage indisponible */ }
  }

  function clearLearnerId() {
    try { localStorage.removeItem('evolio.learnerId'); } catch (e) { /* rien */ }
  }

  /* ----------------------------------------------------------
     Requête HTTP de base
     Lève une Error avec { httpStatus, message, raw }
     afin que les appelants puissent distinguer les codes
     métier (402, 409) des erreurs réseau.

     Le jeton Keycloak est injecté automatiquement si l'utilisateur
     est connecté (window.EvolioAuth chargé par navbar.js).
     Si l'utilisateur n'est pas connecté, la requête part sans
     Authorization — la Gateway renverra 401 sur les routes protégées.
  ---------------------------------------------------------- */
  async function request(path, options = {}) {
    /* Jeton Keycloak : tenté silencieusement, jamais bloquant */
    let authHeader = {};
    try {
      if (window.EvolioAuth && window.EvolioAuth.mayBeConnected()) {
        const tok = await window.EvolioAuth.token();
        if (tok) authHeader = { Authorization: 'Bearer ' + tok };
      }
    } catch (e) { /* non connecté ou Keycloak indisponible : on continue sans jeton */ }

    let res;
    try {
      res = await fetch(API_URL + path, {
        headers: { 'Content-Type': 'application/json', ...authHeader },
        ...options,
      });
    } catch (networkErr) {
      const err = new Error(
        'Le service Enrollment ne répond pas. Vérifiez que Gateway (port 8090) et ' +
        'enrollment-service (port 8084) sont démarrés.'
      );
      err.httpStatus = 0;
      throw err;
    }

    if (res.status === 204) return null; /* DELETE réussi */

    let body = null;
    try { body = await res.json(); } catch (e) { /* corps vide */ }

    if (!res.ok) {
      const message =
        (body && body.message) ? body.message :
        (body && body.error)   ? body.error   :
        'Erreur ' + res.status;
      const err = new Error(message);
      err.httpStatus = res.status;
      err.raw = body;
      throw err;
    }
    return body;
  }

  const json = (method, body) => ({ method, body: JSON.stringify(body) });

  /* ----------------------------------------------------------
     API Inscriptions
  ---------------------------------------------------------- */

  /**
   * GET /api/enrollments?learnerId={uuid}[&status={status}]
   * Retourne un tableau de EnrollmentSummaryResponse.
   */
  function getEnrollments(learnerId, status) {
    const params = new URLSearchParams({ learnerId });
    if (status) params.set('status', status);
    return request('/enrollments?' + params.toString());
  }

  /**
   * GET /api/enrollments/{id}
   * Retourne un EnrollmentResponse complet.
   */
  function getEnrollment(id) {
    return request('/enrollments/' + encodeURIComponent(id));
  }

  /**
   * POST /api/enrollments
   * Corps : { learnerId, courseId, couponCode? }
   * Retourne un EnrollmentResponse (201).
   * Codes d'erreur attendus : 400, 402, 404, 409.
   */
  function createEnrollment(learnerId, courseId, couponCode) {
    const body = { learnerId, courseId };
    if (couponCode && couponCode.trim()) body.couponCode = couponCode.trim().toUpperCase();
    return request('/enrollments', json('POST', body));
  }

  /**
   * DELETE /api/enrollments/{id}
   * Retourne null (204).
   * Codes d'erreur : 404, 409 (déjà annulée / terminée).
   */
  function cancelEnrollment(id) {
    return request('/enrollments/' + encodeURIComponent(id), { method: 'DELETE' });
  }

  /**
   * GET /api/enrollments/{id}/progress
   * Retourne un ProgressResponse.
   */
  function getProgress(id) {
    return request('/enrollments/' + encodeURIComponent(id) + '/progress');
  }

  /**
   * PUT /api/enrollments/{id}/progress
   * Corps : { completionPercentage: 0–100, lastLessonId? }
   * Retourne un ProgressResponse.
   * Codes d'erreur : 400, 404, 409 (statut incompatible).
   */
  function updateProgress(id, completionPercentage, lastLessonId) {
    const body = { completionPercentage };
    if (lastLessonId) body.lastLessonId = lastLessonId;
    return request('/enrollments/' + encodeURIComponent(id) + '/progress', json('PUT', body));
  }

  /* ----------------------------------------------------------
     API Paiements
  ---------------------------------------------------------- */

  /**
   * GET /api/payments?learnerId={uuid}
   * Retourne un tableau de PaymentResponse trié par simulatedAt décroissant.
   * Inclut SUCCESS (enrollmentId non nul) et FAILED (enrollmentId nul).
   */
  function getPayments(learnerId) {
    return request('/payments?' + new URLSearchParams({ learnerId }).toString());
  }

  /* ----------------------------------------------------------
     Export global
  ---------------------------------------------------------- */
  window.EvolioEnrollment = {
    API_URL,
    isValidUUID,
    isValidCourseId,
    readLearnerId,
    saveLearnerId,
    clearLearnerId,
    getEnrollments,
    getEnrollment,
    createEnrollment,
    cancelEnrollment,
    getProgress,
    updateProgress,
    getPayments,
  };
})();
