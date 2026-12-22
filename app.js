(()=>{'use strict';
const $=s=>document.querySelector(s);
const video=$('#video'),wrap=$('#videoWrap'),file=$('#videoFile');
let url=null,ctx=null,source=null,filter=null,gain=null,wallStream=null;
$('#pickVideo').addEventListener('click',()=>file.click());
file.addEventListener('change',()=>{const f=file.files&&file.files[0];if(!f)return;if(url)URL.revokeObjectURL(url);url=URL.createObjectURL(f);video.src=url;video.load();wrap.classList.add('loaded');$('#playerState').textContent='READY TO PLAY';video.play().catch(()=>{});});
video.addEventListener('play',()=>$('#playerState').textContent='PLAYING');
video.addEventListener('pause',()=>$('#playerState').textContent=video.ended?'FINISHED':'PAUSED');
$('#playBtn').onclick=()=>{if(!video.src){file.click();return}video.paused?video.play():video.pause()};
$('#fullBtn').onclick=()=>{if(!video.src)return;const el=wrap;if(el.requestFullscreen)el.requestFullscreen();else if(video.webkitEnterFullscreen)video.webkitEnterFullscreen()};
$('#pipBtn').onclick=async()=>{if(!video.src)return;try{if(document.pictureInPictureElement)await document.exitPictureInPicture();else if(document.pictureInPictureEnabled)await video.requestPictureInPicture();else alert('Picture-in-picture is not supported by this browser.')}catch(e){alert('Picture-in-picture is unavailable for this video.')}};
// Optical engineering calculator: thin-lens approximation, distances in millimetres.
const opticalOut=$('#opticsOutput');
function calculateOptics(){
 const v=Number($('#wallDistance').value)*10;
 const u=Number($('#objectDistance').value);
 const w=Number($('#screenWidth').value);
 if(!Number.isFinite(v)||!Number.isFinite(u)||!Number.isFinite(w)||v<=0||u<=0||w<=0){opticalOut.innerHTML='<b>Check your measurements</b><span>All three values must be positive numbers.</span>';return null}
 const f=(u*v)/(u+v), m=v/u, projected=w*m;
 const result={focalLengthMm:f,magnification:m,projectedWidthCm:projected,objectDistanceMm:u,imageDistanceMm:v};
 opticalOut.innerHTML='<b>Estimated optical design</b><span>Required thin-lens focal length: <strong>'+f.toFixed(2)+' mm</strong></span><span>Image magnification: <strong>'+m.toFixed(1)+'×</strong></span><span>Approximate projected image width: <strong>'+projected.toFixed(1)+' cm</strong></span><span>Lens-to-screen spacing: '+u.toFixed(1)+' mm · Lens-to-wall distance: '+v.toFixed(0)+' mm</span><span class="note">Ideal thin-lens calculation only. Real lens aberrations, focus tolerance, lens aperture, brightness, heat, alignment and inverted image orientation must be tested physically.</span>';
 return result;
}
$('#calculateOptics').onclick=calculateOptics;
$('#resetOptics').onclick=()=>{$('#wallDistance').value=200;$('#objectDistance').value=25;$('#screenWidth').value=7;opticalOut.innerHTML='<b>Measurements reset</b><span>Calculate again when ready.</span>'};
$('#projectAttempt').onclick=()=>{const r=calculateOptics();if(!r)return;alert('Optical design calculated. A physical convex lens, stable mount and bright optical source/display arrangement must be installed before a real wall projection is possible. This phone alone cannot project the video.');};

// Projection output renderer: prepares a fullscreen, correctly framed video signal.
const outCanvas=$('#projectionCanvas'),outCtx=outCanvas.getContext('2d');
let outputRunning=false,outputFrame=0;
function renderProjectionFrame(){
 if(!outputRunning)return;
 const ratio=$('#wallRatio').value.split('/').map(Number),rot=Number($('#imageRotation').value),mirror=$('#mirrorOutput').checked;
 const landscape=ratio[0]>=ratio[1],baseW=1920,baseH=Math.round(1920*ratio[1]/ratio[0]);
 const targetW=landscape?baseW:Math.round(1080*ratio[0]/ratio[1]),targetH=landscape?baseH:1080;
 if(outCanvas.width!==targetW||outCanvas.height!==targetH){outCanvas.width=targetW;outCanvas.height=targetH}
 $('#outputStage').style.aspectRatio=ratio[0]+'/'+ratio[1];
 outCtx.fillStyle='#000';outCtx.fillRect(0,0,outCanvas.width,outCanvas.height);
 if(video.readyState>=2 && video.videoWidth){
  const cw=outCanvas.width,ch=outCanvas.height;
  outCtx.save();outCtx.translate(cw/2,ch/2);outCtx.rotate(rot*Math.PI/180);if(mirror)outCtx.scale(-1,1);
  const rw=(rot===90||rot===270)?ch:cw,rh=(rot===90||rot===270)?cw:ch;
  const scale=Math.min(rw/video.videoWidth,rh/video.videoHeight);
  const dw=video.videoWidth*scale,dh=video.videoHeight*scale;
  outCtx.drawImage(video,-dw/2,-dh/2,dw,dh);outCtx.restore();
  $('#outputPlaceholder').hidden=true;
 }else{$('#outputPlaceholder').hidden=false}
 outputFrame=requestAnimationFrame(renderProjectionFrame);
}
async function startProjectionOutput(){
 if(!video.src){file.click();$('#outputState').textContent='SELECT VIDEO';return}
 outputRunning=true;$('#outputState').textContent='OUTPUT READY';
 $('#outputStage').classList.add('active');
 if(video.paused)await video.play().catch(()=>{});
 renderProjectionFrame();
 const stage=$('#outputStage');
 try{if(stage.requestFullscreen)await stage.requestFullscreen();else if(stage.webkitRequestFullscreen)stage.webkitRequestFullscreen()}catch(e){}
}
function stopProjectionOutput(){
 outputRunning=false;cancelAnimationFrame(outputFrame);$('#outputStage').classList.remove('active');$('#outputState').textContent='STANDBY';
}
$('#startOutput').onclick=startProjectionOutput;
$('#stopOutput').onclick=stopProjectionOutput;
['wallRatio','imageRotation','mirrorOutput'].forEach(id=>$('#'+id).addEventListener('change',()=>{if(outputRunning){cancelAnimationFrame(outputFrame);renderProjectionFrame()}}));
document.addEventListener('fullscreenchange',()=>{if(!document.fullscreenElement&&outputRunning)stopProjectionOutput()});
window.addEventListener('pagehide',stopProjectionOutput);
function audioGraph(){if(ctx)return;const AC=window.AudioContext||window.webkitAudioContext;if(!AC)return;ctx=new AC();source=ctx.createMediaElementSource(video);filter=ctx.createBiquadFilter();filter.type='lowshelf';filter.frequency.value=180;gain=ctx.createGain();source.connect(filter).connect(gain).connect(ctx.destination)}
function updateAudio(){if(!video.src)return;try{audioGraph();if(ctx&&ctx.state==='suspended')ctx.resume();if(filter)filter.gain.value=$('#bassMode').checked?7:0;if(gain)gain.gain.value=$('#voiceMode').checked?1.15:1}catch(e){console.warn('Audio enhancement unavailable',e)}}
$('#bassMode').onchange=updateAudio;$('#voiceMode').onchange=updateAudio;
$('#volume').oninput=e=>{const v=Number(e.target.value);$('#volumeOut').textContent=v+'%';video.volume=v/100};
$('#connectHelp').onclick=$('#castHelp').onclick=()=>document.querySelector('.how').scrollIntoView({behavior:'smooth'});
const descriptions={Cinema:'Cinema mode: dim the room, use the largest supported display, and choose balanced sound with clear dialogue.',Football:'Football mode: choose a bright picture profile on your TV/projector and connect external speakers for fuller crowd sound.',Concert:'Concert mode: connect quality external speakers, keep volume within safe limits and enjoy the performance.',Family:'Family mode: use comfortable brightness, clear dialogue and a moderate listening level.'};
document.querySelectorAll('.mode').forEach(b=>b.onclick=()=>{document.querySelectorAll('.mode').forEach(x=>x.classList.remove('active'));b.classList.add('active');$('#assistantText').textContent=descriptions[b.dataset.mode]});
const camera=$('#wallCamera'),start=$('#startScan'),analyse=$('#analyseWall'),stop=$('#stopScan');
start.onclick=async()=>{if(!navigator.mediaDevices?.getUserMedia){$('#scanResults').innerHTML='<b>Camera unavailable</b><span>Open this site in a modern browser over HTTPS and allow camera access.</span>';return}
try{wallStream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});camera.srcObject=wallStream;await camera.play();$('#scannerFrame').classList.add('scanning');$('#scannerPlaceholder').hidden=true;$('#scanState').textContent='SCANNING';start.disabled=true;analyse.disabled=false;stop.disabled=false;$('#scanResults').innerHTML='<b>Camera is ready</b><span>Frame a clear section of wall, avoid pointing directly at a light, then analyse.</span>'}
catch(err){$('#scanResults').innerHTML='<b>Could not open camera</b><span>'+((err&&err.name==='NotAllowedError')?'Camera permission was denied. Allow camera access in your browser settings.':'Camera access failed. Check that another app is not using the camera.')+'</span>'}};
analyse.onclick=()=>{if(!camera.videoWidth)return;const c=document.createElement('canvas');c.width=64;c.height=36;const x=c.getContext('2d',{willReadFrequently:true});x.drawImage(camera,0,0,c.width,c.height);const d=x.getImageData(0,0,c.width,c.height).data;let total=0;for(let i=0;i<d.length;i+=4)total+=.2126*d[i]+.7152*d[i+1]+.0722*d[i+2];const avg=total/(d.length/4);let label,advice;if(avg<65){label='Low light';advice='The camera sees a dim scene. Reduce room lighting if you are preparing a projection setup.'}else if(avg<145){label='Moderate light';advice='Some ambient light is present. Darkening the room may improve contrast on a real projector.'}else{label='Bright scene';advice='The camera sees a bright scene. Check for windows or lamps washing out the wall.'}$('#scanResults').innerHTML='<b>'+label+' · '+Math.round(avg)+'/255 estimated brightness</b><span>'+advice+'</span><span class="note">This is an approximate camera-frame brightness reading, not a calibrated light measurement or wall-size measurement.</span>';$('#scanState').textContent='ANALYSIS READY'};
function stopCamera(){if(wallStream){wallStream.getTracks().forEach(t=>t.stop());wallStream=null}camera.srcObject=null;$('#scannerFrame').classList.remove('scanning');$('#scannerPlaceholder').hidden=false;$('#scanState').textContent='CAMERA OFF';start.disabled=false;analyse.disabled=true;stop.disabled=true}
stop.onclick=stopCamera;window.addEventListener('pagehide',stopCamera);
if('serviceWorker'in navigator&&location.protocol.startsWith('http'))window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));
})();