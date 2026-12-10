(function(global){
'use strict';
const key='jacg.lineage.displayDensity';
const valid=v=>['compact','standard','comfortable'].includes(v)?v:'compact';
function init(doc,storage){
 const select=doc.getElementById('displayDensity'); if(!select)return;
 let value='compact'; try{value=valid(storage.getItem(key));}catch(e){}
 function apply(v){v=valid(v);doc.documentElement.setAttribute('data-density',v);select.value=v;return v;}
 apply(value);select.addEventListener('change',()=>{const v=apply(select.value);try{storage.setItem(key,v);}catch(e){}});
}
if(typeof module!=='undefined'&&module.exports)module.exports={init};
else {let storage;try{storage=global.localStorage;}catch(e){}init(global.document,storage);}
})(typeof window==='undefined'?globalThis:window);
