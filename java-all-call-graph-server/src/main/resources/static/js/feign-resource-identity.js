(function (root, factory) {
    const api = factory();
    if (typeof module === 'object' && module.exports) module.exports = api;
    else root.FeignResourceIdentity = api;
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
    'use strict';
    const text = v => typeof v === 'string' && !/\$\{|#\{/.test(v);

    function identity(ev) {
        const fm = ev.feignMetadata || {}, e = fm.enterprise || {};
        const verbs = fm.httpMethods, paths = e.resolvedPaths;
        if (ev.resourceResolveStatus !== 'RESOLVED' || !text(ev.resourceName) || !ev.resourceName ||
            !text(e.resolvedUrl) || !Array.isArray(verbs) || !verbs.length ||
            !verbs.every(v => text(v) && v.length) || !Array.isArray(paths) || !paths.length || !paths.every(text) ||
            (ev.warnings || []).some(w => w !== 'EXPLICIT_URL_TARGET')) return null;
        // Preserve the entire mapping set; do not infer a verb/path cross product.
        const methods = [...new Set(verbs)].sort(), routes = [...new Set(paths)].sort();
        return JSON.stringify([ev.resourceName, e.resolvedUrl, methods, routes,
            e.entryType || '', e.targetServiceCode || '', e.targetApiCode || '']);
    }

    function key(ev, index) {
        const id = identity(ev);
        return id === null ? 'unresolved:' + index : 'resolved:' + id;
    }

    function label(ev) {
        const fm = ev.feignMetadata || {}, e = fm.enterprise || {};
        return [ev.resourceName || '资源名称未解析', (fm.httpMethods || []).join('/'),
            (e.resolvedPaths || fm.paths || []).join(' / ')].filter(Boolean).join(' · ');
    }

    return {identity, key, label};
});
