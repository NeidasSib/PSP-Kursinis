'use strict';

/*
 * Browser interface for the triage API. It only calls the same REST endpoints as curl does;
 * every permission and tenant check happens on the server.
 */

const TOKEN_KEY = 'triage.accessToken';
const REFRESH_INTERVAL_MS = 2000;
const PAGE = '?size=20&sort=id,desc';

const STATUS_LABELS = {
    PENDING: 'Apdorojama',
    TICKET_CREATED: 'Užklausa sukurta',
    NO_TICKET: 'Užklausos nereikia',
    FAILED: 'Nepavyko'
};

const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH'];

const element = id => document.getElementById(id);

let refreshTimer = null;

/** Calls the API with the saved token. Returns the parsed JSON body, or throws an Error with the server's message. */
async function api(method, path, body) {
    const headers = {'Content-Type': 'application/json'};
    const token = sessionStorage.getItem(TOKEN_KEY);
    if (token) {
        headers.Authorization = 'Bearer ' + token;
    }
    const response = await fetch(path, {method, headers, body: body ? JSON.stringify(body) : undefined});
    if (response.status === 401 && token) {
        logOut();
    }
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        throw new Error(errorMessage(response.status, data));
    }
    return data;
}

function errorMessage(status, data) {
    if (status === 403) {
        return 'Neturite teisės atlikti šio veiksmo (403).';
    }
    const detail = data && (data.detail || data.message);
    return detail ? `${detail} (${status})` : `Klaida ${status}`;
}

/** Creates an element with text content only, so user text is never interpreted as HTML. */
function cell(tag, text, className) {
    const node = document.createElement(tag);
    node.textContent = text;
    if (className) {
        node.className = className;
    }
    return node;
}

function showError(id, error) {
    element(id).textContent = error ? error.message : '';
}

async function logIn(event) {
    event.preventDefault();
    const form = event.target;
    try {
        const result = await api('POST', '/auth/login', {email: form.email.value, password: form.password.value});
        sessionStorage.setItem(TOKEN_KEY, result.accessToken);
        showError('login-error', null);
        await showApp();
    } catch (error) {
        showError('login-error', error);
    }
}

function logOut() {
    sessionStorage.removeItem(TOKEN_KEY);
    clearInterval(refreshTimer);
    element('app-view').hidden = true;
    element('user-bar').hidden = true;
    element('login-view').hidden = false;
}

async function showApp() {
    const me = await api('GET', '/me');
    element('user-info').textContent = `${me.email} · ${me.tenantName} · ${me.role}`;
    element('login-view').hidden = true;
    element('user-bar').hidden = false;
    element('app-view').hidden = false;
    await Promise.all([loadSettings(), refreshLists()]);
    clearInterval(refreshTimer);
    refreshTimer = setInterval(refreshLists, REFRESH_INTERVAL_MS);
}

async function submitComment(event) {
    event.preventDefault();
    const text = event.target.text;
    try {
        await api('POST', '/comments', {text: text.value});
        text.value = '';
        updateCharCount();
        showError('comment-error', null);
        await refreshLists();
    } catch (error) {
        showError('comment-error', error);
    }
}

function updateCharCount() {
    element('char-count').textContent = element('comment-form').text.value.length;
}

async function loadSettings() {
    const settings = await api('GET', '/settings');
    element('settings-form').featurePriority.value = settings.featurePriority;
}

async function saveSettings(event) {
    event.preventDefault();
    element('settings-saved').textContent = '';
    try {
        await api('PUT', '/settings', {featurePriority: event.target.featurePriority.value});
        showError('settings-error', null);
        element('settings-saved').textContent = 'Išsaugota. Galioja naujiems šios organizacijos komentarams.';
    } catch (error) {
        showError('settings-error', error);
        await loadSettings();
    }
}

async function refreshLists() {
    try {
        const [comments, tickets] = await Promise.all([api('GET', '/comments' + PAGE), api('GET', '/tickets' + PAGE)]);
        renderComments(comments.content);
        if (!element('tickets').contains(document.activeElement)) {
            renderTickets(tickets.content);
        }
    } catch (error) {
        showError('tickets-error', error);
    }
}

function renderComments(comments) {
    const rows = comments.map(comment => {
        const row = document.createElement('tr');
        const status = document.createElement('td');
        status.append(cell('span', STATUS_LABELS[comment.triageStatus], 'status status-' + comment.triageStatus));
        row.append(
            cell('td', comment.id),
            cell('td', comment.text),
            status,
            cell('td', new Date(comment.createdAt).toLocaleString('lt-LT')));
        return row;
    });
    element('comments').replaceChildren(...rows);
}

function renderTickets(tickets) {
    const rows = tickets.map(ticket => {
        const row = document.createElement('tr');
        const text = document.createElement('td');
        text.append(cell('div', ticket.title), cell('div', ticket.summary, 'summary'));
        const priority = document.createElement('td');
        priority.append(prioritySelect(ticket));
        row.append(cell('td', ticket.id), text, cell('td', ticket.category), priority, cell('td', '#' + ticket.commentId));
        return row;
    });
    element('tickets').replaceChildren(...rows);
}

/** A support agent may change a ticket's priority by hand (PATCH /tickets/{id}). */
function prioritySelect(ticket) {
    const select = document.createElement('select');
    PRIORITIES.forEach(priority => select.append(new Option(priority, priority, false, priority === ticket.priority)));
    select.addEventListener('change', async () => {
        try {
            await api('PATCH', `/tickets/${ticket.id}`, {priority: select.value});
            showError('tickets-error', null);
        } catch (error) {
            showError('tickets-error', error);
        }
    });
    return select;
}

element('login-form').addEventListener('submit', logIn);
element('logout').addEventListener('click', logOut);
element('comment-form').addEventListener('submit', submitComment);
element('comment-form').text.addEventListener('input', updateCharCount);
element('settings-form').addEventListener('submit', saveSettings);

if (sessionStorage.getItem(TOKEN_KEY)) {
    showApp().catch(logOut);
}
