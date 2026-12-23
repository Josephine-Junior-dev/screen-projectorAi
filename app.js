(()=>{'use strict';
const $=s=>document.querySelector(s);
const video=$('#video'),wrap=$('#videoWrap'),file=$('#videoFile');
let url=null,ctx=null,source=null,filter=null,gain=null,wallStream=null;
let cornerMode=false,wallCorners=[];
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
const frameCanvas=document.createElement('canvas');frameCanvas.width=640;frameCanvas.height=360;
const frameCtx=frameCanvas.getContext('2d');
function affineMap(src,dst){
 const [p0,p1,p2]=src,[q0,q1,q2]=dst;
 const den=p0.x*(p1.y-p2.y)+p1.x*(p2.y-p0.y)+p2.x*(p0.y-p1.y);
 if(Math.abs(den)<1e-8)return null;
 const calc=(v0,v1,v2)=>[(v0*(p1.y-p2.y)+v1*(p2.y-p0.y)+v2*(p0.y-p1.y))/den,(v0*(p2.x-p1.x)+v1*(p0.x-p2.x)+v2*(p1.x-p0.x))/den,(v0*(p1.x*p2.y-p2.x*p1.y)+v1*(p2.x*p0.y-p0.x*p2.y)+v2*(p0.x*p1.y-p1.x*p0.y))/den];
 const X=calc(q0.x,q1.x,q2.x),Y=calc(q0.y,q1.y,q2.y);return [X[0],Y[0],X[1],Y[1],X[2],Y[2]];
}
function paintTriangle(ctx,src,sp,dp){
 const m=affineMap(sp,dp);if(!m)return;
 ctx.save();ctx.beginPath();ctx.moveTo(dp[0].x,dp[0].y);ctx.lineTo(dp[1].x,dp[1].y);ctx.lineTo(dp[2].x,dp[2].y);ctx.closePath();ctx.clip();ctx.setTransform(...m);ctx.drawImage(src,0,0);ctx.restore();
}
function paintWallQuad(ctx,w,h){
 let pts=wallCorners;
 if(pts.length!==4){try{pts=JSON.parse(localStorage.getItem('spai_wall_profile')||'{}').corners||[]}catch(e){pts=[]}}
 const invalid=validateWallQuad(pts);if(invalid){$('#warpStatus').innerHTML='<b>Saved wall shape is invalid</b><span>'+invalid+'</span>';return false}
 const [tl,tr,br,bl]=pts.map(p=>({x:p.x*w,y:p.y*h}));
 const a={x:0,y:0},b={x:640,y:0},c={x:640,y:360},d={x:0,y:360};
 paintTriangle(ctx,frameCanvas,[a,b,c],[tl,tr,br]);paintTriangle(ctx,frameCanvas,[a,c,d],[tl,br,bl]);
 $('#warpStatus').innerHTML='<b>Four-corner mapping preview active</b><span>Video is mapped into the saved wall outline. This is a visual geometry preview, not calibrated projector correction.</span>';return true;
}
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
  frameCtx.fillStyle='#000';frameCtx.fillRect(0,0,640,360);
  frameCtx.save();frameCtx.translate(320,180);frameCtx.rotate(rot*Math.PI/180);if(mirror)frameCtx.scale(-1,1);
  const rw=(rot===90||rot===270)?360:640,rh=(rot===90||rot===270)?640:360;
  const scale=Math.min(rw/video.videoWidth,rh/video.videoHeight);
  const dw=video.videoWidth*scale,dh=video.videoHeight*scale;
  frameCtx.drawImage(video,-dw/2,-dh/2,dw,dh);frameCtx.restore();
  let warped=false;if($('#useWallQuad').checked)warped=paintWallQuad(outCtx,cw,ch);
  if(!warped){outCtx.drawImage(frameCanvas,0,0,cw,ch);if(!$('#useWallQuad').checked)$('#warpStatus').innerHTML='<b>Standard output</b><span>Enable Apply saved wall shape to preview the four-corner mapping.</span>'}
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
['wallRatio','imageRotation','mirrorOutput','useWallQuad'].forEach(id=>$('#'+id).addEventListener('change',()=>{if(outputRunning){cancelAnimationFrame(outputFrame);renderProjectionFrame()}}));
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
const autoDetect=$('#autoDetectWall');let cvLoadPromise=null;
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
function validateWallQuad(points){
 if(!Array.isArray(points)||points.length!==4)return 'Mark all four corners.';
 const edges=points.map((p,i)=>Math.hypot(points[(i+1)%4].x-p.x,points[(i+1)%4].y-p.y));
 if(edges.some(v=>v<.04))return 'Two corners are too close. Mark each wall corner clearly.';
 const area=polygonArea(points);
 if(area<.02)return 'The selected wall area is too small. Move closer or mark a larger wall area.';
 const turns=points.map((p,i)=>{const q=points[(i+1)%4],r=points[(i+2)%4];return (q.x-p.x)*(r.y-q.y)-(q.y-p.y)*(r.x-q.x)});
 if(turns.some(v=>Math.abs(v)<.0005)||!(turns.every(v=>v>0)||turns.every(v=>v<0)))return 'Corners cross or form an uneven shape. Tap top-left, top-right, bottom-right, then bottom-left.';
 return '';
}
function finishWallCalibration(){
 if(wallCorners.length!==4)return;
 const problem=validateWallQuad(wallCorners);
 if(problem){$('#geometryResults').innerHTML='<b>Calibration needs correction</b><span>'+problem+'</span><span>Tap “Re-mark corners” and select the four wall corners in order.</span>';cornerMode=false;$('#markCorners').textContent='Re-mark corners';return}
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
try{wallStream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});camera.srcObject=wallStream;await camera.play();$('#scannerFrame').classList.add('scanning');$('#scannerPlaceholder').hidden=true;$('#scanState').textContent='SCANNING';start.disabled=true;analyse.disabled=false;stop.disabled=false;$('#markCorners').disabled=false;$('#clearCorners').disabled=false;autoDetect.disabled=false;$('#scanResults').innerHTML='<b>Camera is ready</b><span>Frame a clear section of wall, avoid pointing directly at a light, then analyse.</span>'}
catch(err){$('#scanResults').innerHTML='<b>Could not open camera</b><span>'+((err&&err.name==='NotAllowedError')?'Camera permission was denied. Allow camera access in your browser settings.':'Camera access failed. Check that another app is not using the camera.')+'</span>'}};
analyse.onclick=()=>{if(!camera.videoWidth)return;const c=document.createElement('canvas');c.width=64;c.height=36;const x=c.getContext('2d',{willReadFrequently:true});x.drawImage(camera,0,0,c.width,c.height);const d=x.getImageData(0,0,c.width,c.height).data;let total=0;for(let i=0;i<d.length;i+=4)total+=.2126*d[i]+.7152*d[i+1]+.0722*d[i+2];const avg=total/(d.length/4);let label,advice;if(avg<65){label='Low light';advice='The camera sees a dim scene. Reduce room lighting if you are preparing a projection setup.'}else if(avg<145){label='Moderate light';advice='Some ambient light is present. Darkening the room may improve contrast on a real projector.'}else{label='Bright scene';advice='The camera sees a bright scene. Check for windows or lamps washing out the wall.'}$('#scanResults').innerHTML='<b>'+label+' · '+Math.round(avg)+'/255 estimated brightness</b><span>'+advice+'</span><span class="note">This is an approximate camera-frame brightness reading, not a calibrated light measurement or wall-size measurement.</span>';$('#scanState').textContent='ANALYSIS READY'};

async function loadOpenCV(){
 if(window.cv&&window.cv.Mat)return window.cv;
 if(cvLoadPromise)return cvLoadPromise;
 cvLoadPromise=new Promise((resolve,reject)=>{
  const script=document.createElement('script');script.async=true;script.src='https://docs.opencv.org/4.x/opencv.js';
  const timer=setTimeout(()=>reject(new Error('Vision engine timed out. Use manual corner marking.')),25000);
  script.onload=()=>{const c=window.cv;if(c&&c.Mat){clearTimeout(timer);resolve(c)}else{c.onRuntimeInitialized=()=>{clearTimeout(timer);resolve(c)}}};
  script.onerror=()=>{clearTimeout(timer);reject(new Error('Vision engine could not load. Use manual corner marking.'))};
  document.head.appendChild(script);
 });
 return cvLoadPromise;
}
autoDetect.onclick=async()=>{
 if(!wallStream||!camera.videoWidth){$('#autoDetectStatus').innerHTML='<b>Start the camera first</b><span>Open the wall scanner, then try again.</span>';return}
 autoDetect.disabled=true;$('#autoDetectStatus').innerHTML='<b>Analysing wall edges…</b><span>Processing stays in this browser; camera frames are not uploaded.</span>';
 let mats=[];
 try{
  const cv=await loadOpenCV(),w=480,h=270,canvas=document.createElement('canvas');canvas.width=w;canvas.height=h;
  canvas.getContext('2d').drawImage(camera,0,0,w,h);
  const src=cv.imread(canvas),gray=new cv.Mat(),edges=new cv.Mat(),kernel=cv.Mat.ones(3,3,cv.CV_8U),contours=new cv.MatVector(),hierarchy=new cv.Mat();
  mats=[src,gray,edges,kernel,contours,hierarchy];
  cv.cvtColor(src,gray,cv.COLOR_RGBA2GRAY);cv.GaussianBlur(gray,gray,new cv.Size(5,5),0);cv.Canny(gray,edges,45,120);cv.dilate(edges,edges,kernel);
  cv.findContours(edges,contours,hierarchy,cv.RETR_LIST,cv.CHAIN_APPROX_SIMPLE);
  let best=null,bestArea=0;
  for(let i=0;i<contours.size();i++){
   const contour=contours.get(i),approx=new cv.Mat(),per=cv.arcLength(contour,true);
   cv.approxPolyDP(contour,approx,.025*per,true);
   if(approx.rows===4&&cv.isContourConvex(approx)){
    const area=Math.abs(cv.contourArea(approx));
    if(area>bestArea&&area>w*h*.035){
     const pts=[];for(let k=0;k<4;k++)pts.push({x:approx.intAt(k,0)/w,y:approx.intAt(k,1)/h});
     const cx=pts.reduce((a,p)=>a+p.x,0)/4,cy=pts.reduce((a,p)=>a+p.y,0)/4;
     pts.sort((a,b)=>Math.atan2(a.y-cy,a.x-cx)-Math.atan2(b.y-cy,b.x-cx));
     let first=0;for(let k=1;k<4;k++)if(pts[k].x+pts[k].y<pts[first].x+pts[first].y)first=k;
     let ordered=pts.slice(first).concat(pts.slice(0,first));
     if(ordered[1].x<ordered[3].x){const t=ordered[1];ordered[1]=ordered[3];ordered[3]=t}
     if(!validateWallQuad(ordered)){best=ordered;bestArea=area}
    }
   }
   approx.delete();contour.delete();
  }
  if(best){wallCorners=best;drawWallCorners();finishWallCalibration();$('#autoDetectStatus').innerHTML='<b>Wall outline suggested</b><span>Check the markers. Frames, windows, reflections and shadows can cause false detections. Re-mark manually if needed.</span>'}
  else $('#autoDetectStatus').innerHTML='<b>No reliable wall outline found</b><span>Include the full wall, improve lighting and reduce visual clutter, or mark the four corners manually.</span>';
 }catch(err){$('#autoDetectStatus').innerHTML='<b>Automatic detection unavailable</b><span>'+String(err.message||err)+'</span>'}
 finally{mats.forEach(m=>{if(m&&m.delete)m.delete()});autoDetect.disabled=false}
};

function stopCamera(){if(wallStream){wallStream.getTracks().forEach(t=>t.stop());wallStream=null}camera.srcObject=null;$('#scannerFrame').classList.remove('scanning');$('#scannerPlaceholder').hidden=false;$('#scanState').textContent='CAMERA OFF';cornerMode=false;start.disabled=false;analyse.disabled=true;stop.disabled=true;autoDetect.disabled=true}
stop.onclick=stopCamera;window.addEventListener('pagehide',stopCamera);
window.addEventListener('resize',drawWallCorners);
try{const saved=JSON.parse(localStorage.getItem('spai_wall_profile')||'null');if(saved&&saved.corners){wallCorners=saved.corners;$('#geometryResults').innerHTML='<b>Saved wall frame available</b><span>Previously captured corner profile is stored locally. Start camera to view it again.</span>'}}catch(e){}
if('serviceWorker'in navigator&&location.protocol.startsWith('http'))window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));

// Lensless computational optics research bench: idealised feasibility estimates.
const lenslessState={};
function runLensless(){
 const width=Number($('#llWidth').value),distance=Number($('#llDistance').value),pitch=Number($('#llPitch').value),nm=Number($('#llWavelength').value),out=$('#lenslessOutput');
 if([width,distance,pitch,nm].some(v=>!Number.isFinite(v)||v<=0)||nm<380||nm>750){out.innerHTML='<b>Check the measurements</b><span>Use positive values; wavelength must be between 380 and 750 nm.</span>';return null}
 const lambda=nm*1e-9,D=width*1e-3,z=distance*1e-3,p=pitch*1e-6,theta=lambda/D,spot=2*z*theta*1000,fresnel=(D/2)*(D/2)/(lambda*z),nyquist=Math.asin(Math.min(1,lambda/(2*p)))*180/Math.PI;
 const result={model:'Screen Projector AI lensless feasibility study',modelVersion:'0.1',inputs:{activeDisplayWidthMm:width,displayToWallDistanceMm:distance,pixelPitchMicrometres:pitch,wavelengthNm:nm},estimates:{apertureFirstNullHalfAngleDegrees:theta*180/Math.PI,centralDiffractionLobeWidthAtWallMm:spot,fresnelNumber:fresnel,displayPixelNyquistDiffractionAngleDegrees:nyquist},limitations:['Approximate scalar diffraction estimates only.','Phone display is intensity-modulating, not a phase-only spatial light modulator.','No wall projection is produced by this calculation.','Actual brightness, pixel aperture, spectrum, coherence and angular emission must be measured.']};
 lenslessState.result=result;
 out.innerHTML='<b>Feasibility estimates calculated</b><span>Display-aperture first-null half-angle: <strong>'+(theta*180/Math.PI).toExponential(3)+'°</strong></span><span>Central diffraction-lobe width at wall (ideal aperture): <strong>'+spot.toFixed(2)+' mm</strong></span><span>Fresnel number: <strong>'+fresnel.toExponential(3)+'</strong></span><span>Pixel-pitch Nyquist angle: <strong>'+nyquist.toFixed(3)+'°</strong></span><span class="note">Idealised estimates, not a prediction of a visible projected movie.</span>';
 return result;
}
$('#runLensless').addEventListener('click',runLensless);
$('#exportLensless').addEventListener('click',()=>{const r=lenslessState.result||runLensless();if(!r)return;const blob=new Blob([JSON.stringify(r,null,2)],{type:'application/json'}),link=document.createElement('a');link.href=URL.createObjectURL(blob);link.download='screen-projector-ai-lensless-study.json';link.click();setTimeout(()=>URL.revokeObjectURL(link.href),1500)});
\n})();