(function (g) {
    'use strict';
    const arr = x => Array.isArray(x) ? x : [];

    function build(r) {
        const occurrences = [], chains = arr(r?.liteflow?.orchestration);
        for (const c of chains) {
            if (c.status !== 'PARSED') continue;
            const stack = [c.root];
            while (stack.length) {
                const n = stack.pop();
                if (!n) continue;
                if (n.referenceKind === 'COMPONENT_REF' && typeof n.target === 'string') occurrences.push({
                    chainId: c.chainId,
                    position: n.position,
                    target: n.target
                });
                stack.push(...arr(n.children).slice().reverse());
            }
        }
        const targets = new Map();
        for (const side of ['upstream', 'downstream']) {
            const graph = r?.[side], nodes = new Map(arr(graph?.nodes).map(n => [n.id, n])), adj = new Map();
            for (const e of arr(graph?.edges)) {
                if (!adj.has(e.source)) adj.set(e.source, []);
                adj.get(e.source).push(e);
            }
            for (const n of nodes.values()) {
                if (!n.frameworkNode || !occurrences.some(o => o.target === n.method)) continue;
                const entries = arr(adj.get(n.id)).filter(e => e.frameworkKind === 'COMPONENT_METHOD').map(e => nodes.get(e.target)).filter(Boolean);
                const seen = new Set(entries.map(e => e.id)), q = [...seen];
                for (let i = 0; i < q.length; i++) for (const e of arr(adj.get(q[i]))) {
                    const next = nodes.get(e.target);
                    if (!next || next.frameworkNode || e.frameworkBoundary || seen.has(next.id)) continue;
                    seen.add(next.id);
                    q.push(next.id);
                }
                const resources = [];
                if (side === 'downstream') {
                    for (const ev of arr(r.impactSummary?.sqlEvidence)) if (seen.has(ev.nodeId)) {
                        for (const t of Object.keys(ev.detail?.tables || {})) resources.push('表：' + t);
                        for (const p of arr(ev.detail?.procedures)) resources.push('存储过程：' + p);
                    }
                    for (const item of arr((r.middleware || r.impactSummary?.middleware)?.evidence)) if (seen.has(item.nodeId)) {
                        const e = item.detail || item;
                        resources.push((e.resourceType || '中间件') + '：' + (e.resourceName || '名称未解析'));
                    }
                }
                const chainIds = arr(graph?.edges).filter(e => e.target === n.id).map(e => nodes.get(e.source)?.method).filter(m => typeof m === 'string' && m.startsWith('chain:')).map(m => m.slice(6));
                const rec = {
                    chainIds,
                    id: n.level === 0 ? 'root' : side + ':' + n.id,
                    entries: entries.map(e => ({id: e.level === 0 ? 'root' : side + ':' + e.id, method: e.method})),
                    resources: [...new Set(resources)]
                };
                if (!targets.has(n.method)) targets.set(n.method, []);
                targets.get(n.method).push(rec);
            }
        }
        return {
            occurrences, targets, reverse(id) {
                return occurrences.filter(o => arr(targets.get(o.target)).some(t => t.id === id || t.entries.some(e => e.id === id)));
            }
        };
    }

    function rank(records, chainId) {
        return [...records].sort((a, b) => Number(b.chainIds.includes(chainId)) - Number(a.chainIds.includes(chainId)));
    }

    function positionLabel(position) {
        const labels = {
            THEN: '第%s步',
            WHEN: '并行分支%s',
            FOR: '计数循环',
            WHILE: '条件循环',
            ITERATOR: '迭代循环',
            DO: '循环体',
            IF: '条件分支%s',
            TO: '候选%s',
            BREAK: '退出条件'
        };
        return String(position).split('/').slice(1).map(part => {
            const [op, i] = part.split(':');
            return (labels[op] || op + ' %s').replace('%s', String(Number(i) + 1));
        }).join(' · ') || '根节点';
    }

    g.LiteFlowLink = {build, rank, positionLabel};
})(typeof window === 'undefined' ? globalThis : window);
