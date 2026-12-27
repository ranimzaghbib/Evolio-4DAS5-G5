/* ==========================================================
   enrollment.js — Logique de la page "Mes inscriptions".
   Dépend de enrollment-api.js (EvolioEnrollment) et
   shared/courses-api.js (EvolioCourses) pour les noms de cours.

   Routage par paramètre URL :
     (aucun)        → Vue A : liste des inscriptions
     ?courseId=<UUID|ObjectId> → Vue B : formulaire d'inscription pré-rempli
     ?id=UUID       → Vue C : détail d'une inscription
   ========================================================== */
(function () {
  'use strict';

  const API  = window.EvolioEnrollment;
  const app  = document.getElementById('app');
  const esc  = (s) =>
    String(s == null ? '' : s).replace(/[&<>"']/g, (c) =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])
    );

  app.className = 'en-main';

  /* ----------------------------------------------------------
     Utilitaires de date
  ---------------------------------------------------------- */
  function fmtDate(dt) {
    if (!dt) return '—';
    try {
      return new Date(dt).toLocaleDateString('fr-FR', {
        day: '2-digit', month: 'long', year: 'numeric',
      });
    } catch (e) { return String(dt); }
  }

  function fmtDateTime(dt) {
    if (!dt) return '—';
    try {
      return new Date(dt).toLocaleString('fr-FR', {
        day: '2-digit', month: '2-digit', year: 'numeric',
        hour: '2-digit', minute: '2-digit',
      });
    } catch (e) { return String(dt); }
  }

  /* ----------------------------------------------------------
     Utilitaires de statut
  ---------------------------------------------------------- */
  const STATUS_LABEL = { ACTIVE: 'En cours', COMPLETED: 'Terminé', CANCELLED: 'Annulé' };
  const STATUS_CLASS = { ACTIVE: 'active',   COMPLETED: 'done',    CANCELLED: 'cancelled' };
  const STATUS_ICON  = { ACTIVE: 'fa-circle-play', COMPLETED: 'fa-circle-check', CANCELLED: 'fa-circle-xmark' };

  function pillHtml(status) {
    const cl  = STATUS_CLASS[status] || 'active';
    const lbl = STATUS_LABEL[status] || status;
    const ico = STATUS_ICON[status]  || 'fa-circle';
    return `<span class="en-pill ${cl}"><i class="fa-solid ${ico}"></i> ${esc(lbl)}</span>`;
  }

  /* ----------------------------------------------------------
     Tone cyclique (0=mint/teal, 1=coral, 2=lavender)
  ---------------------------------------------------------- */
  const COVER_ICONS = ['fa-graduation-cap', 'fa-book-open', 'fa-lightbulb'];
  const tone = (i) => i % 3;

  /* ----------------------------------------------------------
     Toast de retour
  ---------------------------------------------------------- */
  let toastTimer = null;
  function showToast(msg, type = 'success') {
    let t = document.getElementById('en-toast');
    if (!t) {
      t = document.createElement('div');
      t.id = 'en-toast';
      t.className = 'en-toast';
      document.body.appendChild(t);
    }
    t.className = 'en-toast ' + type;
    t.textContent = msg;
    t.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { t.hidden = true; }, 3500);
  }

  /* ----------------------------------------------------------
     Bannière service indisponible
  ---------------------------------------------------------- */
  function serviceBannerHtml(err) {
    return `<div class="en-banner">
      <i class="fa-solid fa-triangle-exclamation"></i>
      <span>${esc(err && err.message ? err.message :
        'Le service Enrollment est inaccessible. Vérifiez que Gateway (port 8090) est démarré.')}</span>
    </div>`;
  }

  /* ----------------------------------------------------------
     Squelettes de chargement
  ---------------------------------------------------------- */
  function skelsHtml(n) {
    return Array(n).fill('<div class="en-skel"></div>').join('');
  }

  /* ==========================================================
     ÉCRAN DE SAISIE DU learnerId (si absent ou invalide)
  ========================================================== */
  function renderIdScreen(onConfirm) {
    app.innerHTML = `
      <div class="en-id-panel reveal">
        <div class="en-id-icon"><i class="fa-solid fa-user-circle"></i></div>
        <h2>Identifiez-vous</h2>
        <p>Entrez votre identifiant apprenant (UUID) pour accéder à vos inscriptions.
           Il sera mémorisé localement pour vos prochaines visites.</p>
        <div class="en-field" style="margin-bottom:18px;">
          <label for="en-learner-input">Votre identifiant apprenant (UUID)</label>
          <input id="en-learner-input" class="en-input" type="text"
            placeholder="ex. aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
            autocomplete="off" spellcheck="false">
          <span class="en-hint">Format : 8-4-4-4-12 caractères hexadécimaux</span>
        </div>
        <div id="en-id-error" class="en-banner" style="display:none;margin-bottom:16px;"></div>
        <button id="en-id-confirm" class="btn btn-primary" style="width:100%">
          Accéder <i class="fa-solid fa-arrow-right"></i>
        </button>
      </div>`;

    window.EvolioReveal.observe(app);

    const input = document.getElementById('en-learner-input');
    const errorEl = document.getElementById('en-id-error');
    const btn = document.getElementById('en-id-confirm');

    function attempt() {
      const val = input.value.trim();
      if (!API.isValidUUID(val)) {
        input.classList.add('error');
        errorEl.style.display = 'flex';
        errorEl.innerHTML = `<i class="fa-solid fa-circle-exclamation"></i>
          <span>L'identifiant saisi n'est pas un UUID valide. Exemple : <code>aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa</code></span>`;
        input.focus();
        return;
      }
      input.classList.remove('error');
      errorEl.style.display = 'none';
      API.saveLearnerId(val);
      onConfirm(val);
    }

    btn.addEventListener('click', attempt);
    input.addEventListener('keydown', (e) => { if (e.key === 'Enter') attempt(); });
  }

  /* ==========================================================
     VUE A — LISTE DES INSCRIPTIONS
  ========================================================== */
  async function renderList() {
    document.title = 'Mes inscriptions — Evolio';

    const learnerId = API.readLearnerId();
    if (!learnerId || !API.isValidUUID(learnerId)) {
      renderIdScreen((id) => renderList());
      return;
    }

    app.innerHTML = `
      <div class="en-head">
        <div>
          <div class="eyebrow"><i class="fa-solid fa-graduation-cap"></i> Mon espace</div>
          <h1>Mes <span>inscriptions.</span></h1>
          <p>Retrouvez toutes vos formations et suivez votre progression.</p>
        </div>
        <div style="display:flex;gap:12px;flex-wrap:wrap;align-items:center;">
          <button id="en-change-id" class="btn btn-light" title="Changer d'identifiant">
            <i class="fa-solid fa-user"></i> ${esc(learnerId.slice(0, 8))}…
          </button>
          <a href="index.html?courseId=" class="btn btn-primary">
            <i class="fa-solid fa-plus"></i> Nouvelle inscription
          </a>
        </div>
      </div>
      <div id="en-list-banner"></div>
      <div class="en-grid" id="en-grid">${skelsHtml(3)}</div>`;

    document.getElementById('en-change-id').addEventListener('click', () => {
      API.clearLearnerId();
      renderList();
    });

    let enrollments;
    try {
      enrollments = await API.getEnrollments(learnerId);
    } catch (err) {
      document.getElementById('en-list-banner').innerHTML = serviceBannerHtml(err);
      document.getElementById('en-grid').innerHTML = '';
      return;
    }

    const grid = document.getElementById('en-grid');

    if (!Array.isArray(enrollments) || !enrollments.length) {
      grid.outerHTML = `<div class="en-empty" id="en-grid">
        <i class="fa-solid fa-graduation-cap"></i>
        <h3>Aucune inscription pour le moment</h3>
        <p>Inscrivez-vous à un cours pour commencer votre parcours.</p>
        <p style="margin-top:20px">
          <a class="btn btn-primary" href="index.html?courseId=">
            <i class="fa-solid fa-plus"></i> S'inscrire à un cours
          </a>
        </p>
      </div>`;
      return;
    }

    grid.innerHTML = enrollments.map((e, i) => {
      const t = tone(i);
      const ico = COVER_ICONS[t];
      const pct = e.completionPercentage ?? 0;
      return `
        <article class="en-card reveal">
          <div class="en-cover tone-${t}"><i class="fa-solid ${ico}"></i></div>
          <div class="en-body">
            <h3>${esc(e.courseTitle || 'Cours sans titre')}</h3>
            ${pillHtml(e.status)}
            <div class="en-progress-wrap">
              <div class="en-progress-info">
                <span>Progression</span>
                <span>${pct} %</span>
              </div>
              <div class="en-bar"><div class="en-bar-fill" style="width:${pct}%"></div></div>
            </div>
            <a class="btn btn-primary" href="index.html?id=${encodeURIComponent(e.id)}"
               style="margin-top:auto;">
              Voir le détail <i class="fa-solid fa-arrow-right"></i>
            </a>
          </div>
        </article>`;
    }).join('');

    window.EvolioReveal.observe(grid);
  }

  /* ==========================================================
     VUE B — FORMULAIRE D'INSCRIPTION
  ========================================================== */
  async function renderForm(prefilledCourseId) {
    document.title = 'Nouvelle inscription — Evolio';

    const learnerId = API.readLearnerId();
    if (!learnerId || !API.isValidUUID(learnerId)) {
      renderIdScreen((id) => renderForm(prefilledCourseId));
      return;
    }

    /* courseId pré-rempli si transmis par l'URL ?courseId= */
    const hasCourseId = prefilledCourseId && (API.isValidUUID(prefilledCourseId) || API.isValidCourseId(prefilledCourseId));

    app.innerHTML = `
      <a class="en-back" href="index.html">
        <i class="fa-solid fa-arrow-left"></i> Retour à mes inscriptions
      </a>
      <div class="en-panel reveal">
        <h2>S'inscrire à un cours</h2>
        <p>Renseignez l'identifiant du cours et, si vous disposez d'un coupon, son code.</p>

        <!-- Sélection rapide : cours chargés depuis Course Service -->
        <div class="en-course-picker">
          <span class="en-course-picker-label">Choisir un cours disponible :</span>
          <div class="en-course-picker-cards" id="en-picker-cards">
            <div class="en-skel" style="height:64px;border-radius:12px;"></div>
            <div class="en-skel" style="height:64px;border-radius:12px;"></div>
          </div>
          <span class="en-hint" style="margin-top:4px;">
            Cliquez sur un cours pour remplir le champ, ou saisissez directement un identifiant ci-dessous.
          </span>
        </div>

        <div class="en-form-grid">
          <div class="en-field">
            <label for="en-course-id">Identifiant du cours <span style="color:var(--coral-ink)">*</span></label>
            <input id="en-course-id" class="en-input" type="text"
              placeholder="ex. 6b3031485f382e7b248c5740"
              value="${esc(hasCourseId ? prefilledCourseId : '')}"
              ${hasCourseId ? 'readonly' : ''}
              autocomplete="off" spellcheck="false">
            ${hasCourseId
              ? `<span class="en-hint"><i class="fa-solid fa-lock" style="color:var(--teal);"></i>
                   Pré-rempli depuis la fiche cours.</span>`
              : `<span class="en-hint">Sélectionnez un cours ci-dessus ou collez son identifiant (ObjectId MongoDB ou UUID).</span>`
            }
          </div>
          <div class="en-field">
            <label for="en-coupon">Code coupon (optionnel)</label>
            <input id="en-coupon" class="en-input" type="text"
              placeholder="ex. PROMO2026"
              autocomplete="off" spellcheck="false">
            <span class="en-hint">Laissez vide si vous n'avez pas de coupon.</span>
          </div>
          <div class="en-field">
            <label>Votre identifiant apprenant</label>
            <input class="en-input" type="text" value="${esc(learnerId)}" disabled>
            <span class="en-hint">
              <a href="#" id="en-change-id-form" style="color:var(--teal);font-weight:700;">Changer d'identifiant</a>
            </span>
          </div>
        </div>
        <div class="en-form-actions">
          <button id="en-submit" class="btn btn-primary">
            <i class="fa-solid fa-graduation-cap"></i> S'inscrire
          </button>
          <a href="index.html" class="btn btn-light">Annuler</a>
        </div>
        <div id="en-form-msg" style="display:none;"></div>
      </div>`;

    window.EvolioReveal.observe(app);

    /* --- Sélection rapide : charger les vrais cours depuis Course Service --- */
    if (!hasCourseId) {
      const courseInput = document.getElementById('en-course-id');
      const pickerCards = document.getElementById('en-picker-cards');
      const ICONS_PICKER = ['fa-graduation-cap', 'fa-code', 'fa-globe', 'fa-lightbulb', 'fa-chart-line'];

      window.EvolioCourses.load().then(({ courses, demo }) => {
        if (!courses.length) {
          pickerCards.innerHTML = `<span class="en-hint">Aucun cours disponible pour le moment.</span>`;
          return;
        }
        pickerCards.innerHTML = courses.map((c, i) => {
          const t = i % 3;
          const icoClass = ICONS_PICKER[i % ICONS_PICKER.length];
          const isFree = !c.price || parseFloat(c.price) === 0;
          const priceLabel = isFree
            ? `<span class="en-course-card-price free">Gratuit</span>`
            : `<span class="en-course-card-price paid">${parseFloat(c.price).toFixed(2).replace('.', ',')} DT</span>`;
          return `<button type="button" class="en-course-card" data-uuid="${esc(c.id)}">
            <span class="en-course-card-icon tone-${t}"><i class="fa-solid ${icoClass}"></i></span>
            <span class="en-course-card-info">
              <strong>${esc(c.title)}</strong>
              ${priceLabel}
            </span>
          </button>`;
        }).join('');

        pickerCards.querySelectorAll('.en-course-card').forEach((card) => {
          card.addEventListener('click', () => {
            courseInput.value = card.dataset.uuid;
            courseInput.classList.remove('error');
            pickerCards.querySelectorAll('.en-course-card').forEach((c) => c.classList.remove('is-selected'));
            card.classList.add('is-selected');
          });
        });
      }).catch(() => {
        pickerCards.innerHTML = `<span class="en-hint">Impossible de charger les cours (Course Service indisponible).</span>`;
      });
    }

    document.getElementById('en-change-id-form').addEventListener('click', (ev) => {
      ev.preventDefault();
      API.clearLearnerId();
      renderForm(prefilledCourseId);
    });

    document.getElementById('en-submit').addEventListener('click', () => submitForm(learnerId));

    function showMsg(html, cls) {
      const el = document.getElementById('en-form-msg');
      el.className = 'en-form-msg ' + cls;
      el.innerHTML = html;
      el.style.display = 'flex';
      el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    async function submitForm(lId) {
      const courseId   = document.getElementById('en-course-id').value.trim();
      const couponCode = document.getElementById('en-coupon').value.trim();
      const btn        = document.getElementById('en-submit');

      /* Validation côté client : UUID RFC 4122 OU ObjectId MongoDB (24 hex) */
      const courseInput = document.getElementById('en-course-id');
      if (!API.isValidCourseId(courseId)) {
        courseInput.classList.add('error');
        courseInput.focus();
        showMsg(`<i class="fa-solid fa-circle-exclamation"></i>
          <span>L'identifiant du cours est invalide. Il doit s'agir d'un ObjectId MongoDB (24 caractères hexadécimaux) ou d'un UUID.</span>`, 'error');
        return;
      }
      courseInput.classList.remove('error');

      btn.disabled = true;
      btn.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin"></i> Inscription en cours…';

      try {
        const result = await API.createEnrollment(lId, courseId, couponCode || null);
        /* 201 Created */
        showMsg(`<i class="fa-solid fa-circle-check"></i>
          <span>Inscription réussie ! Redirection vers votre suivi…</span>`, 'success');
        setTimeout(() => {
          window.location.href = 'index.html?id=' + encodeURIComponent(result.id);
        }, 1200);
      } catch (err) {
        btn.disabled = false;
        btn.innerHTML = '<i class="fa-solid fa-graduation-cap"></i> S\'inscrire';

        if (err.httpStatus === 0) {
          showMsg(`<i class="fa-solid fa-wifi"></i> <span>${esc(err.message)}</span>`, 'error');
        } else if (err.httpStatus === 400) {
          /* Erreurs métier : coupon inapplicable, coupon expiré, quota épuisé, etc. */
          showMsg(`<i class="fa-solid fa-tag"></i>
            <span>${esc(err.message || 'Requête invalide.')}</span>`, 'error');
        } else if (err.httpStatus === 402) {
          showMsg(`<i class="fa-solid fa-credit-card"></i>
            <span>Paiement refusé par la simulation. Réessayez ou vérifiez votre coupon.</span>`, 'payment');
        } else if (err.httpStatus === 409) {
          showMsg(`<i class="fa-solid fa-circle-xmark"></i>
            <span>Vous êtes déjà inscrit à ce cours (inscription ACTIVE ou COMPLÉTÉE existante).
            <a href="index.html">Voir mes inscriptions →</a></span>`, 'conflict');
        } else if (err.httpStatus === 404) {
          showMsg(`<i class="fa-solid fa-circle-question"></i>
            <span>${esc(err.message || 'Cours introuvable. Vérifiez l\'UUID saisi.')}</span>`, 'error');
        } else {
          showMsg(`<i class="fa-solid fa-triangle-exclamation"></i>
            <span>${esc(err.message || 'Une erreur est survenue.')}</span>`, 'error');
        }
      }
    }
  }

  /* ==========================================================
     VUE C — DÉTAIL D'UNE INSCRIPTION
  ========================================================== */
  async function renderDetail(enrollmentId) {
    document.title = 'Détail inscription — Evolio';

    const learnerId = API.readLearnerId();
    if (!learnerId || !API.isValidUUID(learnerId)) {
      renderIdScreen((id) => renderDetail(enrollmentId));
      return;
    }

    /* Squelettes pendant le chargement */
    app.innerHTML = `
      <a class="en-back" href="index.html">
        <i class="fa-solid fa-arrow-left"></i> Mes inscriptions
      </a>
      <div style="display:grid;gap:20px;">
        <div class="en-skel" style="height:200px;"></div>
        <div class="en-skel" style="height:160px;"></div>
      </div>`;

    /* Chargement en parallèle : détail + paiements */
    let enrollment, payments;
    try {
      [enrollment, payments] = await Promise.all([
        API.getEnrollment(enrollmentId),
        API.getPayments(learnerId),
      ]);
    } catch (err) {
      app.innerHTML = `
        <a class="en-back" href="index.html">
          <i class="fa-solid fa-arrow-left"></i> Mes inscriptions
        </a>
        ${serviceBannerHtml(err)}`;
      return;
    }

    if (!enrollment) {
      app.innerHTML = `
        <a class="en-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Mes inscriptions</a>
        <div class="en-empty">
          <i class="fa-solid fa-circle-question"></i>
          <h3>Inscription introuvable</h3>
          <p>Cette inscription n'existe pas ou n'est plus disponible.</p>
        </div>`;
      return;
    }

    document.title = esc(enrollment.courseTitle || 'Inscription') + ' — Evolio';

    const isActive    = enrollment.status === 'ACTIVE';
    const isCompleted = enrollment.status === 'COMPLETED';
    const statusCl    = STATUS_CLASS[enrollment.status] || 'active';
    const pct         = enrollment.completionPercentage ?? 0;

    /* ----- Tri des paiements -----------------------------------
       SUCCESS liés à cette inscription   → paymentSuccess[]
       FAILED  liés à ce cours (enrollmentId null) → paymentFailed[]
       Les deux listes sont affichées séparément.
    ---------------------------------------------------------- */
    const allPayments    = Array.isArray(payments) ? payments : [];
    const paymentSuccess = allPayments.filter(
      (p) => p.status === 'SUCCESS' && p.enrollmentId === enrollmentId
    );
    const paymentFailed  = allPayments.filter(
      (p) => p.status === 'FAILED' && p.enrollmentId == null &&
             p.courseId === enrollment.courseId
    );

    /* ----- Rendu HTML ---------------------------------------- */
    app.innerHTML = `
      <a class="en-back" href="index.html">
        <i class="fa-solid fa-arrow-left"></i> Mes inscriptions
      </a>

      <!-- HERO -->
      <header class="en-hero">
        <div class="en-hero-tags">
          <span class="en-hero-tag ${statusCl}">
            <i class="fa-solid ${STATUS_ICON[enrollment.status] || 'fa-circle'}"></i>
            ${esc(STATUS_LABEL[enrollment.status] || enrollment.status)}
          </span>
          <span class="en-hero-tag">
            <i class="fa-solid fa-graduation-cap"></i> Inscription
          </span>
        </div>
        <h1>${esc(enrollment.courseTitle || 'Cours sans titre')}</h1>
        <div class="en-hero-meta">
          <span><i class="fa-solid fa-calendar-plus"></i> Inscrit le ${fmtDate(enrollment.enrolledAt)}</span>
          ${isCompleted && enrollment.completedAt
            ? `<span><i class="fa-solid fa-trophy"></i> Terminé le ${fmtDate(enrollment.completedAt)}</span>`
            : ''}
          ${enrollment.status === 'CANCELLED' && enrollment.cancelledAt
            ? `<span><i class="fa-solid fa-circle-xmark"></i> Annulé le ${fmtDate(enrollment.cancelledAt)}</span>`
            : ''}
        </div>
      </header>

      <!-- LAYOUT PRINCIPAL -->
      <div class="en-layout">
        <div>
          <!-- PROGRESSION -->
          ${(isActive || isCompleted)
            ? `<section class="en-progress-section reveal">
                <h2><i class="fa-solid fa-chart-line" style="color:var(--teal);margin-right:10px;"></i>Progression</h2>
                <div class="en-progress-pct" id="en-pct-display">${pct}%</div>
                <div class="en-progress-label">${pct === 100 ? 'Cours terminé !' : 'de progression'}</div>
                <div class="en-progress-big">
                  <div class="en-progress-big-fill" id="en-pct-bar" style="width:${pct}%"></div>
                </div>
                ${isActive
                  ? `<form class="en-progress-form" id="en-prog-form" novalidate>
                      <label for="en-range-input">Mettre à jour :</label>
                      <input id="en-range-input" class="en-range" type="range"
                        min="0" max="100" step="1" value="${pct}" aria-label="Pourcentage de progression">
                      <span class="en-range-value" id="en-range-val">${pct}%</span>
                      <button type="submit" class="btn btn-primary" style="padding:11px 20px;">
                        <i class="fa-solid fa-floppy-disk"></i> Enregistrer
                      </button>
                    </form>
                    <div id="en-prog-msg" style="display:none;"></div>`
                  : ''
                }
              </section>`
            : ''
          }

          <!-- PAIEMENTS SUCCESS liés à cette inscription -->
          ${paymentSuccess.length
            ? `<section class="en-payments-section reveal">
                <h2><i class="fa-solid fa-receipt" style="color:var(--teal);margin-right:10px;"></i>Paiement</h2>
                ${paymentTableHtml(paymentSuccess)}
              </section>`
            : ''
          }

          <!-- TENTATIVES FAILED liées à ce cours -->
          ${paymentFailed.length
            ? `<section class="en-payments-section reveal">
                <h2 style="padding:24px 24px 0;">
                  <i class="fa-solid fa-clock-rotate-left" style="color:var(--coral-ink);margin-right:10px;"></i>
                  Tentatives de paiement échouées
                </h2>
                <p class="en-failed-note">
                  Ces tentatives correspondent à des simulations de paiement
                  qui n'ont pas abouti pour ce cours. Aucune inscription n'a
                  été créée lors de ces tentatives.
                </p>
                ${paymentTableHtml(paymentFailed)}
              </section>`
            : ''
          }
        </div>

        <!-- SIDEBAR -->
        <aside class="en-side reveal">
          <h3>En un coup d'œil</h3>
          <div class="en-facts">
            <div class="en-fact">
              <i class="fa-solid fa-id-card"></i>
              <span><small>ID inscription</small><strong title="${esc(enrollment.id)}">${esc(enrollment.id.slice(0, 8))}…</strong></span>
            </div>
            <div class="en-fact">
              <i class="fa-solid fa-layer-group"></i>
              <span><small>Statut</small><strong>${esc(STATUS_LABEL[enrollment.status] || enrollment.status)}</strong></span>
            </div>
            <div class="en-fact">
              <i class="fa-solid fa-gauge-high"></i>
              <span><small>Progression</small><strong>${pct} %</strong></span>
            </div>
            ${enrollment.lastLessonId
              ? `<div class="en-fact">
                  <i class="fa-solid fa-bookmark"></i>
                  <span>
                    <small>Dernière leçon</small>
                    <strong title="${esc(enrollment.lastLessonId)}">${esc(enrollment.lastLessonId.slice(0, 8))}…</strong>
                  </span>
                </div>`
              : ''
            }
          </div>
          <div class="en-side-actions">
            <a class="btn btn-light" href="../course-service/index.html?id=${encodeURIComponent(enrollment.courseId)}">
              <i class="fa-solid fa-book-open"></i> Voir le cours
            </a>
            ${isActive
              ? `<button class="btn btn-danger" id="en-cancel-btn" type="button">
                  <i class="fa-solid fa-circle-xmark"></i> Annuler l'inscription
                </button>
                <div id="en-confirm-box" style="display:none;" class="en-confirm">
                  <p>Confirmer l'annulation ? Cette action ne peut pas être annulée.</p>
                  <div class="en-confirm-actions">
                    <button id="en-confirm-yes" class="btn btn-danger" style="flex:1;">
                      <i class="fa-solid fa-circle-xmark"></i> Confirmer
                    </button>
                    <button id="en-confirm-no" class="btn btn-light" style="flex:1;">Annuler</button>
                  </div>
                </div>`
              : ''
            }
          </div>
        </aside>
      </div>`;

    window.EvolioReveal.observe(app);

    /* ----- Interactions progression (seulement si ACTIVE) --- */
    if (isActive) {
      const rangeInput = document.getElementById('en-range-input');
      const rangeVal   = document.getElementById('en-range-val');
      const progForm   = document.getElementById('en-prog-form');
      const progMsg    = document.getElementById('en-prog-msg');

      rangeInput.addEventListener('input', () => {
        const v = rangeInput.value;
        rangeVal.textContent = v + '%';
        document.getElementById('en-pct-display').textContent = v + '%';
        document.getElementById('en-pct-bar').style.width = v + '%';
      });

      progForm.addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const pctNew = parseInt(rangeInput.value, 10);
        const btn = progForm.querySelector('button[type=submit]');
        btn.disabled = true;
        btn.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin"></i>';
        progMsg.style.display = 'none';

        try {
          await API.updateProgress(enrollmentId, pctNew);
          if (pctNew === 100) {
            showToast('Félicitations ! Vous avez terminé ce cours. 🎉', 'success');
            setTimeout(() => renderDetail(enrollmentId), 1000);
          } else {
            progMsg.className = 'en-form-msg success';
            progMsg.innerHTML = `<i class="fa-solid fa-circle-check"></i>
              <span>Progression mise à jour : ${pctNew} %</span>`;
            progMsg.style.display = 'flex';
            btn.disabled = false;
            btn.innerHTML = '<i class="fa-solid fa-floppy-disk"></i> Enregistrer';
          }
        } catch (err) {
          btn.disabled = false;
          btn.innerHTML = '<i class="fa-solid fa-floppy-disk"></i> Enregistrer';
          progMsg.className = 'en-form-msg error';
          progMsg.innerHTML = `<i class="fa-solid fa-triangle-exclamation"></i>
            <span>${esc(err.message || 'Erreur lors de la mise à jour.')}</span>`;
          progMsg.style.display = 'flex';
        }
      });

      /* ----- Annulation ------------------------------------- */
      const cancelBtn    = document.getElementById('en-cancel-btn');
      const confirmBox   = document.getElementById('en-confirm-box');
      const confirmYes   = document.getElementById('en-confirm-yes');
      const confirmNo    = document.getElementById('en-confirm-no');

      cancelBtn.addEventListener('click', () => {
        confirmBox.style.display = 'block';
        cancelBtn.style.display = 'none';
        confirmBox.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      });
      confirmNo.addEventListener('click', () => {
        confirmBox.style.display = 'none';
        cancelBtn.style.display = '';
      });
      confirmYes.addEventListener('click', async () => {
        confirmYes.disabled = true;
        confirmYes.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin"></i> Annulation…';
        try {
          await API.cancelEnrollment(enrollmentId);
          showToast('Inscription annulée.', 'success');
          setTimeout(() => { window.location.href = 'index.html'; }, 1200);
        } catch (err) {
          confirmYes.disabled = false;
          confirmYes.innerHTML = '<i class="fa-solid fa-circle-xmark"></i> Confirmer';
          confirmBox.innerHTML += `<div class="en-banner" style="margin-top:10px;">
            <i class="fa-solid fa-triangle-exclamation"></i>
            <span>${esc(err.message || 'Impossible d\'annuler.')}</span>
          </div>`;
        }
      });
    }
  }

  /* ----------------------------------------------------------
     Tableau de paiements (HTML réutilisable)
  ---------------------------------------------------------- */
  function paymentTableHtml(list) {
    if (!list.length) return '';
    const rows = list.map((p) => {
      const isOk = p.status === 'SUCCESS';
      return `<tr>
        <td><span class="en-pay-pill ${isOk ? 'ok' : 'ko'}">
          <i class="fa-solid ${isOk ? 'fa-circle-check' : 'fa-circle-xmark'}"></i>
          ${isOk ? 'Succès' : 'Échoué'}
        </span></td>
        <td><span class="en-amount">${esc(p.originalAmount != null ? p.originalAmount + ' DT' : '—')}</span></td>
        <td><span class="en-amount">${p.discountAmount && parseFloat(p.discountAmount) > 0
          ? `−${esc(p.discountAmount)} DT` : '—'}</span></td>
        <td><span class="en-amount final">${esc(p.finalAmount != null ? p.finalAmount + ' DT' : '—')}</span></td>
        <td>${p.couponCode
          ? `<span class="en-coupon"><i class="fa-solid fa-tag"></i> ${esc(p.couponCode)}</span>`
          : '<span style="color:var(--muted);font-size:12px;">—</span>'}</td>
        <td style="color:var(--muted);font-size:13px;">${esc(fmtDateTime(p.simulatedAt))}</td>
      </tr>`;
    }).join('');

    return `<div class="en-table-wrap">
      <table class="en-table">
        <thead>
          <tr>
            <th>Statut</th>
            <th>Montant</th>
            <th>Réduction</th>
            <th>Total payé</th>
            <th>Coupon</th>
            <th>Date</th>
          </tr>
        </thead>
        <tbody>${rows}</tbody>
      </table>
    </div>`;
  }

  /* ==========================================================
     ROUTAGE — point d'entrée
  ========================================================== */
  const params   = new URLSearchParams(location.search);
  const detailId = params.get('id');
  const courseId = params.get('courseId');

  if (detailId) {
    renderDetail(detailId);
  } else if (courseId !== null) {
    /* ?courseId= présent (même vide) → formulaire */
    renderForm(courseId);
  } else {
    renderList();
  }
})();
