const GET_ALL_ACC_URL = '/controller/accounts/getUserAll';
const RECENT_TX_ACCOUNTS_URL = '/controller/accounts/getRecentTransactionAccounts';
const TRANSACTION_BY_ID_URL = '/api/transactions';
const BASE_TX = '/controller/transaction';
const PAGE_SIZE = 25;

let allAccounts = [];
let selectedAccountId = null;
let currentPage = 0;
let latestBalance = null;
let historyRequestId = 0;
let activeMonth = null;
let activeYear = null;
let totalPages = 0;
let inFlightRequestKey = null;
let loadedRequestKey = null;
let transactionSearchMode = false;

const MONTH_NAMES = [
    'มกราคม', 'กุมภาพันธ์', 'มีนาคม', 'เมษายน', 'พฤษภาคม', 'มิถุนายน',
    'กรกฎาคม', 'สิงหาคม', 'กันยายน', 'ตุลาคม', 'พฤศจิกายน', 'ธันวาคม'
];

document.addEventListener('DOMContentLoaded', () => {
    loadTop5();
    populateYearFilter();
    updateBalanceDescription();
    document.getElementById('applyMonthFilter').addEventListener('click', applyMonthFilter);
    document.getElementById('clearMonthFilter').addEventListener('click', clearMonthFilter);
    document.getElementById('transactionSearchForm').addEventListener('submit', searchTransaction);
    document.getElementById('clearTransactionSearch').addEventListener('click', clearTransactionSearch);
    document.getElementById('firstPage').addEventListener('click', () => {
        if (selectedAccountId) fetchHistory(selectedAccountId, 0);
    });
    document.getElementById('previousPage').addEventListener('click', () => {
        if (currentPage > 0 && selectedAccountId) fetchHistory(selectedAccountId, currentPage - 1);
    });
    document.getElementById('nextPage').addEventListener('click', () => {
        if (selectedAccountId && currentPage + 1 < totalPages) fetchHistory(selectedAccountId, currentPage + 1);
    });
    document.getElementById('lastPage').addEventListener('click', () => {
        if (selectedAccountId && totalPages > 0) fetchHistory(selectedAccountId, totalPages - 1);
    });
    document.getElementById('goToPageForm').addEventListener('submit', event => {
        event.preventDefault();
        const requestedPage = Number(document.getElementById('goToPage').value);
        if (selectedAccountId && Number.isInteger(requestedPage) && requestedPage >= 1 && requestedPage <= totalPages) {
            fetchHistory(selectedAccountId, requestedPage - 1);
        }
    });
});

const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

async function searchTransaction(event) {
    event.preventDefault();
    const input = document.getElementById('transactionUuid');
    const transactionId = input.value.trim();
    const status = document.getElementById('transactionSearchStatus');
    if (!UUID_PATTERN.test(transactionId)) {
        ++historyRequestId;
        transactionSearchMode = true;
        inFlightRequestKey = null;
        loadedRequestKey = null;
        document.getElementById('historyBox').classList.remove('hidden');
        document.getElementById('currentIdDisplay').textContent = 'Transaction search';
        document.getElementById('currentBalDisplay').textContent = '—';
        setTableMessage('Invalid transaction UUID', 'py-6 text-center text-rose-500');
        document.getElementById('transactionSearchButton').disabled = false;
        disableHistoryPagination();
        status.textContent = 'Invalid transaction UUID';
        status.className = 'text-sm text-rose-600';
        return;
    }

    const requestId = ++historyRequestId;
    transactionSearchMode = true;
    loadedRequestKey = null;
    inFlightRequestKey = null;
    const searchButton = document.getElementById('transactionSearchButton');
    searchButton.disabled = true;
    status.textContent = 'Loading transaction...';
    status.className = 'text-sm text-slate-500';
    document.getElementById('historyBox').classList.remove('hidden');
    document.getElementById('currentIdDisplay').textContent = `Transaction: ${transactionId}`;
    document.getElementById('currentBalDisplay').textContent = 'Loading...';
    setTableMessage('Loading transaction...');
    disableHistoryPagination();

    try {
        const response = await fetch(`${TRANSACTION_BY_ID_URL}/${encodeURIComponent(transactionId)}`);
        if (requestId !== historyRequestId) return;
        if (response.status === 404) throw new Error('Transaction not found');
        if (!response.ok) {
            const message = await response.text();
            throw new Error(message || 'Could not search transaction');
        }
        const transaction = await response.json();
        if (requestId !== historyRequestId) return;
        if (!transaction || typeof transaction !== 'object' || Array.isArray(transaction)) {
            throw new Error('API response format mismatch: expected a transaction object.');
        }
        renderTransactions([transaction]);
        document.getElementById('currentIdDisplay').textContent = transaction.accountId || `Transaction: ${transactionId}`;
        document.getElementById('balanceDescription').textContent = 'Balance after transaction';
        document.getElementById('currentBalDisplay').textContent = transaction.balanceAfter == null
            ? '—' : `${Number(transaction.balanceAfter).toLocaleString('th-TH', { minimumFractionDigits: 2 })} ฿`;
        document.getElementById('pageDisplay').textContent = '1 / 1';
        document.getElementById('totalElementsDisplay').textContent = '1 transaction';
        status.textContent = '';
        status.className = 'hidden text-sm';
    } catch (error) {
        if (requestId !== historyRequestId) return;
        status.textContent = error.message;
        status.className = 'text-sm text-rose-600';
        document.getElementById('currentBalDisplay').textContent = '—';
        setTableMessage(error.message, 'py-6 text-center text-rose-500');
        document.getElementById('pageDisplay').textContent = '0 / 0';
        document.getElementById('totalElementsDisplay').textContent = '0 transactions';
    } finally {
        if (requestId === historyRequestId) searchButton.disabled = false;
    }
}

function clearTransactionSearch() {
    document.getElementById('transactionUuid').value = '';
    document.getElementById('transactionSearchButton').disabled = false;
    const status = document.getElementById('transactionSearchStatus');
    status.textContent = '';
    status.className = 'hidden text-sm';
    if (!transactionSearchMode) return;

    transactionSearchMode = false;
    if (selectedAccountId) {
        loadedRequestKey = null;
        latestBalance = null;
        updateBalanceDescription();
        fetchHistory(selectedAccountId, currentPage);
    } else {
        ++historyRequestId;
        document.getElementById('historyBox').classList.add('hidden');
        document.getElementById('historyTable').replaceChildren();
    }
}

function disableHistoryPagination() {
    ['firstPage', 'previousPage', 'nextPage', 'lastPage', 'goToPageButton'].forEach(id => {
        document.getElementById(id).disabled = true;
    });
    document.getElementById('pageNumbers').replaceChildren();
}

function accountIdOf(account) {
    return account.accountId || account.id || account.accUuid || '';
}

function populateYearFilter() {
    const yearFilter = document.getElementById('yearFilter');
    const currentYear = new Date().getFullYear();
    for (let year = currentYear; year >= 1900; year--) {
        const option = document.createElement('option');
        option.value = String(year);
        option.textContent = String(year);
        yearFilter.append(option);
    }
}

function updateBalanceDescription() {
    const description = document.getElementById('balanceDescription');
    description.textContent = activeMonth === null
        ? 'ยอดคงเหลือหลังธุรกรรมล่าสุดทั้งหมด'
        : `ยอดคงเหลือหลังธุรกรรมล่าสุดในเดือน ${MONTH_NAMES[activeMonth - 1]} ${activeYear}`;
}

function applyMonthFilter() {
    const monthValue = document.getElementById('monthFilter').value;
    const yearValue = document.getElementById('yearFilter').value;
    if (!monthValue || !yearValue) {
        alert('กรุณาเลือกทั้งเดือนและปี ค.ศ.');
        return;
    }

    activeMonth = Number(monthValue);
    activeYear = Number(yearValue);
    latestBalance = null;
    updateBalanceDescription();
    if (selectedAccountId) fetchHistory(selectedAccountId, 0);
}

function clearMonthFilter() {
    document.getElementById('monthFilter').value = '';
    document.getElementById('yearFilter').value = '';
    activeMonth = null;
    activeYear = null;
    latestBalance = null;
    updateBalanceDescription();
    if (selectedAccountId) fetchHistory(selectedAccountId, 0);
}

async function loadTop5() {
    const container = document.getElementById('top5List');
    try {
        const [accountsRes, recentAccountsRes] = await Promise.all([
            fetch(GET_ALL_ACC_URL),
            fetch(RECENT_TX_ACCOUNTS_URL)
        ]);
        if (!accountsRes.ok || !recentAccountsRes.ok) throw new Error('ไม่สามารถดึงข้อมูลบัญชีได้');
        allAccounts = await accountsRes.json();
        const top5 = await recentAccountsRes.json();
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
    const first = document.getElementById('firstPage');
    const last = document.getElementById('lastPage');
    const goButton = document.getElementById('goToPageButton');
    totalPages = Number(page.totalPages || 0);
    previous.disabled = page.first || totalPages === 0;
    first.disabled = page.first || totalPages === 0;
    next.disabled = page.last || totalPages === 0;
    last.disabled = page.last || totalPages === 0;
    goButton.disabled = totalPages === 0;
    document.getElementById('goToPage').max = String(totalPages);
    renderPageNumbers(page);
    document.getElementById('pageDisplay').textContent =
        `หน้า ${page.totalPages === 0 ? 0 : page.number + 1} / ${page.totalPages}`;
    document.getElementById('totalElementsDisplay').textContent =
        `ธุรกรรมทั้งหมด ${Number(page.totalElements || 0).toLocaleString('th-TH')} รายการ`;
}

async function fetchHistory(id, page = 0) {
    const requestKey = JSON.stringify([id, page, activeMonth, activeYear]);
    if (requestKey === inFlightRequestKey || requestKey === loadedRequestKey) return;
    const requestId = ++historyRequestId;
    document.getElementById('transactionSearchButton').disabled = false;
    transactionSearchMode = false;
    document.getElementById('transactionSearchStatus').className = 'hidden text-sm';
    document.getElementById('transactionUuid').value = '';
    inFlightRequestKey = requestKey;
    selectedAccountId = id;
    document.getElementById('historyBox').classList.remove('hidden');
    document.getElementById('currentIdDisplay').textContent = id;
    document.getElementById('currentBalDisplay').textContent = latestBalance === null
        ? 'กำลังโหลด...' : `${Number(latestBalance).toLocaleString('th-TH', { minimumFractionDigits: 2 })} ฿`;
    setTableMessage('⏳ กำลังดึงประวัติธุรกรรม...');
    document.getElementById('previousPage').disabled = true;
    document.getElementById('firstPage').disabled = true;
    document.getElementById('nextPage').disabled = true;
    document.getElementById('lastPage').disabled = true;
    document.getElementById('goToPageButton').disabled = true;

    try {
        const query = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) });
        if (activeMonth !== null && activeYear !== null) {
            query.set('month', String(activeMonth));
            query.set('year', String(activeYear));
        }
        const url = `${BASE_TX}/${encodeURIComponent(id)}/gethistory?${query.toString()}`;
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
        loadedRequestKey = requestKey;

        if (currentPage === 0) {
            latestBalance = content.length > 0 ? content[0].balanceAfter : null;
        }
        document.getElementById('currentBalDisplay').textContent = latestBalance === null
            ? '0.00 ฿' : `${Number(latestBalance).toLocaleString('th-TH', { minimumFractionDigits: 2 })} ฿`;

        document.getElementById('currentBalDisplay').textContent = latestBalance === null
            ? (activeMonth === null ? 'No transaction history' : 'No transactions in selected month')
            : `${Number(latestBalance).toLocaleString('th-TH', { minimumFractionDigits: 2 })} ฿`;
        updatePagination(data);
        if (content.length === 0) {
            setTableMessage('ไม่พบประวัติการฝาก-ถอน');
            return;
        }

        renderTransactions(content);
    } catch (err) {
        if (requestId !== historyRequestId) return;
        document.getElementById('currentBalDisplay').textContent = 'ไม่พบประวัติ หรือโหลดข้อมูลไม่สำเร็จ';
        setTableMessage(`❌ ${err.message}`, 'py-6 text-center text-rose-500');
    } finally {
        if (requestId === historyRequestId) inFlightRequestKey = null;
    }
}

function renderTransactions(content) {
        const tbody = document.getElementById('historyTable');
        tbody.replaceChildren();
        content.forEach(tx => {
            const rawType = String(tx.types || '').toUpperCase();
            const isDeposit = rawType === 'DEPOSIT';
            const row = document.createElement('tr');
            row.className = 'hover:bg-slate-50';

            const timestampCell = document.createElement('td');
            timestampCell.className = 'py-3 px-4 font-mono text-slate-400';
            const timestamp = tx.timestamp ? new Date(tx.timestamp) : null;
            timestampCell.textContent = timestamp && !Number.isNaN(timestamp.getTime())
                ? `${String(timestamp.getDate()).padStart(2, '0')}/${String(timestamp.getMonth() + 1).padStart(2, '0')}/${timestamp.getFullYear()} ${String(timestamp.getHours()).padStart(2, '0')}:${String(timestamp.getMinutes()).padStart(2, '0')}`
                : '—';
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
            row.append(timestampCell, typeCell, amountCell, balanceCell);
            tbody.append(row);
        });
}
