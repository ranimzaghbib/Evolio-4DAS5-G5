/* ==========================================================
   Page "Gérer les quiz" (formateur)
   - liste des quiz, filtrée par cours
   - création / modification d'un quiz et de ses questions
   - suppression
   Données : quiz-service (quiz-api.js) + course-service (courses-api.js)
   ========================================================== */
(function () {
  const Q = window.EvolioQuiz;
  const esc = window.EvolioCourses.esc;
  const $ = (id) => document.getElementById(id);

  let courses = [];
  let quizzes = [];
  let editingId = null;
  let locked = false;
  let counter = 0;

  /* ---------------- utilitaires ---------------- */
  let toastTimer;
  function toast(message, type = '') {
    const el = $('toast');
    el.textContent = message;
    el.className = 'qz-toast ' + type;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.hidden = true; }, 4000);
  }

  // Titre du cours : course-service, sinon le titre gardé dans le quiz (cours supprimé)
  const courseTitle = (q) => {
    const course = courses.find((c) => c.id === q.courseId);
    return esc(course ? course.title : q.courseTitle || '—');
  };

  function fillCourses(select, firstLabel) {
    const value = select.value;
    select.innerHTML = `<option value="">${esc(firstLabel)}</option>`
      + courses.map((c) => `<option value="${esc(c.id)}">${esc(c.title)}</option>`).join('');
    select.value = value;
  }

  /* ---------------- chargement ---------------- */
  async function loadCourses() {
    const data = await window.EvolioCourses.load();
    courses = data.demo ? [] : data.courses;
    if (data.demo) {
      $('banner').innerHTML = `<div class="qz-banner"><i class="fa-solid fa-circle-info"></i>
        <span>Le service des cours ne répond pas. Lancez <strong>course-service</strong> (port 8082) pour pouvoir affecter un quiz à un cours.</span></div>`;
    }
    fillCourses($('filter-course'), 'Tous les cours');
    const fromUrl = new URLSearchParams(location.search).get('courseId');
    if (fromUrl) $('filter-course').value = fromUrl;
  }

  async function loadQuizzes() {
    try {
      quizzes = await Q.list();
    } catch (e) {
      quizzes = [];
      $('banner').innerHTML += `<div class="qz-banner"><i class="fa-solid fa-triangle-exclamation"></i><span>${esc(e.message)}</span></div>`;
    }
    renderTable();
  }

  /* ---------------- tableau ---------------- */
  function renderTable() {
    const filter = $('filter-course').value;
    const list = quizzes.filter((q) => !filter || q.courseId === filter);
    $('quiz-empty').hidden = list.length > 0;
    $('quiz-rows').innerHTML = list.map((q) => `
      <tr>
        <td><strong>${esc(q.title)}</strong></td>
        <td>${courseTitle(q)}</td>
        <td>${(q.questions || []).length}</td>
        <td>${q.duration ? esc(q.duration) + ' min' : '—'}</td>
        <td>${esc(q.passingScore ?? 0)} / ${Q.totalPoints(q.questions)} pts</td>
        <td class="qz-row-actions">
          <a class="qz-icon-btn" href="index.html?courseId=${encodeURIComponent(q.courseId || 'aucun')}" title="Voir côté étudiant"><i class="fa-solid fa-eye"></i></a>
          <button class="qz-icon-btn" type="button" data-edit="${q.id}" title="Modifier"><i class="fa-solid fa-pen"></i></button>
          <button class="qz-icon-btn danger" type="button" data-delete="${q.id}" title="Supprimer"><i class="fa-solid fa-trash"></i></button>
        </td>
      </tr>`).join('');
  }

  $('filter-course').addEventListener('change', renderTable);

  $('quiz-rows').addEventListener('click', (e) => {
    const btn = e.target.closest('button');
    if (!btn) return;
    if (btn.dataset.edit) openForm(quizzes.find((q) => String(q.id) === btn.dataset.edit));
    if (btn.dataset.delete) removeQuiz(btn.dataset.delete);
  });

  async function removeQuiz(id) {
    const quiz = quizzes.find((q) => String(q.id) === id);
    if (!confirm(`Supprimer le quiz « ${quiz.title} » ?`)) return;
    try {
      await Q.remove(id);
      toast('Quiz supprimé', 'success');
      await loadQuizzes();
    } catch (e) {
      toast(e.message, 'error');
    }
  }

  /* ---------------- questions du formulaire ---------------- */
  function optionHtml(option, group) {
    return `
      <div class="qz-opt-row">
        <input type="radio" name="${group}" class="o-correct" title="Bonne réponse" ${option.correct ? 'checked' : ''}>
        <input class="qz-input o-text" placeholder="Réponse" value="${esc(option.text)}">
        <button type="button" class="qz-icon-btn danger o-remove" title="Retirer la réponse"><i class="fa-solid fa-xmark"></i></button>
      </div>`;
  }

  function addQuestion(question) {
    const q = question || { text: '', points: 5, options: [{ text: '', correct: true }, { text: '', correct: false }] };
    const group = 'correct-' + (counter++);
    const box = document.createElement('div');
    box.className = 'qz-qbox';
    box.dataset.group = group;
    box.innerHTML = `
      <div class="qz-qbox-top">
        <span class="qz-qnum"></span>
        <input class="qz-input q-text" placeholder="Intitulé de la question" value="${esc(q.text)}">
        <input class="qz-input q-points" type="number" min="0" value="${esc(q.points ?? 1)}" title="Points">
        <button type="button" class="qz-icon-btn danger q-remove" title="Supprimer la question"><i class="fa-solid fa-trash"></i></button>
      </div>
      <div class="q-options">${(q.options || []).map((o) => optionHtml(o, group)).join('')}</div>
      <p class="qz-hint"><span>Cochez la bonne réponse.</span><button type="button" class="qz-link q-add-option"><i class="fa-solid fa-plus"></i> Ajouter une réponse</button></p>`;
    $('questions').appendChild(box);
    refreshNumbers();
  }

  function refreshNumbers() {
    $('questions').querySelectorAll('.qz-qbox').forEach((box, i) => {
      box.querySelector('.qz-qnum').textContent = i + 1;
    });
    const total = [...$('questions').querySelectorAll('.q-points')].reduce((n, el) => n + (Number(el.value) || 0), 0);
    $('f-total').value = total + ' points';
  }

  $('questions').addEventListener('input', refreshNumbers);
  $('questions').addEventListener('click', (e) => {
    const box = e.target.closest('.qz-qbox');
    if (!box) return;
    if (e.target.closest('.q-remove')) {
      box.remove();
      refreshNumbers();
    }
    if (e.target.closest('.q-add-option')) {
      box.querySelector('.q-options').insertAdjacentHTML('beforeend', optionHtml({ text: '', correct: false }, box.dataset.group));
    }
    if (e.target.closest('.o-remove')) {
      if (box.querySelectorAll('.qz-opt-row').length <= 2) {
        toast('Une question doit avoir au moins 2 réponses', 'error');
        return;
      }
      e.target.closest('.qz-opt-row').remove();
    }
  });

  $('btn-add-question').addEventListener('click', () => addQuestion());

  /* ---------------- ouverture / fermeture du formulaire ---------------- */
  async function openForm(quiz) {
    if (!courses.length) {
      toast("Aucun cours disponible : lancez course-service et publiez un cours", 'error');
      return;
    }
    editingId = quiz ? quiz.id : null;
    locked = false;
    if (quiz) {
      // Les questions ne peuvent plus être remplacées si des étudiants ont déjà répondu
      try { locked = (await Q.attempts({ quizId: quiz.id })).length > 0; } catch (e) { /* le serveur refusera si besoin */ }
    }

    fillCourses($('f-course'), 'Choisir un cours…');
    $('form-title').textContent = quiz ? 'Modifier le quiz' : 'Nouveau quiz';
    $('f-course').value = quiz ? quiz.courseId || '' : $('filter-course').value;
    $('f-title').value = quiz ? quiz.title : '';
    $('f-duration').value = quiz ? quiz.duration ?? '' : 10;
    $('f-passing').value = quiz ? quiz.passingScore ?? '' : 5;

    $('questions').innerHTML = '';
    if (quiz) quiz.questions.forEach((q) => addQuestion(q));
    else addQuestion();
    refreshNumbers();

    $('questions-locked').hidden = !locked;
    $('btn-add-question').disabled = locked;
    $('questions').querySelectorAll('input, button').forEach((el) => { el.disabled = locked; });

    $('quiz-form').hidden = false;
    $('quiz-form').scrollIntoView({ behavior: 'smooth' });
  }

  function closeForm() {
    $('quiz-form').hidden = true;
    editingId = null;
  }

  $('btn-new').addEventListener('click', () => openForm());
  $('btn-cancel').addEventListener('click', closeForm);
  $('btn-close').addEventListener('click', closeForm);

  /* ---------------- enregistrement ---------------- */
  function readQuestions() {
    return [...$('questions').querySelectorAll('.qz-qbox')].map((box) => ({
      text: box.querySelector('.q-text').value.trim(),
      points: Number(box.querySelector('.q-points').value) || 0,
      options: [...box.querySelectorAll('.qz-opt-row')].map((row) => ({
        text: row.querySelector('.o-text').value.trim(),
        correct: row.querySelector('.o-correct').checked
      }))
    }));
  }

  function validate(body) {
    if (!body.courseId) return 'Choisissez le cours auquel le quiz est affecté';
    if (!body.title) return 'Donnez un titre au quiz';
    if (locked) return null;
    if (!body.questions.length) return 'Ajoutez au moins une question';
    for (let i = 0; i < body.questions.length; i++) {
      const q = body.questions[i];
      if (!q.text) return `Question ${i + 1} : écrivez l'intitulé`;
      if (q.options.some((o) => !o.text)) return `Question ${i + 1} : une réponse est vide`;
      if (!q.options.some((o) => o.correct)) return `Question ${i + 1} : cochez la bonne réponse`;
    }
    return null;
  }

  $('quiz-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const body = {
      title: $('f-title').value.trim(),
      courseId: $('f-course').value,
      duration: Number($('f-duration').value) || null,
      passingScore: $('f-passing').value === '' ? null : Number($('f-passing').value),
      // Questions verrouillées : liste vide = le serveur garde les questions existantes
      questions: locked ? [] : readQuestions()
    };
    const error = validate(body);
    if (error) {
      toast(error, 'error');
      return;
    }
    try {
      if (editingId) {
        await Q.update(editingId, body);
        toast('Quiz modifié', 'success');
      } else {
        await Q.create(body);
        toast('Quiz créé', 'success');
      }
      closeForm();
      $('filter-course').value = body.courseId;
      await loadQuizzes();
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  /* ---------------- démarrage ---------------- */
  (async function init() {
    await loadCourses();
    await loadQuizzes();
  })();
})();
