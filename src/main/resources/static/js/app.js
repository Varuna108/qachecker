// Чек-лист: toggle пункта через fetch PATCH с откатом при ошибке.
document.addEventListener('change', function (event) {
    var checkbox = event.target;
    if (!checkbox.classList.contains('toggle')) {
        return;
    }
    var itemId = checkbox.dataset.itemId;
    if (!itemId) {
        return;
    }
    var previous = !checkbox.checked;
    fetch('/api/checklist-items/' + itemId, {
        method: 'PATCH',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({enabled: checkbox.checked})
    }).then(function (response) {
        if (!response.ok) {
            throw new Error('HTTP ' + response.status);
        }
    }).catch(function (error) {
        // откат: возвращаем чекбокус и подсказываем, что не удалось
        checkbox.checked = previous;
        checkbox.title = 'не удалось переключить: ' + error.message;
    });
});

// Кнопка «Сканировать» блокируется на время отправки формы.
document.addEventListener('submit', function (event) {
    var form = event.target;
    if (!form.classList.contains('scan-form')) {
        return;
    }
    var button = form.querySelector('button[type="submit"]');
    if (button !== null) {
        button.disabled = true;
        button.textContent = 'Сканирование…';
    }
});