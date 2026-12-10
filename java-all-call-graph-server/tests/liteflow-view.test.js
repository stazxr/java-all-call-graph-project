const assert=require('node:assert/strict');
class E {constructor(tag){this.tag=tag;this.children=[];this.value='';this.textContent='';} append(e){this.children.push(e);} replaceChildren(){this.children=[];} setAttribute(){} }
global.document={createElement:t=>new E(t)};
require('../src/main/resources/static/js/liteflow-view.js');
const panel=new E('section'); const render=r=>LiteFlowView.render(panel,r); const flatten=e=>[e,...e.children.flatMap(flatten)]; const texts=()=>flatten(panel).map(e=>e.textContent);
render({});assert.equal(panel.hidden,true);
render({liteflow:{status:'DISABLED',orchestrationVersion:1,orchestration:[]}});assert.equal(panel.hidden,true);
render({liteflow:{orchestrationVersion:2}});assert.equal(panel.hidden,true);
render({liteflow:{status:'PARTIAL',queryMode:'NATIVE',orchestrationVersion:1,orchestration:[]}});assert.equal(panel.hidden,true);
const ref=(value,order)=>({kind:'REFERENCE',value,order,referenceKind:'COMPONENT_REF',children:[]});
const root={kind:'OPERATOR',value:'THEN',children:[ref('lfRead',0),ref('lfCache',1),ref('lfRead',2)]};
render({liteflow:{status:'PARTIAL',projectDiagnostics:['<script>'],orchestrationVersion:1,orchestration:[{chainId:'a',status:'PARSED',root}]}});
assert.equal(texts().filter(x=>x==='lfRead').length,2);assert.equal(texts().filter(x=>x==='↓').length,2);assert(texts().includes('<script>'));
root.value='WHEN';render({liteflow:{orchestrationVersion:1,orchestration:[{chainId:'a',status:'PARSED',root}]}});assert(flatten(panel).some(e=>e.className?.includes('lf-parallel')));assert(!texts().includes('↓'));
render(null);assert.equal(panel.hidden,true);assert.equal(panel.children.length,0);
for(const path of process.argv.slice(2)){const r=JSON.parse(require('fs').readFileSync(path,'utf8'));render(r);assert.equal(panel.hidden,false);const select=flatten(panel).find(e=>e.tag==='select');for(let i=0;i<r.liteflow.orchestration.length;i++){select.value=String(i);select.onchange();assert(texts().includes(r.liteflow.orchestration[i].chainId));}}
const tabs=new E('nav'), workspace=new E('div');tabs.append(new E('button'));tabs.append(new E('button'));
document.getElementById=id=>({lfTabs:tabs,lfGraphWorkspace:workspace}[id]);
const flow={liteflowEnabled:true,liteflow:{status:'PARTIAL',orchestrationVersion:1,orchestration:[{chainId:'a',status:'PARSED',root}],projectDiagnostics:['x | ROOT_ARG_UNRESOLVED:1','x | ROOT_ARG_UNRESOLVED:2','x | CHAIN_NOT_FOUND: a','<script>']}};
render(flow);assert.equal(tabs.hidden,false);assert.equal(panel.hidden,true);tabs.children[1].onclick();assert.equal(workspace.hidden,true);assert.equal(panel.hidden,false);assert(texts().includes('调用参数无法确定（2条）'));assert(texts().includes('其他解析提示（1条）'));assert(texts().includes('<script>'));
render({liteflow:{...flow.liteflow,orchestration:[]}});assert.equal(tabs.hidden,true);assert.equal(workspace.hidden,false);assert.equal(panel.hidden,true);assert.equal(panel.children.length,0);
render({...flow,liteflowEnabled:false});assert.equal(tabs.hidden,true);
render(flow);tabs.children[1].onclick();tabs.children[0].onclick();assert.equal(workspace.hidden,false);assert.equal(panel.hidden,true);
console.log('LiteFlow view smoke tests passed');
