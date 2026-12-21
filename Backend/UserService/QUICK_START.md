# ⚡ Démarrage Rapide - 3 étapes

## 1️⃣ Démarre MySQL (XAMPP)

**Double-clic sur :**
```
C:\xampp\xampp-control.exe
```

**Clique sur "Start" à côté de MySQL**

✅ Attends que ça devienne **VERT**

---

## 2️⃣ Démarre le Backend

**Double-clic sur :**
```
Backend\UserService\start-backend.bat
```

✅ Attends de voir :
```
Started UserServiceApplication in X seconds
```

---

## 3️⃣ Teste le Frontend

**Ouvre dans ton navigateur :**
```
Frontend\homepage\index.html
```

**Clique sur "Connexion" → "S'inscrire"**

✅ Remplis le formulaire et crée ton compte !

---

## ✅ Vérification rapide

### Le backend fonctionne si :

Ouvre dans ton navigateur :
```
http://localhost:8085/api/users
```

Tu dois voir : `[]` ou une liste d'utilisateurs

---

## 🐛 Problème ?

### MySQL ne démarre pas dans XAMPP
- Ferme Skype (il utilise le port 3306)
- Ou change le port MySQL dans XAMPP config

### Erreur "Port 8085 already in use"
```bash
# Trouve et tue le processus
netstat -ano | findstr :8085
taskkill /PID <numero_affiche> /F
```

### Le frontend dit "Failed to fetch"
1. Vérifie que MySQL est démarré (XAMPP)
2. Vérifie que le backend est démarré
3. Vérifie que `http://localhost:8085/api/users` fonctionne

---

## 🎯 C'est tout !

**Si tu vois "Started UserServiceApplication" :**
✅ **Le backend fonctionne !**

**Maintenant teste la création de compte depuis le frontend !**

---

**Besoin d'aide ? Ouvre `START_BACKEND.md` pour plus de détails.**
