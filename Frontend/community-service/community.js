/* ==========================================================
   Page "Communauté"
   - sans paramètre     : liste des posts (+ recherche, nouveau post)
   - ?id=<postId>       : détail (réponses, avis, modifier / supprimer, signaler)
   - ?view=reports      : signalements (admin)
   Données : community-api.js (via l'API Gateway)
   ========================================================== */
(function () {
  const API = window.EvolioCommunity;
  const esc = API.esc;
  const app = document.getElementById('app');
  const plural = (n, w) => n + ' ' + w + (n > 1 ? 's' : '');
  const reveal = (el) => window.EvolioReveal && window.EvolioReveal.observe(el);
  const me = () => API.currentUser();
  const isMine = (userId) => !!me() && String(me().id) === String(userId);
  const author = (userId) => (isMine(userId) ? 'Vous' : 'Membre ' + API.shortId(userId));
  /* Couleur d'avatar stable calculée à partir de l'UUID */
  const tone = (userId) => [...String(userId)].reduce((a, c) => a + c.charCodeAt(0), 0) % 3;
  const canReport = (userId) => !!me() && !isMine(userId) && !API.isAdmin();
  const avatar = (userId) => `<span class="cm-avatar tone-${tone(userId)}"><i class="fa-solid fa-user"></i></span>`;

  app.className = 'cm-main';

  /* Statut de signalement visible par tous les utilisateurs */
  const REPORT_BADGE = {
    PENDING: ['fa-hourglass-half', 'Signalé · en cours de vérification'],
    REJECTED: ['fa-circle-check', 'Vérifié par la modération']
  };
  function reportBadge(status) {
    if (!status || !REPORT_BADGE[status]) return '';
    const [icon, label] = REPORT_BADGE[status];
    return `<span class="cm-flag ${esc(status)}"><i class="fa-solid ${icon}"></i> ${label}</span>`;
  }

  /* Message en haut de page (erreur par défaut) */
  function flash(text, type = '') {
    const box = document.getElementById('cm-flash');
    if (!box) return;
    const icon = type === 'ok' ? 'fa-circle-check' : 'fa-circle-exclamation';
    box.innerHTML = `<div class="cm-banner ${type}"><i class="fa-solid ${icon}"></i><span>${esc(text)}</span></div>`;
    box.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }
  function offlineHtml(msg) {
    return `<div class="cm-banner"><i class="fa-solid fa-circle-info"></i><span>${esc(msg)}</span></div>`;
  }
  /* Exécute une action ; affiche l'erreur éventuelle */
  async function run(action, okMsg, after) {
    try {
      await action();
      if (after) await after();
      if (okMsg) flash(okMsg, 'ok');
    } catch (e) { flash(e.message); }
  }

  /* ---------------- LISTE ---------------- */
  function postHtml(p) {
    const excerpt = p.content.length > 220 ? p.content.slice(0, 220) + '…' : p.content;
    return `
      <article class="cm-post reveal">
        ${avatar(p.userId)}
        <div class="cm-post-body">
          ${reportBadge(p.reportStatus)}
          <h3><a href="index.html?id=${encodeURIComponent(p.postId)}">${esc(p.title)}</a></h3>
          <p>${esc(excerpt)}</p>
          <div class="cm-meta">
            <span><i class="fa-solid fa-user"></i>${esc(author(p.userId))}</span>
            <span><i class="fa-regular fa-clock"></i>${esc(API.formatDate(p.createdAt))}</span>
            <a href="index.html?id=${encodeURIComponent(p.postId)}">Voir le post <i class="fa-solid fa-arrow-right"></i></a>
          </div>
        </div>
      </article>`;
  }

  async function renderList() {
    document.title = 'Communauté — Evolio';
    const user = me();
    app.innerHTML = `
      <div class="cm-head">
        <div>
          <div class="eyebrow"><i class="fa-solid fa-comments"></i> Espace d'échange</div>
          <h1>La <span>communauté.</span></h1>
          <p>Posez vos questions, partagez vos astuces et aidez les autres étudiants et enseignants.</p>
        </div>
        <div class="cm-head-side">
          <span class="cm-user"><i class="fa-solid fa-circle-user"></i>${user ? 'Connecté : ' + esc(user.name) : 'Non connecté'}</span>
          ${API.isAdmin() ? `<a class="btn btn-light" href="index.html?view=reports"><i class="fa-solid fa-flag"></i> Signalements</a>` : ''}
          <label class="cm-search">
            <span class="sr-only">Rechercher un post</span>
            <i class="fa-solid fa-magnifying-glass"></i>
            <input id="cm-q" type="search" placeholder="Rechercher un post…" autocomplete="off">
          </label>
        </div>
      </div>
      <div id="cm-flash"></div>
      ${user ? `
        <section class="cm-compose">
          <h3><i class="fa-solid fa-pen-to-square"></i> Nouveau post</h3>
          <form class="cm-form" id="cm-new">
            <input class="cm-input" name="title" placeholder="Titre de votre question ou sujet" required maxlength="255">
            <textarea class="cm-textarea" name="content" placeholder="Décrivez votre question…" required maxlength="5000"></textarea>
            <div class="cm-actions"><button class="btn btn-primary" type="submit"><i class="fa-solid fa-paper-plane"></i> Publier</button></div>
          </form>
        </section>` : `<div class="cm-banner info"><i class="fa-solid fa-lock"></i><span>Connectez-vous pour publier un post, répondre ou donner un avis.</span></div>`}
      <h2 class="cm-section-title">Derniers posts</h2>
      <div class="cm-list" id="cm-list"><div class="cm-skel"></div><div class="cm-skel"></div><div class="cm-skel"></div></div>`;

    let posts = [];
    const list = document.getElementById('cm-list');
    const draw = (q) => {
      const term = q.trim().toLowerCase();
      const shown = posts.filter((p) => !term || (p.title + ' ' + p.content).toLowerCase().includes(term));
      if (!shown.length) {
        list.innerHTML = `<div class="cm-empty"><i class="fa-solid fa-comments"></i>
          <h3>${posts.length ? 'Aucun résultat' : 'Aucun post pour le moment'}</h3>
          <p>${posts.length ? 'Essayez un autre mot-clé.' : 'Soyez le premier à publier un post !'}</p></div>`;
        return;
      }
      list.innerHTML = shown.map(postHtml).join('');
      reveal(list);
    };

    const load = async () => {
      try {
        posts = await API.posts();
        draw(document.getElementById('cm-q').value);
      } catch (e) {
        list.innerHTML = e.offline ? offlineHtml(e.message) : '';
        if (!e.offline) flash(e.message);
      }
    };

    document.getElementById('cm-q').addEventListener('input', (e) => draw(e.target.value));
    document.getElementById('cm-new')?.addEventListener('submit', (e) => {
      e.preventDefault();
      const f = e.target;
      run(() => API.createPost({ userId: me().id, title: f.title.value.trim(), content: f.content.value.trim() }),
        'Votre post est publié.', async () => { f.reset(); await load(); });
    });
    load();
  }

  /* ---------------- DÉTAIL ---------------- */
  function replyHtml(r) {
    const canDelete = isMine(r.userId) || API.isAdmin();
    return `
      <div class="cm-reply reveal">
        ${avatar(r.userId)}
        <div class="cm-reply-body">
          <div class="cm-reply-head">
            <span><strong>${esc(author(r.userId))}</strong> · ${esc(API.formatDate(r.createdAt))}</span>
            <span class="cm-mini">
              ${canDelete ? `<button type="button" data-del-reply="${r.replyId}"><i class="fa-solid fa-trash"></i> Supprimer</button>` : ''}
              ${canReport(r.userId) && r.reportStatus !== 'PENDING' ? `<button type="button" class="warn" data-report="${r.replyId}"><i class="fa-solid fa-flag"></i> Signaler</button>` : ''}
            </span>
          </div>
          ${reportBadge(r.reportStatus)}
          <p>${esc(r.content)}</p>
        </div>
      </div>`;
  }

  function reviewHtml(rv) {
    return `
      <div class="cm-review">
        <span class="cm-stars">${API.stars(rv.rating)}</span><small>${esc(author(rv.userId))}</small>
        ${rv.comment ? `<p>${esc(rv.comment)}</p>` : ''}
      </div>`;
  }

  async function renderDetail(id) {
    app.innerHTML = `<div class="cm-skel" style="height:260px;margin-bottom:30px"></div><div class="cm-skel" style="height:200px"></div>`;
    let post, replies, reviews, average;
    try {
      [post, replies, reviews, average] = await Promise.all([API.post(id), API.replies(id), API.reviews(id), API.average(id)]);
    } catch (e) {
      app.innerHTML = `<div class="cm-empty"><i class="fa-solid fa-circle-question"></i>
        <h3>${e.offline ? 'Service indisponible' : 'Post introuvable'}</h3><p>${esc(e.message)}</p>
        <p style="margin-top:22px"><a class="btn btn-primary" href="index.html"><i class="fa-solid fa-arrow-left"></i> Retour aux posts</a></p></div>`;
      return;
    }

    document.title = post.title + ' — Evolio';
    const user = me();
    const owner = isMine(post.userId);
    const admin = API.isAdmin();

    app.innerHTML = `
      <a class="cm-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Tous les posts</a>
      <div id="cm-flash"></div>
      <header class="cm-hero" id="cm-hero">
        <div class="cm-tags">
          <span class="cm-tag live">● Post</span>
          <span class="cm-tag"><i class="fa-solid fa-user"></i> ${esc(author(post.userId))}</span>
          <span class="cm-tag"><i class="fa-regular fa-clock"></i> ${esc(API.formatDate(post.createdAt))}</span>
          ${reportBadge(post.reportStatus)}
        </div>
        <h1>${esc(post.title)}</h1>
        <p>${esc(post.content)}</p>
      </header>

      <div class="cm-layout">
        <section>
          <div class="cm-block">
            <h2>${plural(replies.length, 'réponse')}</h2>
            <div class="cm-replies">
              ${replies.length ? replies.map(replyHtml).join('') : `<div class="cm-empty" style="padding:30px 10px"><h3>Pas encore de réponse</h3><p>Aidez l'auteur en répondant le premier.</p></div>`}
            </div>
            ${user ? `
              <form class="cm-form cm-card" id="cm-reply">
                <textarea class="cm-textarea" name="content" placeholder="Écrire une réponse…" required maxlength="3000"></textarea>
                <div class="cm-actions"><button class="btn btn-primary" type="submit"><i class="fa-solid fa-reply"></i> Répondre</button></div>
              </form>` : `<div class="cm-banner info"><i class="fa-solid fa-lock"></i><span>Connectez-vous pour répondre.</span></div>`}
          </div>

          <div class="cm-block">
            <h2>Avis</h2>
            <div class="cm-reviews">
              ${reviews.length ? reviews.map(reviewHtml).join('') : `<p style="color:var(--muted);font-size:14px">Aucun avis pour le moment.</p>`}
            </div>
            ${user ? `
              <form class="cm-form cm-card" id="cm-review">
                <div class="cm-rating" role="radiogroup" aria-label="Note">
                  ${[5, 4, 3, 2, 1].map((n) => `<input type="radio" name="rating" id="cm-r${n}" value="${n}" ${n === 5 ? 'checked' : ''}><label for="cm-r${n}" title="${n}/5"><i class="fa-solid fa-star"></i></label>`).join('')}
                </div>
                <input class="cm-input" name="comment" placeholder="Votre commentaire (optionnel)" maxlength="1000">
                <div class="cm-actions"><button class="btn btn-primary" type="submit"><i class="fa-solid fa-star"></i> Donner mon avis</button></div>
              </form>` : ''}
          </div>
        </section>

        <aside class="cm-side">
          <h3>En un coup d'œil</h3>
          <div class="cm-facts">
            <div class="cm-fact"><i class="fa-solid fa-comments"></i><span><small>Réponses</small><strong>${replies.length}</strong></span></div>
            <div class="cm-fact"><i class="fa-solid fa-star"></i><span><small>Note moyenne</small><strong>${reviews.length ? Number(average).toFixed(1) + ' / 5' : '—'}</strong></span></div>
            <div class="cm-fact"><i class="fa-solid fa-users"></i><span><small>Avis</small><strong>${reviews.length}</strong></span></div>
          </div>
          <div class="cm-side-actions">
            ${owner ? `<button class="btn btn-light" type="button" id="cm-edit"><i class="fa-solid fa-pen"></i> Modifier</button>` : ''}
            ${owner || admin ? `<button class="btn cm-danger" type="button" id="cm-delete"><i class="fa-solid fa-trash"></i> Supprimer</button>` : ''}
            ${canReport(post.userId) && post.reportStatus !== 'PENDING' ? `<button class="btn cm-danger" type="button" data-report=""><i class="fa-solid fa-flag"></i> Signaler le post</button>` : ''}
            <a class="btn btn-primary" href="index.html"><i class="fa-solid fa-grip"></i> Tous les posts</a>
          </div>
          <div id="cm-report-box"></div>
        </aside>
      </div>`;

    reveal(app);
    const refresh = () => renderDetail(id);
    const flashAfter = (msg) => async () => { await refresh(); flash(msg, 'ok'); };

    /* Répondre */
    document.getElementById('cm-reply')?.addEventListener('submit', (e) => {
      e.preventDefault();
      run(() => API.addReply(id, { userId: user.id, content: e.target.content.value.trim() }), null, flashAfter('Réponse publiée.'));
    });

    /* Avis */
    document.getElementById('cm-review')?.addEventListener('submit', (e) => {
      e.preventDefault();
      const f = e.target;
      run(() => API.addReview(id, { userId: user.id, rating: Number(f.rating.value), comment: f.comment.value.trim() }), null, flashAfter('Merci pour votre avis !'));
    });

    /* Supprimer le post */
    document.getElementById('cm-delete')?.addEventListener('click', () => {
      if (!confirm('Supprimer ce post avec ses réponses et ses avis ?')) return;
      run(() => API.deletePost(id, user.id), null, () => { location.href = 'index.html'; });
    });

    /* Modifier le post (formulaire dans le bandeau) */
    document.getElementById('cm-edit')?.addEventListener('click', () => {
      document.getElementById('cm-hero').innerHTML = `
        <form class="cm-form" id="cm-edit-form">
          <input class="cm-input" name="title" value="${esc(post.title)}" required maxlength="255">
          <textarea class="cm-textarea" name="content" required maxlength="5000">${esc(post.content)}</textarea>
          <div class="cm-actions">
            <button class="btn btn-light" type="submit"><i class="fa-solid fa-check"></i> Enregistrer</button>
            <button class="btn btn-light" type="button" id="cm-cancel">Annuler</button>
          </div>
        </form>`;
      document.getElementById('cm-cancel').addEventListener('click', refresh);
      document.getElementById('cm-edit-form').addEventListener('submit', (e) => {
        e.preventDefault();
        const f = e.target;
        run(() => API.updatePost(id, { userId: user.id, title: f.title.value.trim(), content: f.content.value.trim() }), null, flashAfter('Post modifié.'));
      });
    });

    /* Supprimer une réponse */
    app.querySelectorAll('[data-del-reply]').forEach((btn) => btn.addEventListener('click', () => {
      if (!confirm('Supprimer cette réponse ?')) return;
      run(() => API.deleteReply(btn.dataset.delReply, user.id), null, flashAfter('Réponse supprimée.'));
    }));

    /* Signaler (admin) : le post si data-report est vide, sinon la réponse */
    app.querySelectorAll('[data-report]').forEach((btn) => btn.addEventListener('click', () => {
      const replyId = btn.dataset.report ? Number(btn.dataset.report) : null;
      const box = document.getElementById('cm-report-box');
      box.innerHTML = `
        <form class="cm-form" id="cm-report-form" style="margin-top:20px">
          <strong style="font:800 15px 'Manrope'">Signaler ${replyId ? 'la réponse' : 'le post'}</strong>
          <input class="cm-input" name="reason" placeholder="Raison du signalement" required maxlength="255">
          <div class="cm-actions">
            <button class="btn cm-danger" type="submit"><i class="fa-solid fa-flag"></i> Envoyer</button>
            <button class="btn btn-light" type="button" id="cm-report-cancel">Annuler</button>
          </div>
        </form>`;
      box.scrollIntoView({ behavior: 'smooth', block: 'center' });
      box.querySelector('input').focus();
      document.getElementById('cm-report-cancel').addEventListener('click', () => { box.innerHTML = ''; });
      document.getElementById('cm-report-form').addEventListener('submit', (e) => {
        e.preventDefault();
        run(() => API.createReport({ userId: user.id, postId: Number(id), replyId, reason: e.target.reason.value.trim() }),
          null, flashAfter('Merci ! Votre signalement sera examiné par un administrateur.'));
      });
    }));
  }

  /* ---------------- SIGNALEMENTS (ADMIN) ---------------- */
  const STATUS_LABEL = { PENDING: 'En attente', REVIEWED: 'Accepté · contenu supprimé', REJECTED: 'Rejeté · contenu conservé' };

  function reportHtml(r) {
    return `
      <div class="cm-report reveal">
        <span class="cm-report-ico"><i class="fa-solid fa-flag"></i></span>
        <div class="cm-report-body">
          <strong>${esc(r.reason)}</strong>
          <small>
            ${r.status === 'REVIEWED' && !r.replyId ? `Post #${r.postId} (supprimé)` : `<a href="index.html?id=${encodeURIComponent(r.postId)}">Post #${r.postId}</a>`}${r.replyId ? ' · réponse #' + r.replyId + (r.status === 'REVIEWED' ? ' (supprimée)' : '') : ''}
            · signalé par ${esc(author(r.userId))} · ${esc(API.formatDate(r.createdAt))}
          </small>
        </div>
        <span class="cm-status ${esc(r.status)}">${esc(STATUS_LABEL[r.status] || r.status)}</span>
        ${r.status === 'PENDING' ? `
        <div class="cm-actions">
          <button class="btn cm-danger" type="button" data-id="${r.reportId}" data-status="REVIEWED"><i class="fa-solid fa-trash"></i> Accepter · supprimer</button>
          <button class="btn btn-light" type="button" data-id="${r.reportId}" data-status="REJECTED"><i class="fa-solid fa-check"></i> Rejeter · garder</button>
        </div>` : ''}
      </div>`;
  }

  async function renderReports() {
    document.title = 'Signalements — Evolio';
    if (!API.isAdmin()) {
      app.innerHTML = `<div class="cm-empty"><i class="fa-solid fa-lock"></i><h3>Accès réservé</h3>
        <p>Cette page est réservée à l'administrateur.</p>
        <p style="margin-top:22px"><a class="btn btn-primary" href="index.html"><i class="fa-solid fa-arrow-left"></i> Retour aux posts</a></p></div>`;
      return;
    }

    app.innerHTML = `
      <a class="cm-back" href="index.html"><i class="fa-solid fa-arrow-left"></i> Retour aux posts</a>
      <div class="cm-head">
        <div>
          <div class="eyebrow"><i class="fa-solid fa-shield-halved"></i> Modération</div>
          <h1>Les <span>signalements.</span></h1>
          <p>Les membres signalent les posts et réponses inappropriés. Acceptez pour supprimer le contenu, rejetez pour le conserver.</p>
        </div>
      </div>
      <div id="cm-flash"></div>
      <div class="cm-filters" id="cm-filters" role="group" aria-label="Filtrer par statut"></div>
      <div class="cm-list" id="cm-reports"><div class="cm-skel"></div><div class="cm-skel"></div></div>`;

    let active = '';
    const filters = document.getElementById('cm-filters');
    const drawFilters = () => {
      const chip = (val, label) => `<button type="button" class="cm-chip ${active === val ? 'is-active' : ''}" data-status="${val}">${label}</button>`;
      filters.innerHTML = chip('', 'Tous') + Object.keys(STATUS_LABEL).map((s) => chip(s, STATUS_LABEL[s])).join('');
    };
    filters.addEventListener('click', (e) => {
      const btn = e.target.closest('.cm-chip');
      if (!btn) return;
      active = btn.dataset.status;
      drawFilters();
      load();
    });

    const list = document.getElementById('cm-reports');
    async function load() {
      try {
        const reports = await API.reports(active);
        if (!reports.length) {
          list.innerHTML = `<div class="cm-empty"><i class="fa-solid fa-circle-check"></i><h3>Aucun signalement</h3><p>Rien à traiter pour le moment.</p></div>`;
          return;
        }
        list.innerHTML = reports.map(reportHtml).join('');
        reveal(list);
      } catch (e) {
        list.innerHTML = e.offline ? offlineHtml(e.message) : '';
        if (!e.offline) flash(e.message);
      }
    }
    list.addEventListener('click', (e) => {
      const btn = e.target.closest('button[data-id]');
      if (!btn) return;
      if (btn.dataset.status === 'REVIEWED' && !confirm('Accepter le signalement et supprimer définitivement ce contenu ?')) return;
      run(() => API.setReportStatus(btn.dataset.id, btn.dataset.status, me().id), 'Statut mis à jour.', load);
    });

    drawFilters();
    load();
  }

  /* Attendre que Keycloak ait chargé l'utilisateur connecté avant d'afficher la page.
     Sinon currentUser() est encore vide et la page affiche "Non connecté". */
  async function start() {
    try {
      if (window.EvolioAuth && window.EvolioAuth.token) {
        const token = await window.EvolioAuth.token();
        // Le token JWT contient l'id Keycloak (sub) : on le lit et on le garde
        let b = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        while (b.length % 4) b += '=';
        window.__kcUserId = JSON.parse(atob(b)).sub;
      }
    } catch (e) {
      /* pas connecté : la page reste en lecture seule */
    }
    const params = new URLSearchParams(location.search);
    const id = params.get('id');
    if (id) renderDetail(id);
    else if (params.get('view') === 'reports') renderReports();
    else renderList();
  }
  start();
})();
