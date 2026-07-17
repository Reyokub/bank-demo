const GET_ALL_ACC_URL = '/controller/accounts/getUserAll';
const GET_ID_ACC_URL = '/controller/accounts/getUserId'; 
const BASE_TX = '/controller/transaction';

let allAccounts = [];

document.addEventListener('DOMContentLoaded', loadTop5);

async function loadTop5() {
    try {
        const res = await fetch(GET_ALL_ACC_URL);
        
        if (!res.ok) throw new Error('ไม่สามารถดึงข้อมูลบัญชีได้');
        allAccounts = await res.json();
        
        const top5 = allAccounts.slice(0, 5);
        const container = document.getElementById('top5List');
        container.innerHTML = '';

        if (top5.length === 0) { 
            container.innerHTML = '<span class="text-slate-400">ยังไม่มีบัญชีในระบบ</span>'; 
            return; 
        }
        
        top5.forEach(acc => {
            const id = acc.accountId || acc.id || acc.accUuid;
            
            container.innerHTML += `
                <button onclick="selectAndFetch('${id}')" 
                    class="bg-white hover:bg-purple-100 text-purple-700 border border-purple-200 px-3 py-1.5 rounded-lg transition font-medium shadow-sm flex items-center gap-1.5">
                    <span>👤 <strong>${acc.name}</strong></span>
                    <span class="text-slate-400 font-mono text-xs">(${id.substring(0, 6)}...)</span>
                </button>
            `;
        });

    } catch (err) { 
        document.getElementById('top5List').innerHTML = '❌ โหลดไม่สำเร็จ: ' + err.message; 
    }
}

function selectAndFetch(id) {
    document.getElementById('searchKeyword').value = id;
    fetchHistory(id);
}

function searchAccount() {
    const kw = document.getElementById('searchKeyword').value.trim();
    if(!kw) return alert('กรุณากรอกรหัส UUID หรือชื่อที่ต้องการค้นหา');
    const found = allAccounts.find(a => a.name.includes(kw) || (a.accountId||a.id||a.accUuid) === kw);
    if(found) fetchHistory(found.accountId || found.id || found.accUuid);
    else fetchHistory(kw);
}

async function fetchHistory(id) {
    document.getElementById('historyBox').classList.remove('hidden');
    document.getElementById('currentIdDisplay').textContent = id;

    document.getElementById('currentBalDisplay').textContent = 'Loading...'; 
    
    const tbody = document.getElementById('historyTable');
    tbody.innerHTML = '<tr><td colspan="4" class="py-6 text-center text-slate-400">⏳ กำลังดึงประวัติธุรกรรม...</td></tr>';

    try {
        const res = await fetch(`${BASE_TX}/${id}/gethistory`);
        if (!res.ok) {
            document.getElementById('currentBalDisplay').textContent = 'ไม่เจอประวัติ หรือ ไม่มีข้อมูลในระบบ';
            tbody.innerHTML = '<tr><td colspan="4" class="py-6 text-center text-slate-400">ไม่พบประวัติการฝาก-ถอน</td></tr>';
            return;
        }

        const list = await res.json();
        tbody.innerHTML = '';

        if (list.length === 0) {
            document.getElementById('currentBalDisplay').textContent = '0.00 ฿';
            tbody.innerHTML = '<tr><td colspan="4" class="py-6 text-center text-slate-400">ไม่พบประวัติการฝาก-ถอน</td></tr>';
            return;
        }

        list.sort((a, b) => new Date(a.createAt || 0) - new Date(b.createAt || 0));
        
        const lastBal = list[list.length - 1].balanceAfter;
        document.getElementById('currentBalDisplay').textContent = `${Number(lastBal).toLocaleString('th-TH', {minimumFractionDigits:2})} ฿`;

list.forEach((tx, i) => {
            const rawType = String(tx.types || tx.type || '').toUpperCase();
            
            const isDep = rawType === 'DEPOSIT';

            const badge = isDep ? 'bg-emerald-100 text-emerald-800 border-emerald-300' : 'bg-rose-100 text-rose-800 border-rose-300';
            const color = isDep ? 'text-emerald-600 font-bold' : 'text-rose-600 font-bold';
            const sign = isDep ? '+' : '-';
            const text = isDep ? '🟢 ฝากเงิน' : '🔴 ถอนเงิน';

            tbody.innerHTML += `
                <tr class="hover:bg-slate-50">
                    <td class="py-3 px-4 font-mono text-slate-400">${i+1}</td>
                    <td class="py-3 px-4"><span class="px-3 py-1 rounded-full text-xs border ${badge}">${text}</span></td>
                    <td class="py-3 px-4 text-right ${color}">${sign}${Number(tx.amount).toLocaleString('th-TH', {minimumFractionDigits:2})}</td>
                    <td class="py-3 px-4 text-right font-bold text-slate-700">${Number(tx.balanceAfter).toLocaleString('th-TH', {minimumFractionDigits:2})}</td>
                </tr>
            `;
        });
    } catch(err) {
        tbody.innerHTML = `<tr><td colspan="4" class="py-6 text-center text-rose-500">❌ ${err.message}</td></tr>`;
    }
}