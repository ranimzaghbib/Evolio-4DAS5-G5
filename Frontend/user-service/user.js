/* ==========================================================
   Page "Mon espace" : profil, compétences, certificats, portfolio,
   préférences, quiz Learning DNA et liste des utilisateurs (admin).
   Données : UserService (user-api.js)
   ========================================================== */
(function () {
  const API = window.EvolioUser;
  const UI = window.EvolioUI;
  const { esc } = UI;
  const app = document.getElementById('app');

  const TABS = {
    profil: { icon: 'fa-user', label: 'Profil', render: renderProfile },
    competences: { icon: 'fa-bolt', label: 'Compétences', render: renderSkills },
    certificats: { icon: 'fa-award', label: 'Certificats', render: renderCertificates },
    portfolio: { icon: 'fa-briefcase', label: 'Portfolio', render: renderPortfolio },
    preferences: { icon: 'fa-sliders', label: 'Préférences', render: renderPreferences },
    apprentissage: { icon: 'fa-brain', label: 'Learning DNA', render: renderLearning },
    utilisateurs: { icon: 'fa-users', label: 'Utilisateurs', render: renderUsers, admin: true }
  };

  let me = null;
  let panel = null;

  const isAdmin = () => window.EvolioAuth.user().isAdmin;
  const visibleTabs = () => Object.entries(TABS).filter(([, t]) => !t.admin || isAdmin());
  const currentTab = () => {
    const key = new URLSearchParams(location.search).get('onglet');
    return visibleTabs().some(([k]) => k === key) ? key : 'profil';
  };

  /* ---------------- structure de la page ---------------- */
  async function init() {
    if (!(await UI.requireLogin(app, 'Votre profil, vos compétences, vos certificats et votre portfolio au même endroit.'))) return;
    try {
      me = await API.me(); // crée l'utilisateur à la première connexion
    } catch (e) {
      app.innerHTML = UI.banner(e.message) + '<div class="us-actions"><button class="btn btn-light" type="button" id="retry">Réessayer</button></div>';
      document.getElementById('retry').addEventListener('click', init);
      return;
    }

    if (window.EvolioChat) window.EvolioChat.mount(me); // assistant IA, en bas à droite

    const fullName = me.prenom + ' ' + me.nom;
    app.innerHTML = `
      <header class="us-head">
        <span id="us-avatar">${UI.avatar(fullName)}</span>
        <div>
          <div class="eyebrow"><i class="fa-solid fa-seedling" aria-hidden="true"></i> Mon espace</div>
          <h1>Bonjour, <span>${esc(me.prenom)}.</span></h1>
          <p>${esc(me.email)} · Membre depuis le ${UI.date(me.dateCreation)}</p>
        </div>
      </header>
      <div class="us-layout">
        <nav class="us-tabs" aria-label="Mon espace">
          ${visibleTabs().map(([key, t]) => `<a href="?onglet=${key}" data-tab="${key}"><i class="fa-solid ${t.icon}" aria-hidden="true"></i> ${t.label}</a>`).join('')}
        </nav>
        <section class="us-panel" id="panel" aria-live="polite"></section>
      </div>`;

    app.querySelector('.us-tabs').addEventListener('click', (e) => {
      const link = e.target.closest('a');
      if (!link || e.ctrlKey || e.metaKey || e.shiftKey) return;
      e.preventDefault();
      history.pushState(null, '', link.href);
      showTab();
    });
    window.addEventListener('popstate', showTab);
    showTab();
  }

  async function showTab() {
    const key = currentTab();
    document.title = TABS[key].label + ' — Evolio';
    app.querySelectorAll('.us-tabs a').forEach((a) => {
      if (a.dataset.tab === key) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current');
    });
    // Nouveau conteneur : une réponse en retard ne remplace pas l'onglet affiché
    const box = document.createElement('div');
    document.getElementById('panel').replaceChildren(box);
    panel = box;
    await refresh(TABS[key].render, box);
  }

  async function refresh(render, box = panel) {
    box.innerHTML = UI.loading();
    try {
      await render(box);
    } catch (e) {
      box.innerHTML = UI.banner(e.message);
    }
  }

  /* ---------------- aides pour les formulaires ---------------- */
  const title = (text, sub) => `<div class="us-title"><h2>${text}</h2><p>${sub}</p></div>`;

  function field(name, label, value, attrs = '', hint = '') {
    return `<div class="us-field"><label for="f-${name}">${label}</label>
      <input class="us-input" id="f-${name}" name="${name}" value="${esc(value)}" ${attrs} ${hint ? `aria-describedby="h-${name}"` : ''}>
      ${hint ? `<small id="h-${name}">${hint}</small>` : ''}</div>`;
  }
  function area(name, label, value, max) {
    return `<div class="us-field us-wide"><label for="f-${name}">${label}</label>
      <textarea class="us-input" id="f-${name}" name="${name}" rows="4" ${max ? `maxlength="${max}"` : ''}>${esc(value)}</textarea></div>`;
  }

  /* Champs du formulaire ; un champ vide devient null */
  const values = (form) => Object.fromEntries([...new FormData(form)].map(([k, v]) => [k, v.trim() || null]));

  function onSubmit(form, action) {
    form.addEventListener('submit', (e) => {
      e.preventDefault();
      UI.busy(form.querySelector('[type=submit]'), () => action(values(form)));
    });
    // Un champ obligatoire rempli seulement d'espaces est refusé
    form.querySelectorAll('input[required]').forEach((input) => input.addEventListener('input', () => {
      input.setCustomValidity(input.value && !input.value.trim() ? 'Ce champ est obligatoire.' : '');
    }));
  }

  /* ---------------- PROFIL ---------------- */
  async function renderProfile(box) {
    const profile = await API.profile(me.id);
    const p = profile || {};
    setAvatar(p.photoUrl);
    box.innerHTML = `
      ${title('Mon profil', profile ? 'Gardez vos informations à jour.' : 'Complétez votre profil pour commencer.')}
      <div class="us-account">
        <div><small>Nom complet</small><strong>${esc(me.prenom)} ${esc(me.nom)}</strong></div>
        <div><small>Email</small><strong>${esc(me.email)}</strong></div>
        <button class="btn btn-light" type="button" id="account"><i class="fa-solid fa-key" aria-hidden="true"></i> Compte et mot de passe</button>
      </div>
      <form class="us-form">
        ${field('specialite', 'Spécialité', p.specialite, 'maxlength="255" placeholder="Génie logiciel"')}
        ${field('telephone', 'Téléphone', p.telephone, 'type="tel" autocomplete="tel" maxlength="30" pattern="[+0-9 ().\\-]{6,30}" title="Chiffres, espaces et + uniquement"')}
        ${field('dateNaissance', 'Date de naissance', p.dateNaissance, `type="date" autocomplete="bday" min="1900-01-01" max="${new Date().toLocaleDateString('sv-SE')}"`)}
        <div class="us-field us-wide">
          <span class="us-label" id="photo-label">Photo de profil</span>
          <div class="us-photo" id="photo-drop">
            <span id="photo-preview">${UI.avatar(me.prenom + ' ' + me.nom, p.photoUrl)}</span>
            <div class="us-photo-text">
              <strong>Glissez une image ici ou choisissez un fichier</strong>
              <small>JPEG, PNG, WEBP ou GIF · 2 Mo maximum</small>
              <div class="us-photo-actions">
                <label class="btn btn-light us-photo-pick"><i class="fa-solid fa-upload" aria-hidden="true"></i> Choisir une photo
                  <input type="file" id="photo-file" accept="image/jpeg,image/png,image/webp,image/gif" class="sr-only">
                </label>
                <button class="btn us-btn-danger" type="button" id="photo-remove" ${p.photoUrl ? '' : 'hidden'}><i class="fa-solid fa-trash" aria-hidden="true"></i> Retirer</button>
              </div>
            </div>
          </div>
          <input type="hidden" name="photoUrl" id="photo-url" value="${esc(p.photoUrl || '')}">
        </div>
        ${area('bio', 'Biographie', p.bio, 1000)}
        <div class="us-actions us-wide"><button class="btn btn-primary" type="submit">Enregistrer le profil</button></div>
      </form>`;
    box.querySelector('#account').addEventListener('click', () => window.EvolioAuth.account().catch((e) => UI.toast(e.message, 'error')));
    let exists = Boolean(profile); // l'envoi d'une photo crée le profil s'il n'existe pas
    bindPhoto(box, (saved) => { exists = true; return saved; });
    onSubmit(box.querySelector('form'), async (data) => {
      const saved = await API.saveProfile(me.id, data, exists);
      setAvatar(saved.photoUrl);
      UI.toast('Profil enregistré.');
      if (!exists) await refresh(renderProfile, box);
    });
  }

  /* ---------------- photo de profil depuis l'ordinateur ---------------- */
  const PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
  const PHOTO_MAX = 2 * 1024 * 1024;

  function bindPhoto(box, onSaved) {
    const drop = box.querySelector('#photo-drop');
    const input = box.querySelector('#photo-file');
    const remove = box.querySelector('#photo-remove');
    const pick = box.querySelector('.us-photo-pick');

    const show = (photoUrl) => {
      box.querySelector('#photo-url').value = photoUrl || '';
      box.querySelector('#photo-preview').innerHTML = UI.avatar(me.prenom + ' ' + me.nom, photoUrl);
      remove.hidden = !photoUrl;
      setAvatar(photoUrl);
    };

    async function send(file) {
      if (!file) return;
      if (!PHOTO_TYPES.includes(file.type)) return UI.toast('La photo doit être une image JPEG, PNG, WEBP ou GIF.', 'error');
      if (file.size > PHOTO_MAX) return UI.toast('La photo ne doit pas dépasser 2 Mo.', 'error');
      // aperçu immédiat pendant l'envoi
      const local = URL.createObjectURL(file);
      box.querySelector('#photo-preview').innerHTML = `<span class="us-avatar" aria-hidden="true"><img src="${local}" alt=""></span>`;
      drop.classList.add('is-busy');
      pick.classList.add('is-disabled');
      try {
        const saved = onSaved(await API.uploadPhoto(me.id, file));
        show(saved.photoUrl);
        UI.toast('Photo mise à jour.');
      } catch (e) {
        show(box.querySelector('#photo-url').value);
        UI.toast(e.message, 'error');
      } finally {
        URL.revokeObjectURL(local);
        drop.classList.remove('is-busy');
        pick.classList.remove('is-disabled');
        input.value = '';
      }
    }

    input.addEventListener('change', () => send(input.files[0]));
    drop.addEventListener('dragover', (e) => { e.preventDefault(); drop.classList.add('is-over'); });
    drop.addEventListener('dragleave', () => drop.classList.remove('is-over'));
    drop.addEventListener('drop', (e) => {
      e.preventDefault();
      drop.classList.remove('is-over');
      send(e.dataTransfer.files[0]);
    });
    remove.addEventListener('click', () => UI.busy(remove, async () => {
      await API.removePhoto(me.id);
      show(null);
      UI.toast('Photo retirée.');
    }));
  }

  function setAvatar(photoUrl) {
    document.getElementById('us-avatar').innerHTML = UI.avatar(me.prenom + ' ' + me.nom, photoUrl);
  }

  /* ---------------- COMPÉTENCES ---------------- */
  async function renderSkills(box, editing = null) {
    const skills = await API.skills(me.id);
    const endorsements = await Promise.all(skills.map((s) => API.endorsements(s.id)));
    const s = editing || {};
    box.innerHTML = `
      ${title('Mes compétences', 'Ajoutez ce que vous savez faire, de 1 (débutant) à 5 (expert).')}
      <form class="us-form us-box">
        ${field('name', 'Compétence', s.name, 'required maxlength="100" placeholder="Java"')}
        <div class="us-field"><label for="f-level">Niveau</label>
          <select class="us-input" id="f-level" name="level">
            ${['Débutant', 'Notions', 'Intermédiaire', 'Avancé', 'Expert'].map((l, i) => `<option value="${i + 1}" ${(s.level || 3) === i + 1 ? 'selected' : ''}>${i + 1} · ${l}</option>`).join('')}
          </select></div>
        ${formButtons(editing, 'Ajouter la compétence')}
      </form>
      ${skills.length ? `<ul class="us-list">${skills.map((k, i) => `
        <li class="us-row">
          <div class="us-row-main">
            <strong>${esc(k.name)}</strong> ${UI.stars(k.level)}
            ${endorsements[i].length ? `
              <details><summary>${endorsements[i].length} recommandation${endorsements[i].length > 1 ? 's' : ''}</summary>
                <ul>${endorsements[i].map((r) => `<li>${esc(r.comment || 'Sans commentaire')} <small>${UI.date(r.createdAt)}</small></li>`).join('')}</ul>
              </details>` : '<small>Pas encore de recommandation</small>'}
          </div>
          ${rowButtons(k.id, k.name)}
        </li>`).join('')}</ul>` : UI.empty('fa-bolt', 'Aucune compétence', 'Ajoutez votre première compétence ci-dessus.')}`;

    onSubmit(box.querySelector('form'), async (data) => {
      await API.saveSkill(me.id, { name: data.name, level: Number(data.level) }, s.id);
      UI.toast(editing ? 'Compétence modifiée.' : 'Compétence ajoutée.');
      await refresh(renderSkills, box);
    });
    bindRows(box, skills, renderSkills, API.removeSkill, (k) => `Supprimer « ${k.name} » ?`, 'Ses recommandations seront aussi perdues.');
  }

  /* ---------------- CERTIFICATS ---------------- */
  async function renderCertificates(box, editing = null) {
    const list = await API.certificates(me.id);
    const c = editing || {};
    const today = new Date().toLocaleDateString('sv-SE');
    box.innerHTML = `
      ${title('Mes certificats', 'Mettez en valeur vos certifications.')}
      <form class="us-form us-box">
        ${field('name', 'Certificat', c.name, 'required maxlength="150" placeholder="Spring Professional"')}
        ${field('issuingOrganization', 'Organisme', c.issuingOrganization, 'required maxlength="150" placeholder="VMware"')}
        ${field('issueDate', "Date d'obtention", c.issueDate, `type="date" required max="${today}"`)}
        ${field('expirationDate', "Date d'expiration (facultatif)", c.expirationDate, 'type="date"')}
        ${field('credentialUrl', 'Lien de vérification (facultatif)', c.credentialUrl, 'type="url" maxlength="500" pattern="https?://.+" title="Le lien doit commencer par http:// ou https://" placeholder="https://…"')}
        ${formButtons(editing, 'Ajouter le certificat')}
      </form>
      ${list.length ? `<ul class="us-list">${list.map((k) => `
        <li class="us-row">
          <div class="us-row-main">${certificate(k, today)}</div>
          ${rowButtons(k.id, k.name)}
        </li>`).join('')}</ul>` : UI.empty('fa-award', 'Aucun certificat', 'Ajoutez votre premier certificat ci-dessus.')}`;

    const form = box.querySelector('form');
    const { issueDate, expirationDate } = form.elements;
    const checkDates = () => expirationDate.setCustomValidity(
      expirationDate.value && issueDate.value && expirationDate.value < issueDate.value ? "La date d'expiration doit être après la date d'obtention." : '');
    issueDate.addEventListener('input', checkDates);
    expirationDate.addEventListener('input', checkDates);

    onSubmit(form, async (data) => {
      await API.saveCertificate(me.id, data, c.id);
      UI.toast(editing ? 'Certificat modifié.' : 'Certificat ajouté.');
      await refresh(renderCertificates, box);
    });
    bindRows(box, list, renderCertificates, API.removeCertificate, (k) => `Supprimer « ${k.name} » ?`);
  }

  function certificate(c, today) {
    const url = UI.safeUrl(c.credentialUrl);
    const expired = c.expirationDate && c.expirationDate < today;
    return `<strong>${esc(c.name)}</strong> ${expired ? '<span class="us-pill ko">Expiré</span>' : ''}
      <small>${esc(c.issuingOrganization)} · ${UI.date(c.issueDate)}${c.expirationDate ? ' → ' + UI.date(c.expirationDate) : ''}</small>
      ${url ? `<a class="us-link" href="${esc(url)}" target="_blank" rel="noopener noreferrer">Vérifier le certificat</a>` : ''}`;
  }

  /* ---------------- boutons communs aux listes ---------------- */
  const formButtons = (editing, addLabel) => `
    <div class="us-actions us-wide">
      ${editing ? '<button class="btn btn-light" type="button" data-cancel>Annuler</button>' : ''}
      <button class="btn btn-primary" type="submit">${editing ? 'Enregistrer' : addLabel}</button>
    </div>`;
  const rowButtons = (id, name) => `
    <div class="us-row-actions">
      <button class="us-icon-btn" type="button" data-edit="${esc(id)}" aria-label="Modifier ${esc(name)}"><i class="fa-solid fa-pen" aria-hidden="true"></i></button>
      <button class="us-icon-btn danger" type="button" data-remove="${esc(id)}" aria-label="Supprimer ${esc(name)}"><i class="fa-solid fa-trash" aria-hidden="true"></i></button>
    </div>`;

  function bindRows(box, list, render, remove, question, text) {
    const find = (id) => list.find((k) => k.id === id);
    box.querySelector('[data-cancel]')?.addEventListener('click', () => refresh(render, box));
    box.querySelectorAll('[data-edit]').forEach((b) => b.addEventListener('click', async () => {
      await refresh((target) => render(target, find(b.dataset.edit)), box);
      box.querySelector('form input')?.focus();
    }));
    box.querySelectorAll('[data-remove]').forEach((b) => b.addEventListener('click', async () => {
      if (!(await UI.ask({ title: question(find(b.dataset.remove)), text, confirm: 'Supprimer', danger: true }))) return;
      UI.busy(b, async () => {
        await remove(b.dataset.remove);
        UI.toast('Suppression effectuée.');
        await refresh(render, box);
      });
    }));
  }

  /* ---------------- PORTFOLIO ---------------- */
  const slugOf = (text) => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');

  async function renderPortfolio(box) {
    const portfolio = await API.portfolio(me.id);
    const p = portfolio || { title: 'Portfolio de ' + me.prenom, publicSlug: slugOf(me.prenom + ' ' + me.nom), showProfile: true, showSkills: true, showCertificates: true };
    const check = (name, label) => `<label class="us-check"><input type="checkbox" name="${name}" ${p[name] ? 'checked' : ''}> ${label}</label>`;
    box.innerHTML = `
      ${title('Mon portfolio', 'Un CV en PDF à télécharger et à partager.')}
      ${portfolio ? `
        <div class="us-share us-pdf">
          <span class="us-pdf-ico" aria-hidden="true"><i class="fa-solid fa-file-lines"></i></span>
          <div class="us-pdf-text">
            <strong>Votre portfolio en PDF</strong>
            <small>Profil, compétences et certificats, selon les cases cochées plus bas. Pensez à enregistrer avant de télécharger.</small>
          </div>
          <button class="btn btn-primary" type="button" id="pdf"><i class="fa-solid fa-download" aria-hidden="true"></i> Télécharger le PDF</button>
        </div>` : ''}
      <form class="us-form">
        ${field('title', 'Titre', p.title, 'required maxlength="150"')}
        ${field('publicSlug', 'Adresse de la page', p.publicSlug, 'required maxlength="100" pattern="[a-z0-9]+(-[a-z0-9]+)*" title="Lettres minuscules, chiffres et tirets" autocapitalize="none" spellcheck="false"', 'Lettres minuscules, chiffres et tirets.')}
        ${area('about', 'À propos', p.about, 2000)}
        <fieldset class="us-wide us-checks"><legend>Afficher sur la page</legend>
          ${check('showProfile', 'Mon profil')} ${check('showSkills', 'Mes compétences')} ${check('showCertificates', 'Mes certificats')}
        </fieldset>
        <div class="us-actions us-wide">
          ${portfolio ? '<button class="btn us-btn-danger" type="button" id="remove">Supprimer</button>' : ''}
          <button class="btn btn-primary" type="submit">${portfolio ? 'Enregistrer' : 'Créer mon portfolio'}</button>
        </div>
      </form>`;
    const form = box.querySelector('form');
    onSubmit(form, async (data) => {
      const checked = (name) => form.elements[name].checked;
      await API.savePortfolio(me.id, {
        title: data.title, about: data.about, publicSlug: data.publicSlug,
        showProfile: checked('showProfile'), showSkills: checked('showSkills'), showCertificates: checked('showCertificates')
      }, p.id);
      UI.toast('Portfolio enregistré.');
      await refresh(renderPortfolio, box);
    });
    box.querySelector('#pdf')?.addEventListener('click', (e) => UI.busy(e.currentTarget, async () => {
      await window.EvolioPortfolioPdf.download(me, portfolio);
      UI.toast('PDF téléchargé.');
    }));
    box.querySelector('#remove')?.addEventListener('click', async (e) => {
      const button = e.currentTarget;
      if (!(await UI.ask({ title: 'Supprimer votre portfolio ?', text: 'Le lien partagé ne marchera plus.', confirm: 'Supprimer', danger: true }))) return;
      UI.busy(button, async () => {
        await API.removePortfolio(p.id);
        UI.toast('Portfolio supprimé.');
        await refresh(renderPortfolio, box);
      });
    });
  }

  /* ---------------- PRÉFÉRENCES ---------------- */
  async function renderPreferences(box) {
    const saved = await API.preferences(me.id);
    const p = saved || {};
    const languages = ['Français', 'Anglais', 'Arabe'];
    if (p.languePreferee && !languages.includes(p.languePreferee)) languages.push(p.languePreferee);
    box.innerHTML = `
      ${title('Mes préférences', "Dites-nous ce que vous voulez apprendre.")}
      <form class="us-form">
        <div class="us-field"><label for="f-languePreferee">Langue préférée</label>
          <select class="us-input" id="f-languePreferee" name="languePreferee">
            <option value="">Aucune</option>
            ${languages.map((l) => `<option ${l === p.languePreferee ? 'selected' : ''}>${esc(l)}</option>`).join('')}
          </select></div>
        ${field('categoriesPreferees', "Sujets d'intérêt", (p.categoriesPreferees || []).join(', '), 'placeholder="Programmation, Design"', 'Séparez les sujets par des virgules.')}
        ${area('objectifApprentissage', "Objectif d'apprentissage", p.objectifApprentissage, 500)}
        <div class="us-actions us-wide"><button class="btn btn-primary" type="submit">Enregistrer les préférences</button></div>
      </form>`;
    onSubmit(box.querySelector('form'), async (data) => {
      const categories = (data.categoriesPreferees || '').split(',').map((c) => c.trim()).filter(Boolean);
      await API.savePreferences(me.id, { ...data, categoriesPreferees: [...new Set(categories)] }, Boolean(saved));
      UI.toast('Préférences enregistrées.');
      await refresh(renderPreferences, box);
    });
  }

  /* ---------------- LEARNING DNA ---------------- */
  async function renderLearning(box) {
    const result = await API.learningProfile(me.id);
    if (!result) return renderQuiz(box);
    const line = (label, value) => `<div><small>${label}</small><strong>${esc(value)}</strong></div>`;
    box.innerHTML = `
      ${title('Mon Learning DNA', 'Résultat du ' + UI.date(result.completedAt) + '.')}
      <div class="us-persona"><i class="fa-solid fa-brain" aria-hidden="true"></i><div><small>Votre profil d'apprentissage</small><h3>${esc(result.persona)}</h3></div></div>
      <div class="us-facts">
        ${line('Style', result.dominantStyle)}${line('Rythme', result.dominantRhythm)}${line('Moment', result.dominantMoment)}${line('Motivation', result.dominantMotivation)}
      </div>
      <p class="us-advice">${esc(result.advice)}</p>
      <div class="us-actions"><button class="btn btn-light" type="button" id="again">Refaire le quiz</button></div>`;
    box.querySelector('#again').addEventListener('click', () => renderQuiz(box));
  }

  function renderQuiz(box) {
    box.innerHTML = `
      ${title('Quiz Learning DNA', 'Répondez à 8 questions pour découvrir votre façon d\'apprendre.')}
      <form class="us-quiz">
        ${window.EVOLIO_LEARNING_QUIZ.map((q, i) => `
          <fieldset><legend>${i + 1}. ${esc(q.text)}</legend>
            ${q.options.map((o, k) => `<label class="us-option"><input type="radio" name="q${i + 1}" value="${'ABCD'[k]}" required> ${esc(o)}</label>`).join('')}
          </fieldset>`).join('')}
        <div class="us-actions"><button class="btn btn-primary" type="submit">Voir mon résultat</button></div>
      </form>`;
    onSubmit(box.querySelector('form'), async (data) => {
      await API.submitQuiz(me.id, window.EVOLIO_LEARNING_QUIZ.map((q, i) => ({ questionNumber: i + 1, answerCode: data['q' + (i + 1)] })));
      await refresh(renderLearning, box);
      document.querySelector('.us-layout').scrollIntoView();
    });
  }

  /* ---------------- UTILISATEURS (ADMIN) ---------------- */
  async function renderUsers(box) {
    const users = await API.users();
    box.innerHTML = `
      ${title('Utilisateurs', users.length + ' compte' + (users.length > 1 ? 's' : '') + ' dans la base.')}
      <search><div class="us-field"><label for="search">Rechercher par nom ou email</label><input class="us-input" id="search" type="search" autocomplete="off"></div></search>
      <div class="us-table-wrap"><table class="us-table">
        <thead><tr><th scope="col">Nom</th><th scope="col">Email</th><th scope="col">Statut</th><th scope="col">Inscription</th><th scope="col"><span class="sr-only">Actions</span></th></tr></thead>
        <tbody></tbody>
      </table></div>`;
    const body = box.querySelector('tbody');
    const draw = () => {
      const text = box.querySelector('#search').value.trim().toLowerCase();
      const found = users.filter((u) => (u.prenom + ' ' + u.nom + ' ' + u.email).toLowerCase().includes(text));
      body.innerHTML = found.map((u) => `
        <tr><td>${esc(u.prenom)} ${esc(u.nom)}</td><td>${esc(u.email)}</td>
          <td><span class="us-pill ${u.statut === 'ACTIF' ? 'ok' : 'ko'}">${esc(u.statut)}</span></td><td>${UI.date(u.dateCreation)}</td>
          <td>${u.id === me.id ? '<small>Vous</small>' : `<button class="us-icon-btn danger" type="button" data-user="${esc(u.id)}" aria-label="Supprimer ${esc(u.prenom)} ${esc(u.nom)}"><i class="fa-solid fa-trash" aria-hidden="true"></i></button>`}</td></tr>`).join('')
        || '<tr><td colspan="5">Aucun utilisateur trouvé.</td></tr>';
    };
    draw();
    box.querySelector('#search').addEventListener('input', draw);
    body.addEventListener('click', async (e) => {
      const button = e.target.closest('[data-user]');
      if (!button) return;
      const u = users.find((k) => k.id === button.dataset.user);
      if (!(await UI.ask({
        title: `Supprimer ${u.prenom} ${u.nom} ?`,
        text: "La suppression est définitive. Son compte Keycloak reste actif : il sera recréé ici s'il se reconnecte.",
        confirm: 'Supprimer', danger: true
      }))) return;
      UI.busy(button, async () => {
        try {
          await API.removeUser(u.id);
        } catch (err) {
          // UserService refuse de supprimer un utilisateur encore lié à des données
          throw err.status === 500 ? new Error('Suppression impossible : cet utilisateur a encore des données (compétences, certificats, portfolio…).') : err;
        }
        UI.toast('Utilisateur supprimé.');
        await refresh(renderUsers, box);
      });
    });
  }

  init();
})();
