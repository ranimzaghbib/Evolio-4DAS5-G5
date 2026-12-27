
/* ==========================================================
   <evolio-navbar> — barre de navigation réutilisable.
   Dépend de : shared/courses-api.js (chargé avant).
   Les liens sont calculés depuis l'emplacement de ce fichier :
   la navbar fonctionne depuis n'importe quel dossier.
   ========================================================== */

(function () {
  const FRONT = new URL('../', document.currentScript.src).href;
  const url = (p) => FRONT + p;
  const API = window.EvolioCourses;

  /* Connexion Keycloak : chargée ici pour marcher sur toutes les pages */
  const authLoaded = window.EvolioAuth
    ? Promise.resolve()
    : new Promise((resolve, reject) => {
        const script = document.createElement('script');
        script.src = url('shared/auth.js');
        script.onload = resolve;
        script.onerror = () =>
          reject(new Error('Impossible de charger shared/auth.js.'));
        document.head.append(script);
      });

  class EvolioNavbar extends HTMLElement {

    connectedCallback() {
      this.render();
      this.bind();
      this.loadCourses();
      this.showAccount();
    }

    render() {
      const onCourses = location.pathname.includes('/course-service/');
      const onQuiz = location.pathname.includes('/quiz-service/');
      const onCommunity = location.pathname.includes('/community-service/');
      const onEnrollment = location.pathname.includes('/enrollment-service/');

      this.innerHTML = `
        <nav class="evn" aria-label="Navigation principale">

          <!-- LOGO -->
          <a href="${url('homepage/index.html')}"
             class="logo"
             aria-label="Evolio — accueil">
            evolio<span class="logo-dot"></span>
          </a>

          <!-- LIENS DE NAVIGATION -->
          <div class="evn-links" id="evn-links">

            <a class="evn-link"
               href="${url('homepage/index.html#features')}">
              Pourquoi Evolio
            </a>

            <a class="evn-link"
               href="${url('homepage/index.html#parcours')}">
              Nos parcours
            </a>

            <!-- MENU DÉROULANT MES COURS -->
            <div class="evn-item">

              <button class="evn-link ${onCourses ? 'is-active' : ''}"
                      type="button"
                      aria-haspopup="true"
                      aria-expanded="false"
                      id="evn-courses-btn">

                <i class="fa-solid fa-book-open"></i>
                Mes cours
                <i class="fa-solid fa-chevron-down evn-caret"></i>

              </button>

              <div class="evn-menu" id="evn-menu">
                <div class="evn-panel">

                  <div class="evn-panel-head">
                    <span>Mes cours</span>
                    <span class="evn-badge" id="evn-badge" hidden></span>
                  </div>

                  <div class="evn-courses" id="evn-courses">
                    <div class="evn-skel"></div>
                    <div class="evn-skel"></div>
                  </div>

                  <a class="evn-all"
                     href="${url('course-service/index.html')}">
                    Voir tous mes cours
                    <i class="fa-solid fa-arrow-right"></i>
                  </a>

                </div>
              </div>

            </div>

            <!-- QUIZ -->
            <a class="evn-link ${onQuiz ? 'is-active' : ''}"
               href="${url('quiz-service/index.html')}">

              <i class="fa-solid fa-clipboard-question"></i>
              Quiz

            </a>

            <!-- COMMUNAUTÉ -->
            <a class="evn-link ${onCommunity ? 'is-active' : ''}"
               href="${url('community-service/index.html')}">

              <i class="fa-solid fa-comments"></i>
              Communauté

            </a>

            <!-- MARKETPLACE -->
            <a class="evn-link"
               href="${url('marketplace-service/index.html')}">

              <i class="fa-solid fa-store"></i>
              Marketplace

            </a>

            <!-- MES INSCRIPTIONS -->
            <a class="evn-link ${onEnrollment ? 'is-active' : ''}"
               href="${url('enrollment-service/index.html')}">

              <i class="fa-solid fa-graduation-cap"></i>
              Mes inscriptions

            </a>

            <!-- À PROPOS -->
            <a class="evn-link"
               href="${url('homepage/index.html#about')}">
              À propos
            </a>

          </div>

          <!-- ACTIONS -->
          <div class="evn-actions">

            <a href="${url('marketplace-service/admin.html')}"
               class="btn btn-light evn-login"
               title="Espace Admin/Professeur">

              <i class="fa-solid fa-lock"></i>
              Admin

            </a>

            <button type="button"
                    class="btn btn-light evn-login evn-account"
                    id="evn-login">
              Connexion
            </button>

            <a href="${url('homepage/index.html#start')}"
               class="btn btn-primary"
               id="evn-start">

              Commencer
              <i class="fa-solid fa-arrow-right"></i>

            </a>

            <!-- MENU MOBILE -->
            <button class="evn-burger"
                    type="button"
                    aria-label="Ouvrir le menu"
                    aria-controls="evn-links"
                    aria-expanded="false">

              <i class="fa-solid fa-bars"></i>

            </button>

          </div>

        </nav>
      `;
    }

    bind() {
      const item = this.querySelector('.evn-item');
      const btn = this.querySelector('#evn-courses-btn');
      const nav = this.querySelector('.evn');
      const burger = this.querySelector('.evn-burger');

      const setOpen = (open) => {
        item.classList.toggle('is-open', open);
        btn.setAttribute('aria-expanded', String(open));
      };

      btn.addEventListener('click', () => {
        setOpen(!item.classList.contains('is-open'));
      });

      document.addEventListener('click', (e) => {
        if (!this.contains(e.target)) {
          setOpen(false);
          nav.classList.remove('is-mobile-open');
          burger.setAttribute('aria-expanded', 'false');
          burger.firstElementChild.className = 'fa-solid fa-bars';
        }
      });

      document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
          setOpen(false);
          nav.classList.remove('is-mobile-open');
          burger.setAttribute('aria-expanded', 'false');
          burger.firstElementChild.className = 'fa-solid fa-bars';
        }
      });

      burger.addEventListener('click', () => {
        const open = nav.classList.toggle('is-mobile-open');

        burger.setAttribute('aria-expanded', String(open));

        burger.firstElementChild.className = open
          ? 'fa-solid fa-xmark'
          : 'fa-solid fa-bars';
      });
    }

    /* CONNECTÉ : Connexion / Commencer devient Prénom / Déconnexion */
    async showAccount() {
      const button = this.querySelector('#evn-login');

      button.addEventListener('click', async () => {
        button.disabled = true;

        try {
          await authLoaded;
          await window.EvolioAuth.login(url('user-service/index.html'));
        } catch (e) {
          alert(e.message);
        }

        button.disabled = false;
      });

      try {
        await authLoaded;

        if (
          !window.EvolioAuth.mayBeConnected() ||
          !(await window.EvolioAuth.ready())
        ) {
          return;
        }

      } catch (e) {
        return;
      }

      const user = window.EvolioAuth.user();

      const account = document.createElement('a');
      account.className = 'btn btn-light evn-login evn-account';
      account.href = url('user-service/index.html');
      account.title = 'Mon espace';

      account.innerHTML =
        '<i class="fa-solid fa-user" aria-hidden="true"></i> ' +
        API.esc(user.firstName || 'Mon espace');

      button.replaceWith(account);

      const logout = document.createElement('button');
      logout.type = 'button';
      logout.className = 'btn btn-primary evn-logout';
      logout.setAttribute('aria-label', 'Déconnexion');

      logout.innerHTML = `
        <i class="fa-solid fa-right-from-bracket"
           aria-hidden="true"></i>
        <span>Déconnexion</span>
      `;

      logout.addEventListener('click', () => {
        window.EvolioAuth.logout();
      });

      this.querySelector('#evn-start').replaceWith(logout);
    }

    /* CHARGEMENT DES COURS */
    async loadCourses() {
      const box = this.querySelector('#evn-courses');
      const badge = this.querySelector('#evn-badge');

      const { courses, demo } = await API.load();

      const currentId =
        new URLSearchParams(location.search).get('id');

      badge.hidden = false;
      badge.textContent = demo
        ? 'Mode démo'
        : courses.length + ' cours';

      badge.classList.toggle('is-demo', demo);

      if (!courses.length) {
        box.innerHTML = `
          <div class="evn-state">
            Vous n'avez pas encore de cours.<br>
            Ils apparaîtront ici dès leur publication.
          </div>
        `;
        return;
      }

      const icons = [
        'fa-code',
        'fa-lightbulb',
        'fa-chart-line'
      ];

      box.innerHTML = courses.map((c, i) => {
        const t = API.tone(i);
        const modules = (c.modules || []).length;

        return `
          <a class="evn-course ${c.id === currentId ? 'is-current' : ''}"
             href="${url('course-service/index.html?id=' +
               encodeURIComponent(c.id))}">

            <span class="evn-course-ico tone-${t}">
              <i class="fa-solid ${icons[t]}"></i>
            </span>

            <span class="evn-course-txt">
              <strong>${API.esc(c.title)}</strong>

              <small>
                ${modules} module${modules > 1 ? 's' : ''}
                ${c.level ? ' · ' + API.esc(c.level) : ''}
              </small>
            </span>

            <i class="fa-solid fa-arrow-right"></i>

          </a>
        `;
      }).join('');
    }
  }

  customElements.define('evolio-navbar', EvolioNavbar);

})();
