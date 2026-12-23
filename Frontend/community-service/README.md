# community-service (frontend)

Partie Communauté d'Evolio, construite sur le même modèle que course-service :
mêmes fichiers partagés (shared/base.css, reveal.js), même navbar et même footer, mêmes classes (btn, eyebrow, reveal).

## Fichiers
- index.html        : page (navbar + <main id="app"> + footer)
- community-api.js  : appels HTTP vers l'API Gateway + utilisateur connecté (window.EvolioCommunity)
- community.js      : affichage des 3 vues
- community.css     : styles (préfixe cm-)

## Vues
- index.html               : discussions (recherche, nouvelle discussion)
- index.html?id=3          : détail (réponses, avis, modifier / supprimer, signaler)
- index.html?view=reports  : signalements (admin) : filtre + Traité / Rejeter

## À adapter (community-api.js, en haut du fichier)
- BASE : URL de la gateway (http://localhost:8090/api/community)
- USER_KEY : clé du localStorage où le login stocke l'utilisateur ({ id, username, role })

## Lien dans la navbar
Dans navbar/navbar.js, ajoute un lien vers ../community-service/index.html (comme pour Mes cours).

## Tester sans login (console F12)
localStorage.setItem('user', JSON.stringify({ id: 1, username: 'etudiant', role: 'STUDENT' }))
localStorage.setItem('user', JSON.stringify({ id: 3, username: 'admin', role: 'ADMIN' }))

## CORS
L'origine de la page (ex. Live Server : http://127.0.0.1:5500) doit être autorisée dans le globalcors de la gateway.
