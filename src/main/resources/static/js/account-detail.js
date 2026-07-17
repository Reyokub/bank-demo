const GET_ALL_ACC_URL = '/controller/accounts/getUserAll';
let allAccounts = [];

document.addEventListener('DOMContentLoaded', loadTop5);

async function loadTop5() {
    const container = document.getElementById('top5List');
    try {
        const res = await fetch(GET_ALL_ACC_URL);
        if (!res.ok) throw new Error('ไม่สามารถดึงข้อมูลบัญชีได้');
        allAccounts = await res.json();
        
        const top5 = allAccounts.slice(0, 5);
        container.innerHTML = '';

        if (top5.length === 0) { 
            container.innerHTML = '<span class="text-slate-400">ยังไม่มีบัญชีในระบบ</span>'; 
            return; 
        }
        
        top5.forEach(acc => {
            const id = acc.accountId || acc.id || acc.accUuid;
            container.innerHTML += `
                <button onclick="selectAndFetch('${id}')" 
                    class="bg-white hover:bg-amber-100 text-amber-800 border border-amber-300 px-3 py-1.5 rounded-lg transition font-medium shadow-sm flex items-center gap-1.5">
                    <span>👤 <strong>${acc.name}</strong></span>
                    <span class="text-slate-400 font-mono text-xs">(${id.substring(0, 6)}...)</span>
                </button>
            `;
        });

    } catch (err) { 
        container.innerHTML = '❌ โหลดไม่สำเร็จ: ' + err.message; 
    }
}

function selectAndFetch(id) {
    document.getElementById('searchId').value = id;
    getDetail();
}

async function getDetail() {
    const kw = document.getElementById('searchId').value.trim();
    if (!kw) return alert('กรุณากรอก ID หรือชื่อบัญชี');
    
    try {
        if (allAccounts.length === 0) {
            const res = await fetch(GET_ALL_ACC_URL);
            allAccounts = await res.json();
        }

        const found = allAccounts.find(a => a.name.includes(kw) || (a.accountId||a.id||a.accUuid) === kw);
        if (!found) return alert('❌ ไม่พบบัญชีนี้ในระบบ');
        
        document.getElementById('detailBox').classList.remove('hidden');
        document.getElementById('dName').textContent = found.name || '-';
        document.getElementById('dEmail').textContent = found.email || '-';
        document.getElementById('dPhone').textContent = found.phone || '-';
        
        const bal = found.balanceAmount !== undefined ? found.balanceAmount : (found.balance || 0);
        document.getElementById('dBal').textContent = `${Number(bal).toLocaleString('th-TH')} ฿`;
        document.getElementById('dId').textContent = found.accountId || found.id || found.accUuid;
        
    } catch (err) { 
        alert('❌ ' + err.message); 
    }
}