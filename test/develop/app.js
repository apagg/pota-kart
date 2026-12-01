// POTA Kart 0.13.4 bootstrap loader
(async()=>{
  const load=src=>new Promise((resolve,reject)=>{
    const s=document.createElement('script');
    s.src=src;
    s.onload=resolve;
    s.onerror=()=>reject(new Error('Kunne ikke laste '+src));
    document.head.appendChild(s);
  });
  try{
    await load('pota-cache-bootstrap.js');
    await load('diagnostics.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('geojson-utils.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('geometry-topology.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('map-colors.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('geometry-atlas.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('map-setup.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('map-layers.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('gps-controller.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('polygon-layer-utils.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('pota-activation.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('park-info-ui.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('app-text-utils.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('norway-park-registry.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('sweden-park-registry.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('geometry-format-utils.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('sweden-heritage-registry.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('app-core.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('park-diagnostics.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('park-selection-state.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('pota-park-loader.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('park-selection-controller.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('pota-startup.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('mobile-ui.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('desktop-ui.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    await load('park-activations.js?v=eb526ec569e0f9d7507602a09abff76c1020faca');
    initializeStartupPosition();
  }catch(e){
    const el=document.getElementById('status');
    if(el)el.textContent='Oppstartsfeil: '+e.message;
    const error=document.getElementById('startupError');
    if(error){error.textContent='Oppstartsfeil: '+e.message;error.hidden=false;}
    if(typeof potaDiagnostics!=='undefined')potaDiagnostics.report('startup',e,'error');
    else console.error(e);
  }finally{
    // Enable the static responsive UI after its interaction handlers are ready.
    document.documentElement.classList.remove('ui-loading');
  }
})();
