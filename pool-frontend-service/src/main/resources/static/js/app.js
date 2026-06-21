const AUTH_URL = 'http://localhost:8081';
const WORLDCUP_URL = 'http://localhost:8082';
const BET_URL = 'http://localhost:8083';
const TOKEN_KEY = 'predictpool.token';
const POOL_KEY = 'predictpool.currentPoolId';

const state = {
    token: localStorage.getItem(TOKEN_KEY),
    currentPoolId: localStorage.getItem(POOL_KEY)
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
        loadMatches();
    } catch (error) {
        message.textContent = error.message;
    }
}

async function handleCreatePool(event) {
    event.preventDefault();

    const name = document.getElementById('pool-name').value.trim();
    const message = document.getElementById('pool-message');

    if (!state.token) {
        message.textContent = 'Faça login antes de criar um bolão.';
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
        message.textContent = `Bolão criado: ${pool.name}`;
    } catch (error) {
        message.textContent = error.message;
    }
}

async function handleSaveBet() {
    const message = document.getElementById('bet-message');

    if (!state.token) {
        message.textContent = 'Faça login antes de salvar um palpite.';
        return;
    }

    if (!state.currentPoolId) {
        message.textContent = 'Crie ou selecione um bolão antes de apostar.';
        return;
    }

    const matchId = document.getElementById('bet-match-id').value;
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
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(POOL_KEY);
    updateAuthUI();
    document.getElementById('login-message').textContent = 'Você saiu da sessão.';
}

async function loadMatches() {
    const list = document.getElementById('match-list');

    if (!state.token) {
        return;
    }

    try {
        const data = await request(`${WORLDCUP_URL}/api/world-cups/2026/matches`, {
            headers: authHeaders()
        });

        list.innerHTML = data.matches.map(matchToCard).join('');

        const openMatch = data.matches.find(match => match.acceptsBets);
        if (openMatch) {
            document.getElementById('bet-match-id').value = openMatch.id;
            document.querySelector('.bet-card h3').textContent = `${openMatch.homeTeam} x ${openMatch.awayTeam}`;
            document.querySelectorAll('.bet-card label span').forEach(element => element.remove());
            document.querySelector('.bet-card label').insertAdjacentHTML('afterbegin', `<span>${openMatch.homeTeam}</span>`);
            document.querySelectorAll('.bet-card label')[1].insertAdjacentHTML('afterbegin', `<span>${openMatch.awayTeam}</span>`);
        }
    } catch (error) {
        list.innerHTML = `<p class="form-status">${error.message}</p>`;
    }
}

function matchToCard(match) {
    const statusClass = match.status === 'FINISHED' ? 'finished' : match.status === 'IN_PLAY' ? 'live' : 'scheduled';
    const result = match.status === 'FINISHED' ? `${match.homeScore} x ${match.awayScore}` : match.status === 'IN_PLAY' ? `${match.homeScore ?? '-'} x ${match.awayScore ?? '-'}` : 'vs';
    const detail = match.status === 'FINISHED' ? 'Encerrada' : match.status === 'IN_PLAY' ? 'Em andamento' : match.acceptsBets ? 'Aberta para palpites' : 'Indisponível para palpites';

    return `
        <article class="match-card ${statusClass}">
            <span class="match-round">${match.round}</span>
            <div class="match-teams">
                <strong>${match.homeTeam}</strong>
                <b>${result}</b>
                <strong>${match.awayTeam}</strong>
            </div>
            <small>${detail}</small>
        </article>
    `;
}

function updateAuthUI() {
    const link = document.getElementById('auth-link');
    const saveBet = document.getElementById('save-bet');
    const poolForm = document.getElementById('pool-form');

    link.textContent = state.token ? 'Sair' : 'Entrar';
    saveBet.disabled = !state.token || !state.currentPoolId;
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
