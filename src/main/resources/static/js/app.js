function formatVnd(amount) {
    return new Intl.NumberFormat('vi-VN').format(amount || 0) + '₫';
}

function apiHeaders() {
    const headers = { 'Content-Type': 'application/json' };
    const tokenMeta = document.querySelector('meta[name="_csrf"]');
    const headerMeta = document.querySelector('meta[name="_csrf_header"]');
    if (tokenMeta && headerMeta && tokenMeta.content && headerMeta.content) {
        headers[headerMeta.content] = tokenMeta.content;
    }
    return headers;
}

function showToast(message, type = 'success') {
    let container = document.getElementById('toast-container');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toast-container';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.textContent = (type === 'success' ? '✓ ' : '⚠ ') + message;
    container.appendChild(toast);
    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transition = 'opacity 0.25s ease';
        setTimeout(() => toast.remove(), 260);
    }, 2800);
}

function updateCartBadge(count) {
    document.querySelectorAll('.js-cart-count').forEach(el => {
        el.textContent = count;
    });
}

async function addToCart(productId, quantity = 1) {
    try {
        const res = await fetch('/api/cart/add', {
            method: 'POST',
            headers: apiHeaders(),
            body: JSON.stringify({ productId: Number(productId), quantity: Number(quantity) })
        });
        const data = await res.json();
        if (data.success) {
            updateCartBadge(data.cartCount);
            showToast(data.message, 'success');
        } else {
            showToast(data.message || 'Không thể thêm vào giỏ', 'error');
        }
    } catch (err) {
        showToast('Lỗi kết nối máy chủ', 'error');
    }
}

async function updateCartQty(productId, quantity) {
    try {
        const res = await fetch('/api/cart/update', {
            method: 'POST',
            headers: apiHeaders(),
            body: JSON.stringify({ productId: Number(productId), quantity: Number(quantity) })
        });
        const data = await res.json();
        if (data.success) {
            updateCartBadge(data.cartCount);
            renderCartUpdate(data);
        } else {
            showToast(data.message || 'Không thể cập nhật số lượng', 'error');
        }
    } catch (err) {
        showToast('Lỗi kết nối máy chủ', 'error');
    }
}

async function removeCartItem(productId) {
    try {
        const res = await fetch('/api/cart/remove', {
            method: 'POST',
            headers: apiHeaders(),
            body: JSON.stringify({ productId: Number(productId) })
        });
        const data = await res.json();
        if (data.success) {
            updateCartBadge(data.cartCount);
            showToast(data.message, 'success');
            renderCartUpdate(data);
        }
    } catch (err) {
        showToast('Lỗi kết nối máy chủ', 'error');
    }
}

function renderCartUpdate(data) {
    const items = data.items || [];
    if (items.length === 0) {
        window.location.reload();
        return;
    }

    const totalEl = document.getElementById('cart-total-amount');
    const subEl = document.getElementById('cart-subtotal-amount');
    if (totalEl) totalEl.textContent = formatVnd(data.totalAmount);
    if (subEl) subEl.textContent = formatVnd(data.totalAmount);

    const activeIds = new Set(items.map(i => String(i.productId)));
    document.querySelectorAll('[data-cart-row]').forEach(row => {
        const pid = row.getAttribute('data-cart-row');
        if (!activeIds.has(pid)) {
            row.remove();
        }
    });

    items.forEach(item => {
        const row = document.querySelector(`[data-cart-row="${item.productId}"]`);
        if (row) {
            const qtyInput = row.querySelector('.js-qty-input');
            const subtotalEl = row.querySelector('.js-item-subtotal');
            if (qtyInput) qtyInput.value = item.quantity;
            if (subtotalEl) subtotalEl.textContent = formatVnd(item.subtotal);
        }
    });
}

function stepDetailQty(delta, maxStock) {
    const input = document.getElementById('detail-qty');
    if (!input) return;
    let val = parseInt(input.value || '1', 10) + delta;
    if (val < 1) val = 1;
    if (maxStock && val > maxStock) val = maxStock;
    input.value = val;
}

function copyText(text, label) {
    if (!navigator.clipboard) {
        showToast(label + ': ' + text, 'success');
        return;
    }
    navigator.clipboard.writeText(text).then(() => {
        showToast('Đã sao chép ' + label + ': ' + text, 'success');
    }).catch(() => {
        showToast(label + ': ' + text, 'success');
    });
}

function toggleBankInfo() {
    const bankRadio = document.querySelector('input[name="paymentMethod"][value="BANK_TRANSFER"]');
    const box = document.getElementById('bank-info-box');
    if (bankRadio && box) {
        box.classList.toggle('show', bankRadio.checked);
    }
}

async function applyVoucher(explicitCode) {
    const input = document.getElementById('voucherCodeInput');
    if (!input) return;
    if (typeof explicitCode === 'string') {
        input.value = explicitCode;
    }
    const code = input.value.trim().toUpperCase();
    try {
        const res = await fetch('/api/voucher/apply', {
            method: 'POST',
            headers: apiHeaders(),
            body: JSON.stringify({ code })
        });
        const data = await res.json();
        const discountRow = document.getElementById('checkout-discount-row');
        const discountEl = document.getElementById('checkout-discount-amount');
        const finalEl = document.getElementById('checkout-final-amount');
        const qrAmountEl = document.getElementById('qr-amount-text');
        const qrImg = document.getElementById('checkout-vietqr-img');
        const hiddenInput = document.getElementById('appliedVoucherCode');

        if (data.success) {
            if (hiddenInput) hiddenInput.value = data.code || '';
            if (discountRow && discountEl) {
                discountRow.style.display = data.discountAmount > 0 ? 'flex' : 'none';
                discountEl.textContent = '-' + formatVnd(data.discountAmount);
            }
            if (finalEl) finalEl.textContent = formatVnd(data.finalAmount);
            if (qrAmountEl) qrAmountEl.textContent = formatVnd(data.finalAmount);
            if (qrImg && data.vietQrUrl) qrImg.src = data.vietQrUrl;
            showToast(data.message, 'success');
        } else {
            if (hiddenInput) hiddenInput.value = '';
            if (discountRow) discountRow.style.display = 'none';
            if (finalEl) finalEl.textContent = formatVnd(data.finalAmount);
            if (qrAmountEl) qrAmountEl.textContent = formatVnd(data.finalAmount);
            if (qrImg && data.vietQrUrl) qrImg.src = data.vietQrUrl;
            showToast(data.message || 'Mã giảm giá không hợp lệ', 'error');
        }
    } catch (err) {
        showToast('Không thể kiểm tra mã giảm giá', 'error');
    }
}

document.addEventListener('DOMContentLoaded', () => {
    toggleBankInfo();
    document.querySelectorAll('input[name="paymentMethod"]').forEach(radio => {
        radio.addEventListener('change', toggleBankInfo);
    });
});
