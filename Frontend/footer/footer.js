/* <evolio-footer> — pied de page réutilisable (liens calculés depuis ce fichier). */
(function () {
  const FRONT = new URL('../', document.currentScript.src).href;
  const url = (p) => FRONT + p;

  class EvolioFooter extends HTMLElement {
    connectedCallback() {
      this.innerHTML = `
        <footer class="evf" id="about">
          <div class="evf-top">
            <div>
              <a href="${url('homepage/index.html')}" class="logo">evolio<span class="logo-dot"></span></a>
              <p class="evf-description">Learn with purpose. Grow with confidence. Evolio, votre espace privilégié pour apprendre et évoluer.</p>
            </div>
            <div class="evf-links">
              <div>
                <h4>Explore</h4>
                <a href="${url('homepage/index.html#features')}">Pourquoi Evolio</a>
                <a href="${url('homepage/index.html#parcours')}">Parcours</a>
                <a href="${url('course-service/index.html')}">Mes cours</a>
                <a href="${url('homepage/index.html#start')}">Commencer</a>
              </div>
              <div>
                <h4>Support</h4>
                <a href="#">Contact</a>
                <a href="#">FAQ</a>
                <a href="#">Confidentialité</a>
              </div>
            </div>
          </div>
          <div class="evf-bottom">
            <span>© 2026 Evolio. All rights reserved.</span>
            <span>Designed to help you evolve. ♡</span>
          </div>
        </footer>`;
    }
  }
  customElements.define('evolio-footer', EvolioFooter);
})();
