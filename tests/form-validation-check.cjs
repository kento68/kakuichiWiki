// DOMイベントを再現し、入力正規化・送信拒否・関連IDの重複防止を確認する。
const fs = require('node:fs');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const source = fs.readFileSync('src/main/webapp/js/form-validation.js', 'utf8');
let checks = 0;
function check(actual, expected) { assert.deepEqual(actual, expected); checks++; }
function input(value, attrs) {
    return { value, attrs, events: {}, error: '',
        hasAttribute(name) { return attrs.includes(name); },
        setCustomValidity(message) { this.error = message; },
        addEventListener(name, fn) { this.events[name] = fn; }
    };
}
// NodeList.forEachがなくても動作するよう、配列ではないコレクションで確認する。
function nodes(items) { return Object.assign({ length: items.length }, items); }
function setup(options = {}) {
    const field = input('', ['data-normalize'].concat(options.attrs || []));
    const password = input('', []);
    const button = input('', []), choice = input('2', []), related = input('', []);
    const form = { events: {}, noValidate: false,
        querySelectorAll(selector) { return nodes(selector === '[data-normalize]' ? [field] : [password]); },
        addEventListener(name, fn) { this.events[name] = fn; },
        reportValidity() { return !field.error && !password.error && (!options.required || !!field.value); },
        getAttribute() { return options.confirm ? '保存しますか？' : null; }
    };
    const document = {
        querySelectorAll(selector) { return nodes(selector === 'form' ? [form] : [field]); },
        getElementById(id) { return options.noRelated ? null : id === 'addRelated' ? button : options.missingRelated ? null : id === 'relatedChoice' ? choice : related; }
    };
    vm.runInNewContext(source, { document, window: { confirm: () => !options.cancel }, Map: undefined, Set: undefined, TextEncoder: undefined });
    return { field, password, form, button, choice, related,
        submit() { let stopped = false; form.events.submit({ preventDefault() { stopped = true; } }); return stopped; },
        blur(value) { field.value = value; field.events.blur(); return field.value; }
    };
}
let page = setup({ noRelated: true });
check(page.blur('　ＡＢＣ１２３　'), 'ABC123');
check(page.blur('田中\u00a0\u2003太郎'), '田中 太郎');
for (const value of ['a<b', 'a|b', 'a\tb', 'a\nb', 'a\u200bb', 'a\u061cb', 'a\u2028b', '😀']) {
    page.blur(value); check(Boolean(page.field.error), true);
}
page.field.events.input(); check(page.field.error, '');
page = setup({ attrs: ['data-multiline'] });
check(page.blur(' Ａ\r\n Ｂ \r Ｃ '), 'A\nB\nC');
check(page.field.error, '');
page = setup({ attrs: ['data-reading'] });
check(page.blur('がっこう ヴァイオリン パピプペポ'), 'ｶﾞｯｺｳ ｳﾞｧｲｵﾘﾝ ﾊﾟﾋﾟﾌﾟﾍﾟﾎﾟ');
// 濁点・半濁点を含む全半角カナ対応を、標準Unicode正規化と照合する。
for (let cp = 0xff61; cp <= 0xff9f; cp++) {
    for (const mark of ['', 'ﾞ', 'ﾟ']) {
        const half = String.fromCharCode(cp) + mark;
        const full = half.normalize('NFKC');
        if (full.length === 1) check(page.blur(full), half);
    }
}
page = setup({ required: true });
check(page.submit(), true);
page.field.value = '　ＡＢＣ　'; check(page.submit(), false); check(page.field.value, 'ABC');
for (const [value, invalid] of [['a'.repeat(72), false], ['a'.repeat(73), true], ['あ'.repeat(24), false], ['あ'.repeat(25), true], ['😀'.repeat(18), false], ['😀'.repeat(19), true]]) {
    page.password.value = value; check(page.submit(), invalid); check(page.password.value, value);
}
page = setup({ confirm: true, cancel: true }); check(page.submit(), true);
page = setup(); page.related.value = '１,2,１'; page.button.events.click(); check(page.related.value, '1,2');
page.choice.value = '3'; page.button.events.click(); check(page.related.value, '1,2,3');
page = setup({ missingRelated: true }); page.button.events.click(); checks++;
console.log('PASS form-validation.js: ' + checks + ' checks');
