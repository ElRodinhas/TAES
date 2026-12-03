/* Shared quantity controls. Missing units in older records mean individual units. */
(function (root) {
    const units = [
        ['un', 'Unidades'], ['g', 'Gramas (g)'], ['kg', 'Quilogramas (kg)'],
        ['ml', 'Mililitros (ml)'], ['l', 'Litros (l)'],
        ['tsp', 'Colher de chá'], ['tbsp', 'Colher de sopa']
    ];
    const escape = value => String(value).replace(/[&<>"']/g, char => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[char]));

    function normalize(unit) {
        const value = typeof unit === 'string' ? unit.trim() : '';
        return value === 'L' ? 'l' : value || 'un';
    }

    function quantity(value) {
        if (!['string', 'number'].includes(typeof value)) return NaN;
        const number = Number(value);
        return Number.isFinite(number) && number > 0 ? number : NaN;
    }

    function label(unit) {
        return ({ tsp: 'colher de chá', tbsp: 'colher de sopa' })[normalize(unit)] || normalize(unit);
    }

    function options(unit) {
        const selected = normalize(unit);
        const choices = [...units];
        // Keep units supplied by recipe APIs/backups editable without reinterpreting them.
        if (!choices.some(([value]) => value === selected)) choices.push([selected, selected]);
        return choices.map(([value, text]) =>
            `<option value="${escape(value)}"${value === selected ? ' selected' : ''}>${escape(text)}</option>`
        ).join('');
    }

    function populate(select) {
        if (select) select.innerHTML = options(select.value);
    }

    const api = { normalize, quantity, label, options, populate };
    root.SmartPantryUnits = api;
    if (typeof module !== 'undefined' && module.exports) module.exports = api;
})(globalThis);
