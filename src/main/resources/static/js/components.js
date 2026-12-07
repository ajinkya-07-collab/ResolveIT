let toastTimer;
export function toast(message, error = false) {
    const target = document.querySelector('#toast');
    target.className = 'toast' + (error ? ' error' : '');
    target.textContent = message;
    target.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { target.hidden = true; }, 4500);
}

export function node(tag, className, ...children) {
    const element = document.createElement(tag);
    if (className) element.className = className;
    element.append(...children.filter(value => value !== null && value !== undefined));
    return element;
}

export function icon(name) {
    const image = node('img','icon');
    image.src = '/assets/' + name + '.svg';
    image.alt = '';
    return image;
}

export function link(text, href, className) {
    const anchor = node('a', className, text);
    anchor.href = href;
    return anchor;
}

export function button(text, action, style = 'secondary') {
    const control = node('button','button ' + style,text);
    control.type = action ? 'button' : 'submit';
    if (action) control.onclick = () => busy(control,action);
    return control;
}

async function busy(control, action) {
    if (control?.disabled) return;
    if (control) control.disabled = true;
    try { await action(); } catch (error) { toast(error.message,true); }
    finally { if (control) control.disabled = false; }
}

export function submit(form, action) {
    form.addEventListener('submit', event => {
        event.preventDefault();
        const body = Object.fromEntries(new FormData(form));
        busy(event.submitter || form.querySelector('button[type=submit]'), () => action(body,form));
    });
    return form;
}

export function field(label, name, options = {}) {
    const input = node(options.choices ? 'select' : options.multiline ? 'textarea' : 'input');
    input.name = name;
    if (options.choices) {
        for (const [value,text] of options.choices) {
            const option = node('option','',text);
            option.value = value;
            input.append(option);
        }
    } else if (!options.multiline) input.type = options.type || 'text';
    if (options.type === 'checkbox') input.checked = Boolean(options.value);
    else if (options.value !== undefined && options.value !== null) input.value = options.value;
    if (options.max) input.maxLength = options.max;
    if (options.min) input.minLength = options.min;
    if (options.required) input.required = true;
    return node('label','',label,input);
}

export function titleCase(value) {
    const text = String(value || '').toLowerCase().replaceAll('_',' ');
    return text.charAt(0).toUpperCase() + text.slice(1);
}

export function badge(text) {
    return node('span','badge ' + String(text).toLowerCase().replaceAll('_','-'),titleCase(text));
}

export function date(value) { return value ? new Date(value).toLocaleString() : '—'; }
export function empty(text = 'Nothing to show yet.') { return node('p','muted',text); }
export function card(title, ...children) { return node('section','card',title ? node('h2','',title) : null,...children); }

export function table(headers, rows) {
    if (!rows.length) return empty();
    return node('div','table-wrap',node('table','',
        node('thead','',node('tr','',...headers.map(header => node('th','',header)))),
        node('tbody','',...rows.map(row => node('tr','',...row.map(value => node('td','',value ?? '—')))))));
}
