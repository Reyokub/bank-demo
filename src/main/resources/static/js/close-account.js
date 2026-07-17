const GET_ALL_ACC_URL = '/controller/accounts/getUserAll';
const GET_ID_ACC_URL = '/controller/accounts/getUserId'; 
const DELETE_PATH = '/controller/accounts/deleteUser'; 

let accountsData = [];

document.addEventListener('DOMContentLoaded', loadData);

async function loadData() {
    const tbody = document.getElementById('allTable');
    tbody.innerHTML = '<tr><td colspan="4" class="py-6 text-center text-slate-400">⏳ กำลังโหลดรายชื่อ...</td></tr>';
    try {
        const res = await fetch(GET_ALL_ACC_URL);
        if (!res.ok) throw new Error('ไม่สามารถดึงข้อมูลได้');
        accountsData = await res.json();
        
        const top5 = accountsData.slice(0, 5);
        const top5Box = document.getElementById('top5Delete');
        top5Box.innerHTML = '';
        if(top5.length === 0) top5Box.innerHTML = '<span class="text-slate-400">ไม่มีบัญชีในระบบ</span>';
        
        top5.forEach(a => {
            const id = a.accountId || a.id || a.accUuid;
            top5Box.innerHTML += `
                <button type="button" onclick="selectForDelete('${id}')" class="bg-white hover:bg-rose-100 text-rose-700 border border-rose-200 px-3 py-1 rounded-lg transition font-medium shadow-sm">
                    ❌ ${a.name} (${id.substring(0,6)}...)
                </button>
            `;
        });

        tbody.innerHTML = '';
        if(accountsData.length === 0) { 
            tbody.innerHTML = '<tr><td colspan="4" class="py-6 text-center text-slate-400">ไม่มีบัญชีในระบบ</td></tr>'; 
            return; 
        }
        
        accountsData.forEach(a => {
            const id = a.accountId || a.id || a.accUuid;
            tbody.innerHTML += `
                <tr class="hover:bg-slate-50">
                    <td class="py-3 px-4 font-bold text-slate-800">${a.name || '-'}</td>
                    <td class="py-3 px-4 text-xs text-slate-500">${a.email || '-'}<br>${a.phone || '-'}</td>
                    <td class="py-3 px-4 font-mono text-xs text-slate-400 select-all">${id}</td>
                    <td class="py-3 px-4 text-center">
                        <button type="button" onclick="executeDelete('${id}', '${a.name}')" class="bg-rose-600 hover:bg-rose-700 text-white px-4 py-1.5 rounded-lg text-xs font-bold transition shadow">🗑️ ลบ</button>
                    </td>
                </tr>
            `;
        });
    } catch(err) { 
        tbody.innerHTML = `<tr><td colspan="4" class="py-6 text-center text-rose-500">❌ โหลดไม่สำเร็จ: ${err.message}</td></tr>`; 
    }
}

function selectForDelete(id) {
    document.getElementById('deleteInput').value = id;
    document.getElementById('deleteInput').focus();
    
    const st = document.getElementById('delStatus');
    st.textContent = '👆 เลือกบัญชีเรียบร้อยแล้ว กดปุ่ม "ยืนยันลบ" ด้านบนได้เลยครับ';
    st.className = 'text-sm font-medium mt-2 text-blue-600';
}

function triggerDelete() {
    const kw = document.getElementById('deleteInput').value.trim();
    if(!kw) return alert('กรุณาระบุ UUID หรือชื่อที่ต้องการลบ');
    const found = accountsData.find(a => a.name.includes(kw) || (a.accountId||a.id||a.accUuid) === kw);
    if(found) executeDelete(found.accountId || found.id || found.accUuid, found.name);
    else executeDelete(kw, kw);
}

async function executeDelete(id, name) {
    if(!confirm(`🚨 ยืนยันลบบัญชีของ [ ${name} ] ?\nID: ${id}\n\nลบแล้วกู้คืนไม่ได้นะครับ!`)) return;
    
    const st = document.getElementById('delStatus');
    st.textContent = '⏳ กำลังส่งคำสั่งลบบัญชี...'; 
    st.className = 'text-sm font-medium mt-2 text-blue-600';
    
    try {
        const res = await fetch(`${DELETE_PATH}/${id}`, { method: 'DELETE' });
        
        if (!res.ok) throw new Error(await res.text());                
        
        st.textContent = `🎉 ปิดบัญชีของ ${name} เรียบร้อยแล้ว!`; 
        st.className = 'text-sm font-medium mt-4 p-4 bg-emerald-50 text-emerald-700 border border-emerald-200 rounded-2xl';
        document.getElementById('deleteInput').value = '';
        await loadData(); 

    } catch(err) {
        st.textContent = '❌ ' + err.message; 
        st.className = 'text-sm font-medium mt-4 p-4 bg-rose-50 text-rose-700 border border-rose-200 rounded-2xl leading-relaxed';
    }
}