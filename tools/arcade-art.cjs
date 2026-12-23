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
// Hand-drawn pet rigs. Gaze, ears, paws, tail and toy move independently.
const PALS=[
 ['Mango','cat','#ffac4e','#c75729','#ff6389','tabby'],
 ['Biscuit','dog','#eda55b','#95432a','#66e7f5','blaze'],
 ['Luna','cat','#504977','#262040','#ffce48','tux'],
 ['Domino','dog','#fff5e1','#39334c','#ff697e','spot'],
 ['Poppy','cat','#fff2ce','#f08a48','#78e3dd','calico'],
 ['Maple','dog','#c46a3e','#74322c','#ffce48','long'],
 ['Miso','cat','#ffe4bb','#73504f','#9ee978','mask'],
 ['Ziggy','dog','#8998b7','#3e4766','#ff8b58','husky'],
 ['Pepper','cat','#a3b8d7','#4c5a80','#ffe458','tabby'],
 ['Waffles','dog','#e8bb86','#573f44','#8ceb92','pug'],
 ['Rosie','cat','#fff4ef','#ffaebb','#be87ff','white'],
 ['Pickles','dog','#ffca69','#cd782e','#7beacc','corgi']
];
function animal(i,mood='idle'){
 const [name,kind,fur,mark,collar,coat]=PALS[i],dog=kind==='dog',dark=coat==='tux',point=!dog||['husky','corgi'].includes(coat);
 const pink='#ff98a3',ink='#231930',cream='#fff3d9',ear=dog?mark:fur;
 const path=(d,fill,extra='')=>`<path d="${d}" fill="${fill}" ${extra}/>`;
 const pair=body=>body+'<g transform="translate(120 0) scale(-1 1)">'+body+'</g>';
 const oval=(x,y,a,b,c,cls='')=>`<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${c}" class="${cls}"/>`;
 const earSvg=point?
 path(dog?'M24 50 Q4 2 22 8 Q43 16 48 34Z':'M21 49 Q14 7 21 8 Q36 11 49 32Z',ear)+path('M25 37L23 18Q32 21 38 32Z',pink,'stroke="none"'):
 path(coat==='long'?'M41 29Q12 16 9 54Q3 87 20 85Q36 80 33 55Z':'M44 30Q23 16 12 40Q3 67 19 69Q29 68 37 40Z',ear)+path('M17 55Q16 44 24 36','none','stroke="#ffffff55"');
 const ears=pair('<g class="pet-ear">'+earSvg+'</g>');
 const head=dog?'M22 51Q22 23 60 23Q98 23 98 51Q108 86 60 87Q12 86 22 51Z':'M20 55Q21 22 60 22Q99 22 100 55L104 59L99 62L103 66Q92 86 60 85Q28 86 17 66L21 62L16 59Z';
 const pattern={
 tabby:pair(path('M44 26Q49 24 53 24L51 37Q47 38 44 26M23 46L33 49L22 53M21 56L32 59L21 64',mark))+path('M55 24H65Q60 54 55 24',mark),
 spot:oval(39,51,15,20,mark)+oval(77,34,6,5,mark),
 calico:path('M23 47Q23 24 57 24Q53 58 23 47',mark)+path('M70 25Q95 29 97 56Q72 58 70 25','#564353'),
 mask:pair(oval(45,52,17,16,mark))+oval(60,60,16,14,mark),
 pug:pair(oval(42,55,15,16,mark))+oval(60,65,23,16,mark)+path('M47 39Q60 33 73 39','none','stroke="#ab704e" stroke-width="3"'),
 husky:path('M24 50Q26 24 60 24Q94 24 96 50Q73 30 60 53Q47 30 24 50',mark)+path('M53 27L60 46L67 27',cream),
 white:pair(oval(30,63,6,4,pink)),
 tux:path('M60 42Q64 58 76 62L86 74Q61 93 34 74L43 62Q55 60 60 42',cream),
 corgi:path('M58 25L64 25L72 56Q77 65 91 71Q64 98 29 71Q42 65 48 56Z',cream),
 blaze:path('M57 25L65 25L68 56H51Z',cream)
 }[coat]||'';
 const eye=mood==='oops'?path('M33 51L48 55L33 60','none','stroke-width="4"'):
 mood==='win'?path('M32 55Q40 42 48 55','none','stroke-width="4"'):
 oval(41,53,10,11,'white')+'<g class="pupil" stroke="none">'+oval(42,54,7.6,8.8,ink)+oval(40,50,2.6,2.6,'white')+oval(46,56,1,1,'#c8dcff')+'</g>';
 const face=path(head,fur)+'<g stroke="none">'+pattern+pair(oval(31,64,5,2.8,'#f2717899'))+'</g>'+
 '<g class="pet-eyes">'+pair(eye)+'</g>'+
 (dog||dark||coat==='mask'?oval(60,69,18,11,cream,'muzzle'):'')+
 (dog?path('M53 61Q60 57 67 61Q68 65 60 68Q52 65 53 61',ink):path('M56 61H64L60 65Z',pink,'stroke-width="2.6"'))+
 (mood==='close'?oval(60,71,3,4,ink):
 (dog||mood==='win'?path('M54 70Q54 88 65 79L67 70Z','#ff7496','stroke-width="2.5"'):'')+
 path('M49 68Q54 75 60 67Q66 75 71 68M60 65V67','none','stroke-width="2.7"'))+
 (!dog?pair(path('M13 60L33 64M12 71L33 69','none','stroke-width="2.4" stroke="'+(dark?'#fff5ef':ink)+'"')):'');
 const tail=dog?'M80 92Q107 102 108 77Q109 70 102 77Q92 88 80 82Z':'M81 95Q105 103 109 87Q113 69 105 69Q99 69 100 79Q101 91 84 84Z';
 const paw=oval(37,91,9,12,cream)+path('M35 97V102M40 97V102','none','stroke-width="1.8"');
 const toy=dog?'<g class="fetch">'+oval(60,16,10,10,'#d5fa55')+path('M53 10Q62 16 53 22M67 10Q58 16 67 22','none','stroke="#ffffff" stroke-width="2"')+'</g>':
 '<g class="yarn">'+path('M85 102Q95 94 100 102Q110 108 114 99','none','stroke="#ff789b" stroke-width="3"')+oval(87,94,12,12,'#ff709b')+path('M77 93Q84 91 87 84M78 99Q91 94 92 85M87 95L94 101M91 92L97 97','none','stroke="#9b245b" stroke-width="2"')+'</g>';
 return `<svg class="pal ${kind} ${mood}" viewBox="0 0 120 116" aria-hidden="true" xmlns="http://www.w3.org/2000/svg">
 <ellipse cx="60" cy="104" rx="39" ry="6" fill="#0f0b20" opacity=".33"/>
 <g stroke="${ink}" stroke-linecap="round" stroke-linejoin="round" stroke-width="3.7">
 <g class="trick"><g class="pet-tail">${path(tail,fur)}</g>
 ${oval(60,84,30,21,fur)}${oval(60,89,15,14,cream)}
 <rect x="32" y="75" rx="5" width="56" height="15" fill="${collar}"/>
 ${oval(60,91,5.5,5.5,'#ffd456')}
 <g class="pet-head">${point?ears:''}${face}${point?'':ears}</g>
 <g class="paw-a">${paw}</g><g transform="translate(120 0) scale(-1 1)"><g class="paw-b">${paw}</g></g>
 </g>
 ${mood==='win'||mood==='rally'?toy:''}
 ${mood==='close'?'<text x="94" y="34" class="question" fill="#ffdf65" font-size="35" stroke-width="5" paint-order="stroke" font-weight="bold">?</text>':''}
 ${mood==='oops'?path('M91 48Q77 65 90 66Q101 66 91 48','#8bdeff','class="drop" stroke-width="2"'):''}
 </g></svg>`;
}

function petCover(x,y,size,rot,id) {
 const drawing=animal(id).replace(/^<svg[^>]*>/,'').replace('</svg>','');
 return `<g transform="translate(${x} ${y}) rotate(${rot}) scale(${size/120}) translate(-60 -58)">${drawing}</g>`;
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
