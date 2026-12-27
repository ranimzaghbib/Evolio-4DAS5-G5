/**
 * Admin Interface - Gestion des produits Marketplace
 * Connexion via Gateway : http://localhost:8090/marketplace/api/...
 */

const API_BASE = 'http://localhost:8090/marketplace/api';
const GATEWAY_BASE = 'http://localhost:8090';

// Pour la démo: vendeurId = 1 (à remplacer par auth)
const CURRENT_VENDEUR_ID = 1;

// État global
let allProducts = [];
let filteredProducts = [];
let currentStatusFilter = '';

// Initialisation
document.addEventListener('DOMContentLoaded', () => {
  setupTabsNavigation();
  setupFormHandlers();
  setupListFilters();
  loadAllProducts();
});

// === NAVIGATION ONGLETS ===
function setupTabsNavigation() {
  const tabBtns = document.querySelectorAll('.tab-btn');
  
  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      switchTab(btn.dataset.tab);
    });
  });
}

function switchTab(tabName) {
  // Mettre à jour les boutons
  document.querySelectorAll('.tab-btn').forEach(btn => {
    btn.classList.toggle('is-active', btn.dataset.tab === tabName);
  });
  
  // Mettre à jour les contenus
  document.querySelectorAll('.tab-content').forEach(content => {
    content.classList.toggle('is-active', content.id === `tab-${tabName}`);
  });
  
  // Si on va à la liste, recharger
  if (tabName === 'list') {
    loadAllProducts();
  }
}

// === FORMULAIRE CRÉATION ===
function setupFormHandlers() {
  const form = document.getElementById('createProductForm');
  
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    
    // Récupérer les données
    const formData = new FormData(form);
    const titre = formData.get('titre').trim();
    const type = formData.get('type').trim();
    const prix = parseFloat(formData.get('prix')) || 0;
    const description = formData.get('description').trim();
    const matiere = formData.get('matiere').trim();
    const niveau = formData.get('niveau').trim();
    const fichierUrl = formData.get('fichierUrl').trim();
    
    // Validation
    if (!titre) {
      showError('Le titre est obligatoire');
      return;
    }
    if (!type) {
      showError('Veuillez sélectionner un type');
      return;
    }
    if (prix < 0) {
      showError('Le prix doit être positif');
      return;
    }
    
    // Préparer le payload
    const payload = {
      vendeurId: CURRENT_VENDEUR_ID,
      titre,
      type,
      prix,
      description: description || null,
      matiere: matiere || null,
      niveau: niveau || null,
      fichierUrl: fichierUrl || null,
      statut: 'BROUILLON' // Statut initial
    };
    
    console.log('📤 Envoi du produit:', payload);
    
    try {
      const response = await fetch(`${API_BASE}/produits`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      });
      
      console.log('📡 Réponse:', response.status, response.statusText);
      
      if (!response.ok) {
        const errorData = await response.json();
        console.error('❌ Erreur API:', errorData);
        
        if (errorData.errors) {
          const errorMsg = Object.values(errorData.errors).join(', ');
          showError(errorMsg);
        } else {
          showError(errorData.message || 'Erreur lors de la création');
        }
        return;
      }
      
      const newProduct = await response.json();
      console.log('✅ Produit créé:', newProduct);
      
      // Afficher le succès
      showSuccess(`Produit "${titre}" créé avec succès en tant que BROUILLON!`);
      
      // Réinitialiser le formulaire
      form.reset();
      
      // Aller à la liste après 2s
      setTimeout(() => {
        switchTab('list');
        loadAllProducts();
      }, 1500);
      
    } catch (error) {
      console.error('❌ Erreur:', error);
      showError(`Erreur: ${error.message}`);
    }
  });
}

// === CHARGEMENT DES PRODUITS ===
async function loadAllProducts() {
  const listContainer = document.getElementById('productsList');
  
  try {
    console.log('🔄 Chargement de tous les produits...');
    
    // Récupérer TOUS les produits (admin voit tout son contenu)
    const response = await fetch(`${API_BASE}/produits/vendeur/${CURRENT_VENDEUR_ID}`);
    
    console.log('📡 Réponse:', response.status);
    
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    
    allProducts = await response.json();
    console.log('✅ Produits chargés:', allProducts.length, allProducts);
    
    currentStatusFilter = '';
    renderProductsList(allProducts);
    
  } catch (error) {
    console.error('❌ Erreur chargement:', error);
    
    listContainer.innerHTML = `
      <div class="empty-list">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <p><strong>Erreur:</strong> ${error.message}</p>
        <p style="margin-top: 10px; font-size: 12px;">
          Vérifiez que Gateway (8090) et Marketplace (8083) sont démarrés.
        </p>
      </div>
    `;
  }
}

// === RENDU LISTE PRODUITS ===
function renderProductsList(products) {
  const listContainer = document.getElementById('productsList');
  
  if (products.length === 0) {
    listContainer.innerHTML = `
      <div class="empty-list">
        <i class="fa-solid fa-inbox"></i>
        <p>Aucun produit créé. <a href="javascript:switchTab('create')">Créer un produit →</a></p>
      </div>
    `;
    return;
  }
  
  listContainer.innerHTML = products.map(product => {
    const icon = getProductIcon(product.type);
    
    return `
      <div class="product-item" data-id="${product.id}">
        <div class="product-item-info">
          <div class="product-item-title">
            <i class="${icon}"></i>
            ${product.titre}
          </div>
          <div class="product-item-meta">
            ${product.matiere ? `<span><i class="fa-solid fa-bookmark"></i> ${product.matiere}</span>` : ''}
            ${product.niveau ? `<span><i class="fa-solid fa-graduation-cap"></i> ${product.niveau}</span>` : ''}
          </div>
        </div>
        
        <div class="product-item-type">
          <span class="type-badge type-${product.type}">${product.type}</span>
        </div>
        
        <div class="product-item-price">
          <span class="price-text">${product.prix.toFixed(2)}€</span>
        </div>
        
        <div class="product-item-status">
          <span class="status-badge status-${product.statut}">${product.statut}</span>
        </div>
        
        <div class="product-item-actions">
          <button class="action-btn" title="Voir/Modifier" onclick="viewProductDetail(${product.id})">
            <i class="fa-solid fa-eye"></i>
          </button>
          ${product.statut === 'BROUILLON' ? `
            <button class="action-btn" title="Soumettre pour validation" onclick="submitProduct(${product.id})">
              <i class="fa-solid fa-paper-plane"></i>
            </button>
          ` : ''}
        </div>
      </div>
    `;
  }).join('');
}

// === FILTRES LISTE ===
function setupListFilters() {
  const filterBtns = document.querySelectorAll('.filter-btn');
  
  filterBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      const status = btn.dataset.status;
      currentStatusFilter = status;
      
      // Mettre à jour l'UI
      filterBtns.forEach(b => b.classList.remove('is-active'));
      btn.classList.add('is-active');
      
      // Filtrer les produits
      const filtered = status 
        ? allProducts.filter(p => p.statut === status)
        : allProducts;
      
      renderProductsList(filtered);
    });
  });
}

// === DÉTAIL PRODUIT ===
function viewProductDetail(productId) {
  const product = allProducts.find(p => p.id === productId);
  if (!product) return;
  
  const modal = document.getElementById('productModal');
  const modalTitle = document.getElementById('modalTitle');
  const modalBody = document.getElementById('modalBody');
  
  modalTitle.textContent = `${product.titre}`;
  
  modalBody.innerHTML = `
    <div class="modal-detail">
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 24px;">
        <div>
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Type</strong>
          <p style="font-size: 16px; margin: 8px 0 0 0;">
            <span class="type-badge type-${product.type}">${product.type}</span>
          </p>
        </div>
        
        <div>
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Statut</strong>
          <p style="font-size: 16px; margin: 8px 0 0 0;">
            <span class="status-badge status-${product.statut}">${product.statut}</span>
          </p>
        </div>
        
        <div>
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Prix</strong>
          <p style="font: 700 18px 'Manrope', sans-serif; color: var(--teal); margin: 8px 0 0 0;">
            ${product.prix.toFixed(2)}€
          </p>
        </div>
        
        <div>
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">ID</strong>
          <p style="font-size: 14px; margin: 8px 0 0 0; font-family: monospace; color: var(--muted);">
            ${product.id}
          </p>
        </div>
      </div>
      
      ${product.matiere ? `
        <div style="margin-bottom: 16px;">
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Matière</strong>
          <p style="margin: 6px 0 0 0;">${product.matiere}</p>
        </div>
      ` : ''}
      
      ${product.niveau ? `
        <div style="margin-bottom: 16px;">
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Niveau</strong>
          <p style="margin: 6px 0 0 0;">${product.niveau}</p>
        </div>
      ` : ''}
      
      ${product.description ? `
        <div style="margin-bottom: 16px;">
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Description</strong>
          <p style="margin: 6px 0 0 0; line-height: 1.6; color: var(--muted);">${product.description}</p>
        </div>
      ` : ''}
      
      ${product.fichierUrl ? `
        <div style="margin-bottom: 16px;">
          <strong style="color: var(--muted); font-size: 12px; text-transform: uppercase;">Fichier</strong>
          <p style="margin: 6px 0 0 0;">
            <a href="${product.fichierUrl}" target="_blank" style="color: var(--teal); text-decoration: none; word-break: break-all;">
              <i class="fa-solid fa-link"></i> Ouvrir le fichier
            </a>
          </p>
        </div>
      ` : ''}
      
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 16px; font-size: 12px; padding: 16px; background: var(--bg); border-radius: 12px; margin-top: 20px;">
        <div>
          <span style="color: var(--muted); text-transform: uppercase;">Créé par</span>
          <p style="margin: 4px 0 0 0; font: 700 14px 'DM Sans';">Vendeur #${product.vendeurId}</p>
        </div>
        <div>
          <span style="color: var(--muted); text-transform: uppercase;">Date</span>
          <p style="margin: 4px 0 0 0; font: 700 14px 'DM Sans';">
            ${new Date(product.createdAt || Date.now()).toLocaleDateString('fr-FR')}
          </p>
        </div>
      </div>
      
      <!-- État du workflow -->
      ${product.statut === 'BROUILLON' ? `
        <div style="padding: 16px; background: rgba(107, 114, 128, 0.1); border-radius: 12px; margin-top: 20px; border-left: 4px solid #6b7280;">
          <strong style="color: #6b7280;">Brouillon</strong>
          <p style="margin: 6px 0 0 0; font-size: 13px; color: var(--muted); line-height: 1.5;">
            Ce produit n'est pas encore visible aux étudiants. Vous pouvez le modifier ou le soumettre pour validation.
          </p>
        </div>
      ` : product.statut === 'EN_ATTENTE' ? `
        <div style="padding: 16px; background: rgba(245, 158, 11, 0.1); border-radius: 12px; margin-top: 20px; border-left: 4px solid #f59e0b;">
          <strong style="color: #f59e0b;">En attente de validation</strong>
          <p style="margin: 6px 0 0 0; font-size: 13px; color: var(--muted); line-height: 1.5;">
            Votre ressource a été soumise. Un administrateur l'examinera bientôt.
          </p>
        </div>
      ` : product.statut === 'PUBLIE' ? `
        <div style="padding: 16px; background: rgba(5, 150, 105, 0.1); border-radius: 12px; margin-top: 20px; border-left: 4px solid #059669;">
          <strong style="color: #059669;">Publié</strong>
          <p style="margin: 6px 0 0 0; font-size: 13px; color: var(--muted); line-height: 1.5;">
            Cette ressource est maintenant visible aux étudiants dans le marketplace.
          </p>
        </div>
      ` : product.statut === 'REFUSE' ? `
        <div style="padding: 16px; background: rgba(220, 38, 38, 0.1); border-radius: 12px; margin-top: 20px; border-left: 4px solid #dc2626;">
          <strong style="color: #dc2626;">Refusé</strong>
          <p style="margin: 6px 0 0 0; font-size: 13px; color: var(--muted); line-height: 1.5;">
            Votre ressource n'a pas été approuvée. Vous pouvez la modifier et la soumettre à nouveau.
          </p>
        </div>
      ` : ''}
      
      <div class="modal-actions">
        ${product.statut === 'BROUILLON' ? `
          <button class="btn btn-primary" onclick="submitProduct(${product.id}); closeModal();">
            <i class="fa-solid fa-paper-plane"></i> Soumettre pour validation
          </button>
        ` : ''}
        <button class="btn btn-secondary" onclick="closeModal();">
          <i class="fa-solid fa-xmark"></i> Fermer
        </button>
      </div>
    </div>
  `;
  
  modal.style.display = 'flex';
  
  // Fermer au clic sur backdrop
  modal.querySelector('.modal-backdrop').addEventListener('click', closeModal);
}

// === SOUMETTRE UN PRODUIT ===
async function submitProduct(productId) {
  if (!confirm('Soumettre ce produit pour validation ?')) {
    return;
  }
  
  const product = allProducts.find(p => p.id === productId);
  if (!product || product.statut !== 'BROUILLON') {
    showError('Seuls les brouillons peuvent être soumis');
    return;
  }
  
  try {
    console.log('📤 Soumission du produit', productId);
    
    // Mettre à jour le statut
    const payload = { ...product, statut: 'EN_ATTENTE' };
    
    const response = await fetch(`${API_BASE}/produits/${productId}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    
    console.log('✅ Produit soumis');
    showSuccess('Produit soumis pour validation!');
    
    // Recharger
    setTimeout(() => {
      loadAllProducts();
      closeModal();
    }, 1000);
    
  } catch (error) {
    console.error('❌ Erreur:', error);
    showError(`Erreur: ${error.message}`);
  }
}

// === SUPPRIMER UN PRODUIT ===
// Note: Delete endpoint not yet available in backend
// Use archiving instead when available
/*
async function deleteProduct(productId) {
  if (!confirm('Êtes-vous sûr ? Cette action ne peut pas être annulée.')) {
    return;
  }
  
  const product = allProducts.find(p => p.id === productId);
  if (!product) return;
  
  try {
    console.log('🗑️ Suppression du produit', productId);
    
    const response = await fetch(`${API_BASE}/produits/${productId}`, {
      method: 'DELETE'
    });
    
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    
    console.log('✅ Produit supprimé');
    showSuccess(`"${product.titre}" a été supprimé.`);
    
    // Recharger
    setTimeout(() => {
      loadAllProducts();
      closeModal();
    }, 1000);
    
  } catch (error) {
    console.error('❌ Erreur:', error);
    showError(`Erreur: ${error.message}`);
  }
}
*/

// === MODAL ===
function closeModal() {
  document.getElementById('productModal').style.display = 'none';
}

// === UTILITAIRES ===
function getProductIcon(type) {
  const icons = {
    'LIVRE': 'fa-solid fa-book',
    'RESUME': 'fa-solid fa-file-lines',
    'CORRIGE': 'fa-solid fa-check-circle',
    'SERIE': 'fa-solid fa-list-ol'
  };
  return icons[type] || 'fa-solid fa-cube';
}

function showSuccess(message) {
  console.log('✅ ' + message);
  // Afficher une notification (à implémenter si besoin de toast)
  alert(message);
}

function showError(message) {
  console.error('❌ ' + message);
  alert('❌ Erreur: ' + message);
}
