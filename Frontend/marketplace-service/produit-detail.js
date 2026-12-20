/**
 * Détail Produit - Frontend JavaScript
 */

const API_BASE = 'http://localhost:8090/marketplace/api';

let currentProduct = null;
let cart = JSON.parse(localStorage.getItem('evolio_cart') || '[]');

document.addEventListener('DOMContentLoaded', () => {
  const urlParams = new URLSearchParams(window.location.search);
  const productId = urlParams.get('id');
  
  if (!productId) {
    window.location.href = 'index.html';
    return;
  }
  
  loadProductDetail(productId);
  loadProductAvis(productId);
});

// === CHARGEMENT DU PRODUIT ===
async function loadProductDetail(productId) {
  const container = document.getElementById('productDetail');
  
  try {
    const response = await fetch(`${API_BASE}/produits/${productId}`);
    
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    
    currentProduct = await response.json();
    renderProductDetail(currentProduct);
    
  } catch (error) {
    console.error('Erreur chargement produit:', error);
    container.innerHTML = `
      <div class="empty-state">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <h3>Produit introuvable</h3>
        <p>Le produit demandé n'existe pas ou n'est plus disponible.</p>
        <a href="index.html" class="btn btn-primary" style="margin-top: 20px;">
          Retour à la marketplace
        </a>
      </div>
    `;
  }
}

// === RENDU DU DÉTAIL ===
function renderProductDetail(product) {
  const container = document.getElementById('productDetail');
  const inCart = cart.some(item => item.id === product.id);
  const icon = getProductIcon(product.type);
  
  container.innerHTML = `
    <div class="detail-image-wrapper">
      ${product.imageUrl ? 
        `<img src="${product.imageUrl}" alt="${product.nom}">` : 
        `<i class="${icon}"></i>`
      }
      <span class="detail-badge badge-${product.type}">${product.type}</span>
      <span class="detail-status status-${product.statut}">${product.statut}</span>
    </div>
    
    <div class="detail-content">
      <div class="detail-header">
        <h1>${product.nom}</h1>
        <div class="detail-meta">
          <span class="meta-item">
            <i class="fa-solid fa-tag"></i>
            ${product.type}
          </span>
          <span class="meta-item">
            <i class="fa-solid fa-box"></i>
            Stock: ${product.quantiteStock || 'N/A'}
          </span>
          ${product.notesMoyenne ? `
            <span class="meta-item">
              <i class="fa-solid fa-star"></i>
              ${product.notesMoyenne.toFixed(1)} / 5
            </span>
          ` : ''}
        </div>
      </div>
      
      <div class="detail-description">
        ${product.description || 'Aucune description disponible pour ce produit.'}
      </div>
      
      <div class="detail-price-section">
        <div class="detail-price">
          ${product.prix.toFixed(2)}<small>€</small>
        </div>
      </div>
      
      <div class="detail-stock ${product.statut === 'PUBLIE' ? 'stock-disponible' : 'stock-rupture'}">
        <i class="fa-solid fa-${product.statut === 'PUBLIE' ? 'circle-check' : 'circle-xmark'}"></i>
        ${product.statut === 'PUBLIE' ? 'Publié' : product.statut === 'EN_ATTENTE' ? 'En attente de validation' : product.statut === 'ARCHIVE' ? 'Archivé' : product.statut === 'REFUSE' ? 'Refusé' : 'Brouillon'}
      </div>
      
      <div class="detail-actions">
        <button class="btn-add-cart ${inCart ? 'in-cart' : ''}" 
                onclick="toggleCart()"
                ${product.statut !== 'PUBLIE' ? 'disabled' : ''}>
          <i class="fa-solid fa-${inCart ? 'check' : 'cart-plus'}"></i>
          ${inCart ? 'Dans le panier' : 'Ajouter au panier'}
        </button>
      </div>
    </div>
  `;
}

// === CHARGEMENT DES AVIS ===
async function loadProductAvis(productId) {
  const avisSection = document.getElementById('avisSection');
  const avisList = document.getElementById('avisList');
  const avisEmpty = document.getElementById('avisEmpty');
  
  try {
    const response = await fetch(`${API_BASE}/avis/produit/${productId}`);
    
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    
    const avis = await response.json();
    
    avisSection.style.display = 'block';
    
    if (avis.length === 0) {
      avisList.innerHTML = '';
      avisEmpty.style.display = 'block';
      return;
    }
    
    avisEmpty.style.display = 'none';
    
    avisList.innerHTML = avis.map(a => `
      <div class="avis-card">
        <div class="avis-header">
          <span class="avis-user">
            <i class="fa-solid fa-user"></i>
            Utilisateur #${a.utilisateurId}
          </span>
          <div class="avis-rating">
            ${renderStars(a.note)}
            <span>${a.note}/5</span>
          </div>
        </div>
        <p class="avis-comment">${a.commentaire || 'Aucun commentaire.'}</p>
        <span class="avis-date">
          <i class="fa-regular fa-clock"></i>
          ${new Date(a.dateCreation).toLocaleDateString('fr-FR')}
        </span>
      </div>
    `).join('');
    
  } catch (error) {
    console.error('Erreur chargement avis:', error);
    avisSection.style.display = 'none';
  }
}

// === RENDU ÉTOILES ===
function renderStars(rating) {
  const fullStars = Math.floor(rating);
  const hasHalf = rating % 1 >= 0.5;
  const emptyStars = 5 - fullStars - (hasHalf ? 1 : 0);
  
  let html = '';
  
  for (let i = 0; i < fullStars; i++) {
    html += '<i class="fa-solid fa-star"></i>';
  }
  
  if (hasHalf) {
    html += '<i class="fa-solid fa-star-half-stroke"></i>';
  }
  
  for (let i = 0; i < emptyStars; i++) {
    html += '<i class="fa-regular fa-star"></i>';
  }
  
  return html;
}

// === GESTION PANIER ===
function toggleCart() {
  if (!currentProduct || currentProduct.statut !== 'PUBLIE') return;
  
  const index = cart.findIndex(item => item.id === currentProduct.id);
  
  if (index >= 0) {
    cart.splice(index, 1);
  } else {
    cart.push({
      id: currentProduct.id,
      nom: currentProduct.nom,
      prix: currentProduct.prix,
      type: currentProduct.type,
      quantite: 1
    });
  }
  
  localStorage.setItem('evolio_cart', JSON.stringify(cart));
  renderProductDetail(currentProduct);
}

// === ICÔNES ===
function getProductIcon(type) {
  const icons = {
    'LIVRE': 'fa-solid fa-book',
    'RESUME': 'fa-solid fa-file-lines',
    'CORRIGE': 'fa-solid fa-check-circle',
    'SERIE': 'fa-solid fa-list-ol'
  };
  return icons[type] || 'fa-solid fa-cube';
}
