// @ts-nocheck
// Product art for the new BIKI cosmetics. Shared by the website and the launcher.
function bikiArt(id){
 const box=(body,glow)=>'<svg class="art-svg bk-art" viewBox="0 0 200 170" role="img" aria-label="'+id.replace(/[^a-z-]/g,'')+'"><ellipse cx="100" cy="100" rx="84" ry="56" fill="'+glow+'" opacity=".16"/>'+body+'</svg>';
 const cape=(a,b,c)=>box('<defs><linearGradient id="g-'+id+'" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="'+a+'"/><stop offset="1" stop-color="'+b+'"/></linearGradient></defs><path d="M66 24H134L158 150Q130 138 100 150Q70 162 42 150Z" fill="url(#g-'+id+')" stroke="'+c+'" stroke-width="4" stroke-linejoin="round"/><path d="M87 62H106Q121 64 118 76Q117 83 109 85Q122 88 121 99Q120 112 104 112H87ZM98 72V81H104Q109 76 104 72ZM98 93V102H105Q111 97 105 93Z" fill="#fff" fill-rule="evenodd"/><path d="M62 24H138" stroke="#fff" stroke-width="7" stroke-linecap="round"/>',a);
 const wing=(half,color)=>box(half+'<g transform="translate(200 0) scale(-1 1)">'+half+'</g>',color);
 const aura=(a,b)=>box('<ellipse cx="100" cy="132" rx="66" ry="16" fill="none" stroke="'+a+'" stroke-width="5"/><ellipse cx="100" cy="98" rx="52" ry="13" fill="none" stroke="'+b+'" stroke-width="3"/><rect x="86" y="42" width="28" height="28" rx="3" fill="#2a1d47"/><rect x="88" y="72" width="24" height="44" rx="3" fill="#2a1d47"/>'+[[46,60],[154,52],[60,108],[142,100],[72,32],[130,26],[36,128],[166,124]].map((p,i)=>'<rect x="'+p[0]+'" y="'+p[1]+'" width="'+(i%2?8:11)+'" height="'+(i%2?8:11)+'" rx="2" fill="'+(i%2?b:a)+'"/>').join(''),a);
 switch(id){
  case 'bk-cape-nebula': return cape('#a35cff','#1e0a46','#e3c8ff');
  case 'bk-cape-sunset': return cape('#ff963c','#961e6e','#ffe0ac');
  case 'bk-hat-crown': return box('<path d="M46 124L40 50L72 82L100 36L128 82L160 50L154 124Z" fill="#ffd34d" stroke="#8a5a0a" stroke-width="5" stroke-linejoin="round"/><rect x="46" y="120" width="108" height="20" rx="4" fill="#e8a820" stroke="#8a5a0a" stroke-width="4"/><circle cx="100" cy="102" r="9" fill="#a35cff"/><circle cx="70" cy="108" r="6" fill="#ff5c8a"/><circle cx="130" cy="108" r="6" fill="#5be0c0"/>','#ffd34d');
  case 'bk-hat-beanie': return box('<circle cx="100" cy="38" r="17" fill="#f7f1ff"/><path d="M48 122Q48 48 100 48Q152 48 152 122Z" fill="#8b3dff"/><path d="M74 58Q66 88 68 118M100 50V118M126 58Q134 88 132 118" stroke="#b98cff" stroke-width="4" fill="none"/><rect x="42" y="116" width="116" height="28" rx="10" fill="#5b25b5"/>','#8b3dff');
  case 'bk-aura-violet': return aura('#b366ff','#e6ccff');
  case 'bk-aura-frost': return aura('#8ce6ff','#ffffff');
  case 'bk-wings-angel': return wing('<path d="M94 92C70 34 40 22 12 32L26 46L14 56L34 66L24 80L48 86L42 102L66 104L62 122Q82 120 94 106Z" fill="#fff" stroke="#9fd4ff" stroke-width="4" stroke-linejoin="round"/>','#bfe6ff');
  case 'bk-wings-shadow': return wing('<path d="M94 90L58 24L12 36L38 56L14 84L44 82L36 120L62 100L68 134L94 108Z" fill="#1c1230" stroke="#a35cff" stroke-width="4" stroke-linejoin="round"/>','#a35cff');
  case 'biki-walk': return box('<g stroke="#5be0c0" stroke-width="11" stroke-linecap="round" fill="none"><path d="M100 70L94 108L68 140M94 108L124 132L122 152M100 74L66 66L52 40M100 74L134 92L160 76"/></g><circle cx="106" cy="46" r="18" fill="#e6fff8"/>','#5be0c0');
  case 'bk-moonwalk': return box('<g stroke="#8fa8ff" stroke-width="11" stroke-linecap="round" fill="none"><path d="M108 68L100 108L72 146M100 108L118 136L104 152M106 74L78 96M106 74L136 96"/></g><circle cx="112" cy="44" r="18" fill="#eef1ff"/><path d="M30 158H170" stroke="#eef1ff" stroke-width="5"/>','#8fa8ff');
  case 'bk-breakdance': return box('<g stroke="#ffb45e" stroke-width="11" stroke-linecap="round" fill="none"><path d="M100 118L100 74L56 34M100 74L148 40M100 112L66 150M100 112L136 150"/></g><circle cx="100" cy="140" r="17" fill="#fff1df"/>','#ffb45e');
  case 'biki-dance': return box('<g stroke="#ff6fae" stroke-width="11" stroke-linecap="round" fill="none"><path d="M128 66L98 108L70 148M98 108L84 150M122 72L140 104"/></g><circle cx="140" cy="46" r="18" fill="#ffe6f0"/><path d="M30 158H170" stroke="#ffe6f0" stroke-width="5"/>','#ff6fae');
  case 'bk-robot': return box('<g fill="#6fb6ff"><rect x="78" y="30" width="44" height="34" rx="6"/><rect x="74" y="70" width="52" height="48" rx="6"/><path d="M74 76H44V44H58V62H74ZM126 76H156V110H142V90H126Z"/><rect x="80" y="122" width="15" height="32"/><rect x="105" y="122" width="15" height="32"/></g><rect x="86" y="42" width="9" height="8" fill="#0b1830"/><rect x="105" y="42" width="9" height="8" fill="#0b1830"/>','#6fb6ff');
 }
 return '';
}
export { bikiArt };
