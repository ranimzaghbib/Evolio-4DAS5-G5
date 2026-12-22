/* Apparition au scroll : ajoutez la classe "reveal" à un élément.
   Pour du contenu créé dynamiquement : EvolioReveal.observe(conteneur) */
(function () {
  document.documentElement.classList.add('js');

  const io = 'IntersectionObserver' in window
    ? new IntersectionObserver((entries) => {
        entries.forEach((e) => {
          if (e.isIntersecting) { e.target.classList.add('is-visible'); io.unobserve(e.target); }
        });
      }, { threshold: 0.12 })
    : null;

  function observe(root) {
    (root || document).querySelectorAll('.reveal:not(.is-visible)').forEach((el) => {
      if (io) io.observe(el); else el.classList.add('is-visible');
    });
  }

  window.EvolioReveal = { observe };
  document.addEventListener('DOMContentLoaded', () => observe(document));
})();
