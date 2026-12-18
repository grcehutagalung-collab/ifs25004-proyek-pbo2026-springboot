function formatRupiah(num) {
  const n = Number(num || 0);
  return 'Rp ' + n.toLocaleString('id-ID');
}

function recalcTotals() {
  const rows = document.querySelectorAll('.items-row');
  let subtotal = 0;
  rows.forEach(row => {
    const qty = parseFloat(row.querySelector('.item-qty')?.value || '0');
    const price = parseFloat(row.querySelector('.item-price')?.value || '0');
    const line = qty * price;
    subtotal += line;
    const cell = row.querySelector('.line-total');
    if (cell) cell.textContent = formatRupiah(line);
  });
  const taxPct = parseFloat(document.getElementById('taxPercent')?.value || '0');
  const discount = parseFloat(document.getElementById('discount')?.value || '0');
  const tax = subtotal * (taxPct / 100);
  const grand = Math.max(0, subtotal + tax - discount);
  const subEl = document.getElementById('subtotalDisplay');
  const grandEl = document.getElementById('grandTotalDisplay');
  if (subEl) subEl.textContent = formatRupiah(subtotal);
  if (grandEl) grandEl.textContent = formatRupiah(grand);
}

function addItemRow() {
  const container = document.getElementById('itemsContainer');
  if (!container) return;
  const row = document.createElement('div');
  row.className = 'items-row';
  row.innerHTML = `
    <div class="item-desc">
      <input class="input" type="text" name="itemDesc" placeholder="Deskripsi pekerjaan" required />
    </div>
    <div>
      <input class="input item-qty" type="number" step="0.01" min="0.01" name="itemQty" value="1" oninput="recalcTotals()" />
    </div>
    <div>
      <input class="input item-price" type="number" step="100" min="0" name="itemPrice" value="0" oninput="recalcTotals()" />
    </div>
    <div class="line-total">Rp 0</div>
    <div style="text-align:center;">
      <button type="button" class="btn-remove-row" onclick="removeItemRow(this)" title="Hapus baris">
        <svg viewBox="0 0 24 24"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
      </button>
    </div>
  `;
  container.appendChild(row);
  recalcTotals();
  row.querySelector('input')?.focus();
}

function removeItemRow(btn) {
  const container = document.getElementById('itemsContainer');
  if (!container) return;
  const rows = container.querySelectorAll('.items-row');
  if (rows.length <= 1) {
    // clear instead of remove last
    rows[0].querySelectorAll('input').forEach(i => { if (i.name === 'itemQty') i.value = '1'; else if (i.name === 'itemPrice') i.value = '0'; else i.value = ''; });
    recalcTotals();
    return;
  }
  btn.closest('.items-row')?.remove();
  recalcTotals();
}

async function copyReminder(btn) {
  const id = btn.getAttribute('data-msg-id');
  const el = document.getElementById(id);
  if (!el) return;
  const text = el.innerText;
  try {
    await navigator.clipboard.writeText(text);
    const original = btn.innerHTML;
    btn.innerHTML = 'Tersalin!';
    btn.classList.add('btn-primary');
    btn.classList.remove('btn-secondary');
    setTimeout(() => { btn.innerHTML = original; btn.classList.remove('btn-primary'); btn.classList.add('btn-secondary'); }, 1600);
  } catch (e) {
    // fallback
    const ta = document.createElement('textarea');
    ta.value = text; document.body.appendChild(ta); ta.select();
    document.execCommand('copy'); document.body.removeChild(ta);
    alert('Pesan disalin.');
  }
}

document.addEventListener('DOMContentLoaded', () => {
  recalcTotals();
});
