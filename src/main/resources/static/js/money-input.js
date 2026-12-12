window.formatVnd = function (value) {
    const digits = value.replace(/\D/g, '').replace(/^0+(?=\d)/, '');
    return digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
};

window.formatVndInput = function (input) {
    const previousValue = input.value;
    const cursorPosition = input.selectionStart === null
        ? previousValue.length
        : input.selectionStart;
    const digitsBeforeCursor = previousValue.slice(0, cursorPosition).replace(/\D/g, '').length;
    const formatted = window.formatVnd(previousValue);

    if (input.value !== formatted) {
        input.value = formatted;
        if (document.activeElement === input) {
            let newCursorPosition = 0;
            let digitsSeen = 0;
            while (newCursorPosition < formatted.length && digitsSeen < digitsBeforeCursor) {
                if (/\d/.test(formatted.charAt(newCursorPosition))) {
                    digitsSeen++;
                }
                newCursorPosition++;
            }
            input.setSelectionRange(newCursorPosition, newCursorPosition);
        }
    }

    return formatted.replace(/\D/g, '');
};
