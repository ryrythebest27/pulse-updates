/** The relay accepts no executable URLs, meshes, wallet data, tokens or arbitrary message types. */
export const LIMITS = Object.freeze({inbound:8192,outbound:65536,depth:7,nodes:512,sockets:256,unauth:32,room:128,board:50,accounts:4096,authMs:60000,staleMs:90000,sessionMs:43200000,cacheMs:43200000});
export const UUID=/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
export const ROOM=/^[0-9a-f]{32}$/;
export const NAME=/^[A-Za-z0-9_]{1,16}$/;
export const CATALOG=Object.freeze({
  hat:Object.freeze(['','fern_cap','circuit_crown','cloud_bucket','meadow_bloom']),
  glasses:Object.freeze(['','copper_rounds','sunset_shades','circuit_visor','starlight_specs']),
  cape:Object.freeze(['','sunrise_cape','tidal_cape','moss_cape','orbit_cape']),
  pet:Object.freeze(['','pocket_fox','honey_drone','moss_golem','prism_wisp'])
});
export function emptyLook(){return {hat:'',glasses:'',cape:'',pet:''};}
export function exact(value,keys){if(!value||typeof value!=='object'||Array.isArray(value)||Object.keys(value).length!==keys.length||keys.some(key=>!Object.hasOwn(value,key)))throw new Error('protocol');return value;}
export function look(value){exact(value,Object.keys(CATALOG));for(const slot of Object.keys(CATALOG))if(typeof value[slot]!=='string'||!CATALOG[slot].includes(value[slot]))throw new Error('protocol');return {hat:value.hat,glasses:value.glasses,cape:value.cape,pet:value.pet};}
export function finite(value,min,max,integer=false){if(typeof value!=='number'||!Number.isFinite(value)||value<min||value>max||integer&&!Number.isSafeInteger(value))throw new Error('protocol');return value;}

/** A bounded parser rejects duplicate keys before JSON.parse could erase evidence of them. */
export function parseJSON(source,maxBytes=LIMITS.inbound,maxNodes=LIMITS.nodes){
  if(typeof source!=='string'||source.length>maxBytes||new TextEncoder().encode(source).length>maxBytes)throw new Error('protocol');
  let at=0,nodes=0;
  const ws=()=>{while(at<source.length&&/[\t\n\r ]/.test(source[at]))at++;};
  const string=()=>{const start=at++;while(at<source.length){const c=source[at++];if(c==='"'){const value=JSON.parse(source.slice(start,at));if(/[\uD800-\uDBFF](?![\uDC00-\uDFFF])|(?<![\uD800-\uDBFF])[\uDC00-\uDFFF]/u.test(value))throw new Error('protocol');return value;}if(c==='\\')at++;if(c<' ')throw new Error('protocol');}throw new Error('protocol');};
  const value=depth=>{
    if(depth>LIMITS.depth||++nodes>maxNodes)throw new Error('protocol');ws();const c=source[at];
    if(c==='"')return string();
    if(c==='{'){at++;ws();const result=Object.create(null);if(source[at]==='}'){at++;return result;}for(;;){ws();if(source[at]!=='"')throw new Error('protocol');const key=string();if(Object.hasOwn(result,key)||['__proto__','prototype','constructor'].includes(key))throw new Error('protocol');ws();if(source[at++]!==':')throw new Error('protocol');result[key]=value(depth+1);ws();const end=source[at++];if(end==='}')return result;if(end!==',')throw new Error('protocol');}}
    if(c==='['){at++;ws();const result=[];if(source[at]===']'){at++;return result;}for(;;){if(result.length>=256)throw new Error('protocol');result.push(value(depth+1));ws();const end=source[at++];if(end===']')return result;if(end!==',')throw new Error('protocol');}}
    for(const [word,result] of [['true',true],['false',false],['null',null]])if(source.startsWith(word,at)){at+=word.length;return result;}
    const number=/^-?(?:0|[1-9][0-9]*)(?:\.[0-9]+)?(?:[eE][+-]?[0-9]+)?/.exec(source.slice(at));if(number){at+=number[0].length;const result=Number(number[0]);if(!Number.isFinite(result))throw new Error('protocol');return result;}throw new Error('protocol');
  };
  const result=value(0);ws();if(at!==source.length)throw new Error('protocol');return result;
}
export function message(raw){
  const data=parseJSON(raw);if(!data||typeof data.t!=='string')throw new Error('protocol');
  const fields={auth:['t','v','uuid','key','keySig','keyExpires','sig'],room:['t','room'],look:['t','look'],chat:['t','text'],score:['t','tier','log','flight'],boards:['t'],ping:['t']};
  if(!fields[data.t])throw new Error('protocol');exact(data,fields[data.t]);
  switch(data.t){
    case 'auth':if(data.v!==1||typeof data.uuid!=='string'||!UUID.test(data.uuid)||typeof data.key!=='string'||typeof data.keySig!=='string'||typeof data.sig!=='string')throw new Error('protocol');finite(data.keyExpires,0,4102444800000,true);break;
    case 'room':if(typeof data.room!=='string'||data.room!==''&&!ROOM.test(data.room))throw new Error('protocol');break;
    case 'look':data.look=look(data.look);break;
    case 'chat':if(typeof data.text!=='string'||data.text.length<1||data.text.length>240)throw new Error('protocol');break;
    case 'score':finite(data.tier,0,40,true);finite(data.log,-1e12,1e12);finite(data.flight,0,1e6,true);break;
  }return data;
}
