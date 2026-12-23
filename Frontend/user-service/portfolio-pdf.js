/* ==========================================================
   Portfolio en PDF — window.EvolioPortfolioPdf
   Construit le PDF dans le navigateur avec jsPDF (chargé à la demande)
   à partir du portfolio, du profil, des compétences et des certificats.
   Respecte les cases « Afficher sur la page » du portfolio.
   Dépend de : user-api.js
   ========================================================== */
(function () {
  const LIB = 'https://cdn.jsdelivr.net/npm/jspdf@2.5.2/dist/jspdf.umd.min.js';

  const TEAL = [16, 128, 114];
  const TEAL_DARK = [11, 92, 82];
  const INK = [20, 45, 44];
  const MUTED = [107, 130, 126];
  const LINE = [227, 237, 231];
  const MINT = [226, 245, 238];
  const LIME = [212, 242, 89];

  const PAGE_W = 210;
  const PAGE_H = 297;
  const M = 18; // marge
  const W = PAGE_W - 2 * M;

  let loading = null;
  function loadLib() {
    if (window.jspdf) return Promise.resolve(window.jspdf);
    if (!loading) {
      loading = new Promise((resolve, reject) => {
        const s = document.createElement('script');
        s.src = LIB;
        s.onload = () => resolve(window.jspdf);
        s.onerror = () => { loading = null; reject(new Error('Impossible de charger le module PDF. Vérifiez votre accès à Internet.')); };
        document.head.append(s);
      });
    }
    return loading;
  }

  /* Les polices standard du PDF ne connaissent que l'alphabet latin */
  const clean = (text) => String(text == null ? '' : text)
    .replace(/[\u2018\u2019]/g, "'").replace(/[\u201C\u201D]/g, '"').replace(/[\u2013\u2014]/g, '-')
    .replace(/\u2026/g, '...').replace(/\r/g, '')
    .replace(/[^\n\x20-\x7E\u00A0-\u00FF\u2022\u20AC]/g, '');

  const date = (value) => value
    ? new Date(value.length === 10 ? value + 'T00:00' : value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
    : '';

  /* Photo -> image JPEG carrée (dataURL), ou null si indisponible */
  async function photoData(photoUrl) {
    const src = window.EvolioUser.photoSrc(photoUrl);
    if (!src || !/^https?:/.test(src)) return null;
    try {
      const res = await fetch(src);
      if (!res.ok) return null;
      const blobUrl = URL.createObjectURL(await res.blob());
      try {
        const img = await new Promise((resolve, reject) => {
          const i = new Image();
          i.onload = () => resolve(i);
          i.onerror = reject;
          i.src = blobUrl;
        });
        const size = Math.min(img.naturalWidth, img.naturalHeight);
        const canvas = document.createElement('canvas');
        canvas.width = canvas.height = Math.min(size, 600);
        canvas.getContext('2d').drawImage(img, (img.naturalWidth - size) / 2, (img.naturalHeight - size) / 2, size, size, 0, 0, canvas.width, canvas.height);
        return canvas.toDataURL('image/jpeg', 0.9);
      } finally {
        URL.revokeObjectURL(blobUrl);
      }
    } catch (e) {
      return null; // photo introuvable ou serveur injoignable : les initiales la remplacent
    }
  }

  async function build({ me, portfolio, profile, skills, certificates }) {
    const { jsPDF } = await loadLib();
    const doc = new jsPDF({ unit: 'mm', format: 'a4' });
    const name = clean(me.prenom + ' ' + me.nom);
    let y = 0;

    const color = (c) => doc.setTextColor(c[0], c[1], c[2]);
    const fill = (c) => doc.setFillColor(c[0], c[1], c[2]);
    const font = (style, size) => { doc.setFont('helvetica', style); doc.setFontSize(size); };
    const lineHeight = (size) => size * 0.42;

    function newPage() {
      doc.addPage();
      fill(TEAL);
      doc.rect(0, 0, PAGE_W, 6, 'F');
      y = 20;
    }
    const room = (h) => { if (y + h > PAGE_H - 22) newPage(); };

    function paragraph(text, size = 10.5, c = INK, style = 'normal') {
      font(style, size);
      color(c);
      for (const line of doc.splitTextToSize(clean(text), W)) {
        room(lineHeight(size) + 1);
        doc.text(line, M, y);
        y += lineHeight(size) + 1.4;
      }
    }

    function section(title) {
      room(18);
      y += 6;
      font('bold', 12);
      color(TEAL_DARK);
      doc.text(clean(title).toUpperCase(), M, y);
      y += 2.5;
      doc.setDrawColor(LINE[0], LINE[1], LINE[2]);
      doc.setLineWidth(0.6);
      doc.line(M, y, M + W, y);
      fill(LIME);
      doc.rect(M, y - 0.5, 18, 1.2, 'F');
      y += 7;
    }

    /* ---------- en-tête ---------- */
    const HEAD = 62;
    fill(TEAL);
    doc.rect(0, 0, PAGE_W, HEAD, 'F');
    fill(TEAL_DARK);
    doc.circle(PAGE_W - 12, 16, 34, 'F');
    fill(TEAL);
    doc.circle(PAGE_W - 12, 16, 24, 'F');

    const PHOTO = 38;
    const px = M;
    const py = (HEAD - PHOTO) / 2;
    const photo = profile && profile.photoUrl && portfolio.showProfile ? await photoData(profile.photoUrl) : null;
    if (photo) {
      fill([255, 255, 255]);
      doc.roundedRect(px - 1, py - 1, PHOTO + 2, PHOTO + 2, 7, 7, 'F');
      doc.addImage(photo, 'JPEG', px, py, PHOTO, PHOTO);
    } else {
      fill(INK);
      doc.roundedRect(px, py, PHOTO, PHOTO, 7, 7, 'F');
      const initials = (me.prenom[0] || '') + (me.nom[0] || '');
      font('bold', 24);
      color(LIME);
      doc.text(clean(initials.toUpperCase()), px + PHOTO / 2, py + PHOTO / 2 + 3, { align: 'center' });
    }

    const tx = px + PHOTO + 10;
    const tw = PAGE_W - tx - M;
    font('bold', 9);
    color(LIME);
    doc.text('EVOLIO  •  PORTFOLIO', tx, py + 6);
    font('bold', 24);
    doc.setTextColor(255, 255, 255);
    doc.text(doc.splitTextToSize(name, tw)[0], tx, py + 17);
    font('normal', 12);
    color(MINT);
    doc.text(doc.splitTextToSize(clean(portfolio.title), tw)[0], tx, py + 25);
    const contact = [me.email, portfolio.showProfile && profile && profile.telephone].filter(Boolean).join('   •   ');
    font('normal', 9.5);
    doc.setTextColor(255, 255, 255);
    doc.text(doc.splitTextToSize(clean(contact), tw)[0], tx, py + 33);
    y = HEAD + 8;

    /* ---------- à propos ---------- */
    const about = portfolio.about || (portfolio.showProfile && profile && profile.bio);
    if (about) {
      section('À propos');
      paragraph(about);
    }

    /* ---------- profil ---------- */
    if (portfolio.showProfile && profile) {
      const facts = [
        ['Spécialité', profile.specialite],
        ['Téléphone', profile.telephone],
        ['Email', me.email]
      ].filter(([, v]) => v);
      if (facts.length) {
        section('Profil');
        const colW = W / facts.length;
        room(14);
        facts.forEach(([label, value], i) => {
          const x = M + i * colW;
          font('normal', 8.5);
          color(MUTED);
          doc.text(label.toUpperCase(), x, y);
          font('bold', 10.5);
          color(INK);
          doc.text(doc.splitTextToSize(clean(value), colW - 4)[0], x, y + 5.5);
        });
        y += 12;
      }
      if (portfolio.about && profile.bio) paragraph(profile.bio, 10, MUTED, 'italic');
    }

    /* ---------- compétences ---------- */
    if (portfolio.showSkills && skills.length) {
      section('Compétences');
      const LEVELS = ['', 'Débutant', 'Notions', 'Intermédiaire', 'Avancé', 'Expert'];
      const colW = (W - 8) / 2;
      const sorted = [...skills].sort((a, b) => b.level - a.level || a.name.localeCompare(b.name));
      for (let i = 0; i < sorted.length; i += 2) {
        room(13);
        sorted.slice(i, i + 2).forEach((s, j) => {
          const x = M + j * (colW + 8);
          fill([246, 250, 248]);
          doc.roundedRect(x, y - 5, colW, 11, 3, 3, 'F');
          font('bold', 10.5);
          color(INK);
          doc.text(doc.splitTextToSize(clean(s.name), colW - 44)[0], x + 4, y + 1.8);
          for (let n = 1; n <= 5; n++) {
            fill(n <= s.level ? TEAL : LINE);
            doc.roundedRect(x + colW - 40 + (n - 1) * 5.4, y - 0.6, 4.4, 2.4, 1.1, 1.1, 'F');
          }
          font('normal', 7.5);
          color(MUTED);
          doc.text(LEVELS[s.level] || '', x + colW - 4, y - 1.6, { align: 'right' });
        });
        y += 14;
      }
    }

    /* ---------- certificats ---------- */
    if (portfolio.showCertificates && certificates.length) {
      section('Certificats');
      for (const c of certificates) {
        room(18);
        fill(TEAL);
        doc.circle(M + 1.6, y - 1.3, 1.6, 'F');
        font('bold', 11);
        color(INK);
        doc.text(doc.splitTextToSize(clean(c.name), W - 8)[0], M + 6, y);
        y += 5.2;
        const dates = [c.issueDate && 'Obtenu le ' + date(c.issueDate), c.expirationDate && 'expire le ' + date(c.expirationDate)].filter(Boolean).join(' · ');
        font('normal', 9.5);
        color(MUTED);
        doc.text(doc.splitTextToSize(clean([c.issuingOrganization, dates].filter(Boolean).join('  •  ')), W - 8)[0], M + 6, y);
        y += 4.8;
        if (c.credentialUrl && /^https?:\/\//.test(c.credentialUrl)) {
          font('normal', 9);
          color(TEAL);
          const url = doc.splitTextToSize(clean(c.credentialUrl), W - 8)[0];
          doc.textWithLink(url, M + 6, y, { url: c.credentialUrl });
          y += 4.8;
        }
        y += 3;
      }
    }

    if (y < HEAD + 20) paragraph('Ce portfolio est encore vide : ajoutez vos compétences et vos certificats dans « Mon espace ».', 10.5, MUTED, 'italic');

    /* ---------- pied de page ---------- */
    const pages = doc.getNumberOfPages();
    const today = new Date().toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });
    for (let i = 1; i <= pages; i++) {
      doc.setPage(i);
      doc.setDrawColor(LINE[0], LINE[1], LINE[2]);
      doc.setLineWidth(0.3);
      doc.line(M, PAGE_H - 14, PAGE_W - M, PAGE_H - 14);
      font('normal', 8);
      color(MUTED);
      doc.text(clean('Généré avec Evolio le ' + today), M, PAGE_H - 9);
      doc.text(i + ' / ' + pages, PAGE_W - M, PAGE_H - 9, { align: 'right' });
    }

    doc.setProperties({ title: clean(portfolio.title), author: name, creator: 'Evolio' });
    return doc;
  }

  /* Rassemble les données à jour, construit le PDF et le télécharge */
  async function download(me, portfolio) {
    const API = window.EvolioUser;
    const [profile, skills, certificates] = await Promise.all([
      API.profile(me.id),
      portfolio.showSkills ? API.skills(me.id) : [],
      portfolio.showCertificates ? API.certificates(me.id) : []
    ]);
    const doc = await build({ me, portfolio, profile, skills, certificates });
    doc.save('portfolio-' + (portfolio.publicSlug || 'evolio') + '.pdf');
  }

  window.EvolioPortfolioPdf = { download, build };
})();
