const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

class Element {
    constructor(id = '') {
        this.id = id;
        this.children = [];
        this.listeners = {};
        this.attributes = {};
        this.classList = { remove() {} };
    }
    addEventListener(name, listener) { this.listeners[name] = listener; }
    append(...children) { this.children.push(...children); }
    replaceChildren(...children) { this.children = children; }
    setAttribute(name, value) { this.attributes[name] = value; }
}

test('history pagination requests first, next, previous, last, and jump pages once', async () => {
    const ids = [
        'applyMonthFilter', 'clearMonthFilter', 'firstPage', 'previousPage', 'nextPage', 'lastPage',
        'goToPageForm', 'goToPage', 'goToPageButton', 'yearFilter', 'balanceDescription', 'top5List',
        'historyBox', 'currentIdDisplay', 'currentBalDisplay', 'historyTable', 'pageNumbers',
        'pageDisplay', 'totalElementsDisplay', 'searchKeyword', 'monthFilter'
    ];
    const elements = Object.fromEntries(ids.map(id => [id, new Element(id)]));
    for (const id of ['previousPage', 'nextPage', 'firstPage', 'lastPage', 'goToPageButton']) {
        elements[id].disabled = true;
    }
    let domReady;
    const document = {
        addEventListener(_name, listener) { domReady = listener; },
        getElementById(id) { return elements[id] ?? (elements[id] = new Element(id)); },
        createElement() { return new Element(); }
    };
    const requests = [];
    const fetch = async url => {
        requests.push(String(url));
        if (String(url).includes('gethistory')) {
            const page = Number(new URL(String(url), 'http://localhost').searchParams.get('page'));
            return {
                ok: true,
                json: async () => ({
                    content: [{ transactionId: `tx-${page}`, amount: 1, balanceAfter: 1,
                        timestamp: '2026-01-01T00:00:00', types: 'DEPOSIT' }],
                    totalElements: 51, totalPages: 3, number: page, first: page === 0, last: page === 2
                })
            };
        }
        return { ok: true, json: async () => [] };
    };
    const source = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/history.js'), 'utf8');
    const context = vm.createContext({ document, fetch, URLSearchParams, console, alert() {} });
    vm.runInContext(source, context);
    domReady();
    await new Promise(resolve => setImmediate(resolve));

    const tick = () => new Promise(resolve => setImmediate(resolve));
    vm.runInContext("selectAndFetch('account-1')", context);
    await tick();
    assert.equal(new URL(requests.filter(url => url.includes('gethistory')).at(-1), 'http://localhost').searchParams.get('page'), '0');

    await elements.nextPage.listeners.click();
    await tick();
    assert.equal(new URL(requests.filter(url => url.includes('gethistory')).at(-1), 'http://localhost').searchParams.get('page'), '1');

    await elements.previousPage.listeners.click();
    await tick();
    assert.equal(new URL(requests.filter(url => url.includes('gethistory')).at(-1), 'http://localhost').searchParams.get('page'), '0');

    await elements.lastPage.listeners.click();
    await tick();
    assert.equal(new URL(requests.filter(url => url.includes('gethistory')).at(-1), 'http://localhost').searchParams.get('page'), '2');

    elements.goToPage.value = '2';
    await elements.goToPageForm.listeners.submit({ preventDefault() {} });
    await tick();
    await elements.goToPageForm.listeners.submit({ preventDefault() {} });
    await tick();
    const historyRequests = requests.filter(url => url.includes('gethistory'));
    assert.equal(historyRequests.length, 5, 'jumping to an already loaded page should not duplicate its request');
    assert.deepEqual(historyRequests.map(url => new URL(url, 'http://localhost').searchParams.get('page')), ['0', '1', '0', '2', '1']);
    assert.equal(elements.historyTable.children[0].children[0].textContent, '01/01/2026 00:00');
    assert.equal(elements.totalElementsDisplay.textContent.includes('51'), true);
    assert.equal(elements.pageDisplay.textContent.includes('3'), true);
});
