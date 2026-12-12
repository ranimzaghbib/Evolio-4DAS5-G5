/* ==========================================================
   Page "Quiz" (étudiant)
   - sans paramètre      : les cours et leur nombre de quiz
   - ?courseId=<id>      : les quiz du cours, le passage et le résultat
   Données : quiz-service (quiz-api.js) + course-service (courses-api.js)
   ========================================================== */
(function () {
  const Q = window.EvolioQuiz;
  const C = window.EvolioCourses;
  const esc = C.esc;
  const app = document.getElementById('app');
  const ICONS = ['fa-code', 'fa-lightbulb', 'fa-chart-line'];
  const plural = (n, w) => n + ' ' + w + (n > 1 ? 's' : '');

  let timerId = null;
  const NO_COURSE = 'aucun'; // quiz sans cours dans l'URL : ?courseId=aucun

  /* ---------------- utilitaires ---------------- */
  let toastTimer;
  function toast(message, type = '') {
    const el = document.getElementById('toast');
    el.textContent = message;
    el.className = 'qz-toast ' + type;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.hidden = true; }, 4000);
  }

  // L'étudiant est choisi parmi les utilisateurs de UserService (son id est un UUID)
  const studentId = () => (document.getElementById('student-id')?.value || '').trim();

  function studentField() {
    return `<label class="qz-field qz-student">Je suis
      <select id="student-id" class="qz-select"><option value="">Chargement des étudiants…</option></select></label>`;
  }

  async function bindStudentField(onChange) {
    let field = document.getElementById('student-id');
    const saved = Q.readStudentId();
    try {
      const users = await Q.users();
      if (!users.length) throw new Error('aucun étudiant dans UserService');
      field.innerHTML = users.map((u) =>
        `<option value="${esc(u.id)}">${esc((u.prenom || '') + ' ' + (u.nom || ''))} — ${esc(u.email || '')}</option>`).join('');
      field.value = users.some((u) => u.id === saved) ? saved : users[0].id;
    } catch (e) {
      // UserService indisponible : on peut encore saisir l'UUID à la main
      field.outerHTML = `<input id="student-id" class="qz-input" placeholder="UUID de l'étudiant" value="${esc(saved)}"
        title="Liste indisponible (${esc(e.message)})">`;
      field = document.getElementById('student-id');
    }
    Q.saveStudentId(studentId());
    field.addEventListener('change', () => {
      Q.saveStudentId(studentId());
      if (onChange) onChange();
    });
    if (onChange) onChange();
  }

  function errorBanner(message) {
    return `<div class="qz-banner"><i class="fa-solid fa-triangle-exclamation"></i><span>${esc(message)}</span></div>`;
  }

  /* ---------------- LISTE DES COURS ---------------- */
  async function renderCourses() {
    document.title = 'Quiz — Evolio';
    app.innerHTML = `
      <div class="qz-head">
        <div>
          <div class="eyebrow"><i class="fa-solid fa-clipboard-question"></i> Quiz</div>
          <h1>Testez vos <span>connaissances.</span></h1>
          <p>Chaque cours a ses quiz. Choisissez un cours, répondez aux questions et découvrez votre score.</p>
        </div>
        <div style="display:flex;gap:14px;align-items:flex-end;flex-wrap:wrap">
          ${studentField()}
          <a class="btn btn-light" href="formateur.html"><i class="fa-solid fa-chalkboard-user"></i> Espace formateur</a>
        </div>
      </div>
      <div id="banner"></div>
      <div class="qz-grid" id="grid"></div>`;
    bindStudentField();

    const { courses, demo } = await C.load();
    let quizzes = [];
    try {
      quizzes = await Q.list();
    } catch (e) {
      document.getElementById('banner').innerHTML = errorBanner(e.message);
    }
    if (demo) {
      document.getElementById('banner').innerHTML += `<div class="qz-banner info"><i class="fa-solid fa-circle-info"></i>
        <span>Le service des cours est arrêté : les quiz restent disponibles grâce aux informations de cours enregistrées dans chaque quiz.</span></div>`;
    }

    const grid = document.getElementById('grid');
    // Un quiz garde le titre de son cours (courseTitle) : si le cours a été supprimé
    // dans course-service, il s'affiche quand même comme un cours normal.
    const entries = demo ? [] : courses.slice();
    quizzes.filter((q) => (q.questions || []).length && !entries.some((c) => c.id === (q.courseId || NO_COURSE)))
      .forEach((q) => entries.push({
        id: q.courseId || NO_COURSE,
        title: q.courseTitle || 'Autres quiz',
        description: q.courseDescription || '',
        level: q.courseLevel || ''
      }));
    const quizCount = (id) => quizzes.filter((q) => (q.courseId || NO_COURSE) === id && (q.questions || []).length).length;

    if (!entries.length) {
      grid.outerHTML = `<div class="qz-empty"><i class="fa-solid fa-book-open"></i><h3>Aucun cours</h3><p>Les quiz apparaîtront ici avec vos cours.</p></div>`;
      return;
    }
    grid.innerHTML = entries.map((c, i) => {
      const count = quizCount(c.id);
      const t = C.tone(i);
      return `
        <article class="qz-card reveal">
          <span class="qz-card-ico tone-${t}"><i class="fa-solid ${ICONS[t]}"></i></span>
          <h3>${esc(c.title)}</h3>
          <p>${esc(c.description || '')}</p>
          <div class="qz-meta"><span><i class="fa-solid fa-clipboard-question"></i>${plural(count, 'quiz')}</span>${c.level ? `<span><i class="fa-solid fa-signal"></i>${esc(c.level)}</span>` : ''}</div>
          ${count
            ? `<a class="btn btn-primary" href="index.html?courseId=${encodeURIComponent(c.id)}">Voir les quiz <i class="fa-solid fa-arrow-right"></i></a>`
            : `<span class="btn btn-light" aria-disabled="true">Pas encore de quiz</span>`}
        </article>`;
    }).join('');
    window.EvolioReveal.observe(grid);
  }

  /* ---------------- QUIZ D'UN COURS ---------------- */
  async function renderCourse(courseId) {
    clearInterval(timerId);
    const { courses } = await C.load();
    const course = courses.find((c) => String(c.id) === String(courseId));
    let title = course ? course.title : 'Autres quiz';
    document.title = 'Quiz · ' + title + ' — Evolio';

    app.innerHTML = `
      <a class="qz-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Tous les quiz</a>
      <div class="qz-head">
        <div>
          <div class="eyebrow"><i class="fa-solid fa-book-open"></i> ${esc(title)}</div>
          <h1>Les quiz du <span>cours.</span></h1>
          <p>Répondez aux questions avant la fin du temps. Votre score s'affiche dès que vous validez.</p>
        </div>
        ${studentField()}
      </div>
      <div id="banner"></div>
      <div class="qz-grid" id="grid"></div>
      <h2 class="qz-section-title">Mes tentatives</h2>
      <div id="attempts"></div>
      ${course ? `<p style="margin-top:28px"><a class="btn btn-light" href="../course-service/index.html?id=${encodeURIComponent(course.id)}"><i class="fa-solid fa-book-open"></i> Revenir au cours</a></p>` : ''}`;

    let quizzes = [];
    try {
      quizzes = (await Q.list()).filter((q) => (q.questions || []).length
        && (courseId === NO_COURSE ? !q.courseId : q.courseId === courseId));
      if (!course && quizzes[0]?.courseTitle) {
        title = quizzes[0].courseTitle;
        app.querySelector('.eyebrow').lastChild.textContent = ' ' + title;
        document.title = 'Quiz · ' + title + ' — Evolio';
      }
    } catch (e) {
      document.getElementById('banner').innerHTML = errorBanner(e.message);
    }

    const drawAll = async () => {
      let attempts = [];
      try { if (studentId()) attempts = await Q.attempts({ userId: studentId() }); } catch (e) { /* affiché plus haut */ }
      const mine = attempts.filter((a) => quizzes.some((q) => q.id === a.quiz?.id));
      drawQuizzes(quizzes, mine);
      drawAttempts(mine, quizzes);
    };
    await bindStudentField(drawAll);

    document.getElementById('grid').addEventListener('click', (e) => {
      const btn = e.target.closest('[data-play]');
      if (btn) startQuiz(btn.dataset.play, courseId, title);
    });
  }

  function drawQuizzes(quizzes, attempts) {
    const grid = document.getElementById('grid');
    if (!quizzes.length) {
      grid.className = '';
      grid.innerHTML = `<div class="qz-empty"><i class="fa-solid fa-clipboard-question"></i><h3>Pas encore de quiz</h3><p>Le formateur n'a pas encore ajouté de quiz à ce cours.</p></div>`;
      return;
    }
    grid.className = 'qz-grid';
    grid.innerHTML = quizzes.map((q, i) => {
      const t = C.tone(i);
      const tries = attempts.filter((a) => a.quiz?.id === q.id);
      const best = tries.reduce((b, a) => (b == null || a.score > b.score ? a : b), null);
      return `
        <article class="qz-card">
          <span class="qz-card-ico tone-${t}"><i class="fa-solid fa-clipboard-question"></i></span>
          <h3>${esc(q.title)}</h3>
          <div class="qz-meta">
            <span><i class="fa-solid fa-list-check"></i>${plural(q.questions.length, 'question')}</span>
            <span><i class="fa-regular fa-clock"></i>${q.duration ? esc(q.duration) + ' min' : 'Sans limite'}</span>
          </div>
          <p>Réussite à partir de ${esc(q.passingScore ?? 0)} / ${Q.totalPoints(q.questions)} points.</p>
          ${best ? `<span class="qz-best ${best.passed ? 'ok' : 'ko'}">Meilleur score : ${best.score} / ${Q.totalPoints(q.questions)}</span>` : ''}
          <button class="btn btn-primary" type="button" data-play="${q.id}">${tries.length ? 'Repasser le quiz' : 'Commencer'} <i class="fa-solid fa-arrow-right"></i></button>
        </article>`;
    }).join('');
  }

  function drawAttempts(attempts, quizzes) {
    const totalOf = (a) => Q.totalPoints((quizzes.find((q) => q.id === a.quiz?.id) || {}).questions);
    const box = document.getElementById('attempts');
    if (!attempts.length) {
      box.innerHTML = `<p style="color:var(--muted)">Vous n'avez pas encore passé de quiz dans ce cours.</p>`;
      return;
    }
    attempts.sort((a, b) => String(b.date).localeCompare(String(a.date)));
    box.innerHTML = `
      <div class="qz-table-wrap"><table class="qz-table">
        <thead><tr><th>Quiz</th><th>Date</th><th>Score</th><th>Résultat</th></tr></thead>
        <tbody>${attempts.map((a) => `
          <tr>
            <td><strong>${esc(a.quiz?.title)}</strong></td>
            <td>${a.date ? new Date(a.date).toLocaleString('fr-FR') : '—'}</td>
            <td>${a.score} / ${totalOf(a)}</td>
            <td><span class="qz-pill ${a.passed ? 'ok' : 'ko'}">${a.passed ? 'Réussi' : 'Échoué'}</span></td>
          </tr>`).join('')}</tbody>
      </table></div>`;
  }

  /* ---------------- PASSAGE DU QUIZ ---------------- */
  async function startQuiz(quizId, courseId, courseName) {
    if (!studentId()) {
      toast('Choisissez votre nom d\'étudiant', 'error');
      return;
    }
    let quiz;
    try {
      quiz = await Q.play(quizId); // version sans les bonnes réponses
    } catch (e) {
      toast(e.message, 'error');
      return;
    }
    const total = Q.totalPoints(quiz.questions);
    app.innerHTML = `
      <a class="qz-back" href="#" id="quit"><i class="fa-solid fa-arrow-left"></i> Quitter le quiz</a>
      <form class="qz-panel" id="play" novalidate>
        <div class="qz-play-head">
          <div>
            <div class="eyebrow" style="margin-bottom:14px"><i class="fa-solid fa-book-open"></i> ${esc(courseName)}</div>
            <h2>${esc(quiz.title)}</h2>
          </div>
          ${quiz.duration ? `<span class="qz-timer" id="timer"><i class="fa-regular fa-clock"></i><span></span></span>` : ''}
        </div>
        <div class="qz-progress"><span id="bar" style="width:0%"></span></div>
        <p class="qz-progress-txt" id="progress">0 / ${quiz.questions.length} réponses · réussite à partir de ${esc(quiz.passingScore ?? 0)} / ${total} points</p>
        ${quiz.questions.map((q, i) => `
          <div class="qz-question">
            <h4><span class="qz-qnum">${i + 1}</span><span>${esc(q.text)}</span><span class="qz-pts">${plural(q.points ?? 0, 'point')}</span></h4>
            <div class="qz-options">
              ${q.options.map((o) => `
                <label class="qz-option"><input type="radio" name="q-${q.id}" value="${o.id}"> ${esc(o.text)}</label>`).join('')}
            </div>
          </div>`).join('')}
        <div class="qz-actions">
          <button class="btn btn-primary" type="submit"><i class="fa-solid fa-paper-plane"></i> Valider mes réponses</button>
        </div>
      </form>`;
    window.scrollTo({ top: 0, behavior: 'smooth' });

    const form = document.getElementById('play');
    const answered = () => quiz.questions.filter((q) => form.querySelector(`input[name="q-${q.id}"]:checked`)).length;
    form.addEventListener('change', () => {
      const n = answered();
      document.getElementById('bar').style.width = (n / quiz.questions.length * 100) + '%';
      document.getElementById('progress').firstChild.textContent = `${n} / ${quiz.questions.length} réponses · réussite à partir de ${quiz.passingScore ?? 0} / ${total} points`;
    });

    let sent = false;
    const send = async () => {
      if (sent) return;
      sent = true;
      clearInterval(timerId);
      const answers = quiz.questions.map((q) => {
        const checked = form.querySelector(`input[name="q-${q.id}"]:checked`);
        return { questionId: q.id, selectedOptionId: checked ? Number(checked.value) : null };
      });
      try {
        const attempt = await Q.submit(quiz.id, studentId(), answers);
        showResult(attempt, quiz, courseId, courseName);
      } catch (e) {
        sent = false;
        toast(e.message, 'error');
      }
    };

    form.addEventListener('submit', (e) => {
      e.preventDefault();
      const missing = quiz.questions.length - answered();
      if (missing && !confirm(`${plural(missing, 'question')} sans réponse. Valider quand même ?`)) return;
      send();
    });
    document.getElementById('quit').addEventListener('click', (e) => {
      e.preventDefault();
      if (confirm('Quitter le quiz ? Vos réponses ne seront pas enregistrées.')) renderCourse(courseId);
    });

    if (quiz.duration) startTimer(quiz.duration, () => {
      toast('Temps écoulé : vos réponses sont envoyées');
      send();
    });
  }

  function startTimer(minutes, onEnd) {
    clearInterval(timerId);
    const end = Date.now() + minutes * 60000;
    const box = document.getElementById('timer');
    const tick = () => {
      const left = Math.max(0, Math.round((end - Date.now()) / 1000));
      box.lastElementChild.textContent = `${String(Math.floor(left / 60)).padStart(2, '0')}:${String(left % 60).padStart(2, '0')}`;
      box.classList.toggle('warning', left <= 60);
      if (left === 0) {
        clearInterval(timerId);
        onEnd();
      }
    };
    tick();
    timerId = setInterval(tick, 1000);
  }

  /* ---------------- RÉSULTAT ----------------
     Le serveur renvoie le score mais pas les bonnes réponses (pour qu'on ne puisse
     pas les recopier avant de repasser le quiz) : on rappelle les réponses choisies. */
  function showResult(attempt, quiz, courseId, courseName) {
    const total = Q.totalPoints(quiz.questions);
    const percent = total ? Math.round(attempt.score / total * 100) : 0;
    const chosen = new Map((attempt.answers || []).map((a) => [a.question?.id, a.selectedOptionId]));

    app.innerHTML = `
      <a class="qz-back" href="index.html?courseId=${encodeURIComponent(courseId)}"><i class="fa-solid fa-arrow-left"></i> Les quiz du cours</a>
      <div class="qz-panel">
        <div class="qz-result-top">
          <div class="qz-score ${attempt.passed ? '' : 'ko'}" style="--p:${percent}">
            <div><strong>${attempt.score}/${total}</strong><small>${percent} %</small></div>
          </div>
          <div class="qz-verdict">
            <div class="eyebrow" style="margin-bottom:12px"><i class="fa-solid fa-book-open"></i> ${esc(courseName)}</div>
            <h2>${attempt.passed ? 'Bravo, quiz réussi ! 🎉' : 'Pas encore… réessayez !'}</h2>
            <p>${esc(quiz.title)} · réussite à partir de ${esc(quiz.passingScore ?? 0)} / ${total} points.</p>
          </div>
        </div>

        <h3 class="qz-section-title" style="margin-top:30px">Vos réponses</h3>
        ${quiz.questions.map((q, i) => {
          const picked = q.options.find((o) => o.id === chosen.get(q.id));
          return `
          <div class="qz-question">
            <h4><span class="qz-qnum">${i + 1}</span><span>${esc(q.text)}</span><span class="qz-pts">${plural(q.points ?? 0, 'point')}</span></h4>
            <div class="qz-options">
              <div class="qz-option">${picked ? esc(picked.text) : '<em>Pas de réponse</em>'}<span class="qz-mark" style="color:var(--muted)">Votre réponse</span></div>
            </div>
          </div>`;
        }).join('')}

        <div class="qz-actions">
          <a class="btn btn-light" href="index.html?courseId=${encodeURIComponent(courseId)}">Retour aux quiz</a>
          <button class="btn btn-primary" type="button" id="retry"><i class="fa-solid fa-rotate-right"></i> Repasser ce quiz</button>
        </div>
      </div>`;
    window.scrollTo({ top: 0, behavior: 'smooth' });
    document.getElementById('retry').addEventListener('click', () => startQuiz(quiz.id, courseId, courseName));
  }

  const courseId = new URLSearchParams(location.search).get('courseId');
  courseId ? renderCourse(courseId) : renderCourses();
})();
