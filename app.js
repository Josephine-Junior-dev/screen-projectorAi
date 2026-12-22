(()=>{'use strict';
const $=s=>document.querySelector(s);
const video=$('#video'),wrap=$('#videoWrap'),file=$('#videoFile');
let url=null,ctx=null,source=null,filter=null,gain=null,wallStream=null;\nlet cornerMode=false,wallCorners=[];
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
const cornerCanvas=$('#wallPoints'),cornerCtx=cornerCanvas.getContext('2d');
function drawWallCorners(){
 const box=$('#scannerFrame').getBoundingClientRect(),dpr=window.devicePixelRatio||1;
 cornerCanvas.width=Math.round(box.width*dpr);cornerCanvas.height=Math.round(box.height*dpr);
 cornerCanvas.style.width=box.width+'px';cornerCanvas.style.height=box.height+'px';
 cornerCtx.setTransform(dpr,0,0,dpr,0,0);cornerCtx.clearRect(0,0,box.width,box.height);
 if(!wallCorners.length)return;
 cornerCtx.strokeStyle='#51e0d0';cornerCtx.fillStyle='#51e0d0';cornerCtx.lineWidth=2;
 cornerCtx.beginPath();wallCorners.forEach((p,i)=>i?cornerCtx.lineTo(p.x*box.width,p.y*box.height):cornerCtx.moveTo(p.x*box.width,p.y*box.height));
 if(wallCorners.length===4)cornerCtx.closePath();cornerCtx.stroke();
 wallCorners.forEach((p,i)=>{const x=p.x*box.width,y=p.y*box.height;cornerCtx.beginPath();cornerCtx.arc(x,y,7,0,Math.PI*2);cornerCtx.fill();cornerCtx.fillStyle='#07111c';cornerCtx.font='bold 10px sans-serif';cornerCtx.fillText(String(i+1),x-3,y+3);cornerCtx.fillStyle='#51e0d0'});
}
function polygonArea(points){let a=0;for(let i=0;i<points.length;i++){const p=points[i],q=points[(i+1)%points.length];a+=p.x*q.y-q.x*p.y}return Math.abs(a/2)}
function finishWallCalibration(){
 if(wallCorners.length!==4)return;
 const [tl,tr,br,bl]=wallCorners;
 const top=Math.hypot(tr.x-tl.x,tr.y-tl.y),bottom=Math.hypot(br.x-bl.x,br.y-bl.y);
 const left=Math.hypot(bl.x-tl.x,bl.y-tl.y),right=Math.hypot(br.x-tr.x,br.y-tr.y);
 const area=polygonArea(wallCorners)*100;
 const ratio=((top+bottom)/(left+right)).toFixed(2);
 const skew=(Math.abs(top-bottom)/Math.max(top,bottom)*100).toFixed(1);
 const profile={corners:wallCorners,areaPercent:area,aspectEstimate:Number(ratio),topBottomSkewPercent:Number(skew),savedAt:new Date().toISOString()};
 try{localStorage.setItem('spai_wall_profile',JSON.stringify(profile))}catch(e){}
 $('#geometryResults').innerHTML='<b>Wall frame captured · '+area.toFixed(1)+'% of camera view</b><span>Top/bottom width-to-height estimate: '+ratio+' · Top-to-bottom width difference: '+skew+'%</span><span>Four corner coordinates saved on this device. Use this as a framing reference; camera perspective means these are not real-world centimetres.</span>';
 $('#scanState').textContent='WALL FRAME SAVED';cornerMode=false;$('#markCorners').textContent='Re-mark corners';
}
$('#markCorners').onclick=()=>{cornerMode=true;wallCorners=[];$('#geometryResults').innerHTML='<b>Tap four wall corners</b><span>Tap top-left, top-right, bottom-right, then bottom-left inside the camera view.</span>';$('#markCorners').textContent='Tap corners now';drawWallCorners()};
$('#clearCorners').onclick=()=>{wallCorners=[];cornerMode=false;drawWallCorners();try{localStorage.removeItem('spai_wall_profile')}catch(e){}$('#geometryResults').innerHTML='<b>Wall geometry cleared</b><span>Mark the four corners again to create a new local calibration profile.</span>';$('#markCorners').textContent='Mark 4 wall corners'};
$('#scannerFrame').addEventListener('click',e=>{
 if(!cornerMode||!wallStream)return;
 const r=$('#scannerFrame').getBoundingClientRect(),x=(e.clientX-r.left)/r.width,y=(e.clientY-r.top)/r.height;
 if(x<0||x>1||y<0||y>1)return;
 wallCorners.push({x,y});drawWallCorners();
 if(wallCorners.length===4)finishWallCalibration();
});

start.onclick=async()=>{if(!navigator.mediaDevices?.getUserMedia){$('#scanResults').innerHTML='<b>Camera unavailable</b><span>Open this site in a modern browser over HTTPS and allow camera access.</span>';return}
try{wallStream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});camera.srcObject=wallStream;await camera.play();$('#scannerFrame').classList.add('scanning');$('#scannerPlaceholder').hidden=true;$('#scanState').textContent='SCANNING';start.disabled=true;analyse.disabled=false;stop.disabled=false;$('#markCorners').disabled=false;$('#clearCorners').disabled=false;$('#scanResults').innerHTML='<b>Camera is ready</b><span>Frame a clear section of wall, avoid pointing directly at a light, then analyse.</span>'}
catch(err){$('#scanResults').innerHTML='<b>Could not open camera</b><span>'+((err&&err.name==='NotAllowedError')?'Camera permission was denied. Allow camera access in your browser settings.':'Camera access failed. Check that another app is not using the camera.')+'</span>'}};
analyse.onclick=()=>{if(!camera.videoWidth)return;const c=document.createElement('canvas');c.width=64;c.height=36;const x=c.getContext('2d',{willReadFrequently:true});x.drawImage(camera,0,0,c.width,c.height);const d=x.getImageData(0,0,c.width,c.height).data;let total=0;for(let i=0;i<d.length;i+=4)total+=.2126*d[i]+.7152*d[i+1]+.0722*d[i+2];const avg=total/(d.length/4);let label,advice;if(avg<65){label='Low light';advice='The camera sees a dim scene. Reduce room lighting if you are preparing a projection setup.'}else if(avg<145){label='Moderate light';advice='Some ambient light is present. Darkening the room may improve contrast on a real projector.'}else{label='Bright scene';advice='The camera sees a bright scene. Check for windows or lamps washing out the wall.'}$('#scanResults').innerHTML='<b>'+label+' · '+Math.round(avg)+'/255 estimated brightness</b><span>'+advice+'</span><span class="note">This is an approximate camera-frame brightness reading, not a calibrated light measurement or wall-size measurement.</span>';$('#scanState').textContent='ANALYSIS READY'};
function stopCamera(){if(wallStream){wallStream.getTracks().forEach(t=>t.stop());wallStream=null}camera.srcObject=null;$('#scannerFrame').classList.remove('scanning');$('#scannerPlaceholder').hidden=false;$('#scanState').textContent='CAMERA OFF';cornerMode=false;start.disabled=false;analyse.disabled=true;stop.disabled=true}
stop.onclick=stopCamera;window.addEventListener('pagehide',stopCamera);
window.addEventListener('resize',drawWallCorners);\ntry{const saved=JSON.parse(localStorage.getItem('spai_wall_profile')||'null');if(saved&&saved.corners){wallCorners=saved.corners;$('#geometryResults').innerHTML='<b>Saved wall frame available</b><span>Previously captured corner profile is stored locally. Start camera to view it again.</span>'}}catch(e){}\nif('serviceWorker'in navigator&&location.protocol.startsWith('http'))window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));
})();