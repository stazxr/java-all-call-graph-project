const assert = require('node:assert/strict');
require('../src/main/resources/static/js/liteflow-diagram.js');
const ref = (value, role) => ({kind: 'REFERENCE', value, role, children: []});
const op = (value, ...children) => ({kind: 'OPERATOR', value, children});
const layout = LiteFlowDiagram.layout;
let m = layout(op('THEN', ref('a'), ref('b'), ref('a')));
assert.equal(m.nodes.filter(n => n.n.value === 'a').length, 2);
assert(m.nodes[1].y < m.nodes[2].y);
assert(m.edges.every(e => e.arrow));
m = layout(op('WHEN', ref('a'), ref('b')));
assert.equal(m.nodes[1].y, m.nodes[2].y);
assert(m.nodes[1].x < m.nodes[2].x);
assert.equal(m.edges.length, 4);
m = layout(op('IF', ref('c', 'CONDITION'), ref('a', 'TRUE'), ref('b', 'FALSE')));
assert.equal(m.nodes[2].y, m.nodes[3].y);
assert(m.edges.some(e => e.label === 'FALSE'));
m = layout(op('FOR', {kind: 'LITERAL', value: '3'}, op('DO', ref('a')), op('BREAK', ref('b'))));
assert(m.frames.some(f => f.loop));
assert(m.nodes.some(n => n.n.value === 'BREAK'));
m = layout(op('THEN', ref('a'), op('id', {kind: 'LITERAL', value: 'x'})));
assert.equal(m.nodes.length, 2);
assert.equal(m.nodes[0].meta[0].value, 'id');

class E {
    constructor() {
        this.children = [];
        this.attrs = {};
        this.style = {};
        this.clientWidth = 800;
        this.clientHeight = 600;
    }

    append(e) {
        this.children.push(e);
    }

    setAttribute(k, v) {
        this.attrs[k] = v;
    }
}

global.document = {createElement: () => new E(), createElementNS: () => new E()};
for (const path of process.argv.slice(2)) {
    const r = JSON.parse(require('fs').readFileSync(path, 'utf8'));
    for (const c of r.liteflow.orchestration) {
        const host = new E();
        const m = LiteFlowDiagram.render(host, c.root);
        assert(m.nodes.length > 0);
        assert(Number.isFinite(m.w) && Number.isFinite(m.h));
        assert(host.children.length === 4);
        for (const n of m.nodes) {
            assert(n.x >= 0 && n.y >= 0 && n.x + n.w <= m.w && n.y + n.h <= m.h);
        }
        host.children[0].children[3].onclick();
    }
}
console.log('diagram layout and mock SVG tests passed');

assert(layout(op("WHILE", ref("c", "CONDITION"), op("DO", ref("a")))).edges.some(e => e.note === "下一轮"));
for (const kind of ['FOR', 'ITERATOR', 'WHILE']) {
    const m = layout(op(kind, ref('control'), op('DO', ref('body')), op('BREAK', ref('stop'))));
    const back = m.edges.find(e => e.note === '假：下一轮');
    const target = m.nodes.find(n => n.x === back.to[0] && n.y + n.h / 2 === back.to[1]);
    assert(target);
    assert.equal(target.n.kind, kind === 'WHILE' ? 'REFERENCE' : 'AUX');
    assert(m.nodes.some(n => n.n.value === '退出循环'));
    assert(m.edges.some(e => e.note === '真：退出'));
    for (const e of m.edges) for (const [x, y] of [e.from, e.to, ...(e.via || [])]) assert(x >= 0 && y >= 0 && x <= m.w && y <= m.h);
    const host = new E();
    LiteFlowDiagram.render(host, op(kind, ref('control'), op('DO', ref('body'))));
    const svg = host.children[1].children[0], layer = svg.children.at(-1);
    assert.equal(layer.attrs['pointer-events'], 'none');
    for (const r of layer.children.filter(n => n.attrs.width)) {
        assert(+r.attrs.x >= 0 && +r.attrs.y >= 0);
    }
}
console.log('loop control and label layer tests passed');
