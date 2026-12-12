const assert = require('node:assert/strict');
const {build, walk} = require('../src/main/resources/static/js/lineage-graph-index.js');
const edges = [{a: 'a', b: 'b'}, {a: 'a', b: 'b'}, {a: 'b', b: 'root'}, {a: 'root', b: 'c'}, {a: 'c', b: 'b'}, {
    a: 'd',
    b: 'c'
}];
const index = build(edges, e => e.a, e => e.b);

function check(starts, reverse, stop) {
    const seen = new Set(starts), q = [...seen], visited = [], chosen = [];
    for (let i = 0; i < q.length; i++) {
        visited.push(q[i]);
        if (stop(q[i])) continue;
        for (const e of edges) {
            if ((reverse ? e.b : e.a) !== q[i]) continue;
            chosen.push(e);
            const n = reverse ? e.a : e.b;
            if (!seen.has(n)) {
                seen.add(n);
                q.push(n);
            }
        }
    }
    const actual = [], actualEdges = [];
    walk(reverse ? index.reverse : index.forward, starts, stop, n => actual.push(n), e => actualEdges.push(e));
    assert.deepEqual(actual, visited);
    assert.deepEqual(actualEdges, chosen);
}

for (const reverse of [false, true]) for (const starts of [['a'], ['c'], ['a', 'd'], [], ['unknown']]) {
    check(starts, reverse, () => false);
    check(starts, reverse, n => n === 'root');
}
const large = Array.from({length: 20000}, (_, i) => ({a: i, b: i + 1}));
let count = 0;
walk(build(large, e => e.a, e => e.b).forward, [0], () => false, () => count++);
assert.equal(count, 20001);
console.log('LF-06-05 graph index PASS');
