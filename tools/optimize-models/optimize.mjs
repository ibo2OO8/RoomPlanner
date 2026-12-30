import {NodeIO} from '@gltf-transform/core';
import {ALL_EXTENSIONS} from '@gltf-transform/extensions';
import {weld, simplify, textureCompress, dedup, prune, getBounds} from '@gltf-transform/functions';
import {MeshoptSimplifier} from 'meshoptimizer';
import sharp from 'sharp';
import fs from 'fs'; import path from 'path';
const [src,dst,size,ratio]=[process.argv[2],process.argv[3],+process.argv[4],+process.argv[5]];
await MeshoptSimplifier.ready;
const io=new NodeIO().registerExtensions(ALL_EXTENSIONS);
fs.mkdirSync(dst,{recursive:true});
const rows=[];
for(const f of fs.readdirSync(src).filter(f=>f.endsWith('.glb'))){
  const doc=await io.read(path.join(src,f));
  const root=doc.getRoot();
  const b0=getBounds(doc.getRoot().getDefaultScene()||root.listScenes()[0]);
  const tri=()=>root.listMeshes().flatMap(m=>m.listPrimitives()).reduce((s,p)=>s+(p.getIndices()?p.getIndices().getCount():p.getAttribute('POSITION').getCount())/3,0);
  const t0=tri();
  await doc.transform(dedup(),weld(),simplify({simplifier:MeshoptSimplifier,ratio,error:0.005,lockBorder:false}),
    textureCompress({encoder:sharp,targetFormat:'jpeg',resize:[size,size],quality:82}),prune());
  const b1=getBounds(root.listScenes()[0]);
  await io.write(path.join(dst,f),doc);
  const d=[0,1,2].map(i=>Math.abs((b1.max[i]-b1.min[i])-(b0.max[i]-b0.min[i])));
  rows.push([f,fs.statSync(path.join(src,f)).size,fs.statSync(path.join(dst,f)).size,Math.round(t0),Math.round(tri()),Math.max(...d).toFixed(4)]);
}
console.log('files',rows.length,'before MB',(rows.reduce((s,r)=>s+r[1],0)/1e6).toFixed(1),'after MB',(rows.reduce((s,r)=>s+r[2],0)/1e6).toFixed(1));
console.log('avg tris before',Math.round(rows.reduce((s,r)=>s+r[3],0)/rows.length),'after',Math.round(rows.reduce((s,r)=>s+r[4],0)/rows.length));
console.log('max bbox drift m',Math.max(...rows.map(r=>+r[5])));
console.log(rows.slice(0,5).map(r=>r.join(' ')).join('\n'));
