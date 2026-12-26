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
  window.speechSynthesis?.cancel();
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
  resetPanels();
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
  socket.onopen = () => {
    retryMs = 1000;
    setStatus('● Live');
    loadChat();     // chat replay me nahi aata, isliye dobara lao
  };
  socket.onmessage = event => {
    const message = JSON.parse(event.data);
    if (message.type === 'ball') onBall(message);
    else if (message.type === 'commentary') onCommentary(message);
    else if (message.type === 'chat') addChat(message);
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
  const overKey = `${ball.game}-${ball.innings}-${ball.over}`;
  if (overKey !== currentOver) {          // naya over: prediction aur leaderboard badle
    currentOver = overKey;
    scheduleOverRefresh();
  }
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

// ---------- Tabs (arrow keys se bhi) ----------
const tabs = [...document.querySelectorAll('[role="tab"]')];

function selectTab(tab) {
  for (const t of tabs) {
    const active = t === tab;
    t.setAttribute('aria-selected', String(active));
    t.tabIndex = active ? 0 : -1;
    $(t.getAttribute('aria-controls')).hidden = !active;
  }
  if (tab.id === 'tab-predict') refreshPredict();
  if (tab.id === 'tab-chat') $('chat').scrollTop = $('chat').scrollHeight;
}

tabs.forEach((tab, index) => {
  tab.addEventListener('click', () => selectTab(tab));
  tab.addEventListener('keydown', event => {
    const step = { ArrowRight: 1, ArrowLeft: -1 }[event.key];
    if (!step) return;
    const next = tabs[(index + step + tabs.length) % tabs.length];
    selectTab(next);
    next.focus();
  });
});

function resetPanels() {
  currentOver = '';
  predicted = '';
  open = null;
  $('chat').replaceChildren();
  $('leaders').replaceChildren();
  $('answer').textContent = $('question').value = $('chatText').value = '';
  $('predictMsg').textContent = $('chatError').textContent = $('askError').textContent = '';
  selectTab(tabs[0]);
}

// ---------- Predictions ----------
let currentOver = '';
let predicted = '';       // jis over par prediction de chuke
let open = null;
let overTimer = null;
const bucketButtons = [...document.querySelectorAll('[data-bucket]')];
const openKey = () => open && `${open.game}-${open.innings}-${open.over}`;

function scheduleOverRefresh() {
  if ($('panel-predict').hidden) return;
  clearTimeout(overTimer);                 // replay me kai over aayein to ek hi call
  overTimer = setTimeout(refreshPredict, 500);
}

function refreshPredict() {
  refreshOpenOver();
  refreshLeaderboard();
}

async function refreshOpenOver() {
  try {
    open = await api(`/api/matches/${MATCH}/predictions/open`);
    const done = predicted === openKey();
    $('openOver').textContent = `Open now: innings ${open.innings}, over ${open.over}`;
    bucketButtons.forEach(button => button.disabled = done);
    $('predictMsg').textContent = done ? 'Prediction saved for this over.' : '';
  } catch {
    open = null;
    $('openOver').textContent = 'Could not load the next over. Open this tab again to retry.';
    bucketButtons.forEach(button => button.disabled = true);
  }
}

bucketButtons.forEach(button => button.addEventListener('click', async () => {
  if (!open) return;
  const target = open;
  bucketButtons.forEach(b => b.disabled = true);
  try {
    await api(`/api/matches/${MATCH}/predictions`, {
      method: 'POST',
      body: JSON.stringify({ innings: target.innings, over: target.over, bucket: button.dataset.bucket })
    });
    predicted = `${target.game}-${target.innings}-${target.over}`;
    $('predictMsg').textContent = `Saved: ${button.dataset.bucket} runs for over ${target.over}.`;
  } catch (error) {
    await refreshOpenOver();
    $('predictMsg').textContent = error.status === 409
      ? 'That over is locked or already predicted.' : 'Could not save. Try again.';
  }
}));

async function refreshLeaderboard() {
  try {
    const { leaderboard } = await api(`/api/matches/${MATCH}/leaderboard`);
    $('leaders').replaceChildren(...leaderboard.slice(0, 10).map(row => {
      const item = document.createElement('li');
      item.textContent = `${row.name}: ${row.points} points`;
      return item;
    }));
    $('boardMsg').textContent = leaderboard.length ? '' : 'No scores yet. Make the first prediction!';
  } catch {
    $('boardMsg').textContent = 'Could not load the leaderboard.';
  }
}

// ---------- Chat ----------
function addChat(message) {
  const list = $('chat');
  if (list.querySelector(`li[data-id="${Number(message.id)}"]`)) return;
  const nearBottom = list.scrollHeight - list.scrollTop - list.clientHeight < 60;
  const item = document.createElement('li');
  item.dataset.id = message.id;
  item.append(span('who', message.name + ': '), span('', message.text));
  list.append(item);
  while (list.children.length > 100) list.firstElementChild.remove();
  if (nearBottom) list.scrollTop = list.scrollHeight;
  $('chatEmpty').textContent = '';
}

async function loadChat() {
  try {
    const { messages } = await api(`/api/matches/${MATCH}/chat`);
    messages.forEach(addChat);
    $('chatEmpty').textContent = $('chat').children.length ? '' : 'No messages yet. Say something!';
  } catch {
    $('chatEmpty').textContent = 'Could not load chat.';
  }
}

$('chatForm').addEventListener('submit', async event => {
  event.preventDefault();
  const text = $('chatText').value.trim();
  if (!text) return;
  $('chatError').textContent = '';
  try {
    addChat(await api(`/api/matches/${MATCH}/chat`, { method: 'POST', body: JSON.stringify({ text }) }));
    $('chatText').value = '';
    $('chat').scrollTop = $('chat').scrollHeight;
  } catch (error) {
    const messages = { 422: 'Message blocked: please keep it respectful.', 429: 'Slow down: 5 messages per 10 seconds.' };
    $('chatError').textContent = messages[error.status] || 'Could not send. Try again.';
  }
});

// ---------- Ask the match ----------
$('askForm').addEventListener('submit', async event => {
  event.preventDefault();
  const question = $('question').value.trim();
  if (!question) return;
  const speak = byVoice;       // jawab bol kar tabhi, jab sawal bol kar poocha
  byVoice = false;
  $('askSubmit').disabled = $('mic').disabled = true;
  $('askError').textContent = '';
  $('answer').textContent = 'Thinking…';
  try {
    const { answer } = await api(`/api/matches/${MATCH}/ask`, { method: 'POST', body: JSON.stringify({ question }) });
    $('answer').textContent = answer;
    if (speak) say(answer);
  } catch {
    $('answer').textContent = '';
    $('askError').textContent = 'Could not get an answer. Try again.';
  } finally {
    $('askSubmit').disabled = $('mic').disabled = false;
  }
});

document.querySelectorAll('.chip').forEach(chip => chip.addEventListener('click', () => {
  $('question').value = chip.textContent;
  $('askForm').requestSubmit();
}));

// ---------- Voice "Ask the match" (browser ka Web Speech API) ----------
const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
let byVoice = false;

function say(text) {
  if (!window.speechSynthesis) return;
  speechSynthesis.cancel();
  const speech = new SpeechSynthesisUtterance(text);
  speech.lang = 'en-IN';
  speechSynthesis.speak(speech);
}

if (Recognition) {                     // support na ho to button chhupa hi rahega
  const recognition = new Recognition();
  recognition.lang = 'en-IN';          // Hinglish bhi English letters me aati hai
  let listening = false;

  const setListening = on => {
    listening = on;
    $('mic').setAttribute('aria-pressed', String(on));
    $('mic').textContent = on ? '⏹ Stop listening' : '🎤 Ask by voice';
  };

  $('mic').hidden = false;
  $('mic').addEventListener('click', () => {
    if (listening) { recognition.stop(); return; }
    window.speechSynthesis?.cancel();
    $('micStatus').textContent = 'Listening… ask your question.';
    setListening(true);
    recognition.start();
  });

  recognition.onresult = event => {
    $('question').value = event.results[0][0].transcript.slice(0, 200);
    $('micStatus').textContent = '';
    byVoice = true;
    $('askForm').requestSubmit();
  };
  recognition.onerror = event => {
    const messages = {
      'not-allowed': 'Microphone permission is blocked. Allow it or type your question.',
      'no-speech': 'I did not hear anything. Try again.'
    };
    $('micStatus').textContent = messages[event.error] || 'Voice input failed. Please type your question.';
  };
  recognition.onend = () => {
    setListening(false);
    if ($('micStatus').textContent.startsWith('Listening')) $('micStatus').textContent = '';
  };
}

if (session) showMatch(); else showAuth();
