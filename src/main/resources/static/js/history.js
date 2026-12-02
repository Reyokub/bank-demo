const GET_ALL_ACC_URL = '/controller/accounts/getUserAll';
const BASE_TX = '/controller/transaction';
const PAGE_SIZE = 25;

let allAccounts = [];
let selectedAccountId = null;
let currentPage = 0;
let latestBalance = null;
let historyRequestId = 0;

document.addEventListener('DOMContentLoaded', () => {
    loadTop5();
    document.getElementById('previousPage').addEventListener('click', () => {
        if (currentPage > 0 && selectedAccountId) fetchHistory(selectedAccountId, currentPage - 1);
    });
    document.getElementById('nextPage').addEventListener('click', () => {
        if (selectedAccountId) fetchHistory(selectedAccountId, currentPage + 1);
    });
});

function accountIdOf(account) {
    return account.accountId || account.id || account.accUuid || '';
}

async function loadTop5() {
    const container = document.getElementById('top5List');
    try {
        const res = await fetch(GET_ALL_ACC_URL);
        if (!res.ok) throw new Error('ไม่สามารถดึงข้อมูลบัญชีได้');
        allAccounts = await res.json();

        const top5 = allAccounts.slice(0, 5);
        container.replaceChildren();
        if (top5.length === 0) {
            container.textContent = 'ยังไม่มีบัญชีในระบบ';
            return;
        }

        top5.forEach(account => {
            const id = accountIdOf(account);
            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'bg-white hover:bg-purple-100 text-purple-700 border border-purple-200 px-3 py-1.5 rounded-lg transition font-medium shadow-sm flex items-center gap-1.5';
            button.addEventListener('click', () => selectAndFetch(id));

            const name = document.createElement('strong');
            name.textContent = account.name || '';
            const label = document.createElement('span');
            label.append('👤 ', name);
            const shortId = document.createElement('span');
            shortId.className = 'text-slate-400 font-mono text-xs';
            shortId.textContent = `(${id.substring(0, 6)}...)`;
            button.append(label, shortId);
            container.append(button);
        });
    } catch (err) {
        container.textContent = `❌ โหลดไม่สำเร็จ: ${err.message}`;
    }
}

function selectAndFetch(id) {
    document.getElementById('searchKeyword').value = id;
    latestBalance = null;
    fetchHistory(id, 0);
}

function searchAccount() {
    const keyword = document.getElementById('searchKeyword').value.trim();
    if (!keyword) return alert('กรุณากรอกรหัส UUID หรือชื่อที่ต้องการค้นหา');

    const found = allAccounts.find(account =>
        String(account.name || '').includes(keyword) || accountIdOf(account) === keyword
    );
    const id = found ? accountIdOf(found) : keyword;
    latestBalance = null;
    fetchHistory(id, 0);
}

function setTableMessage(message, className = 'py-6 text-center text-slate-400') {
    const row = document.createElement('tr');
    const cell = document.createElement('td');
    cell.colSpan = 4;
    cell.className = className;
    cell.textContent = message;
    row.append(cell);
    document.getElementById('historyTable').replaceChildren(row);
}

function renderPageNumbers(page) {
    const container = document.getElementById('pageNumbers');
    const totalPages = Number(page.totalPages || 0);
    const activePage = Number(page.number || 0);
    container.replaceChildren();
    if (totalPages === 0) return;

    const visiblePages = new Set();
    if (totalPages <= 7) {
        for (let index = 0; index < totalPages; index++) visiblePages.add(index);
    } else {
        visiblePages.add(0);
        visiblePages.add(totalPages - 1);
        let start;
        let end;
        if (activePage <= 2) {
            start = 0;
            end = 5;
        } else if (activePage >= totalPages - 3) {
            start = totalPages - 6;
            end = totalPages - 1;
        } else {
            start = activePage - 2;
            end = activePage + 2;
        }
        for (let index = start; index <= end; index++) visiblePages.add(index);
    }

    let previousIndex = -1;
    [...visiblePages].sort((a, b) => a - b).forEach(index => {
        if (previousIndex >= 0 && index - previousIndex > 1) {
            const ellipsis = document.createElement('span');
            ellipsis.className = 'px-1 py-2 text-slate-500 select-none';
            ellipsis.textContent = '...';
            container.append(ellipsis);
        }

        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = String(index + 1);
        button.setAttribute('aria-label', `Go to page ${index + 1}`);
        if (index === activePage) button.setAttribute('aria-current', 'page');
        button.disabled = index === activePage;
        button.className = index === activePage
            ? 'min-w-9 px-3 py-2 rounded-lg bg-purple-600 text-white font-semibold text-sm cursor-default'
            : 'min-w-9 px-3 py-2 rounded-lg border border-slate-300 text-slate-700 hover:bg-purple-50 text-sm';
        button.addEventListener('click', () => {
            if (selectedAccountId && index !== currentPage) fetchHistory(selectedAccountId, index);
        });
        container.append(button);
        previousIndex = index;
    });
}

function updatePagination(page) {
    const previous = document.getElementById('previousPage');
    const next = document.getElementById('nextPage');
    previous.disabled = page.first;
    next.disabled = page.last || page.totalPages === 0;
    renderPageNumbers(page);
    document.getElementById('pageDisplay').textContent =
        `หน้า ${page.totalPages === 0 ? 0 : page.number + 1} / ${page.totalPages}`;
    document.getElementById('totalElementsDisplay').textContent =
        `ธุรกรรมทั้งหมด ${Number(page.totalElements || 0).toLocaleString('th-TH')} รายการ`;
}

async function fetchHistory(id, page = 0) {
    const requestId = ++historyRequestId;
    selectedAccountId = id;
    currentPage = page;
    document.getElementById('historyBox').classList.remove('hidden');
    document.getElementById('currentIdDisplay').textContent = id;
    document.getElementById('currentBalDisplay').textContent = latestBalance === null
        ? 'กำลังโหลด...' : `${Number(latestBalance).toLocaleString('th-TH', { minimumFractionDigits: 2 })} ฿`;
    setTableMessage('⏳ กำลังดึงประวัติธุรกรรม...');
    document.getElementById('previousPage').disabled = true;
    document.getElementById('nextPage').disabled = true;

    try {
        const url = `${BASE_TX}/${encodeURIComponent(id)}/gethistory?page=${page}&size=${PAGE_SIZE}`;
        const res = await fetch(url);
        if (requestId !== historyRequestId) return;
        if (!res.ok) throw new Error('ไม่พบประวัติ หรือไม่สามารถโหลดข้อมูลได้');

        const data = await res.json();
        if (requestId !== historyRequestId) return;
        if (!data || typeof data !== 'object' || Array.isArray(data)) {
            throw new Error('API response format mismatch: expected a Spring Page object.');
        }
        if (!Array.isArray(data.content)) {
            throw new Error('API response format mismatch: expected data.content to be an array.');
        }
        const content = data.content;
        currentPage = Number(data.number ?? page);

        if (currentPage === 0 && content.length > 0) {
            latestBalance = content[0].balanceAfter;
        }
        document.getElementById('currentBalDisplay').textContent = latestBalance === null
            ? '0.00 ฿' : `${Number(latestBalance).toLocaleString('th-TH', { minimumFractionDigits: 2 })} ฿`;

        updatePagination(data);
        if (content.length === 0) {
            setTableMessage('ไม่พบประวัติการฝาก-ถอน');
            return;
        }

        const tbody = document.getElementById('historyTable');
        tbody.replaceChildren();
        content.forEach((tx, index) => {
            const rawType = String(tx.types || '').toUpperCase();
            const isDeposit = rawType === 'DEPOSIT';
            const row = document.createElement('tr');
            row.className = 'hover:bg-slate-50';

            const numberCell = document.createElement('td');
            numberCell.className = 'py-3 px-4 font-mono text-slate-400';
            numberCell.textContent = String(currentPage * PAGE_SIZE + index + 1);
            const typeCell = document.createElement('td');
            typeCell.className = 'py-3 px-4';
            const badge = document.createElement('span');
            badge.className = `px-3 py-1 rounded-full text-xs border ${isDeposit ? 'bg-emerald-100 text-emerald-800 border-emerald-300' : 'bg-rose-100 text-rose-800 border-rose-300'}`;
            badge.textContent = isDeposit ? '🟢 ฝากเงิน' : '🔴 ถอนเงิน';
            typeCell.append(badge);
            const amountCell = document.createElement('td');
            amountCell.className = `py-3 px-4 text-right ${isDeposit ? 'text-emerald-600 font-bold' : 'text-rose-600 font-bold'}`;
            const amount = Number(tx.amount);
            amountCell.textContent = `${isDeposit ? '+' : '-'}${Number.isFinite(amount) ? amount.toLocaleString('th-TH', { minimumFractionDigits: 2 }) : '0.00'}`;
            const balanceCell = document.createElement('td');
            balanceCell.className = 'py-3 px-4 text-right font-bold text-slate-700';
            const balance = Number(tx.balanceAfter);
            balanceCell.textContent = Number.isFinite(balance) ? balance.toLocaleString('th-TH', { minimumFractionDigits: 2 }) : '0.00';
            row.append(numberCell, typeCell, amountCell, balanceCell);
            tbody.append(row);
        });
    } catch (err) {
        if (requestId !== historyRequestId) return;
        document.getElementById('currentBalDisplay').textContent = 'ไม่พบประวัติ หรือโหลดข้อมูลไม่สำเร็จ';
        setTableMessage(`❌ ${err.message}`, 'py-6 text-center text-rose-500');
    }
}
