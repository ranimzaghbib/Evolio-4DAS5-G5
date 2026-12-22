/**
 * Marketplace Evolio - Frontend JavaScript
 * Connexion via Gateway : http://localhost:8090/marketplace/api/...
 */

const API_BASE = 'http://localhost:8090/marketplace/api';
const GATEWAY_BASE = 'http://localhost:8090';

// État global
let allProducts = [];
let cart = JSON.parse(localStorage.getItem('evolio_cart') || '[]');

// Initialisation
document.addEventListener('DOMContentLoaded', () => {
  loadProducts();
  updateCartUI();
  setupFilters();
  setupCartButton();
});

// === CHARGEMENT DES PRODUITS ===
async function loadProducts() {
  const grid = document.getElementById('productsGrid');
  const emptyState = document.getElementById('emptyState');
  const totalProductsEl = document.getElementById('totalProducts');
  
  try {
    // ⚠️ Utiliser /catalogue pour obtenir UNIQUEMENT les produits PUBLIÉS
    console.log('🔄 Chargement du catalogue depuis:', `${API_BASE}/produits/catalogue`);
    const response = await fetch(`${API_BASE}/produits/catalogue`);
    
    console.log('📡 Réponse API:', response.status, response.statusText);
    
    if (!response.ok) {
      const errorText = await response.text();
      console.error('❌ Erreur API:', errorText);
      throw new Error(`HTTP ${response.status}: ${errorText}`);
    }
    
    allProducts = await response.json();
    console.log('✅ Produits publiés chargés:', allProducts.length, allProducts);
    
    // Mettre à jour le compteur hero
    if (totalProductsEl) {
      totalProductsEl.textContent = allProducts.length;
    }
    
    if (allProducts.length === 0) {
      grid.innerHTML = '';
      emptyState.style.display = 'block';
      return;
    }
    
    renderProducts(allProducts);
    
  } catch (error) {
    console.error('❌ Erreur chargement produits:', error);
    
    // Message d'erreur détaillé
    grid.innerHTML = `
      <div class="empty-state" style="grid-column: 1 / -1;">
        <i class="fa-solid fa-triangle-exclamation" style="color: var(--coral-ink);"></i>
        <h3>Erreur de connexion</h3>
        <p>Impossible de charger les produits.</p>
        <p style="margin-top: 10px; font-size: 14px;">
          <strong>Vérifiez que :</strong><br>
          ✓ Gateway (port 8090) est lancé<br>
          ✓ Marketplace-service (port 8083) est lancé<br>
          ✓ MySQL (port 3307) est démarré<br>
          <br>
          Erreur: ${error.message}
        </p>
        <button class="btn btn-primary" onclick="window.location.reload()" style="margin-top: 20px;">
          <i class="fa-solid fa-rotate-right"></i> Réessayer
        </button>
      </div>
    `;
    
    if (totalProductsEl) {
      totalProductsEl.textContent = '0';
    }
  }
}

// === RENDU DES PRODUITS ===
function renderProducts(products) {
  const grid = document.getElementById('productsGrid');
  const emptyState = document.getElementById('emptyState');
  
  console.log('🎨 renderProducts appelée avec', products.length, 'produits');
  console.log('🔍 Grid element:', grid);
  console.log('🔍 EmptyState element:', emptyState);
  
  if (products.length === 0) {
    grid.innerHTML = '';
    emptyState.style.display = 'block';
    return;
  }
  
  emptyState.style.display = 'none';
  
  grid.innerHTML = products.map(product => {
    const inCart = cart.some(item => item.id === product.id);
    const { icon, style } = getProductIcon(product.type);
    
    return `
      <div class="product-card" data-id="${product.id}">
        <div class="product-image">
          ${product.imageUrl ? 
            `<img src="${product.imageUrl}" alt="${product.titre}">` : 
            `<i class="${icon}" style="${style}"></i>`
          }
          <span class="product-badge badge-${product.type}">${product.type}</span>
          <span class="product-status status-${product.statut}">${product.statut}</span>
        </div>
        
        <div class="product-content">
          <h3>${product.titre}</h3>
          <p class="product-description">${product.description || 'Aucune description disponible.'}</p>
          
          <div class="product-footer">
            <div class="product-price">
              ${product.prix.toFixed(2)}<small>€</small>
            </div>
            
            <div class="product-actions">
              <button class="icon-btn" onclick="viewProduct(${product.id})" title="Voir détails">
                <i class="fa-solid fa-eye"></i>
              </button>
              <button class="icon-btn ${inCart ? 'in-cart' : ''}" 
                      onclick="toggleCart(${product.id})" 
                      title="${inCart ? 'Retirer du panier' : 'Ajouter au panier'}"
                      ${product.statut !== 'PUBLIE' ? 'disabled' : ''}>
                <i class="fa-solid fa-${inCart ? 'check' : 'cart-plus'}"></i>
              </button>
            </div>
          </div>
        </div>
      </div>
    `;
  }).join('');
  
  // Réactiver les animations reveal
  if (window.RevealOnScroll) {
    window.RevealOnScroll.refresh();
  }
}

// === ICÔNES PAR TYPE ===
function getProductIcon(type) {
  const icons = {
    'LIVRE': 'fa-solid fa-book',
    'RESUME': 'fa-solid fa-file-lines',
    'CORRIGE': 'fa-solid fa-check-circle',
    'SERIE': 'fa-solid fa-list-ol'
  };
  
  const colors = {
    'LIVRE': 'color: #10b981;',
    'RESUME': 'color: #3b82f6;',
    'CORRIGE': 'color: #8b5cf6;',
    'SERIE': 'color: #f59e0b;'
  };
  
  return { icon: icons[type] || 'fa-solid fa-cube', style: colors[type] || '' };
}

// === FILTRES ===
function setupFilters() {
  const filterType = document.getElementById('filterType');
  const searchInput = document.getElementById('searchInput');
  
  const applyFilters = () => {
    let filtered = [...allProducts];
    
    // Filtre type
    const selectedType = filterType.value;
    if (selectedType) {
      filtered = filtered.filter(p => p.type === selectedType);
    }
    
    // Recherche
    const searchTerm = searchInput.value.toLowerCase().trim();
    if (searchTerm) {
      filtered = filtered.filter(p => 
        p.titre.toLowerCase().includes(searchTerm) ||
        (p.description && p.description.toLowerCase().includes(searchTerm)) ||
        (p.matiere && p.matiere.toLowerCase().includes(searchTerm))
      );
    }
    
    renderProducts(filtered);
  };
  
  filterType.addEventListener('change', applyFilters);
  searchInput.addEventListener('input', applyFilters);
}

// === GESTION PANIER ===
function toggleCart(productId) {
  const product = allProducts.find(p => p.id === productId);
  if (!product || product.statut !== 'PUBLIE') return;
  
  const index = cart.findIndex(item => item.id === productId);
  
  if (index >= 0) {
    // Retirer du panier
    cart.splice(index, 1);
  } else {
    // Ajouter au panier
    cart.push({
      id: product.id,
      nom: product.nom,
      prix: product.prix,
      type: product.type,
      quantite: 1
    });
  }
  
  localStorage.setItem('evolio_cart', JSON.stringify(cart));
  updateCartUI();
  renderProducts(allProducts); // Re-render pour mettre à jour les boutons
}

function updateCartUI() {
  const cartCount = document.getElementById('cartCount');
  const totalItems = cart.reduce((sum, item) => sum + (item.quantite || 1), 0);
  cartCount.textContent = totalItems;
  cartCount.style.display = totalItems > 0 ? 'grid' : 'none';
}

function setupCartButton() {
  const cartBtn = document.getElementById('cartBtn');
  cartBtn.addEventListener('click', () => {
    window.location.href = 'panier.html';
  });
}

// === NAVIGATION ===
function viewProduct(productId) {
  window.location.href = `produit-detail.html?id=${productId}`;
}

// === UTILITAIRES ===
// Recharger les produits après une action (si nécessaire)
window.reloadProducts = loadProducts;
