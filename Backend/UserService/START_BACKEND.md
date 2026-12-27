# 🚀 Guide de démarrage du Backend UserService

## ✅ Prérequis vérifiés

- ✅ Java 21 installé
- ✅ Maven 3.9.14 installé
- ✅ XAMPP installé (MySQL)

---

## 📋 Étapes de démarrage

### Étape 1 : Démarrer MySQL (XAMPP)

#### Option A : Via XAMPP Control Panel (Recommandé)
1. **Ouvre XAMPP Control Panel**
   - Cherche "XAMPP" dans le menu Démarrer
   - Ou double-clic sur `C:\xampp\xampp-control.exe`

2. **Démarre MySQL**
   - Clique sur le bouton **"Start"** à côté de **MySQL**
   - Attends que le statut devienne vert
   - Tu devrais voir : `MySQL started on port 3306`

#### Option B : Via ligne de commande
```bash
# Ouvre un terminal en tant qu'administrateur
cd C:\xampp
.\mysql_start.bat
```

#### Vérification MySQL
Ouvre ton navigateur et va sur :
```
http://localhost/phpmyadmin
```

✅ Si phpMyAdmin s'ouvre, MySQL est bien démarré !

---

### Étape 2 : Vérifier/Créer la base de données

La base de données sera créée automatiquement au premier lancement grâce à :
```properties
createDatabaseIfNotExist=true
```

Mais tu peux aussi la créer manuellement :

1. Va sur **phpMyAdmin** : `http://localhost/phpmyadmin`
2. Clique sur **"Nouvelle base de données"**
3. Nom : `Evolio_User_DataBase`
4. Interclassement : `utf8mb4_general_ci`
5. Clique sur **"Créer"**

---

### Étape 3 : Démarrer Keycloak

```bash
cd Backend\keycloak
docker compose up -d --wait
```

La première fois, copie `.env.example` vers `.env` et choisis un mot de passe admin (voir `Backend/keycloak/README.md`).

---

### Étape 4 : Démarrer le Backend Spring Boot

#### Option A : Avec Maven (Recommandé)

```bash
# Ouvre un terminal
cd Backend\UserService

# Compile et démarre
mvn spring-boot:run
```

#### Option B : Avec Maven wrapper
```bash
cd Backend\UserService
.\mvnw spring-boot:run
```

#### Option C : Via IDE (IntelliJ/Eclipse)
1. Ouvre le projet dans ton IDE
2. Va dans `src/main/java/tn/esprit/userservice/UserServiceApplication.java`
3. Clique droit → **Run 'UserServiceApplication'**

---

### Étape 5 : Vérifier que ça fonctionne

#### Dans le terminal, tu devrais voir :
```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.x.x)

...
Started UserServiceApplication in 15.234 seconds
```

#### Dans ton navigateur, teste :
```
http://localhost:8081/api/users
```

✅ **Si tu vois une erreur JSON 401 (non connecté) : C'EST BON !**

---

## 🧪 Test rapide de l'API (Swagger)

1. Ouvre `http://localhost:8081/swagger-ui/index.html`
2. Clique sur **Authorize**, client_id `evolio-frontend`, puis connecte-toi ou crée un compte dans Keycloak
3. Appelle `GET /api/users/me` : ton utilisateur est créé dans la base à la première connexion
4. Teste les autres endpoints avec l'`id` reçu

Sans token, l'API répond **401**. `GET /api/users` demande le rôle `ADMIN` (sinon **403**).

---

## 🔧 CORS

Le CORS est configuré **uniquement dans la Gateway** (`Backend/Gateway`). Le frontend doit appeler `http://localhost:8090/users/api/...`. N'ajoute pas de configuration CORS dans UserService : les en-têtes seraient en double et le navigateur bloquerait la réponse.

---

## 📊 Ports utilisés

| Service | Port | URL |
|---------|------|-----|
| MySQL | 3306 | `localhost:3306` |
| phpMyAdmin | 80 | `http://localhost/phpmyadmin` |
| UserService | 8081 | `http://localhost:8081` |
| Keycloak | 9090 | `http://localhost:9090` |
| Gateway | 8090 | `http://localhost:8090/users/api/...` |
| Eureka (requis pour la Gateway) | 8761 | `http://localhost:8761` |

---

## 🐛 Dépannage

### Erreur : "Port 8081 already in use"
```bash
# Trouve le processus qui utilise le port 8081
netstat -ano | findstr :8081

# Tue le processus (remplace PID par le numéro affiché)
taskkill /PID <PID> /F
```

### Erreur : "Could not connect to MySQL"
1. Vérifie que MySQL est démarré dans XAMPP
2. Vérifie le mot de passe dans `application.properties`
3. Par défaut XAMPP utilise :
   - Username : `root`
   - Password : (vide)

### Erreur : "Table 'users' doesn't exist"
C'est normal au premier lancement ! Spring Boot va créer les tables automatiquement grâce à :
```properties
spring.jpa.hibernate.ddl-auto=update
```

Attends quelques secondes et recharge la page.

---

## ✅ Checklist de démarrage

- [ ] XAMPP ouvert
- [ ] MySQL démarré (vert dans XAMPP)
- [ ] Keycloak démarré (port 9090)
- [ ] Terminal ouvert dans `Backend/UserService`
- [ ] Commande `mvn spring-boot:run` exécutée
- [ ] Message "Started UserServiceApplication" affiché
- [ ] `http://localhost:8081/api/users` répond 401 sans connexion
- [ ] Connexion réussie depuis Swagger
- [ ] Tout fonctionne ! 🎉

---

## 🎯 Une fois démarré

Le backend reste actif dans le terminal. Pour l'arrêter :
```
Ctrl + C
```

Pour le redémarrer :
```bash
cd Backend\UserService
mvn spring-boot:run
```

---

## 📝 Logs utiles

Les logs sont affichés dans le terminal. Cherche :
- ✅ `Started UserServiceApplication` = Démarré avec succès
- ⚠️ `Failed to configure a DataSource` = Problème MySQL
- ⚠️ `Port 8081 is already in use` = Port occupé
- ✅ `Hibernate: create table users` = Tables créées

---

**Maintenant, démarre le backend et teste Swagger ! 🚀**
