/* ==========================================================
   Assistant IA — fenêtre de discussion avec Ollama
   window.EvolioChat.mount(me) après la connexion (voir user.js).
   Passe par UserService : POST /api/ai/chat  { question, history }
   Dépend de : user-api.js
   ========================================================== */
(function () {
  const MAX_LENGTH = 2000;   // même limite que le serveur
  const HISTORY_SENT = 20;   // messages précédents envoyés au modèle
  const SLOW_AFTER = 12000;  // ms avant d'afficher « le modèle réfléchit… »

  const SUGGESTIONS = [
    'Comment rendre mon portfolio plus attractif ?',
    'Quelles compétences développer pour mon parcours ?',
    'Explique-moi les microservices simplement.'
  ];

  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* Mise en forme simple des réponses (le texte est échappé avant) */
  function format(text) {
    const blocks = [];
    let html = esc(text).replace(/```[\w-]*\n?([\s\S]*?)```/g, (m, code) => {
      blocks.push('<pre><code>' + code.replace(/\n$/, '') + '</code></pre>');
      return '\u0000' + (blocks.length - 1) + '\u0000';
    });
    const inline = (s) => s
      .replace(/`([^`\n]+)`/g, '<code>$1</code>')
      .replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>')
      .replace(/(^|[\s(])\*([^*\n]+)\*/g, '$1<em>$2</em>');

    html = html.split(/\n{2,}/).map((part) => {
      if (/^\u0000\d+\u0000$/.test(part.trim())) return part.trim();
      const lines = part.split('\n');
      if (lines.every((l) => /^\s*[-*•]\s+/.test(l))) return '<ul>' + lines.map((l) => '<li>' + inline(l.replace(/^\s*[-*•]\s+/, '')) + '</li>').join('') + '</ul>';
      if (lines.every((l) => /^\s*\d+[.)]\s+/.test(l))) return '<ol>' + lines.map((l) => '<li>' + inline(l.replace(/^\s*\d+[.)]\s+/, '')) + '</li>').join('') + '</ol>';
      if (/^#{1,4}\s/.test(lines[0]) && lines.length === 1) return '<p><strong>' + inline(lines[0].replace(/^#{1,4}\s+/, '')) + '</strong></p>';
      return '<p>' + inline(lines.join('<br>')) + '</p>';
    }).join('');
    return html.replace(/\u0000(\d+)\u0000/g, (m, i) => blocks[i]);
  }

  function mount(me) {
    if (document.querySelector('.ai-launcher')) return;
    const API = window.EvolioUser;
    const storeKey = 'evolio.chat.' + me.id;
    let messages = [];
    try { messages = JSON.parse(sessionStorage.getItem(storeKey)) || []; } catch (e) { messages = []; }
    let sending = false;

    const launcher = document.createElement('button');
    launcher.type = 'button';
    launcher.className = 'ai-launcher';
    launcher.setAttribute('aria-expanded', 'false');
    launcher.setAttribute('aria-controls', 'ai-chat');
    launcher.innerHTML = '<i class="fa-solid fa-wand-magic-sparkles" aria-hidden="true"></i><span>Assistant IA</span>';

    const panel = document.createElement('section');
    panel.id = 'ai-chat';
    panel.className = 'ai-panel';
    panel.hidden = true;
    panel.setAttribute('role', 'dialog');
    panel.setAttribute('aria-label', 'Assistant Evolio');
    panel.innerHTML = `
      <header class="ai-head">
        <span class="ai-bot" aria-hidden="true"><i class="fa-solid fa-robot"></i></span>
        <div class="ai-head-text">
          <strong>Assistant Evolio</strong>
          <small><span class="ai-dot" aria-hidden="true"></span> IA locale · Ollama</small>
        </div>
        <button type="button" class="ai-icon" data-act="reset" title="Nouvelle conversation" aria-label="Nouvelle conversation"><i class="fa-solid fa-rotate-left" aria-hidden="true"></i></button>
        <button type="button" class="ai-icon" data-act="close" title="Fermer" aria-label="Fermer l'assistant"><i class="fa-solid fa-xmark" aria-hidden="true"></i></button>
      </header>
      <div class="ai-log" aria-live="polite"></div>
      <form class="ai-form">
        <label for="ai-input" class="sr-only">Votre message</label>
        <textarea id="ai-input" rows="1" maxlength="${MAX_LENGTH}" placeholder="Posez votre question…"></textarea>
        <button type="submit" class="ai-send" aria-label="Envoyer"><i class="fa-solid fa-paper-plane" aria-hidden="true"></i></button>
      </form>
      <p class="ai-foot"><span>Entrée pour envoyer · Maj+Entrée pour aller à la ligne</span><span class="ai-count"></span></p>`;

    document.body.append(launcher, panel);
    const log = panel.querySelector('.ai-log');
    const form = panel.querySelector('.ai-form');
    const input = panel.querySelector('#ai-input');
    const send = panel.querySelector('.ai-send');
    const count = panel.querySelector('.ai-count');

    const save = () => { try { sessionStorage.setItem(storeKey, JSON.stringify(messages.slice(-60))); } catch (e) { /* stockage plein */ } };
    const scroll = () => { log.scrollTop = log.scrollHeight; };

    function bubble(m) {
      const mine = m.role === 'user';
      return `<div class="ai-msg ${mine ? 'me' : 'bot'}">
        ${mine ? '' : '<span class="ai-mini" aria-hidden="true"><i class="fa-solid fa-robot"></i></span>'}
        <div class="ai-bubble">${mine ? '<p>' + esc(m.content).replace(/\n/g, '<br>') + '</p>' : format(m.content)}</div>
      </div>`;
    }

    function render() {
      const welcome = `
        <div class="ai-welcome">
          <span class="ai-bot big" aria-hidden="true"><i class="fa-solid fa-robot"></i></span>
          <h3>Bonjour ${esc(me.prenom)} 👋</h3>
          <p>Je suis l'assistant d'Evolio. Posez-moi une question sur vos cours, vos compétences ou votre portfolio.</p>
          <div class="ai-chips">${SUGGESTIONS.map((s) => `<button type="button" class="ai-chip" data-q="${esc(s)}">${esc(s)}</button>`).join('')}</div>
        </div>`;
      log.innerHTML = messages.length ? messages.map(bubble).join('') : welcome;
      scroll();
    }

    function setBusy(on) {
      sending = on;
      send.disabled = on;
      input.setAttribute('aria-busy', String(on));
    }

    function grow() {
      input.style.height = 'auto';
      input.style.height = Math.min(input.scrollHeight, 140) + 'px';
      const left = MAX_LENGTH - input.value.length;
      count.textContent = left < 200 ? left + ' caractères restants' : '';
    }

    async function ask(question) {
      question = question.trim();
      if (!question || sending) return;
      const history = messages.slice(-HISTORY_SENT);
      messages.push({ role: 'user', content: question });
      save();
      render();
      input.value = '';
      grow();
      setBusy(true);

      const typing = document.createElement('div');
      typing.className = 'ai-msg bot';
      typing.innerHTML = '<span class="ai-mini" aria-hidden="true"><i class="fa-solid fa-robot"></i></span><div class="ai-bubble ai-typing" aria-label="L\'assistant écrit"><i></i><i></i><i></i></div>';
      log.append(typing);
      scroll();
      const slow = setTimeout(() => {
        typing.querySelector('.ai-bubble').insertAdjacentHTML('afterend', '<small class="ai-slow">Le modèle réfléchit… une IA locale peut prendre jusqu\'à une minute.</small>');
        scroll();
      }, SLOW_AFTER);

      try {
        const res = await API.chat(question, history);
        messages.push({ role: 'assistant', content: res.answer });
        save();
        render();
      } catch (e) {
        typing.remove();
        // la question non traitée sort de l'historique : on la remet dans le champ
        messages.pop();
        save();
        render();
        input.value = question;
        grow();
        log.insertAdjacentHTML('beforeend', `<div class="ai-error" role="alert"><i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i><span>${esc(e.message)}</span><button type="button" class="ai-retry">Réessayer</button></div>`);
        scroll();
      } finally {
        clearTimeout(slow);
        setBusy(false);
        input.focus();
      }
    }

    function open() {
      panel.hidden = false;
      requestAnimationFrame(() => panel.classList.add('is-open'));
      launcher.setAttribute('aria-expanded', 'true');
      launcher.classList.add('is-hidden');
      render();
      input.focus();
    }

    function close() {
      panel.classList.remove('is-open');
      launcher.setAttribute('aria-expanded', 'false');
      launcher.classList.remove('is-hidden');
      setTimeout(() => { if (!panel.classList.contains('is-open')) panel.hidden = true; }, 200);
      launcher.focus();
    }

    launcher.addEventListener('click', open);
    panel.addEventListener('keydown', (e) => { if (e.key === 'Escape') close(); });
    panel.addEventListener('click', (e) => {
      const act = e.target.closest('[data-act]');
      if (act && act.dataset.act === 'close') close();
      if (act && act.dataset.act === 'reset' && !sending) { messages = []; save(); render(); input.focus(); }
      const chip = e.target.closest('.ai-chip');
      if (chip) ask(chip.dataset.q);
      if (e.target.closest('.ai-retry')) { e.target.closest('.ai-error').remove(); ask(input.value); }
    });
    form.addEventListener('submit', (e) => { e.preventDefault(); ask(input.value); });
    input.addEventListener('input', grow);
    input.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) { e.preventDefault(); ask(input.value); }
    });
  }

  window.EvolioChat = { mount, format };
})();
