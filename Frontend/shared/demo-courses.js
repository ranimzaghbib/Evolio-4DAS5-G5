/* Cours d'exemple, utilisés UNIQUEMENT si course-service est injoignable
   (même forme que l'API /api/courses). */
window.EVOLIO_DEMO_CATEGORIES = [
  { id: 'cat-tech', name: 'Développement' },
  { id: 'cat-creative', name: 'Créativité' },
  { id: 'cat-business', name: 'Business' }
];

window.EVOLIO_DEMO_COURSES = [
  {
    id: 'demo-web', categoryId: 'cat-tech', title: 'Développement Web moderne', status: 'PUBLISHED', level: 'Débutant', language: 'Français',
    description: "Construisez vos premiers sites de A à Z : HTML, CSS et JavaScript, avec des projets concrets à chaque étape.",
    modules: [
      { id: 'm1', title: 'Les bases du HTML', position: 1, description: 'Structurer une page proprement.', resources: [
        { id: 'r1', title: 'Introduction en vidéo', type: 'VIDEO', url: '#' },
        { id: 'r2', title: 'Aide-mémoire des balises', type: 'PDF', url: '#' } ] },
      { id: 'm2', title: 'Styliser avec CSS', position: 2, description: 'Couleurs, mise en page, responsive.', resources: [
        { id: 'r3', title: 'Flexbox et Grid', type: 'VIDEO', url: '#' },
        { id: 'r4', title: 'Support de cours', type: 'PRESENTATION', url: '#' } ] },
      { id: 'm3', title: 'JavaScript pour interagir', position: 3, description: 'Rendre la page vivante.', resources: [
        { id: 'r5', title: 'Manipuler le DOM', type: 'VIDEO', url: '#' },
        { id: 'r6', title: 'Documentation MDN', type: 'LINK', url: 'https://developer.mozilla.org' } ] }
    ]
  },
  {
    id: 'demo-creative', categoryId: 'cat-creative', title: 'Creative Thinking', status: 'PUBLISHED', level: 'Tous niveaux', language: 'Français',
    description: "Des méthodes simples pour générer des idées, sortir du cadre et transformer l'inspiration en projets.",
    modules: [
      { id: 'm1', title: 'Libérer sa créativité', position: 1, description: '', resources: [
        { id: 'r1', title: 'Les 5 blocages créatifs', type: 'VIDEO', url: '#' } ] },
      { id: 'm2', title: 'Brainstorming efficace', position: 2, description: '', resources: [
        { id: 'r2', title: 'Fiche méthode', type: 'DOCUMENT', url: '#' } ] }
    ]
  },
  {
    id: 'demo-business', categoryId: 'cat-business', title: 'Business Skills', status: 'PUBLISHED', level: 'Intermédiaire', language: 'Français',
    description: "Communication, gestion de projet et pilotage : les compétences clés pour évoluer en entreprise.",
    modules: [
      { id: 'm1', title: 'Communiquer avec impact', position: 1, description: '', resources: [
        { id: 'r1', title: 'Prendre la parole', type: 'VIDEO', url: '#' },
        { id: 'r2', title: 'Slides du module', type: 'PRESENTATION', url: '#' } ] },
      { id: 'm2', title: 'Gérer un projet', position: 2, description: '', resources: [
        { id: 'r3', title: 'Modèle de plan de projet', type: 'DOCUMENT', url: '#' } ] },
      { id: 'm3', title: 'Suivre ses indicateurs', position: 3, description: '', resources: [
        { id: 'r4', title: 'Tableau de bord type', type: 'PDF', url: '#' } ] }
    ]
  }
];
