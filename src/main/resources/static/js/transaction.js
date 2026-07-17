const BASE_TX_URL = '/controller/transaction';

async function doTx(type) {
    const id = document.getElementById('accId').value.trim();
    const amt = parseFloat(document.getElementById('amount').value);
    const st = document.getElementById('status');

    if (!id || !amt || amt <= 0) {
        showSt('❌ กรุณากรอก ID และจำนวนเงินให้ถูกต้อง', 'err'); return;
    }

    showSt('⏳ กำลังประมวลผลรายการ...', 'info');
    const url = type === 'deposit' ? `${BASE_TX_URL}/putdeposit/${id}` : `${BASE_TX_URL}/putwithdraw/${id}`;
    
    try {
        const res = await fetch(url, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ amount: amt })
        });
        
        if (!res.ok) throw new Error(await res.text());

        const data = await res.json();
        const bal = data.balanceAfter !== undefined ? Number(data.balanceAfter).toLocaleString('th-TH') : 'อัปเดตแล้ว';
        
        if (type === 'deposit') {
            showSt(`🟢 ฝากเงินสำเร็จ! ยอดคงเหลือ: ${bal} บาท`, 'dep');
        } else {
            showSt(`🔴 ถอนเงินสำเร็จ! ยอดคงเหลือ: ${bal} บาท`, 'with');
        }
        document.getElementById('amount').value = '';
    } catch (err) { showSt('🚨 ' + err.message, 'err'); }
}

function showSt(msg, mode) {
    const st = document.getElementById('status');
    st.textContent = msg;
    st.className = 'mt-6 p-4 rounded-2xl text-sm font-medium border ';
    if (mode === 'dep') st.className += 'bg-emerald-50 text-emerald-700 border-emerald-300';
    else if (mode === 'with') st.className += 'bg-rose-50 text-rose-700 border-rose-300';
    else if (mode === 'err') st.className += 'bg-red-50 text-red-600 border-red-300';
    else st.className += 'bg-blue-50 text-blue-600 border-blue-200';
}
