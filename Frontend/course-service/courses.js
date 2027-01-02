/* ==========================================================
   Page "Mes cours"
   - sans paramètre      : liste des cours (avec recherche)
   - ?status=DRAFT ou ARCHIVED : brouillons ou cours archivés du formateur
   - ?id=<identifiant>   : détail du cours (modules + ressources)
   - ?create=1           : création d'un cours (gratuit ou payant)
   - ?edit=<identifiant> : modification d'un cours
   - ?categories=1       : ajouter, modifier et supprimer les catégories
   Modifier / Archiver / Supprimer : visibles pour le formateur du cours et l'ADMIN.
   Données : shared/courses-api.js
   ========================================================== */
(function () {
  const API = window.EvolioCourses;
  const esc = API.esc;
  const app = document.getElementById('app');
  const COVER_ICONS = ['fa-code', 'fa-lightbulb', 'fa-chart-line'];
  const plural = (n, w) => n + ' ' + w + (n > 1 ? 's' : '');

  app.className = 'cs-main';

  function demoBanner() {
    return `<div class="cs-banner"><i class="fa-solid fa-circle-info"></i>
      <span>Le service des cours ne répond pas : voici des cours d'exemple. Lancez la <strong>Gateway</strong> (port 8090) et <strong>course-service</strong> pour voir vos vrais cours.</span></div>`;
  }

  function priceBadge(c) {
    const p = parseFloat(c.price);
    return (!c.price || p === 0)
        ? `<span class="cs-tag free"><i class="fa-solid fa-tag"></i> Gratuit</span>`
        : `<span class="cs-tag price"><i class="fa-solid fa-tag"></i> ${p.toFixed(2).replace('.', ',')} DT</span>`;
  }

  /* ---------------- DROITS ---------------- */
  const isUserId = (v) => /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(v || '');

  /* Personne connectée { id, isAdmin }, ou null (non connectée ou UserService éteint) */
  let currentUser;
  function me() {
    if (!currentUser) {
      currentUser = (async () => {
        try {
          if (!window.EvolioAuth.mayBeConnected() || !(await window.EvolioAuth.ready())) return null;
          const { id } = await window.EvolioUser.me();
          const { isAdmin, roles } = window.EvolioAuth.user();
          return { id, isAdmin, isTeacher: roles.includes('TEACHER') };
        } catch (e) {
          return null;
        }
      })();
    }
    return currentUser;
  }

  /* Mêmes règles que course-service : ADMIN gère tous les cours, TEACHER seulement les siens */
  const canManage = (c, user) => Boolean(user) && (user.isAdmin || (user.isTeacher && c.instructorId === user.id));

  /* Catégories : partagées par tous les cours, donc gérées par l'ADMIN seulement */
  const canManageCategories = (user) => Boolean(user) && user.isAdmin;

  /* Cours non publiés que la personne connectée peut gérer */
  const mine = (hidden, user) => hidden.filter((c) => canManage(c, user));

  /* Cherche un cours : publié, ou brouillon / archivé si la personne connectée peut le gérer */
  async function findCourse({ courses, hidden }, id) {
    const same = (c) => String(c.id) === String(id);
    return courses.find(same) || mine(hidden, hidden.some(same) ? await me() : null).find(same);
  }

  /* Statuts tels que renvoyés par course-service */
  const STATUS = {
    PUBLISHED: { tab: 'Publiés', tag: 'Cours publié' },
    DRAFT: { tab: 'Brouillons', tag: 'Brouillon' },
    ARCHIVED: { tab: 'Archivés', tag: 'Cours archivé' }
  };

  /* Actions possibles selon le statut (mêmes règles que course-service :
     un cours archivé doit être désarchivé avant d'être modifié ou publié) */
  const ACTIONS = {
    publish: {
      icon: 'fa-cloud-arrow-up', label: 'Publier', status: ['DRAFT'],
      question: (c) => `Publier le cours « ${c.title} » ? Il sera visible par tout le monde.`,
      run: (c) => API.publishCourse(c.id), next: 'index.html'
    },
    archive: {
      icon: 'fa-box-archive', label: 'Archiver', status: ['PUBLISHED'],
      question: (c) => `Archiver le cours « ${c.title} » ? Il ne sera plus visible par les autres. Vous pourrez le désarchiver plus tard.`,
      run: (c) => API.archiveCourse(c.id), next: 'index.html?status=ARCHIVED'
    },
    unarchive: {
      icon: 'fa-box-open', label: 'Désarchiver', status: ['ARCHIVED'],
      question: (c) => `Désarchiver le cours « ${c.title} » ? Il redevient un brouillon, que vous pourrez modifier et publier.`,
      run: (c) => API.unarchiveCourse(c.id), next: 'index.html?status=DRAFT'
    },
    delete: {
      icon: 'fa-trash', label: 'Supprimer', status: ['PUBLISHED', 'DRAFT', 'ARCHIVED'],
      question: (c) => `Supprimer le cours « ${c.title} » ? Cette action est définitive.`,
      run: (c) => API.deleteCourse(c.id), next: 'index.html'
    }
  };

  const manageHtml = (c) => (c.status === 'ARCHIVED' ? '' : `
    <a class="btn btn-light" href="index.html?edit=${encodeURIComponent(c.id)}"><i class="fa-solid fa-pen"></i> Modifier</a>`)
      + Object.entries(ACTIONS).filter(([, a]) => a.status.includes(c.status)).map(([name, a]) => `
    <button type="button" class="btn btn-light cs-${name}" data-action="${name}"><i class="fa-solid ${a.icon}"></i> ${a.label}</button>`).join('');

  /* Affiche les boutons de gestion dans les zones .cs-manage des cours autorisés */
  async function showManage(courses, demo) {
    if (demo) return;
    const user = await me();
    app.querySelectorAll('.cs-manage').forEach((box) => {
      const course = courses.find((c) => String(c.id) === box.dataset.id);
      if (!course || !canManage(course, user)) return;
      box.innerHTML = manageHtml(course);
      box.querySelectorAll('[data-action]').forEach((btn) =>
          btn.addEventListener('click', () => runAction(btn, course, ACTIONS[btn.dataset.action])));
    });
  }

  /* Demande confirmation, lance l'action, puis revient à la liste */
  async function runAction(btn, course, action) {
    if (!confirm(action.question(course))) return;
    btn.disabled = true;
    try {
      await action.run(course);
      window.location.href = action.next;
    } catch (err) {
      btn.disabled = false;
      alert(err.message || "L'action a échoué.");
    }
  }

  /* ---------------- LISTE ---------------- */
  function cardHtml(c, i, categories) {
    const t = API.tone(i), cat = API.categoryName(c, categories), modules = (c.modules || []).length, res = API.countResources(c);
    return `
      <article class="cs-card reveal">
        <div class="cs-cover tone-${t}"><i class="fa-solid ${COVER_ICONS[t]}"></i></div>
        <div class="cs-body">
          <div class="cs-tags">
            ${c.status === 'DRAFT' || c.status === 'ARCHIVED' ? `<span class="cs-tag status">${STATUS[c.status].tag}</span>` : ''}
            ${priceBadge(c)}
            ${cat ? `<span class="cs-tag cat"><i class="fa-solid fa-folder"></i> ${esc(cat)}</span>` : ''}
            ${c.level ? `<span class="cs-tag">${esc(c.level)}</span>` : ''}
            ${c.language ? `<span class="cs-tag alt">${esc(c.language)}</span>` : ''}
          </div>
          <h3>${esc(c.title)}</h3>
          <p>${esc(c.description || 'Aucune description pour le moment.')}</p>
          <div class="cs-meta">
            <span><i class="fa-solid fa-layer-group"></i>${plural(modules, 'module')}</span>
            <span><i class="fa-solid fa-paperclip"></i>${plural(res, 'ressource')}</span>
          </div>
          <a class="btn btn-primary cs-open" href="index.html?id=${encodeURIComponent(c.id)}">Ouvrir le cours <i class="fa-solid fa-arrow-right"></i></a>
          <div class="cs-manage" data-id="${esc(c.id)}"></div>
        </div>
      </article>`;
  }

  async function renderList() {
    document.title = 'Mes cours — Evolio';
    app.innerHTML = `
      <div class="cs-head">
        <div>
          <div class="eyebrow"><i class="fa-solid fa-book-open"></i> Mon espace</div>
          <h1>Mes <span>cours.</span></h1>
          <p>Retrouvez toutes vos formations au même endroit et reprenez là où vous vous êtes arrêté.</p>
        </div>
        <label class="cs-search">
          <span class="sr-only">Rechercher un cours</span>
          <i class="fa-solid fa-magnifying-glass"></i>
          <input id="cs-q" type="search" placeholder="Rechercher un cours…" autocomplete="off">
        </label>
        <div class="cs-head-actions">
        <a class="btn btn-primary" href="index.html?create=1" id="cs-new-course" style="white-space:nowrap; display:none;">
          <i class="fa-solid fa-plus"></i> Nouveau cours
        </a>
        <a class="btn btn-light" href="index.html?categories=1" id="cs-open-categories" style="white-space:nowrap; display:none;">
          <i class="fa-solid fa-folder"></i> Catégories
        </a>
        </div>
      </div>
      <div id="cs-banner"></div>
      <div class="cs-filters" id="cs-status" role="group" aria-label="Filtrer par statut"></div>
      <div class="cs-filters" id="cs-filters" role="group" aria-label="Filtrer par catégorie"></div>
      <div class="cs-grid" id="cs-grid"><div class="cs-skel"></div><div class="cs-skel"></div><div class="cs-skel"></div></div>`;

    me().then((user) => {
      const link = document.getElementById('cs-open-categories');
      if (link && canManageCategories(user)) link.style.display = '';
    });

    /* "Nouveau cours" : pour les formateurs et l'ADMIN */
    me().then((user) => {
      const button = document.getElementById('cs-new-course');
      if (button && user && (user.isAdmin || user.isTeacher)) button.style.display = '';
    });

    const { courses, hidden, categories, demo } = await API.load();
    document.getElementById('cs-banner').innerHTML = demo ? demoBanner() : '';

    /* Cours affichés selon le statut choisi */
    let status = 'PUBLISHED';
    let own = [];
    const pool = () => (status === 'PUBLISHED' ? courses : own.filter((c) => c.status === status));
    const redraw = () => { drawFilters(); draw(document.getElementById('cs-q').value); };

    /* Filtre par catégorie : uniquement les catégories qui ont au moins un cours */
    let activeCat = '';
    const filters = document.getElementById('cs-filters');
    const drawFilters = () => {
      const used = categories.filter((k) => pool().some((c) => c.categoryId === k.id));
      if (!used.length) { filters.innerHTML = ''; return; }
      const chip = (id, label) => `<button type="button" class="cs-chip ${activeCat === id ? 'is-active' : ''}" data-cat="${esc(id)}">${esc(label)}</button>`;
      filters.innerHTML = chip('', 'Toutes') + used.map((k) => chip(k.id, k.name)).join('');
    };
    filters.addEventListener('click', (e) => {
      const btn = e.target.closest('.cs-chip');
      if (!btn) return;
      activeCat = btn.dataset.cat;
      redraw();
    });

    const draw = (q) => {
      const term = q.trim().toLowerCase();
      const list = pool();
      const shown = list.filter((c) => (!activeCat || c.categoryId === activeCat)
          && (!term || (c.title + ' ' + (c.description || '') + ' ' + API.categoryName(c, categories)).toLowerCase().includes(term)));
      const el = document.getElementById('cs-grid');
      if (!shown.length) {
        el.className = 'cs-empty';
        el.innerHTML = `<i class="fa-solid fa-book-open"></i>
          <h3>${list.length ? 'Aucun résultat' : "Vous n'avez pas encore de cours"}</h3>
          <p>${list.length ? 'Essayez un autre mot-clé.' : 'Vos cours apparaîtront ici dès leur publication.'}</p>`;
        return;
      }
      el.className = 'cs-grid';
      el.innerHTML = shown.map((c) => cardHtml(c, list.indexOf(c), categories)).join('');
      window.EvolioReveal.observe(el);
      showManage(shown, demo);
    };
    redraw();
    document.getElementById('cs-q').addEventListener('input', (e) => draw(e.target.value));

    /* Onglets Publiés / Brouillons / Archivés : seulement si la personne connectée a des cours non publiés */
    if (!hidden.length) return;
    own = mine(hidden, await me());
    const counts = { PUBLISHED: courses.length };
    own.forEach((c) => { counts[c.status] = (counts[c.status] || 0) + 1; });
    if (!own.length) return;
    const tabs = document.getElementById('cs-status');
    const drawTabs = () => {
      tabs.innerHTML = Object.keys(STATUS).filter((k) => counts[k] || k === 'PUBLISHED')
          .map((k) => `<button type="button" class="cs-chip ${status === k ? 'is-active' : ''}" aria-pressed="${status === k}" data-status="${k}">${STATUS[k].tab} (${counts[k]})</button>`).join('');
    };
    const choose = (k) => { status = k; activeCat = ''; drawTabs(); redraw(); };
    tabs.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-status]');
      if (btn) choose(btn.dataset.status);
    });
    const wanted = new URLSearchParams(location.search).get('status');
    if (own.some((c) => c.status === wanted)) choose(wanted);
    else drawTabs();
  }

  /* ---------------- CRÉATION ET MODIFICATION ---------------- */
  /* Options d'une liste ; une valeur inconnue est ajoutée pour ne pas être perdue à l'enregistrement */
  function optionsHtml(list, selected) {
    const all = list.some(([v]) => v === selected) ? list : [[selected, selected || '—'], ...list];
    return all.map(([v, label]) => `<option value="${esc(v)}" ${v === selected ? 'selected' : ''}>${esc(label)}</option>`).join('');
  }

  /* ----- Modules et ressources du formulaire ----- */
  const RESOURCE_TYPES = ['VIDEO', 'PDF', 'DOCUMENT', 'PRESENTATION', 'LINK'].map((t) => [t, API.resourceMeta(t)[1]]);
  const byPosition = (list) => (list || []).slice().sort((a, b) => (a.position || 0) - (b.position || 0));

  function resourceFormHtml(r = { type: 'VIDEO' }) {
    return `
      <div class="cs-res-form" data-description="${esc(r.description)}">
        <select class="cs-input" data-f="type" aria-label="Type de la ressource">${optionsHtml(RESOURCE_TYPES, r.type)}</select>
        <input class="cs-input" data-f="title" type="text" value="${esc(r.title)}" placeholder="Titre de la ressource" aria-label="Titre de la ressource" autocomplete="off">
        <div>
          <input class="cs-input" data-f="url" type="url" value="${esc(r.url)}" placeholder="https://…" aria-label="Lien de la ressource" autocomplete="off" ${API.isFile(r.url) ? 'style="display:none"' : ''}>
          <span class="cs-hint" data-file-state role="status">${API.isFile(r.url) ? 'Fichier enregistré' : ''}</span>
          <button type="button" class="cs-icon-btn" style="color:var(--teal)" data-act="pick-file"><i class="fa-solid fa-upload"></i> <span>${API.isFile(r.url) ? 'Changer de fichier' : 'Choisir un fichier de mon PC'}</span></button>
        </div>
        <button type="button" class="cs-icon-btn" data-act="del-resource" aria-label="Retirer cette ressource"><i class="fa-solid fa-xmark"></i> <span>Retirer</span></button>
      </div>`;
  }

  function moduleFormHtml(m = {}) {
    return `
      <div class="cs-mod-form">
        <div class="cs-mod-head">
          <strong class="cs-mod-num"></strong>
          <button type="button" class="cs-icon-btn" data-act="del-module"><i class="fa-solid fa-trash"></i> <span>Retirer le module</span></button>
        </div>
        <input class="cs-input" data-f="module-title" type="text" maxlength="200" value="${esc(m.title)}" placeholder="Titre du module, ex. Introduction" aria-label="Titre du module" autocomplete="off">
        <textarea class="cs-input" data-f="module-desc" rows="2" placeholder="Description du module (facultatif)" aria-label="Description du module">${esc(m.description)}</textarea>
        <div class="cs-res-forms">${byPosition(m.resources).map(resourceFormHtml).join('')}</div>
        <button type="button" class="cs-add" data-act="add-resource"><i class="fa-solid fa-plus"></i> Ajouter une ressource</button>
      </div>`;
  }

  /* Ouvre le choix de fichier, envoie le PDF ou la vidéo, puis remplit la ressource */
  function pickFile(row) {
    const field = (name) => row.querySelector(`[data-f="${name}"]`);
    const state = row.querySelector('[data-file-state]');
    const button = row.querySelector('[data-act="pick-file"]');
    const submit = document.getElementById('cs-submit-course');
    const picker = document.createElement('input');
    picker.type = 'file';
    picker.accept = 'application/pdf,video/mp4,video/webm';
    picker.addEventListener('change', async () => {
      const file = picker.files[0];
      if (!file) return;
      clearFieldError(field('url'));
      state.textContent = `Envoi de ${file.name}…`;
      button.disabled = true;
      button.classList.add('is-uploading');
      submit.disabled = true;
      try {
        field('url').value = await API.uploadFile(file);
        field('url').style.display = 'none';
        field('type').value = file.type === 'application/pdf' ? 'PDF' : 'VIDEO';
        if (!field('title').value.trim()) {
          field('title').value = file.name.replace(/\.[^.]+$/, '');
          clearFieldError(field('title'));
        }
        state.textContent = '✓ ' + file.name;
        button.querySelector('span').textContent = 'Changer de fichier';
      } catch (err) {
        state.textContent = '';
        showFieldError(field('url'), err.message);
      }
      button.disabled = false;
      button.classList.remove('is-uploading');
      submit.disabled = Boolean(document.querySelector('.is-uploading')); // un autre envoi est peut-être en cours
    });
    picker.click();
  }

  /* Boutons Ajouter / Retirer de la zone #cs-modules */
  function bindModulesForm(box) {
    const renumber = () => box.querySelectorAll('.cs-mod-num').forEach((n, i) => { n.textContent = 'Module ' + (i + 1); });
    renumber();
    document.getElementById('cs-add-module').addEventListener('click', () => {
      box.insertAdjacentHTML('beforeend', moduleFormHtml());
      renumber();
      box.lastElementChild.querySelector('[data-f="module-title"]').focus();
    });
    box.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-act]');
      if (!btn) return;
      const mod = btn.closest('.cs-mod-form');
      if (btn.dataset.act === 'add-resource') {
        const list = mod.querySelector('.cs-res-forms');
        list.insertAdjacentHTML('beforeend', resourceFormHtml());
        list.lastElementChild.querySelector('[data-f="title"]').focus();
      } else if (btn.dataset.act === 'pick-file') {
        pickFile(btn.closest('.cs-res-form'));
      } else if (btn.dataset.act === 'del-resource') {
        btn.closest('.cs-res-form').remove();
      } else {
        mod.remove();
        renumber();
      }
    });
  }

  /* Modules et ressources remplis, dans l'ordre de l'écran. Ceux laissés vides sont ignorés. */
  const input = (el, f) => el.querySelector(`[data-f="${f}"]`);
  const value = (el, f) => input(el, f).value.trim();
  const filledResources = (mod) => [...mod.querySelectorAll('.cs-res-form')].filter((r) => value(r, 'title') || value(r, 'url'));
  const filledModules = (box) => [...box.querySelectorAll('.cs-mod-form')]
      .filter((m) => value(m, 'module-title') || value(m, 'module-desc') || filledResources(m).length);

  /* Lit la zone #cs-modules : liste au format ModuleRequest / ResourceRequest du backend.
     L'ordre à l'écran donne la position. */
  function readModules(box) {
    return filledModules(box).map((mod) => ({
      title: value(mod, 'module-title'),
      description: value(mod, 'module-desc') || null,
      resources: filledResources(mod)
          .map((r) => ({ type: value(r, 'type'), title: value(r, 'title'), url: value(r, 'url'), description: r.dataset.description || null })),
    }));
  }

  /* ----- Erreurs du formulaire : un message sous chaque champ incorrect ----- */
  const FIELD_IDS = { title: 'cs-title', description: 'cs-desc', price: 'cs-price', categoryId: 'cs-cat', level: 'cs-level', language: 'cs-lang' };

  /* Champ de la page qui correspond au nom donné par course-service,
     ex. "price" ou "modules[0].resources[1].url". null si la page n'a pas ce champ. */
  function findInput(box, path) {
    if (FIELD_IDS[path]) return document.getElementById(FIELD_IDS[path]);
    if (path === 'modules') return document.getElementById('cs-add-module');
    const m = /^modules\[(\d+)\]\.(?:resources\[(\d+)\]\.)?(\w+)$/.exec(path);
    const mod = m && filledModules(box)[m[1]];
    if (!mod) return null;
    if (m[2] === undefined) return input(mod, { title: 'module-title', description: 'module-desc' }[m[3]]);
    const row = filledResources(mod)[m[2]];
    return row ? input(row, m[3]) : null;
  }

  function clearFieldError(el) {
    el.classList.remove('error');
    el.removeAttribute('aria-invalid');
    el.removeAttribute('aria-describedby');
    if (el.errorText) el.errorText.remove();
    el.errorText = null;
  }

  let errorCount = 0;
  function showFieldError(el, message) {
    clearFieldError(el);
    const text = document.createElement('span');
    text.className = 'cs-field-error';
    text.id = 'cs-error-' + (++errorCount);
    text.textContent = message;
    el.classList.add('error');
    el.setAttribute('aria-invalid', 'true');
    el.setAttribute('aria-describedby', text.id);
    el.errorText = text;
    /* Une ressource tient sur une ligne : le message va en dessous de la ligne */
    const row = el.closest('.cs-res-form');
    if (row) row.append(text); else el.after(text);
  }

  /* Problèmes des modules : liste de [champ, message].
     required : au moins un module (obligatoire pour un cours publié, pas pour un brouillon) */
  function checkModules(box, required) {
    const problems = [];
    const mods = filledModules(box);
    if (required && !mods.length) {
      const first = box.querySelector('[data-f="module-title"]');
      problems.push([first || document.getElementById('cs-add-module'), 'Ajoutez au moins un module : la publication en exige un.']);
    }
    for (const mod of mods) {
      if (!value(mod, 'module-title')) problems.push([input(mod, 'module-title'), 'Le titre du module est obligatoire.']);
      for (const row of filledResources(mod)) {
        if (!value(row, 'title')) problems.push([input(row, 'title'), 'Le titre de la ressource est obligatoire.']);
        if (!API.isFile(value(row, 'url')) && !/^https?:\/\/\S+$/i.test(value(row, 'url'))) problems.push([input(row, 'url'), 'Choisissez un fichier, ou un lien qui commence par http:// ou https://.']);
      }
    }
    return problems;
  }

  /* Sans identifiant : création. Avec identifiant : modification de ce cours. */
  async function renderForm(editId) {
    document.title = (editId ? 'Modifier le cours' : 'Nouveau cours') + ' — Evolio';

    const data = await API.load();
    const { categories, demo } = data;
    const course = editId ? await findCourse(data, editId) : null;
    if (editId && !course) { renderNotFound(); return; }
    if (course && course.status === 'ARCHIVED') { renderDetail(editId); return; } // à désarchiver avant de le modifier
    if (course && (demo || !canManage(course, await me()))) {
      app.innerHTML = `<div class="cs-empty"><i class="fa-solid fa-lock"></i>
        <h3>Modification impossible</h3><p>Connectez-vous avec le compte du formateur de ce cours. UserService et la Gateway doivent être lancés.</p>
        <p style="margin-top:22px"><a class="btn btn-primary" href="index.html"><i class="fa-solid fa-arrow-left"></i> Retour à mes cours</a></p></div>`;
      return;
    }

    const v = course || { title: '', description: '', price: 0, level: 'INTERMEDIATE', language: 'fr' };
    const cats = categories.map((k) => [k.id, k.name]);
    const catOptions = course ? optionsHtml(cats, course.categoryId || '') : cats.length ? optionsHtml(cats, cats[0][0]) : '';
    const backUrl = course ? 'index.html?id=' + encodeURIComponent(course.id) : 'index.html';
    /* Statut choisi à la création. course-service crée toujours un brouillon ; "then" est l'étape suivante. */
    const CREATE_AS = {
      PUBLISHED: { label: 'Publié : visible par tout le monde', button: '<i class="fa-solid fa-cloud-arrow-up"></i> Créer et publier', done: 'Cours créé et publié', then: API.publishCourse },
      DRAFT: { label: 'Brouillon : visible par vous seulement', button: '<i class="fa-solid fa-floppy-disk"></i> Enregistrer en brouillon', done: 'Brouillon enregistré' },
      ARCHIVED: { label: 'Archivé : rangé, visible par vous seulement', button: '<i class="fa-solid fa-box-archive"></i> Créer et archiver', done: 'Cours créé et archivé', then: API.archiveCourse }
    };
    const chosenStatus = () => (course ? course.status : document.getElementById('cs-create-status').value);
    const submitHtml = () => (course ? '<i class="fa-solid fa-floppy-disk"></i> Enregistrer' : CREATE_AS[chosenStatus()].button);

    app.innerHTML = `
      <a class="cs-back" href="${backUrl}"><i class="fa-solid fa-arrow-left"></i> ${course ? 'Retour au cours' : 'Tous mes cours'}</a>
      ${demo ? demoBanner() : ''}
      <div class="cs-panel reveal">
        <h2>${course ? 'Modifier le cours' : 'Créer un cours'}</h2>
        <p>${course
        ? 'Changez les informations, les modules et les ressources, puis enregistrez.'
        : 'Le cours est créé dans Course Service (MongoDB) avec le statut choisi. Un module est obligatoire pour publier.'}</p>

        <div class="cs-form-grid">
          <div class="cs-field cs-span2">
            <label for="cs-title">Titre <span class="cs-req">*</span></label>
            <input id="cs-title" class="cs-input" type="text" maxlength="200" value="${esc(v.title)}"
              placeholder="ex. Introduction à Spring Boot" autocomplete="off">
          </div>
          <div class="cs-field cs-span2">
            <label for="cs-desc">Description</label>
            <textarea id="cs-desc" class="cs-input" rows="3" maxlength="5000"
              placeholder="Décrivez le contenu du cours…">${esc(v.description)}</textarea>
          </div>
          <div class="cs-field">
            <label for="cs-price">Prix (DT) — 0 pour un cours gratuit <span class="cs-req">*</span></label>
            <input id="cs-price" class="cs-input" type="number" min="0" step="0.01" value="${esc(v.price || 0)}">
            <span class="cs-hint">Prix à 0,00 : inscription directe sans paiement.</span>
          </div>
          <div class="cs-field">
            <label for="cs-cat">Catégorie <span class="cs-req">*</span></label>
            <select id="cs-cat" class="cs-input">
              ${catOptions || '<option value="">Aucune catégorie disponible</option>'}
            </select>
            <span class="cs-hint">Les catégories sont ajoutées par un administrateur.</span>
          </div>
          <div class="cs-field">
            <label for="cs-level">Niveau</label>
            <select id="cs-level" class="cs-input">
              ${optionsHtml([['BEGINNER', 'Débutant'], ['INTERMEDIATE', 'Intermédiaire'], ['ADVANCED', 'Avancé']], v.level || '')}
            </select>
          </div>
          <div class="cs-field">
            <label for="cs-lang">Langue</label>
            <select id="cs-lang" class="cs-input">
              ${optionsHtml([['fr', 'Français'], ['en', 'Anglais']], v.language || '')}
            </select>
          </div>
          ${course ? '' : `<div class="cs-field cs-span2">
            <label for="cs-create-status">Statut du cours <span class="cs-req">*</span></label>
            <select id="cs-create-status" class="cs-input">
              ${optionsHtml(Object.entries(CREATE_AS).map(([k, s]) => [k, s.label]), 'PUBLISHED')}
            </select>
            <span class="cs-hint">Vous pourrez changer le statut plus tard.</span>
          </div>`}
        </div>

        <h3 class="cs-form-title">Modules et ressources <span class="cs-req">*</span></h3>
        <span class="cs-hint">Au moins un module pour un cours publié. Une ressource est un lien, ou un fichier de votre PC : PDF ou vidéo (MP4, WebM), 200 Mo maximum.</span>
        <div id="cs-modules" class="cs-mod-forms">${(course ? byPosition(course.modules) : [{}]).map(moduleFormHtml).join('')}</div>
        <button type="button" id="cs-add-module" class="cs-add"><i class="fa-solid fa-plus"></i> Ajouter un module</button>

        <div class="cs-form-actions">
          <button id="cs-submit-course" class="btn btn-primary">
          </button>
          <a href="${backUrl}" class="btn btn-light">Annuler</a>
        </div>
        <div id="cs-create-msg" class="cs-create-msg" style="display:none;"></div>
      </div>`;

    window.EvolioReveal.observe(app);

    const titleEl = document.getElementById('cs-title');
    titleEl.focus();

    const submitBtn = document.getElementById('cs-submit-course');
    submitBtn.innerHTML = submitHtml();
    if (!course) document.getElementById('cs-create-status').addEventListener('change', () => { submitBtn.innerHTML = submitHtml(); });

    const modulesBox = document.getElementById('cs-modules');
    bindModulesForm(modulesBox);
    const initialModules = JSON.stringify(readModules(modulesBox));

    function showMsg(html, cls) {
      const el = document.getElementById('cs-create-msg');
      el.className = 'cs-create-msg ' + cls;
      el.innerHTML = html;
      el.style.display = 'flex';
      el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    /* Affiche tous les champs incorrects : liste de [champ, message] */
    function showErrors(problems) {
      problems.forEach(([el, message]) => showFieldError(el, message));
      showMsg(`<i class="fa-solid fa-circle-exclamation"></i>
        <span>${problems.length > 1 ? problems.length + ' champs sont à corriger.' : 'Un champ est à corriger.'}</span>`, 'error');
      problems[0][0].focus();
    }
    const clearErrors = () => app.querySelectorAll('.error[aria-invalid]').forEach(clearFieldError);
    /* Le message disparaît dès que le champ est modifié */
    app.addEventListener('input', (e) => { if (e.target.errorText) clearFieldError(e.target); });

    document.getElementById('cs-submit-course').addEventListener('click', async () => {
      const btn = document.getElementById('cs-submit-course');
      const title = document.getElementById('cs-title').value.trim();
      const desc = document.getElementById('cs-desc').value.trim();
      const priceRaw = document.getElementById('cs-price').value.trim();
      const categoryId = document.getElementById('cs-cat').value;
      const level = document.getElementById('cs-level').value;
      const language = document.getElementById('cs-lang').value;
      const modules = readModules(modulesBox);
      /* Modification sans toucher aux modules : on ne les envoie pas, le backend garde les actuels */
      const modulesChanged = !course || JSON.stringify(modules) !== initialModules;

      clearErrors();
      const problems = [];
      const priceEl = document.getElementById('cs-price');
      const price = parseFloat(priceRaw);
      if (!title) problems.push([titleEl, 'Le titre est obligatoire.']);
      if (isNaN(price)) problems.push([priceEl, 'Entrez un prix, ou 0 pour un cours gratuit.']);
      else if (price < 0) problems.push([priceEl, 'Le prix doit être positif ou nul.']);
      if (!course && !categoryId) problems.push([document.getElementById('cs-cat'), "Aucune catégorie disponible : créez d'abord une catégorie côté Course Service."]);
      if (modulesChanged) problems.push(...checkModules(modulesBox, chosenStatus() === 'PUBLISHED'));
      if (problems.length) { showErrors(problems); return; }

      btn.disabled = true;
      btn.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin"></i> ' + (course ? 'Enregistrement…' : 'Création en cours…');

      try {
        const values = {
          title,
          description: desc || null,
          price,
          level: level || null,
          language: language || null,
          categoryId: categoryId || null,
          ...(modulesChanged && { modules }),
        };
        let saved;
        let done = 'Cours modifié';
        if (course) {
          /* Le formateur ne change pas (un ancien cours sans vrai formateur est attribué à la personne connectée) */
          const instructorId = isUserId(course.instructorId) ? course.instructorId : (await me()).id;
          saved = await API.updateCourse(course.id, { ...values, instructorId });
        } else {
          /* Le formateur est la personne connectée : son identifiant vient de UserService */
          if (!(await window.EvolioAuth.ready())) {
            throw new Error('Connectez-vous avant de créer un cours.');
          }
          const teacher = await window.EvolioUser.me();
          saved = await API.createCourse({
            ...values,
            instructorId: teacher.id,
          });
          const choice = CREATE_AS[chosenStatus()];
          if (choice.then) await choice.then(saved.id);
          done = choice.done;
        }
        showMsg(`<i class="fa-solid fa-circle-check"></i>
          <span>${done}. Redirection…</span>`, 'success');
        setTimeout(() => {
          window.location.href = 'index.html?id=' + encodeURIComponent(saved.id);
        }, 1200);
      } catch (err) {
        btn.disabled = false;
        btn.innerHTML = submitHtml();
        /* course-service a nommé les champs incorrects : on les montre dans le formulaire */
        const known = Object.entries(err.fields || {}).map(([path, message]) => [findInput(modulesBox, path), message]);
        if (known.length && known.every(([el]) => el)) { showErrors(known); return; }
        showMsg(`<i class="fa-solid fa-triangle-exclamation"></i>
          <span>${esc(err.message || "Erreur lors de l'enregistrement du cours.")}</span>`, 'error');
      }
    });
  }

  function renderNotFound() {
    app.innerHTML = `<div class="cs-empty"><i class="fa-solid fa-circle-question"></i>
        <h3>Cours introuvable</h3><p>Ce cours n'existe pas ou n'est plus disponible.</p>
        <p style="margin-top:22px"><a class="btn btn-primary" href="index.html"><i class="fa-solid fa-arrow-left"></i> Retour à mes cours</a></p></div>`;
  }

  /* ---------------- CATÉGORIES ---------------- */
  /* Un seul formulaire, pour ajouter ou modifier, et la liste en dessous */
  async function renderCategories(message) {
    document.title = 'Catégories — Evolio';
    const [{ categories, demo }, user] = await Promise.all([API.load(), me()]);
    const back = '<a class="cs-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Tous mes cours</a>';
    if (demo || !canManageCategories(user)) {
      app.innerHTML = back + (demo ? demoBanner() : `<div class="cs-empty"><i class="fa-solid fa-lock"></i>
        <h3>Réservé aux administrateurs</h3><p>Connectez-vous avec un compte ADMIN pour gérer les catégories. UserService et la Gateway doivent être lancés.</p></div>`);
      return;
    }

    const list = categories.slice().sort((a, b) => a.name.localeCompare(b.name, 'fr'));
    app.innerHTML = `
      ${back}
      <div class="cs-panel">
        <h2 id="cs-cat-title"></h2>
        <p>Une catégorie sert à classer les cours. Si vous changez son nom, il change aussi sur ses cours.</p>
        <form id="cs-cat-form" novalidate>
          <div class="cs-form-grid">
            <div class="cs-field cs-span2">
              <label for="cs-cat-name">Nom <span class="cs-req">*</span></label>
              <input id="cs-cat-name" class="cs-input" type="text" maxlength="100" placeholder="ex. Développement web" autocomplete="off">
            </div>
            <div class="cs-field cs-span2">
              <label for="cs-cat-desc">Description</label>
              <textarea id="cs-cat-desc" class="cs-input" rows="2" maxlength="1000" placeholder="Facultatif"></textarea>
            </div>
          </div>
          <div class="cs-form-actions">
            <button type="submit" id="cs-cat-save" class="btn btn-primary"></button>
            <button type="button" id="cs-cat-cancel" class="btn btn-light">Annuler</button>
          </div>
        </form>
        <div id="cs-cat-msg" class="cs-create-msg" role="status" style="display:none;"></div>

        <h3 class="cs-form-title cs-cat-count">${list.length ? plural(list.length, 'catégorie') : 'Aucune catégorie pour le moment'}</h3>
        <div class="cs-cat-list">${list.map((k) => `
          <div class="cs-cat-row" data-id="${esc(k.id)}">
            <div class="cs-cat-text"><strong>${esc(k.name)}</strong>${k.description ? `<small>${esc(k.description)}</small>` : ''}</div>
            <button type="button" class="btn btn-light" data-cat-act="edit" aria-label="Modifier ${esc(k.name)}"><i class="fa-solid fa-pen"></i> Modifier</button>
            <button type="button" class="btn btn-light cs-delete" data-cat-act="delete" aria-label="Supprimer ${esc(k.name)}"><i class="fa-solid fa-trash"></i> Supprimer</button>
          </div>`).join('')}</div>
      </div>`;

    const $ = (name) => document.getElementById('cs-cat-' + name);
    const nameEl = $('name');
    const descEl = $('desc');
    const fields = { name: nameEl, description: descEl };
    let editing = null; // catégorie en cours de modification, ou null pour un ajout

    const show = (text, cls) => {
      $('msg').className = 'cs-create-msg ' + cls;
      $('msg').textContent = text;
      $('msg').style.display = 'flex';
    };
    function startForm(category) {
      editing = category;
      $('title').textContent = category ? 'Modifier la catégorie' : 'Ajouter une catégorie';
      $('save').textContent = category ? 'Enregistrer' : 'Ajouter';
      $('cancel').style.display = category ? '' : 'none';
      nameEl.value = category ? category.name : '';
      descEl.value = (category && category.description) || '';
      Object.values(fields).forEach(clearFieldError);
      $('msg').style.display = 'none';
      nameEl.focus();
    }

    startForm(null);
    if (message) show(message, 'success');
    Object.values(fields).forEach((el) => el.addEventListener('input', () => clearFieldError(el)));
    $('cancel').addEventListener('click', () => startForm(null));

    $('form').addEventListener('submit', async (e) => {
      e.preventDefault();
      Object.values(fields).forEach(clearFieldError);
      $('msg').style.display = 'none';
      const payload = { name: nameEl.value.trim(), description: descEl.value.trim() || null };
      if (!payload.name) { showFieldError(nameEl, 'Le nom est obligatoire.'); nameEl.focus(); return; }
      $('save').disabled = true;
      try {
        if (editing) await API.updateCategory(editing.id, payload);
        else await API.createCategory(payload);
        await renderCategories(editing ? 'Catégorie modifiée.' : 'Catégorie ajoutée.');
      } catch (err) {
        $('save').disabled = false;
        /* Champ nommé par course-service (ex. nom déjà utilisé) : message sous ce champ */
        const known = Object.entries(err.fields || {}).filter(([field]) => fields[field]);
        known.forEach(([field, text]) => showFieldError(fields[field], text));
        if (!known.length) show(err.message, 'error');
      }
    });

    app.querySelector('.cs-cat-list').addEventListener('click', async (e) => {
      const btn = e.target.closest('[data-cat-act]');
      if (!btn) return;
      const category = list.find((k) => String(k.id) === btn.closest('.cs-cat-row').dataset.id);
      if (btn.dataset.catAct === 'edit') {
        startForm(category);
        $('title').scrollIntoView({ behavior: 'smooth', block: 'center' });
        return;
      }
      if (!confirm(`Supprimer la catégorie « ${category.name} » ?`)) return;
      btn.disabled = true;
      try {
        await API.deleteCategory(category.id);
        await renderCategories('Catégorie supprimée.');
      } catch (err) {
        btn.disabled = false;
        show(err.message, 'error');
        $('msg').scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
    });
  }

  /* ---------------- DÉTAIL ---------------- */
  function moduleHtml(m, i) {
    const list = (m.resources || []).slice().sort((a, b) => (a.position || 0) - (b.position || 0));
    const res = list.length
        ? `<div class="cs-res-list">${list.map((r) => {
          const [icon, label] = API.resourceMeta(r.type);
          const hasUrl = r.url && r.url !== '#';
          const tag = hasUrl ? 'a' : 'div';
          const attrs = hasUrl ? `href="${esc(API.fileUrl(r.url))}" target="_blank" rel="noopener" ${API.isFile(r.url) ? `data-file="${esc(r.url)}"` : ''}` : '';
          return `<${tag} class="cs-res" data-type="${esc(r.type)}" ${attrs}>
              <span class="cs-res-ico"><i class="fa-solid ${icon}"></i></span>
              <span class="cs-res-name">${esc(r.title)}</span>
              <span class="cs-res-type">${label}</span>
              ${hasUrl ? '<i class="fa-solid fa-arrow-up-right-from-square"></i>' : ''}
            </${tag}>`;
        }).join('')}</div>`
        : `<p class="cs-nores">Aucune ressource dans ce module pour le moment.</p>`;
    return `
      <div class="cs-module reveal ${i === 0 ? 'is-open' : ''}">
        <button class="cs-module-btn" type="button" aria-expanded="${i === 0}">
          <span class="cs-num">${String(i + 1).padStart(2, '0')}</span>
          <span class="cs-module-txt"><strong>${esc(m.title)}</strong><small>${plural(list.length, 'ressource')}</small></span>
          <i class="fa-solid fa-chevron-down cs-chev"></i>
        </button>
        <div class="cs-module-panel"><div class="cs-module-inner">
          ${m.description ? `<p class="cs-module-desc">${esc(m.description)}</p>` : ''}${res}
        </div></div>
      </div>`;
  }

  async function renderDetail(id) {
    app.innerHTML = `<div class="cs-skel" style="height:260px;margin-bottom:30px"></div><div class="cs-skel" style="height:200px"></div>`;
    const data = await API.load();
    const { categories, demo } = data;
    const course = await findCourse(data, id);

    if (!course) { renderNotFound(); return; }

    document.title = course.title + ' — Evolio';
    const modules = (course.modules || []).slice().sort((a, b) => (a.position || 0) - (b.position || 0));
    const nbRes = API.countResources(course);
    const isPublic = demo || course.status === 'PUBLISHED';
    const catName = API.categoryName(course, categories);

    app.innerHTML = `
      <a class="cs-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Tous mes cours</a>
      ${demo ? demoBanner() : ''}
      <header class="cs-hero">
        <div class="cs-tags">
          <span class="cs-tag ${isPublic ? 'live' : 'status'}">● ${isPublic ? 'Cours publié' : STATUS[course.status].tag}</span>
          ${priceBadge(course)}
          ${catName ? `<span class="cs-tag"><i class="fa-solid fa-folder"></i> ${esc(catName)}</span>` : ''}
          ${course.level ? `<span class="cs-tag">${esc(course.level)}</span>` : ''}
          ${course.language ? `<span class="cs-tag">${esc(course.language)}</span>` : ''}
        </div>
        <h1>${esc(course.title)}</h1>
        <p>${esc(course.description || '')}</p>
      </header>

      <div class="cs-layout">
        <section>
          <h2>Contenu du cours</h2>
          <div class="cs-modules">
            ${modules.length ? modules.map(moduleHtml).join('') : `<div class="cs-empty" style="padding:40px 10px"><h3>Pas encore de module</h3><p>Le contenu arrive bientôt.</p></div>`}
          </div>
        </section>
        <aside class="cs-side">
          <h3>En un coup d'œil</h3>
          <div class="cs-facts">
            <div class="cs-fact"><i class="fa-solid fa-layer-group"></i><span><small>Modules</small><strong>${modules.length}</strong></span></div>
            <div class="cs-fact"><i class="fa-solid fa-paperclip"></i><span><small>Ressources</small><strong>${nbRes}</strong></span></div>
            ${catName ? `<div class="cs-fact"><i class="fa-solid fa-folder"></i><span><small>Catégorie</small><strong>${esc(catName)}</strong></span></div>` : ''}
            <div class="cs-fact"><i class="fa-solid fa-signal"></i><span><small>Niveau</small><strong>${esc(course.level || '—')}</strong></span></div>
            <div class="cs-fact">
              <i class="fa-solid fa-tag"></i>
              <span>
                <small>Prix</small>
                <strong>${(!course.price || parseFloat(course.price) === 0) ? 'Gratuit' : parseFloat(course.price).toFixed(2).replace('.', ',') + ' DT'}</strong>
              </span>
            </div>
            <div class="cs-fact">
              <i class="fa-solid fa-fingerprint"></i>
              <span><small>ID du cours</small><strong title="${esc(course.id)}" style="font-family:monospace;font-size:12px;">${esc(course.id)}</strong></span>
            </div>
          </div>
          ${isPublic ? `<a class="btn btn-primary" style="margin-bottom:12px"
             href="../enrollment-service/index.html?courseId=${encodeURIComponent(course.id)}">
            <i class="fa-solid fa-graduation-cap"></i> S'inscrire à ce cours
          </a>
          <a class="btn btn-light" href="../quiz-service/index.html?courseId=${encodeURIComponent(course.id)}" style="margin-bottom:12px"><i class="fa-solid fa-clipboard-question"></i> Passer le quiz</a>` : ''}
          <a class="btn btn-light" href="index.html"><i class="fa-solid fa-grip"></i> Voir tous mes cours</a>
          <div class="cs-manage" data-id="${esc(course.id)}"></div>
        </aside>
      </div>`;

    app.querySelectorAll('.cs-module-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        const box = btn.parentElement;
        const open = box.classList.toggle('is-open');
        btn.setAttribute('aria-expanded', String(open));
      });
    });
    /* Cours non publié : ses fichiers ne s'ouvrent qu'avec le jeton */
    if (!isPublic) {
      app.querySelectorAll('[data-file]').forEach((link) => link.addEventListener('click', async (e) => {
        e.preventDefault();
        const tab = window.open(''); // ouvert tout de suite, sinon le navigateur bloque la fenêtre
        try {
          tab.location = await API.privateFile(link.dataset.file);
        } catch (err) {
          tab.close();
          alert(err.message);
        }
      }));
    }
    window.EvolioReveal.observe(app);
    showManage([course], demo);
  }

  const params = new URLSearchParams(location.search);
  const id = params.get('id');
  const create = params.get('create');
  const edit = params.get('edit');
  if (id) {
    renderDetail(id);
  } else if (edit) {
    renderForm(edit);
  } else if (create !== null) {
    renderForm();
  } else if (params.get('categories') !== null) {
    renderCategories();
  } else {
    renderList();
  }
})();
