const byId = id => document.getElementById(id);
const month = byId('month'), entry = byId('entry'), budget = byId('budget');
const today = new Date().toLocaleDateString('sv-SE');
const money = value => value.toLocaleString('en-IN', {style:'currency', currency:'INR'});
let expenses = [], editing = null, requestId = 0, budgetMonth = '', capValue = null;
month.value = today.slice(0,7);
const paths = {
    wallet:'M20 7H5a2 2 0 0 1 0-4h13v4 M3 5v14q0 2 2 2h15V7 M21 11h-5a2 2 0 0 0 0 4h5z',
    back:'M14 6l-6 6 6 6', next:'M10 6l6 6-6 6',
    calendar:'M4 5h16v16H4zM8 3v4m8-4v4M4 10h16',
    arrow:'M5 5l14 14M7 19h12V7',
    target:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0M12 12h.1',
    moon:'M21 14A10 10 0 0 1 10 3a9.5 9.5 0 1 0 11 11Z',
    sun:'M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1',
    edit:'M4 16L17 3l4 4L8 20l-5 1zM14 6l4 4',
    delete:'M3 6h18M9 6V3h6v3M6 6l1 15h10l1-15M10 10v7m4-7v7',
    search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0M15 15l6 6',
    plus:'M5 12h14M12 5v14', check:'M4 12l5 5L20 6',
    Food:'M4 3v5q0 4 3 4t3-4V3M7 3v18M19 21V3q-5 3-5 11h5',
    Travel:'M2 12l8-3 4-6 3-1-1 7 6 2v2l-6 2 1 7-3-1-4-6-8-3',
    Shopping:'M4 8h16l1 13H3zM8 10V6a4 4 0 0 1 8 0v4',
    Bills:'M5 3h14v18l-4-2-3 2-3-2-4 2zM9 8h6m-6 5h5',
    Health:'M9 3h6v6h6v6h-6v6H9v-6H3V9h6z', Other:'M3 4h18v16H3zM3 10h18'
};
function icon(name) {
    return '<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+(paths[name] || paths.Other)+'"/></svg>';
}
document.querySelectorAll('[data-icon]').forEach(el => el.innerHTML = icon(el.dataset.icon));
for(let i=0;i<32;i++) {
    byId('waves').innerHTML += '<path d="M80 '+(225+i*2)+' C260 '+(75+i*8)+' 290 '+(290-i*9)+' 470 '+(-30+i*5)+'"/>';
}
function theme(dark) {
    document.body.classList.toggle('dark',dark);
    byId('theme').innerHTML = icon(dark ? 'sun' : 'moon');
    byId('theme').setAttribute('aria-pressed',dark);
}
theme(localStorage.getItem('pocket-theme')==='dark');
byId('theme').onclick = () => {
    theme(!document.body.classList.contains('dark'));
    localStorage.setItem('pocket-theme', document.body.classList.contains('dark')?'dark':'light');
};
const filter = byId('filter'), dialog = document.querySelector('dialog');
for(const option of entry.elements.category.options) filter.add(option.cloneNode(true));
filter.onchange = render;
function focusForm() {
    byId('editor').scrollIntoView({block:'nearest'});
    entry.elements.title.focus({preventScroll:true});
}
byId('jump').onclick = focusForm;
byId('adjust').onclick = () => { budgetMonth = month.value; budget.elements[0].value = capValue || ''; dialog.showModal(); };
byId('close').onclick = () => dialog.close();
month.onclick = () => {
    try { month.showPicker?.(); } catch { /* Use native controls. */ }
};
function shiftMonth(delta) {
    const date = new Date(month.value+'-01T12:00:00');
    date.setMonth(date.getMonth()+delta);
    if (date.getFullYear() < 1000 || date.getFullYear() > 9999) return;
    month.value = date.toLocaleDateString('sv-SE').slice(0,7);
    month.onchange();
}
byId('prev').onclick = () => shiftMonth(-1);
byId('next').onclick = () => shiftMonth(1);

async function api(path, method='GET', body) {
    const headers = {'Content-Type':'application/json'};
    if (document.body.dataset.hosted && method !== 'GET') {
        const session = await fetch('/session-token');
        if (session.redirected || !session.ok) {
            window.location.assign('/login');
            throw Error('Please sign in again.');
        }
        const token = await session.json();
        headers[token.header] = token.value;
    }
    const response = await fetch('/api/' + path, {
        method, headers, body:JSON.stringify(body)
    });
    if (response.redirected) {
        window.location.assign('/login');
        throw Error('Please sign in again.');
    }
    if (!response.ok) throw Error(response.status === 400 ?
        'Check your date, name and amount.' : 'Request failed. Refresh and check the server.');
    if (method === 'GET') return response.json();
}

let timer;
function notify(message, success = true) {
    clearTimeout(timer);
    const status = byId('status');
    (dialog.open ? dialog : document.body).append(status);
    status.classList.toggle('success', success);
    status.textContent = message;
    timer = setTimeout(() => status.textContent = '', 3500);
}

async function run(action) {
    byId('status').textContent = '';
    try { await action(); }
    catch (error) { notify(error.message, false); }
}

async function loadMonth() {
    const selected = month.value;
    const id = ++requestId;
    byId('adjust').disabled = true;
    byId('period').textContent = new Date(selected+'-01T12:00:00').toLocaleDateString('en-IN',{month:'long',year:'numeric'});
    let report;
    try {
        report = await api('months/' + selected);
    } catch (error) {
        if (id !== requestId) return;
        byId('note').textContent = 'Unable to load dashboard';
        byId('rows').textContent = 'Unable to load expenses.';
        throw error;
    }
    if (id !== requestId || selected !== month.value) return;
    byId('adjust').disabled = false;
    expenses = report.expenses;
    for (const e of expenses) {
        if (![...filter.options].some(o => o.value === e.category)) filter.add(new Option(e.category, e.category));
    }
    const {total, budget:cap} = report;
    const balance = Math.round(cap*100) - Math.round(total*100);
    byId('spent').textContent = money(total);
    byId('limit').textContent = cap ? money(cap) : 'Unset';
    byId('left').textContent = cap ? money(balance/100) : '—';
    byId('note').textContent = !cap ? 'Set a budget for this month' :
        balance < 0 ? 'Over budget by ' + money(-balance/100) : balance === 0 ? 'Budget fully used' : Math.round(balance / cap) + '% of budget left';
    capValue = cap;
    byId('adjust').querySelector('span').textContent = cap ? 'Edit budget' : 'Set budget';
    byId('percent').textContent = cap ? Math.round(total/cap*100)+'% used' : 'No budget set';
    byId('meter').hidden = !cap;
    byId('meter').value = cap ? total/cap : 0;
    render();
}

function resetForm() {
    editing = null;
    entry.querySelector('.primary').innerHTML = icon('check') + ' Save expense';
    entry.reset();
    entry.elements.date.value = today.startsWith(month.value) ? today : month.value + '-01';
    byId('heading').textContent = 'Add expense';
    byId('cancel').hidden = true;
}

function render() {
    const rows = byId('rows');
    rows.replaceChildren();
    const query = byId('search').value.trim().toLowerCase();
    for (const e of expenses) {
        if (filter.value && e.category !== filter.value) continue;
        if (!(e.title+' '+e.category).toLowerCase().includes(query)) continue;
        const row = document.createElement('div');
        row.className = 'row';
        row.innerHTML = '<div><strong></strong><small></small></div><strong></strong><button>Edit</button><button>Delete</button>';
        row.children[2].innerHTML = icon('edit');
        row.children[3].innerHTML = icon('delete');
        ['Edit','Delete'].forEach((action,i) => {
            const btn = row.children[i+2];
            btn.title = action + ' ' + e.title;
            btn.setAttribute('aria-label',btn.title);
        });
        row.querySelector('strong').textContent = e.title;
        row.querySelector('small').textContent = e.category + ' · ' + new Date(e.date+'T12:00:00').toLocaleDateString('en-IN',{day:'numeric',month:'short',year:'numeric'});
        row.children[1].textContent = money(e.amount);
        row.children[2].onclick = () => {
            editing = e.id;
            if (![...entry.elements.category.options].some(o => o.value === e.category)) entry.elements.category.add(new Option(e.category, e.category));
            for (const field of ['title','amount','category','date']) entry.elements[field].value = e[field];
            byId('heading').textContent = 'Edit expense';
            entry.querySelector('.primary').innerHTML = icon('check') + ' Update expense';
            byId('cancel').hidden = false;
            focusForm();
        };
        row.children[3].onclick = () => run(async () => {
            if (!confirm('Delete ' + e.title + '?')) return;
            await api('expenses/' + e.id, 'DELETE');
            notify('Expense deleted successfully!');
            if (editing === e.id) resetForm();
            await loadMonth();
        });
        const badge = document.createElement('i');
        const category = ['Food','Travel','Shopping','Bills','Health'].includes(e.category) ? e.category : 'Other';
        badge.className = 'badge ' + category;
        badge.innerHTML = icon(category);
        row.prepend(badge);
        rows.append(row);
    }
    byId('count').textContent = rows.children.length;
    if (!rows.children.length) rows.textContent = query || filter.value ? 'No matching expenses.' : 'No expenses this month.';
}

entry.onsubmit = event => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(entry));
    const save = entry.querySelector('button');
    save.disabled = true;
    run(async () => {
        await api(editing ? 'expenses/'+editing : 'expenses', editing ? 'PUT' : 'POST', data);
        notify(editing ? 'Expense updated successfully!' : 'Expense added successfully!');
        month.value = data.date.slice(0,7);
        filter.value = byId('search').value = '';
        resetForm();
        await loadMonth();
    }).finally(() => save.disabled = false);
};

budget.onsubmit = event => {
    event.preventDefault();
    const save = budget.querySelector('button');
    save.disabled = true;
    run(async () => {
        await api('months/'+budgetMonth+'/budget','PUT',{amount:budget.elements[0].value});
        dialog.close();
        notify('Monthly budget saved successfully!');
        await loadMonth();
    }).finally(() => save.disabled = false);
};
month.onchange = () => {
    if (!/^[1-9]\d{3}-(0[1-9]|1[0-2])$/.test(month.value)) month.value = today.slice(0,7);
    filter.value = byId('search').value = '';
    resetForm();
    expenses = [];
    render();
    for (const key of ['left','spent','limit']) byId(key).textContent = '—';
    byId('note').textContent = 'Loading month…';
    byId('percent').textContent = '';
    byId('meter').hidden = true;
    run(loadMonth);
};
byId('cancel').onclick = resetForm;
byId('search').oninput = render;
month.onchange();

if (document.body.dataset.hosted) {
    const subtitle = document.querySelector('.subtitle');
    subtitle.textContent = 'Checking storage…';
    fetch('/storage')
        .then(response => response.json())
        .then(storage => {
            subtitle.textContent = storage.mysql
                ? 'Your monthly spending and budget at a glance.'
                : 'Demo · Your data resets on server restart. Use sample entries only.';
        })
        .catch(() => subtitle.textContent = 'Storage unavailable. Check before adding expenses.');
    const signOut = document.createElement('a');
    signOut.href = '/logout';
    signOut.textContent = 'Sign out';
    signOut.style.color = 'var(--accent)';
    document.querySelector('.intro > div').append(signOut);
}
