# Marketplace Testing Guide

## 🚀 Setup & Start Services

### **Prerequisites:**
- MySQL running on port 3307 (XAMPP)
- Java 21 installed
- Eureka needs to start first, then Gateway, then Marketplace

### **Start Services (3 terminals):**

**Terminal 1 - Eureka:**
```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
mvn spring-boot:run -f Backend/eureka-server/pom.xml
```
Wait for startup complete (should see "Eureka started" or similar)

**Terminal 2 - Gateway (wait 15 seconds after Eureka starts):**
```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
mvn spring-boot:run -f Backend/Gateway/pom.xml
```
Wait for startup complete

**Terminal 3 - Marketplace (wait 15 seconds after Gateway starts):**
```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
mvn spring-boot:run -f Backend/marketplace-service/pom.xml
```

**Check Services Running:**
- Eureka: http://localhost:8761 (should show 3 services registered)
- Gateway: http://localhost:8090
- Marketplace: http://localhost:8083

## ✅ Test Student Marketplace View

### **1. Open Marketplace Homepage**
- Open `Frontend/homepage/index.html` in browser
- Click "Marketplace" in navbar (or navigate to marketplace view)
- **Should see:**
  - ✅ Beautiful hero section with "Ressources pédagogiques **premium**"
  - ✅ Description text
  - ✅ 3 stat items (product count, 100% free, +500 users)
  - ✅ 4 floating animated cards (Livres, Résumés, Corrigés, Séries)
  - ✅ Search & filter section below hero
  - ✅ 2 product cards in grid (LIVRE and RESUME from database)

### **2. Test Filters**
- **Type filter:** Select "LIVRE", should show 1 product
- **Type filter:** Select "Résumés", should show 1 product
- **Type filter:** Select "Tous les types", should show 2 products
- **Search:** Type "Math", should filter products

### **3. Product Cards**
- Each card shows:
  - ✅ Product image/icon
  - ✅ Type badge (green for LIVRE, blue for RESUME)
  - ✅ Title
  - ✅ Description (truncated)
  - ✅ Price
  - ✅ View button (eye icon)
  - ✅ Cart button (cart icon)

### **4. Test Product Detail**
- Click product card or "view" button
- Should show (in separate page or modal):
  - Full product details
  - Description
  - Type, price, level, subject

## 🔐 Test Admin Interface

### **1. Navigate to Admin**
- Click "Admin" button in navbar
- Should navigate to `/marketplace-service/admin.html`
- **Should see:**
  - ✅ "Espace Admin / Professeur" heading
  - ✅ 2 tabs: "Créer un produit" and "Mes produits"
  - ✅ "Créer un produit" tab active by default

### **2. Test Create Product Form**
- **Fill form:**
  - Titre: "Chimie Avancée"
  - Type: "SERIE"
  - Matière: "Chimie"
  - Niveau: "Terminale S"
  - Prix: "9.99"
  - Description: "Une série d'exercices complète..."
  - Fichier URL: (optional)

- **Submit form:**
  - Click "Créer la ressource" button
  - **Should see:**
    - ✅ Success notification
    - ✅ Form resets
    - ✅ Tab automatically switches to "Mes produits"
    - ✅ New product appears in list as BROUILLON

### **3. Test Product List**
- **On "Mes produits" tab:**
  - ✅ Table shows all created products
  - ✅ Each product has: Title, Type badge, Price, Status badge, Actions

- **Status filter buttons:**
  - Click "Brouillons" → shows BROUILLON products only
  - Click "En attente" → shows EN_ATTENTE products only
  - Click "Publiés" → shows PUBLIE products only
  - Click "Tous" → shows all products

### **4. Test Product Detail Modal**
- Click product row or eye icon
- Modal opens showing:
  - ✅ Full product info
  - ✅ Type, Status, Price badges
  - ✅ Description, Subject, Level
  - ✅ File link (if URL provided)
  - ✅ Workflow status explanation
  - ✅ Available actions (Submit for validation)

### **5. Test Submit for Validation**
- Create a new product (should be BROUILLON)
- In "Mes produits" list, click the submit button (plane icon) OR
- Open product detail modal and click "Soumettre pour validation"
- **Should:**
  - ✅ Show confirmation dialog
  - ✅ Change status from BROUILLON to EN_ATTENTE
  - ✅ Refresh list
  - ✅ Show updated status badge

## 🔍 Check Browser Console

**Expected to see logs like:**
```
🔄 Chargement du catalogue depuis: http://localhost:8090/marketplace/api/produits/catalogue
📡 Réponse API: 200 OK
✅ Produits publiés chargés: 2 Array(2)
```

**Or for admin:**
```
🔄 Chargement de tous les produits...
📡 Réponse: 200
✅ Produits chargés: 3
📤 Envoi du produit: {...}
📡 Réponse: 201
✅ Produit créé: {...}
```

## ⚠️ Common Issues & Fixes

### **Issue: Products not showing in marketplace**
- **Cause:** Marketplace service not running or database empty
- **Fix:** 
  1. Check Eureka dashboard (localhost:8761) - should show 3 services
  2. Check database has products with statut=PUBLIE
  3. Check browser console for errors

### **Issue: "Cannot read properties of undefined (reading 'load')"**
- **Cause:** Navbar script loading issue
- **Fix:** Ensure `shared/courses-api.js` is loaded before navbar

### **Issue: HTTP 503 Service Unavailable**
- **Cause:** CORS or missing service
- **Fix:**
  1. All 3 services must be running
  2. Wait 20 seconds for all to register with Eureka
  3. Clear browser cache

### **Issue: Admin form submission not working**
- **Cause:** VendeurId validation or wrong port
- **Fix:**
  1. Check Gateway is running on 8090
  2. Check database user has INSERT permission
  3. Check browser console for HTTP error details

## 📊 Database Verification

**Check MySQL for products:**
```sql
SELECT id, titre, type, statut, vendeur_id FROM produits;
```

**Expected output:**
```
| id | titre                        | type    | statut  | vendeur_id |
|----|------------------------------|---------|---------|------------|
| 1  | Résumé Mathématiques T...   | RESUME  | PUBLIE  | 1          |
| 2  | Mathématiques Terminale     | LIVRE   | PUBLIE  | 1          |
| 3  | Chimie Avancée (new)        | SERIE   | BROUILLON | 1        |
```

## 🎯 Test Scenarios

### **Scenario 1: Student Journey**
1. Open marketplace
2. See hero with beautiful design ✅
3. See 2 published products ✅
4. Filter by type ✅
5. Search for products ✅
6. Click product to view details ✅

### **Scenario 2: Admin Creates & Submits**
1. Go to Admin interface ✅
2. Create new product (BROUILLON) ✅
3. See in product list ✅
4. Submit for validation (→ EN_ATTENTE) ✅
5. Can't edit EN_ATTENTE products ✅

### **Scenario 3: Filter Management**
1. Create multiple products with different statuses ✅
2. Filter by each status independently ✅
3. Each filter shows only relevant products ✅

## 📱 Responsive Design Testing

Test on different screen sizes:
- **Desktop (1200px+):** All elements visible, full layout
- **Tablet (768px-1199px):** Responsive grid, stacked filters
- **Mobile (< 768px):** Single column, hamburger menu, mobile-optimized

## 🎨 Visual Validation

### **Hero Section:**
- [ ] Title has teal highlight on "premium"
- [ ] Stats cards are visible and readable
- [ ] Floating cards animate smoothly
- [ ] Colors follow theme (Teal #108072, Lime #d4f259)

### **Admin Form:**
- [ ] Form fields properly styled
- [ ] Focus states show teal highlight
- [ ] Labels have icons
- [ ] Submit button is prominent

### **Product Table:**
- [ ] Type badges are color-coded
- [ ] Status badges show correct colors
- [ ] Action buttons visible and clickable
- [ ] Hover effects work smoothly

## ✨ Final Checklist

- [ ] Services running and registered with Eureka
- [ ] Database has test products
- [ ] Marketplace hero section displays beautifully
- [ ] Products load in student view
- [ ] Admin interface accessible
- [ ] Product creation works
- [ ] Status filter works
- [ ] Submit for validation works
- [ ] No console errors
- [ ] Responsive on mobile
- [ ] Theme colors consistent

---

**When all checks pass, the marketplace is ready for production!** 🚀
