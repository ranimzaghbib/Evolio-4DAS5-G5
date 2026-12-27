/**
 * Panier - Frontend JavaScript
 */

const API_BASE = 'http://localhost:8090/marketplace/api';

let cart = JSON.parse(localStorage.getItem('evolio_cart') || '[]');

document.addEventListener('DOMContentLoaded', () => {
  renderCart();
  setupCheckout();
});

// === RENDU DU PANIER ===
function renderCart() {
  const cartItems = document.getElementById('cartItems');
  const cartEmpty = document.getElementById('cartEmpty');
  const cartSummary = document.getElementById('cartSummary');
  
  if (cart.length === 0) {
    cartItems.innerHTML = '';
    cartEmpty.style.display = 'block';
    cartSummary.style.display = 'none';
    return;
  }
  
  cartEmpty.style.display = 'none';
  cartSummary.style.display = 'block';
  
  cartItems.innerHTML = cart.map((item, index) => {
    const icon = getProductIcon(item.type);
    const itemTotal = item.prix * (item.quantite || 1);
    
    return `
      <div class="cart-item">
        <div class="cart-item-image">
          ${item.imageUrl ? 
            `<img src="${item.imageUrl}" alt="${item.nom}">` : 
            `<i class="${icon}"></i>`
          }
        </div>
        
        <div class="cart-item-info">
          <h3 class="cart-item-name">${item.nom}</h3>
          <span class="cart-item-type">${item.type}</span>
          <span class="cart-item-price">${itemTotal.toFixed(2)}€</span>
        </div>
        
        <div class="cart-item-actions">
          <div class="quantity-controls">
            <button class="qty-btn" onclick="updateQuantity(${index}, -1)">
              <i class="fa-solid fa-minus"></i>
            </button>
            <span class="qty-value">${item.quantite || 1}</span>
            <button class="qty-btn" onclick="updateQuantity(${index}, 1)">
              <i class="fa-solid fa-plus"></i>
            </button>
          </div>
          
          <button class="btn-remove" onclick="removeItem(${index})">
            <i class="fa-solid fa-trash"></i>
            Retirer
          </button>
        </div>
      </div>
    `;
  }).join('');
  
  updateSummary();
}

// === MISE À JOUR QUANTITÉ ===
function updateQuantity(index, delta) {
  if (!cart[index]) return;
  
  const newQty = (cart[index].quantite || 1) + delta;
  
  if (newQty <= 0) {
    removeItem(index);
    return;
  }
  
  if (newQty > 10) {
    alert('Quantité maximale atteinte (10)');
    return;
  }
  
  cart[index].quantite = newQty;
  localStorage.setItem('evolio_cart', JSON.stringify(cart));
  renderCart();
}

// === RETIRER UN ITEM ===
function removeItem(index) {
  if (!confirm('Retirer cet article du panier ?')) return;
  
  cart.splice(index, 1);
  localStorage.setItem('evolio_cart', JSON.stringify(cart));
  renderCart();
}

// === MISE À JOUR RÉSUMÉ ===
function updateSummary() {
  const subtotal = cart.reduce((sum, item) => {
    return sum + (item.prix * (item.quantite || 1));
  }, 0);
  
  const shipping = subtotal > 50 ? 0 : 5.99;
  const total = subtotal + shipping;
  
  document.getElementById('subtotal').textContent = `${subtotal.toFixed(2)}€`;
  document.getElementById('shipping').textContent = shipping === 0 ? 'Gratuit' : `${shipping.toFixed(2)}€`;
  document.getElementById('total').textContent = `${total.toFixed(2)}€`;
}

// === PASSER COMMANDE ===
function setupCheckout() {
  const checkoutBtn = document.getElementById('checkoutBtn');
  
  checkoutBtn.addEventListener('click', async () => {
    if (cart.length === 0) {
      alert('Votre panier est vide');
      return;
    }
    
    // Récupérer l'utilisateur (simulé - à remplacer par vraie auth)
    const utilisateurId = prompt('Entrez votre ID utilisateur (simulé):');
    
    if (!utilisateurId) {
      alert('ID utilisateur requis');
      return;
    }
    
    checkoutBtn.disabled = true;
    checkoutBtn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Traitement...';
    
    try {
      const orderData = {
        utilisateurId: parseInt(utilisateurId),
        produitIds: cart.map(item => item.id),
        quantites: cart.map(item => item.quantite || 1)
      };
      
      const response = await fetch(`${API_BASE}/commandes`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(orderData)
      });
      
      if (!response.ok) {
        const error = await response.json();
        throw new Error(error.message || `HTTP ${response.status}`);
      }
      
      const commande = await response.json();
      
      // Vider le panier
      cart = [];
      localStorage.setItem('evolio_cart', JSON.stringify(cart));
      
      alert(`✅ Commande créée avec succès !\n\nNuméro: #${commande.id}\nTotal: ${commande.montantTotal.toFixed(2)}€\nStatut: ${commande.statut}`);
      
      window.location.href = 'index.html';
      
    } catch (error) {
      console.error('Erreur création commande:', error);
      alert(`❌ Erreur: ${error.message}`);
      checkoutBtn.disabled = false;
      checkoutBtn.innerHTML = '<i class="fa-solid fa-credit-card"></i> Passer la commande';
    }
  });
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
