// Чек-лист: синхронизация hidden-поля с чекбоксом и отправка формы переключения.
document.addEventListener('change', function (event) {
    var checkbox = event.target;
    if (!checkbox.classList.contains('toggle')) {
        return;
    }
    var form = document.getElementById(checkbox.dataset.form);
    if (form === null) {
        return;
    }
    form.elements.enabled.value = checkbox.checked;
    form.submit();
});