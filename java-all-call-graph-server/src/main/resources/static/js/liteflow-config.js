'use strict';
window.mountLiteFlowSettings = function (root, id) {
    const $ = id => root.querySelector('#' + id);
    root.innerHTML = "<div class=\"lf-settings\"><div class=\"lf-statusbar\"><div id=\"message\" role=\"status\">正在读取配置…</div><button id=\"reload\" type=\"button\">重新读取</button></div><div id=\"lfDetection\" class=\"lf-detection\" role=\"status\">正在检测 LiteFlow 依赖…</div><fieldset id=\"editor\" disabled><section><h2>基本配置</h2><label><input type=\"checkbox\" id=\"enabled\"> 启用 LiteFlow 血缘分析</label><p>关闭后保留规则，查询使用原生血缘。内置 FlowExecutor.execute2Resp 及标准组件入口无需重复配置。</p></section><div id=\"lfRules\"><section><h2>自定义流程执行入口</h2><p>仅在业务封装 LiteFlow 执行入口时添加规则。参数位置从 1 开始；签名用于区分重载。</p><div class=\"scroll\"><table><thead><tr><th>完整类名</th><th>方法名</th><th>完整签名（可选）</th><th>流程参数位置</th><th></th></tr></thead><tbody id=\"executionRules\"></tbody></table></div><button id=\"addEntry\">+ 添加入口规则</button></section><section><h2>自定义组件入口</h2><p>仅在使用自定义业务组件基类时添加规则；标准组件无需配置。</p><div class=\"scroll\"><table><thead><tr><th>完整基类名</th><th>入口方法签名</th><th></th></tr></thead><tbody id=\"componentRules\"></tbody></table></div><button id=\"addComponent\">+ 添加组件规则</button></section></div><section><h2>高级配置</h2><details><summary>查看或修复原始 JSON</summary><p>原始编辑模式与表单模式互斥；切换前请确认内容。</p><textarea id=\"raw\" spellcheck=\"false\"></textarea><div class=\"actions\"><button id=\"rawMode\">使用 JSON 编辑</button><button id=\"formMode\">从 JSON 返回表单</button></div></details></section><section class=\"actions lf-save\"><button class=\"primary\" id=\"save\">保存 LiteFlow 配置</button><span>独立保存，不影响其他项目参数。保存后下次查询按新配置自动选择索引，无需重新静态分析。</span></section></fieldset></div>";
    const api = '/api/v1/lineage-visual/liteflow-config?projectId=' + encodeURIComponent(id || '');
    const schemas = {
        executionRules: ['owner', 'method', 'signature', 'chainIdArg'],
        componentRules: ['baseClass', 'entryMethod']
    };
    const hints = {
        owner: ['完整类名', '例如 com.example.flow.BaseFlowController', '封装 LiteFlow 执行方法的类，包含包名'],
        method: ['方法名', '例如 execute', '仅填写方法名，不含括号'],
        signature: ['完整签名（可选）', '用于区分重载', '按工具识别的完整方法签名填写；无重载可留空'],
        chainIdArg: ['流程参数位置', '1', 'Chain ID 所在参数位置，从 1 开始'],
        baseClass: ['完整基类名', '例如 com.example.flow.AbstractBusinessAction', '业务组件共同继承的基类，包含包名'],
        entryMethod: ['入口方法签名', '例如 execute()', '方法名及参数类型，例如 execute()']
    };
    for (const [kind, keys] of Object.entries(schemas)) {
        const heads = $(kind).closest('table').querySelectorAll('th');
        keys.forEach((key, i) => {
            const h = hints[key];
            heads[i].textContent = h[0] + (key === 'signature' ? '' : ' *');
            const small = document.createElement('small');
            small.textContent = h[2];
            heads[i].append(small);
        });
    }

    function emptyState(kind) {
        const body = $(kind);
        body.querySelectorAll('.lf-empty').forEach(e => e.remove());
        if (!body.rows.length) {
            const tr = body.insertRow();
            tr.className = 'lf-empty';
            const td = tr.insertCell();
            td.colSpan = schemas[kind].length + 1;
            td.textContent = '暂无自定义规则，按需添加。';
        }
    }

    let original = null, rawMode = false, dirty = false, busy = false, editable = false;
    const msg = t => {
        $('message').textContent = t;
    };

    function refresh() {
        $('lfRules').hidden = rawMode || !$('enabled').checked;
        $('save').disabled = !dirty || busy || !editable;
        $('save').textContent = dirty ? '保存 LiteFlow 配置（未保存）' : '保存 LiteFlow 配置';
    }

    function changed() {
        dirty = true;
        refresh();
    }

    function mode(raw) {
        rawMode = raw;
        for (const k of ['enabled', 'addEntry', 'addComponent']) $(k).disabled = raw;
        for (const k of Object.keys(schemas)) $(k).querySelectorAll('input,button').forEach(e => e.disabled = raw);
        $('raw').readOnly = !raw;
        $('rawMode').disabled = raw;
        $('formMode').disabled = !raw;
        refresh();
    }

    function row(kind, data = {}) {
        const tr = document.createElement('tr');
        for (const key of schemas[kind]) {
            const td = tr.insertCell(), inp = document.createElement('input');
            inp.dataset.key = key;
            inp.setAttribute('aria-label', hints[key][0]);
            inp.placeholder = hints[key][1];
            inp.required = key !== 'signature';
            inp.addEventListener('input', () => inp.title = inp.value);
            inp.value = data[key] ?? (key === 'chainIdArg' ? 1 : '');
            if (key === 'chainIdArg') {
                inp.type = 'number';
                inp.min = '1';
                inp.step = '1';
            }
            inp.title = inp.value;
            td.append(inp);
        }
        const b = document.createElement('button');
        b.textContent = '删除';
        b.onclick = () => {
            tr.remove();
            emptyState(kind);
            changed();
        };
        tr.insertCell().append(b);
        $(kind).querySelectorAll('.lf-empty').forEach(e => e.remove());
        $(kind).append(tr);
    }

    function form(obj) {
        if (!obj || typeof obj !== 'object' || Array.isArray(obj) || !([1, '1'].includes(obj.version)) || Object.keys(obj).some(k => !['version', 'enabled', ...Object.keys(schemas)].includes(k)) || (obj.enabled !== undefined && typeof obj.enabled !== 'boolean')) throw Error('请在 JSON 模式修复配置');
        for (const k of Object.keys(schemas)) {
            if (obj[k] !== undefined && (!Array.isArray(obj[k]) || obj[k].some(r => !r || typeof r !== 'object' || Array.isArray(r) || Object.keys(r).some(x => !schemas[k].includes(x))))) throw Error('规则格式无效');
        }
        $('enabled').checked = obj.enabled === true;
        for (const k of Object.keys(schemas)) {
            $(k).replaceChildren();
            (obj[k] || []).forEach(r => row(k, r));
            emptyState(k);
        }
        mode(false);
    }

    function content() {
        if (rawMode) return $('raw').value;
        const obj = {version: 1, enabled: $('enabled').checked};
        for (const k of Object.keys(schemas)) {
            obj[k] = Array.from($(k).rows).filter(tr => !tr.classList.contains('lf-empty')).map(tr => {
                const r = {};
                tr.querySelectorAll('input').forEach(i => {
                    const key = i.dataset.key, v = i.value.trim();
                    if (key === 'signature' && !v) return;
                    if (!v) {
                        if (!$('lfRules').hidden) i.focus();
                        throw Error(hints[key][0] + '不能为空');
                    }
                    if (key === 'chainIdArg') {
                        if (!/^\d+$/.test(v) || !Number.isSafeInteger(Number(v)) || Number(v) < 1) {
                            if (!$('lfRules').hidden) i.focus();
                            throw Error('流程参数位置必须为正整数');
                        }
                        r[key] = Number(v);
                    } else r[key] = v;
                });
                return r;
            });
        }
        return JSON.stringify(obj, null, 2);
    }

    async function request(options) {
        const r = await fetch(api, options);
        const data = await r.json();
        if (!r.ok) throw Error(data.message || '请求失败');
        return data;
    }

    function display(data) {
        original = data;
        editable = data.content !== null;
        $('raw').value = data.content || '';
        if (editable && data.status !== 'INVALID') {
            try {
                form(JSON.parse(data.content));
            } catch (e) {
                mode(true);
            }
        } else {
            mode(true);
            $('raw').closest('details').open = true;
        }
        dirty = false;
        msg(({
            MISSING: '尚未配置（默认关闭）',
            DISABLED: '已关闭',
            ENABLED: '已启用',
            INVALID: '配置无效，请修复 JSON'
        })[data.status] || data.status);
        if (data.diagnostics?.length) msg($('message').textContent + '\n' + data.diagnostics.join('\n'));
        if (!editable) msg($('message').textContent + '\n原文件无法安全读取，请手动修复。');
    }

    function lock(v) {
        busy = v;
        $('editor').disabled = v || !editable;
        $('reload').disabled = v;
        refresh();
    }

    async function load() {
        if (busy || dirty && !confirm('放弃未保存修改？')) return;
        lock(true);
        try {
            if (!id) throw Error('缺少项目 ID');
            display(await request());
        } catch (e) {
            editable = false;
            msg('读取失败：' + e.message);
        } finally {
            lock(false);
        }
    }

    $('reload').onclick = load;
    $('editor').addEventListener('input', changed);
    $('addEntry').onclick = () => {
        row('executionRules');
        changed();
    };
    $('addComponent').onclick = () => {
        row('componentRules');
        changed();
    };
    $('rawMode').onclick = () => {
        try {
            $('raw').value = content();
            mode(true);
        } catch (e) {
            msg(e.message);
        }
    };
    $('formMode').onclick = () => {
        try {
            form(JSON.parse($('raw').value));
            changed();
        } catch (e) {
            msg(e.message);
        }
    };
    $('save').onclick = async () => {
        if (busy || !editable) return;
        let value;
        try {
            value = content();
        } catch (e) {
            msg(e.message);
            return;
        }
        lock(true);
        try {
            display(await request({
                method: 'PUT',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({content: value, original: original.content, status: original.status})
            }));
            msg('保存成功 · ' + $('message').textContent);
        } catch (e) {
            msg('保存失败：' + e.message);
        } finally {
            lock(false);
        }
    };

    async function detect() {
        const el = $('lfDetection');
        if (!el) return;
        el.textContent = '正在检测 LiteFlow 依赖…';
        try {
            const r = await fetch('/api/v1/lineage-visual/liteflow-dependency?projectId=' + encodeURIComponent(id || ''));
            if (!r.ok) throw Error('HTTP ' + r.status);
            const d = await r.json();
            const labels = {
                DETECTED: '检测到 LiteFlow 依赖',
                NOT_DETECTED: '未检测到 LiteFlow 依赖',
                UNKNOWN: '无法确认 LiteFlow 依赖'
            };
            el.textContent = (labels[d.status] || labels.UNKNOWN) + (d.evidence?.length ? ' · ' + d.evidence.join('；') : '') + (d.reason ? ' · ' + d.reason : '') + '。仅供启用参考，不自动修改配置。';
        } catch (e) {
            el.textContent = '依赖检测失败：' + e.message + '。不影响手动配置。';
        }
    }

    $('reload').addEventListener('click', () => detect());
    load();
    detect();
    return {pending: () => busy || dirty, busy: () => busy};
};
