const logos=['<path fill="#3175ef" d="M3 10 19 1l16 9-8 5-8-5-8 5v9l-8 5z"/><path fill="#144ba5" d="M4 31l8-5 7 4 8-5v-8l8-5v18l-16 9z"/><path fill="#65baff" d="m12 17 7-4 7 4v7l-7 4-7-4z"/>','<path fill="#202941" d="M2 10 20 2l18 8-18 9zM2 14l16 8v16L2 30zm36 0-16 8v16l16-8z"/>','<path fill="#08b9ae" d="M3 5h22v9H12v14h15v-8h9v17H3z"/><path stroke="#1675e8" fill="none" stroke-width="5" d="m14 16 6 6L37 5"/>','<path fill="#ff8715" d="M3 31a8 8 0 0 1 5-15 12 12 0 0 1 23 3 7 7 0 0 1 4 12z"/><path fill="white" d="m20 10 2 9 9 2-9 2-2 8-2-8-9-2 9-2z"/>']
function logo(i){return '<svg viewBox="0 0 40 40">'+logos[Math.max(0,i-3)]+'</svg>'}
// Small seeded voxel landscapes. The large puzzle tree occupies columns 2–3.
function scene(seed,tree=false,wide=false,split=false){
 const c=document.createElement('canvas'),w=c.width=wide?240:96,h=c.height=wide?180:96,g=c.getContext('2d')
 let n=seed+91,r=k=>Math.floor(((n=Math.imul(1664525,n)+1013904223>>>0)/4294967296)*k)
 function box(x,y,a,b,color){g.fillStyle=color;g.fillRect(x,y,a,b)}
 function block(x,y,a,b,color){box(x,y,a,b,color);for(let i=0;i<a*b/6;i++)box(x+r(a),y+r(b),1,2,r(2)?'#0002':'#fff2');box(x,y,a,2,'#fff3');box(x,y,a>>2,b,'#10254840')}
 let sky=g.createLinearGradient(0,0,0,h*.7);sky.addColorStop(0,['#4793e2','#66bbee','#ef9864','#617cd4'][wide?0:r(4)]);sky.addColorStop(1,'#fff7d9');box(0,0,w,h,sky)
 box(r(w-12),9+r(19),10,10,'#fffcdc');for(let i=0;i<w/11;i++)box(r(w)-10,r(h/3),10+r(32),2+r(5),'#ffffff95')
 for(let l=0;l<3;l++)for(let x=0;x<w;x+=6){let y=Math.floor(h*(.45+.11*l+.09*Math.sin(x/18+seed+l))+r(7));box(x,y,6,h,['#7296b2','#497879','#488342'][l]);if(l===2)box(x,y,6,4,'#84b755')}
 box(0,h*.7,w,h,'#479cce');for(let i=0;i<w;i++)box(r(w),Math.floor(h*.7)+r(20),r(10),1,'#fff3')
 for(let x=0;x<w;x+=8){let y=Math.floor(h*.82+4*Math.sin(seed+x/17));block(x,y,8,h,'#88603b');block(x,y,8,7,'#86bd40')}
 function oak(x,y,s){g.save();g.translate(x,y);g.scale(s,s);block(-5,-42,10,42,'#805332');block(-22,-55,44,29,'#386628');block(-19,-59,28,26,'#548d2b');block(-13,-67,26,16,'#83af33');g.restore()}
 if(wide){oak(31,145,1.7);oak(213,142,1.25);oak(186,136,.7);for(let i=0;i<8;i++)block(i*32,155+r(7),32,26,'#65952e')}
 else if(tree)oak(split?48:30+r(38),split?87:78,split?1:.7+r(5)/10)
 else if(seed%3){let x=14+r(27);block(x,50,42,29,'#d8a665');block(x+16,60,10,19,'#68452a');for(let j=0;j<5;j++)block(x-5+j*4,46-j*4,52-8*j,5,seed%2?'#a2412b':'#444659');for(let j of [4,29])block(x+j,59,9,9,'#95e4ff')}
 else for(let i=0;i<3;i++)block(10+i*20,50+r(21),17,30,'#90949c')
 for(let i=0;i<w/4;i++)box(r(w),h-4-r(10),2,2,r(2)?'#ffdf44':'#faf4f3');return c.toDataURL()
}
