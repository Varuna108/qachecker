// Чек-лист: toggle пункта через fetch PATCH. Чекбокс блокируется на время
// запроса; при ошибке — откат состояния и заметное сообщение (баннер над main).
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
    checkbox.disabled = true;
    fetch('/api/checklist-items/' + itemId, {
        method: 'PATCH',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({enabled: checkbox.checked})
    }).then(function (response) {
        if (!response.ok) {
            throw new Error('HTTP ' + response.status);
        }
    }).catch(function (error) {
        checkbox.checked = previous;
        showToggleError('Не удалось переключить пункт чек-листа: ' + error.message);
    }).finally(function () {
        checkbox.disabled = false;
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

// Заметный баннер ошибки над содержимым main (один на страницу).
function showToggleError(message) {
    var main = document.querySelector('main');
    if (main === null) {
        return;
    }
    var banner = document.getElementById('toggle-error');
    if (banner === null) {
        banner = document.createElement('div');
        banner.id = 'toggle-error';
        banner.className = 'flash flash-error';
        main.insertBefore(banner, main.firstChild);
    }
    banner.textContent = message;
}