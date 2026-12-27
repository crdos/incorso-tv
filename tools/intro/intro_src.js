(function(){
const cc=q.get('cc')||'',test=q.get('intro'),el=lang==='el';
const st=document.createElement('style');st.textContent=`
#intro{position:absolute;inset:0;z-index:20;background:radial-gradient(ellipse at 50% 42%,#2c3035,#1b1e21 75%);color:#fff;text-align:center;opacity:0;transition:opacity .9s ease;overflow:hidden}
#intro.on{opacity:1}#intro svg,#intro canvas{position:absolute;left:0;top:0;width:1920px;height:1080px}
#intro .sh{position:absolute;inset:0;background:linear-gradient(180deg,rgba(27,30,33,.95) 0,rgba(27,30,33,.8) 13%,rgba(27,30,33,0) 24%,rgba(27,30,33,0) 66%,rgba(27,30,33,.94) 77%,#1b1e21 100%)}
#intro .il{position:absolute;left:50%;top:62px;width:250px;transform:translateX(-50%)}
#intro .ib{position:absolute;left:0;right:0;bottom:70px}
#intro .n{font-weight:300;font-size:64px;line-height:1.15}#intro .g{font:italic 400 50px/1.25 Lora,serif;color:#E4CC98;margin-top:12px}
#intro .r{font-weight:500;font-size:22px;letter-spacing:.3em;color:#C9CCD0;margin-top:22px}
#intro.el .n,#intro.el .r,#intro.el .hy{font-family:Inter,sans-serif}#intro.el .g{font-family:Literata,serif}#intro.el .g.nm{font-size:60px;margin-top:6px}
#intro .hy{position:absolute;left:0;right:0;top:155px;font-weight:300;font-size:58px}#intro .hy b{display:block;font:400 180px/1.05 Lora,serif;color:#E4CC98}
#intro.ny .il{top:52px;width:230px}#intro.ny .n{font-size:46px}#intro.ny .g{font-size:50px;margin-top:2px}#intro.ny .ib{bottom:44px}
#intro .wl{height:.84em;width:auto;vertical-align:-.075em;margin-left:.06em}#intro .lgm{filter:drop-shadow(0 0 3px #22262a) drop-shadow(0 0 3px #22262a)}
#intro .ln{fill:none;stroke:#C4A46E;stroke-dasharray:1;stroke-dashoffset:1;animation:ifly 1.9s cubic-bezier(.4,0,.2,1) var(--d,0s) forwards}@keyframes ifly{to{stroke-dashoffset:0}}
#intro .ap{opacity:0;animation:iap .9s ease var(--d,0s) forwards}@keyframes iap{to{opacity:1}}
#intro text{font-family:Montserrat,sans-serif;font-weight:600;text-anchor:middle;paint-order:stroke;stroke:#22262a;stroke-linejoin:round}`;
document.head.appendChild(st);
const nyNow=()=>{if(test)return test==='ny';const d=athNow(),m=d.getMonth()+1,x=d.getDate();return(m===12&&x===31&&d.getHours()>=18)||(m===1&&x<=6)};
const nyYear=()=>{const d=athNow();return test==='ny'?2027:d.getMonth()===11?d.getFullYear()+1:d.getFullYear()};
const esc=s=>s.replace(/&/g,'&amp;').replace(/</g,'&lt;');
const arc=p=>{const L=Math.hypot(p[0]-IA[0],p[1]-IA[1]);return`M${p[0]} ${p[1]}Q${((p[0]+IA[0])/2).toFixed(1)} ${((p[1]+IA[1])/2-L*.24).toFixed(1)} ${IA[0]} ${IA[1]}`};
let box=null,t1=0,raf=0;
function hide(){if(!box)return false;clearTimeout(t1);cancelAnimationFrame(raf);const b=box;box=null;b.classList.remove('on');setTimeout(()=>b.remove(),900);return true;}
function show(){
 if(box||open)return;const ny=nyNow(),me=!ny&&!el?Object.values(IC2).find(c=>c[3]===cc):null;
 let V,W;                                        // map window in map units, 16:9
 if(ny){W=1850;V=[520-W/2,-368]}
 else if(me){const L=Math.hypot(me[0]-IA[0],me[1]-IA[1]);W=Math.max(460,Math.min(1406,L*4.4));if(W>=1300){W=1406;V=[-183,-121]}else V=[(me[0]+IA[0])/2-W/2,(me[1]+IA[1])/2-L*.08-W*9/16*.41]}
 else{W=1406;V=[-183,-121]}
 const u=W/1920,vb=`viewBox="${V[0].toFixed(1)} ${V[1].toFixed(1)} ${W.toFixed(1)} ${(W*9/16).toFixed(1)}"`;      // u = one screen pixel in map units
 const lab=(x,y,s,c,d)=>`<text class="ap" style="--d:${d}s" x="${x}" y="${y}" fill="${c}" font-size="${(19*u).toFixed(2)}" letter-spacing="${(3.4*u).toFixed(2)}" stroke-width="${(7*u).toFixed(2)}">${s}</text>`;
 const ilogo=(dy,d)=>`<image class="ap lgm" style="--d:${d}s" href="logo-word-white.webp" x="${IA[0]-64*u}" y="${IA[1]+dy-11*u}" width="${128*u}" height="${21.9*u}"/>`;
 let s='';
 if(me){const up1=me[1]>IA[1]?1:-1,near=Math.abs(me[1]-IA[1])<Math.abs(me[0]-IA[0])*.35;
  s+=`<path class="ln" pathLength="1" style="--d:.9s;stroke:#E9CF98;opacity:.2" stroke-width="${10*u}" d="${arc(me)}"/><path class="ln" pathLength="1" style="--d:.9s;stroke:#F0DDB2" stroke-width="${3.4*u}" d="${arc(me)}"/><circle class="ap" style="--d:.4s" cx="${me[0]}" cy="${me[1]}" r="${36*u}" fill="url(#ig)"/><circle class="ap" style="--d:.4s" cx="${me[0]}" cy="${me[1]}" r="${7*u}" fill="#fff"/>`;
  s+=lab(me[0],me[1]+(near||up1>0?38:-24)*u,(me[5]||me[4]).toUpperCase(),'#fff',.4);
  s+=ilogo((!near&&up1>0?-32:36)*u,2.5);
 }else{let i=0;for(const k in IC2){const c=IC2[k];if(!c[2])continue;const d=(.5+i++*.035).toFixed(2);s+=`<path class="ln" pathLength="1" style="--d:${d}s;opacity:.75" stroke-width="${1.5*u}" d="${arc(c)}"/><circle class="ap" style="--d:${d}s" cx="${c[0]}" cy="${c[1]}" r="${3.6*u}" fill="#F0DDB2"/>`}
  s+=ilogo(37*u,2.2);}
 const nm=name?esc(name.charAt(0).toUpperCase()+name.slice(1)):'',rm=(el?'ΔΩΜΑΤΙΟ ':'ROOM ')+room;
 const txt=ny?(el?['Αγάπη, Ειρήνη, Υγεία','<div class="g">Σε όλο τον κόσμο</div>']:['Love, Peace, Health','<div class="g">To all the world</div>'])
  :el?['Καλώς ήρθατε',`<div class="g nm">${nm}</div><div class="r">${rm}</div>`]
  :['Welcome, '+nm,`<div class="g">From ${me?me[4]:'all over the world'} to&nbsp;<img class="wl" src="logo-word-gold.webp"></div><div class="r">${rm}</div>`];
 const b=box=document.createElement('div');b.id='intro';b.className=(el?'el':'')+(ny?' ny':'');
 b.innerHTML=`<svg ${vb}><path d="${ILAND}" fill="none" stroke="#6d737a" stroke-width="${me&&W<900?2.6:3.4}" stroke-linecap="round"/></svg><svg ${vb}><defs><radialGradient id="ig"><stop offset="0" stop-color="#E9CF98" stop-opacity=".6"/><stop offset=".35" stop-color="#C4A46E" stop-opacity=".18"/><stop offset="1" stop-color="#C4A46E" stop-opacity="0"/></radialGradient></defs><circle cx="${IA[0]}" cy="${IA[1]}" r="${170*u}" fill="url(#ig)"/>${s}<circle cx="${IA[0]}" cy="${IA[1]}" r="${8.5*u}" fill="#fff"/></svg>${ny?'<canvas width="1920" height="1080"></canvas>':'<div class="sh"></div>'}<img class="il" src="logo-white.webp">${ny?`<div class="hy">${el?'Καλή Χρονιά':'Happy New Year'}<b>${nyYear()}</b></div>`:''}<div class="ib"><div class="n">${txt[0]}</div>${txt[1]}</div>`;
 document.getElementById('stage').appendChild(b);b.offsetWidth;b.classList.add('on');
 if(ny)fire(b.querySelector('canvas'));
 try{localStorage.setItem('introAt',stay+'|'+Date.now())}catch(e){}
 t1=setTimeout(hide,ny?16000:12000);
}
/* fireworks on both sides, away from the text */
function fire(cv){const x=cv.getContext('2d'),S=[],C=['#E9CF98','#E4CC98','#ffffff','#C4A46E'];let next=300,t0=0,last=0,side=0;
 const burst=()=>{side^=1;const cx=side?170+Math.random()*330:1420+Math.random()*330,cy=140+Math.random()*330,n=54,sp=230+Math.random()*120,c=C[Math.random()*C.length|0];for(let r=0;r<2;r++)for(let i=0;i<n/(r+1);i++){const a=6.283*i/(n/(r+1))+Math.random()*.06,v=sp*(r?.6:1)*(.9+Math.random()*.16);S.push({x:cx,y:cy,vx:Math.cos(a)*v,vy:Math.sin(a)*v,l:0,m:1.7+Math.random()*.6,c,z:1.6+Math.random()*1.6})}};
 const step=t=>{if(!box)return;if(!t0){t0=last=t}const dt=Math.min(.05,(t-last)/1000);last=t;if(t-t0>next&&t-t0<13500){burst();next=t-t0+500+Math.random()*450}
  x.clearRect(0,0,1920,1080);for(let i=S.length-1;i>=0;i--){const p=S[i];p.l+=dt;if(p.l>p.m){S.splice(i,1);continue}const k=Math.exp(-1.5*dt);p.vx*=k;p.vy=p.vy*k+46*dt;p.x+=p.vx*dt;p.y+=p.vy*dt;const f=1-p.l/p.m;x.globalAlpha=f*.45;x.strokeStyle=x.fillStyle=p.c;x.lineWidth=1.5;x.beginPath();x.moveTo(p.x,p.y);x.lineTo(p.x-p.vx*.16,p.y-p.vy*.16);x.stroke();x.globalAlpha=Math.min(1,f*1.6);x.beginPath();x.arc(p.x,p.y,p.z,0,6.3);x.fill()}
  raf=requestAnimationFrame(step)};raf=requestAnimationFrame(step)}
/* when: at opening (once per stay, then at most every 3 hours) and every 5 minutes until the guest first uses the remote */
const stay=room+'|'+name+'|'+from,HR=3*36e5,get=k=>{try{return localStorage.getItem(k)||''}catch(e){return ''}};
const lastAt=()=>{const v=get('introAt'),i=v.lastIndexOf('|');return v.slice(0,i)===stay?+v.slice(i+1):0};
const may=()=>!open&&document.visibilityState==='visible'&&(name||nyNow());
function enter(){if(may()&&(test||Date.now()-lastAt()>HR))show()}
setInterval(()=>{if(name&&may()&&get('introKey')!==stay&&Date.now()-lastAt()>3e5&&Date.now()-lastKey>6e4)show()},15000);
document.addEventListener('keydown',e=>{if(name)try{localStorage.setItem('introKey',stay)}catch(_){}
 if(box){lastKey=Date.now();hide();e.preventDefault();e.stopImmediatePropagation()}},true);
const tb=window.tvBack;window.tvBack=()=>{if(!hide())tb()};
document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible')setTimeout(enter,400);else hide()});
const go=()=>setTimeout(enter,500);(document.fonts&&document.fonts.load?Promise.race([Promise.all([document.fonts.load('italic 50px Lora'),document.fonts.load('300 64px Montserrat')]),new Promise(r=>setTimeout(r,2500))]).catch(()=>{}):Promise.resolve()).then(go);
})();
