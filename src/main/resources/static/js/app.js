(() => {
    'use strict';

    // Giriş yoxdursa login səhifəsinə
    if (!Auth.access && !Auth.refresh) {
        location.replace('login.html');
        return;
    }

    /* ===== Sabitlər ===== */
    const CATEGORIES = {
        EXPENSE: ['FOOD', 'TRANSPORT', 'RENT', 'UTILITIES', 'HEALTH',
            'EDUCATION', 'ENTERTAINMENT', 'SHOPPING', 'OTHER_EXPENSE'],
        INCOME: ['SALARY', 'FREELANCE', 'GIFT', 'OTHER_INCOME']
    };
    const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    const PALETTE = ['#6366f1', '#f43f5e', '#10b981', '#f59e0b', '#3b82f6',
        '#8b5cf6', '#ec4899', '#14b8a6', '#84cc16', '#f97316'];

    const $ = id => document.getElementById(id);
    const label = c => c.split('_').map(w => w[0] + w.slice(1).toLowerCase()).join(' ');

    /* ===== Vəziyyət ===== */
    const charts = {};
    const txMap = new Map();      // id -> transaction (edit üçün)
    let editingId = null;
    let deletingId = null;
    let activeTab = 'dashboard';

    /* ===== Toast və xəta ===== */
    function toast(message, type = 'success') {
        const el = document.createElement('div');
        el.className = `toast align-items-center text-bg-${type} border-0`;
        el.setAttribute('role', 'alert');
        el.innerHTML = `<div class="d-flex">
            <div class="toast-body"></div>
            <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
        </div>`;
        el.querySelector('.toast-body').textContent = message;
        $('toastArea').appendChild(el);
        el.addEventListener('hidden.bs.toast', () => el.remove());
        new bootstrap.Toast(el, { delay: 3000 }).show();
    }

    function handleError(err) {
        if (err.status === 401) return; // login-ə yönləndirmə artıq gedir
        toast(err.message || 'Something went wrong', 'danger');
    }

    /* ===== Kartlar ===== */
    function setCards(prefix, income, expense, balance) {
        $(`${prefix}Income`).textContent = Fmt.money(income);
        $(`${prefix}Expense`).textContent = Fmt.money(expense);
        $(`${prefix}Balance`).textContent = Fmt.money(balance);
        $(`${prefix}BalanceCard`).classList.toggle('negative', Number(balance) < 0);
    }

    /* ===== Qrafiklər ===== */
    function destroyChart(id) {
        if (charts[id]) {
            charts[id].destroy();
            delete charts[id];
        }
    }

    function renderDoughnut(canvasId, items) {
        const canvas = $(canvasId);
        const empty = $(`${canvasId}Empty`);
        destroyChart(canvasId);

        if (!items.length) {
            canvas.classList.add('d-none');
            empty.classList.remove('d-none');
            return;
        }
        canvas.classList.remove('d-none');
        empty.classList.add('d-none');

        charts[canvasId] = new Chart(canvas, {
            type: 'doughnut',
            data: {
                labels: items.map(i => label(i.category)),
                datasets: [{
                    data: items.map(i => Number(i.total)),
                    backgroundColor: PALETTE,
                    borderWidth: 2
                }]
            },
            options: {
                maintainAspectRatio: false,
                cutout: '62%',
                plugins: {
                    legend: { position: 'right' },
                    tooltip: { callbacks: { label: ctx => ` ${ctx.label}: ${Fmt.money(ctx.parsed)}` } }
                }
            }
        });
    }

    function renderYearChart(months) {
        destroyChart('yearChart');
        charts.yearChart = new Chart($('yearChart'), {
            type: 'bar',
            data: {
                labels: MONTHS,
                datasets: [
                    { label: 'Income', data: months.map(m => Number(m.totalIncome)),
                        backgroundColor: '#10b981', borderRadius: 6 },
                    { label: 'Expenses', data: months.map(m => Number(m.totalExpense)),
                        backgroundColor: '#f43f5e', borderRadius: 6 }
                ]
            },
            options: {
                maintainAspectRatio: false,
                scales: { y: { beginAtZero: true } },
                plugins: {
                    tooltip: { callbacks: { label: ctx => ` ${ctx.dataset.label}: ${Fmt.money(ctx.parsed.y)}` } }
                }
            }
        });
    }

    /* ===== Dashboard ===== */
    function renderRecent(list) {
        const box = $('recentList');
        if (!list.length) {
            box.innerHTML = `<div class="empty-state"><i class="bi bi-inbox fs-1"></i>
                <div>No transactions yet. Add your first one!</div></div>`;
            return;
        }
        box.innerHTML = `<ul class="list-group list-group-flush">${list.map(t => {
            const income = t.type === 'INCOME';
            return `<li class="list-group-item d-flex justify-content-between align-items-center px-0">
                <div>
                    <div class="fw-semibold">${Fmt.esc(label(t.category))}</div>
                    <div class="text-muted small">${Fmt.esc(t.date)}${t.description ? ' · ' + Fmt.esc(t.description) : ''}</div>
                </div>
                <div class="fw-bold ${income ? 'text-success' : 'text-danger'}">
                    ${income ? '+' : '−'}${Fmt.money(t.amount)}
                </div>
            </li>`;
        }).join('')}</ul>`;
    }

    async function loadDashboard() {
        const now = new Date();
        const year = Number($('yearSelect').value);
        const [dash, month, yearly] = await Promise.all([
            request('/api/summary/dashboard'),
            request(`/api/summary/monthly?year=${now.getFullYear()}&month=${now.getMonth() + 1}`),
            request(`/api/summary/yearly?year=${year}`)
        ]);
        setCards('dash', dash.totalIncome, dash.totalExpense, dash.balance);
        renderRecent(dash.recentTransactions);
        renderDoughnut('dashPie', month.expensesByCategory);
        renderYearChart(yearly);
    }

    /* ===== Əməliyyatlar siyahısı ===== */
    function txRow(t) {
        const income = t.type === 'INCOME';
        return `<tr>
            <td class="text-nowrap">${Fmt.esc(t.date)}</td>
            <td><span class="badge rounded-pill ${income ? 'text-bg-success' : 'text-bg-danger'}">
                ${Fmt.esc(label(t.category))}</span></td>
            <td>${t.description ? Fmt.esc(t.description) : '<span class="text-muted">—</span>'}</td>
            <td class="text-end fw-semibold text-nowrap ${income ? 'text-success' : 'text-danger'}">
                ${income ? '+' : '−'}${Fmt.money(t.amount)}</td>
            <td class="text-end text-nowrap">
                <button class="btn btn-sm btn-outline-primary" data-action="edit" data-id="${t.id}" title="Edit">
                    <i class="bi bi-pencil"></i></button>
                <button class="btn btn-sm btn-outline-danger" data-action="delete" data-id="${t.id}" title="Delete">
                    <i class="bi bi-trash"></i></button>
            </td>
        </tr>`;
    }

    async function loadTransactions() {
        const params = new URLSearchParams();
        if ($('fType').value) params.set('type', $('fType').value);
        if ($('fCategory').value) params.set('category', $('fCategory').value);
        if ($('fFrom').value) params.set('from', $('fFrom').value);
        if ($('fTo').value) params.set('to', $('fTo').value);

        const list = await request(`/api/transactions${params.size ? '?' + params : ''}`);

        txMap.clear();
        list.forEach(t => txMap.set(t.id, t));

        $('txBody').innerHTML = list.length
            ? list.map(txRow).join('')
            : `<tr><td colspan="5"><div class="empty-state"><i class="bi bi-inbox fs-1"></i>
                <div>No transactions found</div></div></td></tr>`;
    }

    /* ===== Aylıq xülasə ===== */
    async function loadMonthly() {
        const [year, month] = $('monthPicker').value.split('-').map(Number);
        const data = await request(`/api/summary/monthly?year=${year}&month=${month}`);

        setCards('mon', data.totalIncome, data.totalExpense, data.balance);
        renderDoughnut('monPie', data.expensesByCategory);

        const total = Number(data.totalExpense);
        $('monTable').innerHTML = data.expensesByCategory.length
            ? `<table class="table mb-0"><thead class="table-light"><tr>
                    <th>Category</th><th class="text-end">Amount</th><th style="width:40%">Share</th>
               </tr></thead><tbody>${data.expensesByCategory.map(c => {
                const pct = total > 0 ? (Number(c.total) / total) * 100 : 0;
                return `<tr>
                        <td>${Fmt.esc(label(c.category))}</td>
                        <td class="text-end fw-semibold">${Fmt.money(c.total)}</td>
                        <td><div class="d-flex align-items-center gap-2">
                            <div class="progress flex-grow-1" style="height:8px">
                                <div class="progress-bar bg-danger" style="width:${pct.toFixed(1)}%"></div>
                            </div>
                            <span class="small text-muted">${pct.toFixed(1)}%</span>
                        </div></td>
                    </tr>`;
            }).join('')}</tbody></table>`
            : `<div class="empty-state"><i class="bi bi-inbox fs-1"></i><div>No expenses in this month</div></div>`;
    }

    /* ===== Aktiv tab-ı yenilə ===== */
    const loaders = {
        dashboard: loadDashboard,
        transactions: loadTransactions,
        monthly: loadMonthly
    };

    async function refreshActive() {
        try {
            await loaders[activeTab]();
        } catch (err) {
            handleError(err);
        }
    }

    document.querySelectorAll('[data-bs-toggle="pill"]').forEach(btn =>
        btn.addEventListener('shown.bs.tab', e => {
            activeTab = e.target.id.replace('tab-', '');
            refreshActive();   // gizli tab-da qrafik ölçüsüz qalmasın deyə görünəndə yüklənir
        }));

    /* ===== Add / Edit forması ===== */
    const txModal = new bootstrap.Modal($('txModal'));
    const deleteModal = new bootstrap.Modal($('deleteModal'));

    function fillCategorySelect(select, type, selected) {
        select.innerHTML = CATEGORIES[type]
            .map(c => `<option value="${c}">${label(c)}</option>`).join('');
        if (selected) select.value = selected;
    }

    function currentType() {
        return document.querySelector('input[name="txType"]:checked').value;
    }

    document.querySelectorAll('input[name="txType"]').forEach(r =>
        r.addEventListener('change', () => fillCategorySelect($('txCategory'), currentType())));

    function showFormError(err) {
        const box = $('txError');
        box.textContent = '';
        const title = document.createElement('div');
        title.textContent = err.message || 'Something went wrong';
        box.appendChild(title);
        if (err.details && typeof err.details === 'object') {
            const ul = document.createElement('ul');
            ul.className = 'mb-0 mt-1';
            Object.values(err.details).forEach(m => {
                const li = document.createElement('li');
                li.textContent = m;
                ul.appendChild(li);
            });
            box.appendChild(ul);
        }
        box.classList.remove('d-none');
    }

    function openCreate() {
        editingId = null;
        $('txModalTitle').textContent = 'Add transaction';
        $('txForm').reset();
        $('typeExpense').checked = true;
        fillCategorySelect($('txCategory'), 'EXPENSE');
        $('txDate').max = Fmt.today();
        $('txDate').value = Fmt.today();
        $('txError').classList.add('d-none');
        txModal.show();
    }

    function openEdit(id) {
        const t = txMap.get(id);
        if (!t) return;
        editingId = id;
        $('txModalTitle').textContent = 'Edit transaction';
        document.querySelector(`input[name="txType"][value="${t.type}"]`).checked = true;
        fillCategorySelect($('txCategory'), t.type, t.category);
        $('txAmount').value = t.amount;
        $('txDate').max = Fmt.today();
        $('txDate').value = t.date;
        $('txDescription').value = t.description || '';
        $('txError').classList.add('d-none');
        txModal.show();
    }

    $('addBtn').addEventListener('click', openCreate);

    $('txForm').addEventListener('submit', async e => {
        e.preventDefault();
        const payload = {
            type: currentType(),
            category: $('txCategory').value,
            amount: $('txAmount').value === '' ? null : Number($('txAmount').value),
            description: $('txDescription').value.trim() || null,
            date: $('txDate').value || null
        };

        const btn = $('txSubmit');
        btn.disabled = true;
        $('txError').classList.add('d-none');
        try {
            if (editingId === null) {
                await request('/api/transactions', { method: 'POST', body: payload });
                toast('Transaction added');
            } else {
                await request(`/api/transactions/${editingId}`, { method: 'PUT', body: payload });
                toast('Transaction updated');
            }
            txModal.hide();
            await refreshActive();
        } catch (err) {
            if (err.status === 401) return;
            showFormError(err);
        } finally {
            btn.disabled = false;
        }
    });

    /* ===== Edit / Delete düymələri (event delegation) ===== */
    $('txBody').addEventListener('click', e => {
        const btn = e.target.closest('button[data-action]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        if (btn.dataset.action === 'edit') {
            openEdit(id);
        } else {
            deletingId = id;
            deleteModal.show();
        }
    });

    $('confirmDelete').addEventListener('click', async () => {
        if (deletingId === null) return;
        try {
            await request(`/api/transactions/${deletingId}`, { method: 'DELETE' });
            toast('Transaction deleted');
            deleteModal.hide();
            await refreshActive();
        } catch (err) {
            handleError(err);
        } finally {
            deletingId = null;
        }
    });

    /* ===== Filtrlər ===== */
    $('fCategory').innerHTML = '<option value="">All</option>' +
        `<optgroup label="Expense">${CATEGORIES.EXPENSE.map(c => `<option value="${c}">${label(c)}</option>`).join('')}</optgroup>` +
        `<optgroup label="Income">${CATEGORIES.INCOME.map(c => `<option value="${c}">${label(c)}</option>`).join('')}</optgroup>`;

    $('fApply').addEventListener('click', refreshActive);
    $('fReset').addEventListener('click', () => {
        ['fType', 'fCategory', 'fFrom', 'fTo'].forEach(id => { $(id).value = ''; });
        refreshActive();
    });

    /* ===== İl və ay seçiciləri ===== */
    const thisYear = new Date().getFullYear();
    $('yearSelect').innerHTML = Array.from({ length: 5 }, (_, i) => thisYear - i)
        .map(y => `<option value="${y}">${y}</option>`).join('');
    $('yearSelect').addEventListener('change', refreshActive);

    $('monthPicker').value = Fmt.today().slice(0, 7);
    $('monthPicker').addEventListener('change', () => {
        if ($('monthPicker').value) refreshActive();
    });

    /* ===== Çıxış ===== */
    $('logoutBtn').addEventListener('click', async () => {
        try {
            await request('/api/auth/logout', {
                method: 'POST', body: { refreshToken: Auth.refresh }, auth: false
            });
        } catch { /* çıxış istənilən halda davam edir */ }
        redirectToLogin();
    });

    /* ===== Başlanğıc ===== */
    const user = Auth.user;
    if (user) $('userName').textContent = user.fullName;
    refreshActive();
})();