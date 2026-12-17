const listings = [
    {
        id: "item-1",
        category: "🚗 Automobile",
        icon: "fa-car",
        image: "https://images.unsplash.com/photo-1555215695-3004980ad54e?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80",
        title: "BMW 525i 2005 - Full Options",
        price: "Sur demande", 
        commission: "Inclus",
        seller: "Propriétaire Direct",
        phone: "+237654284842",
        location: "Yaoundé, Cameroun",
        description: "Berline premium alliant confort, élégance et performance.\n\n• Moteur en parfait état\n• Boîte de vitesses impeccable\n• Climatisation (gaz à recharger)\n• Autoradio CD, USB & Bluetooth\n• Peinture d'origine\n• Sièges en cuir d'origine & Toit ouvrant",
        features: [
            { icon: "fa-check", text: "Moteur Parfait" },
            { icon: "fa-gear", text: "Boîte Impeccable" },
            { icon: "fa-snowflake", text: "Climatisation" },
            { icon: "fa-couch", text: "Cuir d'origine" }
        ],
        isEvent: false
    },
    {
        id: "item-2",
        category: "🏠 Immobilier",
        icon: "fa-house-chimney",
        image: "https://images.unsplash.com/photo-1500382017468-9049fed747ef?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80",
        title: "Aubaine : Terrain 216M² à Mballa 2",
        price: "30 000 000 FCFA",
        commission: "Direct Vendeur",
        seller: "Agence Certifiée",
        phone: "+23752231588",
        location: "Mballa 2, Yaoundé",
        description: "Superbe parcelle de 216m² située à seulement 50 mètres de l'axe principal goudronné de Mballa 2.\n\nTerrain plat, idéal pour construction immédiate de villa ou d'immeuble locatif.\nPrix forfaitaire non négociable.",
        features: [
            { icon: "fa-ruler-combined", text: "216 m²" },
            { icon: "fa-location-dot", text: "50m axe principal" },
            { icon: "fa-handshake-slash", text: "Non négociable" }
        ],
        isEvent: false
    },
    {
        id: "item-3",
        category: "🎉 Événementiel",
        icon: "fa-palette",
        image: "https://images.unsplash.com/photo-1513364776144-60967b0f800f?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80",
        title: "Christmas Painting au Lac D’AKAK",
        price: "25 000 FCFA",
        commission: "0 FCFA",
        seller: "Nzountou EVENTS",
        phone: "+237696409771",
        location: "Lac D'AKAK, Yaoundé",
        description: "Vivez une expérience originale mêlant créativité, détente, gastronomie et convivialité dans un cadre d'exception.\n\nInclus dans le pass :\n🎨 Atelier de peinture & Coaching d'art\n🍽️ Repas & Dégustation gastronomique\n🚗 Transport A/R inclus\n📅 Samedi 05 Décembre 2026 à 10H00",
        features: [
            { icon: "fa-calendar", text: "05 Déc. 2026" },
            { icon: "fa-utensils", text: "Repas inclus" },
            { icon: "fa-bus", text: "Transport A/R" }
        ],
        isEvent: true
    },
    {
        id: "item-4",
        category: "🚗 Automobile",
        icon: "fa-car",
        image: "https://images.unsplash.com/photo-1590362891991-f70097561924?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80",
        title: "Toyota Yaris Manuelle",
        price: "1 900 000 FCFA",
        commission: "100 000 FCFA",
        seller: "Propriétaire Direct",
        phone: "+23750206580",
        location: "Yaoundé",
        description: "Véhicule idéal pour activité VTC / Yango.\n\n• Nouvellement immatriculé\n• Volant direct (LHD)\n• Moteur VVT-i d'origine jamais ouvert\n• Jamais fait le taxi classique\n• Commission intermédiaire : 100 000 FCFA",
        features: [
            { icon: "fa-calendar-days", text: "Année 2005" },
            { icon: "fa-taxi", text: "Idéal Yango" },
            { icon: "fa-circle-right", text: "Volant Direct" },
            { icon: "fa-money-bill", text: "Com. 100k" }
        ],
        isEvent: false
    }
];

const feed = document.getElementById('feed');

function renderListings(filterCategory = 'all') {
    feed.innerHTML = '';
    
    const filteredListings = filterCategory === 'all' 
        ? listings 
        : listings.filter(item => item.category === filterCategory);
        
    filteredListings.forEach(item => {
        const card = document.createElement('article');
        card.className = 'card';
        card.setAttribute('data-id', item.id);
        
        card.innerHTML = `
            <div class="card-img-placeholder" style="background-image: url('${item.image}')">
            </div>
            <div class="card-content">
                <span class="category-tag">${item.category}</span>
                <h2 class="card-title">${item.title}</h2>
                <div class="card-features">
                    ${item.features.map(f => `
                        <span class="feature-pill">
                            <i class="fa-solid ${f.icon}"></i> ${f.text}
                        </span>
                    `).join('')}
                </div>
                <div class="card-price">${item.price}</div>
                <button class="contact-btn whatsapp" onclick="event.stopPropagation(); window.open('https://wa.me/${item.phone.replace(/[^0-9]/g, '')}', '_blank')">
                    <i class="fa-brands fa-whatsapp"></i> 
                    ${item.isEvent ? 'Réserver via WhatsApp' : 'Contacter le vendeur'}
                </button>
            </div>
        `;

        // Clic sur la carte -> Ouverture des Détails
        card.addEventListener('click', () => openDetailView(item.id));

        feed.appendChild(card);
    });
}

// Ouvre la page de Détails d'une annonce
function openDetailView(id) {
    const item = listings.find(l => l.id === id);
    if (!item) return;

    const detailContent = document.getElementById('detail-content');
    detailContent.innerHTML = `
        <div class="detail-hero-image" style="background-image: url('${item.image}')">
            <span class="detail-badge">${item.category}</span>
        </div>

        <div class="detail-body">
            <h1 class="detail-title">${item.title}</h1>
            <div class="detail-price-row">
                <span class="detail-price">${item.price}</span>
                ${item.commission ? `<span class="detail-comm"><i class="fa-solid fa-handshake"></i> Com. ${item.commission}</span>` : ''}
            </div>

            <div class="detail-section">
                <h3><i class="fa-solid fa-list-check"></i> Caractéristiques principales</h3>
                <div class="card-features">
                    ${item.features.map(f => `
                        <span class="feature-pill">
                            <i class="fa-solid ${f.icon}"></i> ${f.text}
                        </span>
                    `).join('')}
                </div>
            </div>

            ${item.description ? `
                <div class="detail-section">
                    <h3><i class="fa-solid fa-align-left"></i> Description détaillée</h3>
                    <p class="detail-description-text">${item.description}</p>
                </div>
            ` : ''}

            <div class="detail-section seller-card">
                <div class="seller-info">
                    <div class="seller-avatar"><i class="fa-solid fa-user-tie"></i></div>
                    <div>
                        <h4>${item.seller || 'Membre DYNZ'}</h4>
                        <p><i class="fa-solid fa-location-dot"></i> ${item.location || 'Cameroun'}</p>
                    </div>
                </div>
                <button class="contact-btn whatsapp" onclick="window.open('https://wa.me/${item.phone.replace(/[^0-9]/g, '')}', '_blank')">
                    <i class="fa-brands fa-whatsapp"></i> 
                    ${item.isEvent ? 'Réserver l\'événement' : 'Contacter le vendeur via WhatsApp'}
                </button>
            </div>
        </div>
    `;

    // Afficher la vue détail
    switchView('detail-view');
}

// Bouton Retour de la page Détails
const detailBackBtn = document.getElementById('detail-back-btn');
if (detailBackBtn) {
    detailBackBtn.addEventListener('click', () => {
        switchView('home-view');
        document.querySelectorAll('.bottom-nav a').forEach(n => n.classList.remove('active'));
        const homeNav = document.querySelector('.bottom-nav a[data-target="home-view"]');
        if (homeNav) homeNav.classList.add('active');
    });
}

// Logique de filtrage
const filterButtons = document.querySelectorAll('.filters button');
filterButtons.forEach(button => {
    button.addEventListener('click', () => {
        filterButtons.forEach(btn => btn.classList.remove('active'));
        button.classList.add('active');
        const category = button.getAttribute('data-filter');
        renderListings(category);
    });
});

// Affichage initial
renderListings();

// --- Logique du Formulaire Wizard Multi-Étapes ---
let currentWizardStep = 1;
let selectedCategory = 'auto';

const catCards = document.querySelectorAll('.cat-card');
catCards.forEach(card => {
    card.addEventListener('click', () => {
        catCards.forEach(c => c.classList.remove('selected'));
        card.classList.add('selected');
        selectedCategory = card.getAttribute('data-cat');
    });
});

function goToStep(step) {
    if (step < 1 || step > 4) return;
    
    currentWizardStep = step;
    
    document.querySelectorAll('.wizard-step').forEach((el, index) => {
        el.style.display = (index + 1 === step) ? 'block' : 'none';
    });

    document.querySelectorAll('.step-indicator').forEach(ind => {
        const indStep = parseInt(ind.getAttribute('data-step'));
        ind.classList.toggle('active', indStep === step);
    });

    if (step === 4) {
        document.querySelectorAll('.cat-specific').forEach(sec => sec.style.display = 'none');
        const activeCatSection = document.querySelector(`.cat-specific.cat-${selectedCategory}`);
        if (activeCatSection) activeCatSection.style.display = 'flex';
    }
}

document.querySelectorAll('.next-step-btn').forEach(btn => {
    btn.addEventListener('click', () => goToStep(currentWizardStep + 1));
});

document.querySelectorAll('.prev-step-btn').forEach(btn => {
    btn.addEventListener('click', () => goToStep(currentWizardStep - 1));
});

const wizardForm = document.getElementById('wizard-form');
if (wizardForm) {
    wizardForm.addEventListener('submit', (e) => {
        e.preventDefault();
        alert('🎉 Votre annonce a été publiée avec succès sur DYNZ !');
        goToStep(1);
        const homeNav = document.querySelector('.bottom-nav a[data-target="home-view"]');
        if (homeNav) homeNav.click();
    });
}

// Simulation de dépôt de médias
const mediaDropzone = document.getElementById('media-dropzone');
const mediaInput = document.getElementById('media-input');
const mediaPreview = document.getElementById('media-preview');

if (mediaDropzone && mediaInput) {
    mediaDropzone.addEventListener('click', () => mediaInput.click());
    
    mediaInput.addEventListener('change', (e) => {
        const files = Array.from(e.target.files);
        mediaPreview.innerHTML = '';
        files.forEach(file => {
            const reader = new FileReader();
            reader.onload = (event) => {
                const img = document.createElement('img');
                img.className = 'media-thumb';
                img.src = event.target.result;
                mediaPreview.appendChild(img);
            };
            reader.readAsDataURL(file);
        });
    });
}

// Logique de Navigation (Tab switching)
const navLinks = document.querySelectorAll('.bottom-nav a');
const views = document.querySelectorAll('.view');
const bottomNavEl = document.querySelector('.bottom-nav');

function switchView(targetId) {
    views.forEach(view => {
        view.style.display = (view.id === targetId) ? 'flex' : 'none';
    });

    if (bottomNavEl) {
        bottomNavEl.style.display = (targetId === 'auth-view' || targetId === 'splash-view') ? 'none' : 'flex';
    }
}

navLinks.forEach(link => {
    link.addEventListener('click', (e) => {
        e.preventDefault();
        const targetId = link.getAttribute('data-target');
        if (!targetId) return;

        navLinks.forEach(n => n.classList.remove('active'));
        if (!link.classList.contains('add-btn')) { 
            link.classList.add('active');
        }

        switchView(targetId);
    });
});

// --- Logique de la page d'Authentification (Sign-in / Sign-up) ---
const btnLoginTab = document.getElementById('btn-login-tab');
const btnSignupTab = document.getElementById('btn-signup-tab');
const signupOnlyFields = document.querySelectorAll('.signup-only');
const authSubmitBtn = document.getElementById('auth-submit-btn');

if (btnLoginTab && btnSignupTab) {
    btnLoginTab.addEventListener('click', () => {
        btnLoginTab.classList.add('active');
        btnSignupTab.classList.remove('active');
        signupOnlyFields.forEach(f => f.style.display = 'none');
        if (authSubmitBtn) authSubmitBtn.innerHTML = '<i class="fa-solid fa-right-to-bracket"></i> Se connecter';
    });

    btnSignupTab.addEventListener('click', () => {
        btnSignupTab.classList.add('active');
        btnLoginTab.classList.remove('active');
        signupOnlyFields.forEach(f => f.style.display = 'block');
        if (authSubmitBtn) authSubmitBtn.innerHTML = '<i class="fa-solid fa-user-plus"></i> Créer mon compte';
    });
}

// Visibilité du mot de passe
const togglePwdBtn = document.getElementById('toggle-pwd-btn');
const authPasswordInput = document.getElementById('auth-password');
if (togglePwdBtn && authPasswordInput) {
    togglePwdBtn.addEventListener('click', () => {
        const type = authPasswordInput.type === 'password' ? 'text' : 'password';
        authPasswordInput.type = type;
        togglePwdBtn.innerHTML = type === 'password' ? '<i class="fa-solid fa-eye"></i>' : '<i class="fa-solid fa-eye-slash"></i>';
    });
}

// Sélection du rôle (Acheter vs Vendre)
const roleChips = document.querySelectorAll('.role-chip');
roleChips.forEach(chip => {
    chip.addEventListener('click', () => {
        roleChips.forEach(c => c.classList.remove('selected'));
        chip.classList.add('selected');
        const radio = chip.querySelector('input[type="radio"]');
        if (radio) radio.checked = true;
    });
});

// Soumission du formulaire Connexion / Inscription
const authForm = document.getElementById('auth-form');
if (authForm) {
    authForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const isSignup = btnSignupTab.classList.contains('active');
        alert(isSignup ? '🎉 Compte DYNZ créé avec succès ! Bienvenue.' : '✅ Connexion réussie ! Bienvenue sur DYNZ.');
        
        switchView('home-view');
        navLinks.forEach(n => n.classList.remove('active'));
        const homeNav = document.querySelector('.bottom-nav a[data-target="home-view"]');
        if (homeNav) homeNav.classList.add('active');
    });
}

// Connexion rapide WhatsApp
const whatsappQuickLogin = document.getElementById('whatsapp-quick-login');
if (whatsappQuickLogin) {
    whatsappQuickLogin.addEventListener('click', () => {
        alert('📲 Authentification WhatsApp validée ! Connexion automatique...');
        switchView('home-view');
        navLinks.forEach(n => n.classList.remove('active'));
        const homeNav = document.querySelector('.bottom-nav a[data-target="home-view"]');
        if (homeNav) homeNav.classList.add('active');
    });
}

const btnShowAuth = document.getElementById('btn-show-auth');
if (btnShowAuth) {
    btnShowAuth.addEventListener('click', () => {
        switchView('auth-view');
    });
}

// ==========================================================================
// LOGIQUE DE L'ANIMATION DE CHARGEMENT / SPLASH SCREEN (Pub Coca-Cola Style)
// ==========================================================================
let splashInterval = null;

function runSplashAnimation(onCompleteTargetView = 'auth-view') {
    const splashOverlay = document.getElementById('splash-view');
    const splashShockwave = document.getElementById('splash-shockwave');

    const badgeAuto = document.getElementById('badge-auto');
    const badgeImmo = document.getElementById('badge-immo');
    const badgeEvent = document.getElementById('badge-event');
    const badgeService = document.getElementById('badge-service');

    if (!splashOverlay) return;

    // Masquer le bottom-nav pendant le splash
    if (bottomNavEl) bottomNavEl.style.display = 'none';

    // Réinitialiser la vue splash et les éléments animés
    splashOverlay.classList.remove('fade-out');
    splashOverlay.style.display = 'flex';
    if (splashShockwave) splashShockwave.classList.remove('trigger-boom');
    
    [badgeAuto, badgeImmo, badgeEvent, badgeService].forEach(b => {
        if (b) b.classList.remove('active-pop');
    });

    // Relancer les animations CSS des lettres en forçant le reflow
    const letters = splashOverlay.querySelectorAll('.splash-letter');
    letters.forEach(el => {
        el.style.animation = 'none';
        void el.offsetHeight;
        el.style.animation = '';
    });

    let progress = 0;
    const durationMs = 5400; // 5.4 secondes
    const stepMs = 40;
    const increment = 100 / (durationMs / stepMs);

    if (splashInterval) clearInterval(splashInterval);

    const finishSplash = () => {
        if (splashInterval) {
            clearInterval(splashInterval);
            splashInterval = null;
        }

        splashOverlay.classList.add('fade-out');
        setTimeout(() => {
            splashOverlay.style.display = 'none';
            switchView(onCompleteTargetView);
        }, 800);
    };

    // Bouton Passer
    const skipBtn = document.getElementById('splash-skip-btn');
    if (skipBtn) {
        skipBtn.onclick = () => finishSplash();
    }

    splashInterval = setInterval(() => {
        progress += increment;
        if (progress >= 100) {
            progress = 100;
            finishSplash();
        } else {
            // Phase 2 : Révélation progressive des badges lors du verrouillage des lettres
            if (progress >= 35 && badgeAuto && !badgeAuto.classList.contains('active-pop')) {
                badgeAuto.classList.add('active-pop');
            }
            if (progress >= 50 && badgeImmo && !badgeImmo.classList.contains('active-pop')) {
                badgeImmo.classList.add('active-pop');
            }
            if (progress >= 65 && badgeEvent && !badgeEvent.classList.contains('active-pop')) {
                badgeEvent.classList.add('active-pop');
            }
            if (progress >= 80 && badgeService && !badgeService.classList.contains('active-pop')) {
                badgeService.classList.add('active-pop');
                if (splashShockwave && !splashShockwave.classList.contains('trigger-boom')) {
                    splashShockwave.classList.add('trigger-boom');
                }
            }
        }
    }, stepMs);
}

// Lancement automatique du Splash Screen au démarrage
runSplashAnimation('auth-view');

// Bouton Revoir l'animation depuis le profil
const btnReplaySplash = document.getElementById('btn-replay-splash');
if (btnReplaySplash) {
    btnReplaySplash.addEventListener('click', () => {
        runSplashAnimation('home-view');
    });
}

