const assert = require('node:assert/strict');
require('../src/main/resources/static/js/liteflow-link.js');
const ref = position => ({referenceKind: 'COMPONENT_REF', target: 'component:a', position});
const r = {
    liteflow: {
        orchestration: [{
            chainId: 'c',
            status: 'PARSED',
            root: {children: [ref('0/THEN:0'), ref('0/THEN:2')]}
        }]
    },
    downstream: {
        nodes: [{id: 'a', method: 'component:a', frameworkNode: true, level: 1}, {
            id: 'm',
            method: 'A:process()',
            level: 2
        }, {id: 'x', level: 3}, {id: 'b', frameworkNode: true, level: 4}, {id: 'z', level: 5}],
        edges: [{source: 'a', target: 'm', frameworkKind: 'COMPONENT_METHOD'}, {source: 'm', target: 'x'}, {
            source: 'x',
            target: 'm'
        }, {source: 'x', target: 'b', frameworkBoundary: true}, {source: 'b', target: 'z'}]
    },
    impactSummary: {
        sqlEvidence: [{nodeId: 'x', detail: {tables: {foo: []}}}, {
            nodeId: 'z',
            detail: {tables: {other: []}}
        }]
    },
    middleware: {evidence: [{nodeId: 'm', detail: {resourceType: 'JVM_CACHE', resourceName: 'cache'}}]}
};
const m = LiteFlowLink.build(r);
assert.equal(m.reverse('downstream:a').length, 2);
assert.equal(m.reverse('downstream:m').length, 2);
assert.equal(m.reverse('downstream:x').length, 0);
assert.deepEqual(m.targets.get('component:a')[0].resources, ['表：foo', 'JVM_CACHE：cache']);
assert.equal(LiteFlowLink.build({}).targets.size, 0);
console.log('link mapping tests passed');
assert.equal(LiteFlowLink.positionLabel('0/THEN:2'), '第3步');
assert.equal(LiteFlowLink.positionLabel('0/FOR:1/DO:0'), '计数循环 · 循环体');
const records = [{id: 'a', chainIds: ['other']}, {id: 'b', chainIds: ['c']}];
assert.equal(LiteFlowLink.rank(records, 'c')[0].id, 'b');
assert.equal(records[0].id, 'a');
