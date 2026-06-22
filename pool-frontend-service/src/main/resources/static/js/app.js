const AUTH_URL = 'http://localhost:8081';
const WORLDCUP_URL = 'http://localhost:8082';
const BET_URL = 'http://localhost:8083';
const TOKEN_KEY = 'predictpool.token';
const POOL_KEY = 'predictpool.currentPoolId';
const TEST_USER = {
    email: 'teste@predictpool.com',
    password: 'Predict@2026'
};

const state = {
    token: localStorage.getItem(TOKEN_KEY),
    currentPoolId: localStorage.getItem(POOL_KEY),
    matches: []
};

document.addEventListener('DOMContentLoaded', init);

function init() {
    updateAuthUI();
    bindEvents();
    loadMatches();
}

function bindEvents() {
    document.getElementById('login-form').addEventListener('submit', handleLogin);
    document.getElementById('pool-form').addEventListener('submit', handleCreatePool);
    document.getElementById('save-bet').addEventListener('click', handleSaveBet);
    document.getElementById('auth-link').addEventListener('click', handleAuthLink);
    document.getElementById('fill-test-login').addEventListener('click', fillTestLogin);
}

function fillTestLogin() {
    document.getElementById('login-email').value = TEST_USER.email;
    document.getElementById('login-password').value = TEST_USER.password;
    document.getElementById('login-message').textContent = 'Credenciais de teste preenchidas.';
}

async function handleLogin(event) {
    event.preventDefault();

    const email = document.getElementById('login-email').value.trim();
    const password = document.getElementById('login-password').value;
    const message = document.getElementById('login-message');

    try {
        message.textContent = 'Entrando...';
        const response = await request(`${AUTH_URL}/auth/login`, {
            method: 'POST',
            headers: jsonHeaders(),
            body: JSON.stringify({ email, password })
        });

        state.token = response.token;
        localStorage.setItem(TOKEN_KEY, state.token);
        updateAuthUI();
        message.textContent = 'Login realizado com sucesso.';
        await loadMatches();
    } catch (error) {
        message.textContent = error.message;
    }
}

async function handleCreatePool(event) {
    event.preventDefault();

    const name = document.getElementById('pool-name').value.trim();
    const message = document.getElementById('pool-message');

    if (!state.token) {
        message.textContent = 'Faca login antes de criar um bolao.';
        return;
    }

    try {
        const pool = await request(`${BET_URL}/api/pools`, {
            method: 'POST',
            headers: authJsonHeaders(),
            body: JSON.stringify({ name })
        });

        state.currentPoolId = pool.id;
        localStorage.setItem(POOL_KEY, state.currentPoolId);
        updateAuthUI();
        message.textContent = `Bolao criado: ${pool.name}`;
    } catch (error) {
        message.textContent = error.message;
    }
}

async function handleSaveBet() {
    const message = document.getElementById('bet-message');

    if (!state.token) {
        message.textContent = 'Faca login antes de salvar um palpite.';
        return;
    }

    if (!state.currentPoolId) {
        message.textContent = 'Crie ou selecione um bolao antes de apostar.';
        return;
    }

    const matchId = document.getElementById('bet-match-id').value;
    if (!matchId) {
        message.textContent = 'Nenhuma partida aberta para palpite foi carregada.';
        return;
    }

    const homeScore = Number(document.getElementById('bet-home-score').value);
    const awayScore = Number(document.getElementById('bet-away-score').value);

    try {
        await request(`${BET_URL}/api/pools/${state.currentPoolId}/bets/${matchId}`, {
            method: 'POST',
            headers: authJsonHeaders(),
            body: JSON.stringify({ homeScore, awayScore })
        });

        message.textContent = 'Palpite salvo com sucesso.';
    } catch (error) {
        message.textContent = error.message;
    }
}

function handleAuthLink(event) {
    if (!state.token) {
        return;
    }

    event.preventDefault();
    state.token = null;
    state.currentPoolId = null;
    state.matches = [];
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(POOL_KEY);
    updateAuthUI();
    resetMatches('Entre para carregar as partidas reais.');
    document.getElementById('login-message').textContent = 'Voce saiu da sessao.';
}

async function loadMatches() {
    if (!state.token) {
        resetMatches('Entre para carregar as partidas reais.');
        return;
    }

    const list = document.getElementById('match-list');
    list.innerHTML = '<p class="form-status">Carregando partidas reais...</p>';

    try {
        const data = await request(`${WORLDCUP_URL}/api/world-cups/2026/matches`, {
            headers: authHeaders()
        });

        state.matches = data.matches || [];
        renderMatches();
        renderFeaturedMatch();
        renderBetSlip();
        updateAuthUI();
    } catch (error) {
        resetMatches(error.message);
    }
}

function renderMatches() {
    const list = document.getElementById('match-list');
    document.getElementById('matches-count').textContent = state.matches.length;

    if (!state.matches.length) {
        list.innerHTML = '<p class="form-status">Nenhuma partida real retornada pela API oficial.</p>';
        return;
    }

    list.innerHTML = state.matches.map(matchToCard).join('');
}

function renderFeaturedMatch() {
    const featured = state.matches.find(match => match.status === 'IN_PLAY')
        || state.matches.find(match => match.status === 'FINISHED')
        || state.matches[0];

    if (!featured) {
        setFeatured('-', 'vs', '-', 'Sem partida carregada', 'Dados carregados pela API oficial');
        return;
    }

    setFeatured(
        featured.homeTeam,
        matchScore(featured),
        featured.awayTeam,
        statusLabel(featured),
        `${featured.round || 'Copa 2026'} - ${formatDate(featured.kickoffAt)}`
    );
}

function renderBetSlip() {
    const openMatch = state.matches.find(match => match.acceptsBets);
    const saveBet = document.getElementById('save-bet');

    if (!openMatch) {
        document.getElementById('bet-title').textContent = 'Nenhuma partida aberta';
        document.getElementById('bet-match-id').value = '';
        document.getElementById('bet-home-team').textContent = 'Mandante';
        document.getElementById('bet-away-team').textContent = 'Visitante';
        saveBet.disabled = true;
        return;
    }

    document.getElementById('bet-title').textContent = `${openMatch.homeTeam} x ${openMatch.awayTeam}`;
    document.getElementById('bet-match-id').value = openMatch.id;
    document.getElementById('bet-home-team').textContent = openMatch.homeTeam;
    document.getElementById('bet-away-team').textContent = openMatch.awayTeam;
    saveBet.disabled = !state.token || !state.currentPoolId;
}

function resetMatches(message) {
    state.matches = [];
    document.getElementById('matches-count').textContent = '-';
    document.getElementById('match-list').innerHTML = `<p class="form-status">${escapeHtml(message)}</p>`;
    setFeatured('-', 'vs', '-', 'Aguardando dados reais', 'Dados carregados pela API oficial');
    renderBetSlip();
}

function setFeatured(homeTeam, score, awayTeam, status, detail) {
    document.getElementById('featured-home').textContent = homeTeam;
    document.getElementById('featured-score').textContent = score;
    document.getElementById('featured-away').textContent = awayTeam;
    document.getElementById('featured-status').textContent = status;
    document.getElementById('featured-detail').textContent = detail;
}

function matchToCard(match) {
    const statusClass = match.status === 'FINISHED' ? 'finished' : match.status === 'IN_PLAY' ? 'live' : 'scheduled';

    return `
        <article class="match-card ${statusClass}">
            <span class="match-round">${escapeHtml(match.round || 'Copa 2026')}</span>
            <div class="match-teams">
                <strong>${escapeHtml(match.homeTeam)}</strong>
                <b>${escapeHtml(matchScore(match))}</b>
                <strong>${escapeHtml(match.awayTeam)}</strong>
            </div>
            <small>${escapeHtml(statusLabel(match))} - ${escapeHtml(formatDate(match.kickoffAt))}</small>
        </article>
    `;
}

function matchScore(match) {
    if (match.status === 'FINISHED' || match.status === 'IN_PLAY') {
        return `${match.homeScore ?? '-'} x ${match.awayScore ?? '-'}`;
    }

    return 'vs';
}

function statusLabel(match) {
    if (match.status === 'FINISHED') {
        return 'Encerrada';
    }

    if (match.status === 'IN_PLAY') {
        return 'Em andamento';
    }

    return match.acceptsBets ? 'Aberta para palpites' : 'Indisponivel para palpites';
}

function formatDate(value) {
    if (!value) {
        return '-';
    }

    return new Intl.DateTimeFormat('pt-BR', {
        dateStyle: 'short',
        timeStyle: 'short'
    }).format(new Date(value));
}

function updateAuthUI() {
    const link = document.getElementById('auth-link');
    const saveBet = document.getElementById('save-bet');
    const poolForm = document.getElementById('pool-form');
    const hasOpenMatch = Boolean(document.getElementById('bet-match-id').value);

    link.textContent = state.token ? 'Sair' : 'Entrar';
    saveBet.disabled = !state.token || !state.currentPoolId || !hasOpenMatch;
    poolForm.style.pointerEvents = state.token ? 'auto' : 'none';
    poolForm.style.opacity = state.token ? '1' : '0.55';
}

async function request(url, options = {}) {
    const response = await fetch(url, options);
    const data = await response.json().catch(() => null);

    if (!response.ok) {
        throw new Error(data?.error || response.statusText);
    }

    return data;
}

function jsonHeaders() {
    return { 'Content-Type': 'application/json' };
}

function authHeaders() {
    return {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${state.token}`
    };
}

function authJsonHeaders() {
    return {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${state.token}`
    };
}

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#039;');
}
