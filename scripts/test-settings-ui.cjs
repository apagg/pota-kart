const {chromium}=require('playwright'),assert=require('node:assert/strict');
(async()=>{
 const browser=await chromium.launch(),page=await browser.newPage({viewport:{width:1280,height:900}}),errors=[];page.on('pageerror',e=>errors.push(e.message));
 await page.goto('http://127.0.0.1:8765');await page.waitForFunction(()=>typeof geometryAtlas!=='undefined'&&geometryAtlas.ready,null,{timeout:120000});
 await page.locator('#desktopSettings > summary').click();
 const groups=['userSettings','mapSettings','colorSettings','desktopHelp'];
 assert.deepEqual(await page.locator('#desktopSettings details > summary').allTextContents(),['Bruker','Kart','Kartfarger','Hjelp']);
 for(const id of groups)assert.equal(await page.locator('#'+id).evaluate(e=>e.open),false);
 assert.equal(await page.locator('#activationCallInput').isVisible(),false);await page.locator('#userSettings > summary').click();
 await page.fill('#activationCallInput','LB6BK');assert.equal(await page.locator('#userSettings #activationSettings').count(),1);
 await page.locator('#userSettings > summary').click();await page.locator('#mapSettings > summary').click();
 for(const id of ['countryFilter','baseMapSelect','parkDisplayMode','multiMode'])assert(await page.locator('#mapSettings #'+id).isVisible());
 await page.selectOption('#baseMapSelect','esri');assert.equal(await page.evaluate(()=>activeBase===baseLayers.esri),true);
 assert.equal(await page.locator('.mapkey').isVisible(),false);await page.locator('#desktopHelp > summary').click();assert(await page.locator('#desktopHelp .mapkey').isVisible());
 await page.locator('#desktopHelp > summary').click();await page.screenshot({path:'atlas-settings-desktop.png'});
 for(const width of [320,640,701,1280,390]){
  await page.setViewportSize({width,height:844});await page.waitForTimeout(100);
  for(const id of ['countryFilter','baseMapSelect','parkDisplayMode','multiMode','activationCallInput'])assert.equal(await page.locator('#'+id).count(),1);
  assert.equal(await page.locator('#activationCallInput').inputValue(),'LB6BK');assert.equal(await page.locator('#baseMapSelect').inputValue(),'esri');
  assert.equal(await page.locator('#mapSettings #baseMapSelect').count(),1);assert.equal(await page.locator('#desktopHelp .mapkey').count(),1);
 }
 await page.click('#mobileSettings');
 assert.deepEqual(await page.locator('#mobileSettingsContent > details > summary').allTextContents(),['Bruker','Kart','Kartfarger','Hjelp']);
 assert.equal(await page.locator('#mobileSettingsContent #mapSettings #baseMapSelect').isVisible(),true);
 await page.selectOption('#baseMapSelect','topo');assert.equal(await page.evaluate(()=>activeBase===baseLayers.topo),true);
 await page.locator('#mapSettings > summary').click();await page.locator('#userSettings > summary').click();assert(await page.locator('#activationCallInput').isVisible());
 await page.locator('#userSettings > summary').click();await page.screenshot({path:'atlas-settings-mobile.png'});
 await page.click('#mobileSheetClose');await page.click('#mobileLayers');assert.equal(await page.locator('#infoPanel').getAttribute('data-mobile-view'),'settings');
 assert(await page.locator('#mapSettings #baseMapSelect').isVisible());assert.equal(await page.locator('#mobileLayers').getAttribute('aria-expanded'),'true');
 await page.selectOption('#baseMapSelect','satellite');assert.equal(await page.evaluate(()=>activeBase===baseLayers.satellite),true);
 await page.reload();await page.waitForFunction(()=>geometryAtlas.ready,null,{timeout:120000});await page.click('#mobileSettings');
 assert.equal(await page.locator('#baseMapSelect').inputValue(),'satellite');assert.equal(await page.locator('#baseMapSelect').isVisible(),false);
 await page.locator('#mapSettings > summary').click();assert(await page.locator('#baseMapSelect').isVisible());
 assert.equal(await page.locator('.mapkey').isVisible(),false);await page.locator('#desktopHelp > summary').click();assert(await page.locator('#desktopHelp .mapkey').isVisible());
 assert.deepEqual(errors,[]);console.log('PASS settings: Bruker/Kart/Kartfarger/Hjelp, callsigns, basemap shortcut/persistence, legend under help and unique controls across PC/mobile');await browser.close();
})().catch(e=>{console.error(e);process.exit(1)});
