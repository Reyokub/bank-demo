const GET_ALL_ACC_URL = '/controller/accounts/getUserAll';
const UPDATE_ACC_URL  = '/controller/accounts/updateUser';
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
                <button type="button" onclick="selectAndFetch('${id}')" 
                    class="bg-white hover:bg-cyan-100 text-cyan-800 border border-cyan-300 px-3 py-1.5 rounded-lg transition font-medium shadow-sm flex items-center gap-1.5">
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
    document.getElementById('editSearchId').value = id;
    loadForEdit();
}

async function loadForEdit() {
    const kw = document.getElementById('editSearchId').value.trim();
    if (!kw) return alert('กรุณากรอก UUID หรือชื่อบัญชี');
    
    try {
        if (allAccounts.length === 0) {
            const res = await fetch(GET_ALL_ACC_URL);
            allAccounts = await res.json();
        }

        const found = allAccounts.find(a => a.name.includes(kw) || (a.accountId||a.id||a.accUuid) === kw);
        if (!found) return alert('❌ ไม่พบบัญชี ID นี้');
        
        document.getElementById('editForm').classList.remove('hidden');
        document.getElementById('editUuid').value = found.accountId || found.id || found.accUuid;
        document.getElementById('eName').value = found.name || '';
        document.getElementById('eEmail').value = found.email || '';
        document.getElementById('ePhone').value = found.phone || '';
        
    } catch (err) { 
        alert('❌ ' + err.message); 
    }
}

document.getElementById('editForm').addEventListener('submit', async function(e) {
    e.preventDefault();
    const id = document.getElementById('editUuid').value;
    
    const oldData = allAccounts.find(a => (a.accountId||a.id||a.accUuid) === id) || {};
    const currentBalance = oldData.balanceAmount !== undefined ? oldData.balanceAmount : (oldData.balance || 0);

    const payload = {
        name: document.getElementById('eName').value.trim(),
        email: document.getElementById('eEmail').value.trim(),
        phone: document.getElementById('ePhone').value.trim(),
        balanceAmount: currentBalance,
        balance: currentBalance
    };

    try {
        const res = await fetch(`${UPDATE_ACC_URL}/${id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        
        if (!res.ok) throw new Error(await res.text() || 'อัปเดตไม่สำเร็จ');
        
        alert('🎉 อัปเดตข้อมูลบัญชีเรียบร้อยแล้ว!');
        document.getElementById('editForm').reset();
        document.getElementById('editForm').classList.add('hidden');
        
        await loadTop5();
        
    } catch (err) { 
        alert('❌ เกิดข้อผิดพลาด: ' + err.message); 
    }
});