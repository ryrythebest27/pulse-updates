// This conservative first filter is intentionally supplemented by the client's block/filter tools.
const terms=['nigger','nigga','faggot','kike','chink','tranny','retard','porn','hentai','sex','sexy','nudes','nude','dick','cock','pussy','blowjob','cum','fuck','fucking','fucked','shit'];
const separated=terms.map(term=>new RegExp('(?:^|[^a-z])'+term.split('').join('[^a-z]*')+'s?(?:$|[^a-z])','i'));
const threats=['killyou','killyourself','killu','murderyou','shootyou','stabyou','hurtyou'].map(term=>new RegExp('(?:^|[^a-z])'+term.split('').join('[^a-z]*')+'(?:$|[^a-z])','i'));
export function filterChat(raw){
  if(typeof raw!=='string'||/[\p{Cc}\p{Cf}\p{Cs}§]/u.test(raw))return null;
  const text=raw.normalize('NFKC').trim().replace(/\s+/gu,' ');if(!text||text.length>240)return null;
  if(/(?:https?:|www\.|discord\.(?:gg|com\/invite)|\b[a-z0-9-]+\.(?:com|net|gg|xyz|ru)\b)/i.test(text)||/(.)\1{6,}/u.test(text)||/\b(\w+)(?:\s+\1){3,}\b/i.test(text))return null;
  const folded=text.normalize('NFKD').replace(/\p{M}/gu,'').toLowerCase().replace(/[аɑαеεіιıοоρрсϲхχуυѕ]/g,c=>({'а':'a','ɑ':'a','α':'a','е':'e','ε':'e','і':'i','ι':'i','ı':'i','ο':'o','о':'o','ρ':'p','р':'p','с':'c','ϲ':'c','х':'x','χ':'x','у':'y','υ':'y','ѕ':'s'}[c])).replace(/[01345789@$!+]/g,c=>({'0':'o','1':'i','3':'e','4':'a','5':'s','7':'t','8':'b','9':'g','@':'a','$':'s','!':'i','+':'t'}[c]));
  if(separated.some(pattern=>pattern.test(folded))||threats.some(pattern=>pattern.test(folded))||/\b(?:kill|murder|shoot|stab|hurt)\s*(?:you|u|yourself|them|everyone)\b/i.test(folded)||/\b(?:kys|dox(?:x)?|swat(?:ting)?)\b/i.test(folded)||/^(?:i(?:will|gonna|amgoingto))?(?:kill|murder|shoot|stab|hurt)(?:you|u|yourself|them|everyone)$/.test(folded.replace(/[^a-z]/g,'')))return null;
  return text;
}
