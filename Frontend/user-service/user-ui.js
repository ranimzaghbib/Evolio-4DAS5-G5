/* ==========================================================
   Éléments communs aux pages utilisateur : messages, confirmation,
   accès protégé par la connexion.
   ========================================================== */
(function () {
  const esc = window.EvolioCourses.esc;
  const auth = window.EvolioAuth;

  const loading = () => '<div class="us-loading" role="status"><i class="fa-solid fa-circle-notch fa-spin" aria-hidden="true"></i> Chargement…</div>';
  const banner = (message) => `<div class="us-banner" role="alert"><i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i><span>${esc(message)}</span></div>`;
  const empty = (icon, title, text) => `<div class="us-empty"><i class="fa-solid ${icon}" aria-hidden="true"></i><h3>${esc(title)}</h3><p>${esc(text)}</p></div>`;

  /* ---------------- message court en bas de page ---------------- */
  const toastBox = document.createElement('div');
  toastBox.className = 'us-toast';
  toastBox.setAttribute('role', 'status');
  let toastTimer;
  function toast(message, type = 'success') {
    if (!toastBox.isConnected) document.body.append(toastBox);
    toastBox.className = 'us-toast is-visible ' + type;
    toastBox.textContent = message;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toastBox.classList.remove('is-visible'); toastBox.textContent = ''; }, 4500);
  }

  /* ---------------- fenêtre <dialog> : renvoie les champs, ou null si annulé ---------------- */
  function ask({ title, text = '', body = '', confirm = 'Confirmer', danger = false }) {
    return new Promise((resolve) => {
      const dialog = document.createElement('dialog');
      dialog.className = 'us-dialog';
      dialog.setAttribute('aria-labelledby', 'us-dialog-title');
      dialog.innerHTML = `
        <form method="dialog">
          <h1 id="us-dialog-title">${esc(title)}</h1>
          ${text ? `<p>${esc(text)}</p>` : ''}
          ${body}
          <div class="us-actions">
            <button class="btn btn-light" value="cancel" formnovalidate ${body ? '' : 'autofocus'}>Annuler</button>
            <button class="btn ${danger ? 'us-btn-danger' : 'btn-primary'}" value="ok">${esc(confirm)}</button>
          </div>
        </form>`;
      dialog.addEventListener('close', () => {
        const result = dialog.returnValue === 'ok' ? Object.fromEntries(new FormData(dialog.querySelector('form'))) : null;
        dialog.remove();
        resolve(result);
      });
      document.body.append(dialog);
      dialog.showModal();
    });
  }

  /* Désactive le bouton pendant l'envoi ; affiche l'erreur éventuelle */
  async function busy(button, action) {
    if (button) button.disabled = true;
    try {
      return await action();
    } catch (e) {
      toast(e.message, 'error');
      return undefined;
    } finally {
      if (button) button.disabled = false;
    }
  }

  /* ---------------- page réservée aux personnes connectées ---------------- */
  async function requireLogin(app, text) {
    app.innerHTML = loading();
    let error = '';
    try {
      if (auth.mayBeConnected() && await auth.ready()) return true;
    } catch (e) {
      error = e.message;
    }
    app.innerHTML = `
      <section class="us-gate">
        <span class="us-gate-ico"><i class="fa-solid fa-user-lock" aria-hidden="true"></i></span>
        <h1>Connectez-vous à <span>Evolio.</span></h1>
        <p>${esc(text)}</p>
        <div id="gate-error">${error ? banner(error) : ''}</div>
        <div class="us-actions">
          <button class="btn btn-primary" type="button" data-go="login"><i class="fa-solid fa-right-to-bracket" aria-hidden="true"></i> Connexion</button>
          <button class="btn btn-light" type="button" data-go="register">S'inscrire</button>
        </div>
      </section>`;
    app.querySelectorAll('[data-go]').forEach((b) => b.addEventListener('click', async () => {
      b.disabled = true;
      try {
        await auth[b.dataset.go]();
      } catch (e) {
        document.getElementById('gate-error').innerHTML = banner(e.message);
        b.disabled = false;
      }
    }));
    return false;
  }

  /* N'accepte que les liens http(s) : bloque par exemple "javascript:" */
  function safeUrl(value) {
    try {
      const url = new URL(value);
      return /^https?:$/.test(url.protocol) ? url.href : '';
    } catch (e) {
      return '';
    }
  }

  const date = (value) => {
    if (!value) return '';
    const d = new Date(value.length === 10 ? value + 'T00:00' : value);
    return d.toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });
  };

  // Photo introuvable : on la retire, les initiales restent visibles
  document.addEventListener('error', (e) => {
    if (e.target.matches?.('.us-avatar img')) e.target.remove();
  }, true);

  const stars = (level) => `<span class="us-level" role="img" aria-label="Niveau ${Number(level)} sur 5">${
    [1, 2, 3, 4, 5].map((n) => `<i class="${n <= level ? 'on' : ''}"></i>`).join('')}</span>`;

  const avatar = (name, photoUrl) => {
    const photo = safeUrl(window.EvolioUser ? window.EvolioUser.photoSrc(photoUrl) : photoUrl);
    const initials = name.split(/\s+/).map((w) => w[0] || '').slice(0, 2).join('').toUpperCase();
    return `<span class="us-avatar" aria-hidden="true">${esc(initials)}${photo ? `<img src="${esc(photo)}" alt="" referrerpolicy="no-referrer">` : ''}</span>`;
  };

  window.EvolioUI = { esc, loading, banner, empty, toast, ask, busy, requireLogin, safeUrl, date, stars, avatar };
})();
