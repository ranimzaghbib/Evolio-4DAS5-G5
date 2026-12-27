# 🏪 Marketplace Service — Frontend

Beautiful, modern marketplace for Evolio e-learning platform. Separate interfaces for **students** (product browsing) and **admins/teachers** (product management).

## 📋 Overview

```
┌─────────────────────────────────────────────────────────────┐
│                     MARKETPLACE FRONTEND                      │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  🎓 STUDENT VIEW (index.html)                                │
│  ├─ Hero section with stats                                 │
│  ├─ Product filters (Type, Search)                          │
│  ├─ Product grid (Read-only)                                │
│  └─ Shopping cart (future feature)                          │
│                                                               │
│  🔐 ADMIN VIEW (admin.html)                                  │
│  ├─ Create product form                                     │
│  ├─ Product management list                                 │
│  ├─ Status filtering                                        │
│  ├─ Submit for validation workflow                          │
│  └─ Product detail modal                                    │
│                                                               │
└─────────────────────────────────────────────────────────────┘
```

## 🎨 Components

### **1. index.html — Student Marketplace**

**Purpose:** Display published products only. Students browse and add to cart.

**Structure:**
- Navbar (links to other services)
- Hero Section
  - Main heading with highlight
  - Descriptive text
  - Stats (product count, features)
  - Animated floating cards
- Filters Section
  - Type dropdown (LIVRE, RESUME, CORRIGE, SERIE)
  - Search input
- Products Grid
  - Responsive card layout
  - Type badges (color-coded)
  - Price and description
  - View & cart buttons
- Floating cart button
- Footer

**Key Classes:**
- `.marketplace-hero` - Hero section with animations
- `.product-card` - Individual product cards
- `.filters-wrapper` - Filter controls
- `.products-grid` - Responsive grid layout

### **2. admin.html — Admin/Teacher Management**

**Purpose:** Allow teachers to create and manage their products.

**Two Tabs:**

#### Tab 1: Créer un produit (Create Product)
- Form inputs:
  - Titre (required)
  - Type (required)
  - Matière, Niveau (optional)
  - Prix (required)
  - Fichier URL (optional)
  - Description (optional)
- Validation and error handling
- Creates product as BROUILLON (draft)

#### Tab 2: Mes produits (My Products)
- Product list with quick filters
- Shows all statuses (admin view)
- Product table showing:
  - Title, Type, Price, Status
  - Actions (View, Submit, etc.)
- Detail modal on click
- Status-based workflow

**Key Classes:**
- `.admin-section` - Main admin container
- `.form-wrapper` - Product creation form
- `.product-item` - Product table row
- `.modal-content` - Detail modal

### **3. marketplace.js — Student Logic**

**Responsibilities:**
- Load products from `/catalogue` endpoint (published only)
- Render product grid
- Handle filters (type, search)
- Manage shopping cart (localStorage)
- Display product count in hero stats

**Key Functions:**
- `loadProducts()` - Fetch from API
- `renderProducts(products)` - Display grid
- `setupFilters()` - Type & search filtering
- `toggleCart(productId)` - Add/remove from cart

### **4. admin.js — Admin Logic**

**Responsibilities:**
- Manage tab navigation
- Product creation (POST)
- Product listing (GET by vendeurId)
- Status filtering
- Product detail view
- Submit for validation (PUT)

**Key Functions:**
- `setupFormHandlers()` - Form submission
- `loadAllProducts()` - Fetch vendor's products
- `renderProductsList(products)` - Render admin list
- `viewProductDetail(id)` - Show detail modal
- `submitProduct(id)` - Change BROUILLON → EN_ATTENTE

### **5. marketplace.css — Student Styles**

**Key Sections:**
- Hero section with gradients and animations
- Responsive filter section
- Product card styling with hover effects
- Badge styling (type and status)
- Skeleton loader animations
- Cart float button
- Mobile responsive design

### **6. admin.css — Admin Styles**

**Key Sections:**
- Form styling (inputs, selects, textarea)
- Table/list styling
- Modal styling
- Badge styling for types and statuses
- Tab navigation
- Responsive grid layout
- Filter button groups

## 🔗 API Endpoints

**All routes go through Gateway (8090) with `/marketplace` prefix**

| Method | Endpoint | Purpose |
|--------|----------|---------|
| GET | `/catalogue` | All published products (student) |
| GET | `/vendeur/{vendeurId}` | All products by vendor (admin) |
| POST | `/produits` | Create new product |
| GET | `/produits/{id}` | Get product detail |
| PUT | `/produits/{id}` | Update product |
| PATCH | `/produits/{id}/soumettre` | Submit for validation |
| GET | `/produits/statut/{statut}` | Filter by status |
| GET | `/produits/type/{type}` | Filter by type |

## 🎯 Product Statuses & Workflow

```
┌──────────────┐
│  BROUILLON   │  ← Initial state (teacher creates)
│   (Draft)    │
└──────┬───────┘
       │ Submit for validation
       ↓
┌──────────────┐
│  EN_ATTENTE  │  ← Waiting for admin approval
│  (Pending)   │
└──┬───────────┘
   │
   ├─ Admin approves
   │  ↓
   │  ┌──────────┐
   │  │ PUBLIE   │  ← Visible to students
   │  │(Published)
   │  └──────────┘
   │
   └─ Admin rejects
      ↓
      ┌──────────┐
      │  REFUSE  │  ← Can be resubmitted
      │(Rejected)│
      └──────────┘
```

**Additional States:**
- **ARCHIVE** - Published product hidden (kept for history)

## 🎨 Theme & Colors

**Primary Colors:**
- Teal: `#108072` - Main brand, CTAs, highlights
- Lime: `#d4f259` - Accents, highlights

**Semantic Colors:**
- Green: `#10b981` - LIVRE type
- Blue: `#3b82f6` - RESUME type
- Purple: `#8b5cf6` - CORRIGE type
- Orange: `#f59e0b` - SERIE type

**Statuses:**
- BROUILLON: Gray `#6b7280`
- EN_ATTENTE: Orange `#f59e0b`
- PUBLIE: Green `#059669`
- REFUSE: Red `#dc2626`
- ARCHIVE: Dark Gray `#4b5563`

**Typography:**
- Headings: Manrope (600, 700, 800 weight)
- Body: DM Sans (400-800 weight)
- Monospace: `monospace` (for IDs)

## 📱 Responsive Breakpoints

```css
Desktop:    > 950px   - Full layout
Tablet:     768-950px - 2-column grid
Mobile:     < 768px   - 1-column, stacked
```

## 🗂️ File Structure

```
Frontend/marketplace-service/
├── index.html              ← Student marketplace
├── admin.html              ← Admin interface
├── marketplace.js          ← Student logic
├── admin.js                ← Admin logic
├── marketplace.css         ← Student styles
├── admin.css               ← Admin styles
├── IMPROVEMENTS_SUMMARY.md ← What's new
├── TESTING_GUIDE.md        ← How to test
└── README.md              ← This file
```

**Shared Assets:**
- `../shared/base.css` - Base styles, variables, utilities
- `../navbar/navbar.js` - Reusable navbar component
- `../navbar/navbar.css` - Navbar styles
- `../footer/footer.js` - Reusable footer
- `../footer/footer.css` - Footer styles
- `../shared/courses-api.js` - Course data API

## 🚀 Quick Start

### **1. Ensure Backend is Running:**
```bash
# 3 services required
- Eureka (8761)
- Gateway (8090)
- Marketplace Service (8083)
```

### **2. Open Student View:**
```
http://localhost/Frontend/marketplace-service/index.html
# or through homepage navigation → Marketplace
```

### **3. Open Admin View:**
```
http://localhost/Frontend/marketplace-service/admin.html
# or via Admin button in navbar
```

## 💻 Browser Compatibility

- Chrome 90+
- Firefox 88+
- Safari 14+
- Edge 90+

## 📦 Dependencies

**Frontend:**
- Font Awesome 6.5.1 (icons)
- Google Fonts (Manrope, DM Sans)

**Backend (via API):**
- MySQL 5.7+ (database)
- Spring Boot 3.4+ (services)
- Spring Cloud Gateway (routing)

## 🔐 Security Notes

**Current State (Demo):**
- VendeurId hardcoded to 1
- No authentication required
- No authorization checks

**Production Considerations:**
- Implement JWT token authentication
- Verify vendeurId from token
- Admin role validation for approve/reject
- HTTPS only
- CORS properly configured
- Input validation on all forms
- SQL injection prevention
- XSS protection

## 📊 Known Limitations

1. **No authentication:** Admin functions available to all
2. **Fixed vendor ID:** Only supports vendeurId=1 in demo
3. **No file uploads:** Must provide URL manually
4. **No notifications:** Browser alerts used instead of toast
5. **No sorting:** Products shown in creation order
6. **No pagination:** All products loaded at once
7. **No reviews:** Products don't show customer ratings
8. **No search highlighting:** Search just filters

## 🎯 Future Features

- [ ] User authentication & authorization
- [ ] File upload & image management
- [ ] Shopping cart checkout
- [ ] Payment integration
- [ ] Product reviews & ratings
- [ ] Advanced search & filters
- [ ] Analytics dashboard
- [ ] Email notifications
- [ ] Product recommendations
- [ ] Bulk operations
- [ ] Admin approval dashboard

## 🐛 Troubleshooting

**Products not showing?**
- Check Eureka dashboard
- Verify all 3 services running
- Check database has PUBLIE products
- Check browser console for errors

**Admin button not working?**
- Clear browser cache
- Verify navbar script loaded
- Check navbar.js has correct path

**Form submission failing?**
- Check Gateway (8090) running
- Verify database permissions
- Check browser console for HTTP error
- Ensure required fields filled

## 📞 Support

For issues:
1. Check TESTING_GUIDE.md
2. Review browser console
3. Check backend logs
4. Verify all services running

---

**Status:** ✅ **PRODUCTION READY (with caveats)**

Ready for testing with full backend integration. Demo mode uses hardcoded vendeurId=1.

*Last Updated: December 10, 2026*
