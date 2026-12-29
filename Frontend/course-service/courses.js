/* ==========================================================
   Page "Mes cours"
   - sans paramètre      : liste des cours (avec recherche)
   - ?id=<identifiant>   : détail du cours (modules + ressources)
   - ?create=1           : création d'un cours (gratuit ou payant)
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
      <span>Le service des cours ne répond pas : voici des cours d'exemple. Lancez <strong>course-service</strong> (port 8082) pour voir vos vrais cours.</span></div>`;
  }

  function priceBadge(c) {
    const p = parseFloat(c.price);
    return (!c.price || p === 0)
      ? `<span class="cs-tag free"><i class="fa-solid fa-tag"></i> Gratuit</span>`
      : `<span class="cs-tag price"><i class="fa-solid fa-tag"></i> ${p.toFixed(2).replace('.', ',')} DT</span>`;
  }

  /* ---------------- LISTE ---------------- */
  function cardHtml(c, i, categories) {
    const t = API.tone(i), cat = API.categoryName(c, categories), modules = (c.modules || []).length, res = API.countResources(c);
    return `
      <article class="cs-card reveal">
        <div class="cs-cover tone-${t}"><i class="fa-solid ${COVER_ICONS[t]}"></i></div>
        <div class="cs-body">
          <div class="cs-tags">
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
        <a class="btn btn-primary" href="index.html?create=1" id="cs-new-course" style="white-space:nowrap;">
          <i class="fa-solid fa-plus"></i> Nouveau cours
        </a>
      </div>
      <div id="cs-banner"></div>
      <div class="cs-filters" id="cs-filters" role="group" aria-label="Filtrer par catégorie"></div>
      <div class="cs-grid" id="cs-grid"><div class="cs-skel"></div><div class="cs-skel"></div><div class="cs-skel"></div></div>`;

    const { courses, categories, demo } = await API.load();
    document.getElementById('cs-banner').innerHTML = demo ? demoBanner() : '';
    const grid = document.getElementById('cs-grid');

    /* Filtre par catégorie : uniquement les catégories qui ont au moins un cours */
    let activeCat = '';
    const used = categories.filter((k) => courses.some((c) => c.categoryId === k.id));
    const filters = document.getElementById('cs-filters');
    const drawFilters = () => {
      if (!used.length) { filters.innerHTML = ''; return; }
      const chip = (id, label) => `<button type="button" class="cs-chip ${activeCat === id ? 'is-active' : ''}" data-cat="${esc(id)}">${esc(label)}</button>`;
      filters.innerHTML = chip('', 'Toutes') + used.map((k) => chip(k.id, k.name)).join('');
    };
    filters.addEventListener('click', (e) => {
      const btn = e.target.closest('.cs-chip');
      if (!btn) return;
      activeCat = btn.dataset.cat;
      drawFilters();
      draw(document.getElementById('cs-q').value);
    });
    drawFilters();

    const draw = (q) => {
      const term = q.trim().toLowerCase();
      const shown = courses.filter((c) => (!activeCat || c.categoryId === activeCat)
        && (!term || (c.title + ' ' + (c.description || '') + ' ' + API.categoryName(c, categories)).toLowerCase().includes(term)));
      if (!shown.length) {
        grid.outerHTML = `<div class="cs-empty" id="cs-grid"><i class="fa-solid fa-book-open"></i>
          <h3>${courses.length ? 'Aucun résultat' : "Vous n'avez pas encore de cours"}</h3>
          <p>${courses.length ? 'Essayez un autre mot-clé.' : 'Vos cours apparaîtront ici dès leur publication.'}</p></div>`;
        return;
      }
      const el = document.getElementById('cs-grid');
      el.className = 'cs-grid';
      el.innerHTML = shown.map((c) => cardHtml(c, courses.indexOf(c), categories)).join('');
      window.EvolioReveal.observe(el);
    };
    draw('');
    document.getElementById('cs-q').addEventListener('input', (e) => {
      if (!document.getElementById('cs-grid').classList.contains('cs-grid')) {
        document.getElementById('cs-grid').className = 'cs-grid';
      }
      draw(e.target.value);
    });
  }

  /* ---------------- CRÉATION ---------------- */
  async function renderCreate() {
    document.title = 'Nouveau cours — Evolio';

    const { categories, demo } = await API.load();
    const catOptions = categories.length
      ? categories.map((k) => `<option value="${esc(k.id)}">${esc(k.name)}</option>`).join('')
      : '';

    app.innerHTML = `
      <a class="cs-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Tous mes cours</a>
      ${demo ? demoBanner() : ''}
      <div class="cs-panel reveal">
        <h2>Créer un cours</h2>
        <p>Le cours est créé dans Course Service (MongoDB), puis publié immédiatement.
           Un module est obligatoire pour la publication.</p>

        <div class="cs-form-grid">
          <div class="cs-field cs-span2">
            <label for="cs-title">Titre <span class="cs-req">*</span></label>
            <input id="cs-title" class="cs-input" type="text" maxlength="200"
              placeholder="ex. Introduction à Spring Boot" autocomplete="off">
          </div>
          <div class="cs-field cs-span2">
            <label for="cs-desc">Description</label>
            <textarea id="cs-desc" class="cs-input" rows="3" maxlength="5000"
              placeholder="Décrivez le contenu du cours…"></textarea>
          </div>
          <div class="cs-field">
            <label for="cs-price">Prix (DT) — 0 pour un cours gratuit <span class="cs-req">*</span></label>
            <input id="cs-price" class="cs-input" type="number" min="0" step="0.01" value="0">
            <span class="cs-hint">Prix à 0,00 : inscription directe sans paiement.</span>
          </div>
          <div class="cs-field">
            <label for="cs-cat">Catégorie <span class="cs-req">*</span></label>
            <select id="cs-cat" class="cs-input">
              ${catOptions || '<option value="">Aucune catégorie disponible</option>'}
            </select>
            <span class="cs-hint">La catégorie doit exister dans Course Service.</span>
          </div>
          <div class="cs-field">
            <label for="cs-level">Niveau</label>
            <select id="cs-level" class="cs-input">
              <option value="BEGINNER">Débutant</option>
              <option value="INTERMEDIATE" selected>Intermédiaire</option>
              <option value="ADVANCED">Avancé</option>
            </select>
          </div>
          <div class="cs-field">
            <label for="cs-lang">Langue</label>
            <select id="cs-lang" class="cs-input">
              <option value="fr" selected>Français</option>
              <option value="en">Anglais</option>
            </select>
          </div>
          <div class="cs-field cs-span2">
            <label for="cs-module">Premier module (obligatoire pour publier) <span class="cs-req">*</span></label>
            <input id="cs-module" class="cs-input" type="text" maxlength="200"
              placeholder="ex. Module 1 : Introduction" autocomplete="off">
          </div>
        </div>

        <div class="cs-form-actions">
          <button id="cs-submit-course" class="btn btn-primary">
            <i class="fa-solid fa-cloud-arrow-up"></i> Créer et publier
          </button>
          <a href="index.html" class="btn btn-light">Annuler</a>
        </div>
        <div id="cs-create-msg" class="cs-create-msg" style="display:none;"></div>
      </div>`;

    window.EvolioReveal.observe(app);

    const titleEl = document.getElementById('cs-title');
    titleEl.focus();

    function showMsg(html, cls) {
      const el = document.getElementById('cs-create-msg');
      el.className = 'cs-create-msg ' + cls;
      el.innerHTML = html;
      el.style.display = 'flex';
      el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    document.getElementById('cs-submit-course').addEventListener('click', async () => {
      const btn = document.getElementById('cs-submit-course');
      const title = document.getElementById('cs-title').value.trim();
      const desc = document.getElementById('cs-desc').value.trim();
      const priceRaw = document.getElementById('cs-price').value.trim();
      const categoryId = document.getElementById('cs-cat').value;
      const level = document.getElementById('cs-level').value;
      const language = document.getElementById('cs-lang').value;
      const moduleTitle = document.getElementById('cs-module').value.trim();

      if (!title) { document.getElementById('cs-title').classList.add('error'); titleEl.focus(); return; }
      document.getElementById('cs-title').classList.remove('error');

      if (!categoryId) {
        showMsg(`<i class="fa-solid fa-circle-exclamation"></i>
          <span>Aucune catégorie disponible : créez d'abord une catégorie côté Course Service.</span>`, 'error');
        return;
      }

      if (!moduleTitle) {
        document.getElementById('cs-module').classList.add('error');
        document.getElementById('cs-module').focus();
        showMsg(`<i class="fa-solid fa-circle-exclamation"></i>
          <span>Un module est obligatoire : la publication exige au moins un module.</span>`, 'error');
        return;
      }
      document.getElementById('cs-module').classList.remove('error');

      const price = priceRaw === '' ? 0 : parseFloat(priceRaw);
      if (isNaN(price) || price < 0) {
        document.getElementById('cs-price').classList.add('error');
        showMsg(`<i class="fa-solid fa-circle-exclamation"></i>
          <span>Prix invalide : entrez un nombre positif ou 0 pour un cours gratuit.</span>`, 'error');
        return;
      }
      document.getElementById('cs-price').classList.remove('error');

      btn.disabled = true;
      btn.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin"></i> Création en cours…';

      try {
        const course = await API.createCourse({
          title,
          description: desc || null,
          price,
          level,
          language,
          instructorId: 1,
          categoryId,
          modules: [{ title: moduleTitle, description: null, position: 0, resources: [] }],
        });
        await API.publishCourse(course.id);
        API.resetCache();
        showMsg(`<i class="fa-solid fa-circle-check"></i>
          <span>Cours créé et publié (ID <code>${esc(course.id)}</code>). Redirection…</span>`, 'success');
        setTimeout(() => {
          window.location.href = 'index.html?id=' + encodeURIComponent(course.id);
        }, 1200);
      } catch (err) {
        btn.disabled = false;
        btn.innerHTML = '<i class="fa-solid fa-cloud-arrow-up"></i> Créer et publier';
        showMsg(`<i class="fa-solid fa-triangle-exclamation"></i>
          <span>${esc(err.message || 'Erreur lors de la création du cours.')}</span>`, 'error');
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
          const attrs = hasUrl ? `href="${esc(r.url)}" target="_blank" rel="noopener"` : '';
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
    const { courses, categories, demo } = await API.load();
    const course = courses.find((c) => String(c.id) === String(id));

    if (!course) {
      app.innerHTML = `<div class="cs-empty"><i class="fa-solid fa-circle-question"></i>
        <h3>Cours introuvable</h3><p>Ce cours n'existe pas ou n'est plus disponible.</p>
        <p style="margin-top:22px"><a class="btn btn-primary" href="index.html"><i class="fa-solid fa-arrow-left"></i> Retour à mes cours</a></p></div>`;
      return;
    }

    document.title = course.title + ' — Evolio';
    const modules = (course.modules || []).slice().sort((a, b) => (a.position || 0) - (b.position || 0));
    const nbRes = API.countResources(course);
    const catName = API.categoryName(course, categories);

    app.innerHTML = `
      <a class="cs-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Tous mes cours</a>
      ${demo ? demoBanner() : ''}
      <header class="cs-hero">
        <div class="cs-tags">
          <span class="cs-tag live">● Cours publié</span>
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
          <a class="btn btn-primary" style="margin-bottom:12px"
             href="../enrollment-service/index.html?courseId=${encodeURIComponent(course.id)}">
            <i class="fa-solid fa-graduation-cap"></i> S'inscrire à ce cours
          </a>
          <a class="btn btn-light" href="../quiz-service/index.html?courseId=${encodeURIComponent(course.id)}" style="margin-bottom:12px"><i class="fa-solid fa-clipboard-question"></i> Passer le quiz</a>
          <a class="btn btn-light" href="index.html"><i class="fa-solid fa-grip"></i> Voir tous mes cours</a>
        </aside>
      </div>`;

    app.querySelectorAll('.cs-module-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        const box = btn.parentElement;
        const open = box.classList.toggle('is-open');
        btn.setAttribute('aria-expanded', String(open));
      });
    });
    window.EvolioReveal.observe(app);
  }

  const params = new URLSearchParams(location.search);
  const id = params.get('id');
  const create = params.get('create');
  if (id) {
    renderDetail(id);
  } else if (create !== null) {
    renderCreate();
  } else {
    renderList();
  }
})();
