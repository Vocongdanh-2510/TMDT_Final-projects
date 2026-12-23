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
    const shipEl = document.getElementById('cart-shipping-fee');
    const hintEl = document.getElementById('cart-freeship-hint');
    const subtotal = Number(data.totalAmount || 0);
    const shipFee = subtotal >= 200000 ? 0 : 15000;
    if (subEl) subEl.textContent = formatVnd(subtotal);
    if (shipEl) {
        shipEl.textContent = shipFee === 0 ? 'Miễn phí' : formatVnd(shipFee);
        shipEl.style.color = shipFee === 0 ? 'var(--green-700)' : 'var(--slate-700)';
    }
    if (hintEl) {
        if (shipFee === 0) {
            hintEl.style.display = 'none';
        } else {
            hintEl.style.display = 'block';
            hintEl.innerHTML = '💡 Mua thêm <strong>' + formatVnd(200000 - subtotal) + '</strong> để được miễn phí vận chuyển!';
        }
    }
    if (totalEl) totalEl.textContent = formatVnd(subtotal + shipFee);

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
    if (input && typeof explicitCode === 'string') {
        input.value = explicitCode;
    }
    const code = input ? input.value.trim().toUpperCase() : '';
    const deliveryRadio = document.querySelector('input[name="deliveryMethod"]:checked');
    const deliveryMethod = deliveryRadio ? deliveryRadio.value : 'STANDARD';
    const xuInput = document.getElementById('xuToUseInput');
    const xuToUse = xuInput ? Math.max(0, parseInt(xuInput.value || '0', 10)) : 0;

    try {
        const res = await fetch('/api/voucher/apply', {
            method: 'POST',
            headers: apiHeaders(),
            body: JSON.stringify({ code, deliveryMethod, xuToUse })
        });
        const data = await res.json();
        const discountRow = document.getElementById('checkout-discount-row');
        const discountEl = document.getElementById('checkout-discount-amount');
        const xuRow = document.getElementById('checkout-xu-row');
        const xuEl = document.getElementById('checkout-xu-amount');
        const shipEl = document.getElementById('checkout-shipping-fee');
        const finalEl = document.getElementById('checkout-final-amount');
        const qrAmountEl = document.getElementById('qr-amount-text');
        const qrImg = document.getElementById('checkout-vietqr-img');
        const hiddenInput = document.getElementById('appliedVoucherCode');

        if (hiddenInput) hiddenInput.value = data.success ? (data.code || '') : '';
        if (discountRow && discountEl) {
            discountRow.style.display = (data.discountAmount || 0) > 0 ? 'flex' : 'none';
            discountEl.textContent = '-' + formatVnd(data.discountAmount || 0);
        }
        if (xuRow && xuEl) {
            xuRow.style.display = (data.xuDiscount || 0) > 0 ? 'flex' : 'none';
            xuEl.textContent = '-' + formatVnd(data.xuDiscount || 0);
        }
        if (shipEl && typeof data.shippingFee === 'number') {
            shipEl.textContent = data.shippingFee === 0 ? 'Miễn phí' : formatVnd(data.shippingFee);
        }
        if (finalEl && typeof data.finalAmount === 'number') finalEl.textContent = formatVnd(data.finalAmount);
        if (qrAmountEl && typeof data.finalAmount === 'number') qrAmountEl.textContent = formatVnd(data.finalAmount);
        if (qrImg && data.vietQrUrl) qrImg.src = data.vietQrUrl;

        if (code || !data.success) {
            showToast(data.message || 'Đã cập nhật', data.success ? 'success' : 'error');
        }
    } catch (err) {
        showToast('Không thể cập nhật tổng thanh toán', 'error');
    }
}

function shareProduct(platform) {
    const url = encodeURIComponent(window.location.href);
    const title = encodeURIComponent(document.title);
    if (platform === 'facebook') {
        window.open(`https://www.facebook.com/sharer/sharer.php?u=${url}`, '_blank', 'width=600,height=450');
    } else if (platform === 'twitter') {
        window.open(`https://twitter.com/intent/tweet?url=${url}&text=${title}`, '_blank', 'width=600,height=450');
    } else {
        copyText(window.location.href, 'Đường dẫn sản phẩm');
    }
}

function toggleChatWidget() {
    const box = document.getElementById('chat-widget');
    if (!box) return;
    box.style.display = box.style.display === 'none' ? 'block' : 'none';
}

async function sendChatMessage(event) {
    event.preventDefault();
    const input = document.getElementById('chat-input');
    const list = document.getElementById('chat-messages');
    if (!input || !list) return;
    const msg = input.value.trim();
    if (!msg) return;

    const userBubble = document.createElement('div');
    userBubble.style.cssText = 'background:#16a34a;color:#fff;padding:8px 12px;border-radius:12px;align-self:flex-end;max-width:85%;';
    userBubble.textContent = msg;
    list.appendChild(userBubble);
    input.value = '';
    list.scrollTop = list.scrollHeight;

    try {
        const res = await fetch('/api/chat/assist', {
            method: 'POST',
            headers: apiHeaders(),
            body: JSON.stringify({ message: msg })
        });
        const data = await res.json();
        const botBubble = document.createElement('div');
        botBubble.style.cssText = 'background:#fff;border:1px solid #e2e8f0;padding:9px 12px;border-radius:12px;align-self:flex-start;max-width:90%;';
        botBubble.textContent = data.reply || 'Mình đã ghi nhận câu hỏi của bạn!';
        if (Array.isArray(data.products) && data.products.length > 0) {
            data.products.forEach(p => {
                const a = document.createElement('a');
                a.href = '/product/' + p.id;
                a.style.cssText = 'display:block;margin-top:6px;padding:6px 8px;background:#f0fdf4;border-radius:8px;color:#15803d;font-weight:700;font-size:12px;';
                a.textContent = `🛒 ${p.name} — ${formatVnd(p.price)}/${p.unit}`;
                botBubble.appendChild(a);
            });
        }
        list.appendChild(botBubble);
        list.scrollTop = list.scrollHeight;
    } catch (e) {
        showToast('Không thể kết nối Trợ lý CSKH', 'error');
    }
}

document.addEventListener('DOMContentLoaded', () => {
    toggleBankInfo();
    document.querySelectorAll('input[name="paymentMethod"]').forEach(radio => {
        radio.addEventListener('change', toggleBankInfo);
    });
});
