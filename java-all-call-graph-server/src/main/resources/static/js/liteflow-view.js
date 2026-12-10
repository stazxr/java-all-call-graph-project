/* Static EL semantics, separate from Java/resource dependency graph. */
(function (global) {
    'use strict';
    const arr = x => Array.isArray(x) ? x : [];
    const labels = {
        THEN: '顺序执行',
        WHEN: '并行编排',
        IF: '条件分支',
        SWITCH: '选择分支',
        FOR: '计数循环',
        WHILE: '条件循环',
        ITERATOR: '迭代循环',
        PRE: '前置',
        FINALLY: '最终处理',
        TO: '候选分支',
        DO: '循环体',
        BREAK: '退出条件',
        AND: '逻辑与',
        OR: '逻辑或',
        NOT: '逻辑非',
        id: '标识',
        tag: '标签'
    };
    const roles = {
        CONDITION: '条件',
        TRUE: '真分支',
        FALSE: '假分支',
        SELECTOR: '选择器',
        CANDIDATE: '候选',
        COUNT: '次数',
        ITERATOR: '迭代器',
        BODY: '循环体',
        BREAK_CONDITION: '退出条件'
    };

    function render(panel, result, links) {
        panel.replaceChildren();
        const tabs = document.getElementById && document.getElementById("lfTabs");
        const workspace = document.getElementById && document.getElementById("lfGraphWorkspace");

        function view(flow) {
            panel.hidden = !flow;
            if (workspace) workspace.hidden = flow;
            if (tabs) Array.from(tabs.children).forEach((b, i) => b.setAttribute("aria-pressed", String(i === Number(flow))));
        }

        if (tabs) {
            tabs.hidden = true;
            view(false);
        }
        panel.hidden = true;
        const lf = result && result.liteflow;
        if (!lf || typeof lf !== 'object' || result.liteflowEnabled === false || lf.status === 'DISABLED') return;
        const chains = arr(lf.orchestration).filter(c => c && typeof c.chainId === 'string');
        if (lf.orchestrationVersion !== 1 || !chains.length) return;
        if (tabs) {
            tabs.hidden = false;
            tabs.children[0].onclick = () => view(false);
            tabs.children[1].onclick = () => view(true);
            view(false);
        } else panel.hidden = false;
        const add = (parent, tag, text, cls) => {
            const e = document.createElement(tag);
            e.textContent = text == null ? '' : String(text);
            if (cls) e.className = cls;
            parent.append(e);
            return e;
        };
        const names = {
            PARTIAL: '部分解析',
            READY: '可用',
            DISABLED: '已禁用',
            MEMORY: '内存缓存',
            DATABASE: '持久化索引',
            BUILD: '重新构建',
            NONE: '无',
            FUSED: '融合血缘',
            NATIVE: '原生血缘',
            FALLBACK: '回退至原生血缘',
            PARSED: '解析成功',
            UNSUPPORTED: '暂不支持',
            AMBIGUOUS: '定义不唯一',
            INVALID: '配置无效',
            ERROR: '异常'
        };
        const display = v => v == null ? '—' : (Object.prototype.hasOwnProperty.call(names, v) ? names[v] : String(v));
        add(panel, 'h2', 'LiteFlow 流程分析');
        const status = add(panel, 'div', '', 'lf-status');
        for (const [label, key] of [['索引状态', 'status'], ['查询模式', 'queryMode'], ['索引来源', 'source']]) add(status, 'span', label + '：' + display(lf[key]));
        add(panel, 'p', '静态流程编排，不代表实际运行轨迹。', 'lf-note');
        const tech = add(panel, 'details', '');
        add(tech, 'summary', '索引技术详情');
        const techRow = add(tech, 'div', '', 'lf-tech-row');
        for (const [label, key] of [['版本', 'indexVersion'], ['记录数', 'rows'], ['索引耗时(ms)', 'indexMillis']]) add(techRow, 'p', label + '：' + display(lf[key]), 'lf-note');
        const meanings = {
            ROOT_ARG_UNRESOLVED: ['调用参数无法确定', '静态分析无法确定调用参数的值。'],
            CHAIN_ID_UNRESOLVED: ['流程名称无法确定', '静态分析无法确定调用的流程名称。'],
            CHAIN_NOT_FOUND: ['流程定义不存在', '索引中未找到对应的流程定义。'],
            CLASS_METADATA_MISSING: ['类信息缺失', '分析数据中缺少相关类信息。'],
            COMPONENT_ENTRY_NOT_FOUND: ['组件入口未找到', '未找到对应的组件入口方法。'],
            COMPONENT_TYPE_UNRESOLVED: ['组件类型无法确定', '无法确定组件类型或继承关系。']
        };
        for (const [label, key] of [['项目解析提示', 'projectDiagnostics'], ['当前分析提示', 'queryDiagnostics']]) {
            const values = arr(lf[key]);
            if (!values.length) {
                add(panel, 'p', label + '：无额外诊断', 'lf-note');
                continue;
            }
            const d = add(panel, 'details', '');
            add(d, 'summary', label + '（' + values.length + '条）');
            add(d, 'p', key === 'projectDiagnostics' ? '整个项目的解析提示，不一定影响当前方法。' : '当前查询产生的解析提示。', 'lf-note');
            const groups = new Map();
            for (const v of values) {
                const tail = String(v).split(' | ').pop().trim();
                const code = tail.split(':')[0].trim();
                const k = Object.prototype.hasOwnProperty.call(meanings, code) ? code : 'OTHER';
                groups.set(k, (groups.get(k) || 0) + 1);
            }
            for (const [k, n] of groups) {
                const m = meanings[k] || ['其他解析提示', '请查看原始技术诊断了解详情。'];
                const row = add(d, 'div', '', 'lf-diagnostic');
                add(row, 'strong', m[0] + '（' + n + '条）');
                add(row, 'p', m[1], 'lf-note');
            }
            const raw = add(d, 'details', '');
            add(raw, 'summary', '查看原始技术诊断');
            const ul = add(raw, 'ul', '');
            for (const v of values) add(ul, 'li', v, 'lf-note');
        }
        const chooser = add(panel, 'select', '');
        chooser.setAttribute('aria-label', '选择流程');
        for (let i = 0; i < chains.length; i++) {
            const o = add(chooser, 'option', chains[i].chainId + ' · ' + display(chains[i].status));
            o.value = String(i);
        }
        const body = add(panel, 'div', '', 'lf-chain');
        const history = [];
        let selectedPosition = null;
        if (links) links.openOccurrence = o => {
            const i = chains.findIndex(c => c.chainId === o.chainId);
            if (i < 0) return;
            history.length = 0;
            chooser.value = String(i);
            selectedPosition = o.position;
            view(true);
            show();
            const graph = body.querySelector('.lf-diagram, .lf-canvas');
            graph?.scrollIntoView({block: "start", behavior: "smooth"});
        };

        function show() {
            body.replaceChildren();
            const chain = chains[Number(chooser.value)] || chains[0];
            if (history.length) {
                const back = add(body, 'button', '返回上级流程');
                back.type = 'button';
                back.onclick = () => {
                    chooser.value = history.pop();
                    show();
                };
            }
            add(body, 'h3', chain.chainId);
            const raw = add(body, 'details', '');
            add(raw, 'summary', '流程表达式与来源');
            add(raw, 'pre', chain.expression || '');
            add(raw, 'p', chain.source || '', 'lf-note');
            if (chain.status !== 'PARSED' || !chain.root) {
                add(body, 'p', '无法展示：' + display(chain.status) + ' ' + (chain.diagnostic || ''));
                return;
            }
            if (global.LiteFlowDiagram && document.createElementNS) {
                const graph = add(body, 'div', '', 'lf-diagram');
                try {
                    global.LiteFlowDiagram.render(graph, chain.root, {
                        labels,
                        roles,
                        selectedPosition,
                        selectComponent: (n, detail) => links?.component(n, detail, view, chain.chainId),
                        openChain: target => {
                            const i = chains.findIndex(c => 'chain:' + c.chainId === target);
                            if (i >= 0) {
                                history.push(chooser.value);
                                selectedPosition = null;
                                chooser.value = String(i);
                                show();
                            }
                        }
                    });
                    return;
                } catch (e) {
                    graph.replaceChildren();
                    add(graph, 'p', '图形展示不可用，已切换为结构视图。', 'lf-note');
                }
            }
            let count = 0;

            function node(n, parent, depth, ordered) {
                if (!n || depth > 64 || ++count > 10000) return;
                const box = add(parent, 'div', '', 'lf-node' + (n.kind === 'OPERATOR' ? ' lf-op' : ''));
                const title = add(box, 'div', '', 'lf-node-title');
                if (ordered && Number.isInteger(n.order)) add(title, 'span', String(n.order + 1) + '. ', 'lf-order');
                add(title, 'strong', n.value);
                const meaning = n.kind === 'OPERATOR' ? (labels[n.value] || '操作符') : n.kind === 'LITERAL' ? '字面量' : ({
                    CHAIN_REF: '子流程',
                    COMPONENT_REF: '组件',
                    UNRESOLVED: '未解析引用'
                }[n.referenceKind] || n.kind);
                add(title, 'span', meaning + (n.role ? ' · ' + (roles[n.role] || n.role) : ''), 'lf-kind');
                if (n.position != null) title.setAttribute('title', String(n.position));
                if (n.referenceKind === 'CHAIN_REF') {
                    const i = chains.findIndex(c => 'chain:' + c.chainId === n.target);
                    if (i >= 0) {
                        const b = add(title, 'button', '查看子流程');
                        b.type = 'button';
                        b.onclick = () => {
                            history.push(chooser.value);
                            selectedPosition = null;
                            chooser.value = String(i);
                            show();
                        };
                    }
                }
                const children = arr(n.children);
                if (!children.length) return;
                const group = add(box, 'div', '', 'lf-children ' + (n.value === 'WHEN' ? 'lf-parallel' : 'lf-vertical'));
                children.forEach((c, i) => {
                    if (n.value === 'THEN' && i > 0 && c.kind !== 'LITERAL' && !['id', 'tag', 'PRE', 'FINALLY'].includes(c.value) && !['PRE', 'FINALLY'].includes(children[i - 1].value)) add(group, 'div', '↓', 'lf-arrow');
                    node(c, group, depth + 1, n.value === 'THEN');
                });
            }

            const canvas = add(body, 'div', '', 'lf-canvas');
            const tree = add(canvas, 'div', '', 'lf-tree');
            node(chain.root, tree, 0, false);
            if (count > 10000) add(body, 'p', '展示节点达到上限。');
        }

        chooser.onchange = () => {
            history.length = 0;
            selectedPosition = null;
            show();
        };
        show();
    }

    global.LiteFlowView = {render};
})(typeof window === 'undefined' ? globalThis : window);
