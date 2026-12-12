(function (root, factory) {
    const api = factory();
    if (typeof module === 'object' && module.exports) module.exports = api;
    else root.LineageGraphIndex = api;
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
    function build(edges, source, target) {
        const forward = new Map(), reverse = new Map();

        function add(map, key, edge, next) {
            if (!map.has(key)) map.set(key, []);
            map.get(key).push({edge, next});
        }

        for (const edge of edges) {
            const a = source(edge), b = target(edge);
            add(forward, a, edge, b);
            add(reverse, b, edge, a);
        }
        return {forward, reverse};
    }

    function walk(index, starts, stop, visit, edgeVisit) {
        const seen = new Set(starts), queue = [...seen];
        for (let i = 0; i < queue.length; i++) {
            const id = queue[i];
            visit(id);
            if (stop(id)) continue;
            for (const {edge, next} of index.get(id) || []) {
                if (edgeVisit) edgeVisit(edge);
                if (!seen.has(next)) {
                    seen.add(next);
                    queue.push(next);
                }
            }
        }
    }

    return {build, walk};
});
