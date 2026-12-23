// Run with Node and Playwright/Edge on Windows to regenerate the launcher artwork.
// All artwork is drawn here, with no remote assets.
const { chromium } = require('playwright'), path=require('path'),fs=require('fs');
const out=path.resolve(process.argv[2]||'art');fs.mkdirSync(out,{recursive:true});
let seed=147;const rng=()=>((seed=(seed*16807)%2147483647)/2147483647);
const each=(n,f)=>Array.from({length:n},(_,i)=>f(i)).join('');
const rect=(x,y,w,h,c,r=0)=>`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${c}"/>`;
const circle=(x,y,r,c)=>`<circle cx="${x}" cy="${y}" r="${r}" fill="${c}"/>`;
const line=(x,y,a,b,c,w=1)=>`<path d="M${x} ${y}L${a} ${b}" stroke="${c}" stroke-width="${w}"/>`;
const star=(x,y,r,c)=>`<path transform="translate(${x} ${y}) scale(${r})" d="M0 -1L.21 -.22L1 0L.21 .22L0 1L-.21 .22L-1 0L-.21 -.22Z" fill="${c}"/>`;
const label=(x,y,s,size,col,font='Arial Black',extra='')=>`<text x="${x}" y="${y}" text-anchor="middle" font-family="${font}" font-size="${size}" fill="${col}" ${extra}>${s}</text>`;
const grad=(id,colors,radial=false)=>`<${radial?'radial':'linear'}Gradient id="${id}" ${radial?'':'x2="0%" y2="100%"'}>${colors.map((c,i)=>`<stop offset="${100*i/(colors.length-1)}%" stop-color="${c}"/>`).join('')}</${radial?'radial':'linear'}Gradient>`;
const burst=(x,y,n,c)=>each(n,i=>`<path transform="translate(${x} ${y}) rotate(${360*i/n})" fill="${c}" d="M0 0L-22 -300L22 -300Z"/>`);
const stars=(n,w,h)=>each(n,i=>star(rng()*w,rng()*h,.55+Math.pow(rng(),5)*3.1,i%3?'#ffffff9c':'#aebdffc7'));
const sky=`<defs>${grad('sky',['#0a0a26','#201044','#6f2278','#ff6876'])}${grad('sun',['#fff394','#ff883a','#ff297a'])}${grad('glow',['#ff844bae','#ff4b7900'],true)}${grad('floor',['#411564','#180f39','#090b26'])}
<clipPath id="sunclip">${rect(0,0,960,192,'white')}${each(13,i=>rect(0,194+i*8,960,6-i*.38,'white'))}</clipPath></defs>
${rect(0,0,960,405,'url(#sky)')}${stars(300,960,370)}${circle(855,202,280,'url(#glow)')}<g clip-path="url(#sunclip)">${circle(855,202,107,'url(#sun)')}</g>
${each(2,k=>{let pts=each(56,i=>i*18+','+(365-(rng()*110+30)*Math.pow(Math.abs(i-26)/27,2)+k*30)+' ');return `<polygon points="0,410 ${pts} 970,410" fill="${k?'#19103a':'#4c1a68'}" stroke="#df58bd" stroke-width=".8"/>`})}
${each(75,i=>{let x=i*13,y=397-Math.round(rng()*46);return rect(x,y,13,410-y,'#120d2d')+rect(x+3,y+4,2,2,'#ff79ce')})}
${rect(0,397,960,143,'url(#floor)')}${each(41,i=>line(480+(i-20)*25,397,480+(i-20)*124,540,'#a849e6aa',.85))}${each(11,i=>line(0,397+i*i*1.7,960,397+i*i*1.7,'#c34bf8a0',.9))}
${line(0,397,960,397,'#f671ff',1.6)}
<g transform="translate(480 0) skewX(-12)">
${each(3,i=>line(-179,56+i*6,-107,56+i*6,['#ff5689','#ffad52','#ffed86'][i],3)+line(130,56+i*6,202,56+i*6,['#ff5689','#ffad52','#ffed86'][i],3))}
${label(12,85,'GAME ROOM',53,'#12112c','Impact')}${label(12,81,'GAME ROOM',53,'#e52d80','Impact')}${label(12,77,'GAME ROOM',53,'#fff3ca','Impact')}</g>
${label(480,105,'O N N   P R O    /    G A M I N G',9,'#efa7ff')}`;
function petCover(x,y,size,rot,id) {
 const src='data:image/webp;base64,'+fs.readFileSync(path.join(__dirname,'hero'+id+'.webp')).toString('base64');
 return `<g transform="translate(${x} ${y}) rotate(${rot}) scale(${size/120}) translate(-60 -58)"><svg overflow="hidden" width="120" height="120"><image width="480" height="120" href="${src}"/></svg></g>`;
}
function logo(lines,cols){
 return `<g transform="rotate(-7 94 62) skewX(-5)">`+lines.map(([s,y,n],i)=>label(99,y+4,s,n,'#221334','Impact','stroke="#221334" stroke-width="7" stroke-linejoin="round"')+label(99,y+2,s,n,'#f24a6d','Impact')+label(99,y,s,n,cols[i],'Impact','stroke="#241039" stroke-width="1" paint-order="stroke"')).join('')+'</g>';
}
const bash=`${rect(0,0,180,246,'#7b3ce2')}${burst(95,151,16,'#b25bf3')}${stars(65,180,226)}
${each(30,i=>`<g transform="translate(${rng()*180} ${rng()*205}) rotate(${rng()*180})">${rect(0,0,3,8,['#fd5883','#58fbe6','#ffde5f'][i%3])}</g>`)}
${petCover(49,146,101,-19,0)}${petCover(138,148,99,18,3)}${petCover(94,176,89,0,4)}
${logo([['BABBLE',64,40],['BASH!',103,46]],['#fff8dc','#ffdf52'])}`;
const stream=`<defs>${grad('deep',['#102557','#1d3ad1','#58ecf9'])}${grad('pad',['#fff6e3','#95ceff','#7566eb'])}</defs>${rect(0,0,180,246,'url(#deep)')}${stars(100,180,216)}
${each(13,i=>line(i*20-90,230,i*20+50,105,i%2?'#21cdeb':'#7cfbea',i%3?1:3))}
${circle(104,155,64,'#fa4b90')}${circle(104,155,57,'#ff9765')}
<g transform="rotate(-17 96 156)" stroke="#111344" stroke-width="4" stroke-linejoin="round">
<path d="M45 131Q51 111 74 120H119Q143 108 151 138L160 184Q158 210 136 197L116 175H76L55 197Q32 208 32 183Z" fill="#472587"/>
<path d="M45 124Q51 104 74 113H119Q143 101 151 131L160 177Q158 203 136 190L116 168H76L55 190Q32 201 32 176Z" fill="url(#pad)"/>
<path d="M60 126H70V136H80V146H70V156H60V146H50V136H60Z" fill="#202657" stroke-width="2"/>
${circle(122,145,7,'#ff4987')}${circle(138,132,7,'#ffdf50')}${line(89,145,94,145,'#30285e',4)}${line(99,145,104,145,'#30285e',4)}</g>
${star(43,178,12,'white')}${star(141,109,11,'white')}${logo([['GAME',69,46],['STREAMING',101,30]],['#fffef3','#75fff8'])}`;
function box(i,body,tag){
 const ink=i>1?'#bcaddf':'#fff8e6',spine=['#fc608e','#56e4ff','#696396','#696396'][i];
 return `<defs><clipPath id="edge">${rect(0,0,180,246,'white',5)}</clipPath></defs><g clip-path="url(#edge)">
 ${body}${rect(0,0,180,21,'#121329')}${rect(0,214,180,32,'#121329')}${rect(0,0,9,246,'#00000040')}${rect(8,0,1.3,246,'#ffffff44')}${rect(0,0,4,246,spine)}
 ${label(51,14.4,'ONN   ARCADE',8.5,ink)}${label(160,14.4,'0'+(i+1),9,spine)}
 ${label(94,234,tag,10.5,ink,'Arial Black','letter-spacing="1"')}${rect(10,21,170,1,'#ffffff40')}${rect(10,213,170,1,spine)}</g>`;
}
function future(i){
 const icon=i===2?label(94,129,'?',71,'#ad94de','Impact'):`<g transform="translate(94 101) rotate(39)" stroke="#ad94de" stroke-width="4" stroke-linejoin="round" fill="none"><path d="M-10 -26Q-10 -34 0 -34Q10 -34 10 -26V19L0 36L-10 19Z M-10 16H10 M-10 -18H10 M0 -18V16"/></g>`;
 return box(i,rect(0,0,180,246,'#211b43')+burst(94,100,16,'#2d2454')+stars(40,180,214)+circle(94,101,45,'#1c1737')+`<circle cx="94" cy="101" r="46" fill="none" stroke="#65528a" stroke-width="2" stroke-dasharray="4 4"/>`+icon+label(94,183,i===2?'TRIVIA':'DRAW &amp; GUESS',22,'#c4b5df','Impact'),'COMING SOON')
}
(async()=>{
 const b=await chromium.launch({channel:'msedge',headless:true});
 try{const p=await b.newPage({deviceScaleFactor:2});
 for(const [n,w,h,body] of [['arcade_sky',960,540,sky],['box_babble',180,246,box(0,bash,'PARTY GAME')],['box_stream',180,246,box(1,stream,'ARTEMIS')],['box_quiz',180,246,future(2)],['box_draw',180,246,future(3)]]){
 await p.setViewportSize({width:w,height:h});
 await p.setContent(`<body style="margin:0"><svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${body}</svg></body>`);
 await p.screenshot({path:path.join(out,n+'.png'),omitBackground:true})
 }}finally{await b.close()}
})()
