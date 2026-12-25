'use strict';

const MATCH = 'demo';
const MAX_ITEMS = 60;
const $ = id => document.getElementById(id);

let session = load();       // { token, user }
let signupMode = false;
let socket = null;
let lastSeq = 0;
let retryMs = 1000;
let teams = ['Team A', 'Team B'];

function load() {
  try { return JSON.parse(localStorage.getItem('kb-session')); } catch { return null; }
}
function save(value) {
  session = value;
  try {
    if (value) localStorage.setItem('kb-session', JSON.stringify(value));
    else localStorage.removeItem('kb-session');
  } catch { /* private mode: sirf is tab me login rahega */ }
}

// ---------- API ----------
async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (session) headers.Authorization = 'Bearer ' + session.token;
  const response = await fetch(path, { ...options, headers });
  if (response.status === 401 && session) { logout(); }
  if (!response.ok) throw Object.assign(new Error('Request failed'), { status: response.status });
  return response.json();
}

// ---------- Login / signup ----------
function showAuth() {
  $('authView').hidden = false;
  $('matchView').hidden = true;
  $('userBox').hidden = true;
}

$('authToggle').addEventListener('click', () => {
  signupMode = !signupMode;
  $('authTitle').textContent = $('authSubmit').textContent = signupMode ? 'Sign up' : 'Log in';
  $('authToggle').textContent = signupMode ? 'Have an account? Log in' : 'New here? Create an account';
  $('nameRow').hidden = !signupMode;
  $('name').required = signupMode;
  $('authError').textContent = '';
});

$('authForm').addEventListener('submit', async event => {
  event.preventDefault();
  const body = { email: $('email').value, password: $('password').value };
  if (signupMode) body.name = $('name').value;
  $('authSubmit').disabled = true;
  $('authError').textContent = '';
  try {
    save(await api('/api/auth/' + (signupMode ? 'signup' : 'login'), { method: 'POST', body: JSON.stringify(body) }));
    $('password').value = '';
    showMatch();
  } catch (error) {
    const messages = { 401: 'Wrong email or password.', 409: 'This email is already registered.', 400: 'Please check the details.' };
    $('authError').textContent = messages[error.status] || 'Could not reach the server. Try again.';
  } finally {
    $('authSubmit').disabled = false;
  }
});

function logout() {
  save(null);
  if (socket) { socket.onclose = null; socket.close(); socket = null; }
  $('feed').replaceChildren();
  showAuth();
}
$('logout').addEventListener('click', logout);

// ---------- Match ----------
function setStatus(text, bad = false) {
  $('status').textContent = text;
  $('status').classList.toggle('bad', bad);
}

async function showMatch() {
  $('authView').hidden = true;
  $('matchView').hidden = false;
  $('userBox').hidden = false;
  $('userName').textContent = session.user.name;
  setStatus('Loading match…');
  try {
    const board = await api('/api/matches/' + MATCH);
    teams = [board.teamA, board.teamB];
    renderScore(board.innings, board.runs, board.wickets, board.overs, board.target);
    lastSeq = Math.max(board.lastSeq - 30, 0);   // pichli 30 balls bhi dikhao
    connect();
  } catch (error) {
    if (!session) return;
    setStatus('Could not load the match. Retrying…', true);
    setTimeout(() => session && showMatch(), 5000);
  }
}

// ---------- WebSocket: toot jaye to last seq se dobara jodo ----------
function connect() {
  if (socket) { socket.onclose = null; socket.close(); }
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
  socket = new WebSocket(`${protocol}://${location.host}/ws?matchId=${MATCH}&since=${lastSeq}`);
  socket.onopen = () => { retryMs = 1000; setStatus('● Live'); };
  socket.onmessage = event => {
    const message = JSON.parse(event.data);
    if (message.type === 'ball') onBall(message);
    else if (message.type === 'commentary') onCommentary(message);
  };
  socket.onclose = () => {
    setStatus('Connection lost. Reconnecting…', true);
    setTimeout(() => session && connect(), retryMs);
    retryMs = Math.min(retryMs * 2, 10000);
  };
}

function renderScore(innings, runs, wickets, overs, target) {
  $('battingTeam').textContent = teams[innings - 1] + (innings === 1 ? ' · 1st innings' : ' · 2nd innings');
  $('runs').textContent = runs + '/' + wickets;
  $('overs').textContent = overs;
  const [complete, extra] = overs.split('.').map(Number);
  const balls = complete * 6 + extra;
  $('runRate').textContent = balls ? (runs * 6 / balls).toFixed(2) : '0.00';
  let chase = '';
  if (target) {
    const need = target - runs;
    chase = need > 0 ? `· Need ${need} from ${120 - balls} balls (target ${target})` : '· Target reached';
  }
  $('chase').textContent = chase;
}

function label(ball) {
  if (ball.wicket) return ['W', 'out'];
  if (ball.extraType === 'WIDE') return ['Wd', ''];
  if (ball.extraType === 'NO_BALL') return ['Nb', ''];
  return [String(ball.runs), ball.runs === 4 ? 'four' : ball.runs === 6 ? 'six' : ''];
}

function span(className, text) {
  const element = document.createElement('span');
  element.className = className;
  element.textContent = text;     // textContent: HTML inject nahi ho sakta
  return element;
}

function onBall(ball) {
  if (ball.seq <= lastSeq) return;     // duplicate
  lastSeq = ball.seq;
  renderScore(ball.innings, ball.totalRuns, ball.totalWickets, ball.overs, ball.target);
  $('players').textContent = `Batting: ${ball.batter} · Bowling: ${ball.bowler}`;

  const [text, kind] = label(ball);
  const item = document.createElement('li');
  item.dataset.seq = ball.seq;
  item.append(span('ov', `${ball.over - 1}.${ball.ball}`), span('badge ' + kind, text), span('line', ball.commentary));
  $('feed').prepend(item);
  $('empty').hidden = true;
  while ($('feed').children.length > MAX_ITEMS) $('feed').lastElementChild.remove();

  // screen reader ko har ball nahi, sirf badi ghatna batao
  if (ball.wicket || ball.runs >= 4) {
    $('announce').textContent = `${ball.commentary} Score ${ball.totalRuns} for ${ball.totalWickets}.`;
  }
}

// AI line baad me aati hai, template ko badal deti hai
function onCommentary(message) {
  const line = $('feed').querySelector(`li[data-seq="${Number(message.ballSeq)}"] .line`);
  if (line) line.textContent = message.text;
}

if (session) showMatch(); else showAuth();
