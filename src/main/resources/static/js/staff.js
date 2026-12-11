const formatVnd = (value) => {
    const digits = value.replace(/\D/g, '').replace(/^0+(?=\d)/, '');
    return digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
};

function formatVndInput(input) {
    const formatted = formatVnd(input.value);
    if (input.value !== formatted) {
        input.value = formatted;
    }
}

document.querySelectorAll('.deposit-form').forEach((form) => {
    const amountInput = form.elements.amount;

    form.addEventListener('submit', (event) => {
        const rawAmount = amountInput.value.replace(/\./g, '');
        const amount = Number(rawAmount);
        if (!window.confirm(`Xác nhận đã nhận và nạp ${amount.toLocaleString('vi-VN')} VNĐ cho ${form.dataset.customer}?`)) {
            event.preventDefault();
            amountInput.value = formatVnd(rawAmount);
            return;
        }
        amountInput.value = rawAmount;
        form.querySelector('button[type="submit"]').disabled = true;
    });
});

document.querySelectorAll('.auto-hide-notice').forEach((notice) => {
    window.setTimeout(() => {
        notice.classList.add('is-hidden');
        window.setTimeout(() => notice.remove(), 400);
    }, 3000);
});
