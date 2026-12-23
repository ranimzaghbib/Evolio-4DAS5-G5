/* ==========================================================
   Page « Nouveau mot de passe », ouverte par le lien reçu par email :
   reset-password.html?token=…
   Dépend de : shared/auth.js (EvolioAuth.checkResetToken / resetPassword)
   ========================================================== */
(function () {
  const body = document.getElementById('rp-body');
  const HOME = new URL('../homepage/index.html', location.href).href;
  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  // Le jeton est retiré de la barre d'adresse et de l'historique, et gardé en mémoire
  const token = new URLSearchParams(location.search).get('token') || '';
  if (token) history.replaceState(null, '', location.pathname);

  const STRENGTH = ['', 'Faible', 'Moyen', 'Bon', 'Excellent'];
  const strength = (p) => !p ? 0 : Math.min(4,
    (p.length >= 8) + (p.length >= 12) + (/[a-z]/.test(p) && /[A-Z]/.test(p)) + /\d/.test(p) + /[^A-Za-z0-9]/.test(p)) || 1;

  function state(kind, title, text, button) {
    body.innerHTML = `
      <div class="rp-state" role="${kind === 'ok' ? 'status' : 'alert'}">
        <span class="rp-ico ${kind === 'ok' ? '' : 'ko'}" aria-hidden="true"><i class="fa-solid ${kind === 'ok' ? 'fa-circle-check' : 'fa-link-slash'}"></i></span>
        <h1 id="rp-title">${title}</h1>
        <p>${text}</p>
        <button type="button" class="btn btn-primary evl-submit">${button} <i class="fa-solid fa-arrow-right" aria-hidden="true"></i></button>
      </div>`;
    const action = body.querySelector('button');
    action.focus();
    return action;
  }

  function invalid() {
    state('ko', 'Lien expiré',
      'Ce lien de réinitialisation n\'est plus valable : il a expiré (30 minutes) ou a déjà servi. Demandez-en un nouveau.',
      'Demander un nouveau lien'
    ).addEventListener('click', () => window.EvolioAuth.login(HOME, { view: 'forgot' }));
  }

  function done() {
    state('ok', 'Mot de passe modifié',
      'Votre nouveau mot de passe est enregistré. Par sécurité, vos autres sessions ont été fermées.',
      'Se connecter'
    ).addEventListener('click', () => window.EvolioAuth.login(new URL('index.html', location.href).href, {
      notice: 'Connectez-vous avec votre nouveau mot de passe.'
    }));
  }

  function form() {
    const eye = '<button type="button" class="evl-eye" aria-label="Afficher le mot de passe" aria-pressed="false"><i class="fa-regular fa-eye"></i></button>';
    body.innerHTML = `
      <h1 id="rp-title">Nouveau mot de passe</h1>
      <p class="evl-sub">Choisissez un mot de passe que vous n'utilisez pas ailleurs.</p>
      <form novalidate>
        <div class="evl-error" role="alert" hidden><i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i><span></span></div>
        <div class="evl-field">
          <label for="rp-password">Nouveau mot de passe</label>
          <div class="evl-input">
            <i class="fa-solid fa-lock" aria-hidden="true"></i>
            <input id="rp-password" name="password" type="password" autocomplete="new-password" placeholder="8 caractères minimum" minlength="8" maxlength="128" required aria-describedby="rp-hint">
            ${eye}
          </div>
        </div>
        <div class="evl-strength" aria-hidden="true"><span></span><span></span><span></span><span></span></div>
        <p class="evl-hint" id="rp-hint">Au moins 8 caractères. Mélangez lettres, chiffres et symboles.</p>
        <div class="evl-field">
          <label for="rp-confirm">Confirmer le mot de passe</label>
          <div class="evl-input">
            <i class="fa-solid fa-lock" aria-hidden="true"></i>
            <input id="rp-confirm" name="confirm" type="password" autocomplete="new-password" placeholder="Retapez le mot de passe" maxlength="128" required>
          </div>
        </div>
        <button type="submit" class="btn btn-primary evl-submit">Enregistrer <i class="fa-solid fa-arrow-right" aria-hidden="true"></i></button>
      </form>`;

    const $ = (s) => body.querySelector(s);
    const f = $('form');
    const password = $('#rp-password');
    const confirm = $('#rp-confirm');
    const submit = $('.evl-submit');
    const errorBox = $('.evl-error');

    const showError = (message, input) => {
      errorBox.hidden = false;
      errorBox.querySelector('span').textContent = message;
      body.querySelectorAll('.evl-field').forEach((el) => el.classList.remove('is-invalid'));
      if (input) { input.closest('.evl-field').classList.add('is-invalid'); input.focus(); }
    };

    $('.evl-eye').addEventListener('click', (e) => {
      const visible = password.type === 'password';
      [password, confirm].forEach((i) => { i.type = visible ? 'text' : 'password'; });
      e.currentTarget.setAttribute('aria-pressed', String(visible));
      e.currentTarget.setAttribute('aria-label', visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
      e.currentTarget.firstElementChild.className = visible ? 'fa-regular fa-eye-slash' : 'fa-regular fa-eye';
      password.focus();
    });
    password.addEventListener('input', () => {
      const level = strength(password.value);
      $('.evl-strength').dataset.level = level;
      $('#rp-hint').textContent = level
        ? 'Sécurité : ' + STRENGTH[level] + (password.value.length < 8 ? ' — encore ' + (8 - password.value.length) + ' caractère(s)' : '')
        : 'Au moins 8 caractères. Mélangez lettres, chiffres et symboles.';
    });
    [password, confirm].forEach((i) => i.addEventListener('input', () => i.closest('.evl-field').classList.remove('is-invalid')));

    f.addEventListener('submit', async (e) => {
      e.preventDefault();
      if (password.value.length < 8) return showError('Le mot de passe doit contenir au moins 8 caractères.', password);
      if (password.value !== confirm.value) return showError('Les deux mots de passe ne sont pas identiques.', confirm);
      submit.disabled = true;
      submit.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin" aria-hidden="true"></i> Enregistrement…';
      try {
        await window.EvolioAuth.resetPassword(token, password.value);
        done();
      } catch (err) {
        if (err.status === 400 && /lien/.test(err.message)) return invalid();
        submit.disabled = false;
        submit.innerHTML = 'Enregistrer <i class="fa-solid fa-arrow-right" aria-hidden="true"></i>';
        showError(err.message, err.status === 400 ? password : null);
      }
    });
    password.focus();
  }

  async function start() {
    if (!token) return invalid();
    try {
      if (!(await window.EvolioAuth.checkResetToken(token))) return invalid();
    } catch (err) {
      body.innerHTML = `<div class="evl-error" role="alert"><i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i><span>${esc(err.message)}</span></div>
        <button type="button" class="btn btn-light" id="rp-retry">Réessayer</button>`;
      return body.querySelector('#rp-retry').addEventListener('click', start);
    }
    form();
  }

  start();
})();
