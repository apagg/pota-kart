// Native-to-web data only. There is no JavaScript interface exposing Android files.
(()=>{
 let layer;
 window.potaAndroidApplyTracks=data=>{
  if(typeof map==='undefined'||typeof L==='undefined'||typeof geometryAtlas==='undefined'||!geometryAtlas.ready)return false;
  if(!map.getPane('androidTrackPane')){map.createPane('androidTrackPane');map.getPane('androidTrackPane').style.zIndex=645;map.getPane('androidTrackPane').style.pointerEvents='none';}
  layer ||= L.featureGroup().addTo(map);layer.clearLayers();
  for(const track of data.tracks||[]){
   const color=track.active?'#dc2626':'#7c3aed';
   for(const segment of track.segments||[]){
    if(!segment.length)continue;
    const style={pane:'androidTrackPane',interactive:false,lineCap:'round',lineJoin:'round'};
    if(segment.length>1){L.polyline(segment,{...style,color:'#ffffff',weight:7,opacity:.95}).addTo(layer);L.polyline(segment,{...style,color,weight:4,opacity:1}).addTo(layer);}
    L.circleMarker(segment[0],{...style,radius:4,color:'#fff',weight:2,fillColor:color,fillOpacity:1}).addTo(layer);
   }
  }
  window.potaAndroidTrackState={tracks:data.tracks?.length||0,segments:(data.tracks||[]).reduce((n,t)=>n+t.segments.length,0),points:(data.tracks||[]).reduce((n,t)=>n+t.segments.reduce((a,s)=>a+s.length,0),0)};
  if(data.fit&&layer.getLayers().length){const b=layer.getBounds();if(b.isValid())map.fitBounds(b.pad(.15),{maxZoom:17,animate:false});}
  map.invalidateSize({pan:false});return true;
 };
})();
