const assert = require('node:assert/strict');
const {key, identity, label} = require('../src/main/resources/static/js/feign-resource-identity.js');

function ev(service = 'user', verb = 'GET', path = '/user', url = '') {
    return {
        resourceType: 'FEIGN',
        resourceName: service,
        resourceResolveStatus: 'RESOLVED',
        warnings: [],
        feignMetadata: {httpMethods: [verb], enterprise: {resolvedUrl: url, resolvedPaths: [path]}},
        evidence: {callId: 1}
    };
}

const a = ev(), b = ev();
b.evidence.callId = 2;
assert.equal(key(a, 0), key(b, 1));
for (const x of [ev('other'), ev('user', 'POST'), ev('user', 'GET', '/other'), ev('user', 'GET', '/user', 'https://other')]) assert.notEqual(identity(a), identity(x));
const u = ev();
u.warnings = ['PATH_UNRESOLVED'];
assert.equal(identity(u), null);
assert.notEqual(key(u, 0), key(u, 1));
const g = ev();
g.feignMetadata.enterprise.targetApiCode = 'other';
assert.notEqual(identity(a), identity(g));
const m = ev();
m.feignMetadata.httpMethods = ['POST', 'GET'];
const n = ev();
n.feignMetadata.httpMethods = ['GET', 'POST'];
assert.equal(identity(m), identity(n));
assert.equal(new Set([a, b, u, u].map(key)).size, 3);
assert.equal(label(a), 'user · GET · /user');
console.log('Feign identity PASS');
// Execute the actual page's middleware graph construction with two anchors.
const fs = require('node:fs'), vm = require('node:vm');
const html = fs.readFileSync(require('node:path').join(__dirname, '../src/main/resources/static/lineage-visual.html'), 'utf8');
const block = html.slice(html.indexOf('        const middleware = r.middleware || r.impactSummary?.middleware || {};'), html.indexOf('        edges = prune(nodes, edges, root);'));
assert.ok(block.includes('FeignResourceIdentity.key'));
const nodes = new Map([['downstream:1', {id: 'downstream:1'}], ['downstream:2', {id: 'downstream:2'}]]), edges = [];
vm.runInNewContext(block, {
    r: {
        middleware: {
            evidence: [{nodeId: 1, detail: a}, {nodeId: 1, detail: b}, {
                nodeId: 2,
                detail: a
            }, {nodeId: 2, detail: ev('user', 'POST')}]
        }
    },
    nodes,
    edges,
    max: 3,
    root: 'root',
    FeignResourceIdentity: require('../src/main/resources/static/js/feign-resource-identity.js')
});
const resources = [...nodes.values()].filter(n => n.resource);
assert.equal(resources.length, 2);
assert.equal(resources[0].details.length, 3);
assert.equal(edges.length, 3);
console.log('Feign page graph grouping PASS');
