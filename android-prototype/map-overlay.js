// Android-only map integration. The message listener is restricted to the local main frame.
(()=>{
 let layer,section,catalogKey='',suppressGps=false,pendingGps=null,pendingOptions=null,sequence=0;
 const viewKey='pota-android-view-v1';
 let saving=false,saveTimer;
 const saveView=()=>{if(saving||!restored)return;try{localStorage.setItem(viewKey,JSON.stringify(window.potaAndroidCaptureDatasetState()));}catch(e){}};
 const scheduleSave=()=>{clearTimeout(saveTimer);saveTimer=setTimeout(saveView,150);};
 const send=data=>window.PotaNative?.postMessage(JSON.stringify(data));
 function setup(){
  if(section)return;
  section=document.createElement('details');section.id='androidTrackSettings';section.className='color-settings';
  section.innerHTML='<summary>Spor</summary><label class="track-option"><input type="checkbox" id="androidRecordAllSpeeds"><span>Lagre spor over 10 km/t</span></label><p class="small" id="androidSpeedHelp"></p><label class="track-option"><input type="checkbox" id="androidAutoStop"><span>Slå av GPS automatisk etter 30 minutter</span></label><p class="small">Slår av GPS ved 30 minutter uten bevegelse eller brukbart signal, også med skjermen av. Sporene beholdes. Slå på GPS igjen manuelt. Dyp batterisparing kan forsinke stopp.</p><p class="small">Spor lagres automatisk når GPS er på. Siste spor vises alltid; velg eldre spor i tillegg.</p><p id="androidTrackStatus" class="small" role="status"></p><div id="androidTrackList"></div><p class="small">Siste spor er rødt. Valgte eldre spor er lilla. Spor lagres på telefonen; eksporter dem før avinstallering.</p>';
  const style=document.createElement('style');style.textContent='#androidTrackSettings{margin:0 0 12px}#androidTrackSettings .track-option{display:flex;gap:10px;align-items:center;font-size:14px;line-height:1.4;min-height:48px}#androidTrackSettings .track-option input{flex:0 0 auto;width:22px;height:22px;margin:0}#androidTrackList .track-row{padding:10px 0;border-top:1px solid #dbe2ea}#androidTrackList label{display:flex;align-items:flex-start;gap:10px;font-size:14px;line-height:1.5}#androidTrackList input{flex:0 0 auto;width:22px;height:22px;margin:0}#androidTrackList .track-actions{display:flex;gap:8px;margin:6px 0 0 32px}#androidTrackList button{min-height:40px;padding:6px 12px}';document.head.append(style);
  for(const [id,key] of [['androidRecordAllSpeeds','recordAllSpeeds'],['androidAutoStop','autoStop']]){
   const check=section.querySelector('#'+id);check.onchange=()=>{pendingOptions={token:Date.now()+'-'+(++sequence)};send({command:'setting',key,enabled:check.checked,...pendingOptions});};
  }
  document.getElementById('trackSettingsSlot').appendChild(section);
  const rotation=document.createElement('label');rotation.className='track-option';rotation.style.cssText='display:flex;align-items:center;gap:10px;min-height:48px';rotation.innerHTML='<input type="checkbox" id="androidScreenRotation"><span>Automatisk skjermrotasjon</span>';document.getElementById('mapSettings').append(rotation);const rotationCheck=rotation.querySelector('input');rotationCheck.onchange=()=>{pendingOptions={token:Date.now()+'-'+(++sequence)};send({command:'setting',key:'screenRotation',enabled:rotationCheck.checked,...pendingOptions});};
  const diagnostics=document.createElement('button');
  diagnostics.type='button';
  diagnostics.id='androidExportDiagnostics';
  diagnostics.textContent='Eksporter diagnoselogg';
  diagnostics.onclick=()=>send({command:'exportDiagnostics'});
  const help=document.createElement('p');
  help.className='small';
  help.textContent='GPS-hendelser, fart og nøyaktighet lagres lokalt uten koordinater. De eldste oppføringene slettes automatisk.';
  const list=document.getElementById('androidTrackList');
  list.before(diagnostics,help);
  const retry=document.createElement('button');retry.type='button';retry.id='androidRetryGps';retry.textContent='Gjenoppta GPS-sporing';retry.onclick=()=>send({command:'retryGps'});section.insertBefore(retry,document.getElementById('androidTrackList'));
  map.on('moveend zoomend',scheduleSave);multiMode.addEventListener('change',scheduleSave);document.addEventListener('pota:selection',scheduleSave);document.addEventListener('pota:gps',scheduleSave);document.addEventListener('visibilitychange',()=>{if(document.hidden)saveView();});window.addEventListener('pagehide',saveView);
  const status=document.createElement('p');status.id='androidParkDataStatus';status.className='small';status.setAttribute('role','status');document.getElementById('mapSettings').append(status);
  document.addEventListener('pota:gps',e=>{
   if(suppressGps)return;
   // Dragging only pauses following. Recording follows the active GPS watch.
   const enabled=!!e.detail.active;
   if(enabled===(pendingGps?.enabled??window.potaAndroidGpsEnabled))return;
   pendingGps={enabled,token:Date.now()+'-'+(++sequence)};send({command:'gps',...pendingGps});
  });
 }
 window.potaAndroidStopGps=reason=>{
  pendingGps=null;window.potaAndroidGpsEnabled=false;suppressGps=true;
  try{if(typeof stopGps==='function')stopGps();}finally{suppressGps=false;}
  const text=document.getElementById('gpsStatus');if(text&&reason)text.textContent=reason;
 };
 window.potaAndroidCaptureDatasetState=()=>({center:[map.getCenter().lat,map.getCenter().lng],zoom:map.getZoom(),refs:[...selectedParks.keys()],multi:multiMode.checked,last:lastSelectedRef,following:gpsFollowing,settings:document.getElementById('infoPanel').dataset.mobileView==='settings',open:[...document.querySelectorAll('#infoPanel details[open]')].map(x=>x.id),search:document.getElementById('q').value,call:document.getElementById('activationCallInput').value});
 let restored=false,followingAfterReload=null;
 async function restoreDatasetView(){
  if(restored)return;restored=true;let state=window.potaDatasetRestoreState;try{state ||= JSON.parse(localStorage.getItem(viewKey)||'null');}catch(e){}if(!state)return;saving=true;window.potaDatasetRestoreState=null;followingAfterReload=state.following!==false;
  startupViewState.interacted=true;startupViewState.settled=true;
  if(Array.isArray(state.center)&&state.center.length===2&&state.center.every(Number.isFinite)&&Number.isFinite(state.zoom))map.setView(state.center,state.zoom,{animate:false});
  if(typeof state.multi==='boolean'&&multiMode.checked!==state.multi){
   multiMode.checked=state.multi;
   multiMode.dispatchEvent(new Event('change'));
  }
  for(const ref of state.refs||[]){const p=pota.find(x=>x.reference===ref);if(p)await showLink(p,false,false)}
  const last=pota.find(x=>x.reference===state.last);if(last)await showLink(last,false,false);
  document.getElementById('q').value=state.search||'';document.getElementById('activationCallInput').value=state.call||'';
  for(const id of state.open||[]){const el=document.getElementById(id);if(el?.tagName==='DETAILS')el.open=true;}
  if(state.settings)document.getElementById('mobileSettings').click();
  saving=false;saveView();
 }
 function updateSettings(data){
  document.getElementById('androidParkDataStatus').textContent=data.parkDataStatus||'Parkdata som fulgte appen';
  if(!pendingOptions||pendingOptions.token===data.optionsToken){
   pendingOptions=null;
   document.getElementById('androidRecordAllSpeeds').checked=!!data.options?.recordAllSpeeds;
   document.getElementById('androidAutoStop').checked=data.options?.autoStop!==false;
   document.getElementById('androidScreenRotation').checked=!!data.options?.screenRotation;
   document.getElementById('androidSpeedHelp').textContent=data.options?.recordAllSpeeds?'Alle hastigheter lagres. Ingen ventetid etter kjøring.':'Punkter over 10 km/t utelates. Etter kjøring kreves minst 90 sekunder og 50 meters bevegelse før lagring gjenopptas.';
  }
  const speed=Number.isFinite(data.speed)?' · '+data.speed.toLocaleString('nb-NO',{maximumFractionDigits:1})+' km/t':'';
  document.getElementById('androidTrackStatus').textContent=(data.recording?data.status+' · '+data.points+' punkter':data.gps?'Starter GPS-opptak…':(data.status&&data.status!=='Klar'?data.status:'GPS av – lagrede spor vises i kartet'))+speed;
  document.getElementById('androidRetryGps').hidden=!!data.recording&&data.status?.startsWith('Registrerer');
  const catalog=data.catalog||[],key=JSON.stringify(catalog);
  if(key===catalogKey)return;catalogKey=key;
  const list=document.getElementById('androidTrackList');list.replaceChildren();
  if(!catalog.length){const p=document.createElement('p');p.className='small';p.textContent='Ingen lagrede spor ennå. Slå på GPS i kartet for å begynne.';list.append(p);}
  for(const track of catalog){
   const row=document.createElement('div');row.className='track-row';row.dataset.trackId=track.id;
   const label=document.createElement('label'),check=document.createElement('input'),text=document.createElement('span');
   check.type='checkbox';check.checked=track.selected;check.disabled=track.latest||!track.points;check.setAttribute('aria-label','Vis spor fra '+new Date(track.time).toLocaleString('nb-NO'));
   check.onchange=()=>send({command:'select',id:track.id,selected:check.checked});
   text.textContent=new Date(track.time).toLocaleString('nb-NO')+' · '+track.points+' punkter'+(track.latest?' · Siste spor – vises alltid':'')+(track.active?' · Pågående':'');
   label.append(check,text);row.append(label);
   const actions=document.createElement('div');actions.className='track-actions';
   for(const [command,title] of [['export','Eksporter GPX'],['delete','Slett']]){
    const button=document.createElement('button');button.type='button';button.textContent=title;button.disabled=command==='delete'&&track.active||command==='export'&&!track.points;button.onclick=()=>send({command,id:track.id});actions.append(button);
   }
   row.append(actions);list.append(row);
  }
 }
 window.potaAndroidApplyTracks=data=>{
  if(document.documentElement.classList.contains('ui-loading')||typeof map==='undefined'||typeof L==='undefined'||typeof geometryAtlas==='undefined'||!geometryAtlas.ready||typeof locateUser!=='function')return false;
  setup();updateSettings(data);void restoreDatasetView();
  // Do not let an older asynchronous payload undo a GPS click awaiting its acknowledgement.
  if(!pendingGps||pendingGps.token===data.gpsToken){
   pendingGps=null;window.potaAndroidGpsEnabled=data.gps;
   if(!data.gps)followingAfterReload=null;
   suppressGps=true;
   try{if(data.gps&&gpsWatchId===null){locateUser();if(followingAfterReload===false){gpsFollowing=false;syncGpsControl(!lastGps);}followingAfterReload=null;}else if(!data.gps&&gpsWatchId!==null)stopGps();}finally{suppressGps=false;}
  }
  if(!map.getPane('androidTrackPane')){map.createPane('androidTrackPane');map.getPane('androidTrackPane').style.zIndex=645;map.getPane('androidTrackPane').style.pointerEvents='none';}
  layer ||= L.featureGroup().addTo(map);layer.clearLayers();
  for(const track of data.tracks||[]){
   const color=track.latest?'#dc2626':'#7c3aed';
   for(const segment of track.segments||[]){
    if(!segment.length)continue;
    const style={pane:'androidTrackPane',interactive:false,lineCap:'round',lineJoin:'round'};
    if(segment.length>1){L.polyline(segment,{...style,color:'#ffffff',weight:7,opacity:.95}).addTo(layer);L.polyline(segment,{...style,color,weight:4,opacity:1}).addTo(layer);}
    L.circleMarker(segment[0],{...style,radius:4,color:'#fff',weight:2,fillColor:color,fillOpacity:1}).addTo(layer);
   }
  }
  window.potaAndroidTrackState={ids:(data.tracks||[]).map(t=>t.id),tracks:data.tracks?.length||0,segments:(data.tracks||[]).reduce((n,t)=>n+t.segments.length,0),points:(data.tracks||[]).reduce((n,t)=>n+t.segments.reduce((a,s)=>a+s.length,0),0)};
  if(!saving)saveView();
  if(data.fit&&layer.getLayers().length){const b=layer.getBounds();if(b.isValid())map.fitBounds(b.pad(.15),{maxZoom:17,animate:false});}
  return true;
 };
 window.potaAndroidResize=()=>{const center=map.getCenter(),zoom=map.getZoom();map.invalidateSize({pan:false});map.setView(center,zoom,{animate:false});};
 send({command:'ready'});
})();
