/* ==========================================================
   Portfolio d'un membre : portfolio.html?slug=...
   Les autres membres connectés peuvent recommander ses compétences.
   ========================================================== */
(function () {
  const API = window.EvolioUser;
  const UI = window.EvolioUI;
  const { esc } = UI;
  const app = document.getElementById('app');
  const slug = new URLSearchParams(location.search).get('slug') || '';
  let me = null;
  let portfolio = null;

  async function init() {
    if (!(await UI.requireLogin(app, 'Connectez-vous pour voir ce portfolio.'))) return;
    try {
      [me, portfolio] = await Promise.all([API.me(), slug ? API.publicPortfolio(slug) : null]);
      if (!portfolio) {
        app.innerHTML = UI.empty('fa-briefcase', 'Portfolio introuvable', "Vérifiez l'adresse ou demandez un nouveau lien.");
        return;
      }
      const p = portfolio;
      const [profile, certificates] = await Promise.all([
        p.showProfile ? API.profile(p.userId) : null,
        p.showCertificates ? API.certificates(p.userId) : []
      ]);
      document.title = p.title + ' — Evolio';
      app.innerHTML = `
        <header class="us-head">
          ${UI.avatar(p.title, profile && profile.photoUrl)}
          <div>
            <div class="eyebrow"><i class="fa-solid fa-briefcase" aria-hidden="true"></i> Portfolio</div>
            <h1>${esc(p.title)}</h1>
            ${profile && profile.specialite ? `<p>${esc(profile.specialite)}</p>` : ''}
          </div>
        </header>
        ${p.about ? `<section class="us-panel us-section"><h2>À propos</h2><p class="us-advice">${esc(p.about)}</p></section>` : ''}
        ${profile && profile.bio ? `<section class="us-panel us-section"><h2>Biographie</h2><p class="us-advice">${esc(profile.bio)}</p></section>` : ''}
        ${p.showSkills ? '<section class="us-panel us-section"><h2>Compétences</h2><div id="skills"></div></section>' : ''}
        ${p.showCertificates ? `<section class="us-panel us-section"><h2>Certificats</h2>
          ${certificates.length ? `<ul class="us-list">${certificates.map((c) => {
            const url = UI.safeUrl(c.credentialUrl);
            return `<li class="us-row"><div class="us-row-main"><strong>${esc(c.name)}</strong><small>${esc(c.issuingOrganization)} · ${UI.date(c.issueDate)}</small>
              ${url ? `<a class="us-link" href="${esc(url)}" target="_blank" rel="noopener noreferrer">Vérifier le certificat</a>` : ''}</div></li>`;
          }).join('')}</ul>` : '<p class="us-advice">Aucun certificat.</p>'}</section>` : ''}`;
      if (p.showSkills) await drawSkills();
    } catch (e) {
      app.innerHTML = UI.banner(e.message);
    }
  }

  async function drawSkills() {
    const box = document.getElementById('skills');
    const skills = await API.skills(portfolio.userId);
    const endorsements = await Promise.all(skills.map((s) => API.endorsements(s.id)));
    const own = portfolio.userId === me.id;
    if (!skills.length) { box.innerHTML = '<p class="us-advice">Aucune compétence.</p>'; return; }

    box.innerHTML = `<ul class="us-list">${skills.map((s, i) => {
      const mine = endorsements[i].find((r) => r.endorsedByUserId === me.id);
      const count = endorsements[i].length;
      return `<li class="us-row">
        <div class="us-row-main"><strong>${esc(s.name)}</strong> ${UI.stars(s.level)}
          <small>${count ? count + ' recommandation' + (count > 1 ? 's' : '') : 'Pas encore de recommandation'}</small></div>
        ${own ? '' : mine
          ? `<button class="btn btn-light" type="button" data-undo="${esc(mine.id)}">Retirer ma recommandation</button>`
          : `<button class="btn btn-primary" type="button" data-endorse="${esc(s.id)}" data-name="${esc(s.name)}"><i class="fa-solid fa-thumbs-up" aria-hidden="true"></i> Recommander</button>`}
      </li>`;
    }).join('')}</ul>`;

    box.querySelectorAll('[data-endorse]').forEach((b) => b.addEventListener('click', async () => {
      const answer = await UI.ask({
        title: 'Recommander « ' + b.dataset.name + ' »',
        body: '<div class="us-field"><label for="comment">Commentaire (facultatif)</label><textarea class="us-input" id="comment" name="comment" rows="3" maxlength="500" autofocus></textarea></div>',
        confirm: 'Recommander'
      });
      if (!answer) return;
      UI.busy(b, async () => {
        await API.endorse(b.dataset.endorse, me.id, answer.comment.trim() || null);
        UI.toast('Merci pour votre recommandation !');
        await drawSkills();
      });
    }));
    box.querySelectorAll('[data-undo]').forEach((b) => b.addEventListener('click', () => UI.busy(b, async () => {
      await API.removeEndorsement(b.dataset.undo, me.id);
      UI.toast('Recommandation retirée.');
      await drawSkills();
    })));
  }

  init();
})();
