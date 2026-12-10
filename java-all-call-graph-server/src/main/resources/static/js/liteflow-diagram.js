/* Static orchestration layout; coordinates are independent of page density. */
(function (g) {
    'use strict';
    const a = x => Array.isArray(x) ? x : [], gap = 44, pad = 24;

    function layout(root) {
        let count = 0;
        const nodes = [], edges = [], frames = [];

        function build(n, depth) {
            if (!n || depth > 64 || ++count > 10000) throw Error('编排超过展示上限');
            const op = n.kind === 'OPERATOR', children = a(n.children),
                meta = children.filter(c => ['id', 'tag'].includes(c.value) && c.kind === 'OPERATOR'),
                core = children.filter(c => !meta.includes(c));
            const label = String(n.value ?? ''), w = Math.max(148, Math.min(420, label.length * 9 + 36)), h = 54;
            const head = {x: 0, y: 0, w, h, n, meta};
            if (!op || !core.length) return {
                w,
                h,
                nodes: [head],
                edges: [],
                frames: [],
                entry: [w / 2, 0],
                exit: [w / 2, h]
            };
            const parts = core.map(c => build(c, depth + 1));
            if (['FOR', 'WHILE', 'ITERATOR'].includes(label) && core.length >= 2 && core[1].value === 'DO' && (core.length === 2 || (core.length === 3 && core[2].value === 'BREAK'))) {
                const width = Math.max(w, ...parts.map(p => p.w), 180) + 220, cx = width / 2, left = 24,
                    right = width - 24;
                const out = {
                    w: width,
                    h: 0,
                    nodes: [{...head, x: cx - w / 2, y: pad}],
                    edges: [],
                    frames: [],
                    entry: [cx, pad],
                    exit: null
                };
                const edge = (from, to, note = '', via = [], arrow = true, labelAt) => out.edges.push({
                    from,
                    to,
                    note,
                    via,
                    arrow,
                    labelAt
                });
                const add = (p, y) => {
                    const x = cx - p.w / 2, shift = q => [q[0] + x, q[1] + y];
                    out.nodes.push(...p.nodes.map(v => ({...v, x: v.x + x, y: v.y + y})));
                    out.frames.push(...p.frames.map(v => ({...v, x: v.x + x, y: v.y + y})));
                    out.edges.push(...p.edges.map(e => ({
                        ...e,
                        from: shift(e.from),
                        to: shift(e.to),
                        via: e.via?.map(shift),
                        labelAt: e.labelAt ? shift(e.labelAt) : undefined
                    })));
                    return {entry: shift(p.entry), exit: shift(p.exit)};
                };
                const aux = (value, y, decision = false) => {
                    const b = {
                        x: cx - 84,
                        y,
                        w: 168,
                        h: decision ? 72 : 36,
                        n: {kind: 'AUX', value, children: []},
                        meta: [],
                        decision
                    };
                    out.nodes.push(b);
                    return b;
                };
                const init = add(parts[0], pad + h + gap);
                edge([cx, pad + h], init.entry, label === 'FOR' ? '次数' : label === 'ITERATOR' ? '迭代器' : '条件', [], true);
                let check, checkIn, checkOut, checkRight, checkLeft;
                if (label === 'WHILE') {
                    checkIn = init.entry;
                    checkOut = init.exit;
                    checkRight = [cx + parts[0].w / 2, init.entry[1] + parts[0].h / 2];
                    checkLeft = [cx - parts[0].w / 2, checkRight[1]];
                } else {
                    check = aux(label === 'FOR' ? '还有剩余次数？' : '还有下一元素？', init.exit[1] + gap, true);
                    checkIn = [cx, check.y];
                    checkOut = [cx, check.y + check.h];
                    checkRight = [cx + 84, check.y + 36];
                    checkLeft = [cx - 84, check.y + 36];
                    edge(init.exit, checkIn);
                }
                const body = add(parts[1], checkOut[1] + gap);
                edge(checkOut, body.entry, label === 'WHILE' ? '真：继续' : '是：继续');
                let tail = body.exit, breakRight = null;
                if (parts[2]) {
                    const br = add(parts[2], tail[1] + gap);
                    edge(tail, br.entry);
                    const decision = aux('退出条件成立？', br.exit[1] + gap, true);
                    edge(br.exit, [cx, decision.y]);
                    tail = [cx, decision.y + decision.h];
                    breakRight = [cx + 84, decision.y + 36];
                }
                const backY = tail[1] + 32, exitY = backY + 52, end = aux('退出循环', exitY);
                edge(tail, checkLeft, parts[2] ? '假：下一轮' : '下一轮', [[cx, backY], [left, backY], [left, checkLeft[1]]], true, [cx - 50, backY - 10]);
                edge(checkRight, [cx + 84, exitY + 18], label === 'WHILE' ? '假：退出' : '否：退出', [[right, checkRight[1]], [right, exitY + 18]], true, [right - 38, checkRight[1] - 12]);
                if (breakRight) edge(breakRight, [cx + 84, exitY + 18], '真：退出', [[right - 16, breakRight[1]], [right - 16, exitY + 18]], true, [right - 46, breakRight[1] - 12]);
                out.h = end.y + end.h + pad;
                out.exit = [cx, end.y + end.h];
                out.frames.unshift({x: 0, y: 0, w: width, h: out.h, label, loop: true});
                return out;
            }
            const parallel = ['WHEN', 'TO', 'IF', 'AND', 'OR'].includes(label), conditional = label === 'IF';
            const rows = parallel ? (conditional ? [parts.slice(0, 1), parts.slice(1)] : [parts]) : parts.map(p => [p]);
            const loop = ['FOR', 'WHILE', 'ITERATOR'].includes(label);
            const width = (loop ? 100 : 0) + Math.max(w, ...rows.map(r => r.reduce((s, p) => s + p.w, 0) + gap * Math.max(0, r.length - 1))) + pad * 2;
            const out = {
                w: width,
                h: 0,
                nodes: [{...head, x: (width - w) / 2, y: pad}],
                edges: [],
                frames: [],
                entry: [width / 2, pad],
                exit: null
            };
            let y = pad + h + gap, prev = [width / 2, pad + h];

            function line(from, to, label = '', arrow = true) {
                out.edges.push({from, to, label, arrow});
            }

            for (const row of rows) {
                if (!row.length) continue;
                const rw = row.reduce((s, p) => s + p.w, 0) + gap * (row.length - 1),
                    rh = Math.max(...row.map(p => p.h));
                let x = (width - rw) / 2;
                const exits = [];
                for (const p of row) {
                    const shift = q => [q[0] + x, q[1] + y];
                    out.nodes.push(...p.nodes.map(v => ({...v, x: v.x + x, y: v.y + y})));
                    out.frames.push(...p.frames.map(v => ({...v, x: v.x + x, y: v.y + y})));
                    out.edges.push(...p.edges.map(e => ({
                        ...e,
                        from: shift(e.from),
                        to: shift(e.to),
                        via: e.via?.map(shift),
                        labelAt: e.labelAt ? shift(e.labelAt) : undefined
                    })));
                    const role = p.nodes[0].n.role;
                    line(prev, shift(p.entry), loop && p.nodes[0].n.value === 'DO' ? (label === 'WHILE' ? 'TRUE' : '继续') : role || '', label === 'THEN' || label === 'WHEN' || label === 'IF' || label === 'TO');
                    exits.push(shift(p.exit));
                    x += p.w + gap;
                }
                y += rh;
                if (row.length > 1) {
                    const join = [width / 2, y + gap / 2];
                    exits.forEach(e => line(e, join, '', false));
                    prev = join;
                    y += gap / 2;
                } else prev = exits[0];
                y += gap;
            }
            out.h = y - gap + pad;
            out.exit = prev;
            out.frames.unshift({
                x: 0,
                y: 0,
                w: width,
                h: out.h,
                label,
                loop: ['FOR', 'WHILE', 'ITERATOR'].includes(label)
            });
            return out;
        }

        return build(root, 0);
    }

    function render(host, root, options = {}) {
        const model = layout(root), ns = 'http://www.w3.org/2000/svg';
        const el = (tag, attrs = {}, text) => {
            const e = document.createElementNS(ns, tag);
            Object.entries(attrs).forEach(([k, v]) => e.setAttribute(k, String(v)));
            if (text != null) e.textContent = text;
            return e;
        };
        const toolbar = document.createElement('div');
        toolbar.className = 'lf-diagram-tools';
        host.append(toolbar);
        const viewport = document.createElement('div');
        viewport.className = 'lf-diagram-viewport';
        host.append(viewport);
        const svg = el('svg', {
            viewBox: `-16 -16 ${model.w + 32} ${model.h + 32}`,
            role: 'img',
            'aria-label': '静态流程编排图'
        });
        viewport.append(svg);
        let scale = 1, selectedGroup = null;

        function resize() {
            svg.style.marginLeft = 'auto';
            svg.style.marginRight = 'auto';
            svg.setAttribute('width', Math.round((model.w + 32) * scale));
            svg.setAttribute('height', Math.round((model.h + 32) * scale));
        }

        function fit() {
            if (!viewport.clientWidth || !viewport.clientHeight) return;
            scale = Math.max(.15, Math.min(1, (viewport.clientWidth - 24) / (model.w + 32), (viewport.clientHeight - 24) / (model.h + 32)));
            resize();
            viewport.scrollLeft = 0;
            viewport.scrollTop = 0;
        }

        function button(t, fn) {
            const b = document.createElement('button');
            b.type = 'button';
            b.textContent = t;
            b.onclick = fn;
            toolbar.append(b);
        }

        button('−', () => {
            scale = Math.max(.15, scale / 1.2);
            resize();
        });
        button('+', () => {
            scale = Math.min(3, scale * 1.2);
            resize();
        });
        button('原始比例', () => {
            scale = 1;
            resize();
        });
        button('适应画布', fit);
        button('全屏', () => {
            if (document.fullscreenElement) {
                document.exitFullscreen?.();
            } else host.requestFullscreen?.()?.catch(() => {
            });
        });

        function exportSvg(png) {
            const clone = svg.cloneNode(true);
            clone.setAttribute('xmlns', ns);
            clone.setAttribute('width', model.w + 32);
            clone.setAttribute('height', model.h + 32);
            const data = new XMLSerializer().serializeToString(clone);
            const url = URL.createObjectURL(new Blob([data], {type: 'image/svg+xml;charset=utf-8'}));

            function save(u, ext) {
                const link = document.createElement('a');
                link.href = u;
                link.download = 'liteflow.' + ext;
                link.click();
            }

            if (!png) {
                save(url, 'svg');
                setTimeout(() => URL.revokeObjectURL(url), 1000);
                return;
            }
            const img = new Image();
            img.onload = () => {
                try {
                    const c = document.createElement('canvas');
                    c.width = model.w + 32;
                    c.height = model.h + 32;
                    if (c.width * c.height > 16000000) throw Error('图形过大，请使用SVG');
                    const ctx = c.getContext('2d');
                    ctx.fillStyle = '#fff';
                    ctx.fillRect(0, 0, c.width, c.height);
                    ctx.drawImage(img, 0, 0);
                    c.toBlob(b => {
                        if (!b) {
                            alert('PNG导出失败');
                            return;
                        }
                        const u = URL.createObjectURL(b);
                        save(u, 'png');
                        setTimeout(() => URL.revokeObjectURL(u), 1000);
                    });
                } catch (e) {
                    alert(e.message);
                } finally {
                    URL.revokeObjectURL(url);
                }
            };
            img.onerror = () => {
                URL.revokeObjectURL(url);
                alert('PNG导出失败');
            };
            img.src = url;
        }

        button('保存 SVG', () => exportSvg(false));
        button('保存 PNG', () => exportSvg(true));
        const detail = document.createElement('div');
        detail.className = 'lf-node-detail';
        detail.textContent = '点击节点查看属性';
        host.append(detail);
        const legend = document.createElement('div');
        legend.className = 'lf-note';
        legend.textContent = '蓝色：编排操作符 · 白色：组件或字面量 · 紫色：子流程 · 虚线：结构关联 · 箭头：静态控制方向 · 菱形：辅助循环判断（非组件）';
        host.append(legend);
        const id = 'lf-arrow-' + (++render.serial);
        const defs = el('defs'),
            marker = el('marker', {id, markerWidth: 8, markerHeight: 8, refX: 7, refY: 4, orient: 'auto'});
        marker.append(el('path', {d: 'M0 0 L8 4 L0 8 Z', fill: '#6887a8'}));
        defs.append(marker);
        svg.append(defs);
        for (const f of model.frames) svg.append(el('rect', {
            x: f.x,
            y: f.y,
            width: f.w,
            height: f.h,
            rx: 10,
            fill: f.loop ? '#edf8f5' : '#ffffff',
            'fill-opacity': .55,
            stroke: f.loop ? '#65aaa5' : '#bdcddd',
            'stroke-dasharray': '5 4'
        }));
        const labels = [];
        for (const e of model.edges) {
            const [x, y] = e.from, [u, v] = e.to, m = (y + v) / 2;
            svg.append(el('path', {
                d: e.via?.length ? `M${x} ${y} ` + e.via.map(p => `L${p[0]} ${p[1]}`).join(" ") + ` L${u} ${v}` : `M${x} ${y} V${m} H${u} V${v}`,
                fill: 'none',
                stroke: '#6887a8',
                'stroke-width': 1.5, ...(e.arrow ? {'marker-end': `url(#${id})`} : {'stroke-dasharray': '4 3'})
            }));
            const text = e.note || options.roles?.[e.label] || e.label;
            if (text) labels.push({text, at: e.labelAt || [(x + u) / 2 + 12, m]});
        }
        for (const b of model.nodes) {
            const n = b.n, group = el('g', {transform: `translate(${b.x} ${b.y})`});
            const sub = n.referenceKind === 'CHAIN_REF';
            group.append(b.decision ? el('path', {
                d: `M${b.w / 2} 0 L${b.w} ${b.h / 2} L${b.w / 2} ${b.h} L0 ${b.h / 2} Z`,
                fill: '#fff4df',
                stroke: '#c8a466'
            }) : el('rect', {
                width: b.w,
                height: b.h,
                rx: 7,
                fill: n.kind === 'AUX' ? '#edf8f5' : n.kind === 'OPERATOR' ? '#eaf1f9' : sub ? '#f0eafd' : '#fff',
                stroke: sub ? '#987bc4' : '#9bb8da'
            }));
            const name = String(n.value ?? '');
            group.append(el('text', {
                x: b.w / 2,
                y: b.decision ? 32 : n.kind === 'AUX' ? 22 : 21,
                'text-anchor': 'middle',
                'font-size': 13,
                'font-weight': 600,
                fill: '#24364b'
            }, name.length > 42 ? name.slice(0, 39) + '…' : name));
            const desc = n.kind === 'AUX' ? (b.decision ? '循环控制' : '') : n.kind === 'OPERATOR' ? (options.labels?.[name] || '操作符') : n.kind === 'LITERAL' ? '字面量' : sub ? '子流程' : n.referenceKind === 'UNRESOLVED' ? '未解析引用' : '组件';
            group.append(el('text', {
                x: b.w / 2,
                y: b.decision ? 48 : 40,
                'text-anchor': 'middle',
                'font-size': 11,
                fill: '#53677e'
            }, desc));
            group.append(el('title', {}, [name, n.position, ...b.meta.map(m => m.value + ': ' + a(m.children).map(c => c.value).join(','))].filter(Boolean).join('\n')));
            if (n.kind !== 'AUX') {
                group.setAttribute('tabindex', '0');
                group.setAttribute('role', 'button');
                group.style.cursor = 'pointer';
                group.onclick = () => {
                    detail.textContent = [name, n.position, n.role, n.target, ...b.meta.map(m => m.value + ': ' + a(m.children).map(c => c.value).join(','))].filter(Boolean).join(' | ');
                    if (sub) options.openChain?.(n.target); else if (n.referenceKind === 'COMPONENT_REF') options.selectComponent?.(n, detail);
                };
                group.onkeydown = e => {
                    if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        group.onclick();
                    }
                };
            }
            if (options.selectedPosition != null && n.position === options.selectedPosition) {
                selectedGroup = group;
                group.firstChild.setAttribute('stroke', '#d97706');
                group.firstChild.setAttribute('stroke-width', '3');
            }
            svg.append(group);
        }
        // Labels are painted last, with an opaque backing and bounded placement.
        const occupied = model.nodes.map(b => ({x: b.x - 3, y: b.y - 3, w: b.w + 6, h: b.h + 6}));
        const layer = el('g', {'pointer-events': 'none', 'aria-hidden': 'true'});
        for (const l of labels) {
            const w = Array.from(l.text).length * 12 + 10, h = 18;
            const [ax, ay] = l.at;
            const candidates = [];
            for (const dy of [0, -20, 20, -40, 40, -60, 60]) for (const dx of [0, 24, -24, 60, -60, 100, -100]) {
                const x = Math.max(0, Math.min(model.w - w, ax + dx - w / 2)),
                    y = Math.max(0, Math.min(model.h - h, ay + dy - h / 2));
                candidates.push({x, y, w, h});
            }
            const overlap = (a, b) => a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y;
            const r = candidates.find(c => !occupied.some(b => overlap(c, b))) || candidates[0];
            occupied.push(r);
            layer.append(el('rect', {x: r.x, y: r.y, width: w, height: h, rx: 3, fill: '#fff', 'fill-opacity': .96}));
            layer.append(el('text', {
                x: r.x + w / 2,
                y: r.y + 13,
                'text-anchor': 'middle',
                'font-size': 11,
                fill: '#40566d'
            }, l.text));
        }
        svg.append(layer);
        let drag = null;
        viewport.onpointerdown = e => {
            if (e.button !== 0 || e.target.closest?.('[role=button]')) return;
            drag = [e.clientX, e.clientY, viewport.scrollLeft, viewport.scrollTop];
            viewport.setPointerCapture(e.pointerId);
        };
        viewport.onpointermove = e => {
            if (drag) {
                viewport.scrollLeft = drag[2] + drag[0] - e.clientX;
                viewport.scrollTop = drag[3] + drag[1] - e.clientY;
            }
        };
        viewport.onpointerup = viewport.onpointercancel = viewport.onlostpointercapture = () => {
            drag = null;
        };
        resize();
        fit();
        if (selectedGroup) {
            selectedGroup.onclick?.();
            const a = selectedGroup.getBoundingClientRect(), v = viewport.getBoundingClientRect();
            viewport.scrollLeft += (a.left + a.width / 2) - (v.left + v.width / 2);
            viewport.scrollTop += (a.top + a.height / 2) - (v.top + v.height / 2);
        }
        return model;
    }

    render.serial = 0;
    g.LiteFlowDiagram = {layout, render};
})(typeof window === 'undefined' ? globalThis : window);
