# ⚡ Démarrage Rapide - 4 étapes

## 1️⃣ Démarre MySQL (XAMPP)

**Double-clic sur :**
```
C:\xampp\xampp-control.exe
```

**Clique sur "Start" à côté de MySQL**

✅ Attends que ça devienne **VERT**

---

## 2️⃣ Démarre Keycloak (Docker Desktop doit être lancé)

```bash
cd Backend\keycloak
docker compose up -d --wait
```

La première fois, copie `.env.example` vers `.env` et choisis un mot de passe admin (voir `Backend/keycloak/README.md`).

---

## 3️⃣ Démarre le Backend

**Double-clic sur :**
```
Backend\UserService\start-backend.bat
```

✅ Attends de voir :
```
Started UserServiceApplication in X seconds
```

---

## 4️⃣ Teste l'API avec Swagger

1. Ouvre `http://localhost:8081/swagger-ui/index.html`
2. Clique sur **Authorize**, client_id `evolio-frontend`, puis connecte-toi ou crée un compte dans Keycloak
3. Appelle `GET /api/users/me` : ton utilisateur est créé dans la base à la première connexion
4. Teste les autres endpoints avec l'`id` reçu

Sans token, l'API répond **401**. `GET /api/users` demande le rôle `ADMIN` (sinon **403**).

---

## ✅ Vérification rapide

### Le backend fonctionne si :

`http://localhost:8081/api/users` affiche une erreur JSON **401** quand tu n'es pas connecté.

---

## 🐛 Problème ?

### MySQL ne démarre pas dans XAMPP
- Ferme Skype (il utilise le port 3306)
- Ou change le port MySQL dans XAMPP config

### Erreur "Port 8081 already in use"
```bash
# Trouve et tue le processus
netstat -ano | findstr :8081
taskkill /PID <numero_affiche> /F
```

### Le frontend dit "Failed to fetch"
1. Vérifie que MySQL, Keycloak, Eureka, la Gateway et le backend sont démarrés
2. Appelle l'API par la Gateway : `http://localhost:8090/users/api/users/...`
3. Ouvre la page avec `http://localhost:5500`, pas en double-cliquant sur le fichier

---

## 🎯 C'est tout !

**Si tu vois "Started UserServiceApplication" :**
✅ **Le backend fonctionne !**

**Maintenant connecte-toi depuis Swagger !**

---

**Besoin d'aide ? Ouvre `START_BACKEND.md` pour plus de détails.**
