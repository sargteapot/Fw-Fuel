const fs=require('fs'),vm=require('vm'),assert=require('assert');
const s=fs.readFileSync('app/src/main/assets/index.html','utf8');
const ctx={cost:e=>e.paid};vm.createContext(ctx);vm.runInContext(s.slice(s.indexOf('function monthKey('),s.indexOf('function trendDate(')),ctx);
const now=new Date(2026,11,14,12),at=(m,d)=>new Date(2026,m,d,10).toISOString();
const a={id:'a',kind:'Diesel',date:at(11,1),litres:10,paid:20};
const list=[a,a,{id:'b',kind:'Diesel',date:at(11,2),litres:30,paid:30},{id:'c',kind:'Diesel',date:at(11,3),litres:10,paid:null},{id:'d',kind:'AdBlue',date:at(11,3),litres:50,paid:100},{id:'e',kind:'Diesel',date:at(10,2),litres:5,paid:0},{id:'f',kind:'Diesel',date:at(11,30),litres:50,paid:100}];
const rows=ctx.monthlyPurchases(list,'Diesel',3,0,now);
assert.equal(rows[0].spend,null);assert.equal(rows[1].spend,0);assert.equal(rows[2].volume,50);assert.equal(rows[2].spend,50);assert.equal(rows[2].price,1.25);assert.equal(rows[2].missing,1);assert.equal(rows[2].count,3);
console.log('Monthly purchase trend tests passed');
