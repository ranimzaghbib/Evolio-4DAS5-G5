/**
 * Données de démonstration pour le marketplace
 * Utilisé si le backend n'est pas disponible (mode démo)
 */

const DEMO_PRODUCTS = [
  {
    id: 1,
    nom: "Guide Complet JavaScript ES6+",
    description: "Maîtrisez JavaScript moderne avec ce guide complet de 450 pages couvrant ES6, ES2020, async/await, modules et plus encore.",
    prix: 29.99,
    type: "LIVRE",
    statut: "DISPONIBLE",
    quantiteStock: 150,
    notesMoyenne: 4.8,
    imageUrl: null
  },
  {
    id: 2,
    nom: "Formation React Avancée",
    description: "Cours premium de 40 heures sur React, Redux, Hooks, Context API, et l'écosystème React moderne.",
    prix: 89.99,
    type: "COURS",
    statut: "DISPONIBLE",
    quantiteStock: 500,
    notesMoyenne: 4.9,
    imageUrl: null
  },
  {
    id: 3,
    nom: "Template Dashboard Pro",
    description: "Template React professionnel avec authentification, tableaux de bord, graphiques et composants réutilisables.",
    prix: 49.99,
    type: "TEMPLATE",
    statut: "DISPONIBLE",
    quantiteStock: 200,
    notesMoyenne: 4.7,
    imageUrl: null
  },
  {
    id: 4,
    nom: "Pack Ressources UI/UX",
    description: "Collection de 500+ composants UI, icônes, illustrations et assets pour vos projets.",
    prix: 19.99,
    type: "RESSOURCE",
    statut: "DISPONIBLE",
    quantiteStock: 1000,
    notesMoyenne: 4.6,
    imageUrl: null
  },
  {
    id: 5,
    nom: "Python pour Data Science",
    description: "Livre complet sur Python pour l'analyse de données : NumPy, Pandas, Matplotlib, Scikit-learn.",
    prix: 34.99,
    type: "LIVRE",
    statut: "DISPONIBLE",
    quantiteStock: 80,
    notesMoyenne: 4.9,
    imageUrl: null
  },
  {
    id: 6,
    nom: "Masterclass TypeScript",
    description: "Formation complète TypeScript : types avancés, génériques, decorators, intégration avec frameworks.",
    prix: 69.99,
    type: "COURS",
    statut: "RUPTURE",
    quantiteStock: 0,
    notesMoyenne: 4.8,
    imageUrl: null
  },
  {
    id: 7,
    nom: "Template E-commerce Next.js",
    description: "Template e-commerce complet avec Next.js, Stripe, authentification et panel admin.",
    prix: 79.99,
    type: "TEMPLATE",
    statut: "DISPONIBLE",
    quantiteStock: 50,
    notesMoyenne: 4.7,
    imageUrl: null
  },
  {
    id: 8,
    nom: "Kit Icônes SVG Premium",
    description: "2000+ icônes SVG personnalisables dans 10 styles différents, format moderne.",
    prix: 24.99,
    type: "RESSOURCE",
    statut: "DISPONIBLE",
    quantiteStock: 500,
    notesMoyenne: 4.5,
    imageUrl: null
  }
];

const DEMO_AVIS = [
  {
    id: 1,
    produitId: 1,
    utilisateurId: 101,
    note: 5,
    commentaire: "Excellent livre, très complet et bien structuré. Je recommande !",
    dateCreation: "2024-11-15T10:30:00"
  },
  {
    id: 2,
    produitId: 1,
    utilisateurId: 102,
    note: 4,
    commentaire: "Très bon contenu mais aurait pu être plus concis par moments.",
    dateCreation: "2024-11-20T14:20:00"
  },
  {
    id: 3,
    produitId: 2,
    utilisateurId: 103,
    note: 5,
    commentaire: "Formation exceptionnelle ! J'ai appris énormément. Les exemples pratiques sont top.",
    dateCreation: "2024-11-18T09:15:00"
  },
  {
    id: 4,
    produitId: 3,
    utilisateurId: 104,
    note: 5,
    commentaire: "Template de qualité professionnelle, m'a fait gagner des semaines de développement !",
    dateCreation: "2024-11-22T16:45:00"
  },
  {
    id: 5,
    produitId: 4,
    utilisateurId: 105,
    note: 4,
    commentaire: "Bon rapport qualité/prix, les ressources sont variées et utiles.",
    dateCreation: "2024-11-25T11:30:00"
  }
];

// Export pour usage
if (typeof module !== 'undefined' && module.exports) {
  module.exports = { DEMO_PRODUCTS, DEMO_AVIS };
}
