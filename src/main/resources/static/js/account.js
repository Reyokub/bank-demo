const BASE_URL = '/controller/accounts/create';

document.getElementById('createForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    
    document.getElementById('errorBox').classList.add('hidden');
    document.getElementById('resultBox').classList.add('hidden');

    try {
        const res = await fetch(BASE_URL, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                name: document.getElementById('name').value.trim(),
                email: document.getElementById('email').value.trim(),
                phone: document.getElementById('phone').value.trim(),
                balanceAmount: 0.0, balance: 0.0
            })
        });

        if (!res.ok) throw new Error(await res.text());

        const data = await res.json();
        document.getElementById('genUuid').value = data.accountId || data.id || data.accUuid;
        document.getElementById('resultBox').classList.remove('hidden');
        e.target.reset();

    } catch (err) {
        const errBox = document.getElementById('errorBox');
        errBox.textContent = '❌ ' + err.message;
        errBox.classList.remove('hidden');
    }
});

function copyUuid() {
    const el = document.getElementById('genUuid');
    el.select(); navigator.clipboard.writeText(el.value);
    alert('📋 คัดลอกแล้ว!');
}