(()=>{var zs="169";var sl=1,_o=2,on=3,Tn=0,mt=1;var Wn=100;var ks=204,Hs=205;var xo=0,nc=1,ic=2,Sn=0,rc=1,sc=2,ac=3,oc=4,lc=5,cc=6,hc=7;var al=300,Ti=301,Ei=302,Vs=303,Gs=304,H0=306,Ws=1e3,nr=1001,Xs=1002,Et=1003,uc=1004;var Ar=1005;var qt=1006,is=1007;var bi=1008;var cn=1009,ol=1010,ll=1011,ir=1012,yo=1013,qn=1014,Yt=1015,pr=1016,bo=1017,Mo=1018,Ai=1020,cl=35902,hl=1021,ul=1022,Ft=1023,dl=1024,pl=1025,rr=1026,Ri=1027,So=1028,wo=1029,ml=1030,To=1031;var Eo=1033,n0=33776,i0=33777,r0=33778,s0=33779,js=35840,qs=35841,Ys=35842,Zs=35843,Js=36196,Ks=37492,$s=37496,Qs=37808,ea=37809,ta=37810,na=37811,ia=37812,ra=37813,sa=37814,aa=37815,oa=37816,la=37817,ca=37818,ha=37819,ua=37820,da=37821,a0=36492,pa=36494,ma=36495,fl=36283,fa=36284,ga=36285,va=36286;var c0=2300,_a=2301,rs=2302,r1=2400,s1=2401,a1=2402;var yi="",Xt="srgb",An="srgb-linear",Ao="display-p3",V0="display-p3-linear",h0="linear",He="srgb",u0="rec709",d0="p3";var ai=7680;var gl=515;var o1=35044;var l1="300 es",Ci=2e3,p0=2001,En=class{addEventListener(e,t){this._listeners===void 0&&(this._listeners={});let n=this._listeners;n[e]===void 0&&(n[e]=[]),n[e].indexOf(t)===-1&&n[e].push(t)}hasEventListener(e,t){if(this._listeners===void 0)return!1;let n=this._listeners;return n[e]!==void 0&&n[e].indexOf(t)!==-1}removeEventListener(e,t){if(this._listeners===void 0)return;let n=this._listeners[e];if(n!==void 0){let i=n.indexOf(t);i!==-1&&n.splice(i,1)}}dispatchEvent(e){if(this._listeners===void 0)return;let t=this._listeners[e.type];if(t!==void 0){e.target=this;let n=t.slice(0);for(let i=0,s=n.length;i<s;i++)n[i].call(this,e);e.target=null}}},lt=["00","01","02","03","04","05","06","07","08","09","0a","0b","0c","0d","0e","0f","10","11","12","13","14","15","16","17","18","19","1a","1b","1c","1d","1e","1f","20","21","22","23","24","25","26","27","28","29","2a","2b","2c","2d","2e","2f","30","31","32","33","34","35","36","37","38","39","3a","3b","3c","3d","3e","3f","40","41","42","43","44","45","46","47","48","49","4a","4b","4c","4d","4e","4f","50","51","52","53","54","55","56","57","58","59","5a","5b","5c","5d","5e","5f","60","61","62","63","64","65","66","67","68","69","6a","6b","6c","6d","6e","6f","70","71","72","73","74","75","76","77","78","79","7a","7b","7c","7d","7e","7f","80","81","82","83","84","85","86","87","88","89","8a","8b","8c","8d","8e","8f","90","91","92","93","94","95","96","97","98","99","9a","9b","9c","9d","9e","9f","a0","a1","a2","a3","a4","a5","a6","a7","a8","a9","aa","ab","ac","ad","ae","af","b0","b1","b2","b3","b4","b5","b6","b7","b8","b9","ba","bb","bc","bd","be","bf","c0","c1","c2","c3","c4","c5","c6","c7","c8","c9","ca","cb","cc","cd","ce","cf","d0","d1","d2","d3","d4","d5","d6","d7","d8","d9","da","db","dc","dd","de","df","e0","e1","e2","e3","e4","e5","e6","e7","e8","e9","ea","eb","ec","ed","ee","ef","f0","f1","f2","f3","f4","f5","f6","f7","f8","f9","fa","fb","fc","fd","fe","ff"];var o0=Math.PI/180,xa=180/Math.PI;function Di(){let r=4294967295*Math.random()|0,e=4294967295*Math.random()|0,t=4294967295*Math.random()|0,n=4294967295*Math.random()|0;return(lt[255&r]+lt[r>>8&255]+lt[r>>16&255]+lt[r>>24&255]+"-"+lt[255&e]+lt[e>>8&255]+"-"+lt[e>>16&15|64]+lt[e>>24&255]+"-"+lt[63&t|128]+lt[t>>8&255]+"-"+lt[t>>16&255]+lt[t>>24&255]+lt[255&n]+lt[n>>8&255]+lt[n>>16&255]+lt[n>>24&255]).toLowerCase()}function ot(r,e,t){return Math.max(e,Math.min(t,r))}function dc(r,e){return(r%e+e)%e}function ss(r,e,t){return(1-t)*r+t*e}function Gi(r,e){switch(e.constructor){case Float32Array:return r;case Uint32Array:return r/4294967295;case Uint16Array:return r/65535;case Uint8Array:return r/255;case Int32Array:return Math.max(r/2147483647,-1);case Int16Array:return Math.max(r/32767,-1);case Int8Array:return Math.max(r/127,-1);default:throw new Error("Invalid component type.")}}function pt(r,e){switch(e.constructor){case Float32Array:return r;case Uint32Array:return Math.round(4294967295*r);case Uint16Array:return Math.round(65535*r);case Uint8Array:return Math.round(255*r);case Int32Array:return Math.round(2147483647*r);case Int16Array:return Math.round(32767*r);case Int8Array:return Math.round(127*r);default:throw new Error("Invalid component type.")}}var ne=class r{constructor(e=0,t=0){r.prototype.isVector2=!0,this.x=e,this.y=t}get width(){return this.x}set width(e){this.x=e}get height(){return this.y}set height(e){this.y=e}set(e,t){return this.x=e,this.y=t,this}setScalar(e){return this.x=e,this.y=e,this}setX(e){return this.x=e,this}setY(e){return this.y=e,this}setComponent(e,t){switch(e){case 0:this.x=t;break;case 1:this.y=t;break;default:throw new Error("index is out of range: "+e)}return this}getComponent(e){switch(e){case 0:return this.x;case 1:return this.y;default:throw new Error("index is out of range: "+e)}}clone(){return new this.constructor(this.x,this.y)}copy(e){return this.x=e.x,this.y=e.y,this}add(e){return this.x+=e.x,this.y+=e.y,this}addScalar(e){return this.x+=e,this.y+=e,this}addVectors(e,t){return this.x=e.x+t.x,this.y=e.y+t.y,this}addScaledVector(e,t){return this.x+=e.x*t,this.y+=e.y*t,this}sub(e){return this.x-=e.x,this.y-=e.y,this}subScalar(e){return this.x-=e,this.y-=e,this}subVectors(e,t){return this.x=e.x-t.x,this.y=e.y-t.y,this}multiply(e){return this.x*=e.x,this.y*=e.y,this}multiplyScalar(e){return this.x*=e,this.y*=e,this}divide(e){return this.x/=e.x,this.y/=e.y,this}divideScalar(e){return this.multiplyScalar(1/e)}applyMatrix3(e){let t=this.x,n=this.y,i=e.elements;return this.x=i[0]*t+i[3]*n+i[6],this.y=i[1]*t+i[4]*n+i[7],this}min(e){return this.x=Math.min(this.x,e.x),this.y=Math.min(this.y,e.y),this}max(e){return this.x=Math.max(this.x,e.x),this.y=Math.max(this.y,e.y),this}clamp(e,t){return this.x=Math.max(e.x,Math.min(t.x,this.x)),this.y=Math.max(e.y,Math.min(t.y,this.y)),this}clampScalar(e,t){return this.x=Math.max(e,Math.min(t,this.x)),this.y=Math.max(e,Math.min(t,this.y)),this}clampLength(e,t){let n=this.length();return this.divideScalar(n||1).multiplyScalar(Math.max(e,Math.min(t,n)))}floor(){return this.x=Math.floor(this.x),this.y=Math.floor(this.y),this}ceil(){return this.x=Math.ceil(this.x),this.y=Math.ceil(this.y),this}round(){return this.x=Math.round(this.x),this.y=Math.round(this.y),this}roundToZero(){return this.x=Math.trunc(this.x),this.y=Math.trunc(this.y),this}negate(){return this.x=-this.x,this.y=-this.y,this}dot(e){return this.x*e.x+this.y*e.y}cross(e){return this.x*e.y-this.y*e.x}lengthSq(){return this.x*this.x+this.y*this.y}length(){return Math.sqrt(this.x*this.x+this.y*this.y)}manhattanLength(){return Math.abs(this.x)+Math.abs(this.y)}normalize(){return this.divideScalar(this.length()||1)}angle(){return Math.atan2(-this.y,-this.x)+Math.PI}angleTo(e){let t=Math.sqrt(this.lengthSq()*e.lengthSq());if(t===0)return Math.PI/2;let n=this.dot(e)/t;return Math.acos(ot(n,-1,1))}distanceTo(e){return Math.sqrt(this.distanceToSquared(e))}distanceToSquared(e){let t=this.x-e.x,n=this.y-e.y;return t*t+n*n}manhattanDistanceTo(e){return Math.abs(this.x-e.x)+Math.abs(this.y-e.y)}setLength(e){return this.normalize().multiplyScalar(e)}lerp(e,t){return this.x+=(e.x-this.x)*t,this.y+=(e.y-this.y)*t,this}lerpVectors(e,t,n){return this.x=e.x+(t.x-e.x)*n,this.y=e.y+(t.y-e.y)*n,this}equals(e){return e.x===this.x&&e.y===this.y}fromArray(e,t=0){return this.x=e[t],this.y=e[t+1],this}toArray(e=[],t=0){return e[t]=this.x,e[t+1]=this.y,e}fromBufferAttribute(e,t){return this.x=e.getX(t),this.y=e.getY(t),this}rotateAround(e,t){let n=Math.cos(t),i=Math.sin(t),s=this.x-e.x,a=this.y-e.y;return this.x=s*n-a*i+e.x,this.y=s*i+a*n+e.y,this}random(){return this.x=Math.random(),this.y=Math.random(),this}*[Symbol.iterator](){yield this.x,yield this.y}},Re=class r{constructor(e,t,n,i,s,a,o,l,c){r.prototype.isMatrix3=!0,this.elements=[1,0,0,0,1,0,0,0,1],e!==void 0&&this.set(e,t,n,i,s,a,o,l,c)}set(e,t,n,i,s,a,o,l,c){let h=this.elements;return h[0]=e,h[1]=i,h[2]=o,h[3]=t,h[4]=s,h[5]=l,h[6]=n,h[7]=a,h[8]=c,this}identity(){return this.set(1,0,0,0,1,0,0,0,1),this}copy(e){let t=this.elements,n=e.elements;return t[0]=n[0],t[1]=n[1],t[2]=n[2],t[3]=n[3],t[4]=n[4],t[5]=n[5],t[6]=n[6],t[7]=n[7],t[8]=n[8],this}extractBasis(e,t,n){return e.setFromMatrix3Column(this,0),t.setFromMatrix3Column(this,1),n.setFromMatrix3Column(this,2),this}setFromMatrix4(e){let t=e.elements;return this.set(t[0],t[4],t[8],t[1],t[5],t[9],t[2],t[6],t[10]),this}multiply(e){return this.multiplyMatrices(this,e)}premultiply(e){return this.multiplyMatrices(e,this)}multiplyMatrices(e,t){let n=e.elements,i=t.elements,s=this.elements,a=n[0],o=n[3],l=n[6],c=n[1],h=n[4],d=n[7],u=n[2],p=n[5],f=n[8],y=i[0],_=i[3],m=i[6],g=i[1],v=i[4],x=i[7],T=i[2],E=i[5],C=i[8];return s[0]=a*y+o*g+l*T,s[3]=a*_+o*v+l*E,s[6]=a*m+o*x+l*C,s[1]=c*y+h*g+d*T,s[4]=c*_+h*v+d*E,s[7]=c*m+h*x+d*C,s[2]=u*y+p*g+f*T,s[5]=u*_+p*v+f*E,s[8]=u*m+p*x+f*C,this}multiplyScalar(e){let t=this.elements;return t[0]*=e,t[3]*=e,t[6]*=e,t[1]*=e,t[4]*=e,t[7]*=e,t[2]*=e,t[5]*=e,t[8]*=e,this}determinant(){let e=this.elements,t=e[0],n=e[1],i=e[2],s=e[3],a=e[4],o=e[5],l=e[6],c=e[7],h=e[8];return t*a*h-t*o*c-n*s*h+n*o*l+i*s*c-i*a*l}invert(){let e=this.elements,t=e[0],n=e[1],i=e[2],s=e[3],a=e[4],o=e[5],l=e[6],c=e[7],h=e[8],d=h*a-o*c,u=o*l-h*s,p=c*s-a*l,f=t*d+n*u+i*p;if(f===0)return this.set(0,0,0,0,0,0,0,0,0);let y=1/f;return e[0]=d*y,e[1]=(i*c-h*n)*y,e[2]=(o*n-i*a)*y,e[3]=u*y,e[4]=(h*t-i*l)*y,e[5]=(i*s-o*t)*y,e[6]=p*y,e[7]=(n*l-c*t)*y,e[8]=(a*t-n*s)*y,this}transpose(){let e,t=this.elements;return e=t[1],t[1]=t[3],t[3]=e,e=t[2],t[2]=t[6],t[6]=e,e=t[5],t[5]=t[7],t[7]=e,this}getNormalMatrix(e){return this.setFromMatrix4(e).invert().transpose()}transposeIntoArray(e){let t=this.elements;return e[0]=t[0],e[1]=t[3],e[2]=t[6],e[3]=t[1],e[4]=t[4],e[5]=t[7],e[6]=t[2],e[7]=t[5],e[8]=t[8],this}setUvTransform(e,t,n,i,s,a,o){let l=Math.cos(s),c=Math.sin(s);return this.set(n*l,n*c,-n*(l*a+c*o)+a+e,-i*c,i*l,-i*(-c*a+l*o)+o+t,0,0,1),this}scale(e,t){return this.premultiply(as.makeScale(e,t)),this}rotate(e){return this.premultiply(as.makeRotation(-e)),this}translate(e,t){return this.premultiply(as.makeTranslation(e,t)),this}makeTranslation(e,t){return e.isVector2?this.set(1,0,e.x,0,1,e.y,0,0,1):this.set(1,0,e,0,1,t,0,0,1),this}makeRotation(e){let t=Math.cos(e),n=Math.sin(e);return this.set(t,-n,0,n,t,0,0,0,1),this}makeScale(e,t){return this.set(e,0,0,0,t,0,0,0,1),this}equals(e){let t=this.elements,n=e.elements;for(let i=0;i<9;i++)if(t[i]!==n[i])return!1;return!0}fromArray(e,t=0){for(let n=0;n<9;n++)this.elements[n]=e[n+t];return this}toArray(e=[],t=0){let n=this.elements;return e[t]=n[0],e[t+1]=n[1],e[t+2]=n[2],e[t+3]=n[3],e[t+4]=n[4],e[t+5]=n[5],e[t+6]=n[6],e[t+7]=n[7],e[t+8]=n[8],e}clone(){return new this.constructor().fromArray(this.elements)}},as=new Re;function vl(r){for(let e=r.length-1;e>=0;--e)if(r[e]>=65535)return!0;return!1}function m0(r){return document.createElementNS("http://www.w3.org/1999/xhtml",r)}function pc(){let r=m0("canvas");return r.style.display="block",r}var c1={};function l0(r){r in c1||(c1[r]=!0,console.warn(r))}var h1=new Re().set(.8224621,.177538,0,.0331941,.9668058,0,.0170827,.0723974,.9105199),u1=new Re().set(1.2249401,-.2249404,0,-.0420569,1.0420571,0,-.0196376,-.0786361,1.0982735),Wi={[An]:{transfer:h0,primaries:u0,luminanceCoefficients:[.2126,.7152,.0722],toReference:r=>r,fromReference:r=>r},[Xt]:{transfer:He,primaries:u0,luminanceCoefficients:[.2126,.7152,.0722],toReference:r=>r.convertSRGBToLinear(),fromReference:r=>r.convertLinearToSRGB()},[V0]:{transfer:h0,primaries:d0,luminanceCoefficients:[.2289,.6917,.0793],toReference:r=>r.applyMatrix3(u1),fromReference:r=>r.applyMatrix3(h1)},[Ao]:{transfer:He,primaries:d0,luminanceCoefficients:[.2289,.6917,.0793],toReference:r=>r.convertSRGBToLinear().applyMatrix3(u1),fromReference:r=>r.applyMatrix3(h1).convertLinearToSRGB()}},mc=new Set([An,V0]),Fe={enabled:!0,_workingColorSpace:An,get workingColorSpace(){return this._workingColorSpace},set workingColorSpace(r){if(!mc.has(r))throw new Error(`Unsupported working color space, "${r}".`);this._workingColorSpace=r},convert:function(r,e,t){if(this.enabled===!1||e===t||!e||!t)return r;let n=Wi[e].toReference;return(0,Wi[t].fromReference)(n(r))},fromWorkingColorSpace:function(r,e){return this.convert(r,this._workingColorSpace,e)},toWorkingColorSpace:function(r,e){return this.convert(r,e,this._workingColorSpace)},getPrimaries:function(r){return Wi[r].primaries},getTransfer:function(r){return r===yi?h0:Wi[r].transfer},getLuminanceCoefficients:function(r,e=this._workingColorSpace){return r.fromArray(Wi[e].luminanceCoefficients)}};function Si(r){return r<.04045?.0773993808*r:Math.pow(.9478672986*r+.0521327014,2.4)}function os(r){return r<.0031308?12.92*r:1.055*Math.pow(r,.41666)-.055}var oi,ya=class{static getDataURL(e){if(/^data:/i.test(e.src)||typeof HTMLCanvasElement>"u")return e.src;let t;if(e instanceof HTMLCanvasElement)t=e;else{oi===void 0&&(oi=m0("canvas")),oi.width=e.width,oi.height=e.height;let n=oi.getContext("2d");e instanceof ImageData?n.putImageData(e,0,0):n.drawImage(e,0,0,e.width,e.height),t=oi}return t.width>2048||t.height>2048?(console.warn("THREE.ImageUtils.getDataURL: Image converted to jpg for performance reasons",e),t.toDataURL("image/jpeg",.6)):t.toDataURL("image/png")}static sRGBToLinear(e){if(typeof HTMLImageElement<"u"&&e instanceof HTMLImageElement||typeof HTMLCanvasElement<"u"&&e instanceof HTMLCanvasElement||typeof ImageBitmap<"u"&&e instanceof ImageBitmap){let t=m0("canvas");t.width=e.width,t.height=e.height;let n=t.getContext("2d");n.drawImage(e,0,0,e.width,e.height);let i=n.getImageData(0,0,e.width,e.height),s=i.data;for(let a=0;a<s.length;a++)s[a]=255*Si(s[a]/255);return n.putImageData(i,0,0),t}if(e.data){let t=e.data.slice(0);for(let n=0;n<t.length;n++)t instanceof Uint8Array||t instanceof Uint8ClampedArray?t[n]=Math.floor(255*Si(t[n]/255)):t[n]=Si(t[n]);return{data:t,width:e.width,height:e.height}}return console.warn("THREE.ImageUtils.sRGBToLinear(): Unsupported image type. No color space conversion applied."),e}},fc=0,f0=class{constructor(e=null){this.isSource=!0,Object.defineProperty(this,"id",{value:fc++}),this.uuid=Di(),this.data=e,this.dataReady=!0,this.version=0}set needsUpdate(e){e===!0&&this.version++}toJSON(e){let t=e===void 0||typeof e=="string";if(!t&&e.images[this.uuid]!==void 0)return e.images[this.uuid];let n={uuid:this.uuid,url:""},i=this.data;if(i!==null){let s;if(Array.isArray(i)){s=[];for(let a=0,o=i.length;a<o;a++)i[a].isDataTexture?s.push(ls(i[a].image)):s.push(ls(i[a]))}else s=ls(i);n.url=s}return t||(e.images[this.uuid]=n),n}};function ls(r){return typeof HTMLImageElement<"u"&&r instanceof HTMLImageElement||typeof HTMLCanvasElement<"u"&&r instanceof HTMLCanvasElement||typeof ImageBitmap<"u"&&r instanceof ImageBitmap?ya.getDataURL(r):r.data?{data:Array.from(r.data),width:r.width,height:r.height,type:r.data.constructor.name}:(console.warn("THREE.Texture: Unable to serialize Texture."),{})}var gc=0,xt=class r extends En{constructor(e=r.DEFAULT_IMAGE,t=r.DEFAULT_MAPPING,n=1001,i=1001,s=1006,a=1008,o=Ft,l=cn,c=r.DEFAULT_ANISOTROPY,h=""){super(),this.isTexture=!0,Object.defineProperty(this,"id",{value:gc++}),this.uuid=Di(),this.name="",this.source=new f0(e),this.mipmaps=[],this.mapping=t,this.channel=0,this.wrapS=n,this.wrapT=i,this.magFilter=s,this.minFilter=a,this.anisotropy=c,this.format=o,this.internalFormat=null,this.type=l,this.offset=new ne(0,0),this.repeat=new ne(1,1),this.center=new ne(0,0),this.rotation=0,this.matrixAutoUpdate=!0,this.matrix=new Re,this.generateMipmaps=!0,this.premultiplyAlpha=!1,this.flipY=!0,this.unpackAlignment=4,this.colorSpace=h,this.userData={},this.version=0,this.onUpdate=null,this.isRenderTargetTexture=!1,this.pmremVersion=0}get image(){return this.source.data}set image(e=null){this.source.data=e}updateMatrix(){this.matrix.setUvTransform(this.offset.x,this.offset.y,this.repeat.x,this.repeat.y,this.rotation,this.center.x,this.center.y)}clone(){return new this.constructor().copy(this)}copy(e){return this.name=e.name,this.source=e.source,this.mipmaps=e.mipmaps.slice(0),this.mapping=e.mapping,this.channel=e.channel,this.wrapS=e.wrapS,this.wrapT=e.wrapT,this.magFilter=e.magFilter,this.minFilter=e.minFilter,this.anisotropy=e.anisotropy,this.format=e.format,this.internalFormat=e.internalFormat,this.type=e.type,this.offset.copy(e.offset),this.repeat.copy(e.repeat),this.center.copy(e.center),this.rotation=e.rotation,this.matrixAutoUpdate=e.matrixAutoUpdate,this.matrix.copy(e.matrix),this.generateMipmaps=e.generateMipmaps,this.premultiplyAlpha=e.premultiplyAlpha,this.flipY=e.flipY,this.unpackAlignment=e.unpackAlignment,this.colorSpace=e.colorSpace,this.userData=JSON.parse(JSON.stringify(e.userData)),this.needsUpdate=!0,this}toJSON(e){let t=e===void 0||typeof e=="string";if(!t&&e.textures[this.uuid]!==void 0)return e.textures[this.uuid];let n={metadata:{version:4.6,type:"Texture",generator:"Texture.toJSON"},uuid:this.uuid,name:this.name,image:this.source.toJSON(e).uuid,mapping:this.mapping,channel:this.channel,repeat:[this.repeat.x,this.repeat.y],offset:[this.offset.x,this.offset.y],center:[this.center.x,this.center.y],rotation:this.rotation,wrap:[this.wrapS,this.wrapT],format:this.format,internalFormat:this.internalFormat,type:this.type,colorSpace:this.colorSpace,minFilter:this.minFilter,magFilter:this.magFilter,anisotropy:this.anisotropy,flipY:this.flipY,generateMipmaps:this.generateMipmaps,premultiplyAlpha:this.premultiplyAlpha,unpackAlignment:this.unpackAlignment};return Object.keys(this.userData).length>0&&(n.userData=this.userData),t||(e.textures[this.uuid]=n),n}dispose(){this.dispatchEvent({type:"dispose"})}transformUv(e){if(this.mapping!==al)return e;if(e.applyMatrix3(this.matrix),e.x<0||e.x>1)switch(this.wrapS){case Ws:e.x=e.x-Math.floor(e.x);break;case nr:e.x=e.x<0?0:1;break;case Xs:Math.abs(Math.floor(e.x)%2)===1?e.x=Math.ceil(e.x)-e.x:e.x=e.x-Math.floor(e.x)}if(e.y<0||e.y>1)switch(this.wrapT){case Ws:e.y=e.y-Math.floor(e.y);break;case nr:e.y=e.y<0?0:1;break;case Xs:Math.abs(Math.floor(e.y)%2)===1?e.y=Math.ceil(e.y)-e.y:e.y=e.y-Math.floor(e.y)}return this.flipY&&(e.y=1-e.y),e}set needsUpdate(e){e===!0&&(this.version++,this.source.needsUpdate=!0)}set needsPMREMUpdate(e){e===!0&&this.pmremVersion++}};xt.DEFAULT_IMAGE=null,xt.DEFAULT_MAPPING=al,xt.DEFAULT_ANISOTROPY=1;var We=class r{constructor(e=0,t=0,n=0,i=1){r.prototype.isVector4=!0,this.x=e,this.y=t,this.z=n,this.w=i}get width(){return this.z}set width(e){this.z=e}get height(){return this.w}set height(e){this.w=e}set(e,t,n,i){return this.x=e,this.y=t,this.z=n,this.w=i,this}setScalar(e){return this.x=e,this.y=e,this.z=e,this.w=e,this}setX(e){return this.x=e,this}setY(e){return this.y=e,this}setZ(e){return this.z=e,this}setW(e){return this.w=e,this}setComponent(e,t){switch(e){case 0:this.x=t;break;case 1:this.y=t;break;case 2:this.z=t;break;case 3:this.w=t;break;default:throw new Error("index is out of range: "+e)}return this}getComponent(e){switch(e){case 0:return this.x;case 1:return this.y;case 2:return this.z;case 3:return this.w;default:throw new Error("index is out of range: "+e)}}clone(){return new this.constructor(this.x,this.y,this.z,this.w)}copy(e){return this.x=e.x,this.y=e.y,this.z=e.z,this.w=e.w!==void 0?e.w:1,this}add(e){return this.x+=e.x,this.y+=e.y,this.z+=e.z,this.w+=e.w,this}addScalar(e){return this.x+=e,this.y+=e,this.z+=e,this.w+=e,this}addVectors(e,t){return this.x=e.x+t.x,this.y=e.y+t.y,this.z=e.z+t.z,this.w=e.w+t.w,this}addScaledVector(e,t){return this.x+=e.x*t,this.y+=e.y*t,this.z+=e.z*t,this.w+=e.w*t,this}sub(e){return this.x-=e.x,this.y-=e.y,this.z-=e.z,this.w-=e.w,this}subScalar(e){return this.x-=e,this.y-=e,this.z-=e,this.w-=e,this}subVectors(e,t){return this.x=e.x-t.x,this.y=e.y-t.y,this.z=e.z-t.z,this.w=e.w-t.w,this}multiply(e){return this.x*=e.x,this.y*=e.y,this.z*=e.z,this.w*=e.w,this}multiplyScalar(e){return this.x*=e,this.y*=e,this.z*=e,this.w*=e,this}applyMatrix4(e){let t=this.x,n=this.y,i=this.z,s=this.w,a=e.elements;return this.x=a[0]*t+a[4]*n+a[8]*i+a[12]*s,this.y=a[1]*t+a[5]*n+a[9]*i+a[13]*s,this.z=a[2]*t+a[6]*n+a[10]*i+a[14]*s,this.w=a[3]*t+a[7]*n+a[11]*i+a[15]*s,this}divideScalar(e){return this.multiplyScalar(1/e)}setAxisAngleFromQuaternion(e){this.w=2*Math.acos(e.w);let t=Math.sqrt(1-e.w*e.w);return t<1e-4?(this.x=1,this.y=0,this.z=0):(this.x=e.x/t,this.y=e.y/t,this.z=e.z/t),this}setAxisAngleFromRotationMatrix(e){let t,n,i,s,l=e.elements,c=l[0],h=l[4],d=l[8],u=l[1],p=l[5],f=l[9],y=l[2],_=l[6],m=l[10];if(Math.abs(h-u)<.01&&Math.abs(d-y)<.01&&Math.abs(f-_)<.01){if(Math.abs(h+u)<.1&&Math.abs(d+y)<.1&&Math.abs(f+_)<.1&&Math.abs(c+p+m-3)<.1)return this.set(1,0,0,0),this;t=Math.PI;let v=(c+1)/2,x=(p+1)/2,T=(m+1)/2,E=(h+u)/4,C=(d+y)/4,F=(f+_)/4;return v>x&&v>T?v<.01?(n=0,i=.707106781,s=.707106781):(n=Math.sqrt(v),i=E/n,s=C/n):x>T?x<.01?(n=.707106781,i=0,s=.707106781):(i=Math.sqrt(x),n=E/i,s=F/i):T<.01?(n=.707106781,i=.707106781,s=0):(s=Math.sqrt(T),n=C/s,i=F/s),this.set(n,i,s,t),this}let g=Math.sqrt((_-f)*(_-f)+(d-y)*(d-y)+(u-h)*(u-h));return Math.abs(g)<.001&&(g=1),this.x=(_-f)/g,this.y=(d-y)/g,this.z=(u-h)/g,this.w=Math.acos((c+p+m-1)/2),this}setFromMatrixPosition(e){let t=e.elements;return this.x=t[12],this.y=t[13],this.z=t[14],this.w=t[15],this}min(e){return this.x=Math.min(this.x,e.x),this.y=Math.min(this.y,e.y),this.z=Math.min(this.z,e.z),this.w=Math.min(this.w,e.w),this}max(e){return this.x=Math.max(this.x,e.x),this.y=Math.max(this.y,e.y),this.z=Math.max(this.z,e.z),this.w=Math.max(this.w,e.w),this}clamp(e,t){return this.x=Math.max(e.x,Math.min(t.x,this.x)),this.y=Math.max(e.y,Math.min(t.y,this.y)),this.z=Math.max(e.z,Math.min(t.z,this.z)),this.w=Math.max(e.w,Math.min(t.w,this.w)),this}clampScalar(e,t){return this.x=Math.max(e,Math.min(t,this.x)),this.y=Math.max(e,Math.min(t,this.y)),this.z=Math.max(e,Math.min(t,this.z)),this.w=Math.max(e,Math.min(t,this.w)),this}clampLength(e,t){let n=this.length();return this.divideScalar(n||1).multiplyScalar(Math.max(e,Math.min(t,n)))}floor(){return this.x=Math.floor(this.x),this.y=Math.floor(this.y),this.z=Math.floor(this.z),this.w=Math.floor(this.w),this}ceil(){return this.x=Math.ceil(this.x),this.y=Math.ceil(this.y),this.z=Math.ceil(this.z),this.w=Math.ceil(this.w),this}round(){return this.x=Math.round(this.x),this.y=Math.round(this.y),this.z=Math.round(this.z),this.w=Math.round(this.w),this}roundToZero(){return this.x=Math.trunc(this.x),this.y=Math.trunc(this.y),this.z=Math.trunc(this.z),this.w=Math.trunc(this.w),this}negate(){return this.x=-this.x,this.y=-this.y,this.z=-this.z,this.w=-this.w,this}dot(e){return this.x*e.x+this.y*e.y+this.z*e.z+this.w*e.w}lengthSq(){return this.x*this.x+this.y*this.y+this.z*this.z+this.w*this.w}length(){return Math.sqrt(this.x*this.x+this.y*this.y+this.z*this.z+this.w*this.w)}manhattanLength(){return Math.abs(this.x)+Math.abs(this.y)+Math.abs(this.z)+Math.abs(this.w)}normalize(){return this.divideScalar(this.length()||1)}setLength(e){return this.normalize().multiplyScalar(e)}lerp(e,t){return this.x+=(e.x-this.x)*t,this.y+=(e.y-this.y)*t,this.z+=(e.z-this.z)*t,this.w+=(e.w-this.w)*t,this}lerpVectors(e,t,n){return this.x=e.x+(t.x-e.x)*n,this.y=e.y+(t.y-e.y)*n,this.z=e.z+(t.z-e.z)*n,this.w=e.w+(t.w-e.w)*n,this}equals(e){return e.x===this.x&&e.y===this.y&&e.z===this.z&&e.w===this.w}fromArray(e,t=0){return this.x=e[t],this.y=e[t+1],this.z=e[t+2],this.w=e[t+3],this}toArray(e=[],t=0){return e[t]=this.x,e[t+1]=this.y,e[t+2]=this.z,e[t+3]=this.w,e}fromBufferAttribute(e,t){return this.x=e.getX(t),this.y=e.getY(t),this.z=e.getZ(t),this.w=e.getW(t),this}random(){return this.x=Math.random(),this.y=Math.random(),this.z=Math.random(),this.w=Math.random(),this}*[Symbol.iterator](){yield this.x,yield this.y,yield this.z,yield this.w}},ba=class extends En{constructor(e=1,t=1,n={}){super(),this.isRenderTarget=!0,this.width=e,this.height=t,this.depth=1,this.scissor=new We(0,0,e,t),this.scissorTest=!1,this.viewport=new We(0,0,e,t);let i={width:e,height:t,depth:1};n=Object.assign({generateMipmaps:!1,internalFormat:null,minFilter:qt,depthBuffer:!0,stencilBuffer:!1,resolveDepthBuffer:!0,resolveStencilBuffer:!0,depthTexture:null,samples:0,count:1},n);let s=new xt(i,n.mapping,n.wrapS,n.wrapT,n.magFilter,n.minFilter,n.format,n.type,n.anisotropy,n.colorSpace);s.flipY=!1,s.generateMipmaps=n.generateMipmaps,s.internalFormat=n.internalFormat,this.textures=[];let a=n.count;for(let o=0;o<a;o++)this.textures[o]=s.clone(),this.textures[o].isRenderTargetTexture=!0;this.depthBuffer=n.depthBuffer,this.stencilBuffer=n.stencilBuffer,this.resolveDepthBuffer=n.resolveDepthBuffer,this.resolveStencilBuffer=n.resolveStencilBuffer,this.depthTexture=n.depthTexture,this.samples=n.samples}get texture(){return this.textures[0]}set texture(e){this.textures[0]=e}setSize(e,t,n=1){if(this.width!==e||this.height!==t||this.depth!==n){this.width=e,this.height=t,this.depth=n;for(let i=0,s=this.textures.length;i<s;i++)this.textures[i].image.width=e,this.textures[i].image.height=t,this.textures[i].image.depth=n;this.dispose()}this.viewport.set(0,0,e,t),this.scissor.set(0,0,e,t)}clone(){return new this.constructor().copy(this)}copy(e){this.width=e.width,this.height=e.height,this.depth=e.depth,this.scissor.copy(e.scissor),this.scissorTest=e.scissorTest,this.viewport.copy(e.viewport),this.textures.length=0;for(let n=0,i=e.textures.length;n<i;n++)this.textures[n]=e.textures[n].clone(),this.textures[n].isRenderTargetTexture=!0;let t=Object.assign({},e.texture.image);return this.texture.source=new f0(t),this.depthBuffer=e.depthBuffer,this.stencilBuffer=e.stencilBuffer,this.resolveDepthBuffer=e.resolveDepthBuffer,this.resolveStencilBuffer=e.resolveStencilBuffer,e.depthTexture!==null&&(this.depthTexture=e.depthTexture.clone()),this.samples=e.samples,this}dispose(){this.dispatchEvent({type:"dispose"})}},hn=class extends ba{constructor(e=1,t=1,n={}){super(e,t,n),this.isWebGLRenderTarget=!0}},g0=class extends xt{constructor(e=null,t=1,n=1,i=1){super(null),this.isDataArrayTexture=!0,this.image={data:e,width:t,height:n,depth:i},this.magFilter=Et,this.minFilter=Et,this.wrapR=nr,this.generateMipmaps=!1,this.flipY=!1,this.unpackAlignment=1,this.layerUpdates=new Set}addLayerUpdate(e){this.layerUpdates.add(e)}clearLayerUpdates(){this.layerUpdates.clear()}};var Ma=class extends xt{constructor(e=null,t=1,n=1,i=1){super(null),this.isData3DTexture=!0,this.image={data:e,width:t,height:n,depth:i},this.magFilter=Et,this.minFilter=Et,this.wrapR=nr,this.generateMipmaps=!1,this.flipY=!1,this.unpackAlignment=1}};var Rt=class{constructor(e=0,t=0,n=0,i=1){this.isQuaternion=!0,this._x=e,this._y=t,this._z=n,this._w=i}static slerpFlat(e,t,n,i,s,a,o){let l=n[i+0],c=n[i+1],h=n[i+2],d=n[i+3],u=s[a+0],p=s[a+1],f=s[a+2],y=s[a+3];if(o===0)return e[t+0]=l,e[t+1]=c,e[t+2]=h,void(e[t+3]=d);if(o===1)return e[t+0]=u,e[t+1]=p,e[t+2]=f,void(e[t+3]=y);if(d!==y||l!==u||c!==p||h!==f){let _=1-o,m=l*u+c*p+h*f+d*y,g=m>=0?1:-1,v=1-m*m;if(v>Number.EPSILON){let T=Math.sqrt(v),E=Math.atan2(T,m*g);_=Math.sin(_*E)/T,o=Math.sin(o*E)/T}let x=o*g;if(l=l*_+u*x,c=c*_+p*x,h=h*_+f*x,d=d*_+y*x,_===1-o){let T=1/Math.sqrt(l*l+c*c+h*h+d*d);l*=T,c*=T,h*=T,d*=T}}e[t]=l,e[t+1]=c,e[t+2]=h,e[t+3]=d}static multiplyQuaternionsFlat(e,t,n,i,s,a){let o=n[i],l=n[i+1],c=n[i+2],h=n[i+3],d=s[a],u=s[a+1],p=s[a+2],f=s[a+3];return e[t]=o*f+h*d+l*p-c*u,e[t+1]=l*f+h*u+c*d-o*p,e[t+2]=c*f+h*p+o*u-l*d,e[t+3]=h*f-o*d-l*u-c*p,e}get x(){return this._x}set x(e){this._x=e,this._onChangeCallback()}get y(){return this._y}set y(e){this._y=e,this._onChangeCallback()}get z(){return this._z}set z(e){this._z=e,this._onChangeCallback()}get w(){return this._w}set w(e){this._w=e,this._onChangeCallback()}set(e,t,n,i){return this._x=e,this._y=t,this._z=n,this._w=i,this._onChangeCallback(),this}clone(){return new this.constructor(this._x,this._y,this._z,this._w)}copy(e){return this._x=e.x,this._y=e.y,this._z=e.z,this._w=e.w,this._onChangeCallback(),this}setFromEuler(e,t=!0){let n=e._x,i=e._y,s=e._z,a=e._order,o=Math.cos,l=Math.sin,c=o(n/2),h=o(i/2),d=o(s/2),u=l(n/2),p=l(i/2),f=l(s/2);switch(a){case"XYZ":this._x=u*h*d+c*p*f,this._y=c*p*d-u*h*f,this._z=c*h*f+u*p*d,this._w=c*h*d-u*p*f;break;case"YXZ":this._x=u*h*d+c*p*f,this._y=c*p*d-u*h*f,this._z=c*h*f-u*p*d,this._w=c*h*d+u*p*f;break;case"ZXY":this._x=u*h*d-c*p*f,this._y=c*p*d+u*h*f,this._z=c*h*f+u*p*d,this._w=c*h*d-u*p*f;break;case"ZYX":this._x=u*h*d-c*p*f,this._y=c*p*d+u*h*f,this._z=c*h*f-u*p*d,this._w=c*h*d+u*p*f;break;case"YZX":this._x=u*h*d+c*p*f,this._y=c*p*d+u*h*f,this._z=c*h*f-u*p*d,this._w=c*h*d-u*p*f;break;case"XZY":this._x=u*h*d-c*p*f,this._y=c*p*d-u*h*f,this._z=c*h*f+u*p*d,this._w=c*h*d+u*p*f;break;default:console.warn("THREE.Quaternion: .setFromEuler() encountered an unknown order: "+a)}return t===!0&&this._onChangeCallback(),this}setFromAxisAngle(e,t){let n=t/2,i=Math.sin(n);return this._x=e.x*i,this._y=e.y*i,this._z=e.z*i,this._w=Math.cos(n),this._onChangeCallback(),this}setFromRotationMatrix(e){let t=e.elements,n=t[0],i=t[4],s=t[8],a=t[1],o=t[5],l=t[9],c=t[2],h=t[6],d=t[10],u=n+o+d;if(u>0){let p=.5/Math.sqrt(u+1);this._w=.25/p,this._x=(h-l)*p,this._y=(s-c)*p,this._z=(a-i)*p}else if(n>o&&n>d){let p=2*Math.sqrt(1+n-o-d);this._w=(h-l)/p,this._x=.25*p,this._y=(i+a)/p,this._z=(s+c)/p}else if(o>d){let p=2*Math.sqrt(1+o-n-d);this._w=(s-c)/p,this._x=(i+a)/p,this._y=.25*p,this._z=(l+h)/p}else{let p=2*Math.sqrt(1+d-n-o);this._w=(a-i)/p,this._x=(s+c)/p,this._y=(l+h)/p,this._z=.25*p}return this._onChangeCallback(),this}setFromUnitVectors(e,t){let n=e.dot(t)+1;return n<Number.EPSILON?(n=0,Math.abs(e.x)>Math.abs(e.z)?(this._x=-e.y,this._y=e.x,this._z=0,this._w=n):(this._x=0,this._y=-e.z,this._z=e.y,this._w=n)):(this._x=e.y*t.z-e.z*t.y,this._y=e.z*t.x-e.x*t.z,this._z=e.x*t.y-e.y*t.x,this._w=n),this.normalize()}angleTo(e){return 2*Math.acos(Math.abs(ot(this.dot(e),-1,1)))}rotateTowards(e,t){let n=this.angleTo(e);if(n===0)return this;let i=Math.min(1,t/n);return this.slerp(e,i),this}identity(){return this.set(0,0,0,1)}invert(){return this.conjugate()}conjugate(){return this._x*=-1,this._y*=-1,this._z*=-1,this._onChangeCallback(),this}dot(e){return this._x*e._x+this._y*e._y+this._z*e._z+this._w*e._w}lengthSq(){return this._x*this._x+this._y*this._y+this._z*this._z+this._w*this._w}length(){return Math.sqrt(this._x*this._x+this._y*this._y+this._z*this._z+this._w*this._w)}normalize(){let e=this.length();return e===0?(this._x=0,this._y=0,this._z=0,this._w=1):(e=1/e,this._x=this._x*e,this._y=this._y*e,this._z=this._z*e,this._w=this._w*e),this._onChangeCallback(),this}multiply(e){return this.multiplyQuaternions(this,e)}premultiply(e){return this.multiplyQuaternions(e,this)}multiplyQuaternions(e,t){let n=e._x,i=e._y,s=e._z,a=e._w,o=t._x,l=t._y,c=t._z,h=t._w;return this._x=n*h+a*o+i*c-s*l,this._y=i*h+a*l+s*o-n*c,this._z=s*h+a*c+n*l-i*o,this._w=a*h-n*o-i*l-s*c,this._onChangeCallback(),this}slerp(e,t){if(t===0)return this;if(t===1)return this.copy(e);let n=this._x,i=this._y,s=this._z,a=this._w,o=a*e._w+n*e._x+i*e._y+s*e._z;if(o<0?(this._w=-e._w,this._x=-e._x,this._y=-e._y,this._z=-e._z,o=-o):this.copy(e),o>=1)return this._w=a,this._x=n,this._y=i,this._z=s,this;let l=1-o*o;if(l<=Number.EPSILON){let p=1-t;return this._w=p*a+t*this._w,this._x=p*n+t*this._x,this._y=p*i+t*this._y,this._z=p*s+t*this._z,this.normalize(),this}let c=Math.sqrt(l),h=Math.atan2(c,o),d=Math.sin((1-t)*h)/c,u=Math.sin(t*h)/c;return this._w=a*d+this._w*u,this._x=n*d+this._x*u,this._y=i*d+this._y*u,this._z=s*d+this._z*u,this._onChangeCallback(),this}slerpQuaternions(e,t,n){return this.copy(e).slerp(t,n)}random(){let e=2*Math.PI*Math.random(),t=2*Math.PI*Math.random(),n=Math.random(),i=Math.sqrt(1-n),s=Math.sqrt(n);return this.set(i*Math.sin(e),i*Math.cos(e),s*Math.sin(t),s*Math.cos(t))}equals(e){return e._x===this._x&&e._y===this._y&&e._z===this._z&&e._w===this._w}fromArray(e,t=0){return this._x=e[t],this._y=e[t+1],this._z=e[t+2],this._w=e[t+3],this._onChangeCallback(),this}toArray(e=[],t=0){return e[t]=this._x,e[t+1]=this._y,e[t+2]=this._z,e[t+3]=this._w,e}fromBufferAttribute(e,t){return this._x=e.getX(t),this._y=e.getY(t),this._z=e.getZ(t),this._w=e.getW(t),this._onChangeCallback(),this}toJSON(){return this.toArray()}_onChange(e){return this._onChangeCallback=e,this}_onChangeCallback(){}*[Symbol.iterator](){yield this._x,yield this._y,yield this._z,yield this._w}},w=class r{constructor(e=0,t=0,n=0){r.prototype.isVector3=!0,this.x=e,this.y=t,this.z=n}set(e,t,n){return n===void 0&&(n=this.z),this.x=e,this.y=t,this.z=n,this}setScalar(e){return this.x=e,this.y=e,this.z=e,this}setX(e){return this.x=e,this}setY(e){return this.y=e,this}setZ(e){return this.z=e,this}setComponent(e,t){switch(e){case 0:this.x=t;break;case 1:this.y=t;break;case 2:this.z=t;break;default:throw new Error("index is out of range: "+e)}return this}getComponent(e){switch(e){case 0:return this.x;case 1:return this.y;case 2:return this.z;default:throw new Error("index is out of range: "+e)}}clone(){return new this.constructor(this.x,this.y,this.z)}copy(e){return this.x=e.x,this.y=e.y,this.z=e.z,this}add(e){return this.x+=e.x,this.y+=e.y,this.z+=e.z,this}addScalar(e){return this.x+=e,this.y+=e,this.z+=e,this}addVectors(e,t){return this.x=e.x+t.x,this.y=e.y+t.y,this.z=e.z+t.z,this}addScaledVector(e,t){return this.x+=e.x*t,this.y+=e.y*t,this.z+=e.z*t,this}sub(e){return this.x-=e.x,this.y-=e.y,this.z-=e.z,this}subScalar(e){return this.x-=e,this.y-=e,this.z-=e,this}subVectors(e,t){return this.x=e.x-t.x,this.y=e.y-t.y,this.z=e.z-t.z,this}multiply(e){return this.x*=e.x,this.y*=e.y,this.z*=e.z,this}multiplyScalar(e){return this.x*=e,this.y*=e,this.z*=e,this}multiplyVectors(e,t){return this.x=e.x*t.x,this.y=e.y*t.y,this.z=e.z*t.z,this}applyEuler(e){return this.applyQuaternion(d1.setFromEuler(e))}applyAxisAngle(e,t){return this.applyQuaternion(d1.setFromAxisAngle(e,t))}applyMatrix3(e){let t=this.x,n=this.y,i=this.z,s=e.elements;return this.x=s[0]*t+s[3]*n+s[6]*i,this.y=s[1]*t+s[4]*n+s[7]*i,this.z=s[2]*t+s[5]*n+s[8]*i,this}applyNormalMatrix(e){return this.applyMatrix3(e).normalize()}applyMatrix4(e){let t=this.x,n=this.y,i=this.z,s=e.elements,a=1/(s[3]*t+s[7]*n+s[11]*i+s[15]);return this.x=(s[0]*t+s[4]*n+s[8]*i+s[12])*a,this.y=(s[1]*t+s[5]*n+s[9]*i+s[13])*a,this.z=(s[2]*t+s[6]*n+s[10]*i+s[14])*a,this}applyQuaternion(e){let t=this.x,n=this.y,i=this.z,s=e.x,a=e.y,o=e.z,l=e.w,c=2*(a*i-o*n),h=2*(o*t-s*i),d=2*(s*n-a*t);return this.x=t+l*c+a*d-o*h,this.y=n+l*h+o*c-s*d,this.z=i+l*d+s*h-a*c,this}project(e){return this.applyMatrix4(e.matrixWorldInverse).applyMatrix4(e.projectionMatrix)}unproject(e){return this.applyMatrix4(e.projectionMatrixInverse).applyMatrix4(e.matrixWorld)}transformDirection(e){let t=this.x,n=this.y,i=this.z,s=e.elements;return this.x=s[0]*t+s[4]*n+s[8]*i,this.y=s[1]*t+s[5]*n+s[9]*i,this.z=s[2]*t+s[6]*n+s[10]*i,this.normalize()}divide(e){return this.x/=e.x,this.y/=e.y,this.z/=e.z,this}divideScalar(e){return this.multiplyScalar(1/e)}min(e){return this.x=Math.min(this.x,e.x),this.y=Math.min(this.y,e.y),this.z=Math.min(this.z,e.z),this}max(e){return this.x=Math.max(this.x,e.x),this.y=Math.max(this.y,e.y),this.z=Math.max(this.z,e.z),this}clamp(e,t){return this.x=Math.max(e.x,Math.min(t.x,this.x)),this.y=Math.max(e.y,Math.min(t.y,this.y)),this.z=Math.max(e.z,Math.min(t.z,this.z)),this}clampScalar(e,t){return this.x=Math.max(e,Math.min(t,this.x)),this.y=Math.max(e,Math.min(t,this.y)),this.z=Math.max(e,Math.min(t,this.z)),this}clampLength(e,t){let n=this.length();return this.divideScalar(n||1).multiplyScalar(Math.max(e,Math.min(t,n)))}floor(){return this.x=Math.floor(this.x),this.y=Math.floor(this.y),this.z=Math.floor(this.z),this}ceil(){return this.x=Math.ceil(this.x),this.y=Math.ceil(this.y),this.z=Math.ceil(this.z),this}round(){return this.x=Math.round(this.x),this.y=Math.round(this.y),this.z=Math.round(this.z),this}roundToZero(){return this.x=Math.trunc(this.x),this.y=Math.trunc(this.y),this.z=Math.trunc(this.z),this}negate(){return this.x=-this.x,this.y=-this.y,this.z=-this.z,this}dot(e){return this.x*e.x+this.y*e.y+this.z*e.z}lengthSq(){return this.x*this.x+this.y*this.y+this.z*this.z}length(){return Math.sqrt(this.x*this.x+this.y*this.y+this.z*this.z)}manhattanLength(){return Math.abs(this.x)+Math.abs(this.y)+Math.abs(this.z)}normalize(){return this.divideScalar(this.length()||1)}setLength(e){return this.normalize().multiplyScalar(e)}lerp(e,t){return this.x+=(e.x-this.x)*t,this.y+=(e.y-this.y)*t,this.z+=(e.z-this.z)*t,this}lerpVectors(e,t,n){return this.x=e.x+(t.x-e.x)*n,this.y=e.y+(t.y-e.y)*n,this.z=e.z+(t.z-e.z)*n,this}cross(e){return this.crossVectors(this,e)}crossVectors(e,t){let n=e.x,i=e.y,s=e.z,a=t.x,o=t.y,l=t.z;return this.x=i*l-s*o,this.y=s*a-n*l,this.z=n*o-i*a,this}projectOnVector(e){let t=e.lengthSq();if(t===0)return this.set(0,0,0);let n=e.dot(this)/t;return this.copy(e).multiplyScalar(n)}projectOnPlane(e){return cs.copy(this).projectOnVector(e),this.sub(cs)}reflect(e){return this.sub(cs.copy(e).multiplyScalar(2*this.dot(e)))}angleTo(e){let t=Math.sqrt(this.lengthSq()*e.lengthSq());if(t===0)return Math.PI/2;let n=this.dot(e)/t;return Math.acos(ot(n,-1,1))}distanceTo(e){return Math.sqrt(this.distanceToSquared(e))}distanceToSquared(e){let t=this.x-e.x,n=this.y-e.y,i=this.z-e.z;return t*t+n*n+i*i}manhattanDistanceTo(e){return Math.abs(this.x-e.x)+Math.abs(this.y-e.y)+Math.abs(this.z-e.z)}setFromSpherical(e){return this.setFromSphericalCoords(e.radius,e.phi,e.theta)}setFromSphericalCoords(e,t,n){let i=Math.sin(t)*e;return this.x=i*Math.sin(n),this.y=Math.cos(t)*e,this.z=i*Math.cos(n),this}setFromCylindrical(e){return this.setFromCylindricalCoords(e.radius,e.theta,e.y)}setFromCylindricalCoords(e,t,n){return this.x=e*Math.sin(t),this.y=n,this.z=e*Math.cos(t),this}setFromMatrixPosition(e){let t=e.elements;return this.x=t[12],this.y=t[13],this.z=t[14],this}setFromMatrixScale(e){let t=this.setFromMatrixColumn(e,0).length(),n=this.setFromMatrixColumn(e,1).length(),i=this.setFromMatrixColumn(e,2).length();return this.x=t,this.y=n,this.z=i,this}setFromMatrixColumn(e,t){return this.fromArray(e.elements,4*t)}setFromMatrix3Column(e,t){return this.fromArray(e.elements,3*t)}setFromEuler(e){return this.x=e._x,this.y=e._y,this.z=e._z,this}setFromColor(e){return this.x=e.r,this.y=e.g,this.z=e.b,this}equals(e){return e.x===this.x&&e.y===this.y&&e.z===this.z}fromArray(e,t=0){return this.x=e[t],this.y=e[t+1],this.z=e[t+2],this}toArray(e=[],t=0){return e[t]=this.x,e[t+1]=this.y,e[t+2]=this.z,e}fromBufferAttribute(e,t){return this.x=e.getX(t),this.y=e.getY(t),this.z=e.getZ(t),this}random(){return this.x=Math.random(),this.y=Math.random(),this.z=Math.random(),this}randomDirection(){let e=Math.random()*Math.PI*2,t=2*Math.random()-1,n=Math.sqrt(1-t*t);return this.x=n*Math.cos(e),this.y=t,this.z=n*Math.sin(e),this}*[Symbol.iterator](){yield this.x,yield this.y,yield this.z}},cs=new w,d1=new Rt,zt=class{constructor(e=new w(1/0,1/0,1/0),t=new w(-1/0,-1/0,-1/0)){this.isBox3=!0,this.min=e,this.max=t}set(e,t){return this.min.copy(e),this.max.copy(t),this}setFromArray(e){this.makeEmpty();for(let t=0,n=e.length;t<n;t+=3)this.expandByPoint(Dt.fromArray(e,t));return this}setFromBufferAttribute(e){this.makeEmpty();for(let t=0,n=e.count;t<n;t++)this.expandByPoint(Dt.fromBufferAttribute(e,t));return this}setFromPoints(e){this.makeEmpty();for(let t=0,n=e.length;t<n;t++)this.expandByPoint(e[t]);return this}setFromCenterAndSize(e,t){let n=Dt.copy(t).multiplyScalar(.5);return this.min.copy(e).sub(n),this.max.copy(e).add(n),this}setFromObject(e,t=!1){return this.makeEmpty(),this.expandByObject(e,t)}clone(){return new this.constructor().copy(this)}copy(e){return this.min.copy(e.min),this.max.copy(e.max),this}makeEmpty(){return this.min.x=this.min.y=this.min.z=1/0,this.max.x=this.max.y=this.max.z=-1/0,this}isEmpty(){return this.max.x<this.min.x||this.max.y<this.min.y||this.max.z<this.min.z}getCenter(e){return this.isEmpty()?e.set(0,0,0):e.addVectors(this.min,this.max).multiplyScalar(.5)}getSize(e){return this.isEmpty()?e.set(0,0,0):e.subVectors(this.max,this.min)}expandByPoint(e){return this.min.min(e),this.max.max(e),this}expandByVector(e){return this.min.sub(e),this.max.add(e),this}expandByScalar(e){return this.min.addScalar(-e),this.max.addScalar(e),this}expandByObject(e,t=!1){e.updateWorldMatrix(!1,!1);let n=e.geometry;if(n!==void 0){let s=n.getAttribute("position");if(t===!0&&s!==void 0&&e.isInstancedMesh!==!0)for(let a=0,o=s.count;a<o;a++)e.isMesh===!0?e.getVertexPosition(a,Dt):Dt.fromBufferAttribute(s,a),Dt.applyMatrix4(e.matrixWorld),this.expandByPoint(Dt);else e.boundingBox!==void 0?(e.boundingBox===null&&e.computeBoundingBox(),Rr.copy(e.boundingBox)):(n.boundingBox===null&&n.computeBoundingBox(),Rr.copy(n.boundingBox)),Rr.applyMatrix4(e.matrixWorld),this.union(Rr)}let i=e.children;for(let s=0,a=i.length;s<a;s++)this.expandByObject(i[s],t);return this}containsPoint(e){return e.x>=this.min.x&&e.x<=this.max.x&&e.y>=this.min.y&&e.y<=this.max.y&&e.z>=this.min.z&&e.z<=this.max.z}containsBox(e){return this.min.x<=e.min.x&&e.max.x<=this.max.x&&this.min.y<=e.min.y&&e.max.y<=this.max.y&&this.min.z<=e.min.z&&e.max.z<=this.max.z}getParameter(e,t){return t.set((e.x-this.min.x)/(this.max.x-this.min.x),(e.y-this.min.y)/(this.max.y-this.min.y),(e.z-this.min.z)/(this.max.z-this.min.z))}intersectsBox(e){return e.max.x>=this.min.x&&e.min.x<=this.max.x&&e.max.y>=this.min.y&&e.min.y<=this.max.y&&e.max.z>=this.min.z&&e.min.z<=this.max.z}intersectsSphere(e){return this.clampPoint(e.center,Dt),Dt.distanceToSquared(e.center)<=e.radius*e.radius}intersectsPlane(e){let t,n;return e.normal.x>0?(t=e.normal.x*this.min.x,n=e.normal.x*this.max.x):(t=e.normal.x*this.max.x,n=e.normal.x*this.min.x),e.normal.y>0?(t+=e.normal.y*this.min.y,n+=e.normal.y*this.max.y):(t+=e.normal.y*this.max.y,n+=e.normal.y*this.min.y),e.normal.z>0?(t+=e.normal.z*this.min.z,n+=e.normal.z*this.max.z):(t+=e.normal.z*this.max.z,n+=e.normal.z*this.min.z),t<=-e.constant&&n>=-e.constant}intersectsTriangle(e){if(this.isEmpty())return!1;this.getCenter(Xi),Cr.subVectors(this.max,Xi),li.subVectors(e.a,Xi),ci.subVectors(e.b,Xi),hi.subVectors(e.c,Xi),gn.subVectors(ci,li),vn.subVectors(hi,ci),Fn.subVectors(li,hi);let t=[0,-gn.z,gn.y,0,-vn.z,vn.y,0,-Fn.z,Fn.y,gn.z,0,-gn.x,vn.z,0,-vn.x,Fn.z,0,-Fn.x,-gn.y,gn.x,0,-vn.y,vn.x,0,-Fn.y,Fn.x,0];return!!hs(t,li,ci,hi,Cr)&&(t=[1,0,0,0,1,0,0,0,1],!!hs(t,li,ci,hi,Cr)&&(Pr.crossVectors(gn,vn),t=[Pr.x,Pr.y,Pr.z],hs(t,li,ci,hi,Cr)))}clampPoint(e,t){return t.copy(e).clamp(this.min,this.max)}distanceToPoint(e){return this.clampPoint(e,Dt).distanceTo(e)}getBoundingSphere(e){return this.isEmpty()?e.makeEmpty():(this.getCenter(e.center),e.radius=.5*this.getSize(Dt).length()),e}intersect(e){return this.min.max(e.min),this.max.min(e.max),this.isEmpty()&&this.makeEmpty(),this}union(e){return this.min.min(e.min),this.max.max(e.max),this}applyMatrix4(e){return this.isEmpty()||(tn[0].set(this.min.x,this.min.y,this.min.z).applyMatrix4(e),tn[1].set(this.min.x,this.min.y,this.max.z).applyMatrix4(e),tn[2].set(this.min.x,this.max.y,this.min.z).applyMatrix4(e),tn[3].set(this.min.x,this.max.y,this.max.z).applyMatrix4(e),tn[4].set(this.max.x,this.min.y,this.min.z).applyMatrix4(e),tn[5].set(this.max.x,this.min.y,this.max.z).applyMatrix4(e),tn[6].set(this.max.x,this.max.y,this.min.z).applyMatrix4(e),tn[7].set(this.max.x,this.max.y,this.max.z).applyMatrix4(e),this.setFromPoints(tn)),this}translate(e){return this.min.add(e),this.max.add(e),this}equals(e){return e.min.equals(this.min)&&e.max.equals(this.max)}},tn=[new w,new w,new w,new w,new w,new w,new w,new w],Dt=new w,Rr=new zt,li=new w,ci=new w,hi=new w,gn=new w,vn=new w,Fn=new w,Xi=new w,Cr=new w,Pr=new w,Bn=new w;function hs(r,e,t,n,i){for(let s=0,a=r.length-3;s<=a;s+=3){Bn.fromArray(r,s);let o=i.x*Math.abs(Bn.x)+i.y*Math.abs(Bn.y)+i.z*Math.abs(Bn.z),l=e.dot(Bn),c=t.dot(Bn),h=n.dot(Bn);if(Math.max(-Math.max(l,c,h),Math.min(l,c,h))>o)return!1}return!0}var vc=new zt,ji=new w,us=new w,kt=class{constructor(e=new w,t=-1){this.isSphere=!0,this.center=e,this.radius=t}set(e,t){return this.center.copy(e),this.radius=t,this}setFromPoints(e,t){let n=this.center;t!==void 0?n.copy(t):vc.setFromPoints(e).getCenter(n);let i=0;for(let s=0,a=e.length;s<a;s++)i=Math.max(i,n.distanceToSquared(e[s]));return this.radius=Math.sqrt(i),this}copy(e){return this.center.copy(e.center),this.radius=e.radius,this}isEmpty(){return this.radius<0}makeEmpty(){return this.center.set(0,0,0),this.radius=-1,this}containsPoint(e){return e.distanceToSquared(this.center)<=this.radius*this.radius}distanceToPoint(e){return e.distanceTo(this.center)-this.radius}intersectsSphere(e){let t=this.radius+e.radius;return e.center.distanceToSquared(this.center)<=t*t}intersectsBox(e){return e.intersectsSphere(this)}intersectsPlane(e){return Math.abs(e.distanceToPoint(this.center))<=this.radius}clampPoint(e,t){let n=this.center.distanceToSquared(e);return t.copy(e),n>this.radius*this.radius&&(t.sub(this.center).normalize(),t.multiplyScalar(this.radius).add(this.center)),t}getBoundingBox(e){return this.isEmpty()?(e.makeEmpty(),e):(e.set(this.center,this.center),e.expandByScalar(this.radius),e)}applyMatrix4(e){return this.center.applyMatrix4(e),this.radius=this.radius*e.getMaxScaleOnAxis(),this}translate(e){return this.center.add(e),this}expandByPoint(e){if(this.isEmpty())return this.center.copy(e),this.radius=0,this;ji.subVectors(e,this.center);let t=ji.lengthSq();if(t>this.radius*this.radius){let n=Math.sqrt(t),i=.5*(n-this.radius);this.center.addScaledVector(ji,i/n),this.radius+=i}return this}union(e){return e.isEmpty()?this:this.isEmpty()?(this.copy(e),this):(this.center.equals(e.center)===!0?this.radius=Math.max(this.radius,e.radius):(us.subVectors(e.center,this.center).setLength(e.radius),this.expandByPoint(ji.copy(e.center).add(us)),this.expandByPoint(ji.copy(e.center).sub(us))),this)}equals(e){return e.center.equals(this.center)&&e.radius===this.radius}clone(){return new this.constructor().copy(this)}},nn=new w,ds=new w,Ir=new w,_n=new w,ps=new w,Lr=new w,ms=new w,Pi=class{constructor(e=new w,t=new w(0,0,-1)){this.origin=e,this.direction=t}set(e,t){return this.origin.copy(e),this.direction.copy(t),this}copy(e){return this.origin.copy(e.origin),this.direction.copy(e.direction),this}at(e,t){return t.copy(this.origin).addScaledVector(this.direction,e)}lookAt(e){return this.direction.copy(e).sub(this.origin).normalize(),this}recast(e){return this.origin.copy(this.at(e,nn)),this}closestPointToPoint(e,t){t.subVectors(e,this.origin);let n=t.dot(this.direction);return n<0?t.copy(this.origin):t.copy(this.origin).addScaledVector(this.direction,n)}distanceToPoint(e){return Math.sqrt(this.distanceSqToPoint(e))}distanceSqToPoint(e){let t=nn.subVectors(e,this.origin).dot(this.direction);return t<0?this.origin.distanceToSquared(e):(nn.copy(this.origin).addScaledVector(this.direction,t),nn.distanceToSquared(e))}distanceSqToSegment(e,t,n,i){ds.copy(e).add(t).multiplyScalar(.5),Ir.copy(t).sub(e).normalize(),_n.copy(this.origin).sub(ds);let s=.5*e.distanceTo(t),a=-this.direction.dot(Ir),o=_n.dot(this.direction),l=-_n.dot(Ir),c=_n.lengthSq(),h=Math.abs(1-a*a),d,u,p,f;if(h>0)if(d=a*l-o,u=a*o-l,f=s*h,d>=0)if(u>=-f)if(u<=f){let y=1/h;d*=y,u*=y,p=d*(d+a*u+2*o)+u*(a*d+u+2*l)+c}else u=s,d=Math.max(0,-(a*u+o)),p=-d*d+u*(u+2*l)+c;else u=-s,d=Math.max(0,-(a*u+o)),p=-d*d+u*(u+2*l)+c;else u<=-f?(d=Math.max(0,-(-a*s+o)),u=d>0?-s:Math.min(Math.max(-s,-l),s),p=-d*d+u*(u+2*l)+c):u<=f?(d=0,u=Math.min(Math.max(-s,-l),s),p=u*(u+2*l)+c):(d=Math.max(0,-(a*s+o)),u=d>0?s:Math.min(Math.max(-s,-l),s),p=-d*d+u*(u+2*l)+c);else u=a>0?-s:s,d=Math.max(0,-(a*u+o)),p=-d*d+u*(u+2*l)+c;return n&&n.copy(this.origin).addScaledVector(this.direction,d),i&&i.copy(ds).addScaledVector(Ir,u),p}intersectSphere(e,t){nn.subVectors(e.center,this.origin);let n=nn.dot(this.direction),i=nn.dot(nn)-n*n,s=e.radius*e.radius;if(i>s)return null;let a=Math.sqrt(s-i),o=n-a,l=n+a;return l<0?null:o<0?this.at(l,t):this.at(o,t)}intersectsSphere(e){return this.distanceSqToPoint(e.center)<=e.radius*e.radius}distanceToPlane(e){let t=e.normal.dot(this.direction);if(t===0)return e.distanceToPoint(this.origin)===0?0:null;let n=-(this.origin.dot(e.normal)+e.constant)/t;return n>=0?n:null}intersectPlane(e,t){let n=this.distanceToPlane(e);return n===null?null:this.at(n,t)}intersectsPlane(e){let t=e.distanceToPoint(this.origin);return t===0?!0:e.normal.dot(this.direction)*t<0}intersectBox(e,t){let n,i,s,a,o,l,c=1/this.direction.x,h=1/this.direction.y,d=1/this.direction.z,u=this.origin;return c>=0?(n=(e.min.x-u.x)*c,i=(e.max.x-u.x)*c):(n=(e.max.x-u.x)*c,i=(e.min.x-u.x)*c),h>=0?(s=(e.min.y-u.y)*h,a=(e.max.y-u.y)*h):(s=(e.max.y-u.y)*h,a=(e.min.y-u.y)*h),n>a||s>i?null:((s>n||isNaN(n))&&(n=s),(a<i||isNaN(i))&&(i=a),d>=0?(o=(e.min.z-u.z)*d,l=(e.max.z-u.z)*d):(o=(e.max.z-u.z)*d,l=(e.min.z-u.z)*d),n>l||o>i?null:((o>n||n!=n)&&(n=o),(l<i||i!=i)&&(i=l),i<0?null:this.at(n>=0?n:i,t)))}intersectsBox(e){return this.intersectBox(e,nn)!==null}intersectTriangle(e,t,n,i,s){ps.subVectors(t,e),Lr.subVectors(n,e),ms.crossVectors(ps,Lr);let a,o=this.direction.dot(ms);if(o>0){if(i)return null;a=1}else{if(!(o<0))return null;a=-1,o=-o}_n.subVectors(this.origin,e);let l=a*this.direction.dot(Lr.crossVectors(_n,Lr));if(l<0)return null;let c=a*this.direction.dot(ps.cross(_n));if(c<0||l+c>o)return null;let h=-a*_n.dot(ms);return h<0?null:this.at(h/o,s)}applyMatrix4(e){return this.origin.applyMatrix4(e),this.direction.transformDirection(e),this}equals(e){return e.origin.equals(this.origin)&&e.direction.equals(this.direction)}clone(){return new this.constructor().copy(this)}},xe=class r{constructor(e,t,n,i,s,a,o,l,c,h,d,u,p,f,y,_){r.prototype.isMatrix4=!0,this.elements=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1],e!==void 0&&this.set(e,t,n,i,s,a,o,l,c,h,d,u,p,f,y,_)}set(e,t,n,i,s,a,o,l,c,h,d,u,p,f,y,_){let m=this.elements;return m[0]=e,m[4]=t,m[8]=n,m[12]=i,m[1]=s,m[5]=a,m[9]=o,m[13]=l,m[2]=c,m[6]=h,m[10]=d,m[14]=u,m[3]=p,m[7]=f,m[11]=y,m[15]=_,this}identity(){return this.set(1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1),this}clone(){return new r().fromArray(this.elements)}copy(e){let t=this.elements,n=e.elements;return t[0]=n[0],t[1]=n[1],t[2]=n[2],t[3]=n[3],t[4]=n[4],t[5]=n[5],t[6]=n[6],t[7]=n[7],t[8]=n[8],t[9]=n[9],t[10]=n[10],t[11]=n[11],t[12]=n[12],t[13]=n[13],t[14]=n[14],t[15]=n[15],this}copyPosition(e){let t=this.elements,n=e.elements;return t[12]=n[12],t[13]=n[13],t[14]=n[14],this}setFromMatrix3(e){let t=e.elements;return this.set(t[0],t[3],t[6],0,t[1],t[4],t[7],0,t[2],t[5],t[8],0,0,0,0,1),this}extractBasis(e,t,n){return e.setFromMatrixColumn(this,0),t.setFromMatrixColumn(this,1),n.setFromMatrixColumn(this,2),this}makeBasis(e,t,n){return this.set(e.x,t.x,n.x,0,e.y,t.y,n.y,0,e.z,t.z,n.z,0,0,0,0,1),this}extractRotation(e){let t=this.elements,n=e.elements,i=1/ui.setFromMatrixColumn(e,0).length(),s=1/ui.setFromMatrixColumn(e,1).length(),a=1/ui.setFromMatrixColumn(e,2).length();return t[0]=n[0]*i,t[1]=n[1]*i,t[2]=n[2]*i,t[3]=0,t[4]=n[4]*s,t[5]=n[5]*s,t[6]=n[6]*s,t[7]=0,t[8]=n[8]*a,t[9]=n[9]*a,t[10]=n[10]*a,t[11]=0,t[12]=0,t[13]=0,t[14]=0,t[15]=1,this}makeRotationFromEuler(e){let t=this.elements,n=e.x,i=e.y,s=e.z,a=Math.cos(n),o=Math.sin(n),l=Math.cos(i),c=Math.sin(i),h=Math.cos(s),d=Math.sin(s);if(e.order==="XYZ"){let u=a*h,p=a*d,f=o*h,y=o*d;t[0]=l*h,t[4]=-l*d,t[8]=c,t[1]=p+f*c,t[5]=u-y*c,t[9]=-o*l,t[2]=y-u*c,t[6]=f+p*c,t[10]=a*l}else if(e.order==="YXZ"){let u=l*h,p=l*d,f=c*h,y=c*d;t[0]=u+y*o,t[4]=f*o-p,t[8]=a*c,t[1]=a*d,t[5]=a*h,t[9]=-o,t[2]=p*o-f,t[6]=y+u*o,t[10]=a*l}else if(e.order==="ZXY"){let u=l*h,p=l*d,f=c*h,y=c*d;t[0]=u-y*o,t[4]=-a*d,t[8]=f+p*o,t[1]=p+f*o,t[5]=a*h,t[9]=y-u*o,t[2]=-a*c,t[6]=o,t[10]=a*l}else if(e.order==="ZYX"){let u=a*h,p=a*d,f=o*h,y=o*d;t[0]=l*h,t[4]=f*c-p,t[8]=u*c+y,t[1]=l*d,t[5]=y*c+u,t[9]=p*c-f,t[2]=-c,t[6]=o*l,t[10]=a*l}else if(e.order==="YZX"){let u=a*l,p=a*c,f=o*l,y=o*c;t[0]=l*h,t[4]=y-u*d,t[8]=f*d+p,t[1]=d,t[5]=a*h,t[9]=-o*h,t[2]=-c*h,t[6]=p*d+f,t[10]=u-y*d}else if(e.order==="XZY"){let u=a*l,p=a*c,f=o*l,y=o*c;t[0]=l*h,t[4]=-d,t[8]=c*h,t[1]=u*d+y,t[5]=a*h,t[9]=p*d-f,t[2]=f*d-p,t[6]=o*h,t[10]=y*d+u}return t[3]=0,t[7]=0,t[11]=0,t[12]=0,t[13]=0,t[14]=0,t[15]=1,this}makeRotationFromQuaternion(e){return this.compose(_c,e,xc)}lookAt(e,t,n){let i=this.elements;return vt.subVectors(e,t),vt.lengthSq()===0&&(vt.z=1),vt.normalize(),xn.crossVectors(n,vt),xn.lengthSq()===0&&(Math.abs(n.z)===1?vt.x+=1e-4:vt.z+=1e-4,vt.normalize(),xn.crossVectors(n,vt)),xn.normalize(),Ur.crossVectors(vt,xn),i[0]=xn.x,i[4]=Ur.x,i[8]=vt.x,i[1]=xn.y,i[5]=Ur.y,i[9]=vt.y,i[2]=xn.z,i[6]=Ur.z,i[10]=vt.z,this}multiply(e){return this.multiplyMatrices(this,e)}premultiply(e){return this.multiplyMatrices(e,this)}multiplyMatrices(e,t){let n=e.elements,i=t.elements,s=this.elements,a=n[0],o=n[4],l=n[8],c=n[12],h=n[1],d=n[5],u=n[9],p=n[13],f=n[2],y=n[6],_=n[10],m=n[14],g=n[3],v=n[7],x=n[11],T=n[15],E=i[0],C=i[4],F=i[8],N=i[12],k=i[1],W=i[5],z=i[9],j=i[13],H=i[2],q=i[6],K=i[10],re=i[14],se=i[3],oe=i[7],ge=i[11],Q=i[15];return s[0]=a*E+o*k+l*H+c*se,s[4]=a*C+o*W+l*q+c*oe,s[8]=a*F+o*z+l*K+c*ge,s[12]=a*N+o*j+l*re+c*Q,s[1]=h*E+d*k+u*H+p*se,s[5]=h*C+d*W+u*q+p*oe,s[9]=h*F+d*z+u*K+p*ge,s[13]=h*N+d*j+u*re+p*Q,s[2]=f*E+y*k+_*H+m*se,s[6]=f*C+y*W+_*q+m*oe,s[10]=f*F+y*z+_*K+m*ge,s[14]=f*N+y*j+_*re+m*Q,s[3]=g*E+v*k+x*H+T*se,s[7]=g*C+v*W+x*q+T*oe,s[11]=g*F+v*z+x*K+T*ge,s[15]=g*N+v*j+x*re+T*Q,this}multiplyScalar(e){let t=this.elements;return t[0]*=e,t[4]*=e,t[8]*=e,t[12]*=e,t[1]*=e,t[5]*=e,t[9]*=e,t[13]*=e,t[2]*=e,t[6]*=e,t[10]*=e,t[14]*=e,t[3]*=e,t[7]*=e,t[11]*=e,t[15]*=e,this}determinant(){let e=this.elements,t=e[0],n=e[4],i=e[8],s=e[12],a=e[1],o=e[5],l=e[9],c=e[13],h=e[2],d=e[6],u=e[10],p=e[14];return e[3]*(+s*l*d-i*c*d-s*o*u+n*c*u+i*o*p-n*l*p)+e[7]*(+t*l*p-t*c*u+s*a*u-i*a*p+i*c*h-s*l*h)+e[11]*(+t*c*d-t*o*p-s*a*d+n*a*p+s*o*h-n*c*h)+e[15]*(-i*o*h-t*l*d+t*o*u+i*a*d-n*a*u+n*l*h)}transpose(){let e=this.elements,t;return t=e[1],e[1]=e[4],e[4]=t,t=e[2],e[2]=e[8],e[8]=t,t=e[6],e[6]=e[9],e[9]=t,t=e[3],e[3]=e[12],e[12]=t,t=e[7],e[7]=e[13],e[13]=t,t=e[11],e[11]=e[14],e[14]=t,this}setPosition(e,t,n){let i=this.elements;return e.isVector3?(i[12]=e.x,i[13]=e.y,i[14]=e.z):(i[12]=e,i[13]=t,i[14]=n),this}invert(){let e=this.elements,t=e[0],n=e[1],i=e[2],s=e[3],a=e[4],o=e[5],l=e[6],c=e[7],h=e[8],d=e[9],u=e[10],p=e[11],f=e[12],y=e[13],_=e[14],m=e[15],g=d*_*c-y*u*c+y*l*p-o*_*p-d*l*m+o*u*m,v=f*u*c-h*_*c-f*l*p+a*_*p+h*l*m-a*u*m,x=h*y*c-f*d*c+f*o*p-a*y*p-h*o*m+a*d*m,T=f*d*l-h*y*l-f*o*u+a*y*u+h*o*_-a*d*_,E=t*g+n*v+i*x+s*T;if(E===0)return this.set(0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0);let C=1/E;return e[0]=g*C,e[1]=(y*u*s-d*_*s-y*i*p+n*_*p+d*i*m-n*u*m)*C,e[2]=(o*_*s-y*l*s+y*i*c-n*_*c-o*i*m+n*l*m)*C,e[3]=(d*l*s-o*u*s-d*i*c+n*u*c+o*i*p-n*l*p)*C,e[4]=v*C,e[5]=(h*_*s-f*u*s+f*i*p-t*_*p-h*i*m+t*u*m)*C,e[6]=(f*l*s-a*_*s-f*i*c+t*_*c+a*i*m-t*l*m)*C,e[7]=(a*u*s-h*l*s+h*i*c-t*u*c-a*i*p+t*l*p)*C,e[8]=x*C,e[9]=(f*d*s-h*y*s-f*n*p+t*y*p+h*n*m-t*d*m)*C,e[10]=(a*y*s-f*o*s+f*n*c-t*y*c-a*n*m+t*o*m)*C,e[11]=(h*o*s-a*d*s-h*n*c+t*d*c+a*n*p-t*o*p)*C,e[12]=T*C,e[13]=(h*y*i-f*d*i+f*n*u-t*y*u-h*n*_+t*d*_)*C,e[14]=(f*o*i-a*y*i-f*n*l+t*y*l+a*n*_-t*o*_)*C,e[15]=(a*d*i-h*o*i+h*n*l-t*d*l-a*n*u+t*o*u)*C,this}scale(e){let t=this.elements,n=e.x,i=e.y,s=e.z;return t[0]*=n,t[4]*=i,t[8]*=s,t[1]*=n,t[5]*=i,t[9]*=s,t[2]*=n,t[6]*=i,t[10]*=s,t[3]*=n,t[7]*=i,t[11]*=s,this}getMaxScaleOnAxis(){let e=this.elements,t=e[0]*e[0]+e[1]*e[1]+e[2]*e[2],n=e[4]*e[4]+e[5]*e[5]+e[6]*e[6],i=e[8]*e[8]+e[9]*e[9]+e[10]*e[10];return Math.sqrt(Math.max(t,n,i))}makeTranslation(e,t,n){return e.isVector3?this.set(1,0,0,e.x,0,1,0,e.y,0,0,1,e.z,0,0,0,1):this.set(1,0,0,e,0,1,0,t,0,0,1,n,0,0,0,1),this}makeRotationX(e){let t=Math.cos(e),n=Math.sin(e);return this.set(1,0,0,0,0,t,-n,0,0,n,t,0,0,0,0,1),this}makeRotationY(e){let t=Math.cos(e),n=Math.sin(e);return this.set(t,0,n,0,0,1,0,0,-n,0,t,0,0,0,0,1),this}makeRotationZ(e){let t=Math.cos(e),n=Math.sin(e);return this.set(t,-n,0,0,n,t,0,0,0,0,1,0,0,0,0,1),this}makeRotationAxis(e,t){let n=Math.cos(t),i=Math.sin(t),s=1-n,a=e.x,o=e.y,l=e.z,c=s*a,h=s*o;return this.set(c*a+n,c*o-i*l,c*l+i*o,0,c*o+i*l,h*o+n,h*l-i*a,0,c*l-i*o,h*l+i*a,s*l*l+n,0,0,0,0,1),this}makeScale(e,t,n){return this.set(e,0,0,0,0,t,0,0,0,0,n,0,0,0,0,1),this}makeShear(e,t,n,i,s,a){return this.set(1,n,s,0,e,1,a,0,t,i,1,0,0,0,0,1),this}compose(e,t,n){let i=this.elements,s=t._x,a=t._y,o=t._z,l=t._w,c=s+s,h=a+a,d=o+o,u=s*c,p=s*h,f=s*d,y=a*h,_=a*d,m=o*d,g=l*c,v=l*h,x=l*d,T=n.x,E=n.y,C=n.z;return i[0]=(1-(y+m))*T,i[1]=(p+x)*T,i[2]=(f-v)*T,i[3]=0,i[4]=(p-x)*E,i[5]=(1-(u+m))*E,i[6]=(_+g)*E,i[7]=0,i[8]=(f+v)*C,i[9]=(_-g)*C,i[10]=(1-(u+y))*C,i[11]=0,i[12]=e.x,i[13]=e.y,i[14]=e.z,i[15]=1,this}decompose(e,t,n){let i=this.elements,s=ui.set(i[0],i[1],i[2]).length(),a=ui.set(i[4],i[5],i[6]).length(),o=ui.set(i[8],i[9],i[10]).length();this.determinant()<0&&(s=-s),e.x=i[12],e.y=i[13],e.z=i[14],Nt.copy(this);let l=1/s,c=1/a,h=1/o;return Nt.elements[0]*=l,Nt.elements[1]*=l,Nt.elements[2]*=l,Nt.elements[4]*=c,Nt.elements[5]*=c,Nt.elements[6]*=c,Nt.elements[8]*=h,Nt.elements[9]*=h,Nt.elements[10]*=h,t.setFromRotationMatrix(Nt),n.x=s,n.y=a,n.z=o,this}makePerspective(e,t,n,i,s,a,o=2e3){let l=this.elements,c=2*s/(t-e),h=2*s/(n-i),d=(t+e)/(t-e),u=(n+i)/(n-i),p,f;if(o===Ci)p=-(a+s)/(a-s),f=-2*a*s/(a-s);else{if(o!==p0)throw new Error("THREE.Matrix4.makePerspective(): Invalid coordinate system: "+o);p=-a/(a-s),f=-a*s/(a-s)}return l[0]=c,l[4]=0,l[8]=d,l[12]=0,l[1]=0,l[5]=h,l[9]=u,l[13]=0,l[2]=0,l[6]=0,l[10]=p,l[14]=f,l[3]=0,l[7]=0,l[11]=-1,l[15]=0,this}makeOrthographic(e,t,n,i,s,a,o=2e3){let l=this.elements,c=1/(t-e),h=1/(n-i),d=1/(a-s),u=(t+e)*c,p=(n+i)*h,f,y;if(o===Ci)f=(a+s)*d,y=-2*d;else{if(o!==p0)throw new Error("THREE.Matrix4.makeOrthographic(): Invalid coordinate system: "+o);f=s*d,y=-1*d}return l[0]=2*c,l[4]=0,l[8]=0,l[12]=-u,l[1]=0,l[5]=2*h,l[9]=0,l[13]=-p,l[2]=0,l[6]=0,l[10]=y,l[14]=-f,l[3]=0,l[7]=0,l[11]=0,l[15]=1,this}equals(e){let t=this.elements,n=e.elements;for(let i=0;i<16;i++)if(t[i]!==n[i])return!1;return!0}fromArray(e,t=0){for(let n=0;n<16;n++)this.elements[n]=e[n+t];return this}toArray(e=[],t=0){let n=this.elements;return e[t]=n[0],e[t+1]=n[1],e[t+2]=n[2],e[t+3]=n[3],e[t+4]=n[4],e[t+5]=n[5],e[t+6]=n[6],e[t+7]=n[7],e[t+8]=n[8],e[t+9]=n[9],e[t+10]=n[10],e[t+11]=n[11],e[t+12]=n[12],e[t+13]=n[13],e[t+14]=n[14],e[t+15]=n[15],e}},ui=new w,Nt=new xe,_c=new w(0,0,0),xc=new w(1,1,1),xn=new w,Ur=new w,vt=new w,p1=new xe,m1=new Rt,bt=class r{constructor(e=0,t=0,n=0,i=r.DEFAULT_ORDER){this.isEuler=!0,this._x=e,this._y=t,this._z=n,this._order=i}get x(){return this._x}set x(e){this._x=e,this._onChangeCallback()}get y(){return this._y}set y(e){this._y=e,this._onChangeCallback()}get z(){return this._z}set z(e){this._z=e,this._onChangeCallback()}get order(){return this._order}set order(e){this._order=e,this._onChangeCallback()}set(e,t,n,i=this._order){return this._x=e,this._y=t,this._z=n,this._order=i,this._onChangeCallback(),this}clone(){return new this.constructor(this._x,this._y,this._z,this._order)}copy(e){return this._x=e._x,this._y=e._y,this._z=e._z,this._order=e._order,this._onChangeCallback(),this}setFromRotationMatrix(e,t=this._order,n=!0){let i=e.elements,s=i[0],a=i[4],o=i[8],l=i[1],c=i[5],h=i[9],d=i[2],u=i[6],p=i[10];switch(t){case"XYZ":this._y=Math.asin(ot(o,-1,1)),Math.abs(o)<.9999999?(this._x=Math.atan2(-h,p),this._z=Math.atan2(-a,s)):(this._x=Math.atan2(u,c),this._z=0);break;case"YXZ":this._x=Math.asin(-ot(h,-1,1)),Math.abs(h)<.9999999?(this._y=Math.atan2(o,p),this._z=Math.atan2(l,c)):(this._y=Math.atan2(-d,s),this._z=0);break;case"ZXY":this._x=Math.asin(ot(u,-1,1)),Math.abs(u)<.9999999?(this._y=Math.atan2(-d,p),this._z=Math.atan2(-a,c)):(this._y=0,this._z=Math.atan2(l,s));break;case"ZYX":this._y=Math.asin(-ot(d,-1,1)),Math.abs(d)<.9999999?(this._x=Math.atan2(u,p),this._z=Math.atan2(l,s)):(this._x=0,this._z=Math.atan2(-a,c));break;case"YZX":this._z=Math.asin(ot(l,-1,1)),Math.abs(l)<.9999999?(this._x=Math.atan2(-h,c),this._y=Math.atan2(-d,s)):(this._x=0,this._y=Math.atan2(o,p));break;case"XZY":this._z=Math.asin(-ot(a,-1,1)),Math.abs(a)<.9999999?(this._x=Math.atan2(u,c),this._y=Math.atan2(o,s)):(this._x=Math.atan2(-h,p),this._y=0);break;default:console.warn("THREE.Euler: .setFromRotationMatrix() encountered an unknown order: "+t)}return this._order=t,n===!0&&this._onChangeCallback(),this}setFromQuaternion(e,t,n){return p1.makeRotationFromQuaternion(e),this.setFromRotationMatrix(p1,t,n)}setFromVector3(e,t=this._order){return this.set(e.x,e.y,e.z,t)}reorder(e){return m1.setFromEuler(this),this.setFromQuaternion(m1,e)}equals(e){return e._x===this._x&&e._y===this._y&&e._z===this._z&&e._order===this._order}fromArray(e){return this._x=e[0],this._y=e[1],this._z=e[2],e[3]!==void 0&&(this._order=e[3]),this._onChangeCallback(),this}toArray(e=[],t=0){return e[t]=this._x,e[t+1]=this._y,e[t+2]=this._z,e[t+3]=this._order,e}_onChange(e){return this._onChangeCallback=e,this}_onChangeCallback(){}*[Symbol.iterator](){yield this._x,yield this._y,yield this._z,yield this._order}};bt.DEFAULT_ORDER="XYZ";var v0=class{constructor(){this.mask=1}set(e){this.mask=(1<<e|0)>>>0}enable(e){this.mask|=1<<e|0}enableAll(){this.mask=-1}toggle(e){this.mask^=1<<e|0}disable(e){this.mask&=~(1<<e|0)}disableAll(){this.mask=0}test(e){return(this.mask&e.mask)!=0}isEnabled(e){return(this.mask&(1<<e|0))!=0}},yc=0,f1=new w,di=new Rt,rn=new xe,Dr=new w,qi=new w,bc=new w,Mc=new Rt,g1=new w(1,0,0),v1=new w(0,1,0),_1=new w(0,0,1),x1={type:"added"},Sc={type:"removed"},pi={type:"childadded",child:null},fs={type:"childremoved",child:null},dt=class r extends En{constructor(){super(),this.isObject3D=!0,Object.defineProperty(this,"id",{value:yc++}),this.uuid=Di(),this.name="",this.type="Object3D",this.parent=null,this.children=[],this.up=r.DEFAULT_UP.clone();let e=new w,t=new bt,n=new Rt,i=new w(1,1,1);t._onChange(function(){n.setFromEuler(t,!1)}),n._onChange(function(){t.setFromQuaternion(n,void 0,!1)}),Object.defineProperties(this,{position:{configurable:!0,enumerable:!0,value:e},rotation:{configurable:!0,enumerable:!0,value:t},quaternion:{configurable:!0,enumerable:!0,value:n},scale:{configurable:!0,enumerable:!0,value:i},modelViewMatrix:{value:new xe},normalMatrix:{value:new Re}}),this.matrix=new xe,this.matrixWorld=new xe,this.matrixAutoUpdate=r.DEFAULT_MATRIX_AUTO_UPDATE,this.matrixWorldAutoUpdate=r.DEFAULT_MATRIX_WORLD_AUTO_UPDATE,this.matrixWorldNeedsUpdate=!1,this.layers=new v0,this.visible=!0,this.castShadow=!1,this.receiveShadow=!1,this.frustumCulled=!0,this.renderOrder=0,this.animations=[],this.userData={}}onBeforeShadow(){}onAfterShadow(){}onBeforeRender(){}onAfterRender(){}applyMatrix4(e){this.matrixAutoUpdate&&this.updateMatrix(),this.matrix.premultiply(e),this.matrix.decompose(this.position,this.quaternion,this.scale)}applyQuaternion(e){return this.quaternion.premultiply(e),this}setRotationFromAxisAngle(e,t){this.quaternion.setFromAxisAngle(e,t)}setRotationFromEuler(e){this.quaternion.setFromEuler(e,!0)}setRotationFromMatrix(e){this.quaternion.setFromRotationMatrix(e)}setRotationFromQuaternion(e){this.quaternion.copy(e)}rotateOnAxis(e,t){return di.setFromAxisAngle(e,t),this.quaternion.multiply(di),this}rotateOnWorldAxis(e,t){return di.setFromAxisAngle(e,t),this.quaternion.premultiply(di),this}rotateX(e){return this.rotateOnAxis(g1,e)}rotateY(e){return this.rotateOnAxis(v1,e)}rotateZ(e){return this.rotateOnAxis(_1,e)}translateOnAxis(e,t){return f1.copy(e).applyQuaternion(this.quaternion),this.position.add(f1.multiplyScalar(t)),this}translateX(e){return this.translateOnAxis(g1,e)}translateY(e){return this.translateOnAxis(v1,e)}translateZ(e){return this.translateOnAxis(_1,e)}localToWorld(e){return this.updateWorldMatrix(!0,!1),e.applyMatrix4(this.matrixWorld)}worldToLocal(e){return this.updateWorldMatrix(!0,!1),e.applyMatrix4(rn.copy(this.matrixWorld).invert())}lookAt(e,t,n){e.isVector3?Dr.copy(e):Dr.set(e,t,n);let i=this.parent;this.updateWorldMatrix(!0,!1),qi.setFromMatrixPosition(this.matrixWorld),this.isCamera||this.isLight?rn.lookAt(qi,Dr,this.up):rn.lookAt(Dr,qi,this.up),this.quaternion.setFromRotationMatrix(rn),i&&(rn.extractRotation(i.matrixWorld),di.setFromRotationMatrix(rn),this.quaternion.premultiply(di.invert()))}add(e){if(arguments.length>1){for(let t=0;t<arguments.length;t++)this.add(arguments[t]);return this}return e===this?(console.error("THREE.Object3D.add: object can't be added as a child of itself.",e),this):(e&&e.isObject3D?(e.removeFromParent(),e.parent=this,this.children.push(e),e.dispatchEvent(x1),pi.child=e,this.dispatchEvent(pi),pi.child=null):console.error("THREE.Object3D.add: object not an instance of THREE.Object3D.",e),this)}remove(e){if(arguments.length>1){for(let n=0;n<arguments.length;n++)this.remove(arguments[n]);return this}let t=this.children.indexOf(e);return t!==-1&&(e.parent=null,this.children.splice(t,1),e.dispatchEvent(Sc),fs.child=e,this.dispatchEvent(fs),fs.child=null),this}removeFromParent(){let e=this.parent;return e!==null&&e.remove(this),this}clear(){return this.remove(...this.children)}attach(e){return this.updateWorldMatrix(!0,!1),rn.copy(this.matrixWorld).invert(),e.parent!==null&&(e.parent.updateWorldMatrix(!0,!1),rn.multiply(e.parent.matrixWorld)),e.applyMatrix4(rn),e.removeFromParent(),e.parent=this,this.children.push(e),e.updateWorldMatrix(!1,!0),e.dispatchEvent(x1),pi.child=e,this.dispatchEvent(pi),pi.child=null,this}getObjectById(e){return this.getObjectByProperty("id",e)}getObjectByName(e){return this.getObjectByProperty("name",e)}getObjectByProperty(e,t){if(this[e]===t)return this;for(let n=0,i=this.children.length;n<i;n++){let s=this.children[n].getObjectByProperty(e,t);if(s!==void 0)return s}}getObjectsByProperty(e,t,n=[]){this[e]===t&&n.push(this);let i=this.children;for(let s=0,a=i.length;s<a;s++)i[s].getObjectsByProperty(e,t,n);return n}getWorldPosition(e){return this.updateWorldMatrix(!0,!1),e.setFromMatrixPosition(this.matrixWorld)}getWorldQuaternion(e){return this.updateWorldMatrix(!0,!1),this.matrixWorld.decompose(qi,e,bc),e}getWorldScale(e){return this.updateWorldMatrix(!0,!1),this.matrixWorld.decompose(qi,Mc,e),e}getWorldDirection(e){this.updateWorldMatrix(!0,!1);let t=this.matrixWorld.elements;return e.set(t[8],t[9],t[10]).normalize()}raycast(){}traverse(e){e(this);let t=this.children;for(let n=0,i=t.length;n<i;n++)t[n].traverse(e)}traverseVisible(e){if(this.visible===!1)return;e(this);let t=this.children;for(let n=0,i=t.length;n<i;n++)t[n].traverseVisible(e)}traverseAncestors(e){let t=this.parent;t!==null&&(e(t),t.traverseAncestors(e))}updateMatrix(){this.matrix.compose(this.position,this.quaternion,this.scale),this.matrixWorldNeedsUpdate=!0}updateMatrixWorld(e){this.matrixAutoUpdate&&this.updateMatrix(),(this.matrixWorldNeedsUpdate||e)&&(this.matrixWorldAutoUpdate===!0&&(this.parent===null?this.matrixWorld.copy(this.matrix):this.matrixWorld.multiplyMatrices(this.parent.matrixWorld,this.matrix)),this.matrixWorldNeedsUpdate=!1,e=!0);let t=this.children;for(let n=0,i=t.length;n<i;n++)t[n].updateMatrixWorld(e)}updateWorldMatrix(e,t){let n=this.parent;if(e===!0&&n!==null&&n.updateWorldMatrix(!0,!1),this.matrixAutoUpdate&&this.updateMatrix(),this.matrixWorldAutoUpdate===!0&&(this.parent===null?this.matrixWorld.copy(this.matrix):this.matrixWorld.multiplyMatrices(this.parent.matrixWorld,this.matrix)),t===!0){let i=this.children;for(let s=0,a=i.length;s<a;s++)i[s].updateWorldMatrix(!1,!0)}}toJSON(e){let t=e===void 0||typeof e=="string",n={};t&&(e={geometries:{},materials:{},textures:{},images:{},shapes:{},skeletons:{},animations:{},nodes:{}},n.metadata={version:4.6,type:"Object",generator:"Object3D.toJSON"});let i={};function s(o,l){return o[l.uuid]===void 0&&(o[l.uuid]=l.toJSON(e)),l.uuid}if(i.uuid=this.uuid,i.type=this.type,this.name!==""&&(i.name=this.name),this.castShadow===!0&&(i.castShadow=!0),this.receiveShadow===!0&&(i.receiveShadow=!0),this.visible===!1&&(i.visible=!1),this.frustumCulled===!1&&(i.frustumCulled=!1),this.renderOrder!==0&&(i.renderOrder=this.renderOrder),Object.keys(this.userData).length>0&&(i.userData=this.userData),i.layers=this.layers.mask,i.matrix=this.matrix.toArray(),i.up=this.up.toArray(),this.matrixAutoUpdate===!1&&(i.matrixAutoUpdate=!1),this.isInstancedMesh&&(i.type="InstancedMesh",i.count=this.count,i.instanceMatrix=this.instanceMatrix.toJSON(),this.instanceColor!==null&&(i.instanceColor=this.instanceColor.toJSON())),this.isBatchedMesh&&(i.type="BatchedMesh",i.perObjectFrustumCulled=this.perObjectFrustumCulled,i.sortObjects=this.sortObjects,i.drawRanges=this._drawRanges,i.reservedRanges=this._reservedRanges,i.visibility=this._visibility,i.active=this._active,i.bounds=this._bounds.map(o=>({boxInitialized:o.boxInitialized,boxMin:o.box.min.toArray(),boxMax:o.box.max.toArray(),sphereInitialized:o.sphereInitialized,sphereRadius:o.sphere.radius,sphereCenter:o.sphere.center.toArray()})),i.maxInstanceCount=this._maxInstanceCount,i.maxVertexCount=this._maxVertexCount,i.maxIndexCount=this._maxIndexCount,i.geometryInitialized=this._geometryInitialized,i.geometryCount=this._geometryCount,i.matricesTexture=this._matricesTexture.toJSON(e),this._colorsTexture!==null&&(i.colorsTexture=this._colorsTexture.toJSON(e)),this.boundingSphere!==null&&(i.boundingSphere={center:i.boundingSphere.center.toArray(),radius:i.boundingSphere.radius}),this.boundingBox!==null&&(i.boundingBox={min:i.boundingBox.min.toArray(),max:i.boundingBox.max.toArray()})),this.isScene)this.background&&(this.background.isColor?i.background=this.background.toJSON():this.background.isTexture&&(i.background=this.background.toJSON(e).uuid)),this.environment&&this.environment.isTexture&&this.environment.isRenderTargetTexture!==!0&&(i.environment=this.environment.toJSON(e).uuid);else if(this.isMesh||this.isLine||this.isPoints){i.geometry=s(e.geometries,this.geometry);let o=this.geometry.parameters;if(o!==void 0&&o.shapes!==void 0){let l=o.shapes;if(Array.isArray(l))for(let c=0,h=l.length;c<h;c++){let d=l[c];s(e.shapes,d)}else s(e.shapes,l)}}if(this.isSkinnedMesh&&(i.bindMode=this.bindMode,i.bindMatrix=this.bindMatrix.toArray(),this.skeleton!==void 0&&(s(e.skeletons,this.skeleton),i.skeleton=this.skeleton.uuid)),this.material!==void 0)if(Array.isArray(this.material)){let o=[];for(let l=0,c=this.material.length;l<c;l++)o.push(s(e.materials,this.material[l]));i.material=o}else i.material=s(e.materials,this.material);if(this.children.length>0){i.children=[];for(let o=0;o<this.children.length;o++)i.children.push(this.children[o].toJSON(e).object)}if(this.animations.length>0){i.animations=[];for(let o=0;o<this.animations.length;o++){let l=this.animations[o];i.animations.push(s(e.animations,l))}}if(t){let o=a(e.geometries),l=a(e.materials),c=a(e.textures),h=a(e.images),d=a(e.shapes),u=a(e.skeletons),p=a(e.animations),f=a(e.nodes);o.length>0&&(n.geometries=o),l.length>0&&(n.materials=l),c.length>0&&(n.textures=c),h.length>0&&(n.images=h),d.length>0&&(n.shapes=d),u.length>0&&(n.skeletons=u),p.length>0&&(n.animations=p),f.length>0&&(n.nodes=f)}return n.object=i,n;function a(o){let l=[];for(let c in o){let h=o[c];delete h.metadata,l.push(h)}return l}}clone(e){return new this.constructor().copy(this,e)}copy(e,t=!0){if(this.name=e.name,this.up.copy(e.up),this.position.copy(e.position),this.rotation.order=e.rotation.order,this.quaternion.copy(e.quaternion),this.scale.copy(e.scale),this.matrix.copy(e.matrix),this.matrixWorld.copy(e.matrixWorld),this.matrixAutoUpdate=e.matrixAutoUpdate,this.matrixWorldAutoUpdate=e.matrixWorldAutoUpdate,this.matrixWorldNeedsUpdate=e.matrixWorldNeedsUpdate,this.layers.mask=e.layers.mask,this.visible=e.visible,this.castShadow=e.castShadow,this.receiveShadow=e.receiveShadow,this.frustumCulled=e.frustumCulled,this.renderOrder=e.renderOrder,this.animations=e.animations.slice(),this.userData=JSON.parse(JSON.stringify(e.userData)),t===!0)for(let n=0;n<e.children.length;n++){let i=e.children[n];this.add(i.clone())}return this}};dt.DEFAULT_UP=new w(0,1,0),dt.DEFAULT_MATRIX_AUTO_UPDATE=!0,dt.DEFAULT_MATRIX_WORLD_AUTO_UPDATE=!0;var Ot=new w,sn=new w,gs=new w,an=new w,mi=new w,fi=new w,y1=new w,vs=new w,_s=new w,xs=new w,ys=new We,bs=new We,Ms=new We,Mn=class r{constructor(e=new w,t=new w,n=new w){this.a=e,this.b=t,this.c=n}static getNormal(e,t,n,i){i.subVectors(n,t),Ot.subVectors(e,t),i.cross(Ot);let s=i.lengthSq();return s>0?i.multiplyScalar(1/Math.sqrt(s)):i.set(0,0,0)}static getBarycoord(e,t,n,i,s){Ot.subVectors(i,t),sn.subVectors(n,t),gs.subVectors(e,t);let a=Ot.dot(Ot),o=Ot.dot(sn),l=Ot.dot(gs),c=sn.dot(sn),h=sn.dot(gs),d=a*c-o*o;if(d===0)return s.set(0,0,0),null;let u=1/d,p=(c*l-o*h)*u,f=(a*h-o*l)*u;return s.set(1-p-f,f,p)}static containsPoint(e,t,n,i){return this.getBarycoord(e,t,n,i,an)!==null&&an.x>=0&&an.y>=0&&an.x+an.y<=1}static getInterpolation(e,t,n,i,s,a,o,l){return this.getBarycoord(e,t,n,i,an)===null?(l.x=0,l.y=0,"z"in l&&(l.z=0),"w"in l&&(l.w=0),null):(l.setScalar(0),l.addScaledVector(s,an.x),l.addScaledVector(a,an.y),l.addScaledVector(o,an.z),l)}static getInterpolatedAttribute(e,t,n,i,s,a){return ys.setScalar(0),bs.setScalar(0),Ms.setScalar(0),ys.fromBufferAttribute(e,t),bs.fromBufferAttribute(e,n),Ms.fromBufferAttribute(e,i),a.setScalar(0),a.addScaledVector(ys,s.x),a.addScaledVector(bs,s.y),a.addScaledVector(Ms,s.z),a}static isFrontFacing(e,t,n,i){return Ot.subVectors(n,t),sn.subVectors(e,t),Ot.cross(sn).dot(i)<0}set(e,t,n){return this.a.copy(e),this.b.copy(t),this.c.copy(n),this}setFromPointsAndIndices(e,t,n,i){return this.a.copy(e[t]),this.b.copy(e[n]),this.c.copy(e[i]),this}setFromAttributeAndIndices(e,t,n,i){return this.a.fromBufferAttribute(e,t),this.b.fromBufferAttribute(e,n),this.c.fromBufferAttribute(e,i),this}clone(){return new this.constructor().copy(this)}copy(e){return this.a.copy(e.a),this.b.copy(e.b),this.c.copy(e.c),this}getArea(){return Ot.subVectors(this.c,this.b),sn.subVectors(this.a,this.b),.5*Ot.cross(sn).length()}getMidpoint(e){return e.addVectors(this.a,this.b).add(this.c).multiplyScalar(1/3)}getNormal(e){return r.getNormal(this.a,this.b,this.c,e)}getPlane(e){return e.setFromCoplanarPoints(this.a,this.b,this.c)}getBarycoord(e,t){return r.getBarycoord(e,this.a,this.b,this.c,t)}getInterpolation(e,t,n,i,s){return r.getInterpolation(e,this.a,this.b,this.c,t,n,i,s)}containsPoint(e){return r.containsPoint(e,this.a,this.b,this.c)}isFrontFacing(e){return r.isFrontFacing(this.a,this.b,this.c,e)}intersectsBox(e){return e.intersectsTriangle(this)}closestPointToPoint(e,t){let n=this.a,i=this.b,s=this.c,a,o;mi.subVectors(i,n),fi.subVectors(s,n),vs.subVectors(e,n);let l=mi.dot(vs),c=fi.dot(vs);if(l<=0&&c<=0)return t.copy(n);_s.subVectors(e,i);let h=mi.dot(_s),d=fi.dot(_s);if(h>=0&&d<=h)return t.copy(i);let u=l*d-h*c;if(u<=0&&l>=0&&h<=0)return a=l/(l-h),t.copy(n).addScaledVector(mi,a);xs.subVectors(e,s);let p=mi.dot(xs),f=fi.dot(xs);if(f>=0&&p<=f)return t.copy(s);let y=p*c-l*f;if(y<=0&&c>=0&&f<=0)return o=c/(c-f),t.copy(n).addScaledVector(fi,o);let _=h*f-p*d;if(_<=0&&d-h>=0&&p-f>=0)return y1.subVectors(s,i),o=(d-h)/(d-h+(p-f)),t.copy(i).addScaledVector(y1,o);let m=1/(_+y+u);return a=y*m,o=u*m,t.copy(n).addScaledVector(mi,a).addScaledVector(fi,o)}equals(e){return e.a.equals(this.a)&&e.b.equals(this.b)&&e.c.equals(this.c)}},_l={aliceblue:15792383,antiquewhite:16444375,aqua:65535,aquamarine:8388564,azure:15794175,beige:16119260,bisque:16770244,black:0,blanchedalmond:16772045,blue:255,blueviolet:9055202,brown:10824234,burlywood:14596231,cadetblue:6266528,chartreuse:8388352,chocolate:13789470,coral:16744272,cornflowerblue:6591981,cornsilk:16775388,crimson:14423100,cyan:65535,darkblue:139,darkcyan:35723,darkgoldenrod:12092939,darkgray:11119017,darkgreen:25600,darkgrey:11119017,darkkhaki:12433259,darkmagenta:9109643,darkolivegreen:5597999,darkorange:16747520,darkorchid:10040012,darkred:9109504,darksalmon:15308410,darkseagreen:9419919,darkslateblue:4734347,darkslategray:3100495,darkslategrey:3100495,darkturquoise:52945,darkviolet:9699539,deeppink:16716947,deepskyblue:49151,dimgray:6908265,dimgrey:6908265,dodgerblue:2003199,firebrick:11674146,floralwhite:16775920,forestgreen:2263842,fuchsia:16711935,gainsboro:14474460,ghostwhite:16316671,gold:16766720,goldenrod:14329120,gray:8421504,green:32768,greenyellow:11403055,grey:8421504,honeydew:15794160,hotpink:16738740,indianred:13458524,indigo:4915330,ivory:16777200,khaki:15787660,lavender:15132410,lavenderblush:16773365,lawngreen:8190976,lemonchiffon:16775885,lightblue:11393254,lightcoral:15761536,lightcyan:14745599,lightgoldenrodyellow:16448210,lightgray:13882323,lightgreen:9498256,lightgrey:13882323,lightpink:16758465,lightsalmon:16752762,lightseagreen:2142890,lightskyblue:8900346,lightslategray:7833753,lightslategrey:7833753,lightsteelblue:11584734,lightyellow:16777184,lime:65280,limegreen:3329330,linen:16445670,magenta:16711935,maroon:8388608,mediumaquamarine:6737322,mediumblue:205,mediumorchid:12211667,mediumpurple:9662683,mediumseagreen:3978097,mediumslateblue:8087790,mediumspringgreen:64154,mediumturquoise:4772300,mediumvioletred:13047173,midnightblue:1644912,mintcream:16121850,mistyrose:16770273,moccasin:16770229,navajowhite:16768685,navy:128,oldlace:16643558,olive:8421376,olivedrab:7048739,orange:16753920,orangered:16729344,orchid:14315734,palegoldenrod:15657130,palegreen:10025880,paleturquoise:11529966,palevioletred:14381203,papayawhip:16773077,peachpuff:16767673,peru:13468991,pink:16761035,plum:14524637,powderblue:11591910,purple:8388736,rebeccapurple:6697881,red:16711680,rosybrown:12357519,royalblue:4286945,saddlebrown:9127187,salmon:16416882,sandybrown:16032864,seagreen:3050327,seashell:16774638,sienna:10506797,silver:12632256,skyblue:8900331,slateblue:6970061,slategray:7372944,slategrey:7372944,snow:16775930,springgreen:65407,steelblue:4620980,tan:13808780,teal:32896,thistle:14204888,tomato:16737095,turquoise:4251856,violet:15631086,wheat:16113331,white:16777215,whitesmoke:16119285,yellow:16776960,yellowgreen:10145074},yn={h:0,s:0,l:0},Nr={h:0,s:0,l:0};function Ss(r,e,t){return t<0&&(t+=1),t>1&&(t-=1),t<1/6?r+6*(e-r)*t:t<.5?e:t<2/3?r+6*(e-r)*(2/3-t):r}var Ee=class{constructor(e,t,n){return this.isColor=!0,this.r=1,this.g=1,this.b=1,this.set(e,t,n)}set(e,t,n){if(t===void 0&&n===void 0){let i=e;i&&i.isColor?this.copy(i):typeof i=="number"?this.setHex(i):typeof i=="string"&&this.setStyle(i)}else this.setRGB(e,t,n);return this}setScalar(e){return this.r=e,this.g=e,this.b=e,this}setHex(e,t=Xt){return e=Math.floor(e),this.r=(e>>16&255)/255,this.g=(e>>8&255)/255,this.b=(255&e)/255,Fe.toWorkingColorSpace(this,t),this}setRGB(e,t,n,i=Fe.workingColorSpace){return this.r=e,this.g=t,this.b=n,Fe.toWorkingColorSpace(this,i),this}setHSL(e,t,n,i=Fe.workingColorSpace){if(e=dc(e,1),t=ot(t,0,1),n=ot(n,0,1),t===0)this.r=this.g=this.b=n;else{let s=n<=.5?n*(1+t):n+t-n*t,a=2*n-s;this.r=Ss(a,s,e+1/3),this.g=Ss(a,s,e),this.b=Ss(a,s,e-1/3)}return Fe.toWorkingColorSpace(this,i),this}setStyle(e,t=Xt){function n(s){s!==void 0&&parseFloat(s)<1&&console.warn("THREE.Color: Alpha component of "+e+" will be ignored.")}let i;if(i=/^(\w+)\(([^\)]*)\)/.exec(e)){let s,a=i[1],o=i[2];switch(a){case"rgb":case"rgba":if(s=/^\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*(?:,\s*(\d*\.?\d+)\s*)?$/.exec(o))return n(s[4]),this.setRGB(Math.min(255,parseInt(s[1],10))/255,Math.min(255,parseInt(s[2],10))/255,Math.min(255,parseInt(s[3],10))/255,t);if(s=/^\s*(\d+)\%\s*,\s*(\d+)\%\s*,\s*(\d+)\%\s*(?:,\s*(\d*\.?\d+)\s*)?$/.exec(o))return n(s[4]),this.setRGB(Math.min(100,parseInt(s[1],10))/100,Math.min(100,parseInt(s[2],10))/100,Math.min(100,parseInt(s[3],10))/100,t);break;case"hsl":case"hsla":if(s=/^\s*(\d*\.?\d+)\s*,\s*(\d*\.?\d+)\%\s*,\s*(\d*\.?\d+)\%\s*(?:,\s*(\d*\.?\d+)\s*)?$/.exec(o))return n(s[4]),this.setHSL(parseFloat(s[1])/360,parseFloat(s[2])/100,parseFloat(s[3])/100,t);break;default:console.warn("THREE.Color: Unknown color model "+e)}}else if(i=/^\#([A-Fa-f\d]+)$/.exec(e)){let s=i[1],a=s.length;if(a===3)return this.setRGB(parseInt(s.charAt(0),16)/15,parseInt(s.charAt(1),16)/15,parseInt(s.charAt(2),16)/15,t);if(a===6)return this.setHex(parseInt(s,16),t);console.warn("THREE.Color: Invalid hex color "+e)}else if(e&&e.length>0)return this.setColorName(e,t);return this}setColorName(e,t=Xt){let n=_l[e.toLowerCase()];return n!==void 0?this.setHex(n,t):console.warn("THREE.Color: Unknown color "+e),this}clone(){return new this.constructor(this.r,this.g,this.b)}copy(e){return this.r=e.r,this.g=e.g,this.b=e.b,this}copySRGBToLinear(e){return this.r=Si(e.r),this.g=Si(e.g),this.b=Si(e.b),this}copyLinearToSRGB(e){return this.r=os(e.r),this.g=os(e.g),this.b=os(e.b),this}convertSRGBToLinear(){return this.copySRGBToLinear(this),this}convertLinearToSRGB(){return this.copyLinearToSRGB(this),this}getHex(e=Xt){return Fe.fromWorkingColorSpace(ct.copy(this),e),65536*Math.round(ot(255*ct.r,0,255))+256*Math.round(ot(255*ct.g,0,255))+Math.round(ot(255*ct.b,0,255))}getHexString(e=Xt){return("000000"+this.getHex(e).toString(16)).slice(-6)}getHSL(e,t=Fe.workingColorSpace){Fe.fromWorkingColorSpace(ct.copy(this),t);let n=ct.r,i=ct.g,s=ct.b,a=Math.max(n,i,s),o=Math.min(n,i,s),l,c,h=(o+a)/2;if(o===a)l=0,c=0;else{let d=a-o;switch(c=h<=.5?d/(a+o):d/(2-a-o),a){case n:l=(i-s)/d+(i<s?6:0);break;case i:l=(s-n)/d+2;break;case s:l=(n-i)/d+4}l/=6}return e.h=l,e.s=c,e.l=h,e}getRGB(e,t=Fe.workingColorSpace){return Fe.fromWorkingColorSpace(ct.copy(this),t),e.r=ct.r,e.g=ct.g,e.b=ct.b,e}getStyle(e=Xt){Fe.fromWorkingColorSpace(ct.copy(this),e);let t=ct.r,n=ct.g,i=ct.b;return e!==Xt?`color(${e} ${t.toFixed(3)} ${n.toFixed(3)} ${i.toFixed(3)})`:`rgb(${Math.round(255*t)},${Math.round(255*n)},${Math.round(255*i)})`}offsetHSL(e,t,n){return this.getHSL(yn),this.setHSL(yn.h+e,yn.s+t,yn.l+n)}add(e){return this.r+=e.r,this.g+=e.g,this.b+=e.b,this}addColors(e,t){return this.r=e.r+t.r,this.g=e.g+t.g,this.b=e.b+t.b,this}addScalar(e){return this.r+=e,this.g+=e,this.b+=e,this}sub(e){return this.r=Math.max(0,this.r-e.r),this.g=Math.max(0,this.g-e.g),this.b=Math.max(0,this.b-e.b),this}multiply(e){return this.r*=e.r,this.g*=e.g,this.b*=e.b,this}multiplyScalar(e){return this.r*=e,this.g*=e,this.b*=e,this}lerp(e,t){return this.r+=(e.r-this.r)*t,this.g+=(e.g-this.g)*t,this.b+=(e.b-this.b)*t,this}lerpColors(e,t,n){return this.r=e.r+(t.r-e.r)*n,this.g=e.g+(t.g-e.g)*n,this.b=e.b+(t.b-e.b)*n,this}lerpHSL(e,t){this.getHSL(yn),e.getHSL(Nr);let n=ss(yn.h,Nr.h,t),i=ss(yn.s,Nr.s,t),s=ss(yn.l,Nr.l,t);return this.setHSL(n,i,s),this}setFromVector3(e){return this.r=e.x,this.g=e.y,this.b=e.z,this}applyMatrix3(e){let t=this.r,n=this.g,i=this.b,s=e.elements;return this.r=s[0]*t+s[3]*n+s[6]*i,this.g=s[1]*t+s[4]*n+s[7]*i,this.b=s[2]*t+s[5]*n+s[8]*i,this}equals(e){return e.r===this.r&&e.g===this.g&&e.b===this.b}fromArray(e,t=0){return this.r=e[t],this.g=e[t+1],this.b=e[t+2],this}toArray(e=[],t=0){return e[t]=this.r,e[t+1]=this.g,e[t+2]=this.b,e}fromBufferAttribute(e,t){return this.r=e.getX(t),this.g=e.getY(t),this.b=e.getZ(t),this}toJSON(){return this.getHex()}*[Symbol.iterator](){yield this.r,yield this.g,yield this.b}},ct=new Ee;Ee.NAMES=_l;var wc=0,Yn=class extends En{constructor(){super(),this.isMaterial=!0,Object.defineProperty(this,"id",{value:wc++}),this.uuid=Di(),this.name="",this.type="Material",this.blending=1,this.side=Tn,this.vertexColors=!1,this.opacity=1,this.transparent=!1,this.alphaHash=!1,this.blendSrc=ks,this.blendDst=Hs,this.blendEquation=Wn,this.blendSrcAlpha=null,this.blendDstAlpha=null,this.blendEquationAlpha=null,this.blendColor=new Ee(0,0,0),this.blendAlpha=0,this.depthFunc=3,this.depthTest=!0,this.depthWrite=!0,this.stencilWriteMask=255,this.stencilFunc=519,this.stencilRef=0,this.stencilFuncMask=255,this.stencilFail=ai,this.stencilZFail=ai,this.stencilZPass=ai,this.stencilWrite=!1,this.clippingPlanes=null,this.clipIntersection=!1,this.clipShadows=!1,this.shadowSide=null,this.colorWrite=!0,this.precision=null,this.polygonOffset=!1,this.polygonOffsetFactor=0,this.polygonOffsetUnits=0,this.dithering=!1,this.alphaToCoverage=!1,this.premultipliedAlpha=!1,this.forceSinglePass=!1,this.visible=!0,this.toneMapped=!0,this.userData={},this.version=0,this._alphaTest=0}get alphaTest(){return this._alphaTest}set alphaTest(e){this._alphaTest>0!=e>0&&this.version++,this._alphaTest=e}onBeforeRender(){}onBeforeCompile(){}customProgramCacheKey(){return this.onBeforeCompile.toString()}setValues(e){if(e!==void 0)for(let t in e){let n=e[t];if(n===void 0){console.warn(`THREE.Material: parameter '${t}' has value of undefined.`);continue}let i=this[t];i!==void 0?i&&i.isColor?i.set(n):i&&i.isVector3&&n&&n.isVector3?i.copy(n):this[t]=n:console.warn(`THREE.Material: '${t}' is not a property of THREE.${this.type}.`)}}toJSON(e){let t=e===void 0||typeof e=="string";t&&(e={textures:{},images:{}});let n={metadata:{version:4.6,type:"Material",generator:"Material.toJSON"}};function i(s){let a=[];for(let o in s){let l=s[o];delete l.metadata,a.push(l)}return a}if(n.uuid=this.uuid,n.type=this.type,this.name!==""&&(n.name=this.name),this.color&&this.color.isColor&&(n.color=this.color.getHex()),this.roughness!==void 0&&(n.roughness=this.roughness),this.metalness!==void 0&&(n.metalness=this.metalness),this.sheen!==void 0&&(n.sheen=this.sheen),this.sheenColor&&this.sheenColor.isColor&&(n.sheenColor=this.sheenColor.getHex()),this.sheenRoughness!==void 0&&(n.sheenRoughness=this.sheenRoughness),this.emissive&&this.emissive.isColor&&(n.emissive=this.emissive.getHex()),this.emissiveIntensity!==void 0&&this.emissiveIntensity!==1&&(n.emissiveIntensity=this.emissiveIntensity),this.specular&&this.specular.isColor&&(n.specular=this.specular.getHex()),this.specularIntensity!==void 0&&(n.specularIntensity=this.specularIntensity),this.specularColor&&this.specularColor.isColor&&(n.specularColor=this.specularColor.getHex()),this.shininess!==void 0&&(n.shininess=this.shininess),this.clearcoat!==void 0&&(n.clearcoat=this.clearcoat),this.clearcoatRoughness!==void 0&&(n.clearcoatRoughness=this.clearcoatRoughness),this.clearcoatMap&&this.clearcoatMap.isTexture&&(n.clearcoatMap=this.clearcoatMap.toJSON(e).uuid),this.clearcoatRoughnessMap&&this.clearcoatRoughnessMap.isTexture&&(n.clearcoatRoughnessMap=this.clearcoatRoughnessMap.toJSON(e).uuid),this.clearcoatNormalMap&&this.clearcoatNormalMap.isTexture&&(n.clearcoatNormalMap=this.clearcoatNormalMap.toJSON(e).uuid,n.clearcoatNormalScale=this.clearcoatNormalScale.toArray()),this.dispersion!==void 0&&(n.dispersion=this.dispersion),this.iridescence!==void 0&&(n.iridescence=this.iridescence),this.iridescenceIOR!==void 0&&(n.iridescenceIOR=this.iridescenceIOR),this.iridescenceThicknessRange!==void 0&&(n.iridescenceThicknessRange=this.iridescenceThicknessRange),this.iridescenceMap&&this.iridescenceMap.isTexture&&(n.iridescenceMap=this.iridescenceMap.toJSON(e).uuid),this.iridescenceThicknessMap&&this.iridescenceThicknessMap.isTexture&&(n.iridescenceThicknessMap=this.iridescenceThicknessMap.toJSON(e).uuid),this.anisotropy!==void 0&&(n.anisotropy=this.anisotropy),this.anisotropyRotation!==void 0&&(n.anisotropyRotation=this.anisotropyRotation),this.anisotropyMap&&this.anisotropyMap.isTexture&&(n.anisotropyMap=this.anisotropyMap.toJSON(e).uuid),this.map&&this.map.isTexture&&(n.map=this.map.toJSON(e).uuid),this.matcap&&this.matcap.isTexture&&(n.matcap=this.matcap.toJSON(e).uuid),this.alphaMap&&this.alphaMap.isTexture&&(n.alphaMap=this.alphaMap.toJSON(e).uuid),this.lightMap&&this.lightMap.isTexture&&(n.lightMap=this.lightMap.toJSON(e).uuid,n.lightMapIntensity=this.lightMapIntensity),this.aoMap&&this.aoMap.isTexture&&(n.aoMap=this.aoMap.toJSON(e).uuid,n.aoMapIntensity=this.aoMapIntensity),this.bumpMap&&this.bumpMap.isTexture&&(n.bumpMap=this.bumpMap.toJSON(e).uuid,n.bumpScale=this.bumpScale),this.normalMap&&this.normalMap.isTexture&&(n.normalMap=this.normalMap.toJSON(e).uuid,n.normalMapType=this.normalMapType,n.normalScale=this.normalScale.toArray()),this.displacementMap&&this.displacementMap.isTexture&&(n.displacementMap=this.displacementMap.toJSON(e).uuid,n.displacementScale=this.displacementScale,n.displacementBias=this.displacementBias),this.roughnessMap&&this.roughnessMap.isTexture&&(n.roughnessMap=this.roughnessMap.toJSON(e).uuid),this.metalnessMap&&this.metalnessMap.isTexture&&(n.metalnessMap=this.metalnessMap.toJSON(e).uuid),this.emissiveMap&&this.emissiveMap.isTexture&&(n.emissiveMap=this.emissiveMap.toJSON(e).uuid),this.specularMap&&this.specularMap.isTexture&&(n.specularMap=this.specularMap.toJSON(e).uuid),this.specularIntensityMap&&this.specularIntensityMap.isTexture&&(n.specularIntensityMap=this.specularIntensityMap.toJSON(e).uuid),this.specularColorMap&&this.specularColorMap.isTexture&&(n.specularColorMap=this.specularColorMap.toJSON(e).uuid),this.envMap&&this.envMap.isTexture&&(n.envMap=this.envMap.toJSON(e).uuid,this.combine!==void 0&&(n.combine=this.combine)),this.envMapRotation!==void 0&&(n.envMapRotation=this.envMapRotation.toArray()),this.envMapIntensity!==void 0&&(n.envMapIntensity=this.envMapIntensity),this.reflectivity!==void 0&&(n.reflectivity=this.reflectivity),this.refractionRatio!==void 0&&(n.refractionRatio=this.refractionRatio),this.gradientMap&&this.gradientMap.isTexture&&(n.gradientMap=this.gradientMap.toJSON(e).uuid),this.transmission!==void 0&&(n.transmission=this.transmission),this.transmissionMap&&this.transmissionMap.isTexture&&(n.transmissionMap=this.transmissionMap.toJSON(e).uuid),this.thickness!==void 0&&(n.thickness=this.thickness),this.thicknessMap&&this.thicknessMap.isTexture&&(n.thicknessMap=this.thicknessMap.toJSON(e).uuid),this.attenuationDistance!==void 0&&this.attenuationDistance!==1/0&&(n.attenuationDistance=this.attenuationDistance),this.attenuationColor!==void 0&&(n.attenuationColor=this.attenuationColor.getHex()),this.size!==void 0&&(n.size=this.size),this.shadowSide!==null&&(n.shadowSide=this.shadowSide),this.sizeAttenuation!==void 0&&(n.sizeAttenuation=this.sizeAttenuation),this.blending!==1&&(n.blending=this.blending),this.side!==Tn&&(n.side=this.side),this.vertexColors===!0&&(n.vertexColors=!0),this.opacity<1&&(n.opacity=this.opacity),this.transparent===!0&&(n.transparent=!0),this.blendSrc!==ks&&(n.blendSrc=this.blendSrc),this.blendDst!==Hs&&(n.blendDst=this.blendDst),this.blendEquation!==Wn&&(n.blendEquation=this.blendEquation),this.blendSrcAlpha!==null&&(n.blendSrcAlpha=this.blendSrcAlpha),this.blendDstAlpha!==null&&(n.blendDstAlpha=this.blendDstAlpha),this.blendEquationAlpha!==null&&(n.blendEquationAlpha=this.blendEquationAlpha),this.blendColor&&this.blendColor.isColor&&(n.blendColor=this.blendColor.getHex()),this.blendAlpha!==0&&(n.blendAlpha=this.blendAlpha),this.depthFunc!==3&&(n.depthFunc=this.depthFunc),this.depthTest===!1&&(n.depthTest=this.depthTest),this.depthWrite===!1&&(n.depthWrite=this.depthWrite),this.colorWrite===!1&&(n.colorWrite=this.colorWrite),this.stencilWriteMask!==255&&(n.stencilWriteMask=this.stencilWriteMask),this.stencilFunc!==519&&(n.stencilFunc=this.stencilFunc),this.stencilRef!==0&&(n.stencilRef=this.stencilRef),this.stencilFuncMask!==255&&(n.stencilFuncMask=this.stencilFuncMask),this.stencilFail!==ai&&(n.stencilFail=this.stencilFail),this.stencilZFail!==ai&&(n.stencilZFail=this.stencilZFail),this.stencilZPass!==ai&&(n.stencilZPass=this.stencilZPass),this.stencilWrite===!0&&(n.stencilWrite=this.stencilWrite),this.rotation!==void 0&&this.rotation!==0&&(n.rotation=this.rotation),this.polygonOffset===!0&&(n.polygonOffset=!0),this.polygonOffsetFactor!==0&&(n.polygonOffsetFactor=this.polygonOffsetFactor),this.polygonOffsetUnits!==0&&(n.polygonOffsetUnits=this.polygonOffsetUnits),this.linewidth!==void 0&&this.linewidth!==1&&(n.linewidth=this.linewidth),this.dashSize!==void 0&&(n.dashSize=this.dashSize),this.gapSize!==void 0&&(n.gapSize=this.gapSize),this.scale!==void 0&&(n.scale=this.scale),this.dithering===!0&&(n.dithering=!0),this.alphaTest>0&&(n.alphaTest=this.alphaTest),this.alphaHash===!0&&(n.alphaHash=!0),this.alphaToCoverage===!0&&(n.alphaToCoverage=!0),this.premultipliedAlpha===!0&&(n.premultipliedAlpha=!0),this.forceSinglePass===!0&&(n.forceSinglePass=!0),this.wireframe===!0&&(n.wireframe=!0),this.wireframeLinewidth>1&&(n.wireframeLinewidth=this.wireframeLinewidth),this.wireframeLinecap!=="round"&&(n.wireframeLinecap=this.wireframeLinecap),this.wireframeLinejoin!=="round"&&(n.wireframeLinejoin=this.wireframeLinejoin),this.flatShading===!0&&(n.flatShading=!0),this.visible===!1&&(n.visible=!1),this.toneMapped===!1&&(n.toneMapped=!1),this.fog===!1&&(n.fog=!1),Object.keys(this.userData).length>0&&(n.userData=this.userData),t){let s=i(e.textures),a=i(e.images);s.length>0&&(n.textures=s),a.length>0&&(n.images=a)}return n}clone(){return new this.constructor().copy(this)}copy(e){this.name=e.name,this.blending=e.blending,this.side=e.side,this.vertexColors=e.vertexColors,this.opacity=e.opacity,this.transparent=e.transparent,this.blendSrc=e.blendSrc,this.blendDst=e.blendDst,this.blendEquation=e.blendEquation,this.blendSrcAlpha=e.blendSrcAlpha,this.blendDstAlpha=e.blendDstAlpha,this.blendEquationAlpha=e.blendEquationAlpha,this.blendColor.copy(e.blendColor),this.blendAlpha=e.blendAlpha,this.depthFunc=e.depthFunc,this.depthTest=e.depthTest,this.depthWrite=e.depthWrite,this.stencilWriteMask=e.stencilWriteMask,this.stencilFunc=e.stencilFunc,this.stencilRef=e.stencilRef,this.stencilFuncMask=e.stencilFuncMask,this.stencilFail=e.stencilFail,this.stencilZFail=e.stencilZFail,this.stencilZPass=e.stencilZPass,this.stencilWrite=e.stencilWrite;let t=e.clippingPlanes,n=null;if(t!==null){let i=t.length;n=new Array(i);for(let s=0;s!==i;++s)n[s]=t[s].clone()}return this.clippingPlanes=n,this.clipIntersection=e.clipIntersection,this.clipShadows=e.clipShadows,this.shadowSide=e.shadowSide,this.colorWrite=e.colorWrite,this.precision=e.precision,this.polygonOffset=e.polygonOffset,this.polygonOffsetFactor=e.polygonOffsetFactor,this.polygonOffsetUnits=e.polygonOffsetUnits,this.dithering=e.dithering,this.alphaTest=e.alphaTest,this.alphaHash=e.alphaHash,this.alphaToCoverage=e.alphaToCoverage,this.premultipliedAlpha=e.premultipliedAlpha,this.forceSinglePass=e.forceSinglePass,this.visible=e.visible,this.toneMapped=e.toneMapped,this.userData=JSON.parse(JSON.stringify(e.userData)),this}dispose(){this.dispatchEvent({type:"dispose"})}set needsUpdate(e){e===!0&&this.version++}onBuild(){console.warn("Material: onBuild() has been removed.")}},Zn=class extends Yn{constructor(e){super(),this.isMeshBasicMaterial=!0,this.type="MeshBasicMaterial",this.color=new Ee(16777215),this.map=null,this.lightMap=null,this.lightMapIntensity=1,this.aoMap=null,this.aoMapIntensity=1,this.specularMap=null,this.alphaMap=null,this.envMap=null,this.envMapRotation=new bt,this.combine=xo,this.reflectivity=1,this.refractionRatio=.98,this.wireframe=!1,this.wireframeLinewidth=1,this.wireframeLinecap="round",this.wireframeLinejoin="round",this.fog=!0,this.setValues(e)}copy(e){return super.copy(e),this.color.copy(e.color),this.map=e.map,this.lightMap=e.lightMap,this.lightMapIntensity=e.lightMapIntensity,this.aoMap=e.aoMap,this.aoMapIntensity=e.aoMapIntensity,this.specularMap=e.specularMap,this.alphaMap=e.alphaMap,this.envMap=e.envMap,this.envMapRotation.copy(e.envMapRotation),this.combine=e.combine,this.reflectivity=e.reflectivity,this.refractionRatio=e.refractionRatio,this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this.wireframeLinecap=e.wireframeLinecap,this.wireframeLinejoin=e.wireframeLinejoin,this.fog=e.fog,this}},Bu=Tc();function Tc(){let r=new ArrayBuffer(4),e=new Float32Array(r),t=new Uint32Array(r),n=new Uint32Array(512),i=new Uint32Array(512);for(let l=0;l<256;++l){let c=l-127;c<-27?(n[l]=0,n[256|l]=32768,i[l]=24,i[256|l]=24):c<-14?(n[l]=1024>>-c-14,n[256|l]=1024>>-c-14|32768,i[l]=-c-1,i[256|l]=-c-1):c<=15?(n[l]=c+15<<10,n[256|l]=c+15<<10|32768,i[l]=13,i[256|l]=13):c<128?(n[l]=31744,n[256|l]=64512,i[l]=24,i[256|l]=24):(n[l]=31744,n[256|l]=64512,i[l]=13,i[256|l]=13)}let s=new Uint32Array(2048),a=new Uint32Array(64),o=new Uint32Array(64);for(let l=1;l<1024;++l){let c=l<<13,h=0;for(;!(8388608&c);)c<<=1,h-=8388608;c&=-8388609,h+=947912704,s[l]=c|h}for(let l=1024;l<2048;++l)s[l]=939524096+(l-1024<<13);for(let l=1;l<31;++l)a[l]=l<<23;a[31]=1199570944,a[32]=2147483648;for(let l=33;l<63;++l)a[l]=2147483648+(l-32<<23);a[63]=3347054592;for(let l=1;l<64;++l)l!==32&&(o[l]=1024);return{floatView:e,uint32View:t,baseTable:n,shiftTable:i,mantissaTable:s,exponentTable:a,offsetTable:o}}var Qe=new w,Or=new ne,yt=class{constructor(e,t,n=!1){if(Array.isArray(e))throw new TypeError("THREE.BufferAttribute: array should be a Typed Array.");this.isBufferAttribute=!0,this.name="",this.array=e,this.itemSize=t,this.count=e!==void 0?e.length/t:0,this.normalized=n,this.usage=o1,this.updateRanges=[],this.gpuType=Yt,this.version=0}onUploadCallback(){}set needsUpdate(e){e===!0&&this.version++}setUsage(e){return this.usage=e,this}addUpdateRange(e,t){this.updateRanges.push({start:e,count:t})}clearUpdateRanges(){this.updateRanges.length=0}copy(e){return this.name=e.name,this.array=new e.array.constructor(e.array),this.itemSize=e.itemSize,this.count=e.count,this.normalized=e.normalized,this.usage=e.usage,this.gpuType=e.gpuType,this}copyAt(e,t,n){e*=this.itemSize,n*=t.itemSize;for(let i=0,s=this.itemSize;i<s;i++)this.array[e+i]=t.array[n+i];return this}copyArray(e){return this.array.set(e),this}applyMatrix3(e){if(this.itemSize===2)for(let t=0,n=this.count;t<n;t++)Or.fromBufferAttribute(this,t),Or.applyMatrix3(e),this.setXY(t,Or.x,Or.y);else if(this.itemSize===3)for(let t=0,n=this.count;t<n;t++)Qe.fromBufferAttribute(this,t),Qe.applyMatrix3(e),this.setXYZ(t,Qe.x,Qe.y,Qe.z);return this}applyMatrix4(e){for(let t=0,n=this.count;t<n;t++)Qe.fromBufferAttribute(this,t),Qe.applyMatrix4(e),this.setXYZ(t,Qe.x,Qe.y,Qe.z);return this}applyNormalMatrix(e){for(let t=0,n=this.count;t<n;t++)Qe.fromBufferAttribute(this,t),Qe.applyNormalMatrix(e),this.setXYZ(t,Qe.x,Qe.y,Qe.z);return this}transformDirection(e){for(let t=0,n=this.count;t<n;t++)Qe.fromBufferAttribute(this,t),Qe.transformDirection(e),this.setXYZ(t,Qe.x,Qe.y,Qe.z);return this}set(e,t=0){return this.array.set(e,t),this}getComponent(e,t){let n=this.array[e*this.itemSize+t];return this.normalized&&(n=Gi(n,this.array)),n}setComponent(e,t,n){return this.normalized&&(n=pt(n,this.array)),this.array[e*this.itemSize+t]=n,this}getX(e){let t=this.array[e*this.itemSize];return this.normalized&&(t=Gi(t,this.array)),t}setX(e,t){return this.normalized&&(t=pt(t,this.array)),this.array[e*this.itemSize]=t,this}getY(e){let t=this.array[e*this.itemSize+1];return this.normalized&&(t=Gi(t,this.array)),t}setY(e,t){return this.normalized&&(t=pt(t,this.array)),this.array[e*this.itemSize+1]=t,this}getZ(e){let t=this.array[e*this.itemSize+2];return this.normalized&&(t=Gi(t,this.array)),t}setZ(e,t){return this.normalized&&(t=pt(t,this.array)),this.array[e*this.itemSize+2]=t,this}getW(e){let t=this.array[e*this.itemSize+3];return this.normalized&&(t=Gi(t,this.array)),t}setW(e,t){return this.normalized&&(t=pt(t,this.array)),this.array[e*this.itemSize+3]=t,this}setXY(e,t,n){return e*=this.itemSize,this.normalized&&(t=pt(t,this.array),n=pt(n,this.array)),this.array[e+0]=t,this.array[e+1]=n,this}setXYZ(e,t,n,i){return e*=this.itemSize,this.normalized&&(t=pt(t,this.array),n=pt(n,this.array),i=pt(i,this.array)),this.array[e+0]=t,this.array[e+1]=n,this.array[e+2]=i,this}setXYZW(e,t,n,i,s){return e*=this.itemSize,this.normalized&&(t=pt(t,this.array),n=pt(n,this.array),i=pt(i,this.array),s=pt(s,this.array)),this.array[e+0]=t,this.array[e+1]=n,this.array[e+2]=i,this.array[e+3]=s,this}onUpload(e){return this.onUploadCallback=e,this}clone(){return new this.constructor(this.array,this.itemSize).copy(this)}toJSON(){let e={itemSize:this.itemSize,type:this.array.constructor.name,array:Array.from(this.array),normalized:this.normalized};return this.name!==""&&(e.name=this.name),this.usage!==o1&&(e.usage=this.usage),e}};var _0=class extends yt{constructor(e,t,n){super(new Uint16Array(e),t,n)}};var x0=class extends yt{constructor(e,t,n){super(new Uint32Array(e),t,n)}};var ye=class extends yt{constructor(e,t,n){super(new Float32Array(e),t,n)}},Ec=0,Tt=new xe,ws=new dt,gi=new w,_t=new zt,Yi=new zt,rt=new w,Ze=class r extends En{constructor(){super(),this.isBufferGeometry=!0,Object.defineProperty(this,"id",{value:Ec++}),this.uuid=Di(),this.name="",this.type="BufferGeometry",this.index=null,this.attributes={},this.morphAttributes={},this.morphTargetsRelative=!1,this.groups=[],this.boundingBox=null,this.boundingSphere=null,this.drawRange={start:0,count:1/0},this.userData={}}getIndex(){return this.index}setIndex(e){return Array.isArray(e)?this.index=new(vl(e)?x0:_0)(e,1):this.index=e,this}getAttribute(e){return this.attributes[e]}setAttribute(e,t){return this.attributes[e]=t,this}deleteAttribute(e){return delete this.attributes[e],this}hasAttribute(e){return this.attributes[e]!==void 0}addGroup(e,t,n=0){this.groups.push({start:e,count:t,materialIndex:n})}clearGroups(){this.groups=[]}setDrawRange(e,t){this.drawRange.start=e,this.drawRange.count=t}applyMatrix4(e){let t=this.attributes.position;t!==void 0&&(t.applyMatrix4(e),t.needsUpdate=!0);let n=this.attributes.normal;if(n!==void 0){let s=new Re().getNormalMatrix(e);n.applyNormalMatrix(s),n.needsUpdate=!0}let i=this.attributes.tangent;return i!==void 0&&(i.transformDirection(e),i.needsUpdate=!0),this.boundingBox!==null&&this.computeBoundingBox(),this.boundingSphere!==null&&this.computeBoundingSphere(),this}applyQuaternion(e){return Tt.makeRotationFromQuaternion(e),this.applyMatrix4(Tt),this}rotateX(e){return Tt.makeRotationX(e),this.applyMatrix4(Tt),this}rotateY(e){return Tt.makeRotationY(e),this.applyMatrix4(Tt),this}rotateZ(e){return Tt.makeRotationZ(e),this.applyMatrix4(Tt),this}translate(e,t,n){return Tt.makeTranslation(e,t,n),this.applyMatrix4(Tt),this}scale(e,t,n){return Tt.makeScale(e,t,n),this.applyMatrix4(Tt),this}lookAt(e){return ws.lookAt(e),ws.updateMatrix(),this.applyMatrix4(ws.matrix),this}center(){return this.computeBoundingBox(),this.boundingBox.getCenter(gi).negate(),this.translate(gi.x,gi.y,gi.z),this}setFromPoints(e){let t=[];for(let n=0,i=e.length;n<i;n++){let s=e[n];t.push(s.x,s.y,s.z||0)}return this.setAttribute("position",new ye(t,3)),this}computeBoundingBox(){this.boundingBox===null&&(this.boundingBox=new zt);let e=this.attributes.position,t=this.morphAttributes.position;if(e&&e.isGLBufferAttribute)return console.error("THREE.BufferGeometry.computeBoundingBox(): GLBufferAttribute requires a manual bounding box.",this),void this.boundingBox.set(new w(-1/0,-1/0,-1/0),new w(1/0,1/0,1/0));if(e!==void 0){if(this.boundingBox.setFromBufferAttribute(e),t)for(let n=0,i=t.length;n<i;n++){let s=t[n];_t.setFromBufferAttribute(s),this.morphTargetsRelative?(rt.addVectors(this.boundingBox.min,_t.min),this.boundingBox.expandByPoint(rt),rt.addVectors(this.boundingBox.max,_t.max),this.boundingBox.expandByPoint(rt)):(this.boundingBox.expandByPoint(_t.min),this.boundingBox.expandByPoint(_t.max))}}else this.boundingBox.makeEmpty();(isNaN(this.boundingBox.min.x)||isNaN(this.boundingBox.min.y)||isNaN(this.boundingBox.min.z))&&console.error('THREE.BufferGeometry.computeBoundingBox(): Computed min/max have NaN values. The "position" attribute is likely to have NaN values.',this)}computeBoundingSphere(){this.boundingSphere===null&&(this.boundingSphere=new kt);let e=this.attributes.position,t=this.morphAttributes.position;if(e&&e.isGLBufferAttribute)return console.error("THREE.BufferGeometry.computeBoundingSphere(): GLBufferAttribute requires a manual bounding sphere.",this),void this.boundingSphere.set(new w,1/0);if(e){let n=this.boundingSphere.center;if(_t.setFromBufferAttribute(e),t)for(let s=0,a=t.length;s<a;s++){let o=t[s];Yi.setFromBufferAttribute(o),this.morphTargetsRelative?(rt.addVectors(_t.min,Yi.min),_t.expandByPoint(rt),rt.addVectors(_t.max,Yi.max),_t.expandByPoint(rt)):(_t.expandByPoint(Yi.min),_t.expandByPoint(Yi.max))}_t.getCenter(n);let i=0;for(let s=0,a=e.count;s<a;s++)rt.fromBufferAttribute(e,s),i=Math.max(i,n.distanceToSquared(rt));if(t)for(let s=0,a=t.length;s<a;s++){let o=t[s],l=this.morphTargetsRelative;for(let c=0,h=o.count;c<h;c++)rt.fromBufferAttribute(o,c),l&&(gi.fromBufferAttribute(e,c),rt.add(gi)),i=Math.max(i,n.distanceToSquared(rt))}this.boundingSphere.radius=Math.sqrt(i),isNaN(this.boundingSphere.radius)&&console.error('THREE.BufferGeometry.computeBoundingSphere(): Computed radius is NaN. The "position" attribute is likely to have NaN values.',this)}}computeTangents(){let e=this.index,t=this.attributes;if(e===null||t.position===void 0||t.normal===void 0||t.uv===void 0)return void console.error("THREE.BufferGeometry: .computeTangents() failed. Missing required attributes (index, position, normal or uv)");let n=t.position,i=t.normal,s=t.uv;this.hasAttribute("tangent")===!1&&this.setAttribute("tangent",new yt(new Float32Array(4*n.count),4));let a=this.getAttribute("tangent"),o=[],l=[];for(let F=0;F<n.count;F++)o[F]=new w,l[F]=new w;let c=new w,h=new w,d=new w,u=new ne,p=new ne,f=new ne,y=new w,_=new w;function m(F,N,k){c.fromBufferAttribute(n,F),h.fromBufferAttribute(n,N),d.fromBufferAttribute(n,k),u.fromBufferAttribute(s,F),p.fromBufferAttribute(s,N),f.fromBufferAttribute(s,k),h.sub(c),d.sub(c),p.sub(u),f.sub(u);let W=1/(p.x*f.y-f.x*p.y);isFinite(W)&&(y.copy(h).multiplyScalar(f.y).addScaledVector(d,-p.y).multiplyScalar(W),_.copy(d).multiplyScalar(p.x).addScaledVector(h,-f.x).multiplyScalar(W),o[F].add(y),o[N].add(y),o[k].add(y),l[F].add(_),l[N].add(_),l[k].add(_))}let g=this.groups;g.length===0&&(g=[{start:0,count:e.count}]);for(let F=0,N=g.length;F<N;++F){let k=g[F],W=k.start;for(let z=W,j=W+k.count;z<j;z+=3)m(e.getX(z+0),e.getX(z+1),e.getX(z+2))}let v=new w,x=new w,T=new w,E=new w;function C(F){T.fromBufferAttribute(i,F),E.copy(T);let N=o[F];v.copy(N),v.sub(T.multiplyScalar(T.dot(N))).normalize(),x.crossVectors(E,N);let k=x.dot(l[F])<0?-1:1;a.setXYZW(F,v.x,v.y,v.z,k)}for(let F=0,N=g.length;F<N;++F){let k=g[F],W=k.start;for(let z=W,j=W+k.count;z<j;z+=3)C(e.getX(z+0)),C(e.getX(z+1)),C(e.getX(z+2))}}computeVertexNormals(){let e=this.index,t=this.getAttribute("position");if(t!==void 0){let n=this.getAttribute("normal");if(n===void 0)n=new yt(new Float32Array(3*t.count),3),this.setAttribute("normal",n);else for(let u=0,p=n.count;u<p;u++)n.setXYZ(u,0,0,0);let i=new w,s=new w,a=new w,o=new w,l=new w,c=new w,h=new w,d=new w;if(e)for(let u=0,p=e.count;u<p;u+=3){let f=e.getX(u+0),y=e.getX(u+1),_=e.getX(u+2);i.fromBufferAttribute(t,f),s.fromBufferAttribute(t,y),a.fromBufferAttribute(t,_),h.subVectors(a,s),d.subVectors(i,s),h.cross(d),o.fromBufferAttribute(n,f),l.fromBufferAttribute(n,y),c.fromBufferAttribute(n,_),o.add(h),l.add(h),c.add(h),n.setXYZ(f,o.x,o.y,o.z),n.setXYZ(y,l.x,l.y,l.z),n.setXYZ(_,c.x,c.y,c.z)}else for(let u=0,p=t.count;u<p;u+=3)i.fromBufferAttribute(t,u+0),s.fromBufferAttribute(t,u+1),a.fromBufferAttribute(t,u+2),h.subVectors(a,s),d.subVectors(i,s),h.cross(d),n.setXYZ(u+0,h.x,h.y,h.z),n.setXYZ(u+1,h.x,h.y,h.z),n.setXYZ(u+2,h.x,h.y,h.z);this.normalizeNormals(),n.needsUpdate=!0}}normalizeNormals(){let e=this.attributes.normal;for(let t=0,n=e.count;t<n;t++)rt.fromBufferAttribute(e,t),rt.normalize(),e.setXYZ(t,rt.x,rt.y,rt.z)}toNonIndexed(){function e(o,l){let c=o.array,h=o.itemSize,d=o.normalized,u=new c.constructor(l.length*h),p=0,f=0;for(let y=0,_=l.length;y<_;y++){p=o.isInterleavedBufferAttribute?l[y]*o.data.stride+o.offset:l[y]*h;for(let m=0;m<h;m++)u[f++]=c[p++]}return new yt(u,h,d)}if(this.index===null)return console.warn("THREE.BufferGeometry.toNonIndexed(): BufferGeometry is already non-indexed."),this;let t=new r,n=this.index.array,i=this.attributes;for(let o in i){let l=e(i[o],n);t.setAttribute(o,l)}let s=this.morphAttributes;for(let o in s){let l=[],c=s[o];for(let h=0,d=c.length;h<d;h++){let u=e(c[h],n);l.push(u)}t.morphAttributes[o]=l}t.morphTargetsRelative=this.morphTargetsRelative;let a=this.groups;for(let o=0,l=a.length;o<l;o++){let c=a[o];t.addGroup(c.start,c.count,c.materialIndex)}return t}toJSON(){let e={metadata:{version:4.6,type:"BufferGeometry",generator:"BufferGeometry.toJSON"}};if(e.uuid=this.uuid,e.type=this.type,this.name!==""&&(e.name=this.name),Object.keys(this.userData).length>0&&(e.userData=this.userData),this.parameters!==void 0){let l=this.parameters;for(let c in l)l[c]!==void 0&&(e[c]=l[c]);return e}e.data={attributes:{}};let t=this.index;t!==null&&(e.data.index={type:t.array.constructor.name,array:Array.prototype.slice.call(t.array)});let n=this.attributes;for(let l in n){let c=n[l];e.data.attributes[l]=c.toJSON(e.data)}let i={},s=!1;for(let l in this.morphAttributes){let c=this.morphAttributes[l],h=[];for(let d=0,u=c.length;d<u;d++){let p=c[d];h.push(p.toJSON(e.data))}h.length>0&&(i[l]=h,s=!0)}s&&(e.data.morphAttributes=i,e.data.morphTargetsRelative=this.morphTargetsRelative);let a=this.groups;a.length>0&&(e.data.groups=JSON.parse(JSON.stringify(a)));let o=this.boundingSphere;return o!==null&&(e.data.boundingSphere={center:o.center.toArray(),radius:o.radius}),e}clone(){return new this.constructor().copy(this)}copy(e){this.index=null,this.attributes={},this.morphAttributes={},this.groups=[],this.boundingBox=null,this.boundingSphere=null;let t={};this.name=e.name;let n=e.index;n!==null&&this.setIndex(n.clone(t));let i=e.attributes;for(let c in i){let h=i[c];this.setAttribute(c,h.clone(t))}let s=e.morphAttributes;for(let c in s){let h=[],d=s[c];for(let u=0,p=d.length;u<p;u++)h.push(d[u].clone(t));this.morphAttributes[c]=h}this.morphTargetsRelative=e.morphTargetsRelative;let a=e.groups;for(let c=0,h=a.length;c<h;c++){let d=a[c];this.addGroup(d.start,d.count,d.materialIndex)}let o=e.boundingBox;o!==null&&(this.boundingBox=o.clone());let l=e.boundingSphere;return l!==null&&(this.boundingSphere=l.clone()),this.drawRange.start=e.drawRange.start,this.drawRange.count=e.drawRange.count,this.userData=e.userData,this}dispose(){this.dispatchEvent({type:"dispose"})}},b1=new xe,zn=new Pi,Fr=new kt,M1=new w,Br=new w,zr=new w,kr=new w,Ts=new w,Hr=new w,S1=new w,Vr=new w,st=class extends dt{constructor(e=new Ze,t=new Zn){super(),this.isMesh=!0,this.type="Mesh",this.geometry=e,this.material=t,this.updateMorphTargets()}copy(e,t){return super.copy(e,t),e.morphTargetInfluences!==void 0&&(this.morphTargetInfluences=e.morphTargetInfluences.slice()),e.morphTargetDictionary!==void 0&&(this.morphTargetDictionary=Object.assign({},e.morphTargetDictionary)),this.material=Array.isArray(e.material)?e.material.slice():e.material,this.geometry=e.geometry,this}updateMorphTargets(){let e=this.geometry.morphAttributes,t=Object.keys(e);if(t.length>0){let n=e[t[0]];if(n!==void 0){this.morphTargetInfluences=[],this.morphTargetDictionary={};for(let i=0,s=n.length;i<s;i++){let a=n[i].name||String(i);this.morphTargetInfluences.push(0),this.morphTargetDictionary[a]=i}}}}getVertexPosition(e,t){let n=this.geometry,i=n.attributes.position,s=n.morphAttributes.position,a=n.morphTargetsRelative;t.fromBufferAttribute(i,e);let o=this.morphTargetInfluences;if(s&&o){Hr.set(0,0,0);for(let l=0,c=s.length;l<c;l++){let h=o[l],d=s[l];h!==0&&(Ts.fromBufferAttribute(d,e),a?Hr.addScaledVector(Ts,h):Hr.addScaledVector(Ts.sub(t),h))}t.add(Hr)}return t}raycast(e,t){let n=this.geometry,i=this.material,s=this.matrixWorld;if(i!==void 0){if(n.boundingSphere===null&&n.computeBoundingSphere(),Fr.copy(n.boundingSphere),Fr.applyMatrix4(s),zn.copy(e.ray).recast(e.near),Fr.containsPoint(zn.origin)===!1&&(zn.intersectSphere(Fr,M1)===null||zn.origin.distanceToSquared(M1)>(e.far-e.near)**2))return;b1.copy(s).invert(),zn.copy(e.ray).applyMatrix4(b1),n.boundingBox!==null&&zn.intersectsBox(n.boundingBox)===!1||this._computeIntersections(e,t,zn)}}_computeIntersections(e,t,n){let i,s=this.geometry,a=this.material,o=s.index,l=s.attributes.position,c=s.attributes.uv,h=s.attributes.uv1,d=s.attributes.normal,u=s.groups,p=s.drawRange;if(o!==null)if(Array.isArray(a))for(let f=0,y=u.length;f<y;f++){let _=u[f],m=a[_.materialIndex];for(let g=Math.max(_.start,p.start),v=Math.min(o.count,Math.min(_.start+_.count,p.start+p.count));g<v;g+=3)i=Gr(this,m,e,n,c,h,d,o.getX(g),o.getX(g+1),o.getX(g+2)),i&&(i.faceIndex=Math.floor(g/3),i.face.materialIndex=_.materialIndex,t.push(i))}else for(let f=Math.max(0,p.start),y=Math.min(o.count,p.start+p.count);f<y;f+=3)i=Gr(this,a,e,n,c,h,d,o.getX(f),o.getX(f+1),o.getX(f+2)),i&&(i.faceIndex=Math.floor(f/3),t.push(i));else if(l!==void 0)if(Array.isArray(a))for(let f=0,y=u.length;f<y;f++){let _=u[f],m=a[_.materialIndex];for(let g=Math.max(_.start,p.start),v=Math.min(l.count,Math.min(_.start+_.count,p.start+p.count));g<v;g+=3)i=Gr(this,m,e,n,c,h,d,g,g+1,g+2),i&&(i.faceIndex=Math.floor(g/3),i.face.materialIndex=_.materialIndex,t.push(i))}else for(let f=Math.max(0,p.start),y=Math.min(l.count,p.start+p.count);f<y;f+=3)i=Gr(this,a,e,n,c,h,d,f,f+1,f+2),i&&(i.faceIndex=Math.floor(f/3),t.push(i))}};function Gr(r,e,t,n,i,s,a,o,l,c){r.getVertexPosition(o,Br),r.getVertexPosition(l,zr),r.getVertexPosition(c,kr);let h=function(d,u,p,f,y,_,m,g){let v;if(v=u.side===mt?f.intersectTriangle(m,_,y,!0,g):f.intersectTriangle(y,_,m,u.side===Tn,g),v===null)return null;Vr.copy(g),Vr.applyMatrix4(d.matrixWorld);let x=p.ray.origin.distanceTo(Vr);return x<p.near||x>p.far?null:{distance:x,point:Vr.clone(),object:d}}(r,e,t,n,Br,zr,kr,S1);if(h){let d=new w;Mn.getBarycoord(S1,Br,zr,kr,d),i&&(h.uv=Mn.getInterpolatedAttribute(i,o,l,c,d,new ne)),s&&(h.uv1=Mn.getInterpolatedAttribute(s,o,l,c,d,new ne)),a&&(h.normal=Mn.getInterpolatedAttribute(a,o,l,c,d,new w),h.normal.dot(n.direction)>0&&h.normal.multiplyScalar(-1));let u={a:o,b:l,c,normal:new w,materialIndex:0};Mn.getNormal(Br,zr,kr,u.normal),h.face=u,h.barycoord=d}return h}var un=class r extends Ze{constructor(e=1,t=1,n=1,i=1,s=1,a=1){super(),this.type="BoxGeometry",this.parameters={width:e,height:t,depth:n,widthSegments:i,heightSegments:s,depthSegments:a};let o=this;i=Math.floor(i),s=Math.floor(s),a=Math.floor(a);let l=[],c=[],h=[],d=[],u=0,p=0;function f(y,_,m,g,v,x,T,E,C,F,N){let k=x/C,W=T/F,z=x/2,j=T/2,H=E/2,q=C+1,K=F+1,re=0,se=0,oe=new w;for(let ge=0;ge<K;ge++){let Q=ge*W-j;for(let te=0;te<q;te++){let de=te*k-z;oe[y]=de*g,oe[_]=Q*v,oe[m]=H,c.push(oe.x,oe.y,oe.z),oe[y]=0,oe[_]=0,oe[m]=E>0?1:-1,h.push(oe.x,oe.y,oe.z),d.push(te/C),d.push(1-ge/F),re+=1}}for(let ge=0;ge<F;ge++)for(let Q=0;Q<C;Q++){let te=u+Q+q*ge,de=u+Q+q*(ge+1),ce=u+(Q+1)+q*(ge+1),R=u+(Q+1)+q*ge;l.push(te,de,R),l.push(de,ce,R),se+=6}o.addGroup(p,se,N),p+=se,u+=re}f("z","y","x",-1,-1,n,t,e,a,s,0),f("z","y","x",1,-1,n,t,-e,a,s,1),f("x","z","y",1,1,e,n,t,i,a,2),f("x","z","y",1,-1,e,n,-t,i,a,3),f("x","y","z",1,-1,e,t,n,i,s,4),f("x","y","z",-1,-1,e,t,-n,i,s,5),this.setIndex(l),this.setAttribute("position",new ye(c,3)),this.setAttribute("normal",new ye(h,3)),this.setAttribute("uv",new ye(d,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.width,e.height,e.depth,e.widthSegments,e.heightSegments,e.depthSegments)}};function Ii(r){let e={};for(let t in r){e[t]={};for(let n in r[t]){let i=r[t][n];i&&(i.isColor||i.isMatrix3||i.isMatrix4||i.isVector2||i.isVector3||i.isVector4||i.isTexture||i.isQuaternion)?i.isRenderTargetTexture?(console.warn("UniformsUtils: Textures of render targets cannot be cloned via cloneUniforms() or mergeUniforms()."),e[t][n]=null):e[t][n]=i.clone():Array.isArray(i)?e[t][n]=i.slice():e[t][n]=i}}return e}function ht(r){let e={};for(let t=0;t<r.length;t++){let n=Ii(r[t]);for(let i in n)e[i]=n[i]}return e}function xl(r){let e=r.getRenderTarget();return e===null?r.outputColorSpace:e.isXRRenderTarget===!0?e.texture.colorSpace:Fe.workingColorSpace}var Ac={clone:Ii,merge:ht},Zt=class extends Yn{constructor(e){super(),this.isShaderMaterial=!0,this.type="ShaderMaterial",this.defines={},this.uniforms={},this.uniformsGroups=[],this.vertexShader=`void main() {
	gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );
}`,this.fragmentShader=`void main() {
	gl_FragColor = vec4( 1.0, 0.0, 0.0, 1.0 );
}`,this.linewidth=1,this.wireframe=!1,this.wireframeLinewidth=1,this.fog=!1,this.lights=!1,this.clipping=!1,this.forceSinglePass=!0,this.extensions={clipCullDistance:!1,multiDraw:!1},this.defaultAttributeValues={color:[1,1,1],uv:[0,0],uv1:[0,0]},this.index0AttributeName=void 0,this.uniformsNeedUpdate=!1,this.glslVersion=null,e!==void 0&&this.setValues(e)}copy(e){return super.copy(e),this.fragmentShader=e.fragmentShader,this.vertexShader=e.vertexShader,this.uniforms=Ii(e.uniforms),this.uniformsGroups=function(t){let n=[];for(let i=0;i<t.length;i++)n.push(t[i].clone());return n}(e.uniformsGroups),this.defines=Object.assign({},e.defines),this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this.fog=e.fog,this.lights=e.lights,this.clipping=e.clipping,this.extensions=Object.assign({},e.extensions),this.glslVersion=e.glslVersion,this}toJSON(e){let t=super.toJSON(e);t.glslVersion=this.glslVersion,t.uniforms={};for(let i in this.uniforms){let s=this.uniforms[i].value;s&&s.isTexture?t.uniforms[i]={type:"t",value:s.toJSON(e).uuid}:s&&s.isColor?t.uniforms[i]={type:"c",value:s.getHex()}:s&&s.isVector2?t.uniforms[i]={type:"v2",value:s.toArray()}:s&&s.isVector3?t.uniforms[i]={type:"v3",value:s.toArray()}:s&&s.isVector4?t.uniforms[i]={type:"v4",value:s.toArray()}:s&&s.isMatrix3?t.uniforms[i]={type:"m3",value:s.toArray()}:s&&s.isMatrix4?t.uniforms[i]={type:"m4",value:s.toArray()}:t.uniforms[i]={value:s}}Object.keys(this.defines).length>0&&(t.defines=this.defines),t.vertexShader=this.vertexShader,t.fragmentShader=this.fragmentShader,t.lights=this.lights,t.clipping=this.clipping;let n={};for(let i in this.extensions)this.extensions[i]===!0&&(n[i]=!0);return Object.keys(n).length>0&&(t.extensions=n),t}},sr=class extends dt{constructor(){super(),this.isCamera=!0,this.type="Camera",this.matrixWorldInverse=new xe,this.projectionMatrix=new xe,this.projectionMatrixInverse=new xe,this.coordinateSystem=Ci}copy(e,t){return super.copy(e,t),this.matrixWorldInverse.copy(e.matrixWorldInverse),this.projectionMatrix.copy(e.projectionMatrix),this.projectionMatrixInverse.copy(e.projectionMatrixInverse),this.coordinateSystem=e.coordinateSystem,this}getWorldDirection(e){return super.getWorldDirection(e).negate()}updateMatrixWorld(e){super.updateMatrixWorld(e),this.matrixWorldInverse.copy(this.matrixWorld).invert()}updateWorldMatrix(e,t){super.updateWorldMatrix(e,t),this.matrixWorldInverse.copy(this.matrixWorld).invert()}clone(){return new this.constructor().copy(this)}},bn=new w,w1=new ne,T1=new ne,ut=class extends sr{constructor(e=50,t=1,n=.1,i=2e3){super(),this.isPerspectiveCamera=!0,this.type="PerspectiveCamera",this.fov=e,this.zoom=1,this.near=n,this.far=i,this.focus=10,this.aspect=t,this.view=null,this.filmGauge=35,this.filmOffset=0,this.updateProjectionMatrix()}copy(e,t){return super.copy(e,t),this.fov=e.fov,this.zoom=e.zoom,this.near=e.near,this.far=e.far,this.focus=e.focus,this.aspect=e.aspect,this.view=e.view===null?null:Object.assign({},e.view),this.filmGauge=e.filmGauge,this.filmOffset=e.filmOffset,this}setFocalLength(e){let t=.5*this.getFilmHeight()/e;this.fov=2*xa*Math.atan(t),this.updateProjectionMatrix()}getFocalLength(){let e=Math.tan(.5*o0*this.fov);return .5*this.getFilmHeight()/e}getEffectiveFOV(){return 2*xa*Math.atan(Math.tan(.5*o0*this.fov)/this.zoom)}getFilmWidth(){return this.filmGauge*Math.min(this.aspect,1)}getFilmHeight(){return this.filmGauge/Math.max(this.aspect,1)}getViewBounds(e,t,n){bn.set(-1,-1,.5).applyMatrix4(this.projectionMatrixInverse),t.set(bn.x,bn.y).multiplyScalar(-e/bn.z),bn.set(1,1,.5).applyMatrix4(this.projectionMatrixInverse),n.set(bn.x,bn.y).multiplyScalar(-e/bn.z)}getViewSize(e,t){return this.getViewBounds(e,w1,T1),t.subVectors(T1,w1)}setViewOffset(e,t,n,i,s,a){this.aspect=e/t,this.view===null&&(this.view={enabled:!0,fullWidth:1,fullHeight:1,offsetX:0,offsetY:0,width:1,height:1}),this.view.enabled=!0,this.view.fullWidth=e,this.view.fullHeight=t,this.view.offsetX=n,this.view.offsetY=i,this.view.width=s,this.view.height=a,this.updateProjectionMatrix()}clearViewOffset(){this.view!==null&&(this.view.enabled=!1),this.updateProjectionMatrix()}updateProjectionMatrix(){let e=this.near,t=e*Math.tan(.5*o0*this.fov)/this.zoom,n=2*t,i=this.aspect*n,s=-.5*i,a=this.view;if(this.view!==null&&this.view.enabled){let l=a.fullWidth,c=a.fullHeight;s+=a.offsetX*i/l,t-=a.offsetY*n/c,i*=a.width/l,n*=a.height/c}let o=this.filmOffset;o!==0&&(s+=e*o/this.getFilmWidth()),this.projectionMatrix.makePerspective(s,s+i,t,t-n,e,this.far,this.coordinateSystem),this.projectionMatrixInverse.copy(this.projectionMatrix).invert()}toJSON(e){let t=super.toJSON(e);return t.object.fov=this.fov,t.object.zoom=this.zoom,t.object.near=this.near,t.object.far=this.far,t.object.focus=this.focus,t.object.aspect=this.aspect,this.view!==null&&(t.object.view=Object.assign({},this.view)),t.object.filmGauge=this.filmGauge,t.object.filmOffset=this.filmOffset,t}},vi=-90,Sa=class extends dt{constructor(e,t,n){super(),this.type="CubeCamera",this.renderTarget=n,this.coordinateSystem=null,this.activeMipmapLevel=0;let i=new ut(vi,1,e,t);i.layers=this.layers,this.add(i);let s=new ut(vi,1,e,t);s.layers=this.layers,this.add(s);let a=new ut(vi,1,e,t);a.layers=this.layers,this.add(a);let o=new ut(vi,1,e,t);o.layers=this.layers,this.add(o);let l=new ut(vi,1,e,t);l.layers=this.layers,this.add(l);let c=new ut(vi,1,e,t);c.layers=this.layers,this.add(c)}updateCoordinateSystem(){let e=this.coordinateSystem,t=this.children.concat(),[n,i,s,a,o,l]=t;for(let c of t)this.remove(c);if(e===Ci)n.up.set(0,1,0),n.lookAt(1,0,0),i.up.set(0,1,0),i.lookAt(-1,0,0),s.up.set(0,0,-1),s.lookAt(0,1,0),a.up.set(0,0,1),a.lookAt(0,-1,0),o.up.set(0,1,0),o.lookAt(0,0,1),l.up.set(0,1,0),l.lookAt(0,0,-1);else{if(e!==p0)throw new Error("THREE.CubeCamera.updateCoordinateSystem(): Invalid coordinate system: "+e);n.up.set(0,-1,0),n.lookAt(-1,0,0),i.up.set(0,-1,0),i.lookAt(1,0,0),s.up.set(0,0,1),s.lookAt(0,1,0),a.up.set(0,0,-1),a.lookAt(0,-1,0),o.up.set(0,-1,0),o.lookAt(0,0,1),l.up.set(0,-1,0),l.lookAt(0,0,-1)}for(let c of t)this.add(c),c.updateMatrixWorld()}update(e,t){this.parent===null&&this.updateMatrixWorld();let{renderTarget:n,activeMipmapLevel:i}=this;this.coordinateSystem!==e.coordinateSystem&&(this.coordinateSystem=e.coordinateSystem,this.updateCoordinateSystem());let[s,a,o,l,c,h]=this.children,d=e.getRenderTarget(),u=e.getActiveCubeFace(),p=e.getActiveMipmapLevel(),f=e.xr.enabled;e.xr.enabled=!1;let y=n.texture.generateMipmaps;n.texture.generateMipmaps=!1,e.setRenderTarget(n,0,i),e.render(t,s),e.setRenderTarget(n,1,i),e.render(t,a),e.setRenderTarget(n,2,i),e.render(t,o),e.setRenderTarget(n,3,i),e.render(t,l),e.setRenderTarget(n,4,i),e.render(t,c),n.texture.generateMipmaps=y,e.setRenderTarget(n,5,i),e.render(t,h),e.setRenderTarget(d,u,p),e.xr.enabled=f,n.texture.needsPMREMUpdate=!0}},y0=class extends xt{constructor(e,t,n,i,s,a,o,l,c,h){super(e=e!==void 0?e:[],t=t!==void 0?t:Ti,n,i,s,a,o,l,c,h),this.isCubeTexture=!0,this.flipY=!1}get images(){return this.image}set images(e){this.image=e}},wa=class extends hn{constructor(e=1,t={}){super(e,e,t),this.isWebGLCubeRenderTarget=!0;let n={width:e,height:e,depth:1},i=[n,n,n,n,n,n];this.texture=new y0(i,t.mapping,t.wrapS,t.wrapT,t.magFilter,t.minFilter,t.format,t.type,t.anisotropy,t.colorSpace),this.texture.isRenderTargetTexture=!0,this.texture.generateMipmaps=t.generateMipmaps!==void 0&&t.generateMipmaps,this.texture.minFilter=t.minFilter!==void 0?t.minFilter:qt}fromEquirectangularTexture(e,t){this.texture.type=t.type,this.texture.colorSpace=t.colorSpace,this.texture.generateMipmaps=t.generateMipmaps,this.texture.minFilter=t.minFilter,this.texture.magFilter=t.magFilter;let n={uniforms:{tEquirect:{value:null}},vertexShader:`

				varying vec3 vWorldDirection;

				vec3 transformDirection( in vec3 dir, in mat4 matrix ) {

					return normalize( ( matrix * vec4( dir, 0.0 ) ).xyz );

				}

				void main() {

					vWorldDirection = transformDirection( position, modelMatrix );

					#include <begin_vertex>
					#include <project_vertex>

				}
			`,fragmentShader:`

				uniform sampler2D tEquirect;

				varying vec3 vWorldDirection;

				#include <common>

				void main() {

					vec3 direction = normalize( vWorldDirection );

					vec2 sampleUV = equirectUv( direction );

					gl_FragColor = texture2D( tEquirect, sampleUV );

				}
			`},i=new un(5,5,5),s=new Zt({name:"CubemapFromEquirect",uniforms:Ii(n.uniforms),vertexShader:n.vertexShader,fragmentShader:n.fragmentShader,side:mt,blending:0});s.uniforms.tEquirect.value=t;let a=new st(i,s),o=t.minFilter;return t.minFilter===bi&&(t.minFilter=qt),new Sa(1,10,this).update(e,a),t.minFilter=o,a.geometry.dispose(),a.material.dispose(),this}clear(e,t,n,i){let s=e.getRenderTarget();for(let a=0;a<6;a++)e.setRenderTarget(this,a),e.clear(t,n,i);e.setRenderTarget(s)}},Es=new w,Rc=new w,Cc=new Re,ln=class{constructor(e=new w(1,0,0),t=0){this.isPlane=!0,this.normal=e,this.constant=t}set(e,t){return this.normal.copy(e),this.constant=t,this}setComponents(e,t,n,i){return this.normal.set(e,t,n),this.constant=i,this}setFromNormalAndCoplanarPoint(e,t){return this.normal.copy(e),this.constant=-t.dot(this.normal),this}setFromCoplanarPoints(e,t,n){let i=Es.subVectors(n,t).cross(Rc.subVectors(e,t)).normalize();return this.setFromNormalAndCoplanarPoint(i,e),this}copy(e){return this.normal.copy(e.normal),this.constant=e.constant,this}normalize(){let e=1/this.normal.length();return this.normal.multiplyScalar(e),this.constant*=e,this}negate(){return this.constant*=-1,this.normal.negate(),this}distanceToPoint(e){return this.normal.dot(e)+this.constant}distanceToSphere(e){return this.distanceToPoint(e.center)-e.radius}projectPoint(e,t){return t.copy(e).addScaledVector(this.normal,-this.distanceToPoint(e))}intersectLine(e,t){let n=e.delta(Es),i=this.normal.dot(n);if(i===0)return this.distanceToPoint(e.start)===0?t.copy(e.start):null;let s=-(e.start.dot(this.normal)+this.constant)/i;return s<0||s>1?null:t.copy(e.start).addScaledVector(n,s)}intersectsLine(e){let t=this.distanceToPoint(e.start),n=this.distanceToPoint(e.end);return t<0&&n>0||n<0&&t>0}intersectsBox(e){return e.intersectsPlane(this)}intersectsSphere(e){return e.intersectsPlane(this)}coplanarPoint(e){return e.copy(this.normal).multiplyScalar(-this.constant)}applyMatrix4(e,t){let n=t||Cc.getNormalMatrix(e),i=this.coplanarPoint(Es).applyMatrix4(e),s=this.normal.applyMatrix3(n).normalize();return this.constant=-i.dot(s),this}translate(e){return this.constant-=e.dot(this.normal),this}equals(e){return e.normal.equals(this.normal)&&e.constant===this.constant}clone(){return new this.constructor().copy(this)}},kn=new kt,Wr=new w,Li=class{constructor(e=new ln,t=new ln,n=new ln,i=new ln,s=new ln,a=new ln){this.planes=[e,t,n,i,s,a]}set(e,t,n,i,s,a){let o=this.planes;return o[0].copy(e),o[1].copy(t),o[2].copy(n),o[3].copy(i),o[4].copy(s),o[5].copy(a),this}copy(e){let t=this.planes;for(let n=0;n<6;n++)t[n].copy(e.planes[n]);return this}setFromProjectionMatrix(e,t=2e3){let n=this.planes,i=e.elements,s=i[0],a=i[1],o=i[2],l=i[3],c=i[4],h=i[5],d=i[6],u=i[7],p=i[8],f=i[9],y=i[10],_=i[11],m=i[12],g=i[13],v=i[14],x=i[15];if(n[0].setComponents(l-s,u-c,_-p,x-m).normalize(),n[1].setComponents(l+s,u+c,_+p,x+m).normalize(),n[2].setComponents(l+a,u+h,_+f,x+g).normalize(),n[3].setComponents(l-a,u-h,_-f,x-g).normalize(),n[4].setComponents(l-o,u-d,_-y,x-v).normalize(),t===Ci)n[5].setComponents(l+o,u+d,_+y,x+v).normalize();else{if(t!==p0)throw new Error("THREE.Frustum.setFromProjectionMatrix(): Invalid coordinate system: "+t);n[5].setComponents(o,d,y,v).normalize()}return this}intersectsObject(e){if(e.boundingSphere!==void 0)e.boundingSphere===null&&e.computeBoundingSphere(),kn.copy(e.boundingSphere).applyMatrix4(e.matrixWorld);else{let t=e.geometry;t.boundingSphere===null&&t.computeBoundingSphere(),kn.copy(t.boundingSphere).applyMatrix4(e.matrixWorld)}return this.intersectsSphere(kn)}intersectsSprite(e){return kn.center.set(0,0,0),kn.radius=.7071067811865476,kn.applyMatrix4(e.matrixWorld),this.intersectsSphere(kn)}intersectsSphere(e){let t=this.planes,n=e.center,i=-e.radius;for(let s=0;s<6;s++)if(t[s].distanceToPoint(n)<i)return!1;return!0}intersectsBox(e){let t=this.planes;for(let n=0;n<6;n++){let i=t[n];if(Wr.x=i.normal.x>0?e.max.x:e.min.x,Wr.y=i.normal.y>0?e.max.y:e.min.y,Wr.z=i.normal.z>0?e.max.z:e.min.z,i.distanceToPoint(Wr)<0)return!1}return!0}containsPoint(e){let t=this.planes;for(let n=0;n<6;n++)if(t[n].distanceToPoint(e)<0)return!1;return!0}clone(){return new this.constructor().copy(this)}};function yl(){let r=null,e=!1,t=null,n=null;function i(s,a){t(s,a),n=r.requestAnimationFrame(i)}return{start:function(){e!==!0&&t!==null&&(n=r.requestAnimationFrame(i),e=!0)},stop:function(){r.cancelAnimationFrame(n),e=!1},setAnimationLoop:function(s){t=s},setContext:function(s){r=s}}}function Pc(r){let e=new WeakMap;return{get:function(t){return t.isInterleavedBufferAttribute&&(t=t.data),e.get(t)},remove:function(t){t.isInterleavedBufferAttribute&&(t=t.data);let n=e.get(t);n&&(r.deleteBuffer(n.buffer),e.delete(t))},update:function(t,n){if(t.isInterleavedBufferAttribute&&(t=t.data),t.isGLBufferAttribute){let s=e.get(t);return void((!s||s.version<t.version)&&e.set(t,{buffer:t.buffer,type:t.type,bytesPerElement:t.elementSize,version:t.version}))}let i=e.get(t);if(i===void 0)e.set(t,function(s,a){let o=s.array,l=s.usage,c=o.byteLength,h=r.createBuffer(),d;if(r.bindBuffer(a,h),r.bufferData(a,o,l),s.onUploadCallback(),o instanceof Float32Array)d=r.FLOAT;else if(o instanceof Uint16Array)d=s.isFloat16BufferAttribute?r.HALF_FLOAT:r.UNSIGNED_SHORT;else if(o instanceof Int16Array)d=r.SHORT;else if(o instanceof Uint32Array)d=r.UNSIGNED_INT;else if(o instanceof Int32Array)d=r.INT;else if(o instanceof Int8Array)d=r.BYTE;else if(o instanceof Uint8Array)d=r.UNSIGNED_BYTE;else{if(!(o instanceof Uint8ClampedArray))throw new Error("THREE.WebGLAttributes: Unsupported buffer data format: "+o);d=r.UNSIGNED_BYTE}return{buffer:h,type:d,bytesPerElement:o.BYTES_PER_ELEMENT,version:s.version,size:c}}(t,n));else if(i.version<t.version){if(i.size!==t.array.byteLength)throw new Error("THREE.WebGLAttributes: The size of the buffer attribute's array buffer does not match the original size. Resizing buffer attributes is not supported.");(function(s,a,o){let l=a.array,c=a.updateRanges;if(r.bindBuffer(o,s),c.length===0)r.bufferSubData(o,0,l);else{c.sort((d,u)=>d.start-u.start);let h=0;for(let d=1;d<c.length;d++){let u=c[h],p=c[d];p.start<=u.start+u.count+1?u.count=Math.max(u.count,p.start+p.count-u.start):(++h,c[h]=p)}c.length=h+1;for(let d=0,u=c.length;d<u;d++){let p=c[d];r.bufferSubData(o,p.start*l.BYTES_PER_ELEMENT,l,p.start,p.count)}a.clearUpdateRanges()}a.onUploadCallback()})(i.buffer,t,n),i.version=t.version}}}}var ar=class r extends Ze{constructor(e=1,t=1,n=1,i=1){super(),this.type="PlaneGeometry",this.parameters={width:e,height:t,widthSegments:n,heightSegments:i};let s=e/2,a=t/2,o=Math.floor(n),l=Math.floor(i),c=o+1,h=l+1,d=e/o,u=t/l,p=[],f=[],y=[],_=[];for(let m=0;m<h;m++){let g=m*u-a;for(let v=0;v<c;v++){let x=v*d-s;f.push(x,-g,0),y.push(0,0,1),_.push(v/o),_.push(1-m/l)}}for(let m=0;m<l;m++)for(let g=0;g<o;g++){let v=g+c*m,x=g+c*(m+1),T=g+1+c*(m+1),E=g+1+c*m;p.push(v,x,E),p.push(x,T,E)}this.setIndex(p),this.setAttribute("position",new ye(f,3)),this.setAttribute("normal",new ye(y,3)),this.setAttribute("uv",new ye(_,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.width,e.height,e.widthSegments,e.heightSegments)}},Ae={alphahash_fragment:`#ifdef USE_ALPHAHASH
	if ( diffuseColor.a < getAlphaHashThreshold( vPosition ) ) discard;
#endif`,alphahash_pars_fragment:`#ifdef USE_ALPHAHASH
	const float ALPHA_HASH_SCALE = 0.05;
	float hash2D( vec2 value ) {
		return fract( 1.0e4 * sin( 17.0 * value.x + 0.1 * value.y ) * ( 0.1 + abs( sin( 13.0 * value.y + value.x ) ) ) );
	}
	float hash3D( vec3 value ) {
		return hash2D( vec2( hash2D( value.xy ), value.z ) );
	}
	float getAlphaHashThreshold( vec3 position ) {
		float maxDeriv = max(
			length( dFdx( position.xyz ) ),
			length( dFdy( position.xyz ) )
		);
		float pixScale = 1.0 / ( ALPHA_HASH_SCALE * maxDeriv );
		vec2 pixScales = vec2(
			exp2( floor( log2( pixScale ) ) ),
			exp2( ceil( log2( pixScale ) ) )
		);
		vec2 alpha = vec2(
			hash3D( floor( pixScales.x * position.xyz ) ),
			hash3D( floor( pixScales.y * position.xyz ) )
		);
		float lerpFactor = fract( log2( pixScale ) );
		float x = ( 1.0 - lerpFactor ) * alpha.x + lerpFactor * alpha.y;
		float a = min( lerpFactor, 1.0 - lerpFactor );
		vec3 cases = vec3(
			x * x / ( 2.0 * a * ( 1.0 - a ) ),
			( x - 0.5 * a ) / ( 1.0 - a ),
			1.0 - ( ( 1.0 - x ) * ( 1.0 - x ) / ( 2.0 * a * ( 1.0 - a ) ) )
		);
		float threshold = ( x < ( 1.0 - a ) )
			? ( ( x < a ) ? cases.x : cases.y )
			: cases.z;
		return clamp( threshold , 1.0e-6, 1.0 );
	}
#endif`,alphamap_fragment:`#ifdef USE_ALPHAMAP
	diffuseColor.a *= texture2D( alphaMap, vAlphaMapUv ).g;
#endif`,alphamap_pars_fragment:`#ifdef USE_ALPHAMAP
	uniform sampler2D alphaMap;
#endif`,alphatest_fragment:`#ifdef USE_ALPHATEST
	#ifdef ALPHA_TO_COVERAGE
	diffuseColor.a = smoothstep( alphaTest, alphaTest + fwidth( diffuseColor.a ), diffuseColor.a );
	if ( diffuseColor.a == 0.0 ) discard;
	#else
	if ( diffuseColor.a < alphaTest ) discard;
	#endif
#endif`,alphatest_pars_fragment:`#ifdef USE_ALPHATEST
	uniform float alphaTest;
#endif`,aomap_fragment:`#ifdef USE_AOMAP
	float ambientOcclusion = ( texture2D( aoMap, vAoMapUv ).r - 1.0 ) * aoMapIntensity + 1.0;
	reflectedLight.indirectDiffuse *= ambientOcclusion;
	#if defined( USE_CLEARCOAT ) 
		clearcoatSpecularIndirect *= ambientOcclusion;
	#endif
	#if defined( USE_SHEEN ) 
		sheenSpecularIndirect *= ambientOcclusion;
	#endif
	#if defined( USE_ENVMAP ) && defined( STANDARD )
		float dotNV = saturate( dot( geometryNormal, geometryViewDir ) );
		reflectedLight.indirectSpecular *= computeSpecularOcclusion( dotNV, ambientOcclusion, material.roughness );
	#endif
#endif`,aomap_pars_fragment:`#ifdef USE_AOMAP
	uniform sampler2D aoMap;
	uniform float aoMapIntensity;
#endif`,batching_pars_vertex:`#ifdef USE_BATCHING
	#if ! defined( GL_ANGLE_multi_draw )
	#define gl_DrawID _gl_DrawID
	uniform int _gl_DrawID;
	#endif
	uniform highp sampler2D batchingTexture;
	uniform highp usampler2D batchingIdTexture;
	mat4 getBatchingMatrix( const in float i ) {
		int size = textureSize( batchingTexture, 0 ).x;
		int j = int( i ) * 4;
		int x = j % size;
		int y = j / size;
		vec4 v1 = texelFetch( batchingTexture, ivec2( x, y ), 0 );
		vec4 v2 = texelFetch( batchingTexture, ivec2( x + 1, y ), 0 );
		vec4 v3 = texelFetch( batchingTexture, ivec2( x + 2, y ), 0 );
		vec4 v4 = texelFetch( batchingTexture, ivec2( x + 3, y ), 0 );
		return mat4( v1, v2, v3, v4 );
	}
	float getIndirectIndex( const in int i ) {
		int size = textureSize( batchingIdTexture, 0 ).x;
		int x = i % size;
		int y = i / size;
		return float( texelFetch( batchingIdTexture, ivec2( x, y ), 0 ).r );
	}
#endif
#ifdef USE_BATCHING_COLOR
	uniform sampler2D batchingColorTexture;
	vec3 getBatchingColor( const in float i ) {
		int size = textureSize( batchingColorTexture, 0 ).x;
		int j = int( i );
		int x = j % size;
		int y = j / size;
		return texelFetch( batchingColorTexture, ivec2( x, y ), 0 ).rgb;
	}
#endif`,batching_vertex:`#ifdef USE_BATCHING
	mat4 batchingMatrix = getBatchingMatrix( getIndirectIndex( gl_DrawID ) );
#endif`,begin_vertex:`vec3 transformed = vec3( position );
#ifdef USE_ALPHAHASH
	vPosition = vec3( position );
#endif`,beginnormal_vertex:`vec3 objectNormal = vec3( normal );
#ifdef USE_TANGENT
	vec3 objectTangent = vec3( tangent.xyz );
#endif`,bsdfs:`float G_BlinnPhong_Implicit( ) {
	return 0.25;
}
float D_BlinnPhong( const in float shininess, const in float dotNH ) {
	return RECIPROCAL_PI * ( shininess * 0.5 + 1.0 ) * pow( dotNH, shininess );
}
vec3 BRDF_BlinnPhong( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in vec3 specularColor, const in float shininess ) {
	vec3 halfDir = normalize( lightDir + viewDir );
	float dotNH = saturate( dot( normal, halfDir ) );
	float dotVH = saturate( dot( viewDir, halfDir ) );
	vec3 F = F_Schlick( specularColor, 1.0, dotVH );
	float G = G_BlinnPhong_Implicit( );
	float D = D_BlinnPhong( shininess, dotNH );
	return F * ( G * D );
} // validated`,iridescence_fragment:`#ifdef USE_IRIDESCENCE
	const mat3 XYZ_TO_REC709 = mat3(
		 3.2404542, -0.9692660,  0.0556434,
		-1.5371385,  1.8760108, -0.2040259,
		-0.4985314,  0.0415560,  1.0572252
	);
	vec3 Fresnel0ToIor( vec3 fresnel0 ) {
		vec3 sqrtF0 = sqrt( fresnel0 );
		return ( vec3( 1.0 ) + sqrtF0 ) / ( vec3( 1.0 ) - sqrtF0 );
	}
	vec3 IorToFresnel0( vec3 transmittedIor, float incidentIor ) {
		return pow2( ( transmittedIor - vec3( incidentIor ) ) / ( transmittedIor + vec3( incidentIor ) ) );
	}
	float IorToFresnel0( float transmittedIor, float incidentIor ) {
		return pow2( ( transmittedIor - incidentIor ) / ( transmittedIor + incidentIor ));
	}
	vec3 evalSensitivity( float OPD, vec3 shift ) {
		float phase = 2.0 * PI * OPD * 1.0e-9;
		vec3 val = vec3( 5.4856e-13, 4.4201e-13, 5.2481e-13 );
		vec3 pos = vec3( 1.6810e+06, 1.7953e+06, 2.2084e+06 );
		vec3 var = vec3( 4.3278e+09, 9.3046e+09, 6.6121e+09 );
		vec3 xyz = val * sqrt( 2.0 * PI * var ) * cos( pos * phase + shift ) * exp( - pow2( phase ) * var );
		xyz.x += 9.7470e-14 * sqrt( 2.0 * PI * 4.5282e+09 ) * cos( 2.2399e+06 * phase + shift[ 0 ] ) * exp( - 4.5282e+09 * pow2( phase ) );
		xyz /= 1.0685e-7;
		vec3 rgb = XYZ_TO_REC709 * xyz;
		return rgb;
	}
	vec3 evalIridescence( float outsideIOR, float eta2, float cosTheta1, float thinFilmThickness, vec3 baseF0 ) {
		vec3 I;
		float iridescenceIOR = mix( outsideIOR, eta2, smoothstep( 0.0, 0.03, thinFilmThickness ) );
		float sinTheta2Sq = pow2( outsideIOR / iridescenceIOR ) * ( 1.0 - pow2( cosTheta1 ) );
		float cosTheta2Sq = 1.0 - sinTheta2Sq;
		if ( cosTheta2Sq < 0.0 ) {
			return vec3( 1.0 );
		}
		float cosTheta2 = sqrt( cosTheta2Sq );
		float R0 = IorToFresnel0( iridescenceIOR, outsideIOR );
		float R12 = F_Schlick( R0, 1.0, cosTheta1 );
		float T121 = 1.0 - R12;
		float phi12 = 0.0;
		if ( iridescenceIOR < outsideIOR ) phi12 = PI;
		float phi21 = PI - phi12;
		vec3 baseIOR = Fresnel0ToIor( clamp( baseF0, 0.0, 0.9999 ) );		vec3 R1 = IorToFresnel0( baseIOR, iridescenceIOR );
		vec3 R23 = F_Schlick( R1, 1.0, cosTheta2 );
		vec3 phi23 = vec3( 0.0 );
		if ( baseIOR[ 0 ] < iridescenceIOR ) phi23[ 0 ] = PI;
		if ( baseIOR[ 1 ] < iridescenceIOR ) phi23[ 1 ] = PI;
		if ( baseIOR[ 2 ] < iridescenceIOR ) phi23[ 2 ] = PI;
		float OPD = 2.0 * iridescenceIOR * thinFilmThickness * cosTheta2;
		vec3 phi = vec3( phi21 ) + phi23;
		vec3 R123 = clamp( R12 * R23, 1e-5, 0.9999 );
		vec3 r123 = sqrt( R123 );
		vec3 Rs = pow2( T121 ) * R23 / ( vec3( 1.0 ) - R123 );
		vec3 C0 = R12 + Rs;
		I = C0;
		vec3 Cm = Rs - T121;
		for ( int m = 1; m <= 2; ++ m ) {
			Cm *= r123;
			vec3 Sm = 2.0 * evalSensitivity( float( m ) * OPD, float( m ) * phi );
			I += Cm * Sm;
		}
		return max( I, vec3( 0.0 ) );
	}
#endif`,bumpmap_pars_fragment:`#ifdef USE_BUMPMAP
	uniform sampler2D bumpMap;
	uniform float bumpScale;
	vec2 dHdxy_fwd() {
		vec2 dSTdx = dFdx( vBumpMapUv );
		vec2 dSTdy = dFdy( vBumpMapUv );
		float Hll = bumpScale * texture2D( bumpMap, vBumpMapUv ).x;
		float dBx = bumpScale * texture2D( bumpMap, vBumpMapUv + dSTdx ).x - Hll;
		float dBy = bumpScale * texture2D( bumpMap, vBumpMapUv + dSTdy ).x - Hll;
		return vec2( dBx, dBy );
	}
	vec3 perturbNormalArb( vec3 surf_pos, vec3 surf_norm, vec2 dHdxy, float faceDirection ) {
		vec3 vSigmaX = normalize( dFdx( surf_pos.xyz ) );
		vec3 vSigmaY = normalize( dFdy( surf_pos.xyz ) );
		vec3 vN = surf_norm;
		vec3 R1 = cross( vSigmaY, vN );
		vec3 R2 = cross( vN, vSigmaX );
		float fDet = dot( vSigmaX, R1 ) * faceDirection;
		vec3 vGrad = sign( fDet ) * ( dHdxy.x * R1 + dHdxy.y * R2 );
		return normalize( abs( fDet ) * surf_norm - vGrad );
	}
#endif`,clipping_planes_fragment:`#if NUM_CLIPPING_PLANES > 0
	vec4 plane;
	#ifdef ALPHA_TO_COVERAGE
		float distanceToPlane, distanceGradient;
		float clipOpacity = 1.0;
		#pragma unroll_loop_start
		for ( int i = 0; i < UNION_CLIPPING_PLANES; i ++ ) {
			plane = clippingPlanes[ i ];
			distanceToPlane = - dot( vClipPosition, plane.xyz ) + plane.w;
			distanceGradient = fwidth( distanceToPlane ) / 2.0;
			clipOpacity *= smoothstep( - distanceGradient, distanceGradient, distanceToPlane );
			if ( clipOpacity == 0.0 ) discard;
		}
		#pragma unroll_loop_end
		#if UNION_CLIPPING_PLANES < NUM_CLIPPING_PLANES
			float unionClipOpacity = 1.0;
			#pragma unroll_loop_start
			for ( int i = UNION_CLIPPING_PLANES; i < NUM_CLIPPING_PLANES; i ++ ) {
				plane = clippingPlanes[ i ];
				distanceToPlane = - dot( vClipPosition, plane.xyz ) + plane.w;
				distanceGradient = fwidth( distanceToPlane ) / 2.0;
				unionClipOpacity *= 1.0 - smoothstep( - distanceGradient, distanceGradient, distanceToPlane );
			}
			#pragma unroll_loop_end
			clipOpacity *= 1.0 - unionClipOpacity;
		#endif
		diffuseColor.a *= clipOpacity;
		if ( diffuseColor.a == 0.0 ) discard;
	#else
		#pragma unroll_loop_start
		for ( int i = 0; i < UNION_CLIPPING_PLANES; i ++ ) {
			plane = clippingPlanes[ i ];
			if ( dot( vClipPosition, plane.xyz ) > plane.w ) discard;
		}
		#pragma unroll_loop_end
		#if UNION_CLIPPING_PLANES < NUM_CLIPPING_PLANES
			bool clipped = true;
			#pragma unroll_loop_start
			for ( int i = UNION_CLIPPING_PLANES; i < NUM_CLIPPING_PLANES; i ++ ) {
				plane = clippingPlanes[ i ];
				clipped = ( dot( vClipPosition, plane.xyz ) > plane.w ) && clipped;
			}
			#pragma unroll_loop_end
			if ( clipped ) discard;
		#endif
	#endif
#endif`,clipping_planes_pars_fragment:`#if NUM_CLIPPING_PLANES > 0
	varying vec3 vClipPosition;
	uniform vec4 clippingPlanes[ NUM_CLIPPING_PLANES ];
#endif`,clipping_planes_pars_vertex:`#if NUM_CLIPPING_PLANES > 0
	varying vec3 vClipPosition;
#endif`,clipping_planes_vertex:`#if NUM_CLIPPING_PLANES > 0
	vClipPosition = - mvPosition.xyz;
#endif`,color_fragment:`#if defined( USE_COLOR_ALPHA )
	diffuseColor *= vColor;
#elif defined( USE_COLOR )
	diffuseColor.rgb *= vColor;
#endif`,color_pars_fragment:`#if defined( USE_COLOR_ALPHA )
	varying vec4 vColor;
#elif defined( USE_COLOR )
	varying vec3 vColor;
#endif`,color_pars_vertex:`#if defined( USE_COLOR_ALPHA )
	varying vec4 vColor;
#elif defined( USE_COLOR ) || defined( USE_INSTANCING_COLOR ) || defined( USE_BATCHING_COLOR )
	varying vec3 vColor;
#endif`,color_vertex:`#if defined( USE_COLOR_ALPHA )
	vColor = vec4( 1.0 );
#elif defined( USE_COLOR ) || defined( USE_INSTANCING_COLOR ) || defined( USE_BATCHING_COLOR )
	vColor = vec3( 1.0 );
#endif
#ifdef USE_COLOR
	vColor *= color;
#endif
#ifdef USE_INSTANCING_COLOR
	vColor.xyz *= instanceColor.xyz;
#endif
#ifdef USE_BATCHING_COLOR
	vec3 batchingColor = getBatchingColor( getIndirectIndex( gl_DrawID ) );
	vColor.xyz *= batchingColor.xyz;
#endif`,common:`#define PI 3.141592653589793
#define PI2 6.283185307179586
#define PI_HALF 1.5707963267948966
#define RECIPROCAL_PI 0.3183098861837907
#define RECIPROCAL_PI2 0.15915494309189535
#define EPSILON 1e-6
#ifndef saturate
#define saturate( a ) clamp( a, 0.0, 1.0 )
#endif
#define whiteComplement( a ) ( 1.0 - saturate( a ) )
float pow2( const in float x ) { return x*x; }
vec3 pow2( const in vec3 x ) { return x*x; }
float pow3( const in float x ) { return x*x*x; }
float pow4( const in float x ) { float x2 = x*x; return x2*x2; }
float max3( const in vec3 v ) { return max( max( v.x, v.y ), v.z ); }
float average( const in vec3 v ) { return dot( v, vec3( 0.3333333 ) ); }
highp float rand( const in vec2 uv ) {
	const highp float a = 12.9898, b = 78.233, c = 43758.5453;
	highp float dt = dot( uv.xy, vec2( a,b ) ), sn = mod( dt, PI );
	return fract( sin( sn ) * c );
}
#ifdef HIGH_PRECISION
	float precisionSafeLength( vec3 v ) { return length( v ); }
#else
	float precisionSafeLength( vec3 v ) {
		float maxComponent = max3( abs( v ) );
		return length( v / maxComponent ) * maxComponent;
	}
#endif
struct IncidentLight {
	vec3 color;
	vec3 direction;
	bool visible;
};
struct ReflectedLight {
	vec3 directDiffuse;
	vec3 directSpecular;
	vec3 indirectDiffuse;
	vec3 indirectSpecular;
};
#ifdef USE_ALPHAHASH
	varying vec3 vPosition;
#endif
vec3 transformDirection( in vec3 dir, in mat4 matrix ) {
	return normalize( ( matrix * vec4( dir, 0.0 ) ).xyz );
}
vec3 inverseTransformDirection( in vec3 dir, in mat4 matrix ) {
	return normalize( ( vec4( dir, 0.0 ) * matrix ).xyz );
}
mat3 transposeMat3( const in mat3 m ) {
	mat3 tmp;
	tmp[ 0 ] = vec3( m[ 0 ].x, m[ 1 ].x, m[ 2 ].x );
	tmp[ 1 ] = vec3( m[ 0 ].y, m[ 1 ].y, m[ 2 ].y );
	tmp[ 2 ] = vec3( m[ 0 ].z, m[ 1 ].z, m[ 2 ].z );
	return tmp;
}
bool isPerspectiveMatrix( mat4 m ) {
	return m[ 2 ][ 3 ] == - 1.0;
}
vec2 equirectUv( in vec3 dir ) {
	float u = atan( dir.z, dir.x ) * RECIPROCAL_PI2 + 0.5;
	float v = asin( clamp( dir.y, - 1.0, 1.0 ) ) * RECIPROCAL_PI + 0.5;
	return vec2( u, v );
}
vec3 BRDF_Lambert( const in vec3 diffuseColor ) {
	return RECIPROCAL_PI * diffuseColor;
}
vec3 F_Schlick( const in vec3 f0, const in float f90, const in float dotVH ) {
	float fresnel = exp2( ( - 5.55473 * dotVH - 6.98316 ) * dotVH );
	return f0 * ( 1.0 - fresnel ) + ( f90 * fresnel );
}
float F_Schlick( const in float f0, const in float f90, const in float dotVH ) {
	float fresnel = exp2( ( - 5.55473 * dotVH - 6.98316 ) * dotVH );
	return f0 * ( 1.0 - fresnel ) + ( f90 * fresnel );
} // validated`,cube_uv_reflection_fragment:`#ifdef ENVMAP_TYPE_CUBE_UV
	#define cubeUV_minMipLevel 4.0
	#define cubeUV_minTileSize 16.0
	float getFace( vec3 direction ) {
		vec3 absDirection = abs( direction );
		float face = - 1.0;
		if ( absDirection.x > absDirection.z ) {
			if ( absDirection.x > absDirection.y )
				face = direction.x > 0.0 ? 0.0 : 3.0;
			else
				face = direction.y > 0.0 ? 1.0 : 4.0;
		} else {
			if ( absDirection.z > absDirection.y )
				face = direction.z > 0.0 ? 2.0 : 5.0;
			else
				face = direction.y > 0.0 ? 1.0 : 4.0;
		}
		return face;
	}
	vec2 getUV( vec3 direction, float face ) {
		vec2 uv;
		if ( face == 0.0 ) {
			uv = vec2( direction.z, direction.y ) / abs( direction.x );
		} else if ( face == 1.0 ) {
			uv = vec2( - direction.x, - direction.z ) / abs( direction.y );
		} else if ( face == 2.0 ) {
			uv = vec2( - direction.x, direction.y ) / abs( direction.z );
		} else if ( face == 3.0 ) {
			uv = vec2( - direction.z, direction.y ) / abs( direction.x );
		} else if ( face == 4.0 ) {
			uv = vec2( - direction.x, direction.z ) / abs( direction.y );
		} else {
			uv = vec2( direction.x, direction.y ) / abs( direction.z );
		}
		return 0.5 * ( uv + 1.0 );
	}
	vec3 bilinearCubeUV( sampler2D envMap, vec3 direction, float mipInt ) {
		float face = getFace( direction );
		float filterInt = max( cubeUV_minMipLevel - mipInt, 0.0 );
		mipInt = max( mipInt, cubeUV_minMipLevel );
		float faceSize = exp2( mipInt );
		highp vec2 uv = getUV( direction, face ) * ( faceSize - 2.0 ) + 1.0;
		if ( face > 2.0 ) {
			uv.y += faceSize;
			face -= 3.0;
		}
		uv.x += face * faceSize;
		uv.x += filterInt * 3.0 * cubeUV_minTileSize;
		uv.y += 4.0 * ( exp2( CUBEUV_MAX_MIP ) - faceSize );
		uv.x *= CUBEUV_TEXEL_WIDTH;
		uv.y *= CUBEUV_TEXEL_HEIGHT;
		#ifdef texture2DGradEXT
			return texture2DGradEXT( envMap, uv, vec2( 0.0 ), vec2( 0.0 ) ).rgb;
		#else
			return texture2D( envMap, uv ).rgb;
		#endif
	}
	#define cubeUV_r0 1.0
	#define cubeUV_m0 - 2.0
	#define cubeUV_r1 0.8
	#define cubeUV_m1 - 1.0
	#define cubeUV_r4 0.4
	#define cubeUV_m4 2.0
	#define cubeUV_r5 0.305
	#define cubeUV_m5 3.0
	#define cubeUV_r6 0.21
	#define cubeUV_m6 4.0
	float roughnessToMip( float roughness ) {
		float mip = 0.0;
		if ( roughness >= cubeUV_r1 ) {
			mip = ( cubeUV_r0 - roughness ) * ( cubeUV_m1 - cubeUV_m0 ) / ( cubeUV_r0 - cubeUV_r1 ) + cubeUV_m0;
		} else if ( roughness >= cubeUV_r4 ) {
			mip = ( cubeUV_r1 - roughness ) * ( cubeUV_m4 - cubeUV_m1 ) / ( cubeUV_r1 - cubeUV_r4 ) + cubeUV_m1;
		} else if ( roughness >= cubeUV_r5 ) {
			mip = ( cubeUV_r4 - roughness ) * ( cubeUV_m5 - cubeUV_m4 ) / ( cubeUV_r4 - cubeUV_r5 ) + cubeUV_m4;
		} else if ( roughness >= cubeUV_r6 ) {
			mip = ( cubeUV_r5 - roughness ) * ( cubeUV_m6 - cubeUV_m5 ) / ( cubeUV_r5 - cubeUV_r6 ) + cubeUV_m5;
		} else {
			mip = - 2.0 * log2( 1.16 * roughness );		}
		return mip;
	}
	vec4 textureCubeUV( sampler2D envMap, vec3 sampleDir, float roughness ) {
		float mip = clamp( roughnessToMip( roughness ), cubeUV_m0, CUBEUV_MAX_MIP );
		float mipF = fract( mip );
		float mipInt = floor( mip );
		vec3 color0 = bilinearCubeUV( envMap, sampleDir, mipInt );
		if ( mipF == 0.0 ) {
			return vec4( color0, 1.0 );
		} else {
			vec3 color1 = bilinearCubeUV( envMap, sampleDir, mipInt + 1.0 );
			return vec4( mix( color0, color1, mipF ), 1.0 );
		}
	}
#endif`,defaultnormal_vertex:`vec3 transformedNormal = objectNormal;
#ifdef USE_TANGENT
	vec3 transformedTangent = objectTangent;
#endif
#ifdef USE_BATCHING
	mat3 bm = mat3( batchingMatrix );
	transformedNormal /= vec3( dot( bm[ 0 ], bm[ 0 ] ), dot( bm[ 1 ], bm[ 1 ] ), dot( bm[ 2 ], bm[ 2 ] ) );
	transformedNormal = bm * transformedNormal;
	#ifdef USE_TANGENT
		transformedTangent = bm * transformedTangent;
	#endif
#endif
#ifdef USE_INSTANCING
	mat3 im = mat3( instanceMatrix );
	transformedNormal /= vec3( dot( im[ 0 ], im[ 0 ] ), dot( im[ 1 ], im[ 1 ] ), dot( im[ 2 ], im[ 2 ] ) );
	transformedNormal = im * transformedNormal;
	#ifdef USE_TANGENT
		transformedTangent = im * transformedTangent;
	#endif
#endif
transformedNormal = normalMatrix * transformedNormal;
#ifdef FLIP_SIDED
	transformedNormal = - transformedNormal;
#endif
#ifdef USE_TANGENT
	transformedTangent = ( modelViewMatrix * vec4( transformedTangent, 0.0 ) ).xyz;
	#ifdef FLIP_SIDED
		transformedTangent = - transformedTangent;
	#endif
#endif`,displacementmap_pars_vertex:`#ifdef USE_DISPLACEMENTMAP
	uniform sampler2D displacementMap;
	uniform float displacementScale;
	uniform float displacementBias;
#endif`,displacementmap_vertex:`#ifdef USE_DISPLACEMENTMAP
	transformed += normalize( objectNormal ) * ( texture2D( displacementMap, vDisplacementMapUv ).x * displacementScale + displacementBias );
#endif`,emissivemap_fragment:`#ifdef USE_EMISSIVEMAP
	vec4 emissiveColor = texture2D( emissiveMap, vEmissiveMapUv );
	totalEmissiveRadiance *= emissiveColor.rgb;
#endif`,emissivemap_pars_fragment:`#ifdef USE_EMISSIVEMAP
	uniform sampler2D emissiveMap;
#endif`,colorspace_fragment:"gl_FragColor = linearToOutputTexel( gl_FragColor );",colorspace_pars_fragment:`
const mat3 LINEAR_SRGB_TO_LINEAR_DISPLAY_P3 = mat3(
	vec3( 0.8224621, 0.177538, 0.0 ),
	vec3( 0.0331941, 0.9668058, 0.0 ),
	vec3( 0.0170827, 0.0723974, 0.9105199 )
);
const mat3 LINEAR_DISPLAY_P3_TO_LINEAR_SRGB = mat3(
	vec3( 1.2249401, - 0.2249404, 0.0 ),
	vec3( - 0.0420569, 1.0420571, 0.0 ),
	vec3( - 0.0196376, - 0.0786361, 1.0982735 )
);
vec4 LinearSRGBToLinearDisplayP3( in vec4 value ) {
	return vec4( value.rgb * LINEAR_SRGB_TO_LINEAR_DISPLAY_P3, value.a );
}
vec4 LinearDisplayP3ToLinearSRGB( in vec4 value ) {
	return vec4( value.rgb * LINEAR_DISPLAY_P3_TO_LINEAR_SRGB, value.a );
}
vec4 LinearTransferOETF( in vec4 value ) {
	return value;
}
vec4 sRGBTransferOETF( in vec4 value ) {
	return vec4( mix( pow( value.rgb, vec3( 0.41666 ) ) * 1.055 - vec3( 0.055 ), value.rgb * 12.92, vec3( lessThanEqual( value.rgb, vec3( 0.0031308 ) ) ) ), value.a );
}`,envmap_fragment:`#ifdef USE_ENVMAP
	#ifdef ENV_WORLDPOS
		vec3 cameraToFrag;
		if ( isOrthographic ) {
			cameraToFrag = normalize( vec3( - viewMatrix[ 0 ][ 2 ], - viewMatrix[ 1 ][ 2 ], - viewMatrix[ 2 ][ 2 ] ) );
		} else {
			cameraToFrag = normalize( vWorldPosition - cameraPosition );
		}
		vec3 worldNormal = inverseTransformDirection( normal, viewMatrix );
		#ifdef ENVMAP_MODE_REFLECTION
			vec3 reflectVec = reflect( cameraToFrag, worldNormal );
		#else
			vec3 reflectVec = refract( cameraToFrag, worldNormal, refractionRatio );
		#endif
	#else
		vec3 reflectVec = vReflect;
	#endif
	#ifdef ENVMAP_TYPE_CUBE
		vec4 envColor = textureCube( envMap, envMapRotation * vec3( flipEnvMap * reflectVec.x, reflectVec.yz ) );
	#else
		vec4 envColor = vec4( 0.0 );
	#endif
	#ifdef ENVMAP_BLENDING_MULTIPLY
		outgoingLight = mix( outgoingLight, outgoingLight * envColor.xyz, specularStrength * reflectivity );
	#elif defined( ENVMAP_BLENDING_MIX )
		outgoingLight = mix( outgoingLight, envColor.xyz, specularStrength * reflectivity );
	#elif defined( ENVMAP_BLENDING_ADD )
		outgoingLight += envColor.xyz * specularStrength * reflectivity;
	#endif
#endif`,envmap_common_pars_fragment:`#ifdef USE_ENVMAP
	uniform float envMapIntensity;
	uniform float flipEnvMap;
	uniform mat3 envMapRotation;
	#ifdef ENVMAP_TYPE_CUBE
		uniform samplerCube envMap;
	#else
		uniform sampler2D envMap;
	#endif
	
#endif`,envmap_pars_fragment:`#ifdef USE_ENVMAP
	uniform float reflectivity;
	#if defined( USE_BUMPMAP ) || defined( USE_NORMALMAP ) || defined( PHONG ) || defined( LAMBERT )
		#define ENV_WORLDPOS
	#endif
	#ifdef ENV_WORLDPOS
		varying vec3 vWorldPosition;
		uniform float refractionRatio;
	#else
		varying vec3 vReflect;
	#endif
#endif`,envmap_pars_vertex:`#ifdef USE_ENVMAP
	#if defined( USE_BUMPMAP ) || defined( USE_NORMALMAP ) || defined( PHONG ) || defined( LAMBERT )
		#define ENV_WORLDPOS
	#endif
	#ifdef ENV_WORLDPOS
		
		varying vec3 vWorldPosition;
	#else
		varying vec3 vReflect;
		uniform float refractionRatio;
	#endif
#endif`,envmap_physical_pars_fragment:`#ifdef USE_ENVMAP
	vec3 getIBLIrradiance( const in vec3 normal ) {
		#ifdef ENVMAP_TYPE_CUBE_UV
			vec3 worldNormal = inverseTransformDirection( normal, viewMatrix );
			vec4 envMapColor = textureCubeUV( envMap, envMapRotation * worldNormal, 1.0 );
			return PI * envMapColor.rgb * envMapIntensity;
		#else
			return vec3( 0.0 );
		#endif
	}
	vec3 getIBLRadiance( const in vec3 viewDir, const in vec3 normal, const in float roughness ) {
		#ifdef ENVMAP_TYPE_CUBE_UV
			vec3 reflectVec = reflect( - viewDir, normal );
			reflectVec = normalize( mix( reflectVec, normal, roughness * roughness) );
			reflectVec = inverseTransformDirection( reflectVec, viewMatrix );
			vec4 envMapColor = textureCubeUV( envMap, envMapRotation * reflectVec, roughness );
			return envMapColor.rgb * envMapIntensity;
		#else
			return vec3( 0.0 );
		#endif
	}
	#ifdef USE_ANISOTROPY
		vec3 getIBLAnisotropyRadiance( const in vec3 viewDir, const in vec3 normal, const in float roughness, const in vec3 bitangent, const in float anisotropy ) {
			#ifdef ENVMAP_TYPE_CUBE_UV
				vec3 bentNormal = cross( bitangent, viewDir );
				bentNormal = normalize( cross( bentNormal, bitangent ) );
				bentNormal = normalize( mix( bentNormal, normal, pow2( pow2( 1.0 - anisotropy * ( 1.0 - roughness ) ) ) ) );
				return getIBLRadiance( viewDir, bentNormal, roughness );
			#else
				return vec3( 0.0 );
			#endif
		}
	#endif
#endif`,envmap_vertex:`#ifdef USE_ENVMAP
	#ifdef ENV_WORLDPOS
		vWorldPosition = worldPosition.xyz;
	#else
		vec3 cameraToVertex;
		if ( isOrthographic ) {
			cameraToVertex = normalize( vec3( - viewMatrix[ 0 ][ 2 ], - viewMatrix[ 1 ][ 2 ], - viewMatrix[ 2 ][ 2 ] ) );
		} else {
			cameraToVertex = normalize( worldPosition.xyz - cameraPosition );
		}
		vec3 worldNormal = inverseTransformDirection( transformedNormal, viewMatrix );
		#ifdef ENVMAP_MODE_REFLECTION
			vReflect = reflect( cameraToVertex, worldNormal );
		#else
			vReflect = refract( cameraToVertex, worldNormal, refractionRatio );
		#endif
	#endif
#endif`,fog_vertex:`#ifdef USE_FOG
	vFogDepth = - mvPosition.z;
#endif`,fog_pars_vertex:`#ifdef USE_FOG
	varying float vFogDepth;
#endif`,fog_fragment:`#ifdef USE_FOG
	#ifdef FOG_EXP2
		float fogFactor = 1.0 - exp( - fogDensity * fogDensity * vFogDepth * vFogDepth );
	#else
		float fogFactor = smoothstep( fogNear, fogFar, vFogDepth );
	#endif
	gl_FragColor.rgb = mix( gl_FragColor.rgb, fogColor, fogFactor );
#endif`,fog_pars_fragment:`#ifdef USE_FOG
	uniform vec3 fogColor;
	varying float vFogDepth;
	#ifdef FOG_EXP2
		uniform float fogDensity;
	#else
		uniform float fogNear;
		uniform float fogFar;
	#endif
#endif`,gradientmap_pars_fragment:`#ifdef USE_GRADIENTMAP
	uniform sampler2D gradientMap;
#endif
vec3 getGradientIrradiance( vec3 normal, vec3 lightDirection ) {
	float dotNL = dot( normal, lightDirection );
	vec2 coord = vec2( dotNL * 0.5 + 0.5, 0.0 );
	#ifdef USE_GRADIENTMAP
		return vec3( texture2D( gradientMap, coord ).r );
	#else
		vec2 fw = fwidth( coord ) * 0.5;
		return mix( vec3( 0.7 ), vec3( 1.0 ), smoothstep( 0.7 - fw.x, 0.7 + fw.x, coord.x ) );
	#endif
}`,lightmap_pars_fragment:`#ifdef USE_LIGHTMAP
	uniform sampler2D lightMap;
	uniform float lightMapIntensity;
#endif`,lights_lambert_fragment:`LambertMaterial material;
material.diffuseColor = diffuseColor.rgb;
material.specularStrength = specularStrength;`,lights_lambert_pars_fragment:`varying vec3 vViewPosition;
struct LambertMaterial {
	vec3 diffuseColor;
	float specularStrength;
};
void RE_Direct_Lambert( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in LambertMaterial material, inout ReflectedLight reflectedLight ) {
	float dotNL = saturate( dot( geometryNormal, directLight.direction ) );
	vec3 irradiance = dotNL * directLight.color;
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
void RE_IndirectDiffuse_Lambert( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in LambertMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
#define RE_Direct				RE_Direct_Lambert
#define RE_IndirectDiffuse		RE_IndirectDiffuse_Lambert`,lights_pars_begin:`uniform bool receiveShadow;
uniform vec3 ambientLightColor;
#if defined( USE_LIGHT_PROBES )
	uniform vec3 lightProbe[ 9 ];
#endif
vec3 shGetIrradianceAt( in vec3 normal, in vec3 shCoefficients[ 9 ] ) {
	float x = normal.x, y = normal.y, z = normal.z;
	vec3 result = shCoefficients[ 0 ] * 0.886227;
	result += shCoefficients[ 1 ] * 2.0 * 0.511664 * y;
	result += shCoefficients[ 2 ] * 2.0 * 0.511664 * z;
	result += shCoefficients[ 3 ] * 2.0 * 0.511664 * x;
	result += shCoefficients[ 4 ] * 2.0 * 0.429043 * x * y;
	result += shCoefficients[ 5 ] * 2.0 * 0.429043 * y * z;
	result += shCoefficients[ 6 ] * ( 0.743125 * z * z - 0.247708 );
	result += shCoefficients[ 7 ] * 2.0 * 0.429043 * x * z;
	result += shCoefficients[ 8 ] * 0.429043 * ( x * x - y * y );
	return result;
}
vec3 getLightProbeIrradiance( const in vec3 lightProbe[ 9 ], const in vec3 normal ) {
	vec3 worldNormal = inverseTransformDirection( normal, viewMatrix );
	vec3 irradiance = shGetIrradianceAt( worldNormal, lightProbe );
	return irradiance;
}
vec3 getAmbientLightIrradiance( const in vec3 ambientLightColor ) {
	vec3 irradiance = ambientLightColor;
	return irradiance;
}
float getDistanceAttenuation( const in float lightDistance, const in float cutoffDistance, const in float decayExponent ) {
	float distanceFalloff = 1.0 / max( pow( lightDistance, decayExponent ), 0.01 );
	if ( cutoffDistance > 0.0 ) {
		distanceFalloff *= pow2( saturate( 1.0 - pow4( lightDistance / cutoffDistance ) ) );
	}
	return distanceFalloff;
}
float getSpotAttenuation( const in float coneCosine, const in float penumbraCosine, const in float angleCosine ) {
	return smoothstep( coneCosine, penumbraCosine, angleCosine );
}
#if NUM_DIR_LIGHTS > 0
	struct DirectionalLight {
		vec3 direction;
		vec3 color;
	};
	uniform DirectionalLight directionalLights[ NUM_DIR_LIGHTS ];
	void getDirectionalLightInfo( const in DirectionalLight directionalLight, out IncidentLight light ) {
		light.color = directionalLight.color;
		light.direction = directionalLight.direction;
		light.visible = true;
	}
#endif
#if NUM_POINT_LIGHTS > 0
	struct PointLight {
		vec3 position;
		vec3 color;
		float distance;
		float decay;
	};
	uniform PointLight pointLights[ NUM_POINT_LIGHTS ];
	void getPointLightInfo( const in PointLight pointLight, const in vec3 geometryPosition, out IncidentLight light ) {
		vec3 lVector = pointLight.position - geometryPosition;
		light.direction = normalize( lVector );
		float lightDistance = length( lVector );
		light.color = pointLight.color;
		light.color *= getDistanceAttenuation( lightDistance, pointLight.distance, pointLight.decay );
		light.visible = ( light.color != vec3( 0.0 ) );
	}
#endif
#if NUM_SPOT_LIGHTS > 0
	struct SpotLight {
		vec3 position;
		vec3 direction;
		vec3 color;
		float distance;
		float decay;
		float coneCos;
		float penumbraCos;
	};
	uniform SpotLight spotLights[ NUM_SPOT_LIGHTS ];
	void getSpotLightInfo( const in SpotLight spotLight, const in vec3 geometryPosition, out IncidentLight light ) {
		vec3 lVector = spotLight.position - geometryPosition;
		light.direction = normalize( lVector );
		float angleCos = dot( light.direction, spotLight.direction );
		float spotAttenuation = getSpotAttenuation( spotLight.coneCos, spotLight.penumbraCos, angleCos );
		if ( spotAttenuation > 0.0 ) {
			float lightDistance = length( lVector );
			light.color = spotLight.color * spotAttenuation;
			light.color *= getDistanceAttenuation( lightDistance, spotLight.distance, spotLight.decay );
			light.visible = ( light.color != vec3( 0.0 ) );
		} else {
			light.color = vec3( 0.0 );
			light.visible = false;
		}
	}
#endif
#if NUM_RECT_AREA_LIGHTS > 0
	struct RectAreaLight {
		vec3 color;
		vec3 position;
		vec3 halfWidth;
		vec3 halfHeight;
	};
	uniform sampler2D ltc_1;	uniform sampler2D ltc_2;
	uniform RectAreaLight rectAreaLights[ NUM_RECT_AREA_LIGHTS ];
#endif
#if NUM_HEMI_LIGHTS > 0
	struct HemisphereLight {
		vec3 direction;
		vec3 skyColor;
		vec3 groundColor;
	};
	uniform HemisphereLight hemisphereLights[ NUM_HEMI_LIGHTS ];
	vec3 getHemisphereLightIrradiance( const in HemisphereLight hemiLight, const in vec3 normal ) {
		float dotNL = dot( normal, hemiLight.direction );
		float hemiDiffuseWeight = 0.5 * dotNL + 0.5;
		vec3 irradiance = mix( hemiLight.groundColor, hemiLight.skyColor, hemiDiffuseWeight );
		return irradiance;
	}
#endif`,lights_toon_fragment:`ToonMaterial material;
material.diffuseColor = diffuseColor.rgb;`,lights_toon_pars_fragment:`varying vec3 vViewPosition;
struct ToonMaterial {
	vec3 diffuseColor;
};
void RE_Direct_Toon( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in ToonMaterial material, inout ReflectedLight reflectedLight ) {
	vec3 irradiance = getGradientIrradiance( geometryNormal, directLight.direction ) * directLight.color;
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
void RE_IndirectDiffuse_Toon( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in ToonMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
#define RE_Direct				RE_Direct_Toon
#define RE_IndirectDiffuse		RE_IndirectDiffuse_Toon`,lights_phong_fragment:`BlinnPhongMaterial material;
material.diffuseColor = diffuseColor.rgb;
material.specularColor = specular;
material.specularShininess = shininess;
material.specularStrength = specularStrength;`,lights_phong_pars_fragment:`varying vec3 vViewPosition;
struct BlinnPhongMaterial {
	vec3 diffuseColor;
	vec3 specularColor;
	float specularShininess;
	float specularStrength;
};
void RE_Direct_BlinnPhong( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in BlinnPhongMaterial material, inout ReflectedLight reflectedLight ) {
	float dotNL = saturate( dot( geometryNormal, directLight.direction ) );
	vec3 irradiance = dotNL * directLight.color;
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
	reflectedLight.directSpecular += irradiance * BRDF_BlinnPhong( directLight.direction, geometryViewDir, geometryNormal, material.specularColor, material.specularShininess ) * material.specularStrength;
}
void RE_IndirectDiffuse_BlinnPhong( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in BlinnPhongMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
#define RE_Direct				RE_Direct_BlinnPhong
#define RE_IndirectDiffuse		RE_IndirectDiffuse_BlinnPhong`,lights_physical_fragment:`PhysicalMaterial material;
material.diffuseColor = diffuseColor.rgb * ( 1.0 - metalnessFactor );
vec3 dxy = max( abs( dFdx( nonPerturbedNormal ) ), abs( dFdy( nonPerturbedNormal ) ) );
float geometryRoughness = max( max( dxy.x, dxy.y ), dxy.z );
material.roughness = max( roughnessFactor, 0.0525 );material.roughness += geometryRoughness;
material.roughness = min( material.roughness, 1.0 );
#ifdef IOR
	material.ior = ior;
	#ifdef USE_SPECULAR
		float specularIntensityFactor = specularIntensity;
		vec3 specularColorFactor = specularColor;
		#ifdef USE_SPECULAR_COLORMAP
			specularColorFactor *= texture2D( specularColorMap, vSpecularColorMapUv ).rgb;
		#endif
		#ifdef USE_SPECULAR_INTENSITYMAP
			specularIntensityFactor *= texture2D( specularIntensityMap, vSpecularIntensityMapUv ).a;
		#endif
		material.specularF90 = mix( specularIntensityFactor, 1.0, metalnessFactor );
	#else
		float specularIntensityFactor = 1.0;
		vec3 specularColorFactor = vec3( 1.0 );
		material.specularF90 = 1.0;
	#endif
	material.specularColor = mix( min( pow2( ( material.ior - 1.0 ) / ( material.ior + 1.0 ) ) * specularColorFactor, vec3( 1.0 ) ) * specularIntensityFactor, diffuseColor.rgb, metalnessFactor );
#else
	material.specularColor = mix( vec3( 0.04 ), diffuseColor.rgb, metalnessFactor );
	material.specularF90 = 1.0;
#endif
#ifdef USE_CLEARCOAT
	material.clearcoat = clearcoat;
	material.clearcoatRoughness = clearcoatRoughness;
	material.clearcoatF0 = vec3( 0.04 );
	material.clearcoatF90 = 1.0;
	#ifdef USE_CLEARCOATMAP
		material.clearcoat *= texture2D( clearcoatMap, vClearcoatMapUv ).x;
	#endif
	#ifdef USE_CLEARCOAT_ROUGHNESSMAP
		material.clearcoatRoughness *= texture2D( clearcoatRoughnessMap, vClearcoatRoughnessMapUv ).y;
	#endif
	material.clearcoat = saturate( material.clearcoat );	material.clearcoatRoughness = max( material.clearcoatRoughness, 0.0525 );
	material.clearcoatRoughness += geometryRoughness;
	material.clearcoatRoughness = min( material.clearcoatRoughness, 1.0 );
#endif
#ifdef USE_DISPERSION
	material.dispersion = dispersion;
#endif
#ifdef USE_IRIDESCENCE
	material.iridescence = iridescence;
	material.iridescenceIOR = iridescenceIOR;
	#ifdef USE_IRIDESCENCEMAP
		material.iridescence *= texture2D( iridescenceMap, vIridescenceMapUv ).r;
	#endif
	#ifdef USE_IRIDESCENCE_THICKNESSMAP
		material.iridescenceThickness = (iridescenceThicknessMaximum - iridescenceThicknessMinimum) * texture2D( iridescenceThicknessMap, vIridescenceThicknessMapUv ).g + iridescenceThicknessMinimum;
	#else
		material.iridescenceThickness = iridescenceThicknessMaximum;
	#endif
#endif
#ifdef USE_SHEEN
	material.sheenColor = sheenColor;
	#ifdef USE_SHEEN_COLORMAP
		material.sheenColor *= texture2D( sheenColorMap, vSheenColorMapUv ).rgb;
	#endif
	material.sheenRoughness = clamp( sheenRoughness, 0.07, 1.0 );
	#ifdef USE_SHEEN_ROUGHNESSMAP
		material.sheenRoughness *= texture2D( sheenRoughnessMap, vSheenRoughnessMapUv ).a;
	#endif
#endif
#ifdef USE_ANISOTROPY
	#ifdef USE_ANISOTROPYMAP
		mat2 anisotropyMat = mat2( anisotropyVector.x, anisotropyVector.y, - anisotropyVector.y, anisotropyVector.x );
		vec3 anisotropyPolar = texture2D( anisotropyMap, vAnisotropyMapUv ).rgb;
		vec2 anisotropyV = anisotropyMat * normalize( 2.0 * anisotropyPolar.rg - vec2( 1.0 ) ) * anisotropyPolar.b;
	#else
		vec2 anisotropyV = anisotropyVector;
	#endif
	material.anisotropy = length( anisotropyV );
	if( material.anisotropy == 0.0 ) {
		anisotropyV = vec2( 1.0, 0.0 );
	} else {
		anisotropyV /= material.anisotropy;
		material.anisotropy = saturate( material.anisotropy );
	}
	material.alphaT = mix( pow2( material.roughness ), 1.0, pow2( material.anisotropy ) );
	material.anisotropyT = tbn[ 0 ] * anisotropyV.x + tbn[ 1 ] * anisotropyV.y;
	material.anisotropyB = tbn[ 1 ] * anisotropyV.x - tbn[ 0 ] * anisotropyV.y;
#endif`,lights_physical_pars_fragment:`struct PhysicalMaterial {
	vec3 diffuseColor;
	float roughness;
	vec3 specularColor;
	float specularF90;
	float dispersion;
	#ifdef USE_CLEARCOAT
		float clearcoat;
		float clearcoatRoughness;
		vec3 clearcoatF0;
		float clearcoatF90;
	#endif
	#ifdef USE_IRIDESCENCE
		float iridescence;
		float iridescenceIOR;
		float iridescenceThickness;
		vec3 iridescenceFresnel;
		vec3 iridescenceF0;
	#endif
	#ifdef USE_SHEEN
		vec3 sheenColor;
		float sheenRoughness;
	#endif
	#ifdef IOR
		float ior;
	#endif
	#ifdef USE_TRANSMISSION
		float transmission;
		float transmissionAlpha;
		float thickness;
		float attenuationDistance;
		vec3 attenuationColor;
	#endif
	#ifdef USE_ANISOTROPY
		float anisotropy;
		float alphaT;
		vec3 anisotropyT;
		vec3 anisotropyB;
	#endif
};
vec3 clearcoatSpecularDirect = vec3( 0.0 );
vec3 clearcoatSpecularIndirect = vec3( 0.0 );
vec3 sheenSpecularDirect = vec3( 0.0 );
vec3 sheenSpecularIndirect = vec3(0.0 );
vec3 Schlick_to_F0( const in vec3 f, const in float f90, const in float dotVH ) {
    float x = clamp( 1.0 - dotVH, 0.0, 1.0 );
    float x2 = x * x;
    float x5 = clamp( x * x2 * x2, 0.0, 0.9999 );
    return ( f - vec3( f90 ) * x5 ) / ( 1.0 - x5 );
}
float V_GGX_SmithCorrelated( const in float alpha, const in float dotNL, const in float dotNV ) {
	float a2 = pow2( alpha );
	float gv = dotNL * sqrt( a2 + ( 1.0 - a2 ) * pow2( dotNV ) );
	float gl = dotNV * sqrt( a2 + ( 1.0 - a2 ) * pow2( dotNL ) );
	return 0.5 / max( gv + gl, EPSILON );
}
float D_GGX( const in float alpha, const in float dotNH ) {
	float a2 = pow2( alpha );
	float denom = pow2( dotNH ) * ( a2 - 1.0 ) + 1.0;
	return RECIPROCAL_PI * a2 / pow2( denom );
}
#ifdef USE_ANISOTROPY
	float V_GGX_SmithCorrelated_Anisotropic( const in float alphaT, const in float alphaB, const in float dotTV, const in float dotBV, const in float dotTL, const in float dotBL, const in float dotNV, const in float dotNL ) {
		float gv = dotNL * length( vec3( alphaT * dotTV, alphaB * dotBV, dotNV ) );
		float gl = dotNV * length( vec3( alphaT * dotTL, alphaB * dotBL, dotNL ) );
		float v = 0.5 / ( gv + gl );
		return saturate(v);
	}
	float D_GGX_Anisotropic( const in float alphaT, const in float alphaB, const in float dotNH, const in float dotTH, const in float dotBH ) {
		float a2 = alphaT * alphaB;
		highp vec3 v = vec3( alphaB * dotTH, alphaT * dotBH, a2 * dotNH );
		highp float v2 = dot( v, v );
		float w2 = a2 / v2;
		return RECIPROCAL_PI * a2 * pow2 ( w2 );
	}
#endif
#ifdef USE_CLEARCOAT
	vec3 BRDF_GGX_Clearcoat( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in PhysicalMaterial material) {
		vec3 f0 = material.clearcoatF0;
		float f90 = material.clearcoatF90;
		float roughness = material.clearcoatRoughness;
		float alpha = pow2( roughness );
		vec3 halfDir = normalize( lightDir + viewDir );
		float dotNL = saturate( dot( normal, lightDir ) );
		float dotNV = saturate( dot( normal, viewDir ) );
		float dotNH = saturate( dot( normal, halfDir ) );
		float dotVH = saturate( dot( viewDir, halfDir ) );
		vec3 F = F_Schlick( f0, f90, dotVH );
		float V = V_GGX_SmithCorrelated( alpha, dotNL, dotNV );
		float D = D_GGX( alpha, dotNH );
		return F * ( V * D );
	}
#endif
vec3 BRDF_GGX( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in PhysicalMaterial material ) {
	vec3 f0 = material.specularColor;
	float f90 = material.specularF90;
	float roughness = material.roughness;
	float alpha = pow2( roughness );
	vec3 halfDir = normalize( lightDir + viewDir );
	float dotNL = saturate( dot( normal, lightDir ) );
	float dotNV = saturate( dot( normal, viewDir ) );
	float dotNH = saturate( dot( normal, halfDir ) );
	float dotVH = saturate( dot( viewDir, halfDir ) );
	vec3 F = F_Schlick( f0, f90, dotVH );
	#ifdef USE_IRIDESCENCE
		F = mix( F, material.iridescenceFresnel, material.iridescence );
	#endif
	#ifdef USE_ANISOTROPY
		float dotTL = dot( material.anisotropyT, lightDir );
		float dotTV = dot( material.anisotropyT, viewDir );
		float dotTH = dot( material.anisotropyT, halfDir );
		float dotBL = dot( material.anisotropyB, lightDir );
		float dotBV = dot( material.anisotropyB, viewDir );
		float dotBH = dot( material.anisotropyB, halfDir );
		float V = V_GGX_SmithCorrelated_Anisotropic( material.alphaT, alpha, dotTV, dotBV, dotTL, dotBL, dotNV, dotNL );
		float D = D_GGX_Anisotropic( material.alphaT, alpha, dotNH, dotTH, dotBH );
	#else
		float V = V_GGX_SmithCorrelated( alpha, dotNL, dotNV );
		float D = D_GGX( alpha, dotNH );
	#endif
	return F * ( V * D );
}
vec2 LTC_Uv( const in vec3 N, const in vec3 V, const in float roughness ) {
	const float LUT_SIZE = 64.0;
	const float LUT_SCALE = ( LUT_SIZE - 1.0 ) / LUT_SIZE;
	const float LUT_BIAS = 0.5 / LUT_SIZE;
	float dotNV = saturate( dot( N, V ) );
	vec2 uv = vec2( roughness, sqrt( 1.0 - dotNV ) );
	uv = uv * LUT_SCALE + LUT_BIAS;
	return uv;
}
float LTC_ClippedSphereFormFactor( const in vec3 f ) {
	float l = length( f );
	return max( ( l * l + f.z ) / ( l + 1.0 ), 0.0 );
}
vec3 LTC_EdgeVectorFormFactor( const in vec3 v1, const in vec3 v2 ) {
	float x = dot( v1, v2 );
	float y = abs( x );
	float a = 0.8543985 + ( 0.4965155 + 0.0145206 * y ) * y;
	float b = 3.4175940 + ( 4.1616724 + y ) * y;
	float v = a / b;
	float theta_sintheta = ( x > 0.0 ) ? v : 0.5 * inversesqrt( max( 1.0 - x * x, 1e-7 ) ) - v;
	return cross( v1, v2 ) * theta_sintheta;
}
vec3 LTC_Evaluate( const in vec3 N, const in vec3 V, const in vec3 P, const in mat3 mInv, const in vec3 rectCoords[ 4 ] ) {
	vec3 v1 = rectCoords[ 1 ] - rectCoords[ 0 ];
	vec3 v2 = rectCoords[ 3 ] - rectCoords[ 0 ];
	vec3 lightNormal = cross( v1, v2 );
	if( dot( lightNormal, P - rectCoords[ 0 ] ) < 0.0 ) return vec3( 0.0 );
	vec3 T1, T2;
	T1 = normalize( V - N * dot( V, N ) );
	T2 = - cross( N, T1 );
	mat3 mat = mInv * transposeMat3( mat3( T1, T2, N ) );
	vec3 coords[ 4 ];
	coords[ 0 ] = mat * ( rectCoords[ 0 ] - P );
	coords[ 1 ] = mat * ( rectCoords[ 1 ] - P );
	coords[ 2 ] = mat * ( rectCoords[ 2 ] - P );
	coords[ 3 ] = mat * ( rectCoords[ 3 ] - P );
	coords[ 0 ] = normalize( coords[ 0 ] );
	coords[ 1 ] = normalize( coords[ 1 ] );
	coords[ 2 ] = normalize( coords[ 2 ] );
	coords[ 3 ] = normalize( coords[ 3 ] );
	vec3 vectorFormFactor = vec3( 0.0 );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 0 ], coords[ 1 ] );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 1 ], coords[ 2 ] );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 2 ], coords[ 3 ] );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 3 ], coords[ 0 ] );
	float result = LTC_ClippedSphereFormFactor( vectorFormFactor );
	return vec3( result );
}
#if defined( USE_SHEEN )
float D_Charlie( float roughness, float dotNH ) {
	float alpha = pow2( roughness );
	float invAlpha = 1.0 / alpha;
	float cos2h = dotNH * dotNH;
	float sin2h = max( 1.0 - cos2h, 0.0078125 );
	return ( 2.0 + invAlpha ) * pow( sin2h, invAlpha * 0.5 ) / ( 2.0 * PI );
}
float V_Neubelt( float dotNV, float dotNL ) {
	return saturate( 1.0 / ( 4.0 * ( dotNL + dotNV - dotNL * dotNV ) ) );
}
vec3 BRDF_Sheen( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, vec3 sheenColor, const in float sheenRoughness ) {
	vec3 halfDir = normalize( lightDir + viewDir );
	float dotNL = saturate( dot( normal, lightDir ) );
	float dotNV = saturate( dot( normal, viewDir ) );
	float dotNH = saturate( dot( normal, halfDir ) );
	float D = D_Charlie( sheenRoughness, dotNH );
	float V = V_Neubelt( dotNV, dotNL );
	return sheenColor * ( D * V );
}
#endif
float IBLSheenBRDF( const in vec3 normal, const in vec3 viewDir, const in float roughness ) {
	float dotNV = saturate( dot( normal, viewDir ) );
	float r2 = roughness * roughness;
	float a = roughness < 0.25 ? -339.2 * r2 + 161.4 * roughness - 25.9 : -8.48 * r2 + 14.3 * roughness - 9.95;
	float b = roughness < 0.25 ? 44.0 * r2 - 23.7 * roughness + 3.26 : 1.97 * r2 - 3.27 * roughness + 0.72;
	float DG = exp( a * dotNV + b ) + ( roughness < 0.25 ? 0.0 : 0.1 * ( roughness - 0.25 ) );
	return saturate( DG * RECIPROCAL_PI );
}
vec2 DFGApprox( const in vec3 normal, const in vec3 viewDir, const in float roughness ) {
	float dotNV = saturate( dot( normal, viewDir ) );
	const vec4 c0 = vec4( - 1, - 0.0275, - 0.572, 0.022 );
	const vec4 c1 = vec4( 1, 0.0425, 1.04, - 0.04 );
	vec4 r = roughness * c0 + c1;
	float a004 = min( r.x * r.x, exp2( - 9.28 * dotNV ) ) * r.x + r.y;
	vec2 fab = vec2( - 1.04, 1.04 ) * a004 + r.zw;
	return fab;
}
vec3 EnvironmentBRDF( const in vec3 normal, const in vec3 viewDir, const in vec3 specularColor, const in float specularF90, const in float roughness ) {
	vec2 fab = DFGApprox( normal, viewDir, roughness );
	return specularColor * fab.x + specularF90 * fab.y;
}
#ifdef USE_IRIDESCENCE
void computeMultiscatteringIridescence( const in vec3 normal, const in vec3 viewDir, const in vec3 specularColor, const in float specularF90, const in float iridescence, const in vec3 iridescenceF0, const in float roughness, inout vec3 singleScatter, inout vec3 multiScatter ) {
#else
void computeMultiscattering( const in vec3 normal, const in vec3 viewDir, const in vec3 specularColor, const in float specularF90, const in float roughness, inout vec3 singleScatter, inout vec3 multiScatter ) {
#endif
	vec2 fab = DFGApprox( normal, viewDir, roughness );
	#ifdef USE_IRIDESCENCE
		vec3 Fr = mix( specularColor, iridescenceF0, iridescence );
	#else
		vec3 Fr = specularColor;
	#endif
	vec3 FssEss = Fr * fab.x + specularF90 * fab.y;
	float Ess = fab.x + fab.y;
	float Ems = 1.0 - Ess;
	vec3 Favg = Fr + ( 1.0 - Fr ) * 0.047619;	vec3 Fms = FssEss * Favg / ( 1.0 - Ems * Favg );
	singleScatter += FssEss;
	multiScatter += Fms * Ems;
}
#if NUM_RECT_AREA_LIGHTS > 0
	void RE_Direct_RectArea_Physical( const in RectAreaLight rectAreaLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight ) {
		vec3 normal = geometryNormal;
		vec3 viewDir = geometryViewDir;
		vec3 position = geometryPosition;
		vec3 lightPos = rectAreaLight.position;
		vec3 halfWidth = rectAreaLight.halfWidth;
		vec3 halfHeight = rectAreaLight.halfHeight;
		vec3 lightColor = rectAreaLight.color;
		float roughness = material.roughness;
		vec3 rectCoords[ 4 ];
		rectCoords[ 0 ] = lightPos + halfWidth - halfHeight;		rectCoords[ 1 ] = lightPos - halfWidth - halfHeight;
		rectCoords[ 2 ] = lightPos - halfWidth + halfHeight;
		rectCoords[ 3 ] = lightPos + halfWidth + halfHeight;
		vec2 uv = LTC_Uv( normal, viewDir, roughness );
		vec4 t1 = texture2D( ltc_1, uv );
		vec4 t2 = texture2D( ltc_2, uv );
		mat3 mInv = mat3(
			vec3( t1.x, 0, t1.y ),
			vec3(    0, 1,    0 ),
			vec3( t1.z, 0, t1.w )
		);
		vec3 fresnel = ( material.specularColor * t2.x + ( vec3( 1.0 ) - material.specularColor ) * t2.y );
		reflectedLight.directSpecular += lightColor * fresnel * LTC_Evaluate( normal, viewDir, position, mInv, rectCoords );
		reflectedLight.directDiffuse += lightColor * material.diffuseColor * LTC_Evaluate( normal, viewDir, position, mat3( 1.0 ), rectCoords );
	}
#endif
void RE_Direct_Physical( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight ) {
	float dotNL = saturate( dot( geometryNormal, directLight.direction ) );
	vec3 irradiance = dotNL * directLight.color;
	#ifdef USE_CLEARCOAT
		float dotNLcc = saturate( dot( geometryClearcoatNormal, directLight.direction ) );
		vec3 ccIrradiance = dotNLcc * directLight.color;
		clearcoatSpecularDirect += ccIrradiance * BRDF_GGX_Clearcoat( directLight.direction, geometryViewDir, geometryClearcoatNormal, material );
	#endif
	#ifdef USE_SHEEN
		sheenSpecularDirect += irradiance * BRDF_Sheen( directLight.direction, geometryViewDir, geometryNormal, material.sheenColor, material.sheenRoughness );
	#endif
	reflectedLight.directSpecular += irradiance * BRDF_GGX( directLight.direction, geometryViewDir, geometryNormal, material );
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
void RE_IndirectDiffuse_Physical( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
void RE_IndirectSpecular_Physical( const in vec3 radiance, const in vec3 irradiance, const in vec3 clearcoatRadiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight) {
	#ifdef USE_CLEARCOAT
		clearcoatSpecularIndirect += clearcoatRadiance * EnvironmentBRDF( geometryClearcoatNormal, geometryViewDir, material.clearcoatF0, material.clearcoatF90, material.clearcoatRoughness );
	#endif
	#ifdef USE_SHEEN
		sheenSpecularIndirect += irradiance * material.sheenColor * IBLSheenBRDF( geometryNormal, geometryViewDir, material.sheenRoughness );
	#endif
	vec3 singleScattering = vec3( 0.0 );
	vec3 multiScattering = vec3( 0.0 );
	vec3 cosineWeightedIrradiance = irradiance * RECIPROCAL_PI;
	#ifdef USE_IRIDESCENCE
		computeMultiscatteringIridescence( geometryNormal, geometryViewDir, material.specularColor, material.specularF90, material.iridescence, material.iridescenceFresnel, material.roughness, singleScattering, multiScattering );
	#else
		computeMultiscattering( geometryNormal, geometryViewDir, material.specularColor, material.specularF90, material.roughness, singleScattering, multiScattering );
	#endif
	vec3 totalScattering = singleScattering + multiScattering;
	vec3 diffuse = material.diffuseColor * ( 1.0 - max( max( totalScattering.r, totalScattering.g ), totalScattering.b ) );
	reflectedLight.indirectSpecular += radiance * singleScattering;
	reflectedLight.indirectSpecular += multiScattering * cosineWeightedIrradiance;
	reflectedLight.indirectDiffuse += diffuse * cosineWeightedIrradiance;
}
#define RE_Direct				RE_Direct_Physical
#define RE_Direct_RectArea		RE_Direct_RectArea_Physical
#define RE_IndirectDiffuse		RE_IndirectDiffuse_Physical
#define RE_IndirectSpecular		RE_IndirectSpecular_Physical
float computeSpecularOcclusion( const in float dotNV, const in float ambientOcclusion, const in float roughness ) {
	return saturate( pow( dotNV + ambientOcclusion, exp2( - 16.0 * roughness - 1.0 ) ) - 1.0 + ambientOcclusion );
}`,lights_fragment_begin:`
vec3 geometryPosition = - vViewPosition;
vec3 geometryNormal = normal;
vec3 geometryViewDir = ( isOrthographic ) ? vec3( 0, 0, 1 ) : normalize( vViewPosition );
vec3 geometryClearcoatNormal = vec3( 0.0 );
#ifdef USE_CLEARCOAT
	geometryClearcoatNormal = clearcoatNormal;
#endif
#ifdef USE_IRIDESCENCE
	float dotNVi = saturate( dot( normal, geometryViewDir ) );
	if ( material.iridescenceThickness == 0.0 ) {
		material.iridescence = 0.0;
	} else {
		material.iridescence = saturate( material.iridescence );
	}
	if ( material.iridescence > 0.0 ) {
		material.iridescenceFresnel = evalIridescence( 1.0, material.iridescenceIOR, dotNVi, material.iridescenceThickness, material.specularColor );
		material.iridescenceF0 = Schlick_to_F0( material.iridescenceFresnel, 1.0, dotNVi );
	}
#endif
IncidentLight directLight;
#if ( NUM_POINT_LIGHTS > 0 ) && defined( RE_Direct )
	PointLight pointLight;
	#if defined( USE_SHADOWMAP ) && NUM_POINT_LIGHT_SHADOWS > 0
	PointLightShadow pointLightShadow;
	#endif
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_POINT_LIGHTS; i ++ ) {
		pointLight = pointLights[ i ];
		getPointLightInfo( pointLight, geometryPosition, directLight );
		#if defined( USE_SHADOWMAP ) && ( UNROLLED_LOOP_INDEX < NUM_POINT_LIGHT_SHADOWS )
		pointLightShadow = pointLightShadows[ i ];
		directLight.color *= ( directLight.visible && receiveShadow ) ? getPointShadow( pointShadowMap[ i ], pointLightShadow.shadowMapSize, pointLightShadow.shadowIntensity, pointLightShadow.shadowBias, pointLightShadow.shadowRadius, vPointShadowCoord[ i ], pointLightShadow.shadowCameraNear, pointLightShadow.shadowCameraFar ) : 1.0;
		#endif
		RE_Direct( directLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if ( NUM_SPOT_LIGHTS > 0 ) && defined( RE_Direct )
	SpotLight spotLight;
	vec4 spotColor;
	vec3 spotLightCoord;
	bool inSpotLightMap;
	#if defined( USE_SHADOWMAP ) && NUM_SPOT_LIGHT_SHADOWS > 0
	SpotLightShadow spotLightShadow;
	#endif
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_SPOT_LIGHTS; i ++ ) {
		spotLight = spotLights[ i ];
		getSpotLightInfo( spotLight, geometryPosition, directLight );
		#if ( UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS_WITH_MAPS )
		#define SPOT_LIGHT_MAP_INDEX UNROLLED_LOOP_INDEX
		#elif ( UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS )
		#define SPOT_LIGHT_MAP_INDEX NUM_SPOT_LIGHT_MAPS
		#else
		#define SPOT_LIGHT_MAP_INDEX ( UNROLLED_LOOP_INDEX - NUM_SPOT_LIGHT_SHADOWS + NUM_SPOT_LIGHT_SHADOWS_WITH_MAPS )
		#endif
		#if ( SPOT_LIGHT_MAP_INDEX < NUM_SPOT_LIGHT_MAPS )
			spotLightCoord = vSpotLightCoord[ i ].xyz / vSpotLightCoord[ i ].w;
			inSpotLightMap = all( lessThan( abs( spotLightCoord * 2. - 1. ), vec3( 1.0 ) ) );
			spotColor = texture2D( spotLightMap[ SPOT_LIGHT_MAP_INDEX ], spotLightCoord.xy );
			directLight.color = inSpotLightMap ? directLight.color * spotColor.rgb : directLight.color;
		#endif
		#undef SPOT_LIGHT_MAP_INDEX
		#if defined( USE_SHADOWMAP ) && ( UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS )
		spotLightShadow = spotLightShadows[ i ];
		directLight.color *= ( directLight.visible && receiveShadow ) ? getShadow( spotShadowMap[ i ], spotLightShadow.shadowMapSize, spotLightShadow.shadowIntensity, spotLightShadow.shadowBias, spotLightShadow.shadowRadius, vSpotLightCoord[ i ] ) : 1.0;
		#endif
		RE_Direct( directLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if ( NUM_DIR_LIGHTS > 0 ) && defined( RE_Direct )
	DirectionalLight directionalLight;
	#if defined( USE_SHADOWMAP ) && NUM_DIR_LIGHT_SHADOWS > 0
	DirectionalLightShadow directionalLightShadow;
	#endif
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_DIR_LIGHTS; i ++ ) {
		directionalLight = directionalLights[ i ];
		getDirectionalLightInfo( directionalLight, directLight );
		#if defined( USE_SHADOWMAP ) && ( UNROLLED_LOOP_INDEX < NUM_DIR_LIGHT_SHADOWS )
		directionalLightShadow = directionalLightShadows[ i ];
		directLight.color *= ( directLight.visible && receiveShadow ) ? getShadow( directionalShadowMap[ i ], directionalLightShadow.shadowMapSize, directionalLightShadow.shadowIntensity, directionalLightShadow.shadowBias, directionalLightShadow.shadowRadius, vDirectionalShadowCoord[ i ] ) : 1.0;
		#endif
		RE_Direct( directLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if ( NUM_RECT_AREA_LIGHTS > 0 ) && defined( RE_Direct_RectArea )
	RectAreaLight rectAreaLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_RECT_AREA_LIGHTS; i ++ ) {
		rectAreaLight = rectAreaLights[ i ];
		RE_Direct_RectArea( rectAreaLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if defined( RE_IndirectDiffuse )
	vec3 iblIrradiance = vec3( 0.0 );
	vec3 irradiance = getAmbientLightIrradiance( ambientLightColor );
	#if defined( USE_LIGHT_PROBES )
		irradiance += getLightProbeIrradiance( lightProbe, geometryNormal );
	#endif
	#if ( NUM_HEMI_LIGHTS > 0 )
		#pragma unroll_loop_start
		for ( int i = 0; i < NUM_HEMI_LIGHTS; i ++ ) {
			irradiance += getHemisphereLightIrradiance( hemisphereLights[ i ], geometryNormal );
		}
		#pragma unroll_loop_end
	#endif
#endif
#if defined( RE_IndirectSpecular )
	vec3 radiance = vec3( 0.0 );
	vec3 clearcoatRadiance = vec3( 0.0 );
#endif`,lights_fragment_maps:`#if defined( RE_IndirectDiffuse )
	#ifdef USE_LIGHTMAP
		vec4 lightMapTexel = texture2D( lightMap, vLightMapUv );
		vec3 lightMapIrradiance = lightMapTexel.rgb * lightMapIntensity;
		irradiance += lightMapIrradiance;
	#endif
	#if defined( USE_ENVMAP ) && defined( STANDARD ) && defined( ENVMAP_TYPE_CUBE_UV )
		iblIrradiance += getIBLIrradiance( geometryNormal );
	#endif
#endif
#if defined( USE_ENVMAP ) && defined( RE_IndirectSpecular )
	#ifdef USE_ANISOTROPY
		radiance += getIBLAnisotropyRadiance( geometryViewDir, geometryNormal, material.roughness, material.anisotropyB, material.anisotropy );
	#else
		radiance += getIBLRadiance( geometryViewDir, geometryNormal, material.roughness );
	#endif
	#ifdef USE_CLEARCOAT
		clearcoatRadiance += getIBLRadiance( geometryViewDir, geometryClearcoatNormal, material.clearcoatRoughness );
	#endif
#endif`,lights_fragment_end:`#if defined( RE_IndirectDiffuse )
	RE_IndirectDiffuse( irradiance, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
#endif
#if defined( RE_IndirectSpecular )
	RE_IndirectSpecular( radiance, iblIrradiance, clearcoatRadiance, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
#endif`,logdepthbuf_fragment:`#if defined( USE_LOGDEPTHBUF )
	gl_FragDepth = vIsPerspective == 0.0 ? gl_FragCoord.z : log2( vFragDepth ) * logDepthBufFC * 0.5;
#endif`,logdepthbuf_pars_fragment:`#if defined( USE_LOGDEPTHBUF )
	uniform float logDepthBufFC;
	varying float vFragDepth;
	varying float vIsPerspective;
#endif`,logdepthbuf_pars_vertex:`#ifdef USE_LOGDEPTHBUF
	varying float vFragDepth;
	varying float vIsPerspective;
#endif`,logdepthbuf_vertex:`#ifdef USE_LOGDEPTHBUF
	vFragDepth = 1.0 + gl_Position.w;
	vIsPerspective = float( isPerspectiveMatrix( projectionMatrix ) );
#endif`,map_fragment:`#ifdef USE_MAP
	vec4 sampledDiffuseColor = texture2D( map, vMapUv );
	#ifdef DECODE_VIDEO_TEXTURE
		sampledDiffuseColor = vec4( mix( pow( sampledDiffuseColor.rgb * 0.9478672986 + vec3( 0.0521327014 ), vec3( 2.4 ) ), sampledDiffuseColor.rgb * 0.0773993808, vec3( lessThanEqual( sampledDiffuseColor.rgb, vec3( 0.04045 ) ) ) ), sampledDiffuseColor.w );
	
	#endif
	diffuseColor *= sampledDiffuseColor;
#endif`,map_pars_fragment:`#ifdef USE_MAP
	uniform sampler2D map;
#endif`,map_particle_fragment:`#if defined( USE_MAP ) || defined( USE_ALPHAMAP )
	#if defined( USE_POINTS_UV )
		vec2 uv = vUv;
	#else
		vec2 uv = ( uvTransform * vec3( gl_PointCoord.x, 1.0 - gl_PointCoord.y, 1 ) ).xy;
	#endif
#endif
#ifdef USE_MAP
	diffuseColor *= texture2D( map, uv );
#endif
#ifdef USE_ALPHAMAP
	diffuseColor.a *= texture2D( alphaMap, uv ).g;
#endif`,map_particle_pars_fragment:`#if defined( USE_POINTS_UV )
	varying vec2 vUv;
#else
	#if defined( USE_MAP ) || defined( USE_ALPHAMAP )
		uniform mat3 uvTransform;
	#endif
#endif
#ifdef USE_MAP
	uniform sampler2D map;
#endif
#ifdef USE_ALPHAMAP
	uniform sampler2D alphaMap;
#endif`,metalnessmap_fragment:`float metalnessFactor = metalness;
#ifdef USE_METALNESSMAP
	vec4 texelMetalness = texture2D( metalnessMap, vMetalnessMapUv );
	metalnessFactor *= texelMetalness.b;
#endif`,metalnessmap_pars_fragment:`#ifdef USE_METALNESSMAP
	uniform sampler2D metalnessMap;
#endif`,morphinstance_vertex:`#ifdef USE_INSTANCING_MORPH
	float morphTargetInfluences[ MORPHTARGETS_COUNT ];
	float morphTargetBaseInfluence = texelFetch( morphTexture, ivec2( 0, gl_InstanceID ), 0 ).r;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		morphTargetInfluences[i] =  texelFetch( morphTexture, ivec2( i + 1, gl_InstanceID ), 0 ).r;
	}
#endif`,morphcolor_vertex:`#if defined( USE_MORPHCOLORS )
	vColor *= morphTargetBaseInfluence;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		#if defined( USE_COLOR_ALPHA )
			if ( morphTargetInfluences[ i ] != 0.0 ) vColor += getMorph( gl_VertexID, i, 2 ) * morphTargetInfluences[ i ];
		#elif defined( USE_COLOR )
			if ( morphTargetInfluences[ i ] != 0.0 ) vColor += getMorph( gl_VertexID, i, 2 ).rgb * morphTargetInfluences[ i ];
		#endif
	}
#endif`,morphnormal_vertex:`#ifdef USE_MORPHNORMALS
	objectNormal *= morphTargetBaseInfluence;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		if ( morphTargetInfluences[ i ] != 0.0 ) objectNormal += getMorph( gl_VertexID, i, 1 ).xyz * morphTargetInfluences[ i ];
	}
#endif`,morphtarget_pars_vertex:`#ifdef USE_MORPHTARGETS
	#ifndef USE_INSTANCING_MORPH
		uniform float morphTargetBaseInfluence;
		uniform float morphTargetInfluences[ MORPHTARGETS_COUNT ];
	#endif
	uniform sampler2DArray morphTargetsTexture;
	uniform ivec2 morphTargetsTextureSize;
	vec4 getMorph( const in int vertexIndex, const in int morphTargetIndex, const in int offset ) {
		int texelIndex = vertexIndex * MORPHTARGETS_TEXTURE_STRIDE + offset;
		int y = texelIndex / morphTargetsTextureSize.x;
		int x = texelIndex - y * morphTargetsTextureSize.x;
		ivec3 morphUV = ivec3( x, y, morphTargetIndex );
		return texelFetch( morphTargetsTexture, morphUV, 0 );
	}
#endif`,morphtarget_vertex:`#ifdef USE_MORPHTARGETS
	transformed *= morphTargetBaseInfluence;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		if ( morphTargetInfluences[ i ] != 0.0 ) transformed += getMorph( gl_VertexID, i, 0 ).xyz * morphTargetInfluences[ i ];
	}
#endif`,normal_fragment_begin:`float faceDirection = gl_FrontFacing ? 1.0 : - 1.0;
#ifdef FLAT_SHADED
	vec3 fdx = dFdx( vViewPosition );
	vec3 fdy = dFdy( vViewPosition );
	vec3 normal = normalize( cross( fdx, fdy ) );
#else
	vec3 normal = normalize( vNormal );
	#ifdef DOUBLE_SIDED
		normal *= faceDirection;
	#endif
#endif
#if defined( USE_NORMALMAP_TANGENTSPACE ) || defined( USE_CLEARCOAT_NORMALMAP ) || defined( USE_ANISOTROPY )
	#ifdef USE_TANGENT
		mat3 tbn = mat3( normalize( vTangent ), normalize( vBitangent ), normal );
	#else
		mat3 tbn = getTangentFrame( - vViewPosition, normal,
		#if defined( USE_NORMALMAP )
			vNormalMapUv
		#elif defined( USE_CLEARCOAT_NORMALMAP )
			vClearcoatNormalMapUv
		#else
			vUv
		#endif
		);
	#endif
	#if defined( DOUBLE_SIDED ) && ! defined( FLAT_SHADED )
		tbn[0] *= faceDirection;
		tbn[1] *= faceDirection;
	#endif
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	#ifdef USE_TANGENT
		mat3 tbn2 = mat3( normalize( vTangent ), normalize( vBitangent ), normal );
	#else
		mat3 tbn2 = getTangentFrame( - vViewPosition, normal, vClearcoatNormalMapUv );
	#endif
	#if defined( DOUBLE_SIDED ) && ! defined( FLAT_SHADED )
		tbn2[0] *= faceDirection;
		tbn2[1] *= faceDirection;
	#endif
#endif
vec3 nonPerturbedNormal = normal;`,normal_fragment_maps:`#ifdef USE_NORMALMAP_OBJECTSPACE
	normal = texture2D( normalMap, vNormalMapUv ).xyz * 2.0 - 1.0;
	#ifdef FLIP_SIDED
		normal = - normal;
	#endif
	#ifdef DOUBLE_SIDED
		normal = normal * faceDirection;
	#endif
	normal = normalize( normalMatrix * normal );
#elif defined( USE_NORMALMAP_TANGENTSPACE )
	vec3 mapN = texture2D( normalMap, vNormalMapUv ).xyz * 2.0 - 1.0;
	mapN.xy *= normalScale;
	normal = normalize( tbn * mapN );
#elif defined( USE_BUMPMAP )
	normal = perturbNormalArb( - vViewPosition, normal, dHdxy_fwd(), faceDirection );
#endif`,normal_pars_fragment:`#ifndef FLAT_SHADED
	varying vec3 vNormal;
	#ifdef USE_TANGENT
		varying vec3 vTangent;
		varying vec3 vBitangent;
	#endif
#endif`,normal_pars_vertex:`#ifndef FLAT_SHADED
	varying vec3 vNormal;
	#ifdef USE_TANGENT
		varying vec3 vTangent;
		varying vec3 vBitangent;
	#endif
#endif`,normal_vertex:`#ifndef FLAT_SHADED
	vNormal = normalize( transformedNormal );
	#ifdef USE_TANGENT
		vTangent = normalize( transformedTangent );
		vBitangent = normalize( cross( vNormal, vTangent ) * tangent.w );
	#endif
#endif`,normalmap_pars_fragment:`#ifdef USE_NORMALMAP
	uniform sampler2D normalMap;
	uniform vec2 normalScale;
#endif
#ifdef USE_NORMALMAP_OBJECTSPACE
	uniform mat3 normalMatrix;
#endif
#if ! defined ( USE_TANGENT ) && ( defined ( USE_NORMALMAP_TANGENTSPACE ) || defined ( USE_CLEARCOAT_NORMALMAP ) || defined( USE_ANISOTROPY ) )
	mat3 getTangentFrame( vec3 eye_pos, vec3 surf_norm, vec2 uv ) {
		vec3 q0 = dFdx( eye_pos.xyz );
		vec3 q1 = dFdy( eye_pos.xyz );
		vec2 st0 = dFdx( uv.st );
		vec2 st1 = dFdy( uv.st );
		vec3 N = surf_norm;
		vec3 q1perp = cross( q1, N );
		vec3 q0perp = cross( N, q0 );
		vec3 T = q1perp * st0.x + q0perp * st1.x;
		vec3 B = q1perp * st0.y + q0perp * st1.y;
		float det = max( dot( T, T ), dot( B, B ) );
		float scale = ( det == 0.0 ) ? 0.0 : inversesqrt( det );
		return mat3( T * scale, B * scale, N );
	}
#endif`,clearcoat_normal_fragment_begin:`#ifdef USE_CLEARCOAT
	vec3 clearcoatNormal = nonPerturbedNormal;
#endif`,clearcoat_normal_fragment_maps:`#ifdef USE_CLEARCOAT_NORMALMAP
	vec3 clearcoatMapN = texture2D( clearcoatNormalMap, vClearcoatNormalMapUv ).xyz * 2.0 - 1.0;
	clearcoatMapN.xy *= clearcoatNormalScale;
	clearcoatNormal = normalize( tbn2 * clearcoatMapN );
#endif`,clearcoat_pars_fragment:`#ifdef USE_CLEARCOATMAP
	uniform sampler2D clearcoatMap;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	uniform sampler2D clearcoatNormalMap;
	uniform vec2 clearcoatNormalScale;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	uniform sampler2D clearcoatRoughnessMap;
#endif`,iridescence_pars_fragment:`#ifdef USE_IRIDESCENCEMAP
	uniform sampler2D iridescenceMap;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	uniform sampler2D iridescenceThicknessMap;
#endif`,opaque_fragment:`#ifdef OPAQUE
diffuseColor.a = 1.0;
#endif
#ifdef USE_TRANSMISSION
diffuseColor.a *= material.transmissionAlpha;
#endif
gl_FragColor = vec4( outgoingLight, diffuseColor.a );`,packing:`vec3 packNormalToRGB( const in vec3 normal ) {
	return normalize( normal ) * 0.5 + 0.5;
}
vec3 unpackRGBToNormal( const in vec3 rgb ) {
	return 2.0 * rgb.xyz - 1.0;
}
const float PackUpscale = 256. / 255.;const float UnpackDownscale = 255. / 256.;const float ShiftRight8 = 1. / 256.;
const float Inv255 = 1. / 255.;
const vec4 PackFactors = vec4( 1.0, 256.0, 256.0 * 256.0, 256.0 * 256.0 * 256.0 );
const vec2 UnpackFactors2 = vec2( UnpackDownscale, 1.0 / PackFactors.g );
const vec3 UnpackFactors3 = vec3( UnpackDownscale / PackFactors.rg, 1.0 / PackFactors.b );
const vec4 UnpackFactors4 = vec4( UnpackDownscale / PackFactors.rgb, 1.0 / PackFactors.a );
vec4 packDepthToRGBA( const in float v ) {
	if( v <= 0.0 )
		return vec4( 0., 0., 0., 0. );
	if( v >= 1.0 )
		return vec4( 1., 1., 1., 1. );
	float vuf;
	float af = modf( v * PackFactors.a, vuf );
	float bf = modf( vuf * ShiftRight8, vuf );
	float gf = modf( vuf * ShiftRight8, vuf );
	return vec4( vuf * Inv255, gf * PackUpscale, bf * PackUpscale, af );
}
vec3 packDepthToRGB( const in float v ) {
	if( v <= 0.0 )
		return vec3( 0., 0., 0. );
	if( v >= 1.0 )
		return vec3( 1., 1., 1. );
	float vuf;
	float bf = modf( v * PackFactors.b, vuf );
	float gf = modf( vuf * ShiftRight8, vuf );
	return vec3( vuf * Inv255, gf * PackUpscale, bf );
}
vec2 packDepthToRG( const in float v ) {
	if( v <= 0.0 )
		return vec2( 0., 0. );
	if( v >= 1.0 )
		return vec2( 1., 1. );
	float vuf;
	float gf = modf( v * 256., vuf );
	return vec2( vuf * Inv255, gf );
}
float unpackRGBAToDepth( const in vec4 v ) {
	return dot( v, UnpackFactors4 );
}
float unpackRGBToDepth( const in vec3 v ) {
	return dot( v, UnpackFactors3 );
}
float unpackRGToDepth( const in vec2 v ) {
	return v.r * UnpackFactors2.r + v.g * UnpackFactors2.g;
}
vec4 pack2HalfToRGBA( const in vec2 v ) {
	vec4 r = vec4( v.x, fract( v.x * 255.0 ), v.y, fract( v.y * 255.0 ) );
	return vec4( r.x - r.y / 255.0, r.y, r.z - r.w / 255.0, r.w );
}
vec2 unpackRGBATo2Half( const in vec4 v ) {
	return vec2( v.x + ( v.y / 255.0 ), v.z + ( v.w / 255.0 ) );
}
float viewZToOrthographicDepth( const in float viewZ, const in float near, const in float far ) {
	return ( viewZ + near ) / ( near - far );
}
float orthographicDepthToViewZ( const in float depth, const in float near, const in float far ) {
	return depth * ( near - far ) - near;
}
float viewZToPerspectiveDepth( const in float viewZ, const in float near, const in float far ) {
	return ( ( near + viewZ ) * far ) / ( ( far - near ) * viewZ );
}
float perspectiveDepthToViewZ( const in float depth, const in float near, const in float far ) {
	return ( near * far ) / ( ( far - near ) * depth - far );
}`,premultiplied_alpha_fragment:`#ifdef PREMULTIPLIED_ALPHA
	gl_FragColor.rgb *= gl_FragColor.a;
#endif`,project_vertex:`vec4 mvPosition = vec4( transformed, 1.0 );
#ifdef USE_BATCHING
	mvPosition = batchingMatrix * mvPosition;
#endif
#ifdef USE_INSTANCING
	mvPosition = instanceMatrix * mvPosition;
#endif
mvPosition = modelViewMatrix * mvPosition;
gl_Position = projectionMatrix * mvPosition;`,dithering_fragment:`#ifdef DITHERING
	gl_FragColor.rgb = dithering( gl_FragColor.rgb );
#endif`,dithering_pars_fragment:`#ifdef DITHERING
	vec3 dithering( vec3 color ) {
		float grid_position = rand( gl_FragCoord.xy );
		vec3 dither_shift_RGB = vec3( 0.25 / 255.0, -0.25 / 255.0, 0.25 / 255.0 );
		dither_shift_RGB = mix( 2.0 * dither_shift_RGB, -2.0 * dither_shift_RGB, grid_position );
		return color + dither_shift_RGB;
	}
#endif`,roughnessmap_fragment:`float roughnessFactor = roughness;
#ifdef USE_ROUGHNESSMAP
	vec4 texelRoughness = texture2D( roughnessMap, vRoughnessMapUv );
	roughnessFactor *= texelRoughness.g;
#endif`,roughnessmap_pars_fragment:`#ifdef USE_ROUGHNESSMAP
	uniform sampler2D roughnessMap;
#endif`,shadowmap_pars_fragment:`#if NUM_SPOT_LIGHT_COORDS > 0
	varying vec4 vSpotLightCoord[ NUM_SPOT_LIGHT_COORDS ];
#endif
#if NUM_SPOT_LIGHT_MAPS > 0
	uniform sampler2D spotLightMap[ NUM_SPOT_LIGHT_MAPS ];
#endif
#ifdef USE_SHADOWMAP
	#if NUM_DIR_LIGHT_SHADOWS > 0
		uniform sampler2D directionalShadowMap[ NUM_DIR_LIGHT_SHADOWS ];
		varying vec4 vDirectionalShadowCoord[ NUM_DIR_LIGHT_SHADOWS ];
		struct DirectionalLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform DirectionalLightShadow directionalLightShadows[ NUM_DIR_LIGHT_SHADOWS ];
	#endif
	#if NUM_SPOT_LIGHT_SHADOWS > 0
		uniform sampler2D spotShadowMap[ NUM_SPOT_LIGHT_SHADOWS ];
		struct SpotLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform SpotLightShadow spotLightShadows[ NUM_SPOT_LIGHT_SHADOWS ];
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
		uniform sampler2D pointShadowMap[ NUM_POINT_LIGHT_SHADOWS ];
		varying vec4 vPointShadowCoord[ NUM_POINT_LIGHT_SHADOWS ];
		struct PointLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
			float shadowCameraNear;
			float shadowCameraFar;
		};
		uniform PointLightShadow pointLightShadows[ NUM_POINT_LIGHT_SHADOWS ];
	#endif
	float texture2DCompare( sampler2D depths, vec2 uv, float compare ) {
		return step( compare, unpackRGBAToDepth( texture2D( depths, uv ) ) );
	}
	vec2 texture2DDistribution( sampler2D shadow, vec2 uv ) {
		return unpackRGBATo2Half( texture2D( shadow, uv ) );
	}
	float VSMShadow (sampler2D shadow, vec2 uv, float compare ){
		float occlusion = 1.0;
		vec2 distribution = texture2DDistribution( shadow, uv );
		float hard_shadow = step( compare , distribution.x );
		if (hard_shadow != 1.0 ) {
			float distance = compare - distribution.x ;
			float variance = max( 0.00000, distribution.y * distribution.y );
			float softness_probability = variance / (variance + distance * distance );			softness_probability = clamp( ( softness_probability - 0.3 ) / ( 0.95 - 0.3 ), 0.0, 1.0 );			occlusion = clamp( max( hard_shadow, softness_probability ), 0.0, 1.0 );
		}
		return occlusion;
	}
	float getShadow( sampler2D shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord ) {
		float shadow = 1.0;
		shadowCoord.xyz /= shadowCoord.w;
		shadowCoord.z += shadowBias;
		bool inFrustum = shadowCoord.x >= 0.0 && shadowCoord.x <= 1.0 && shadowCoord.y >= 0.0 && shadowCoord.y <= 1.0;
		bool frustumTest = inFrustum && shadowCoord.z <= 1.0;
		if ( frustumTest ) {
		#if defined( SHADOWMAP_TYPE_PCF )
			vec2 texelSize = vec2( 1.0 ) / shadowMapSize;
			float dx0 = - texelSize.x * shadowRadius;
			float dy0 = - texelSize.y * shadowRadius;
			float dx1 = + texelSize.x * shadowRadius;
			float dy1 = + texelSize.y * shadowRadius;
			float dx2 = dx0 / 2.0;
			float dy2 = dy0 / 2.0;
			float dx3 = dx1 / 2.0;
			float dy3 = dy1 / 2.0;
			shadow = (
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx0, dy0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( 0.0, dy0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx1, dy0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx2, dy2 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( 0.0, dy2 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx3, dy2 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx0, 0.0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx2, 0.0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy, shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx3, 0.0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx1, 0.0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx2, dy3 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( 0.0, dy3 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx3, dy3 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx0, dy1 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( 0.0, dy1 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, shadowCoord.xy + vec2( dx1, dy1 ), shadowCoord.z )
			) * ( 1.0 / 17.0 );
		#elif defined( SHADOWMAP_TYPE_PCF_SOFT )
			vec2 texelSize = vec2( 1.0 ) / shadowMapSize;
			float dx = texelSize.x;
			float dy = texelSize.y;
			vec2 uv = shadowCoord.xy;
			vec2 f = fract( uv * shadowMapSize + 0.5 );
			uv -= f * texelSize;
			shadow = (
				texture2DCompare( shadowMap, uv, shadowCoord.z ) +
				texture2DCompare( shadowMap, uv + vec2( dx, 0.0 ), shadowCoord.z ) +
				texture2DCompare( shadowMap, uv + vec2( 0.0, dy ), shadowCoord.z ) +
				texture2DCompare( shadowMap, uv + texelSize, shadowCoord.z ) +
				mix( texture2DCompare( shadowMap, uv + vec2( -dx, 0.0 ), shadowCoord.z ),
					 texture2DCompare( shadowMap, uv + vec2( 2.0 * dx, 0.0 ), shadowCoord.z ),
					 f.x ) +
				mix( texture2DCompare( shadowMap, uv + vec2( -dx, dy ), shadowCoord.z ),
					 texture2DCompare( shadowMap, uv + vec2( 2.0 * dx, dy ), shadowCoord.z ),
					 f.x ) +
				mix( texture2DCompare( shadowMap, uv + vec2( 0.0, -dy ), shadowCoord.z ),
					 texture2DCompare( shadowMap, uv + vec2( 0.0, 2.0 * dy ), shadowCoord.z ),
					 f.y ) +
				mix( texture2DCompare( shadowMap, uv + vec2( dx, -dy ), shadowCoord.z ),
					 texture2DCompare( shadowMap, uv + vec2( dx, 2.0 * dy ), shadowCoord.z ),
					 f.y ) +
				mix( mix( texture2DCompare( shadowMap, uv + vec2( -dx, -dy ), shadowCoord.z ),
						  texture2DCompare( shadowMap, uv + vec2( 2.0 * dx, -dy ), shadowCoord.z ),
						  f.x ),
					 mix( texture2DCompare( shadowMap, uv + vec2( -dx, 2.0 * dy ), shadowCoord.z ),
						  texture2DCompare( shadowMap, uv + vec2( 2.0 * dx, 2.0 * dy ), shadowCoord.z ),
						  f.x ),
					 f.y )
			) * ( 1.0 / 9.0 );
		#elif defined( SHADOWMAP_TYPE_VSM )
			shadow = VSMShadow( shadowMap, shadowCoord.xy, shadowCoord.z );
		#else
			shadow = texture2DCompare( shadowMap, shadowCoord.xy, shadowCoord.z );
		#endif
		}
		return mix( 1.0, shadow, shadowIntensity );
	}
	vec2 cubeToUV( vec3 v, float texelSizeY ) {
		vec3 absV = abs( v );
		float scaleToCube = 1.0 / max( absV.x, max( absV.y, absV.z ) );
		absV *= scaleToCube;
		v *= scaleToCube * ( 1.0 - 2.0 * texelSizeY );
		vec2 planar = v.xy;
		float almostATexel = 1.5 * texelSizeY;
		float almostOne = 1.0 - almostATexel;
		if ( absV.z >= almostOne ) {
			if ( v.z > 0.0 )
				planar.x = 4.0 - v.x;
		} else if ( absV.x >= almostOne ) {
			float signX = sign( v.x );
			planar.x = v.z * signX + 2.0 * signX;
		} else if ( absV.y >= almostOne ) {
			float signY = sign( v.y );
			planar.x = v.x + 2.0 * signY + 2.0;
			planar.y = v.z * signY - 2.0;
		}
		return vec2( 0.125, 0.25 ) * planar + vec2( 0.375, 0.75 );
	}
	float getPointShadow( sampler2D shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord, float shadowCameraNear, float shadowCameraFar ) {
		float shadow = 1.0;
		vec3 lightToPosition = shadowCoord.xyz;
		
		float lightToPositionLength = length( lightToPosition );
		if ( lightToPositionLength - shadowCameraFar <= 0.0 && lightToPositionLength - shadowCameraNear >= 0.0 ) {
			float dp = ( lightToPositionLength - shadowCameraNear ) / ( shadowCameraFar - shadowCameraNear );			dp += shadowBias;
			vec3 bd3D = normalize( lightToPosition );
			vec2 texelSize = vec2( 1.0 ) / ( shadowMapSize * vec2( 4.0, 2.0 ) );
			#if defined( SHADOWMAP_TYPE_PCF ) || defined( SHADOWMAP_TYPE_PCF_SOFT ) || defined( SHADOWMAP_TYPE_VSM )
				vec2 offset = vec2( - 1, 1 ) * shadowRadius * texelSize.y;
				shadow = (
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.xyy, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.yyy, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.xyx, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.yyx, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.xxy, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.yxy, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.xxx, texelSize.y ), dp ) +
					texture2DCompare( shadowMap, cubeToUV( bd3D + offset.yxx, texelSize.y ), dp )
				) * ( 1.0 / 9.0 );
			#else
				shadow = texture2DCompare( shadowMap, cubeToUV( bd3D, texelSize.y ), dp );
			#endif
		}
		return mix( 1.0, shadow, shadowIntensity );
	}
#endif`,shadowmap_pars_vertex:`#if NUM_SPOT_LIGHT_COORDS > 0
	uniform mat4 spotLightMatrix[ NUM_SPOT_LIGHT_COORDS ];
	varying vec4 vSpotLightCoord[ NUM_SPOT_LIGHT_COORDS ];
#endif
#ifdef USE_SHADOWMAP
	#if NUM_DIR_LIGHT_SHADOWS > 0
		uniform mat4 directionalShadowMatrix[ NUM_DIR_LIGHT_SHADOWS ];
		varying vec4 vDirectionalShadowCoord[ NUM_DIR_LIGHT_SHADOWS ];
		struct DirectionalLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform DirectionalLightShadow directionalLightShadows[ NUM_DIR_LIGHT_SHADOWS ];
	#endif
	#if NUM_SPOT_LIGHT_SHADOWS > 0
		struct SpotLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform SpotLightShadow spotLightShadows[ NUM_SPOT_LIGHT_SHADOWS ];
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
		uniform mat4 pointShadowMatrix[ NUM_POINT_LIGHT_SHADOWS ];
		varying vec4 vPointShadowCoord[ NUM_POINT_LIGHT_SHADOWS ];
		struct PointLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
			float shadowCameraNear;
			float shadowCameraFar;
		};
		uniform PointLightShadow pointLightShadows[ NUM_POINT_LIGHT_SHADOWS ];
	#endif
#endif`,shadowmap_vertex:`#if ( defined( USE_SHADOWMAP ) && ( NUM_DIR_LIGHT_SHADOWS > 0 || NUM_POINT_LIGHT_SHADOWS > 0 ) ) || ( NUM_SPOT_LIGHT_COORDS > 0 )
	vec3 shadowWorldNormal = inverseTransformDirection( transformedNormal, viewMatrix );
	vec4 shadowWorldPosition;
#endif
#if defined( USE_SHADOWMAP )
	#if NUM_DIR_LIGHT_SHADOWS > 0
		#pragma unroll_loop_start
		for ( int i = 0; i < NUM_DIR_LIGHT_SHADOWS; i ++ ) {
			shadowWorldPosition = worldPosition + vec4( shadowWorldNormal * directionalLightShadows[ i ].shadowNormalBias, 0 );
			vDirectionalShadowCoord[ i ] = directionalShadowMatrix[ i ] * shadowWorldPosition;
		}
		#pragma unroll_loop_end
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
		#pragma unroll_loop_start
		for ( int i = 0; i < NUM_POINT_LIGHT_SHADOWS; i ++ ) {
			shadowWorldPosition = worldPosition + vec4( shadowWorldNormal * pointLightShadows[ i ].shadowNormalBias, 0 );
			vPointShadowCoord[ i ] = pointShadowMatrix[ i ] * shadowWorldPosition;
		}
		#pragma unroll_loop_end
	#endif
#endif
#if NUM_SPOT_LIGHT_COORDS > 0
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_SPOT_LIGHT_COORDS; i ++ ) {
		shadowWorldPosition = worldPosition;
		#if ( defined( USE_SHADOWMAP ) && UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS )
			shadowWorldPosition.xyz += shadowWorldNormal * spotLightShadows[ i ].shadowNormalBias;
		#endif
		vSpotLightCoord[ i ] = spotLightMatrix[ i ] * shadowWorldPosition;
	}
	#pragma unroll_loop_end
#endif`,shadowmask_pars_fragment:`float getShadowMask() {
	float shadow = 1.0;
	#ifdef USE_SHADOWMAP
	#if NUM_DIR_LIGHT_SHADOWS > 0
	DirectionalLightShadow directionalLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_DIR_LIGHT_SHADOWS; i ++ ) {
		directionalLight = directionalLightShadows[ i ];
		shadow *= receiveShadow ? getShadow( directionalShadowMap[ i ], directionalLight.shadowMapSize, directionalLight.shadowIntensity, directionalLight.shadowBias, directionalLight.shadowRadius, vDirectionalShadowCoord[ i ] ) : 1.0;
	}
	#pragma unroll_loop_end
	#endif
	#if NUM_SPOT_LIGHT_SHADOWS > 0
	SpotLightShadow spotLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_SPOT_LIGHT_SHADOWS; i ++ ) {
		spotLight = spotLightShadows[ i ];
		shadow *= receiveShadow ? getShadow( spotShadowMap[ i ], spotLight.shadowMapSize, spotLight.shadowIntensity, spotLight.shadowBias, spotLight.shadowRadius, vSpotLightCoord[ i ] ) : 1.0;
	}
	#pragma unroll_loop_end
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
	PointLightShadow pointLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_POINT_LIGHT_SHADOWS; i ++ ) {
		pointLight = pointLightShadows[ i ];
		shadow *= receiveShadow ? getPointShadow( pointShadowMap[ i ], pointLight.shadowMapSize, pointLight.shadowIntensity, pointLight.shadowBias, pointLight.shadowRadius, vPointShadowCoord[ i ], pointLight.shadowCameraNear, pointLight.shadowCameraFar ) : 1.0;
	}
	#pragma unroll_loop_end
	#endif
	#endif
	return shadow;
}`,skinbase_vertex:`#ifdef USE_SKINNING
	mat4 boneMatX = getBoneMatrix( skinIndex.x );
	mat4 boneMatY = getBoneMatrix( skinIndex.y );
	mat4 boneMatZ = getBoneMatrix( skinIndex.z );
	mat4 boneMatW = getBoneMatrix( skinIndex.w );
#endif`,skinning_pars_vertex:`#ifdef USE_SKINNING
	uniform mat4 bindMatrix;
	uniform mat4 bindMatrixInverse;
	uniform highp sampler2D boneTexture;
	mat4 getBoneMatrix( const in float i ) {
		int size = textureSize( boneTexture, 0 ).x;
		int j = int( i ) * 4;
		int x = j % size;
		int y = j / size;
		vec4 v1 = texelFetch( boneTexture, ivec2( x, y ), 0 );
		vec4 v2 = texelFetch( boneTexture, ivec2( x + 1, y ), 0 );
		vec4 v3 = texelFetch( boneTexture, ivec2( x + 2, y ), 0 );
		vec4 v4 = texelFetch( boneTexture, ivec2( x + 3, y ), 0 );
		return mat4( v1, v2, v3, v4 );
	}
#endif`,skinning_vertex:`#ifdef USE_SKINNING
	vec4 skinVertex = bindMatrix * vec4( transformed, 1.0 );
	vec4 skinned = vec4( 0.0 );
	skinned += boneMatX * skinVertex * skinWeight.x;
	skinned += boneMatY * skinVertex * skinWeight.y;
	skinned += boneMatZ * skinVertex * skinWeight.z;
	skinned += boneMatW * skinVertex * skinWeight.w;
	transformed = ( bindMatrixInverse * skinned ).xyz;
#endif`,skinnormal_vertex:`#ifdef USE_SKINNING
	mat4 skinMatrix = mat4( 0.0 );
	skinMatrix += skinWeight.x * boneMatX;
	skinMatrix += skinWeight.y * boneMatY;
	skinMatrix += skinWeight.z * boneMatZ;
	skinMatrix += skinWeight.w * boneMatW;
	skinMatrix = bindMatrixInverse * skinMatrix * bindMatrix;
	objectNormal = vec4( skinMatrix * vec4( objectNormal, 0.0 ) ).xyz;
	#ifdef USE_TANGENT
		objectTangent = vec4( skinMatrix * vec4( objectTangent, 0.0 ) ).xyz;
	#endif
#endif`,specularmap_fragment:`float specularStrength;
#ifdef USE_SPECULARMAP
	vec4 texelSpecular = texture2D( specularMap, vSpecularMapUv );
	specularStrength = texelSpecular.r;
#else
	specularStrength = 1.0;
#endif`,specularmap_pars_fragment:`#ifdef USE_SPECULARMAP
	uniform sampler2D specularMap;
#endif`,tonemapping_fragment:`#if defined( TONE_MAPPING )
	gl_FragColor.rgb = toneMapping( gl_FragColor.rgb );
#endif`,tonemapping_pars_fragment:`#ifndef saturate
#define saturate( a ) clamp( a, 0.0, 1.0 )
#endif
uniform float toneMappingExposure;
vec3 LinearToneMapping( vec3 color ) {
	return saturate( toneMappingExposure * color );
}
vec3 ReinhardToneMapping( vec3 color ) {
	color *= toneMappingExposure;
	return saturate( color / ( vec3( 1.0 ) + color ) );
}
vec3 CineonToneMapping( vec3 color ) {
	color *= toneMappingExposure;
	color = max( vec3( 0.0 ), color - 0.004 );
	return pow( ( color * ( 6.2 * color + 0.5 ) ) / ( color * ( 6.2 * color + 1.7 ) + 0.06 ), vec3( 2.2 ) );
}
vec3 RRTAndODTFit( vec3 v ) {
	vec3 a = v * ( v + 0.0245786 ) - 0.000090537;
	vec3 b = v * ( 0.983729 * v + 0.4329510 ) + 0.238081;
	return a / b;
}
vec3 ACESFilmicToneMapping( vec3 color ) {
	const mat3 ACESInputMat = mat3(
		vec3( 0.59719, 0.07600, 0.02840 ),		vec3( 0.35458, 0.90834, 0.13383 ),
		vec3( 0.04823, 0.01566, 0.83777 )
	);
	const mat3 ACESOutputMat = mat3(
		vec3(  1.60475, -0.10208, -0.00327 ),		vec3( -0.53108,  1.10813, -0.07276 ),
		vec3( -0.07367, -0.00605,  1.07602 )
	);
	color *= toneMappingExposure / 0.6;
	color = ACESInputMat * color;
	color = RRTAndODTFit( color );
	color = ACESOutputMat * color;
	return saturate( color );
}
const mat3 LINEAR_REC2020_TO_LINEAR_SRGB = mat3(
	vec3( 1.6605, - 0.1246, - 0.0182 ),
	vec3( - 0.5876, 1.1329, - 0.1006 ),
	vec3( - 0.0728, - 0.0083, 1.1187 )
);
const mat3 LINEAR_SRGB_TO_LINEAR_REC2020 = mat3(
	vec3( 0.6274, 0.0691, 0.0164 ),
	vec3( 0.3293, 0.9195, 0.0880 ),
	vec3( 0.0433, 0.0113, 0.8956 )
);
vec3 agxDefaultContrastApprox( vec3 x ) {
	vec3 x2 = x * x;
	vec3 x4 = x2 * x2;
	return + 15.5 * x4 * x2
		- 40.14 * x4 * x
		+ 31.96 * x4
		- 6.868 * x2 * x
		+ 0.4298 * x2
		+ 0.1191 * x
		- 0.00232;
}
vec3 AgXToneMapping( vec3 color ) {
	const mat3 AgXInsetMatrix = mat3(
		vec3( 0.856627153315983, 0.137318972929847, 0.11189821299995 ),
		vec3( 0.0951212405381588, 0.761241990602591, 0.0767994186031903 ),
		vec3( 0.0482516061458583, 0.101439036467562, 0.811302368396859 )
	);
	const mat3 AgXOutsetMatrix = mat3(
		vec3( 1.1271005818144368, - 0.1413297634984383, - 0.14132976349843826 ),
		vec3( - 0.11060664309660323, 1.157823702216272, - 0.11060664309660294 ),
		vec3( - 0.016493938717834573, - 0.016493938717834257, 1.2519364065950405 )
	);
	const float AgxMinEv = - 12.47393;	const float AgxMaxEv = 4.026069;
	color *= toneMappingExposure;
	color = LINEAR_SRGB_TO_LINEAR_REC2020 * color;
	color = AgXInsetMatrix * color;
	color = max( color, 1e-10 );	color = log2( color );
	color = ( color - AgxMinEv ) / ( AgxMaxEv - AgxMinEv );
	color = clamp( color, 0.0, 1.0 );
	color = agxDefaultContrastApprox( color );
	color = AgXOutsetMatrix * color;
	color = pow( max( vec3( 0.0 ), color ), vec3( 2.2 ) );
	color = LINEAR_REC2020_TO_LINEAR_SRGB * color;
	color = clamp( color, 0.0, 1.0 );
	return color;
}
vec3 NeutralToneMapping( vec3 color ) {
	const float StartCompression = 0.8 - 0.04;
	const float Desaturation = 0.15;
	color *= toneMappingExposure;
	float x = min( color.r, min( color.g, color.b ) );
	float offset = x < 0.08 ? x - 6.25 * x * x : 0.04;
	color -= offset;
	float peak = max( color.r, max( color.g, color.b ) );
	if ( peak < StartCompression ) return color;
	float d = 1. - StartCompression;
	float newPeak = 1. - d * d / ( peak + d - StartCompression );
	color *= newPeak / peak;
	float g = 1. - 1. / ( Desaturation * ( peak - newPeak ) + 1. );
	return mix( color, vec3( newPeak ), g );
}
vec3 CustomToneMapping( vec3 color ) { return color; }`,transmission_fragment:`#ifdef USE_TRANSMISSION
	material.transmission = transmission;
	material.transmissionAlpha = 1.0;
	material.thickness = thickness;
	material.attenuationDistance = attenuationDistance;
	material.attenuationColor = attenuationColor;
	#ifdef USE_TRANSMISSIONMAP
		material.transmission *= texture2D( transmissionMap, vTransmissionMapUv ).r;
	#endif
	#ifdef USE_THICKNESSMAP
		material.thickness *= texture2D( thicknessMap, vThicknessMapUv ).g;
	#endif
	vec3 pos = vWorldPosition;
	vec3 v = normalize( cameraPosition - pos );
	vec3 n = inverseTransformDirection( normal, viewMatrix );
	vec4 transmitted = getIBLVolumeRefraction(
		n, v, material.roughness, material.diffuseColor, material.specularColor, material.specularF90,
		pos, modelMatrix, viewMatrix, projectionMatrix, material.dispersion, material.ior, material.thickness,
		material.attenuationColor, material.attenuationDistance );
	material.transmissionAlpha = mix( material.transmissionAlpha, transmitted.a, material.transmission );
	totalDiffuse = mix( totalDiffuse, transmitted.rgb, material.transmission );
#endif`,transmission_pars_fragment:`#ifdef USE_TRANSMISSION
	uniform float transmission;
	uniform float thickness;
	uniform float attenuationDistance;
	uniform vec3 attenuationColor;
	#ifdef USE_TRANSMISSIONMAP
		uniform sampler2D transmissionMap;
	#endif
	#ifdef USE_THICKNESSMAP
		uniform sampler2D thicknessMap;
	#endif
	uniform vec2 transmissionSamplerSize;
	uniform sampler2D transmissionSamplerMap;
	uniform mat4 modelMatrix;
	uniform mat4 projectionMatrix;
	varying vec3 vWorldPosition;
	float w0( float a ) {
		return ( 1.0 / 6.0 ) * ( a * ( a * ( - a + 3.0 ) - 3.0 ) + 1.0 );
	}
	float w1( float a ) {
		return ( 1.0 / 6.0 ) * ( a *  a * ( 3.0 * a - 6.0 ) + 4.0 );
	}
	float w2( float a ){
		return ( 1.0 / 6.0 ) * ( a * ( a * ( - 3.0 * a + 3.0 ) + 3.0 ) + 1.0 );
	}
	float w3( float a ) {
		return ( 1.0 / 6.0 ) * ( a * a * a );
	}
	float g0( float a ) {
		return w0( a ) + w1( a );
	}
	float g1( float a ) {
		return w2( a ) + w3( a );
	}
	float h0( float a ) {
		return - 1.0 + w1( a ) / ( w0( a ) + w1( a ) );
	}
	float h1( float a ) {
		return 1.0 + w3( a ) / ( w2( a ) + w3( a ) );
	}
	vec4 bicubic( sampler2D tex, vec2 uv, vec4 texelSize, float lod ) {
		uv = uv * texelSize.zw + 0.5;
		vec2 iuv = floor( uv );
		vec2 fuv = fract( uv );
		float g0x = g0( fuv.x );
		float g1x = g1( fuv.x );
		float h0x = h0( fuv.x );
		float h1x = h1( fuv.x );
		float h0y = h0( fuv.y );
		float h1y = h1( fuv.y );
		vec2 p0 = ( vec2( iuv.x + h0x, iuv.y + h0y ) - 0.5 ) * texelSize.xy;
		vec2 p1 = ( vec2( iuv.x + h1x, iuv.y + h0y ) - 0.5 ) * texelSize.xy;
		vec2 p2 = ( vec2( iuv.x + h0x, iuv.y + h1y ) - 0.5 ) * texelSize.xy;
		vec2 p3 = ( vec2( iuv.x + h1x, iuv.y + h1y ) - 0.5 ) * texelSize.xy;
		return g0( fuv.y ) * ( g0x * textureLod( tex, p0, lod ) + g1x * textureLod( tex, p1, lod ) ) +
			g1( fuv.y ) * ( g0x * textureLod( tex, p2, lod ) + g1x * textureLod( tex, p3, lod ) );
	}
	vec4 textureBicubic( sampler2D sampler, vec2 uv, float lod ) {
		vec2 fLodSize = vec2( textureSize( sampler, int( lod ) ) );
		vec2 cLodSize = vec2( textureSize( sampler, int( lod + 1.0 ) ) );
		vec2 fLodSizeInv = 1.0 / fLodSize;
		vec2 cLodSizeInv = 1.0 / cLodSize;
		vec4 fSample = bicubic( sampler, uv, vec4( fLodSizeInv, fLodSize ), floor( lod ) );
		vec4 cSample = bicubic( sampler, uv, vec4( cLodSizeInv, cLodSize ), ceil( lod ) );
		return mix( fSample, cSample, fract( lod ) );
	}
	vec3 getVolumeTransmissionRay( const in vec3 n, const in vec3 v, const in float thickness, const in float ior, const in mat4 modelMatrix ) {
		vec3 refractionVector = refract( - v, normalize( n ), 1.0 / ior );
		vec3 modelScale;
		modelScale.x = length( vec3( modelMatrix[ 0 ].xyz ) );
		modelScale.y = length( vec3( modelMatrix[ 1 ].xyz ) );
		modelScale.z = length( vec3( modelMatrix[ 2 ].xyz ) );
		return normalize( refractionVector ) * thickness * modelScale;
	}
	float applyIorToRoughness( const in float roughness, const in float ior ) {
		return roughness * clamp( ior * 2.0 - 2.0, 0.0, 1.0 );
	}
	vec4 getTransmissionSample( const in vec2 fragCoord, const in float roughness, const in float ior ) {
		float lod = log2( transmissionSamplerSize.x ) * applyIorToRoughness( roughness, ior );
		return textureBicubic( transmissionSamplerMap, fragCoord.xy, lod );
	}
	vec3 volumeAttenuation( const in float transmissionDistance, const in vec3 attenuationColor, const in float attenuationDistance ) {
		if ( isinf( attenuationDistance ) ) {
			return vec3( 1.0 );
		} else {
			vec3 attenuationCoefficient = -log( attenuationColor ) / attenuationDistance;
			vec3 transmittance = exp( - attenuationCoefficient * transmissionDistance );			return transmittance;
		}
	}
	vec4 getIBLVolumeRefraction( const in vec3 n, const in vec3 v, const in float roughness, const in vec3 diffuseColor,
		const in vec3 specularColor, const in float specularF90, const in vec3 position, const in mat4 modelMatrix,
		const in mat4 viewMatrix, const in mat4 projMatrix, const in float dispersion, const in float ior, const in float thickness,
		const in vec3 attenuationColor, const in float attenuationDistance ) {
		vec4 transmittedLight;
		vec3 transmittance;
		#ifdef USE_DISPERSION
			float halfSpread = ( ior - 1.0 ) * 0.025 * dispersion;
			vec3 iors = vec3( ior - halfSpread, ior, ior + halfSpread );
			for ( int i = 0; i < 3; i ++ ) {
				vec3 transmissionRay = getVolumeTransmissionRay( n, v, thickness, iors[ i ], modelMatrix );
				vec3 refractedRayExit = position + transmissionRay;
		
				vec4 ndcPos = projMatrix * viewMatrix * vec4( refractedRayExit, 1.0 );
				vec2 refractionCoords = ndcPos.xy / ndcPos.w;
				refractionCoords += 1.0;
				refractionCoords /= 2.0;
		
				vec4 transmissionSample = getTransmissionSample( refractionCoords, roughness, iors[ i ] );
				transmittedLight[ i ] = transmissionSample[ i ];
				transmittedLight.a += transmissionSample.a;
				transmittance[ i ] = diffuseColor[ i ] * volumeAttenuation( length( transmissionRay ), attenuationColor, attenuationDistance )[ i ];
			}
			transmittedLight.a /= 3.0;
		
		#else
		
			vec3 transmissionRay = getVolumeTransmissionRay( n, v, thickness, ior, modelMatrix );
			vec3 refractedRayExit = position + transmissionRay;
			vec4 ndcPos = projMatrix * viewMatrix * vec4( refractedRayExit, 1.0 );
			vec2 refractionCoords = ndcPos.xy / ndcPos.w;
			refractionCoords += 1.0;
			refractionCoords /= 2.0;
			transmittedLight = getTransmissionSample( refractionCoords, roughness, ior );
			transmittance = diffuseColor * volumeAttenuation( length( transmissionRay ), attenuationColor, attenuationDistance );
		
		#endif
		vec3 attenuatedColor = transmittance * transmittedLight.rgb;
		vec3 F = EnvironmentBRDF( n, v, specularColor, specularF90, roughness );
		float transmittanceFactor = ( transmittance.r + transmittance.g + transmittance.b ) / 3.0;
		return vec4( ( 1.0 - F ) * attenuatedColor, 1.0 - ( 1.0 - transmittedLight.a ) * transmittanceFactor );
	}
#endif`,uv_pars_fragment:`#if defined( USE_UV ) || defined( USE_ANISOTROPY )
	varying vec2 vUv;
#endif
#ifdef USE_MAP
	varying vec2 vMapUv;
#endif
#ifdef USE_ALPHAMAP
	varying vec2 vAlphaMapUv;
#endif
#ifdef USE_LIGHTMAP
	varying vec2 vLightMapUv;
#endif
#ifdef USE_AOMAP
	varying vec2 vAoMapUv;
#endif
#ifdef USE_BUMPMAP
	varying vec2 vBumpMapUv;
#endif
#ifdef USE_NORMALMAP
	varying vec2 vNormalMapUv;
#endif
#ifdef USE_EMISSIVEMAP
	varying vec2 vEmissiveMapUv;
#endif
#ifdef USE_METALNESSMAP
	varying vec2 vMetalnessMapUv;
#endif
#ifdef USE_ROUGHNESSMAP
	varying vec2 vRoughnessMapUv;
#endif
#ifdef USE_ANISOTROPYMAP
	varying vec2 vAnisotropyMapUv;
#endif
#ifdef USE_CLEARCOATMAP
	varying vec2 vClearcoatMapUv;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	varying vec2 vClearcoatNormalMapUv;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	varying vec2 vClearcoatRoughnessMapUv;
#endif
#ifdef USE_IRIDESCENCEMAP
	varying vec2 vIridescenceMapUv;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	varying vec2 vIridescenceThicknessMapUv;
#endif
#ifdef USE_SHEEN_COLORMAP
	varying vec2 vSheenColorMapUv;
#endif
#ifdef USE_SHEEN_ROUGHNESSMAP
	varying vec2 vSheenRoughnessMapUv;
#endif
#ifdef USE_SPECULARMAP
	varying vec2 vSpecularMapUv;
#endif
#ifdef USE_SPECULAR_COLORMAP
	varying vec2 vSpecularColorMapUv;
#endif
#ifdef USE_SPECULAR_INTENSITYMAP
	varying vec2 vSpecularIntensityMapUv;
#endif
#ifdef USE_TRANSMISSIONMAP
	uniform mat3 transmissionMapTransform;
	varying vec2 vTransmissionMapUv;
#endif
#ifdef USE_THICKNESSMAP
	uniform mat3 thicknessMapTransform;
	varying vec2 vThicknessMapUv;
#endif`,uv_pars_vertex:`#if defined( USE_UV ) || defined( USE_ANISOTROPY )
	varying vec2 vUv;
#endif
#ifdef USE_MAP
	uniform mat3 mapTransform;
	varying vec2 vMapUv;
#endif
#ifdef USE_ALPHAMAP
	uniform mat3 alphaMapTransform;
	varying vec2 vAlphaMapUv;
#endif
#ifdef USE_LIGHTMAP
	uniform mat3 lightMapTransform;
	varying vec2 vLightMapUv;
#endif
#ifdef USE_AOMAP
	uniform mat3 aoMapTransform;
	varying vec2 vAoMapUv;
#endif
#ifdef USE_BUMPMAP
	uniform mat3 bumpMapTransform;
	varying vec2 vBumpMapUv;
#endif
#ifdef USE_NORMALMAP
	uniform mat3 normalMapTransform;
	varying vec2 vNormalMapUv;
#endif
#ifdef USE_DISPLACEMENTMAP
	uniform mat3 displacementMapTransform;
	varying vec2 vDisplacementMapUv;
#endif
#ifdef USE_EMISSIVEMAP
	uniform mat3 emissiveMapTransform;
	varying vec2 vEmissiveMapUv;
#endif
#ifdef USE_METALNESSMAP
	uniform mat3 metalnessMapTransform;
	varying vec2 vMetalnessMapUv;
#endif
#ifdef USE_ROUGHNESSMAP
	uniform mat3 roughnessMapTransform;
	varying vec2 vRoughnessMapUv;
#endif
#ifdef USE_ANISOTROPYMAP
	uniform mat3 anisotropyMapTransform;
	varying vec2 vAnisotropyMapUv;
#endif
#ifdef USE_CLEARCOATMAP
	uniform mat3 clearcoatMapTransform;
	varying vec2 vClearcoatMapUv;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	uniform mat3 clearcoatNormalMapTransform;
	varying vec2 vClearcoatNormalMapUv;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	uniform mat3 clearcoatRoughnessMapTransform;
	varying vec2 vClearcoatRoughnessMapUv;
#endif
#ifdef USE_SHEEN_COLORMAP
	uniform mat3 sheenColorMapTransform;
	varying vec2 vSheenColorMapUv;
#endif
#ifdef USE_SHEEN_ROUGHNESSMAP
	uniform mat3 sheenRoughnessMapTransform;
	varying vec2 vSheenRoughnessMapUv;
#endif
#ifdef USE_IRIDESCENCEMAP
	uniform mat3 iridescenceMapTransform;
	varying vec2 vIridescenceMapUv;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	uniform mat3 iridescenceThicknessMapTransform;
	varying vec2 vIridescenceThicknessMapUv;
#endif
#ifdef USE_SPECULARMAP
	uniform mat3 specularMapTransform;
	varying vec2 vSpecularMapUv;
#endif
#ifdef USE_SPECULAR_COLORMAP
	uniform mat3 specularColorMapTransform;
	varying vec2 vSpecularColorMapUv;
#endif
#ifdef USE_SPECULAR_INTENSITYMAP
	uniform mat3 specularIntensityMapTransform;
	varying vec2 vSpecularIntensityMapUv;
#endif
#ifdef USE_TRANSMISSIONMAP
	uniform mat3 transmissionMapTransform;
	varying vec2 vTransmissionMapUv;
#endif
#ifdef USE_THICKNESSMAP
	uniform mat3 thicknessMapTransform;
	varying vec2 vThicknessMapUv;
#endif`,uv_vertex:`#if defined( USE_UV ) || defined( USE_ANISOTROPY )
	vUv = vec3( uv, 1 ).xy;
#endif
#ifdef USE_MAP
	vMapUv = ( mapTransform * vec3( MAP_UV, 1 ) ).xy;
#endif
#ifdef USE_ALPHAMAP
	vAlphaMapUv = ( alphaMapTransform * vec3( ALPHAMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_LIGHTMAP
	vLightMapUv = ( lightMapTransform * vec3( LIGHTMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_AOMAP
	vAoMapUv = ( aoMapTransform * vec3( AOMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_BUMPMAP
	vBumpMapUv = ( bumpMapTransform * vec3( BUMPMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_NORMALMAP
	vNormalMapUv = ( normalMapTransform * vec3( NORMALMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_DISPLACEMENTMAP
	vDisplacementMapUv = ( displacementMapTransform * vec3( DISPLACEMENTMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_EMISSIVEMAP
	vEmissiveMapUv = ( emissiveMapTransform * vec3( EMISSIVEMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_METALNESSMAP
	vMetalnessMapUv = ( metalnessMapTransform * vec3( METALNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_ROUGHNESSMAP
	vRoughnessMapUv = ( roughnessMapTransform * vec3( ROUGHNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_ANISOTROPYMAP
	vAnisotropyMapUv = ( anisotropyMapTransform * vec3( ANISOTROPYMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_CLEARCOATMAP
	vClearcoatMapUv = ( clearcoatMapTransform * vec3( CLEARCOATMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	vClearcoatNormalMapUv = ( clearcoatNormalMapTransform * vec3( CLEARCOAT_NORMALMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	vClearcoatRoughnessMapUv = ( clearcoatRoughnessMapTransform * vec3( CLEARCOAT_ROUGHNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_IRIDESCENCEMAP
	vIridescenceMapUv = ( iridescenceMapTransform * vec3( IRIDESCENCEMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	vIridescenceThicknessMapUv = ( iridescenceThicknessMapTransform * vec3( IRIDESCENCE_THICKNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SHEEN_COLORMAP
	vSheenColorMapUv = ( sheenColorMapTransform * vec3( SHEEN_COLORMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SHEEN_ROUGHNESSMAP
	vSheenRoughnessMapUv = ( sheenRoughnessMapTransform * vec3( SHEEN_ROUGHNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SPECULARMAP
	vSpecularMapUv = ( specularMapTransform * vec3( SPECULARMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SPECULAR_COLORMAP
	vSpecularColorMapUv = ( specularColorMapTransform * vec3( SPECULAR_COLORMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SPECULAR_INTENSITYMAP
	vSpecularIntensityMapUv = ( specularIntensityMapTransform * vec3( SPECULAR_INTENSITYMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_TRANSMISSIONMAP
	vTransmissionMapUv = ( transmissionMapTransform * vec3( TRANSMISSIONMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_THICKNESSMAP
	vThicknessMapUv = ( thicknessMapTransform * vec3( THICKNESSMAP_UV, 1 ) ).xy;
#endif`,worldpos_vertex:`#if defined( USE_ENVMAP ) || defined( DISTANCE ) || defined ( USE_SHADOWMAP ) || defined ( USE_TRANSMISSION ) || NUM_SPOT_LIGHT_COORDS > 0
	vec4 worldPosition = vec4( transformed, 1.0 );
	#ifdef USE_BATCHING
		worldPosition = batchingMatrix * worldPosition;
	#endif
	#ifdef USE_INSTANCING
		worldPosition = instanceMatrix * worldPosition;
	#endif
	worldPosition = modelMatrix * worldPosition;
#endif`,background_vert:`varying vec2 vUv;
uniform mat3 uvTransform;
void main() {
	vUv = ( uvTransform * vec3( uv, 1 ) ).xy;
	gl_Position = vec4( position.xy, 1.0, 1.0 );
}`,background_frag:`uniform sampler2D t2D;
uniform float backgroundIntensity;
varying vec2 vUv;
void main() {
	vec4 texColor = texture2D( t2D, vUv );
	#ifdef DECODE_VIDEO_TEXTURE
		texColor = vec4( mix( pow( texColor.rgb * 0.9478672986 + vec3( 0.0521327014 ), vec3( 2.4 ) ), texColor.rgb * 0.0773993808, vec3( lessThanEqual( texColor.rgb, vec3( 0.04045 ) ) ) ), texColor.w );
	#endif
	texColor.rgb *= backgroundIntensity;
	gl_FragColor = texColor;
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,backgroundCube_vert:`varying vec3 vWorldDirection;
#include <common>
void main() {
	vWorldDirection = transformDirection( position, modelMatrix );
	#include <begin_vertex>
	#include <project_vertex>
	gl_Position.z = gl_Position.w;
}`,backgroundCube_frag:`#ifdef ENVMAP_TYPE_CUBE
	uniform samplerCube envMap;
#elif defined( ENVMAP_TYPE_CUBE_UV )
	uniform sampler2D envMap;
#endif
uniform float flipEnvMap;
uniform float backgroundBlurriness;
uniform float backgroundIntensity;
uniform mat3 backgroundRotation;
varying vec3 vWorldDirection;
#include <cube_uv_reflection_fragment>
void main() {
	#ifdef ENVMAP_TYPE_CUBE
		vec4 texColor = textureCube( envMap, backgroundRotation * vec3( flipEnvMap * vWorldDirection.x, vWorldDirection.yz ) );
	#elif defined( ENVMAP_TYPE_CUBE_UV )
		vec4 texColor = textureCubeUV( envMap, backgroundRotation * vWorldDirection, backgroundBlurriness );
	#else
		vec4 texColor = vec4( 0.0, 0.0, 0.0, 1.0 );
	#endif
	texColor.rgb *= backgroundIntensity;
	gl_FragColor = texColor;
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,cube_vert:`varying vec3 vWorldDirection;
#include <common>
void main() {
	vWorldDirection = transformDirection( position, modelMatrix );
	#include <begin_vertex>
	#include <project_vertex>
	gl_Position.z = gl_Position.w;
}`,cube_frag:`uniform samplerCube tCube;
uniform float tFlip;
uniform float opacity;
varying vec3 vWorldDirection;
void main() {
	vec4 texColor = textureCube( tCube, vec3( tFlip * vWorldDirection.x, vWorldDirection.yz ) );
	gl_FragColor = texColor;
	gl_FragColor.a *= opacity;
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,depth_vert:`#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
varying vec2 vHighPrecisionZW;
void main() {
	#include <uv_vertex>
	#include <batching_vertex>
	#include <skinbase_vertex>
	#include <morphinstance_vertex>
	#ifdef USE_DISPLACEMENTMAP
		#include <beginnormal_vertex>
		#include <morphnormal_vertex>
		#include <skinnormal_vertex>
	#endif
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vHighPrecisionZW = gl_Position.zw;
}`,depth_frag:`#if DEPTH_PACKING == 3200
	uniform float opacity;
#endif
#include <common>
#include <packing>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
varying vec2 vHighPrecisionZW;
void main() {
	vec4 diffuseColor = vec4( 1.0 );
	#include <clipping_planes_fragment>
	#if DEPTH_PACKING == 3200
		diffuseColor.a = opacity;
	#endif
	#include <map_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <logdepthbuf_fragment>
	float fragCoordZ = 0.5 * vHighPrecisionZW[0] / vHighPrecisionZW[1] + 0.5;
	#if DEPTH_PACKING == 3200
		gl_FragColor = vec4( vec3( 1.0 - fragCoordZ ), opacity );
	#elif DEPTH_PACKING == 3201
		gl_FragColor = packDepthToRGBA( fragCoordZ );
	#elif DEPTH_PACKING == 3202
		gl_FragColor = vec4( packDepthToRGB( fragCoordZ ), 1.0 );
	#elif DEPTH_PACKING == 3203
		gl_FragColor = vec4( packDepthToRG( fragCoordZ ), 0.0, 1.0 );
	#endif
}`,distanceRGBA_vert:`#define DISTANCE
varying vec3 vWorldPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <batching_vertex>
	#include <skinbase_vertex>
	#include <morphinstance_vertex>
	#ifdef USE_DISPLACEMENTMAP
		#include <beginnormal_vertex>
		#include <morphnormal_vertex>
		#include <skinnormal_vertex>
	#endif
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <worldpos_vertex>
	#include <clipping_planes_vertex>
	vWorldPosition = worldPosition.xyz;
}`,distanceRGBA_frag:`#define DISTANCE
uniform vec3 referencePosition;
uniform float nearDistance;
uniform float farDistance;
varying vec3 vWorldPosition;
#include <common>
#include <packing>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <clipping_planes_pars_fragment>
void main () {
	vec4 diffuseColor = vec4( 1.0 );
	#include <clipping_planes_fragment>
	#include <map_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	float dist = length( vWorldPosition - referencePosition );
	dist = ( dist - nearDistance ) / ( farDistance - nearDistance );
	dist = saturate( dist );
	gl_FragColor = packDepthToRGBA( dist );
}`,equirect_vert:`varying vec3 vWorldDirection;
#include <common>
void main() {
	vWorldDirection = transformDirection( position, modelMatrix );
	#include <begin_vertex>
	#include <project_vertex>
}`,equirect_frag:`uniform sampler2D tEquirect;
varying vec3 vWorldDirection;
#include <common>
void main() {
	vec3 direction = normalize( vWorldDirection );
	vec2 sampleUV = equirectUv( direction );
	gl_FragColor = texture2D( tEquirect, sampleUV );
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,linedashed_vert:`uniform float scale;
attribute float lineDistance;
varying float vLineDistance;
#include <common>
#include <uv_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	vLineDistance = scale * lineDistance;
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <fog_vertex>
}`,linedashed_frag:`uniform vec3 diffuse;
uniform float opacity;
uniform float dashSize;
uniform float totalSize;
varying float vLineDistance;
#include <common>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <fog_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	if ( mod( vLineDistance, totalSize ) > dashSize ) {
		discard;
	}
	vec3 outgoingLight = vec3( 0.0 );
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	outgoingLight = diffuseColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
}`,meshbasic_vert:`#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <envmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#if defined ( USE_ENVMAP ) || defined ( USE_SKINNING )
		#include <beginnormal_vertex>
		#include <morphnormal_vertex>
		#include <skinbase_vertex>
		#include <skinnormal_vertex>
		#include <defaultnormal_vertex>
	#endif
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <worldpos_vertex>
	#include <envmap_vertex>
	#include <fog_vertex>
}`,meshbasic_frag:`uniform vec3 diffuse;
uniform float opacity;
#ifndef FLAT_SHADED
	varying vec3 vNormal;
#endif
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_pars_fragment>
#include <fog_pars_fragment>
#include <specularmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <specularmap_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	#ifdef USE_LIGHTMAP
		vec4 lightMapTexel = texture2D( lightMap, vLightMapUv );
		reflectedLight.indirectDiffuse += lightMapTexel.rgb * lightMapIntensity * RECIPROCAL_PI;
	#else
		reflectedLight.indirectDiffuse += vec3( 1.0 );
	#endif
	#include <aomap_fragment>
	reflectedLight.indirectDiffuse *= diffuseColor.rgb;
	vec3 outgoingLight = reflectedLight.indirectDiffuse;
	#include <envmap_fragment>
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,meshlambert_vert:`#define LAMBERT
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <envmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <envmap_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,meshlambert_frag:`#define LAMBERT
uniform vec3 diffuse;
uniform vec3 emissive;
uniform float opacity;
#include <common>
#include <packing>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_pars_fragment>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_lambert_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <specularmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <specularmap_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_lambert_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 outgoingLight = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse + totalEmissiveRadiance;
	#include <envmap_fragment>
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,meshmatcap_vert:`#define MATCAP
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <color_pars_vertex>
#include <displacementmap_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <fog_vertex>
	vViewPosition = - mvPosition.xyz;
}`,meshmatcap_frag:`#define MATCAP
uniform vec3 diffuse;
uniform float opacity;
uniform sampler2D matcap;
varying vec3 vViewPosition;
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <fog_pars_fragment>
#include <normal_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	vec3 viewDir = normalize( vViewPosition );
	vec3 x = normalize( vec3( viewDir.z, 0.0, - viewDir.x ) );
	vec3 y = cross( viewDir, x );
	vec2 uv = vec2( dot( x, normal ), dot( y, normal ) ) * 0.495 + 0.5;
	#ifdef USE_MATCAP
		vec4 matcapColor = texture2D( matcap, uv );
	#else
		vec4 matcapColor = vec4( vec3( mix( 0.2, 0.8, uv.y ) ), 1.0 );
	#endif
	vec3 outgoingLight = diffuseColor.rgb * matcapColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,meshnormal_vert:`#define NORMAL
#if defined( FLAT_SHADED ) || defined( USE_BUMPMAP ) || defined( USE_NORMALMAP_TANGENTSPACE )
	varying vec3 vViewPosition;
#endif
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphinstance_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
#if defined( FLAT_SHADED ) || defined( USE_BUMPMAP ) || defined( USE_NORMALMAP_TANGENTSPACE )
	vViewPosition = - mvPosition.xyz;
#endif
}`,meshnormal_frag:`#define NORMAL
uniform float opacity;
#if defined( FLAT_SHADED ) || defined( USE_BUMPMAP ) || defined( USE_NORMALMAP_TANGENTSPACE )
	varying vec3 vViewPosition;
#endif
#include <packing>
#include <uv_pars_fragment>
#include <normal_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( 0.0, 0.0, 0.0, opacity );
	#include <clipping_planes_fragment>
	#include <logdepthbuf_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	gl_FragColor = vec4( packNormalToRGB( normal ), diffuseColor.a );
	#ifdef OPAQUE
		gl_FragColor.a = 1.0;
	#endif
}`,meshphong_vert:`#define PHONG
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <envmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphinstance_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <envmap_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,meshphong_frag:`#define PHONG
uniform vec3 diffuse;
uniform vec3 emissive;
uniform vec3 specular;
uniform float shininess;
uniform float opacity;
#include <common>
#include <packing>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_pars_fragment>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_phong_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <specularmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <specularmap_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_phong_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 outgoingLight = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse + reflectedLight.directSpecular + reflectedLight.indirectSpecular + totalEmissiveRadiance;
	#include <envmap_fragment>
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,meshphysical_vert:`#define STANDARD
varying vec3 vViewPosition;
#ifdef USE_TRANSMISSION
	varying vec3 vWorldPosition;
#endif
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
#ifdef USE_TRANSMISSION
	vWorldPosition = worldPosition.xyz;
#endif
}`,meshphysical_frag:`#define STANDARD
#ifdef PHYSICAL
	#define IOR
	#define USE_SPECULAR
#endif
uniform vec3 diffuse;
uniform vec3 emissive;
uniform float roughness;
uniform float metalness;
uniform float opacity;
#ifdef IOR
	uniform float ior;
#endif
#ifdef USE_SPECULAR
	uniform float specularIntensity;
	uniform vec3 specularColor;
	#ifdef USE_SPECULAR_COLORMAP
		uniform sampler2D specularColorMap;
	#endif
	#ifdef USE_SPECULAR_INTENSITYMAP
		uniform sampler2D specularIntensityMap;
	#endif
#endif
#ifdef USE_CLEARCOAT
	uniform float clearcoat;
	uniform float clearcoatRoughness;
#endif
#ifdef USE_DISPERSION
	uniform float dispersion;
#endif
#ifdef USE_IRIDESCENCE
	uniform float iridescence;
	uniform float iridescenceIOR;
	uniform float iridescenceThicknessMinimum;
	uniform float iridescenceThicknessMaximum;
#endif
#ifdef USE_SHEEN
	uniform vec3 sheenColor;
	uniform float sheenRoughness;
	#ifdef USE_SHEEN_COLORMAP
		uniform sampler2D sheenColorMap;
	#endif
	#ifdef USE_SHEEN_ROUGHNESSMAP
		uniform sampler2D sheenRoughnessMap;
	#endif
#endif
#ifdef USE_ANISOTROPY
	uniform vec2 anisotropyVector;
	#ifdef USE_ANISOTROPYMAP
		uniform sampler2D anisotropyMap;
	#endif
#endif
varying vec3 vViewPosition;
#include <common>
#include <packing>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <iridescence_fragment>
#include <cube_uv_reflection_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_physical_pars_fragment>
#include <fog_pars_fragment>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_physical_pars_fragment>
#include <transmission_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <clearcoat_pars_fragment>
#include <iridescence_pars_fragment>
#include <roughnessmap_pars_fragment>
#include <metalnessmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <roughnessmap_fragment>
	#include <metalnessmap_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <clearcoat_normal_fragment_begin>
	#include <clearcoat_normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_physical_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 totalDiffuse = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse;
	vec3 totalSpecular = reflectedLight.directSpecular + reflectedLight.indirectSpecular;
	#include <transmission_fragment>
	vec3 outgoingLight = totalDiffuse + totalSpecular + totalEmissiveRadiance;
	#ifdef USE_SHEEN
		float sheenEnergyComp = 1.0 - 0.157 * max3( material.sheenColor );
		outgoingLight = outgoingLight * sheenEnergyComp + sheenSpecularDirect + sheenSpecularIndirect;
	#endif
	#ifdef USE_CLEARCOAT
		float dotNVcc = saturate( dot( geometryClearcoatNormal, geometryViewDir ) );
		vec3 Fcc = F_Schlick( material.clearcoatF0, material.clearcoatF90, dotNVcc );
		outgoingLight = outgoingLight * ( 1.0 - material.clearcoat * Fcc ) + ( clearcoatSpecularDirect + clearcoatSpecularIndirect ) * material.clearcoat;
	#endif
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,meshtoon_vert:`#define TOON
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,meshtoon_frag:`#define TOON
uniform vec3 diffuse;
uniform vec3 emissive;
uniform float opacity;
#include <common>
#include <packing>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <gradientmap_pars_fragment>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_toon_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_toon_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 outgoingLight = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse + totalEmissiveRadiance;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,points_vert:`uniform float size;
uniform float scale;
#include <common>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
#ifdef USE_POINTS_UV
	varying vec2 vUv;
	uniform mat3 uvTransform;
#endif
void main() {
	#ifdef USE_POINTS_UV
		vUv = ( uvTransform * vec3( uv, 1 ) ).xy;
	#endif
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <project_vertex>
	gl_PointSize = size;
	#ifdef USE_SIZEATTENUATION
		bool isPerspective = isPerspectiveMatrix( projectionMatrix );
		if ( isPerspective ) gl_PointSize *= ( scale / - mvPosition.z );
	#endif
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <worldpos_vertex>
	#include <fog_vertex>
}`,points_frag:`uniform vec3 diffuse;
uniform float opacity;
#include <common>
#include <color_pars_fragment>
#include <map_particle_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <fog_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	vec3 outgoingLight = vec3( 0.0 );
	#include <logdepthbuf_fragment>
	#include <map_particle_fragment>
	#include <color_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	outgoingLight = diffuseColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
}`,shadow_vert:`#include <common>
#include <batching_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <shadowmap_pars_vertex>
void main() {
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphinstance_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <worldpos_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,shadow_frag:`uniform vec3 color;
uniform float opacity;
#include <common>
#include <packing>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <logdepthbuf_pars_fragment>
#include <shadowmap_pars_fragment>
#include <shadowmask_pars_fragment>
void main() {
	#include <logdepthbuf_fragment>
	gl_FragColor = vec4( color, opacity * ( 1.0 - getShadowMask() ) );
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
}`,sprite_vert:`uniform float rotation;
uniform vec2 center;
#include <common>
#include <uv_pars_vertex>
#include <fog_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	vec4 mvPosition = modelViewMatrix[ 3 ];
	vec2 scale = vec2( length( modelMatrix[ 0 ].xyz ), length( modelMatrix[ 1 ].xyz ) );
	#ifndef USE_SIZEATTENUATION
		bool isPerspective = isPerspectiveMatrix( projectionMatrix );
		if ( isPerspective ) scale *= - mvPosition.z;
	#endif
	vec2 alignedPosition = ( position.xy - ( center - vec2( 0.5 ) ) ) * scale;
	vec2 rotatedPosition;
	rotatedPosition.x = cos( rotation ) * alignedPosition.x - sin( rotation ) * alignedPosition.y;
	rotatedPosition.y = sin( rotation ) * alignedPosition.x + cos( rotation ) * alignedPosition.y;
	mvPosition.xy += rotatedPosition;
	gl_Position = projectionMatrix * mvPosition;
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <fog_vertex>
}`,sprite_frag:`uniform vec3 diffuse;
uniform float opacity;
#include <common>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <fog_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	vec3 outgoingLight = vec3( 0.0 );
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	outgoingLight = diffuseColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
}`},ae={common:{diffuse:{value:new Ee(16777215)},opacity:{value:1},map:{value:null},mapTransform:{value:new Re},alphaMap:{value:null},alphaMapTransform:{value:new Re},alphaTest:{value:0}},specularmap:{specularMap:{value:null},specularMapTransform:{value:new Re}},envmap:{envMap:{value:null},envMapRotation:{value:new Re},flipEnvMap:{value:-1},reflectivity:{value:1},ior:{value:1.5},refractionRatio:{value:.98}},aomap:{aoMap:{value:null},aoMapIntensity:{value:1},aoMapTransform:{value:new Re}},lightmap:{lightMap:{value:null},lightMapIntensity:{value:1},lightMapTransform:{value:new Re}},bumpmap:{bumpMap:{value:null},bumpMapTransform:{value:new Re},bumpScale:{value:1}},normalmap:{normalMap:{value:null},normalMapTransform:{value:new Re},normalScale:{value:new ne(1,1)}},displacementmap:{displacementMap:{value:null},displacementMapTransform:{value:new Re},displacementScale:{value:1},displacementBias:{value:0}},emissivemap:{emissiveMap:{value:null},emissiveMapTransform:{value:new Re}},metalnessmap:{metalnessMap:{value:null},metalnessMapTransform:{value:new Re}},roughnessmap:{roughnessMap:{value:null},roughnessMapTransform:{value:new Re}},gradientmap:{gradientMap:{value:null}},fog:{fogDensity:{value:25e-5},fogNear:{value:1},fogFar:{value:2e3},fogColor:{value:new Ee(16777215)}},lights:{ambientLightColor:{value:[]},lightProbe:{value:[]},directionalLights:{value:[],properties:{direction:{},color:{}}},directionalLightShadows:{value:[],properties:{shadowIntensity:1,shadowBias:{},shadowNormalBias:{},shadowRadius:{},shadowMapSize:{}}},directionalShadowMap:{value:[]},directionalShadowMatrix:{value:[]},spotLights:{value:[],properties:{color:{},position:{},direction:{},distance:{},coneCos:{},penumbraCos:{},decay:{}}},spotLightShadows:{value:[],properties:{shadowIntensity:1,shadowBias:{},shadowNormalBias:{},shadowRadius:{},shadowMapSize:{}}},spotLightMap:{value:[]},spotShadowMap:{value:[]},spotLightMatrix:{value:[]},pointLights:{value:[],properties:{color:{},position:{},decay:{},distance:{}}},pointLightShadows:{value:[],properties:{shadowIntensity:1,shadowBias:{},shadowNormalBias:{},shadowRadius:{},shadowMapSize:{},shadowCameraNear:{},shadowCameraFar:{}}},pointShadowMap:{value:[]},pointShadowMatrix:{value:[]},hemisphereLights:{value:[],properties:{direction:{},skyColor:{},groundColor:{}}},rectAreaLights:{value:[],properties:{color:{},position:{},width:{},height:{}}},ltc_1:{value:null},ltc_2:{value:null}},points:{diffuse:{value:new Ee(16777215)},opacity:{value:1},size:{value:1},scale:{value:1},map:{value:null},alphaMap:{value:null},alphaMapTransform:{value:new Re},alphaTest:{value:0},uvTransform:{value:new Re}},sprite:{diffuse:{value:new Ee(16777215)},opacity:{value:1},center:{value:new ne(.5,.5)},rotation:{value:0},map:{value:null},mapTransform:{value:new Re},alphaMap:{value:null},alphaMapTransform:{value:new Re},alphaTest:{value:0}}},jt={basic:{uniforms:ht([ae.common,ae.specularmap,ae.envmap,ae.aomap,ae.lightmap,ae.fog]),vertexShader:Ae.meshbasic_vert,fragmentShader:Ae.meshbasic_frag},lambert:{uniforms:ht([ae.common,ae.specularmap,ae.envmap,ae.aomap,ae.lightmap,ae.emissivemap,ae.bumpmap,ae.normalmap,ae.displacementmap,ae.fog,ae.lights,{emissive:{value:new Ee(0)}}]),vertexShader:Ae.meshlambert_vert,fragmentShader:Ae.meshlambert_frag},phong:{uniforms:ht([ae.common,ae.specularmap,ae.envmap,ae.aomap,ae.lightmap,ae.emissivemap,ae.bumpmap,ae.normalmap,ae.displacementmap,ae.fog,ae.lights,{emissive:{value:new Ee(0)},specular:{value:new Ee(1118481)},shininess:{value:30}}]),vertexShader:Ae.meshphong_vert,fragmentShader:Ae.meshphong_frag},standard:{uniforms:ht([ae.common,ae.envmap,ae.aomap,ae.lightmap,ae.emissivemap,ae.bumpmap,ae.normalmap,ae.displacementmap,ae.roughnessmap,ae.metalnessmap,ae.fog,ae.lights,{emissive:{value:new Ee(0)},roughness:{value:1},metalness:{value:0},envMapIntensity:{value:1}}]),vertexShader:Ae.meshphysical_vert,fragmentShader:Ae.meshphysical_frag},toon:{uniforms:ht([ae.common,ae.aomap,ae.lightmap,ae.emissivemap,ae.bumpmap,ae.normalmap,ae.displacementmap,ae.gradientmap,ae.fog,ae.lights,{emissive:{value:new Ee(0)}}]),vertexShader:Ae.meshtoon_vert,fragmentShader:Ae.meshtoon_frag},matcap:{uniforms:ht([ae.common,ae.bumpmap,ae.normalmap,ae.displacementmap,ae.fog,{matcap:{value:null}}]),vertexShader:Ae.meshmatcap_vert,fragmentShader:Ae.meshmatcap_frag},points:{uniforms:ht([ae.points,ae.fog]),vertexShader:Ae.points_vert,fragmentShader:Ae.points_frag},dashed:{uniforms:ht([ae.common,ae.fog,{scale:{value:1},dashSize:{value:1},totalSize:{value:2}}]),vertexShader:Ae.linedashed_vert,fragmentShader:Ae.linedashed_frag},depth:{uniforms:ht([ae.common,ae.displacementmap]),vertexShader:Ae.depth_vert,fragmentShader:Ae.depth_frag},normal:{uniforms:ht([ae.common,ae.bumpmap,ae.normalmap,ae.displacementmap,{opacity:{value:1}}]),vertexShader:Ae.meshnormal_vert,fragmentShader:Ae.meshnormal_frag},sprite:{uniforms:ht([ae.sprite,ae.fog]),vertexShader:Ae.sprite_vert,fragmentShader:Ae.sprite_frag},background:{uniforms:{uvTransform:{value:new Re},t2D:{value:null},backgroundIntensity:{value:1}},vertexShader:Ae.background_vert,fragmentShader:Ae.background_frag},backgroundCube:{uniforms:{envMap:{value:null},flipEnvMap:{value:-1},backgroundBlurriness:{value:0},backgroundIntensity:{value:1},backgroundRotation:{value:new Re}},vertexShader:Ae.backgroundCube_vert,fragmentShader:Ae.backgroundCube_frag},cube:{uniforms:{tCube:{value:null},tFlip:{value:-1},opacity:{value:1}},vertexShader:Ae.cube_vert,fragmentShader:Ae.cube_frag},equirect:{uniforms:{tEquirect:{value:null}},vertexShader:Ae.equirect_vert,fragmentShader:Ae.equirect_frag},distanceRGBA:{uniforms:ht([ae.common,ae.displacementmap,{referencePosition:{value:new w},nearDistance:{value:1},farDistance:{value:1e3}}]),vertexShader:Ae.distanceRGBA_vert,fragmentShader:Ae.distanceRGBA_frag},shadow:{uniforms:ht([ae.lights,ae.fog,{color:{value:new Ee(0)},opacity:{value:1}}]),vertexShader:Ae.shadow_vert,fragmentShader:Ae.shadow_frag}};jt.physical={uniforms:ht([jt.standard.uniforms,{clearcoat:{value:0},clearcoatMap:{value:null},clearcoatMapTransform:{value:new Re},clearcoatNormalMap:{value:null},clearcoatNormalMapTransform:{value:new Re},clearcoatNormalScale:{value:new ne(1,1)},clearcoatRoughness:{value:0},clearcoatRoughnessMap:{value:null},clearcoatRoughnessMapTransform:{value:new Re},dispersion:{value:0},iridescence:{value:0},iridescenceMap:{value:null},iridescenceMapTransform:{value:new Re},iridescenceIOR:{value:1.3},iridescenceThicknessMinimum:{value:100},iridescenceThicknessMaximum:{value:400},iridescenceThicknessMap:{value:null},iridescenceThicknessMapTransform:{value:new Re},sheen:{value:0},sheenColor:{value:new Ee(0)},sheenColorMap:{value:null},sheenColorMapTransform:{value:new Re},sheenRoughness:{value:1},sheenRoughnessMap:{value:null},sheenRoughnessMapTransform:{value:new Re},transmission:{value:0},transmissionMap:{value:null},transmissionMapTransform:{value:new Re},transmissionSamplerSize:{value:new ne},transmissionSamplerMap:{value:null},thickness:{value:0},thicknessMap:{value:null},thicknessMapTransform:{value:new Re},attenuationDistance:{value:0},attenuationColor:{value:new Ee(0)},specularColor:{value:new Ee(1,1,1)},specularColorMap:{value:null},specularColorMapTransform:{value:new Re},specularIntensity:{value:1},specularIntensityMap:{value:null},specularIntensityMapTransform:{value:new Re},anisotropyVector:{value:new ne},anisotropyMap:{value:null},anisotropyMapTransform:{value:new Re}}]),vertexShader:Ae.meshphysical_vert,fragmentShader:Ae.meshphysical_frag};var Xr={r:0,b:0,g:0},Hn=new bt,Ic=new xe;function Lc(r,e,t,n,i,s,a){let o=new Ee(0),l,c,h=s===!0?0:1,d=null,u=0,p=null;function f(_){let m=_.isScene===!0?_.background:null;return m&&m.isTexture&&(m=(_.backgroundBlurriness>0?t:e).get(m)),m}function y(_,m){_.getRGB(Xr,xl(r)),n.buffers.color.setClear(Xr.r,Xr.g,Xr.b,m,a)}return{getClearColor:function(){return o},setClearColor:function(_,m=1){o.set(_),h=m,y(o,h)},getClearAlpha:function(){return h},setClearAlpha:function(_){h=_,y(o,h)},render:function(_){let m=!1,g=f(_);g===null?y(o,h):g&&g.isColor&&(y(g,1),m=!0);let v=r.xr.getEnvironmentBlendMode();v==="additive"?n.buffers.color.setClear(0,0,0,1,a):v==="alpha-blend"&&n.buffers.color.setClear(0,0,0,0,a),(r.autoClear||m)&&(n.buffers.depth.setTest(!0),n.buffers.depth.setMask(!0),n.buffers.color.setMask(!0),r.clear(r.autoClearColor,r.autoClearDepth,r.autoClearStencil))},addToRenderList:function(_,m){let g=f(m);g&&(g.isCubeTexture||g.mapping===H0)?(c===void 0&&(c=new st(new un(1,1,1),new Zt({name:"BackgroundCubeMaterial",uniforms:Ii(jt.backgroundCube.uniforms),vertexShader:jt.backgroundCube.vertexShader,fragmentShader:jt.backgroundCube.fragmentShader,side:mt,depthTest:!1,depthWrite:!1,fog:!1})),c.geometry.deleteAttribute("normal"),c.geometry.deleteAttribute("uv"),c.onBeforeRender=function(v,x,T){this.matrixWorld.copyPosition(T.matrixWorld)},Object.defineProperty(c.material,"envMap",{get:function(){return this.uniforms.envMap.value}}),i.update(c)),Hn.copy(m.backgroundRotation),Hn.x*=-1,Hn.y*=-1,Hn.z*=-1,g.isCubeTexture&&g.isRenderTargetTexture===!1&&(Hn.y*=-1,Hn.z*=-1),c.material.uniforms.envMap.value=g,c.material.uniforms.flipEnvMap.value=g.isCubeTexture&&g.isRenderTargetTexture===!1?-1:1,c.material.uniforms.backgroundBlurriness.value=m.backgroundBlurriness,c.material.uniforms.backgroundIntensity.value=m.backgroundIntensity,c.material.uniforms.backgroundRotation.value.setFromMatrix4(Ic.makeRotationFromEuler(Hn)),c.material.toneMapped=Fe.getTransfer(g.colorSpace)!==He,d===g&&u===g.version&&p===r.toneMapping||(c.material.needsUpdate=!0,d=g,u=g.version,p=r.toneMapping),c.layers.enableAll(),_.unshift(c,c.geometry,c.material,0,0,null)):g&&g.isTexture&&(l===void 0&&(l=new st(new ar(2,2),new Zt({name:"BackgroundMaterial",uniforms:Ii(jt.background.uniforms),vertexShader:jt.background.vertexShader,fragmentShader:jt.background.fragmentShader,side:Tn,depthTest:!1,depthWrite:!1,fog:!1})),l.geometry.deleteAttribute("normal"),Object.defineProperty(l.material,"map",{get:function(){return this.uniforms.t2D.value}}),i.update(l)),l.material.uniforms.t2D.value=g,l.material.uniforms.backgroundIntensity.value=m.backgroundIntensity,l.material.toneMapped=Fe.getTransfer(g.colorSpace)!==He,g.matrixAutoUpdate===!0&&g.updateMatrix(),l.material.uniforms.uvTransform.value.copy(g.matrix),d===g&&u===g.version&&p===r.toneMapping||(l.material.needsUpdate=!0,d=g,u=g.version,p=r.toneMapping),l.layers.enableAll(),_.unshift(l,l.geometry,l.material,0,0,null))}}}function Uc(r,e){let t=r.getParameter(r.MAX_VERTEX_ATTRIBS),n={},i=c(null),s=i,a=!1;function o(m){return r.bindVertexArray(m)}function l(m){return r.deleteVertexArray(m)}function c(m){let g=[],v=[],x=[];for(let T=0;T<t;T++)g[T]=0,v[T]=0,x[T]=0;return{geometry:null,program:null,wireframe:!1,newAttributes:g,enabledAttributes:v,attributeDivisors:x,object:m,attributes:{},index:null}}function h(){let m=s.newAttributes;for(let g=0,v=m.length;g<v;g++)m[g]=0}function d(m){u(m,0)}function u(m,g){let v=s.newAttributes,x=s.enabledAttributes,T=s.attributeDivisors;v[m]=1,x[m]===0&&(r.enableVertexAttribArray(m),x[m]=1),T[m]!==g&&(r.vertexAttribDivisor(m,g),T[m]=g)}function p(){let m=s.newAttributes,g=s.enabledAttributes;for(let v=0,x=g.length;v<x;v++)g[v]!==m[v]&&(r.disableVertexAttribArray(v),g[v]=0)}function f(m,g,v,x,T,E,C){C===!0?r.vertexAttribIPointer(m,g,v,T,E):r.vertexAttribPointer(m,g,v,x,T,E)}function y(){_(),a=!0,s!==i&&(s=i,o(s.object))}function _(){i.geometry=null,i.program=null,i.wireframe=!1}return{setup:function(m,g,v,x,T){let E=!1,C=function(F,N,k){let W=k.wireframe===!0,z=n[F.id];z===void 0&&(z={},n[F.id]=z);let j=z[N.id];j===void 0&&(j={},z[N.id]=j);let H=j[W];return H===void 0&&(H=c(r.createVertexArray()),j[W]=H),H}(x,v,g);s!==C&&(s=C,o(s.object)),E=function(F,N,k,W){let z=s.attributes,j=N.attributes,H=0,q=k.getAttributes();for(let K in q)if(q[K].location>=0){let re=z[K],se=j[K];if(se===void 0&&(K==="instanceMatrix"&&F.instanceMatrix&&(se=F.instanceMatrix),K==="instanceColor"&&F.instanceColor&&(se=F.instanceColor)),re===void 0||re.attribute!==se||se&&re.data!==se.data)return!0;H++}return s.attributesNum!==H||s.index!==W}(m,x,v,T),E&&function(F,N,k,W){let z={},j=N.attributes,H=0,q=k.getAttributes();for(let K in q)if(q[K].location>=0){let re=j[K];re===void 0&&(K==="instanceMatrix"&&F.instanceMatrix&&(re=F.instanceMatrix),K==="instanceColor"&&F.instanceColor&&(re=F.instanceColor));let se={};se.attribute=re,re&&re.data&&(se.data=re.data),z[K]=se,H++}s.attributes=z,s.attributesNum=H,s.index=W}(m,x,v,T),T!==null&&e.update(T,r.ELEMENT_ARRAY_BUFFER),(E||a)&&(a=!1,function(F,N,k,W){h();let z=W.attributes,j=k.getAttributes(),H=N.defaultAttributeValues;for(let q in j){let K=j[q];if(K.location>=0){let re=z[q];if(re===void 0&&(q==="instanceMatrix"&&F.instanceMatrix&&(re=F.instanceMatrix),q==="instanceColor"&&F.instanceColor&&(re=F.instanceColor)),re!==void 0){let se=re.normalized,oe=re.itemSize,ge=e.get(re);if(ge===void 0)continue;let Q=ge.buffer,te=ge.type,de=ge.bytesPerElement,ce=te===r.INT||te===r.UNSIGNED_INT||re.gpuType===yo;if(re.isInterleavedBufferAttribute){let R=re.data,b=R.stride,D=re.offset;if(R.isInstancedInterleavedBuffer){for(let V=0;V<K.locationSize;V++)u(K.location+V,R.meshPerAttribute);F.isInstancedMesh!==!0&&W._maxInstanceCount===void 0&&(W._maxInstanceCount=R.meshPerAttribute*R.count)}else for(let V=0;V<K.locationSize;V++)d(K.location+V);r.bindBuffer(r.ARRAY_BUFFER,Q);for(let V=0;V<K.locationSize;V++)f(K.location+V,oe/K.locationSize,te,se,b*de,(D+oe/K.locationSize*V)*de,ce)}else{if(re.isInstancedBufferAttribute){for(let R=0;R<K.locationSize;R++)u(K.location+R,re.meshPerAttribute);F.isInstancedMesh!==!0&&W._maxInstanceCount===void 0&&(W._maxInstanceCount=re.meshPerAttribute*re.count)}else for(let R=0;R<K.locationSize;R++)d(K.location+R);r.bindBuffer(r.ARRAY_BUFFER,Q);for(let R=0;R<K.locationSize;R++)f(K.location+R,oe/K.locationSize,te,se,oe*de,oe/K.locationSize*R*de,ce)}}else if(H!==void 0){let se=H[q];if(se!==void 0)switch(se.length){case 2:r.vertexAttrib2fv(K.location,se);break;case 3:r.vertexAttrib3fv(K.location,se);break;case 4:r.vertexAttrib4fv(K.location,se);break;default:r.vertexAttrib1fv(K.location,se)}}}}p()}(m,g,v,x),T!==null&&r.bindBuffer(r.ELEMENT_ARRAY_BUFFER,e.get(T).buffer))},reset:y,resetDefaultState:_,dispose:function(){y();for(let m in n){let g=n[m];for(let v in g){let x=g[v];for(let T in x)l(x[T].object),delete x[T];delete g[v]}delete n[m]}},releaseStatesOfGeometry:function(m){if(n[m.id]===void 0)return;let g=n[m.id];for(let v in g){let x=g[v];for(let T in x)l(x[T].object),delete x[T];delete g[v]}delete n[m.id]},releaseStatesOfProgram:function(m){for(let g in n){let v=n[g];if(v[m.id]===void 0)continue;let x=v[m.id];for(let T in x)l(x[T].object),delete x[T];delete v[m.id]}},initAttributes:h,enableAttribute:d,disableUnusedAttributes:p}}function Dc(r,e,t){let n;function i(s,a,o){o!==0&&(r.drawArraysInstanced(n,s,a,o),t.update(a,n,o))}this.setMode=function(s){n=s},this.render=function(s,a){r.drawArrays(n,s,a),t.update(a,n,1)},this.renderInstances=i,this.renderMultiDraw=function(s,a,o){if(o===0)return;e.get("WEBGL_multi_draw").multiDrawArraysWEBGL(n,s,0,a,0,o);let l=0;for(let c=0;c<o;c++)l+=a[c];t.update(l,n,1)},this.renderMultiDrawInstances=function(s,a,o,l){if(o===0)return;let c=e.get("WEBGL_multi_draw");if(c===null)for(let h=0;h<s.length;h++)i(s[h],a[h],l[h]);else{c.multiDrawArraysInstancedWEBGL(n,s,0,a,0,l,0,o);let h=0;for(let d=0;d<o;d++)h+=a[d];for(let d=0;d<l.length;d++)t.update(h,n,l[d])}}}function Nc(r,e,t,n){let i;function s(u){if(u==="highp"){if(r.getShaderPrecisionFormat(r.VERTEX_SHADER,r.HIGH_FLOAT).precision>0&&r.getShaderPrecisionFormat(r.FRAGMENT_SHADER,r.HIGH_FLOAT).precision>0)return"highp";u="mediump"}return u==="mediump"&&r.getShaderPrecisionFormat(r.VERTEX_SHADER,r.MEDIUM_FLOAT).precision>0&&r.getShaderPrecisionFormat(r.FRAGMENT_SHADER,r.MEDIUM_FLOAT).precision>0?"mediump":"lowp"}let a=t.precision!==void 0?t.precision:"highp",o=s(a);o!==a&&(console.warn("THREE.WebGLRenderer:",a,"not supported, using",o,"instead."),a=o);let l=t.logarithmicDepthBuffer===!0,c=t.reverseDepthBuffer===!0&&e.has("EXT_clip_control");if(c===!0){let u=e.get("EXT_clip_control");u.clipControlEXT(u.LOWER_LEFT_EXT,u.ZERO_TO_ONE_EXT)}let h=r.getParameter(r.MAX_TEXTURE_IMAGE_UNITS),d=r.getParameter(r.MAX_VERTEX_TEXTURE_IMAGE_UNITS);return{isWebGL2:!0,getMaxAnisotropy:function(){if(i!==void 0)return i;if(e.has("EXT_texture_filter_anisotropic")===!0){let u=e.get("EXT_texture_filter_anisotropic");i=r.getParameter(u.MAX_TEXTURE_MAX_ANISOTROPY_EXT)}else i=0;return i},getMaxPrecision:s,textureFormatReadable:function(u){return u===Ft||n.convert(u)===r.getParameter(r.IMPLEMENTATION_COLOR_READ_FORMAT)},textureTypeReadable:function(u){let p=u===pr&&(e.has("EXT_color_buffer_half_float")||e.has("EXT_color_buffer_float"));return!(u!==cn&&n.convert(u)!==r.getParameter(r.IMPLEMENTATION_COLOR_READ_TYPE)&&u!==Yt&&!p)},precision:a,logarithmicDepthBuffer:l,reverseDepthBuffer:c,maxTextures:h,maxVertexTextures:d,maxTextureSize:r.getParameter(r.MAX_TEXTURE_SIZE),maxCubemapSize:r.getParameter(r.MAX_CUBE_MAP_TEXTURE_SIZE),maxAttributes:r.getParameter(r.MAX_VERTEX_ATTRIBS),maxVertexUniforms:r.getParameter(r.MAX_VERTEX_UNIFORM_VECTORS),maxVaryings:r.getParameter(r.MAX_VARYING_VECTORS),maxFragmentUniforms:r.getParameter(r.MAX_FRAGMENT_UNIFORM_VECTORS),vertexTextures:d>0,maxSamples:r.getParameter(r.MAX_SAMPLES)}}function Oc(r){let e=this,t=null,n=0,i=!1,s=!1,a=new ln,o=new Re,l={value:null,needsUpdate:!1};function c(h,d,u,p){let f=h!==null?h.length:0,y=null;if(f!==0){if(y=l.value,p!==!0||y===null){let _=u+4*f,m=d.matrixWorldInverse;o.getNormalMatrix(m),(y===null||y.length<_)&&(y=new Float32Array(_));for(let g=0,v=u;g!==f;++g,v+=4)a.copy(h[g]).applyMatrix4(m,o),a.normal.toArray(y,v),y[v+3]=a.constant}l.value=y,l.needsUpdate=!0}return e.numPlanes=f,e.numIntersection=0,y}this.uniform=l,this.numPlanes=0,this.numIntersection=0,this.init=function(h,d){let u=h.length!==0||d||n!==0||i;return i=d,n=h.length,u},this.beginShadows=function(){s=!0,c(null)},this.endShadows=function(){s=!1},this.setGlobalState=function(h,d){t=c(h,d,0)},this.setState=function(h,d,u){let p=h.clippingPlanes,f=h.clipIntersection,y=h.clipShadows,_=r.get(h);if(!i||p===null||p.length===0||s&&!y)s?c(null):function(){l.value!==t&&(l.value=t,l.needsUpdate=n>0),e.numPlanes=n,e.numIntersection=0}();else{let m=s?0:n,g=4*m,v=_.clippingState||null;l.value=v,v=c(p,d,g,u);for(let x=0;x!==g;++x)v[x]=t[x];_.clippingState=v,this.numIntersection=f?this.numPlanes:0,this.numPlanes+=m}}}function Fc(r){let e=new WeakMap;function t(i,s){return s===Vs?i.mapping=Ti:s===Gs&&(i.mapping=Ei),i}function n(i){let s=i.target;s.removeEventListener("dispose",n);let a=e.get(s);a!==void 0&&(e.delete(s),a.dispose())}return{get:function(i){if(i&&i.isTexture){let s=i.mapping;if(s===Vs||s===Gs){if(e.has(i))return t(e.get(i).texture,i.mapping);{let a=i.image;if(a&&a.height>0){let o=new wa(a.height);return o.fromEquirectangularTexture(r,i),e.set(i,o),i.addEventListener("dispose",n),t(o.texture,i.mapping)}return null}}}return i},dispose:function(){e=new WeakMap}}}var b0=class extends sr{constructor(e=-1,t=1,n=1,i=-1,s=.1,a=2e3){super(),this.isOrthographicCamera=!0,this.type="OrthographicCamera",this.zoom=1,this.view=null,this.left=e,this.right=t,this.top=n,this.bottom=i,this.near=s,this.far=a,this.updateProjectionMatrix()}copy(e,t){return super.copy(e,t),this.left=e.left,this.right=e.right,this.top=e.top,this.bottom=e.bottom,this.near=e.near,this.far=e.far,this.zoom=e.zoom,this.view=e.view===null?null:Object.assign({},e.view),this}setViewOffset(e,t,n,i,s,a){this.view===null&&(this.view={enabled:!0,fullWidth:1,fullHeight:1,offsetX:0,offsetY:0,width:1,height:1}),this.view.enabled=!0,this.view.fullWidth=e,this.view.fullHeight=t,this.view.offsetX=n,this.view.offsetY=i,this.view.width=s,this.view.height=a,this.updateProjectionMatrix()}clearViewOffset(){this.view!==null&&(this.view.enabled=!1),this.updateProjectionMatrix()}updateProjectionMatrix(){let e=(this.right-this.left)/(2*this.zoom),t=(this.top-this.bottom)/(2*this.zoom),n=(this.right+this.left)/2,i=(this.top+this.bottom)/2,s=n-e,a=n+e,o=i+t,l=i-t;if(this.view!==null&&this.view.enabled){let c=(this.right-this.left)/this.view.fullWidth/this.zoom,h=(this.top-this.bottom)/this.view.fullHeight/this.zoom;s+=c*this.view.offsetX,a=s+c*this.view.width,o-=h*this.view.offsetY,l=o-h*this.view.height}this.projectionMatrix.makeOrthographic(s,a,o,l,this.near,this.far,this.coordinateSystem),this.projectionMatrixInverse.copy(this.projectionMatrix).invert()}toJSON(e){let t=super.toJSON(e);return t.object.zoom=this.zoom,t.object.left=this.left,t.object.right=this.right,t.object.top=this.top,t.object.bottom=this.bottom,t.object.near=this.near,t.object.far=this.far,this.view!==null&&(t.object.view=Object.assign({},this.view)),t}},E1=[.125,.215,.35,.446,.526,.582],Zi=20,As=new b0,A1=new Ee,Rs=null,Cs=0,Ps=0,Is=!1,Gn=(1+Math.sqrt(5))/2,_i=1/Gn,R1=[new w(-Gn,_i,0),new w(Gn,_i,0),new w(-_i,0,Gn),new w(_i,0,Gn),new w(0,Gn,-_i),new w(0,Gn,_i),new w(-1,1,-1),new w(1,1,-1),new w(-1,1,1),new w(1,1,1)],M0=class{constructor(e){this._renderer=e,this._pingPongRenderTarget=null,this._lodMax=0,this._cubeSize=0,this._lodPlanes=[],this._sizeLods=[],this._sigmas=[],this._blurMaterial=null,this._cubemapMaterial=null,this._equirectMaterial=null,this._compileMaterial(this._blurMaterial)}fromScene(e,t=0,n=.1,i=100){Rs=this._renderer.getRenderTarget(),Cs=this._renderer.getActiveCubeFace(),Ps=this._renderer.getActiveMipmapLevel(),Is=this._renderer.xr.enabled,this._renderer.xr.enabled=!1,this._setSize(256);let s=this._allocateTargets();return s.depthBuffer=!0,this._sceneToCubeUV(e,n,i,s),t>0&&this._blur(s,0,0,t),this._applyPMREM(s),this._cleanup(s),s}fromEquirectangular(e,t=null){return this._fromTexture(e,t)}fromCubemap(e,t=null){return this._fromTexture(e,t)}compileCubemapShader(){this._cubemapMaterial===null&&(this._cubemapMaterial=I1(),this._compileMaterial(this._cubemapMaterial))}compileEquirectangularShader(){this._equirectMaterial===null&&(this._equirectMaterial=P1(),this._compileMaterial(this._equirectMaterial))}dispose(){this._dispose(),this._cubemapMaterial!==null&&this._cubemapMaterial.dispose(),this._equirectMaterial!==null&&this._equirectMaterial.dispose()}_setSize(e){this._lodMax=Math.floor(Math.log2(e)),this._cubeSize=Math.pow(2,this._lodMax)}_dispose(){this._blurMaterial!==null&&this._blurMaterial.dispose(),this._pingPongRenderTarget!==null&&this._pingPongRenderTarget.dispose();for(let e=0;e<this._lodPlanes.length;e++)this._lodPlanes[e].dispose()}_cleanup(e){this._renderer.setRenderTarget(Rs,Cs,Ps),this._renderer.xr.enabled=Is,e.scissorTest=!1,jr(e,0,0,e.width,e.height)}_fromTexture(e,t){e.mapping===Ti||e.mapping===Ei?this._setSize(e.image.length===0?16:e.image[0].width||e.image[0].image.width):this._setSize(e.image.width/4),Rs=this._renderer.getRenderTarget(),Cs=this._renderer.getActiveCubeFace(),Ps=this._renderer.getActiveMipmapLevel(),Is=this._renderer.xr.enabled,this._renderer.xr.enabled=!1;let n=t||this._allocateTargets();return this._textureToCubeUV(e,n),this._applyPMREM(n),this._cleanup(n),n}_allocateTargets(){let e=3*Math.max(this._cubeSize,112),t=4*this._cubeSize,n={magFilter:qt,minFilter:qt,generateMipmaps:!1,type:pr,format:Ft,colorSpace:An,depthBuffer:!1},i=C1(e,t,n);if(this._pingPongRenderTarget===null||this._pingPongRenderTarget.width!==e||this._pingPongRenderTarget.height!==t){this._pingPongRenderTarget!==null&&this._dispose(),this._pingPongRenderTarget=C1(e,t,n);let{_lodMax:s}=this;({sizeLods:this._sizeLods,lodPlanes:this._lodPlanes,sigmas:this._sigmas}=function(a){let o=[],l=[],c=[],h=a,d=a-4+1+E1.length;for(let u=0;u<d;u++){let p=Math.pow(2,h);l.push(p);let f=1/p;u>a-4?f=E1[u-a+4-1]:u===0&&(f=0),c.push(f);let y=1/(p-2),_=-y,m=1+y,g=[_,_,m,_,m,m,_,_,m,m,_,m],v=6,x=6,T=3,E=2,C=1,F=new Float32Array(T*x*v),N=new Float32Array(E*x*v),k=new Float32Array(C*x*v);for(let z=0;z<v;z++){let j=z%3*2/3-1,H=z>2?0:-1,q=[j,H,0,j+2/3,H,0,j+2/3,H+1,0,j,H,0,j+2/3,H+1,0,j,H+1,0];F.set(q,T*x*z),N.set(g,E*x*z);let K=[z,z,z,z,z,z];k.set(K,C*x*z)}let W=new Ze;W.setAttribute("position",new yt(F,T)),W.setAttribute("uv",new yt(N,E)),W.setAttribute("faceIndex",new yt(k,C)),o.push(W),h>4&&h--}return{lodPlanes:o,sizeLods:l,sigmas:c}}(s)),this._blurMaterial=function(a,o,l){let c=new Float32Array(Zi),h=new w(0,1,0);return new Zt({name:"SphericalGaussianBlur",defines:{n:Zi,CUBEUV_TEXEL_WIDTH:1/o,CUBEUV_TEXEL_HEIGHT:1/l,CUBEUV_MAX_MIP:`${a}.0`},uniforms:{envMap:{value:null},samples:{value:1},weights:{value:c},latitudinal:{value:!1},dTheta:{value:0},mipInt:{value:0},poleAxis:{value:h}},vertexShader:Ro(),fragmentShader:`

			precision mediump float;
			precision mediump int;

			varying vec3 vOutputDirection;

			uniform sampler2D envMap;
			uniform int samples;
			uniform float weights[ n ];
			uniform bool latitudinal;
			uniform float dTheta;
			uniform float mipInt;
			uniform vec3 poleAxis;

			#define ENVMAP_TYPE_CUBE_UV
			#include <cube_uv_reflection_fragment>

			vec3 getSample( float theta, vec3 axis ) {

				float cosTheta = cos( theta );
				// Rodrigues' axis-angle rotation
				vec3 sampleDirection = vOutputDirection * cosTheta
					+ cross( axis, vOutputDirection ) * sin( theta )
					+ axis * dot( axis, vOutputDirection ) * ( 1.0 - cosTheta );

				return bilinearCubeUV( envMap, sampleDirection, mipInt );

			}

			void main() {

				vec3 axis = latitudinal ? poleAxis : cross( poleAxis, vOutputDirection );

				if ( all( equal( axis, vec3( 0.0 ) ) ) ) {

					axis = vec3( vOutputDirection.z, 0.0, - vOutputDirection.x );

				}

				axis = normalize( axis );

				gl_FragColor = vec4( 0.0, 0.0, 0.0, 1.0 );
				gl_FragColor.rgb += weights[ 0 ] * getSample( 0.0, axis );

				for ( int i = 1; i < n; i++ ) {

					if ( i >= samples ) {

						break;

					}

					float theta = dTheta * float( i );
					gl_FragColor.rgb += weights[ i ] * getSample( -1.0 * theta, axis );
					gl_FragColor.rgb += weights[ i ] * getSample( theta, axis );

				}

			}
		`,blending:0,depthTest:!1,depthWrite:!1})}(s,e,t)}return i}_compileMaterial(e){let t=new st(this._lodPlanes[0],e);this._renderer.compile(t,As)}_sceneToCubeUV(e,t,n,i){let s=new ut(90,1,t,n),a=[1,-1,1,1,1,1],o=[1,1,1,-1,-1,-1],l=this._renderer,c=l.autoClear,h=l.toneMapping;l.getClearColor(A1),l.toneMapping=Sn,l.autoClear=!1;let d=new Zn({name:"PMREM.Background",side:mt,depthWrite:!1,depthTest:!1}),u=new st(new un,d),p=!1,f=e.background;f?f.isColor&&(d.color.copy(f),e.background=null,p=!0):(d.color.copy(A1),p=!0);for(let y=0;y<6;y++){let _=y%3;_===0?(s.up.set(0,a[y],0),s.lookAt(o[y],0,0)):_===1?(s.up.set(0,0,a[y]),s.lookAt(0,o[y],0)):(s.up.set(0,a[y],0),s.lookAt(0,0,o[y]));let m=this._cubeSize;jr(i,_*m,y>2?m:0,m,m),l.setRenderTarget(i),p&&l.render(u,s),l.render(e,s)}u.geometry.dispose(),u.material.dispose(),l.toneMapping=h,l.autoClear=c,e.background=f}_textureToCubeUV(e,t){let n=this._renderer,i=e.mapping===Ti||e.mapping===Ei;i?(this._cubemapMaterial===null&&(this._cubemapMaterial=I1()),this._cubemapMaterial.uniforms.flipEnvMap.value=e.isRenderTargetTexture===!1?-1:1):this._equirectMaterial===null&&(this._equirectMaterial=P1());let s=i?this._cubemapMaterial:this._equirectMaterial,a=new st(this._lodPlanes[0],s);s.uniforms.envMap.value=e;let o=this._cubeSize;jr(t,0,0,3*o,2*o),n.setRenderTarget(t),n.render(a,As)}_applyPMREM(e){let t=this._renderer,n=t.autoClear;t.autoClear=!1;let i=this._lodPlanes.length;for(let s=1;s<i;s++){let a=Math.sqrt(this._sigmas[s]*this._sigmas[s]-this._sigmas[s-1]*this._sigmas[s-1]),o=R1[(i-s-1)%R1.length];this._blur(e,s-1,s,a,o)}t.autoClear=n}_blur(e,t,n,i,s){let a=this._pingPongRenderTarget;this._halfBlur(e,a,t,n,i,"latitudinal",s),this._halfBlur(a,e,n,n,i,"longitudinal",s)}_halfBlur(e,t,n,i,s,a,o){let l=this._renderer,c=this._blurMaterial;a!=="latitudinal"&&a!=="longitudinal"&&console.error("blur direction must be either latitudinal or longitudinal!");let h=new st(this._lodPlanes[i],c),d=c.uniforms,u=this._sizeLods[n]-1,p=isFinite(s)?Math.PI/(2*u):2*Math.PI/39,f=s/p,y=isFinite(s)?1+Math.floor(3*f):Zi;y>Zi&&console.warn(`sigmaRadians, ${s}, is too large and will clip, as it requested ${y} samples when the maximum is set to 20`);let _=[],m=0;for(let x=0;x<Zi;++x){let T=x/f,E=Math.exp(-T*T/2);_.push(E),x===0?m+=E:x<y&&(m+=2*E)}for(let x=0;x<_.length;x++)_[x]=_[x]/m;d.envMap.value=e.texture,d.samples.value=y,d.weights.value=_,d.latitudinal.value=a==="latitudinal",o&&(d.poleAxis.value=o);let{_lodMax:g}=this;d.dTheta.value=p,d.mipInt.value=g-n;let v=this._sizeLods[i];jr(t,3*v*(i>g-4?i-g+4:0),4*(this._cubeSize-v),3*v,2*v),l.setRenderTarget(t),l.render(h,As)}};function C1(r,e,t){let n=new hn(r,e,t);return n.texture.mapping=H0,n.texture.name="PMREM.cubeUv",n.scissorTest=!0,n}function jr(r,e,t,n,i){r.viewport.set(e,t,n,i),r.scissor.set(e,t,n,i)}function P1(){return new Zt({name:"EquirectangularToCubeUV",uniforms:{envMap:{value:null}},vertexShader:Ro(),fragmentShader:`

			precision mediump float;
			precision mediump int;

			varying vec3 vOutputDirection;

			uniform sampler2D envMap;

			#include <common>

			void main() {

				vec3 outputDirection = normalize( vOutputDirection );
				vec2 uv = equirectUv( outputDirection );

				gl_FragColor = vec4( texture2D ( envMap, uv ).rgb, 1.0 );

			}
		`,blending:0,depthTest:!1,depthWrite:!1})}function I1(){return new Zt({name:"CubemapToCubeUV",uniforms:{envMap:{value:null},flipEnvMap:{value:-1}},vertexShader:Ro(),fragmentShader:`

			precision mediump float;
			precision mediump int;

			uniform float flipEnvMap;

			varying vec3 vOutputDirection;

			uniform samplerCube envMap;

			void main() {

				gl_FragColor = textureCube( envMap, vec3( flipEnvMap * vOutputDirection.x, vOutputDirection.yz ) );

			}
		`,blending:0,depthTest:!1,depthWrite:!1})}function Ro(){return`

		precision mediump float;
		precision mediump int;

		attribute float faceIndex;

		varying vec3 vOutputDirection;

		// RH coordinate system; PMREM face-indexing convention
		vec3 getDirection( vec2 uv, float face ) {

			uv = 2.0 * uv - 1.0;

			vec3 direction = vec3( uv, 1.0 );

			if ( face == 0.0 ) {

				direction = direction.zyx; // ( 1, v, u ) pos x

			} else if ( face == 1.0 ) {

				direction = direction.xzy;
				direction.xz *= -1.0; // ( -u, 1, -v ) pos y

			} else if ( face == 2.0 ) {

				direction.x *= -1.0; // ( -u, v, 1 ) pos z

			} else if ( face == 3.0 ) {

				direction = direction.zyx;
				direction.xz *= -1.0; // ( -1, v, -u ) neg x

			} else if ( face == 4.0 ) {

				direction = direction.xzy;
				direction.xy *= -1.0; // ( -u, -1, v ) neg y

			} else if ( face == 5.0 ) {

				direction.z *= -1.0; // ( u, v, -1 ) neg z

			}

			return direction;

		}

		void main() {

			vOutputDirection = getDirection( uv, faceIndex );
			gl_Position = vec4( position, 1.0 );

		}
	`}function Bc(r){let e=new WeakMap,t=null;function n(i){let s=i.target;s.removeEventListener("dispose",n);let a=e.get(s);a!==void 0&&(e.delete(s),a.dispose())}return{get:function(i){if(i&&i.isTexture){let s=i.mapping,a=s===Vs||s===Gs,o=s===Ti||s===Ei;if(a||o){let l=e.get(i),c=l!==void 0?l.texture.pmremVersion:0;if(i.isRenderTargetTexture&&i.pmremVersion!==c)return t===null&&(t=new M0(r)),l=a?t.fromEquirectangular(i,l):t.fromCubemap(i,l),l.texture.pmremVersion=i.pmremVersion,e.set(i,l),l.texture;if(l!==void 0)return l.texture;{let h=i.image;return a&&h&&h.height>0||o&&h&&function(d){let u=0,p=6;for(let f=0;f<p;f++)d[f]!==void 0&&u++;return u===p}(h)?(t===null&&(t=new M0(r)),l=a?t.fromEquirectangular(i):t.fromCubemap(i),l.texture.pmremVersion=i.pmremVersion,e.set(i,l),i.addEventListener("dispose",n),l.texture):null}}}return i},dispose:function(){e=new WeakMap,t!==null&&(t.dispose(),t=null)}}}function zc(r){let e={};function t(n){if(e[n]!==void 0)return e[n];let i;switch(n){case"WEBGL_depth_texture":i=r.getExtension("WEBGL_depth_texture")||r.getExtension("MOZ_WEBGL_depth_texture")||r.getExtension("WEBKIT_WEBGL_depth_texture");break;case"EXT_texture_filter_anisotropic":i=r.getExtension("EXT_texture_filter_anisotropic")||r.getExtension("MOZ_EXT_texture_filter_anisotropic")||r.getExtension("WEBKIT_EXT_texture_filter_anisotropic");break;case"WEBGL_compressed_texture_s3tc":i=r.getExtension("WEBGL_compressed_texture_s3tc")||r.getExtension("MOZ_WEBGL_compressed_texture_s3tc")||r.getExtension("WEBKIT_WEBGL_compressed_texture_s3tc");break;case"WEBGL_compressed_texture_pvrtc":i=r.getExtension("WEBGL_compressed_texture_pvrtc")||r.getExtension("WEBKIT_WEBGL_compressed_texture_pvrtc");break;default:i=r.getExtension(n)}return e[n]=i,i}return{has:function(n){return t(n)!==null},init:function(){t("EXT_color_buffer_float"),t("WEBGL_clip_cull_distance"),t("OES_texture_float_linear"),t("EXT_color_buffer_half_float"),t("WEBGL_multisampled_render_to_texture"),t("WEBGL_render_shared_exponent")},get:function(n){let i=t(n);return i===null&&l0("THREE.WebGLRenderer: "+n+" extension not supported."),i}}}function kc(r,e,t,n){let i={},s=new WeakMap;function a(l){let c=l.target;c.index!==null&&e.remove(c.index);for(let d in c.attributes)e.remove(c.attributes[d]);for(let d in c.morphAttributes){let u=c.morphAttributes[d];for(let p=0,f=u.length;p<f;p++)e.remove(u[p])}c.removeEventListener("dispose",a),delete i[c.id];let h=s.get(c);h&&(e.remove(h),s.delete(c)),n.releaseStatesOfGeometry(c),c.isInstancedBufferGeometry===!0&&delete c._maxInstanceCount,t.memory.geometries--}function o(l){let c=[],h=l.index,d=l.attributes.position,u=0;if(h!==null){let y=h.array;u=h.version;for(let _=0,m=y.length;_<m;_+=3){let g=y[_+0],v=y[_+1],x=y[_+2];c.push(g,v,v,x,x,g)}}else{if(d===void 0)return;{let y=d.array;u=d.version;for(let _=0,m=y.length/3-1;_<m;_+=3){let g=_+0,v=_+1,x=_+2;c.push(g,v,v,x,x,g)}}}let p=new(vl(c)?x0:_0)(c,1);p.version=u;let f=s.get(l);f&&e.remove(f),s.set(l,p)}return{get:function(l,c){return i[c.id]===!0||(c.addEventListener("dispose",a),i[c.id]=!0,t.memory.geometries++),c},update:function(l){let c=l.attributes;for(let d in c)e.update(c[d],r.ARRAY_BUFFER);let h=l.morphAttributes;for(let d in h){let u=h[d];for(let p=0,f=u.length;p<f;p++)e.update(u[p],r.ARRAY_BUFFER)}},getWireframeAttribute:function(l){let c=s.get(l);if(c){let h=l.index;h!==null&&c.version<h.version&&o(l)}else o(l);return s.get(l)}}}function Hc(r,e,t){let n,i,s;function a(o,l,c){c!==0&&(r.drawElementsInstanced(n,l,i,o*s,c),t.update(l,n,c))}this.setMode=function(o){n=o},this.setIndex=function(o){i=o.type,s=o.bytesPerElement},this.render=function(o,l){r.drawElements(n,l,i,o*s),t.update(l,n,1)},this.renderInstances=a,this.renderMultiDraw=function(o,l,c){if(c===0)return;e.get("WEBGL_multi_draw").multiDrawElementsWEBGL(n,l,0,i,o,0,c);let h=0;for(let d=0;d<c;d++)h+=l[d];t.update(h,n,1)},this.renderMultiDrawInstances=function(o,l,c,h){if(c===0)return;let d=e.get("WEBGL_multi_draw");if(d===null)for(let u=0;u<o.length;u++)a(o[u]/s,l[u],h[u]);else{d.multiDrawElementsInstancedWEBGL(n,l,0,i,o,0,h,0,c);let u=0;for(let p=0;p<c;p++)u+=l[p];for(let p=0;p<h.length;p++)t.update(u,n,h[p])}}}function Vc(r){let e={frame:0,calls:0,triangles:0,points:0,lines:0};return{memory:{geometries:0,textures:0},render:e,programs:null,autoReset:!0,reset:function(){e.calls=0,e.triangles=0,e.points=0,e.lines=0},update:function(t,n,i){switch(e.calls++,n){case r.TRIANGLES:e.triangles+=i*(t/3);break;case r.LINES:e.lines+=i*(t/2);break;case r.LINE_STRIP:e.lines+=i*(t-1);break;case r.LINE_LOOP:e.lines+=i*t;break;case r.POINTS:e.points+=i*t;break;default:console.error("THREE.WebGLInfo: Unknown draw mode:",n)}}}}function Gc(r,e,t){let n=new WeakMap,i=new We;return{update:function(s,a,o){let l=s.morphTargetInfluences,c=a.morphAttributes.position||a.morphAttributes.normal||a.morphAttributes.color,h=c!==void 0?c.length:0,d=n.get(a);if(d===void 0||d.count!==h){let F=function(){E.dispose(),n.delete(a),a.removeEventListener("dispose",F)};d!==void 0&&d.texture.dispose();let u=a.morphAttributes.position!==void 0,p=a.morphAttributes.normal!==void 0,f=a.morphAttributes.color!==void 0,y=a.morphAttributes.position||[],_=a.morphAttributes.normal||[],m=a.morphAttributes.color||[],g=0;u===!0&&(g=1),p===!0&&(g=2),f===!0&&(g=3);let v=a.attributes.position.count*g,x=1;v>e.maxTextureSize&&(x=Math.ceil(v/e.maxTextureSize),v=e.maxTextureSize);let T=new Float32Array(v*x*4*h),E=new g0(T,v,x,h);E.type=Yt,E.needsUpdate=!0;let C=4*g;for(let N=0;N<h;N++){let k=y[N],W=_[N],z=m[N],j=v*x*4*N;for(let H=0;H<k.count;H++){let q=H*C;u===!0&&(i.fromBufferAttribute(k,H),T[j+q+0]=i.x,T[j+q+1]=i.y,T[j+q+2]=i.z,T[j+q+3]=0),p===!0&&(i.fromBufferAttribute(W,H),T[j+q+4]=i.x,T[j+q+5]=i.y,T[j+q+6]=i.z,T[j+q+7]=0),f===!0&&(i.fromBufferAttribute(z,H),T[j+q+8]=i.x,T[j+q+9]=i.y,T[j+q+10]=i.z,T[j+q+11]=z.itemSize===4?i.w:1)}}d={count:h,texture:E,size:new ne(v,x)},n.set(a,d),a.addEventListener("dispose",F)}if(s.isInstancedMesh===!0&&s.morphTexture!==null)o.getUniforms().setValue(r,"morphTexture",s.morphTexture,t);else{let u=0;for(let f=0;f<l.length;f++)u+=l[f];let p=a.morphTargetsRelative?1:1-u;o.getUniforms().setValue(r,"morphTargetBaseInfluence",p),o.getUniforms().setValue(r,"morphTargetInfluences",l)}o.getUniforms().setValue(r,"morphTargetsTexture",d.texture,t),o.getUniforms().setValue(r,"morphTargetsTextureSize",d.size)}}}function Wc(r,e,t,n){let i=new WeakMap;function s(a){let o=a.target;o.removeEventListener("dispose",s),t.remove(o.instanceMatrix),o.instanceColor!==null&&t.remove(o.instanceColor)}return{update:function(a){let o=n.render.frame,l=a.geometry,c=e.get(a,l);if(i.get(c)!==o&&(e.update(c),i.set(c,o)),a.isInstancedMesh&&(a.hasEventListener("dispose",s)===!1&&a.addEventListener("dispose",s),i.get(a)!==o&&(t.update(a.instanceMatrix,r.ARRAY_BUFFER),a.instanceColor!==null&&t.update(a.instanceColor,r.ARRAY_BUFFER),i.set(a,o))),a.isSkinnedMesh){let h=a.skeleton;i.get(h)!==o&&(h.update(),i.set(h,o))}return c},dispose:function(){i=new WeakMap}}}var S0=class extends xt{constructor(e,t,n,i,s,a,o,l,c,h=1026){if(h!==rr&&h!==Ri)throw new Error("DepthTexture format must be either THREE.DepthFormat or THREE.DepthStencilFormat");n===void 0&&h===rr&&(n=qn),n===void 0&&h===Ri&&(n=Ai),super(null,i,s,a,o,l,h,n,c),this.isDepthTexture=!0,this.image={width:e,height:t},this.magFilter=o!==void 0?o:Et,this.minFilter=l!==void 0?l:Et,this.flipY=!1,this.generateMipmaps=!1,this.compareFunction=null}copy(e){return super.copy(e),this.compareFunction=e.compareFunction,this}toJSON(e){let t=super.toJSON(e);return this.compareFunction!==null&&(t.compareFunction=this.compareFunction),t}},bl=new xt,L1=new S0(1,1),Ml=new g0,Sl=new Ma,wl=new y0,U1=[],D1=[],N1=new Float32Array(16),O1=new Float32Array(9),F1=new Float32Array(4);function Ni(r,e,t){let n=r[0];if(n<=0||n>0)return r;let i=e*t,s=U1[i];if(s===void 0&&(s=new Float32Array(i),U1[i]=s),e!==0){n.toArray(s,0);for(let a=1,o=0;a!==e;++a)o+=t,r[a].toArray(s,o)}return s}function et(r,e){if(r.length!==e.length)return!1;for(let t=0,n=r.length;t<n;t++)if(r[t]!==e[t])return!1;return!0}function tt(r,e){for(let t=0,n=e.length;t<n;t++)r[t]=e[t]}function G0(r,e){let t=D1[e];t===void 0&&(t=new Int32Array(e),D1[e]=t);for(let n=0;n!==e;++n)t[n]=r.allocateTextureUnit();return t}function Xc(r,e){let t=this.cache;t[0]!==e&&(r.uniform1f(this.addr,e),t[0]=e)}function jc(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y||(r.uniform2f(this.addr,e.x,e.y),t[0]=e.x,t[1]=e.y);else{if(et(t,e))return;r.uniform2fv(this.addr,e),tt(t,e)}}function qc(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y&&t[2]===e.z||(r.uniform3f(this.addr,e.x,e.y,e.z),t[0]=e.x,t[1]=e.y,t[2]=e.z);else if(e.r!==void 0)t[0]===e.r&&t[1]===e.g&&t[2]===e.b||(r.uniform3f(this.addr,e.r,e.g,e.b),t[0]=e.r,t[1]=e.g,t[2]=e.b);else{if(et(t,e))return;r.uniform3fv(this.addr,e),tt(t,e)}}function Yc(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y&&t[2]===e.z&&t[3]===e.w||(r.uniform4f(this.addr,e.x,e.y,e.z,e.w),t[0]=e.x,t[1]=e.y,t[2]=e.z,t[3]=e.w);else{if(et(t,e))return;r.uniform4fv(this.addr,e),tt(t,e)}}function Zc(r,e){let t=this.cache,n=e.elements;if(n===void 0){if(et(t,e))return;r.uniformMatrix2fv(this.addr,!1,e),tt(t,e)}else{if(et(t,n))return;F1.set(n),r.uniformMatrix2fv(this.addr,!1,F1),tt(t,n)}}function Jc(r,e){let t=this.cache,n=e.elements;if(n===void 0){if(et(t,e))return;r.uniformMatrix3fv(this.addr,!1,e),tt(t,e)}else{if(et(t,n))return;O1.set(n),r.uniformMatrix3fv(this.addr,!1,O1),tt(t,n)}}function Kc(r,e){let t=this.cache,n=e.elements;if(n===void 0){if(et(t,e))return;r.uniformMatrix4fv(this.addr,!1,e),tt(t,e)}else{if(et(t,n))return;N1.set(n),r.uniformMatrix4fv(this.addr,!1,N1),tt(t,n)}}function $c(r,e){let t=this.cache;t[0]!==e&&(r.uniform1i(this.addr,e),t[0]=e)}function Qc(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y||(r.uniform2i(this.addr,e.x,e.y),t[0]=e.x,t[1]=e.y);else{if(et(t,e))return;r.uniform2iv(this.addr,e),tt(t,e)}}function eh(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y&&t[2]===e.z||(r.uniform3i(this.addr,e.x,e.y,e.z),t[0]=e.x,t[1]=e.y,t[2]=e.z);else{if(et(t,e))return;r.uniform3iv(this.addr,e),tt(t,e)}}function th(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y&&t[2]===e.z&&t[3]===e.w||(r.uniform4i(this.addr,e.x,e.y,e.z,e.w),t[0]=e.x,t[1]=e.y,t[2]=e.z,t[3]=e.w);else{if(et(t,e))return;r.uniform4iv(this.addr,e),tt(t,e)}}function nh(r,e){let t=this.cache;t[0]!==e&&(r.uniform1ui(this.addr,e),t[0]=e)}function ih(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y||(r.uniform2ui(this.addr,e.x,e.y),t[0]=e.x,t[1]=e.y);else{if(et(t,e))return;r.uniform2uiv(this.addr,e),tt(t,e)}}function rh(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y&&t[2]===e.z||(r.uniform3ui(this.addr,e.x,e.y,e.z),t[0]=e.x,t[1]=e.y,t[2]=e.z);else{if(et(t,e))return;r.uniform3uiv(this.addr,e),tt(t,e)}}function sh(r,e){let t=this.cache;if(e.x!==void 0)t[0]===e.x&&t[1]===e.y&&t[2]===e.z&&t[3]===e.w||(r.uniform4ui(this.addr,e.x,e.y,e.z,e.w),t[0]=e.x,t[1]=e.y,t[2]=e.z,t[3]=e.w);else{if(et(t,e))return;r.uniform4uiv(this.addr,e),tt(t,e)}}function ah(r,e,t){let n=this.cache,i=t.allocateTextureUnit(),s;n[0]!==i&&(r.uniform1i(this.addr,i),n[0]=i),this.type===r.SAMPLER_2D_SHADOW?(L1.compareFunction=gl,s=L1):s=bl,t.setTexture2D(e||s,i)}function oh(r,e,t){let n=this.cache,i=t.allocateTextureUnit();n[0]!==i&&(r.uniform1i(this.addr,i),n[0]=i),t.setTexture3D(e||Sl,i)}function lh(r,e,t){let n=this.cache,i=t.allocateTextureUnit();n[0]!==i&&(r.uniform1i(this.addr,i),n[0]=i),t.setTextureCube(e||wl,i)}function ch(r,e,t){let n=this.cache,i=t.allocateTextureUnit();n[0]!==i&&(r.uniform1i(this.addr,i),n[0]=i),t.setTexture2DArray(e||Ml,i)}function hh(r,e){r.uniform1fv(this.addr,e)}function uh(r,e){let t=Ni(e,this.size,2);r.uniform2fv(this.addr,t)}function dh(r,e){let t=Ni(e,this.size,3);r.uniform3fv(this.addr,t)}function ph(r,e){let t=Ni(e,this.size,4);r.uniform4fv(this.addr,t)}function mh(r,e){let t=Ni(e,this.size,4);r.uniformMatrix2fv(this.addr,!1,t)}function fh(r,e){let t=Ni(e,this.size,9);r.uniformMatrix3fv(this.addr,!1,t)}function gh(r,e){let t=Ni(e,this.size,16);r.uniformMatrix4fv(this.addr,!1,t)}function vh(r,e){r.uniform1iv(this.addr,e)}function _h(r,e){r.uniform2iv(this.addr,e)}function xh(r,e){r.uniform3iv(this.addr,e)}function yh(r,e){r.uniform4iv(this.addr,e)}function bh(r,e){r.uniform1uiv(this.addr,e)}function Mh(r,e){r.uniform2uiv(this.addr,e)}function Sh(r,e){r.uniform3uiv(this.addr,e)}function wh(r,e){r.uniform4uiv(this.addr,e)}function Th(r,e,t){let n=this.cache,i=e.length,s=G0(t,i);et(n,s)||(r.uniform1iv(this.addr,s),tt(n,s));for(let a=0;a!==i;++a)t.setTexture2D(e[a]||bl,s[a])}function Eh(r,e,t){let n=this.cache,i=e.length,s=G0(t,i);et(n,s)||(r.uniform1iv(this.addr,s),tt(n,s));for(let a=0;a!==i;++a)t.setTexture3D(e[a]||Sl,s[a])}function Ah(r,e,t){let n=this.cache,i=e.length,s=G0(t,i);et(n,s)||(r.uniform1iv(this.addr,s),tt(n,s));for(let a=0;a!==i;++a)t.setTextureCube(e[a]||wl,s[a])}function Rh(r,e,t){let n=this.cache,i=e.length,s=G0(t,i);et(n,s)||(r.uniform1iv(this.addr,s),tt(n,s));for(let a=0;a!==i;++a)t.setTexture2DArray(e[a]||Ml,s[a])}var Ta=class{constructor(e,t,n){this.id=e,this.addr=n,this.cache=[],this.type=t.type,this.setValue=function(i){switch(i){case 5126:return Xc;case 35664:return jc;case 35665:return qc;case 35666:return Yc;case 35674:return Zc;case 35675:return Jc;case 35676:return Kc;case 5124:case 35670:return $c;case 35667:case 35671:return Qc;case 35668:case 35672:return eh;case 35669:case 35673:return th;case 5125:return nh;case 36294:return ih;case 36295:return rh;case 36296:return sh;case 35678:case 36198:case 36298:case 36306:case 35682:return ah;case 35679:case 36299:case 36307:return oh;case 35680:case 36300:case 36308:case 36293:return lh;case 36289:case 36303:case 36311:case 36292:return ch}}(t.type)}},Ea=class{constructor(e,t,n){this.id=e,this.addr=n,this.cache=[],this.type=t.type,this.size=t.size,this.setValue=function(i){switch(i){case 5126:return hh;case 35664:return uh;case 35665:return dh;case 35666:return ph;case 35674:return mh;case 35675:return fh;case 35676:return gh;case 5124:case 35670:return vh;case 35667:case 35671:return _h;case 35668:case 35672:return xh;case 35669:case 35673:return yh;case 5125:return bh;case 36294:return Mh;case 36295:return Sh;case 36296:return wh;case 35678:case 36198:case 36298:case 36306:case 35682:return Th;case 35679:case 36299:case 36307:return Eh;case 35680:case 36300:case 36308:case 36293:return Ah;case 36289:case 36303:case 36311:case 36292:return Rh}}(t.type)}},Aa=class{constructor(e){this.id=e,this.seq=[],this.map={}}setValue(e,t,n){let i=this.seq;for(let s=0,a=i.length;s!==a;++s){let o=i[s];o.setValue(e,t[o.id],n)}}},Ls=/(\w+)(\])?(\[|\.)?/g;function B1(r,e){r.seq.push(e),r.map[e.id]=e}function Ch(r,e,t){let n=r.name,i=n.length;for(Ls.lastIndex=0;;){let s=Ls.exec(n),a=Ls.lastIndex,o=s[1],l=s[2]==="]",c=s[3];if(l&&(o|=0),c===void 0||c==="["&&a+2===i){B1(t,c===void 0?new Ta(o,r,e):new Ea(o,r,e));break}{let h=t.map[o];h===void 0&&(h=new Aa(o),B1(t,h)),t=h}}}var wi=class{constructor(e,t){this.seq=[],this.map={};let n=e.getProgramParameter(t,e.ACTIVE_UNIFORMS);for(let i=0;i<n;++i){let s=e.getActiveUniform(t,i);Ch(s,e.getUniformLocation(t,s.name),this)}}setValue(e,t,n,i){let s=this.map[t];s!==void 0&&s.setValue(e,n,i)}setOptional(e,t,n){let i=t[n];i!==void 0&&this.setValue(e,n,i)}static upload(e,t,n,i){for(let s=0,a=t.length;s!==a;++s){let o=t[s],l=n[o.id];l.needsUpdate!==!1&&o.setValue(e,l.value,i)}}static seqWithValue(e,t){let n=[];for(let i=0,s=e.length;i!==s;++i){let a=e[i];a.id in t&&n.push(a)}return n}};function z1(r,e,t){let n=r.createShader(e);return r.shaderSource(n,t),r.compileShader(n),n}var Ph=37297,Ih=0;function k1(r,e,t){let n=r.getShaderParameter(e,r.COMPILE_STATUS),i=r.getShaderInfoLog(e).trim();if(n&&i==="")return"";let s=/ERROR: 0:(\d+)/.exec(i);if(s){let a=parseInt(s[1]);return t.toUpperCase()+`

`+i+`

`+function(o,l){let c=o.split(`
`),h=[],d=Math.max(l-6,0),u=Math.min(l+6,c.length);for(let p=d;p<u;p++){let f=p+1;h.push(`${f===l?">":" "} ${f}: ${c[p]}`)}return h.join(`
`)}(r.getShaderSource(e),a)}return i}function Lh(r,e){let t=function(n){let i=Fe.getPrimaries(Fe.workingColorSpace),s=Fe.getPrimaries(n),a;switch(i===s?a="":i===d0&&s===u0?a="LinearDisplayP3ToLinearSRGB":i===u0&&s===d0&&(a="LinearSRGBToLinearDisplayP3"),n){case An:case V0:return[a,"LinearTransferOETF"];case Xt:case Ao:return[a,"sRGBTransferOETF"];default:return console.warn("THREE.WebGLProgram: Unsupported color space:",n),[a,"LinearTransferOETF"]}}(e);return`vec4 ${r}( vec4 value ) { return ${t[0]}( ${t[1]}( value ) ); }`}function Uh(r,e){let t;switch(e){case rc:t="Linear";break;case sc:t="Reinhard";break;case ac:t="Cineon";break;case oc:t="ACESFilmic";break;case cc:t="AgX";break;case hc:t="Neutral";break;case lc:t="Custom";break;default:console.warn("THREE.WebGLProgram: Unsupported toneMapping:",e),t="Linear"}return"vec3 "+r+"( vec3 color ) { return "+t+"ToneMapping( color ); }"}var qr=new w;function Dh(){return Fe.getLuminanceCoefficients(qr),["float luminance( const in vec3 rgb ) {",`	const vec3 weights = vec3( ${qr.x.toFixed(4)}, ${qr.y.toFixed(4)}, ${qr.z.toFixed(4)} );`,"	return dot( weights, rgb );","}"].join(`
`)}function Ji(r){return r!==""}function H1(r,e){let t=e.numSpotLightShadows+e.numSpotLightMaps-e.numSpotLightShadowsWithMaps;return r.replace(/NUM_DIR_LIGHTS/g,e.numDirLights).replace(/NUM_SPOT_LIGHTS/g,e.numSpotLights).replace(/NUM_SPOT_LIGHT_MAPS/g,e.numSpotLightMaps).replace(/NUM_SPOT_LIGHT_COORDS/g,t).replace(/NUM_RECT_AREA_LIGHTS/g,e.numRectAreaLights).replace(/NUM_POINT_LIGHTS/g,e.numPointLights).replace(/NUM_HEMI_LIGHTS/g,e.numHemiLights).replace(/NUM_DIR_LIGHT_SHADOWS/g,e.numDirLightShadows).replace(/NUM_SPOT_LIGHT_SHADOWS_WITH_MAPS/g,e.numSpotLightShadowsWithMaps).replace(/NUM_SPOT_LIGHT_SHADOWS/g,e.numSpotLightShadows).replace(/NUM_POINT_LIGHT_SHADOWS/g,e.numPointLightShadows)}function V1(r,e){return r.replace(/NUM_CLIPPING_PLANES/g,e.numClippingPlanes).replace(/UNION_CLIPPING_PLANES/g,e.numClippingPlanes-e.numClipIntersection)}var Nh=/^[ \t]*#include +<([\w\d./]+)>/gm;function Ra(r){return r.replace(Nh,Fh)}var Oh=new Map;function Fh(r,e){let t=Ae[e];if(t===void 0){let n=Oh.get(e);if(n===void 0)throw new Error("Can not resolve #include <"+e+">");t=Ae[n],console.warn('THREE.WebGLRenderer: Shader chunk "%s" has been deprecated. Use "%s" instead.',e,n)}return Ra(t)}var Bh=/#pragma unroll_loop_start\s+for\s*\(\s*int\s+i\s*=\s*(\d+)\s*;\s*i\s*<\s*(\d+)\s*;\s*i\s*\+\+\s*\)\s*{([\s\S]+?)}\s+#pragma unroll_loop_end/g;function G1(r){return r.replace(Bh,zh)}function zh(r,e,t,n){let i="";for(let s=parseInt(e);s<parseInt(t);s++)i+=n.replace(/\[\s*i\s*\]/g,"[ "+s+" ]").replace(/UNROLLED_LOOP_INDEX/g,s);return i}function W1(r){let e=`precision ${r.precision} float;
	precision ${r.precision} int;
	precision ${r.precision} sampler2D;
	precision ${r.precision} samplerCube;
	precision ${r.precision} sampler3D;
	precision ${r.precision} sampler2DArray;
	precision ${r.precision} sampler2DShadow;
	precision ${r.precision} samplerCubeShadow;
	precision ${r.precision} sampler2DArrayShadow;
	precision ${r.precision} isampler2D;
	precision ${r.precision} isampler3D;
	precision ${r.precision} isamplerCube;
	precision ${r.precision} isampler2DArray;
	precision ${r.precision} usampler2D;
	precision ${r.precision} usampler3D;
	precision ${r.precision} usamplerCube;
	precision ${r.precision} usampler2DArray;
	`;return r.precision==="highp"?e+=`
#define HIGH_PRECISION`:r.precision==="mediump"?e+=`
#define MEDIUM_PRECISION`:r.precision==="lowp"&&(e+=`
#define LOW_PRECISION`),e}function kh(r,e,t,n){let i=r.getContext(),s=t.defines,a=t.vertexShader,o=t.fragmentShader,l=function(W){let z="SHADOWMAP_TYPE_BASIC";return W.shadowMapType===sl?z="SHADOWMAP_TYPE_PCF":W.shadowMapType===_o?z="SHADOWMAP_TYPE_PCF_SOFT":W.shadowMapType===on&&(z="SHADOWMAP_TYPE_VSM"),z}(t),c=function(W){let z="ENVMAP_TYPE_CUBE";if(W.envMap)switch(W.envMapMode){case Ti:case Ei:z="ENVMAP_TYPE_CUBE";break;case H0:z="ENVMAP_TYPE_CUBE_UV"}return z}(t),h=function(W){let z="ENVMAP_MODE_REFLECTION";return W.envMap&&W.envMapMode===Ei&&(z="ENVMAP_MODE_REFRACTION"),z}(t),d=function(W){let z="ENVMAP_BLENDING_NONE";if(W.envMap)switch(W.combine){case xo:z="ENVMAP_BLENDING_MULTIPLY";break;case nc:z="ENVMAP_BLENDING_MIX";break;case ic:z="ENVMAP_BLENDING_ADD"}return z}(t),u=function(W){let z=W.envMapCubeUVHeight;if(z===null)return null;let j=Math.log2(z)-2,H=1/z;return{texelWidth:1/(3*Math.max(Math.pow(2,j),112)),texelHeight:H,maxMip:j}}(t),p=function(W){return[W.extensionClipCullDistance?"#extension GL_ANGLE_clip_cull_distance : require":"",W.extensionMultiDraw?"#extension GL_ANGLE_multi_draw : require":""].filter(Ji).join(`
`)}(t),f=function(W){let z=[];for(let j in W){let H=W[j];H!==!1&&z.push("#define "+j+" "+H)}return z.join(`
`)}(s),y=i.createProgram(),_,m,g=t.glslVersion?"#version "+t.glslVersion+`
`:"";t.isRawShaderMaterial?(_=["#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,f].filter(Ji).join(`
`),_.length>0&&(_+=`
`),m=["#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,f].filter(Ji).join(`
`),m.length>0&&(m+=`
`)):(_=[W1(t),"#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,f,t.extensionClipCullDistance?"#define USE_CLIP_DISTANCE":"",t.batching?"#define USE_BATCHING":"",t.batchingColor?"#define USE_BATCHING_COLOR":"",t.instancing?"#define USE_INSTANCING":"",t.instancingColor?"#define USE_INSTANCING_COLOR":"",t.instancingMorph?"#define USE_INSTANCING_MORPH":"",t.useFog&&t.fog?"#define USE_FOG":"",t.useFog&&t.fogExp2?"#define FOG_EXP2":"",t.map?"#define USE_MAP":"",t.envMap?"#define USE_ENVMAP":"",t.envMap?"#define "+h:"",t.lightMap?"#define USE_LIGHTMAP":"",t.aoMap?"#define USE_AOMAP":"",t.bumpMap?"#define USE_BUMPMAP":"",t.normalMap?"#define USE_NORMALMAP":"",t.normalMapObjectSpace?"#define USE_NORMALMAP_OBJECTSPACE":"",t.normalMapTangentSpace?"#define USE_NORMALMAP_TANGENTSPACE":"",t.displacementMap?"#define USE_DISPLACEMENTMAP":"",t.emissiveMap?"#define USE_EMISSIVEMAP":"",t.anisotropy?"#define USE_ANISOTROPY":"",t.anisotropyMap?"#define USE_ANISOTROPYMAP":"",t.clearcoatMap?"#define USE_CLEARCOATMAP":"",t.clearcoatRoughnessMap?"#define USE_CLEARCOAT_ROUGHNESSMAP":"",t.clearcoatNormalMap?"#define USE_CLEARCOAT_NORMALMAP":"",t.iridescenceMap?"#define USE_IRIDESCENCEMAP":"",t.iridescenceThicknessMap?"#define USE_IRIDESCENCE_THICKNESSMAP":"",t.specularMap?"#define USE_SPECULARMAP":"",t.specularColorMap?"#define USE_SPECULAR_COLORMAP":"",t.specularIntensityMap?"#define USE_SPECULAR_INTENSITYMAP":"",t.roughnessMap?"#define USE_ROUGHNESSMAP":"",t.metalnessMap?"#define USE_METALNESSMAP":"",t.alphaMap?"#define USE_ALPHAMAP":"",t.alphaHash?"#define USE_ALPHAHASH":"",t.transmission?"#define USE_TRANSMISSION":"",t.transmissionMap?"#define USE_TRANSMISSIONMAP":"",t.thicknessMap?"#define USE_THICKNESSMAP":"",t.sheenColorMap?"#define USE_SHEEN_COLORMAP":"",t.sheenRoughnessMap?"#define USE_SHEEN_ROUGHNESSMAP":"",t.mapUv?"#define MAP_UV "+t.mapUv:"",t.alphaMapUv?"#define ALPHAMAP_UV "+t.alphaMapUv:"",t.lightMapUv?"#define LIGHTMAP_UV "+t.lightMapUv:"",t.aoMapUv?"#define AOMAP_UV "+t.aoMapUv:"",t.emissiveMapUv?"#define EMISSIVEMAP_UV "+t.emissiveMapUv:"",t.bumpMapUv?"#define BUMPMAP_UV "+t.bumpMapUv:"",t.normalMapUv?"#define NORMALMAP_UV "+t.normalMapUv:"",t.displacementMapUv?"#define DISPLACEMENTMAP_UV "+t.displacementMapUv:"",t.metalnessMapUv?"#define METALNESSMAP_UV "+t.metalnessMapUv:"",t.roughnessMapUv?"#define ROUGHNESSMAP_UV "+t.roughnessMapUv:"",t.anisotropyMapUv?"#define ANISOTROPYMAP_UV "+t.anisotropyMapUv:"",t.clearcoatMapUv?"#define CLEARCOATMAP_UV "+t.clearcoatMapUv:"",t.clearcoatNormalMapUv?"#define CLEARCOAT_NORMALMAP_UV "+t.clearcoatNormalMapUv:"",t.clearcoatRoughnessMapUv?"#define CLEARCOAT_ROUGHNESSMAP_UV "+t.clearcoatRoughnessMapUv:"",t.iridescenceMapUv?"#define IRIDESCENCEMAP_UV "+t.iridescenceMapUv:"",t.iridescenceThicknessMapUv?"#define IRIDESCENCE_THICKNESSMAP_UV "+t.iridescenceThicknessMapUv:"",t.sheenColorMapUv?"#define SHEEN_COLORMAP_UV "+t.sheenColorMapUv:"",t.sheenRoughnessMapUv?"#define SHEEN_ROUGHNESSMAP_UV "+t.sheenRoughnessMapUv:"",t.specularMapUv?"#define SPECULARMAP_UV "+t.specularMapUv:"",t.specularColorMapUv?"#define SPECULAR_COLORMAP_UV "+t.specularColorMapUv:"",t.specularIntensityMapUv?"#define SPECULAR_INTENSITYMAP_UV "+t.specularIntensityMapUv:"",t.transmissionMapUv?"#define TRANSMISSIONMAP_UV "+t.transmissionMapUv:"",t.thicknessMapUv?"#define THICKNESSMAP_UV "+t.thicknessMapUv:"",t.vertexTangents&&t.flatShading===!1?"#define USE_TANGENT":"",t.vertexColors?"#define USE_COLOR":"",t.vertexAlphas?"#define USE_COLOR_ALPHA":"",t.vertexUv1s?"#define USE_UV1":"",t.vertexUv2s?"#define USE_UV2":"",t.vertexUv3s?"#define USE_UV3":"",t.pointsUvs?"#define USE_POINTS_UV":"",t.flatShading?"#define FLAT_SHADED":"",t.skinning?"#define USE_SKINNING":"",t.morphTargets?"#define USE_MORPHTARGETS":"",t.morphNormals&&t.flatShading===!1?"#define USE_MORPHNORMALS":"",t.morphColors?"#define USE_MORPHCOLORS":"",t.morphTargetsCount>0?"#define MORPHTARGETS_TEXTURE_STRIDE "+t.morphTextureStride:"",t.morphTargetsCount>0?"#define MORPHTARGETS_COUNT "+t.morphTargetsCount:"",t.doubleSided?"#define DOUBLE_SIDED":"",t.flipSided?"#define FLIP_SIDED":"",t.shadowMapEnabled?"#define USE_SHADOWMAP":"",t.shadowMapEnabled?"#define "+l:"",t.sizeAttenuation?"#define USE_SIZEATTENUATION":"",t.numLightProbes>0?"#define USE_LIGHT_PROBES":"",t.logarithmicDepthBuffer?"#define USE_LOGDEPTHBUF":"",t.reverseDepthBuffer?"#define USE_REVERSEDEPTHBUF":"","uniform mat4 modelMatrix;","uniform mat4 modelViewMatrix;","uniform mat4 projectionMatrix;","uniform mat4 viewMatrix;","uniform mat3 normalMatrix;","uniform vec3 cameraPosition;","uniform bool isOrthographic;","#ifdef USE_INSTANCING","	attribute mat4 instanceMatrix;","#endif","#ifdef USE_INSTANCING_COLOR","	attribute vec3 instanceColor;","#endif","#ifdef USE_INSTANCING_MORPH","	uniform sampler2D morphTexture;","#endif","attribute vec3 position;","attribute vec3 normal;","attribute vec2 uv;","#ifdef USE_UV1","	attribute vec2 uv1;","#endif","#ifdef USE_UV2","	attribute vec2 uv2;","#endif","#ifdef USE_UV3","	attribute vec2 uv3;","#endif","#ifdef USE_TANGENT","	attribute vec4 tangent;","#endif","#if defined( USE_COLOR_ALPHA )","	attribute vec4 color;","#elif defined( USE_COLOR )","	attribute vec3 color;","#endif","#ifdef USE_SKINNING","	attribute vec4 skinIndex;","	attribute vec4 skinWeight;","#endif",`
`].filter(Ji).join(`
`),m=[W1(t),"#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,f,t.useFog&&t.fog?"#define USE_FOG":"",t.useFog&&t.fogExp2?"#define FOG_EXP2":"",t.alphaToCoverage?"#define ALPHA_TO_COVERAGE":"",t.map?"#define USE_MAP":"",t.matcap?"#define USE_MATCAP":"",t.envMap?"#define USE_ENVMAP":"",t.envMap?"#define "+c:"",t.envMap?"#define "+h:"",t.envMap?"#define "+d:"",u?"#define CUBEUV_TEXEL_WIDTH "+u.texelWidth:"",u?"#define CUBEUV_TEXEL_HEIGHT "+u.texelHeight:"",u?"#define CUBEUV_MAX_MIP "+u.maxMip+".0":"",t.lightMap?"#define USE_LIGHTMAP":"",t.aoMap?"#define USE_AOMAP":"",t.bumpMap?"#define USE_BUMPMAP":"",t.normalMap?"#define USE_NORMALMAP":"",t.normalMapObjectSpace?"#define USE_NORMALMAP_OBJECTSPACE":"",t.normalMapTangentSpace?"#define USE_NORMALMAP_TANGENTSPACE":"",t.emissiveMap?"#define USE_EMISSIVEMAP":"",t.anisotropy?"#define USE_ANISOTROPY":"",t.anisotropyMap?"#define USE_ANISOTROPYMAP":"",t.clearcoat?"#define USE_CLEARCOAT":"",t.clearcoatMap?"#define USE_CLEARCOATMAP":"",t.clearcoatRoughnessMap?"#define USE_CLEARCOAT_ROUGHNESSMAP":"",t.clearcoatNormalMap?"#define USE_CLEARCOAT_NORMALMAP":"",t.dispersion?"#define USE_DISPERSION":"",t.iridescence?"#define USE_IRIDESCENCE":"",t.iridescenceMap?"#define USE_IRIDESCENCEMAP":"",t.iridescenceThicknessMap?"#define USE_IRIDESCENCE_THICKNESSMAP":"",t.specularMap?"#define USE_SPECULARMAP":"",t.specularColorMap?"#define USE_SPECULAR_COLORMAP":"",t.specularIntensityMap?"#define USE_SPECULAR_INTENSITYMAP":"",t.roughnessMap?"#define USE_ROUGHNESSMAP":"",t.metalnessMap?"#define USE_METALNESSMAP":"",t.alphaMap?"#define USE_ALPHAMAP":"",t.alphaTest?"#define USE_ALPHATEST":"",t.alphaHash?"#define USE_ALPHAHASH":"",t.sheen?"#define USE_SHEEN":"",t.sheenColorMap?"#define USE_SHEEN_COLORMAP":"",t.sheenRoughnessMap?"#define USE_SHEEN_ROUGHNESSMAP":"",t.transmission?"#define USE_TRANSMISSION":"",t.transmissionMap?"#define USE_TRANSMISSIONMAP":"",t.thicknessMap?"#define USE_THICKNESSMAP":"",t.vertexTangents&&t.flatShading===!1?"#define USE_TANGENT":"",t.vertexColors||t.instancingColor||t.batchingColor?"#define USE_COLOR":"",t.vertexAlphas?"#define USE_COLOR_ALPHA":"",t.vertexUv1s?"#define USE_UV1":"",t.vertexUv2s?"#define USE_UV2":"",t.vertexUv3s?"#define USE_UV3":"",t.pointsUvs?"#define USE_POINTS_UV":"",t.gradientMap?"#define USE_GRADIENTMAP":"",t.flatShading?"#define FLAT_SHADED":"",t.doubleSided?"#define DOUBLE_SIDED":"",t.flipSided?"#define FLIP_SIDED":"",t.shadowMapEnabled?"#define USE_SHADOWMAP":"",t.shadowMapEnabled?"#define "+l:"",t.premultipliedAlpha?"#define PREMULTIPLIED_ALPHA":"",t.numLightProbes>0?"#define USE_LIGHT_PROBES":"",t.decodeVideoTexture?"#define DECODE_VIDEO_TEXTURE":"",t.logarithmicDepthBuffer?"#define USE_LOGDEPTHBUF":"",t.reverseDepthBuffer?"#define USE_REVERSEDEPTHBUF":"","uniform mat4 viewMatrix;","uniform vec3 cameraPosition;","uniform bool isOrthographic;",t.toneMapping!==Sn?"#define TONE_MAPPING":"",t.toneMapping!==Sn?Ae.tonemapping_pars_fragment:"",t.toneMapping!==Sn?Uh("toneMapping",t.toneMapping):"",t.dithering?"#define DITHERING":"",t.opaque?"#define OPAQUE":"",Ae.colorspace_pars_fragment,Lh("linearToOutputTexel",t.outputColorSpace),Dh(),t.useDepthPacking?"#define DEPTH_PACKING "+t.depthPacking:"",`
`].filter(Ji).join(`
`)),a=Ra(a),a=H1(a,t),a=V1(a,t),o=Ra(o),o=H1(o,t),o=V1(o,t),a=G1(a),o=G1(o),t.isRawShaderMaterial!==!0&&(g=`#version 300 es
`,_=[p,"#define attribute in","#define varying out","#define texture2D texture"].join(`
`)+`
`+_,m=["#define varying in",t.glslVersion===l1?"":"layout(location = 0) out highp vec4 pc_fragColor;",t.glslVersion===l1?"":"#define gl_FragColor pc_fragColor","#define gl_FragDepthEXT gl_FragDepth","#define texture2D texture","#define textureCube texture","#define texture2DProj textureProj","#define texture2DLodEXT textureLod","#define texture2DProjLodEXT textureProjLod","#define textureCubeLodEXT textureLod","#define texture2DGradEXT textureGrad","#define texture2DProjGradEXT textureProjGrad","#define textureCubeGradEXT textureGrad"].join(`
`)+`
`+m);let v=g+_+a,x=g+m+o,T=z1(i,i.VERTEX_SHADER,v),E=z1(i,i.FRAGMENT_SHADER,x);function C(W){if(r.debug.checkShaderErrors){let z=i.getProgramInfoLog(y).trim(),j=i.getShaderInfoLog(T).trim(),H=i.getShaderInfoLog(E).trim(),q=!0,K=!0;if(i.getProgramParameter(y,i.LINK_STATUS)===!1)if(q=!1,typeof r.debug.onShaderError=="function")r.debug.onShaderError(i,y,T,E);else{let re=k1(i,T,"vertex"),se=k1(i,E,"fragment");console.error("THREE.WebGLProgram: Shader Error "+i.getError()+" - VALIDATE_STATUS "+i.getProgramParameter(y,i.VALIDATE_STATUS)+`

Material Name: `+W.name+`
Material Type: `+W.type+`

Program Info Log: `+z+`
`+re+`
`+se)}else z!==""?console.warn("THREE.WebGLProgram: Program Info Log:",z):j!==""&&H!==""||(K=!1);K&&(W.diagnostics={runnable:q,programLog:z,vertexShader:{log:j,prefix:_},fragmentShader:{log:H,prefix:m}})}i.deleteShader(T),i.deleteShader(E),F=new wi(i,y),N=function(z,j){let H={},q=z.getProgramParameter(j,z.ACTIVE_ATTRIBUTES);for(let K=0;K<q;K++){let re=z.getActiveAttrib(j,K),se=re.name,oe=1;re.type===z.FLOAT_MAT2&&(oe=2),re.type===z.FLOAT_MAT3&&(oe=3),re.type===z.FLOAT_MAT4&&(oe=4),H[se]={type:re.type,location:z.getAttribLocation(j,se),locationSize:oe}}return H}(i,y)}let F,N;i.attachShader(y,T),i.attachShader(y,E),t.index0AttributeName!==void 0?i.bindAttribLocation(y,0,t.index0AttributeName):t.morphTargets===!0&&i.bindAttribLocation(y,0,"position"),i.linkProgram(y),this.getUniforms=function(){return F===void 0&&C(this),F},this.getAttributes=function(){return N===void 0&&C(this),N};let k=t.rendererExtensionParallelShaderCompile===!1;return this.isReady=function(){return k===!1&&(k=i.getProgramParameter(y,Ph)),k},this.destroy=function(){n.releaseStatesOfProgram(this),i.deleteProgram(y),this.program=void 0},this.type=t.shaderType,this.name=t.shaderName,this.id=Ih++,this.cacheKey=e,this.usedTimes=1,this.program=y,this.vertexShader=T,this.fragmentShader=E,this}var Hh=0,Ca=class{constructor(){this.shaderCache=new Map,this.materialCache=new Map}update(e){let t=e.vertexShader,n=e.fragmentShader,i=this._getShaderStage(t),s=this._getShaderStage(n),a=this._getShaderCacheForMaterial(e);return a.has(i)===!1&&(a.add(i),i.usedTimes++),a.has(s)===!1&&(a.add(s),s.usedTimes++),this}remove(e){let t=this.materialCache.get(e);for(let n of t)n.usedTimes--,n.usedTimes===0&&this.shaderCache.delete(n.code);return this.materialCache.delete(e),this}getVertexShaderID(e){return this._getShaderStage(e.vertexShader).id}getFragmentShaderID(e){return this._getShaderStage(e.fragmentShader).id}dispose(){this.shaderCache.clear(),this.materialCache.clear()}_getShaderCacheForMaterial(e){let t=this.materialCache,n=t.get(e);return n===void 0&&(n=new Set,t.set(e,n)),n}_getShaderStage(e){let t=this.shaderCache,n=t.get(e);return n===void 0&&(n=new Pa(e),t.set(e,n)),n}},Pa=class{constructor(e){this.id=Hh++,this.code=e,this.usedTimes=0}};function Vh(r,e,t,n,i,s,a){let o=new v0,l=new Ca,c=new Set,h=[],d=i.logarithmicDepthBuffer,u=i.reverseDepthBuffer,p=i.vertexTextures,f=i.precision,y={MeshDepthMaterial:"depth",MeshDistanceMaterial:"distanceRGBA",MeshNormalMaterial:"normal",MeshBasicMaterial:"basic",MeshLambertMaterial:"lambert",MeshPhongMaterial:"phong",MeshToonMaterial:"toon",MeshStandardMaterial:"physical",MeshPhysicalMaterial:"physical",MeshMatcapMaterial:"matcap",LineBasicMaterial:"basic",LineDashedMaterial:"dashed",PointsMaterial:"points",ShadowMaterial:"shadow",SpriteMaterial:"sprite"};function _(m){return c.add(m),m===0?"uv":`uv${m}`}return{getParameters:function(m,g,v,x,T){let E=x.fog,C=T.geometry,F=m.isMeshStandardMaterial?x.environment:null,N=(m.isMeshStandardMaterial?t:e).get(m.envMap||F),k=N&&N.mapping===H0?N.image.height:null,W=y[m.type];m.precision!==null&&(f=i.getMaxPrecision(m.precision),f!==m.precision&&console.warn("THREE.WebGLProgram.getParameters:",m.precision,"not supported, using",f,"instead."));let z=C.morphAttributes.position||C.morphAttributes.normal||C.morphAttributes.color,j=z!==void 0?z.length:0,H,q,K,re,se=0;if(C.morphAttributes.position!==void 0&&(se=1),C.morphAttributes.normal!==void 0&&(se=2),C.morphAttributes.color!==void 0&&(se=3),W){let Hi=jt[W];H=Hi.vertexShader,q=Hi.fragmentShader}else H=m.vertexShader,q=m.fragmentShader,l.update(m),K=l.getVertexShaderID(m),re=l.getFragmentShaderID(m);let oe=r.getRenderTarget(),ge=T.isInstancedMesh===!0,Q=T.isBatchedMesh===!0,te=!!m.map,de=!!m.matcap,ce=!!N,R=!!m.aoMap,b=!!m.lightMap,D=!!m.bumpMap,V=!!m.normalMap,A=!!m.displacementMap,P=!!m.emissiveMap,M=!!m.metalnessMap,L=!!m.roughnessMap,I=m.anisotropy>0,Y=m.clearcoat>0,O=m.dispersion>0,Z=m.iridescence>0,ee=m.sheen>0,J=m.transmission>0,le=I&&!!m.anisotropyMap,ue=Y&&!!m.clearcoatMap,pe=Y&&!!m.clearcoatNormalMap,Se=Y&&!!m.clearcoatRoughnessMap,Ie=Z&&!!m.iridescenceMap,Pe=Z&&!!m.iridescenceThicknessMap,ve=ee&&!!m.sheenColorMap,De=ee&&!!m.sheenRoughnessMap,Be=!!m.specularMap,Xe=!!m.specularColorMap,fe=!!m.specularIntensityMap,Le=J&&!!m.transmissionMap,ze=J&&!!m.thicknessMap,Sr=!!m.gradientMap,si=!!m.alphaMap,gt=m.alphaTest>0,en=!!m.alphaHash,Ln=!!m.extensions,U=Sn;m.toneMapped&&(oe!==null&&oe.isXRRenderTarget!==!0||(U=r.toneMapping));let Un={shaderID:W,shaderType:m.type,shaderName:m.name,vertexShader:H,fragmentShader:q,defines:m.defines,customVertexShaderID:K,customFragmentShaderID:re,isRawShaderMaterial:m.isRawShaderMaterial===!0,glslVersion:m.glslVersion,precision:f,batching:Q,batchingColor:Q&&T._colorsTexture!==null,instancing:ge,instancingColor:ge&&T.instanceColor!==null,instancingMorph:ge&&T.morphTexture!==null,supportsVertexTextures:p,outputColorSpace:oe===null?r.outputColorSpace:oe.isXRRenderTarget===!0?oe.texture.colorSpace:An,alphaToCoverage:!!m.alphaToCoverage,map:te,matcap:de,envMap:ce,envMapMode:ce&&N.mapping,envMapCubeUVHeight:k,aoMap:R,lightMap:b,bumpMap:D,normalMap:V,displacementMap:p&&A,emissiveMap:P,normalMapObjectSpace:V&&m.normalMapType===1,normalMapTangentSpace:V&&m.normalMapType===0,metalnessMap:M,roughnessMap:L,anisotropy:I,anisotropyMap:le,clearcoat:Y,clearcoatMap:ue,clearcoatNormalMap:pe,clearcoatRoughnessMap:Se,dispersion:O,iridescence:Z,iridescenceMap:Ie,iridescenceThicknessMap:Pe,sheen:ee,sheenColorMap:ve,sheenRoughnessMap:De,specularMap:Be,specularColorMap:Xe,specularIntensityMap:fe,transmission:J,transmissionMap:Le,thicknessMap:ze,gradientMap:Sr,opaque:m.transparent===!1&&m.blending===1&&m.alphaToCoverage===!1,alphaMap:si,alphaTest:gt,alphaHash:en,combine:m.combine,mapUv:te&&_(m.map.channel),aoMapUv:R&&_(m.aoMap.channel),lightMapUv:b&&_(m.lightMap.channel),bumpMapUv:D&&_(m.bumpMap.channel),normalMapUv:V&&_(m.normalMap.channel),displacementMapUv:A&&_(m.displacementMap.channel),emissiveMapUv:P&&_(m.emissiveMap.channel),metalnessMapUv:M&&_(m.metalnessMap.channel),roughnessMapUv:L&&_(m.roughnessMap.channel),anisotropyMapUv:le&&_(m.anisotropyMap.channel),clearcoatMapUv:ue&&_(m.clearcoatMap.channel),clearcoatNormalMapUv:pe&&_(m.clearcoatNormalMap.channel),clearcoatRoughnessMapUv:Se&&_(m.clearcoatRoughnessMap.channel),iridescenceMapUv:Ie&&_(m.iridescenceMap.channel),iridescenceThicknessMapUv:Pe&&_(m.iridescenceThicknessMap.channel),sheenColorMapUv:ve&&_(m.sheenColorMap.channel),sheenRoughnessMapUv:De&&_(m.sheenRoughnessMap.channel),specularMapUv:Be&&_(m.specularMap.channel),specularColorMapUv:Xe&&_(m.specularColorMap.channel),specularIntensityMapUv:fe&&_(m.specularIntensityMap.channel),transmissionMapUv:Le&&_(m.transmissionMap.channel),thicknessMapUv:ze&&_(m.thicknessMap.channel),alphaMapUv:si&&_(m.alphaMap.channel),vertexTangents:!!C.attributes.tangent&&(V||I),vertexColors:m.vertexColors,vertexAlphas:m.vertexColors===!0&&!!C.attributes.color&&C.attributes.color.itemSize===4,pointsUvs:T.isPoints===!0&&!!C.attributes.uv&&(te||si),fog:!!E,useFog:m.fog===!0,fogExp2:!!E&&E.isFogExp2,flatShading:m.flatShading===!0,sizeAttenuation:m.sizeAttenuation===!0,logarithmicDepthBuffer:d,reverseDepthBuffer:u,skinning:T.isSkinnedMesh===!0,morphTargets:C.morphAttributes.position!==void 0,morphNormals:C.morphAttributes.normal!==void 0,morphColors:C.morphAttributes.color!==void 0,morphTargetsCount:j,morphTextureStride:se,numDirLights:g.directional.length,numPointLights:g.point.length,numSpotLights:g.spot.length,numSpotLightMaps:g.spotLightMap.length,numRectAreaLights:g.rectArea.length,numHemiLights:g.hemi.length,numDirLightShadows:g.directionalShadowMap.length,numPointLightShadows:g.pointShadowMap.length,numSpotLightShadows:g.spotShadowMap.length,numSpotLightShadowsWithMaps:g.numSpotLightShadowsWithMaps,numLightProbes:g.numLightProbes,numClippingPlanes:a.numPlanes,numClipIntersection:a.numIntersection,dithering:m.dithering,shadowMapEnabled:r.shadowMap.enabled&&v.length>0,shadowMapType:r.shadowMap.type,toneMapping:U,decodeVideoTexture:te&&m.map.isVideoTexture===!0&&Fe.getTransfer(m.map.colorSpace)===He,premultipliedAlpha:m.premultipliedAlpha,doubleSided:m.side===2,flipSided:m.side===mt,useDepthPacking:m.depthPacking>=0,depthPacking:m.depthPacking||0,index0AttributeName:m.index0AttributeName,extensionClipCullDistance:Ln&&m.extensions.clipCullDistance===!0&&n.has("WEBGL_clip_cull_distance"),extensionMultiDraw:(Ln&&m.extensions.multiDraw===!0||Q)&&n.has("WEBGL_multi_draw"),rendererExtensionParallelShaderCompile:n.has("KHR_parallel_shader_compile"),customProgramCacheKey:m.customProgramCacheKey()};return Un.vertexUv1s=c.has(1),Un.vertexUv2s=c.has(2),Un.vertexUv3s=c.has(3),c.clear(),Un},getProgramCacheKey:function(m){let g=[];if(m.shaderID?g.push(m.shaderID):(g.push(m.customVertexShaderID),g.push(m.customFragmentShaderID)),m.defines!==void 0)for(let v in m.defines)g.push(v),g.push(m.defines[v]);return m.isRawShaderMaterial===!1&&(function(v,x){v.push(x.precision),v.push(x.outputColorSpace),v.push(x.envMapMode),v.push(x.envMapCubeUVHeight),v.push(x.mapUv),v.push(x.alphaMapUv),v.push(x.lightMapUv),v.push(x.aoMapUv),v.push(x.bumpMapUv),v.push(x.normalMapUv),v.push(x.displacementMapUv),v.push(x.emissiveMapUv),v.push(x.metalnessMapUv),v.push(x.roughnessMapUv),v.push(x.anisotropyMapUv),v.push(x.clearcoatMapUv),v.push(x.clearcoatNormalMapUv),v.push(x.clearcoatRoughnessMapUv),v.push(x.iridescenceMapUv),v.push(x.iridescenceThicknessMapUv),v.push(x.sheenColorMapUv),v.push(x.sheenRoughnessMapUv),v.push(x.specularMapUv),v.push(x.specularColorMapUv),v.push(x.specularIntensityMapUv),v.push(x.transmissionMapUv),v.push(x.thicknessMapUv),v.push(x.combine),v.push(x.fogExp2),v.push(x.sizeAttenuation),v.push(x.morphTargetsCount),v.push(x.morphAttributeCount),v.push(x.numDirLights),v.push(x.numPointLights),v.push(x.numSpotLights),v.push(x.numSpotLightMaps),v.push(x.numHemiLights),v.push(x.numRectAreaLights),v.push(x.numDirLightShadows),v.push(x.numPointLightShadows),v.push(x.numSpotLightShadows),v.push(x.numSpotLightShadowsWithMaps),v.push(x.numLightProbes),v.push(x.shadowMapType),v.push(x.toneMapping),v.push(x.numClippingPlanes),v.push(x.numClipIntersection),v.push(x.depthPacking)}(g,m),function(v,x){o.disableAll(),x.supportsVertexTextures&&o.enable(0),x.instancing&&o.enable(1),x.instancingColor&&o.enable(2),x.instancingMorph&&o.enable(3),x.matcap&&o.enable(4),x.envMap&&o.enable(5),x.normalMapObjectSpace&&o.enable(6),x.normalMapTangentSpace&&o.enable(7),x.clearcoat&&o.enable(8),x.iridescence&&o.enable(9),x.alphaTest&&o.enable(10),x.vertexColors&&o.enable(11),x.vertexAlphas&&o.enable(12),x.vertexUv1s&&o.enable(13),x.vertexUv2s&&o.enable(14),x.vertexUv3s&&o.enable(15),x.vertexTangents&&o.enable(16),x.anisotropy&&o.enable(17),x.alphaHash&&o.enable(18),x.batching&&o.enable(19),x.dispersion&&o.enable(20),x.batchingColor&&o.enable(21),v.push(o.mask),o.disableAll(),x.fog&&o.enable(0),x.useFog&&o.enable(1),x.flatShading&&o.enable(2),x.logarithmicDepthBuffer&&o.enable(3),x.reverseDepthBuffer&&o.enable(4),x.skinning&&o.enable(5),x.morphTargets&&o.enable(6),x.morphNormals&&o.enable(7),x.morphColors&&o.enable(8),x.premultipliedAlpha&&o.enable(9),x.shadowMapEnabled&&o.enable(10),x.doubleSided&&o.enable(11),x.flipSided&&o.enable(12),x.useDepthPacking&&o.enable(13),x.dithering&&o.enable(14),x.transmission&&o.enable(15),x.sheen&&o.enable(16),x.opaque&&o.enable(17),x.pointsUvs&&o.enable(18),x.decodeVideoTexture&&o.enable(19),x.alphaToCoverage&&o.enable(20),v.push(o.mask)}(g,m),g.push(r.outputColorSpace)),g.push(m.customProgramCacheKey),g.join()},getUniforms:function(m){let g=y[m.type],v;if(g){let x=jt[g];v=Ac.clone(x.uniforms)}else v=m.uniforms;return v},acquireProgram:function(m,g){let v;for(let x=0,T=h.length;x<T;x++){let E=h[x];if(E.cacheKey===g){v=E,++v.usedTimes;break}}return v===void 0&&(v=new kh(r,g,m,s),h.push(v)),v},releaseProgram:function(m){if(--m.usedTimes==0){let g=h.indexOf(m);h[g]=h[h.length-1],h.pop(),m.destroy()}},releaseShaderCache:function(m){l.remove(m)},programs:h,dispose:function(){l.dispose()}}}function Gh(){let r=new WeakMap;return{has:function(e){return r.has(e)},get:function(e){let t=r.get(e);return t===void 0&&(t={},r.set(e,t)),t},remove:function(e){r.delete(e)},update:function(e,t,n){r.get(e)[t]=n},dispose:function(){r=new WeakMap}}}function Wh(r,e){return r.groupOrder!==e.groupOrder?r.groupOrder-e.groupOrder:r.renderOrder!==e.renderOrder?r.renderOrder-e.renderOrder:r.material.id!==e.material.id?r.material.id-e.material.id:r.z!==e.z?r.z-e.z:r.id-e.id}function X1(r,e){return r.groupOrder!==e.groupOrder?r.groupOrder-e.groupOrder:r.renderOrder!==e.renderOrder?r.renderOrder-e.renderOrder:r.z!==e.z?e.z-r.z:r.id-e.id}function j1(){let r=[],e=0,t=[],n=[],i=[];function s(a,o,l,c,h,d){let u=r[e];return u===void 0?(u={id:a.id,object:a,geometry:o,material:l,groupOrder:c,renderOrder:a.renderOrder,z:h,group:d},r[e]=u):(u.id=a.id,u.object=a,u.geometry=o,u.material=l,u.groupOrder=c,u.renderOrder=a.renderOrder,u.z=h,u.group=d),e++,u}return{opaque:t,transmissive:n,transparent:i,init:function(){e=0,t.length=0,n.length=0,i.length=0},push:function(a,o,l,c,h,d){let u=s(a,o,l,c,h,d);l.transmission>0?n.push(u):l.transparent===!0?i.push(u):t.push(u)},unshift:function(a,o,l,c,h,d){let u=s(a,o,l,c,h,d);l.transmission>0?n.unshift(u):l.transparent===!0?i.unshift(u):t.unshift(u)},finish:function(){for(let a=e,o=r.length;a<o;a++){let l=r[a];if(l.id===null)break;l.id=null,l.object=null,l.geometry=null,l.material=null,l.group=null}},sort:function(a,o){t.length>1&&t.sort(a||Wh),n.length>1&&n.sort(o||X1),i.length>1&&i.sort(o||X1)}}}function Xh(){let r=new WeakMap;return{get:function(e,t){let n=r.get(e),i;return n===void 0?(i=new j1,r.set(e,[i])):t>=n.length?(i=new j1,n.push(i)):i=n[t],i},dispose:function(){r=new WeakMap}}}function jh(){let r={};return{get:function(e){if(r[e.id]!==void 0)return r[e.id];let t;switch(e.type){case"DirectionalLight":t={direction:new w,color:new Ee};break;case"SpotLight":t={position:new w,direction:new w,color:new Ee,distance:0,coneCos:0,penumbraCos:0,decay:0};break;case"PointLight":t={position:new w,color:new Ee,distance:0,decay:0};break;case"HemisphereLight":t={direction:new w,skyColor:new Ee,groundColor:new Ee};break;case"RectAreaLight":t={color:new Ee,position:new w,halfWidth:new w,halfHeight:new w}}return r[e.id]=t,t}}}var qh=0;function Yh(r,e){return(e.castShadow?2:0)-(r.castShadow?2:0)+(e.map?1:0)-(r.map?1:0)}function Zh(r){let e=new jh,t=function(){let o={};return{get:function(l){if(o[l.id]!==void 0)return o[l.id];let c;switch(l.type){case"DirectionalLight":case"SpotLight":c={shadowIntensity:1,shadowBias:0,shadowNormalBias:0,shadowRadius:1,shadowMapSize:new ne};break;case"PointLight":c={shadowIntensity:1,shadowBias:0,shadowNormalBias:0,shadowRadius:1,shadowMapSize:new ne,shadowCameraNear:1,shadowCameraFar:1e3}}return o[l.id]=c,c}}}(),n={version:0,hash:{directionalLength:-1,pointLength:-1,spotLength:-1,rectAreaLength:-1,hemiLength:-1,numDirectionalShadows:-1,numPointShadows:-1,numSpotShadows:-1,numSpotMaps:-1,numLightProbes:-1},ambient:[0,0,0],probe:[],directional:[],directionalShadow:[],directionalShadowMap:[],directionalShadowMatrix:[],spot:[],spotLightMap:[],spotShadow:[],spotShadowMap:[],spotLightMatrix:[],rectArea:[],rectAreaLTC1:null,rectAreaLTC2:null,point:[],pointShadow:[],pointShadowMap:[],pointShadowMatrix:[],hemi:[],numSpotLightShadowsWithMaps:0,numLightProbes:0};for(let o=0;o<9;o++)n.probe.push(new w);let i=new w,s=new xe,a=new xe;return{setup:function(o){let l=0,c=0,h=0;for(let C=0;C<9;C++)n.probe[C].set(0,0,0);let d=0,u=0,p=0,f=0,y=0,_=0,m=0,g=0,v=0,x=0,T=0;o.sort(Yh);for(let C=0,F=o.length;C<F;C++){let N=o[C],k=N.color,W=N.intensity,z=N.distance,j=N.shadow&&N.shadow.map?N.shadow.map.texture:null;if(N.isAmbientLight)l+=k.r*W,c+=k.g*W,h+=k.b*W;else if(N.isLightProbe){for(let H=0;H<9;H++)n.probe[H].addScaledVector(N.sh.coefficients[H],W);T++}else if(N.isDirectionalLight){let H=e.get(N);if(H.color.copy(N.color).multiplyScalar(N.intensity),N.castShadow){let q=N.shadow,K=t.get(N);K.shadowIntensity=q.intensity,K.shadowBias=q.bias,K.shadowNormalBias=q.normalBias,K.shadowRadius=q.radius,K.shadowMapSize=q.mapSize,n.directionalShadow[d]=K,n.directionalShadowMap[d]=j,n.directionalShadowMatrix[d]=N.shadow.matrix,_++}n.directional[d]=H,d++}else if(N.isSpotLight){let H=e.get(N);H.position.setFromMatrixPosition(N.matrixWorld),H.color.copy(k).multiplyScalar(W),H.distance=z,H.coneCos=Math.cos(N.angle),H.penumbraCos=Math.cos(N.angle*(1-N.penumbra)),H.decay=N.decay,n.spot[p]=H;let q=N.shadow;if(N.map&&(n.spotLightMap[v]=N.map,v++,q.updateMatrices(N),N.castShadow&&x++),n.spotLightMatrix[p]=q.matrix,N.castShadow){let K=t.get(N);K.shadowIntensity=q.intensity,K.shadowBias=q.bias,K.shadowNormalBias=q.normalBias,K.shadowRadius=q.radius,K.shadowMapSize=q.mapSize,n.spotShadow[p]=K,n.spotShadowMap[p]=j,g++}p++}else if(N.isRectAreaLight){let H=e.get(N);H.color.copy(k).multiplyScalar(W),H.halfWidth.set(.5*N.width,0,0),H.halfHeight.set(0,.5*N.height,0),n.rectArea[f]=H,f++}else if(N.isPointLight){let H=e.get(N);if(H.color.copy(N.color).multiplyScalar(N.intensity),H.distance=N.distance,H.decay=N.decay,N.castShadow){let q=N.shadow,K=t.get(N);K.shadowIntensity=q.intensity,K.shadowBias=q.bias,K.shadowNormalBias=q.normalBias,K.shadowRadius=q.radius,K.shadowMapSize=q.mapSize,K.shadowCameraNear=q.camera.near,K.shadowCameraFar=q.camera.far,n.pointShadow[u]=K,n.pointShadowMap[u]=j,n.pointShadowMatrix[u]=N.shadow.matrix,m++}n.point[u]=H,u++}else if(N.isHemisphereLight){let H=e.get(N);H.skyColor.copy(N.color).multiplyScalar(W),H.groundColor.copy(N.groundColor).multiplyScalar(W),n.hemi[y]=H,y++}}f>0&&(r.has("OES_texture_float_linear")===!0?(n.rectAreaLTC1=ae.LTC_FLOAT_1,n.rectAreaLTC2=ae.LTC_FLOAT_2):(n.rectAreaLTC1=ae.LTC_HALF_1,n.rectAreaLTC2=ae.LTC_HALF_2)),n.ambient[0]=l,n.ambient[1]=c,n.ambient[2]=h;let E=n.hash;E.directionalLength===d&&E.pointLength===u&&E.spotLength===p&&E.rectAreaLength===f&&E.hemiLength===y&&E.numDirectionalShadows===_&&E.numPointShadows===m&&E.numSpotShadows===g&&E.numSpotMaps===v&&E.numLightProbes===T||(n.directional.length=d,n.spot.length=p,n.rectArea.length=f,n.point.length=u,n.hemi.length=y,n.directionalShadow.length=_,n.directionalShadowMap.length=_,n.pointShadow.length=m,n.pointShadowMap.length=m,n.spotShadow.length=g,n.spotShadowMap.length=g,n.directionalShadowMatrix.length=_,n.pointShadowMatrix.length=m,n.spotLightMatrix.length=g+v-x,n.spotLightMap.length=v,n.numSpotLightShadowsWithMaps=x,n.numLightProbes=T,E.directionalLength=d,E.pointLength=u,E.spotLength=p,E.rectAreaLength=f,E.hemiLength=y,E.numDirectionalShadows=_,E.numPointShadows=m,E.numSpotShadows=g,E.numSpotMaps=v,E.numLightProbes=T,n.version=qh++)},setupView:function(o,l){let c=0,h=0,d=0,u=0,p=0,f=l.matrixWorldInverse;for(let y=0,_=o.length;y<_;y++){let m=o[y];if(m.isDirectionalLight){let g=n.directional[c];g.direction.setFromMatrixPosition(m.matrixWorld),i.setFromMatrixPosition(m.target.matrixWorld),g.direction.sub(i),g.direction.transformDirection(f),c++}else if(m.isSpotLight){let g=n.spot[d];g.position.setFromMatrixPosition(m.matrixWorld),g.position.applyMatrix4(f),g.direction.setFromMatrixPosition(m.matrixWorld),i.setFromMatrixPosition(m.target.matrixWorld),g.direction.sub(i),g.direction.transformDirection(f),d++}else if(m.isRectAreaLight){let g=n.rectArea[u];g.position.setFromMatrixPosition(m.matrixWorld),g.position.applyMatrix4(f),a.identity(),s.copy(m.matrixWorld),s.premultiply(f),a.extractRotation(s),g.halfWidth.set(.5*m.width,0,0),g.halfHeight.set(0,.5*m.height,0),g.halfWidth.applyMatrix4(a),g.halfHeight.applyMatrix4(a),u++}else if(m.isPointLight){let g=n.point[h];g.position.setFromMatrixPosition(m.matrixWorld),g.position.applyMatrix4(f),h++}else if(m.isHemisphereLight){let g=n.hemi[p];g.direction.setFromMatrixPosition(m.matrixWorld),g.direction.transformDirection(f),p++}}},state:n}}function q1(r){let e=new Zh(r),t=[],n=[],i={lightsArray:t,shadowsArray:n,camera:null,lights:e,transmissionRenderTarget:{}};return{init:function(s){i.camera=s,t.length=0,n.length=0},state:i,setupLights:function(){e.setup(t)},setupLightsView:function(s){e.setupView(t,s)},pushLight:function(s){t.push(s)},pushShadow:function(s){n.push(s)}}}function Jh(r){let e=new WeakMap;return{get:function(t,n=0){let i=e.get(t),s;return i===void 0?(s=new q1(r),e.set(t,[s])):n>=i.length?(s=new q1(r),i.push(s)):s=i[n],s},dispose:function(){e=new WeakMap}}}var Ia=class extends Yn{constructor(e){super(),this.isMeshDepthMaterial=!0,this.type="MeshDepthMaterial",this.depthPacking=3200,this.map=null,this.alphaMap=null,this.displacementMap=null,this.displacementScale=1,this.displacementBias=0,this.wireframe=!1,this.wireframeLinewidth=1,this.setValues(e)}copy(e){return super.copy(e),this.depthPacking=e.depthPacking,this.map=e.map,this.alphaMap=e.alphaMap,this.displacementMap=e.displacementMap,this.displacementScale=e.displacementScale,this.displacementBias=e.displacementBias,this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this}},La=class extends Yn{constructor(e){super(),this.isMeshDistanceMaterial=!0,this.type="MeshDistanceMaterial",this.map=null,this.alphaMap=null,this.displacementMap=null,this.displacementScale=1,this.displacementBias=0,this.setValues(e)}copy(e){return super.copy(e),this.map=e.map,this.alphaMap=e.alphaMap,this.displacementMap=e.displacementMap,this.displacementScale=e.displacementScale,this.displacementBias=e.displacementBias,this}};function Kh(r,e,t){let n=new Li,i=new ne,s=new ne,a=new We,o=new Ia({depthPacking:3201}),l=new La,c={},h=t.maxTextureSize,d={[Tn]:mt,[mt]:Tn,2:2},u=new Zt({defines:{VSM_SAMPLES:8},uniforms:{shadow_pass:{value:null},resolution:{value:new ne},radius:{value:4}},vertexShader:`void main() {
	gl_Position = vec4( position, 1.0 );
}`,fragmentShader:`uniform sampler2D shadow_pass;
uniform vec2 resolution;
uniform float radius;
#include <packing>
void main() {
	const float samples = float( VSM_SAMPLES );
	float mean = 0.0;
	float squared_mean = 0.0;
	float uvStride = samples <= 1.0 ? 0.0 : 2.0 / ( samples - 1.0 );
	float uvStart = samples <= 1.0 ? 0.0 : - 1.0;
	for ( float i = 0.0; i < samples; i ++ ) {
		float uvOffset = uvStart + i * uvStride;
		#ifdef HORIZONTAL_PASS
			vec2 distribution = unpackRGBATo2Half( texture2D( shadow_pass, ( gl_FragCoord.xy + vec2( uvOffset, 0.0 ) * radius ) / resolution ) );
			mean += distribution.x;
			squared_mean += distribution.y * distribution.y + distribution.x * distribution.x;
		#else
			float depth = unpackRGBAToDepth( texture2D( shadow_pass, ( gl_FragCoord.xy + vec2( 0.0, uvOffset ) * radius ) / resolution ) );
			mean += depth;
			squared_mean += depth * depth;
		#endif
	}
	mean = mean / samples;
	squared_mean = squared_mean / samples;
	float std_dev = sqrt( squared_mean - mean * mean );
	gl_FragColor = pack2HalfToRGBA( vec2( mean, std_dev ) );
}`}),p=u.clone();p.defines.HORIZONTAL_PASS=1;let f=new Ze;f.setAttribute("position",new yt(new Float32Array([-1,-1,.5,3,-1,.5,-1,3,.5]),3));let y=new st(f,u),_=this;this.enabled=!1,this.autoUpdate=!0,this.needsUpdate=!1,this.type=sl;let m=this.type;function g(E,C){let F=e.update(y);u.defines.VSM_SAMPLES!==E.blurSamples&&(u.defines.VSM_SAMPLES=E.blurSamples,p.defines.VSM_SAMPLES=E.blurSamples,u.needsUpdate=!0,p.needsUpdate=!0),E.mapPass===null&&(E.mapPass=new hn(i.x,i.y)),u.uniforms.shadow_pass.value=E.map.texture,u.uniforms.resolution.value=E.mapSize,u.uniforms.radius.value=E.radius,r.setRenderTarget(E.mapPass),r.clear(),r.renderBufferDirect(C,null,F,u,y,null),p.uniforms.shadow_pass.value=E.mapPass.texture,p.uniforms.resolution.value=E.mapSize,p.uniforms.radius.value=E.radius,r.setRenderTarget(E.map),r.clear(),r.renderBufferDirect(C,null,F,p,y,null)}function v(E,C,F,N){let k=null,W=F.isPointLight===!0?E.customDistanceMaterial:E.customDepthMaterial;if(W!==void 0)k=W;else if(k=F.isPointLight===!0?l:o,r.localClippingEnabled&&C.clipShadows===!0&&Array.isArray(C.clippingPlanes)&&C.clippingPlanes.length!==0||C.displacementMap&&C.displacementScale!==0||C.alphaMap&&C.alphaTest>0||C.map&&C.alphaTest>0){let z=k.uuid,j=C.uuid,H=c[z];H===void 0&&(H={},c[z]=H);let q=H[j];q===void 0&&(q=k.clone(),H[j]=q,C.addEventListener("dispose",T)),k=q}return k.visible=C.visible,k.wireframe=C.wireframe,k.side=N===on?C.shadowSide!==null?C.shadowSide:C.side:C.shadowSide!==null?C.shadowSide:d[C.side],k.alphaMap=C.alphaMap,k.alphaTest=C.alphaTest,k.map=C.map,k.clipShadows=C.clipShadows,k.clippingPlanes=C.clippingPlanes,k.clipIntersection=C.clipIntersection,k.displacementMap=C.displacementMap,k.displacementScale=C.displacementScale,k.displacementBias=C.displacementBias,k.wireframeLinewidth=C.wireframeLinewidth,k.linewidth=C.linewidth,F.isPointLight===!0&&k.isMeshDistanceMaterial===!0&&(r.properties.get(k).light=F),k}function x(E,C,F,N,k){if(E.visible===!1)return;if(E.layers.test(C.layers)&&(E.isMesh||E.isLine||E.isPoints)&&(E.castShadow||E.receiveShadow&&k===on)&&(!E.frustumCulled||n.intersectsObject(E))){E.modelViewMatrix.multiplyMatrices(F.matrixWorldInverse,E.matrixWorld);let z=e.update(E),j=E.material;if(Array.isArray(j)){let H=z.groups;for(let q=0,K=H.length;q<K;q++){let re=H[q],se=j[re.materialIndex];if(se&&se.visible){let oe=v(E,se,N,k);E.onBeforeShadow(r,E,C,F,z,oe,re),r.renderBufferDirect(F,null,z,oe,E,re),E.onAfterShadow(r,E,C,F,z,oe,re)}}}else if(j.visible){let H=v(E,j,N,k);E.onBeforeShadow(r,E,C,F,z,H,null),r.renderBufferDirect(F,null,z,H,E,null),E.onAfterShadow(r,E,C,F,z,H,null)}}let W=E.children;for(let z=0,j=W.length;z<j;z++)x(W[z],C,F,N,k)}function T(E){E.target.removeEventListener("dispose",T);for(let C in c){let F=c[C],N=E.target.uuid;N in F&&(F[N].dispose(),delete F[N])}}this.render=function(E,C,F){if(_.enabled===!1||_.autoUpdate===!1&&_.needsUpdate===!1||E.length===0)return;let N=r.getRenderTarget(),k=r.getActiveCubeFace(),W=r.getActiveMipmapLevel(),z=r.state;z.setBlending(0),z.buffers.color.setClear(1,1,1,1),z.buffers.depth.setTest(!0),z.setScissorTest(!1);let j=m!==on&&this.type===on,H=m===on&&this.type!==on;for(let q=0,K=E.length;q<K;q++){let re=E[q],se=re.shadow;if(se===void 0){console.warn("THREE.WebGLShadowMap:",re,"has no shadow.");continue}if(se.autoUpdate===!1&&se.needsUpdate===!1)continue;i.copy(se.mapSize);let oe=se.getFrameExtents();if(i.multiply(oe),s.copy(se.mapSize),(i.x>h||i.y>h)&&(i.x>h&&(s.x=Math.floor(h/oe.x),i.x=s.x*oe.x,se.mapSize.x=s.x),i.y>h&&(s.y=Math.floor(h/oe.y),i.y=s.y*oe.y,se.mapSize.y=s.y)),se.map===null||j===!0||H===!0){let Q=this.type!==on?{minFilter:Et,magFilter:Et}:{};se.map!==null&&se.map.dispose(),se.map=new hn(i.x,i.y,Q),se.map.texture.name=re.name+".shadowMap",se.camera.updateProjectionMatrix()}r.setRenderTarget(se.map),r.clear();let ge=se.getViewportCount();for(let Q=0;Q<ge;Q++){let te=se.getViewport(Q);a.set(s.x*te.x,s.y*te.y,s.x*te.z,s.y*te.w),z.viewport(a),se.updateMatrices(re,Q),n=se.getFrustum(),x(C,F,se.camera,re,this.type)}se.isPointLightShadow!==!0&&this.type===on&&g(se,F),se.needsUpdate=!1}m=this.type,_.needsUpdate=!1,r.setRenderTarget(N,k,W)}}var $h={0:1,2:6,4:7,3:5,1:0,6:2,7:4,5:3};function Qh(r){let e=new function(){let M=!1,L=new We,I=null,Y=new We(0,0,0,0);return{setMask:function(O){I===O||M||(r.colorMask(O,O,O,O),I=O)},setLocked:function(O){M=O},setClear:function(O,Z,ee,J,le){le===!0&&(O*=J,Z*=J,ee*=J),L.set(O,Z,ee,J),Y.equals(L)===!1&&(r.clearColor(O,Z,ee,J),Y.copy(L))},reset:function(){M=!1,I=null,Y.set(-1,0,0,0)}}},t=new function(){let M=!1,L=!1,I=null,Y=null,O=null;return{setReversed:function(Z){L=Z},setTest:function(Z){Z?de(r.DEPTH_TEST):ce(r.DEPTH_TEST)},setMask:function(Z){I===Z||M||(r.depthMask(Z),I=Z)},setFunc:function(Z){if(L&&(Z=$h[Z]),Y!==Z){switch(Z){case 0:r.depthFunc(r.NEVER);break;case 1:r.depthFunc(r.ALWAYS);break;case 2:r.depthFunc(r.LESS);break;case 3:default:r.depthFunc(r.LEQUAL);break;case 4:r.depthFunc(r.EQUAL);break;case 5:r.depthFunc(r.GEQUAL);break;case 6:r.depthFunc(r.GREATER);break;case 7:r.depthFunc(r.NOTEQUAL)}Y=Z}},setLocked:function(Z){M=Z},setClear:function(Z){O!==Z&&(r.clearDepth(Z),O=Z)},reset:function(){M=!1,I=null,Y=null,O=null}}},n=new function(){let M=!1,L=null,I=null,Y=null,O=null,Z=null,ee=null,J=null,le=null;return{setTest:function(ue){M||(ue?de(r.STENCIL_TEST):ce(r.STENCIL_TEST))},setMask:function(ue){L===ue||M||(r.stencilMask(ue),L=ue)},setFunc:function(ue,pe,Se){I===ue&&Y===pe&&O===Se||(r.stencilFunc(ue,pe,Se),I=ue,Y=pe,O=Se)},setOp:function(ue,pe,Se){Z===ue&&ee===pe&&J===Se||(r.stencilOp(ue,pe,Se),Z=ue,ee=pe,J=Se)},setLocked:function(ue){M=ue},setClear:function(ue){le!==ue&&(r.clearStencil(ue),le=ue)},reset:function(){M=!1,L=null,I=null,Y=null,O=null,Z=null,ee=null,J=null,le=null}}},i=new WeakMap,s=new WeakMap,a={},o={},l=new WeakMap,c=[],h=null,d=!1,u=null,p=null,f=null,y=null,_=null,m=null,g=null,v=new Ee(0,0,0),x=0,T=!1,E=null,C=null,F=null,N=null,k=null,W=r.getParameter(r.MAX_COMBINED_TEXTURE_IMAGE_UNITS),z=!1,j=0,H=r.getParameter(r.VERSION);H.indexOf("WebGL")!==-1?(j=parseFloat(/^WebGL (\d)/.exec(H)[1]),z=j>=1):H.indexOf("OpenGL ES")!==-1&&(j=parseFloat(/^OpenGL ES (\d)/.exec(H)[1]),z=j>=2);let q=null,K={},re=r.getParameter(r.SCISSOR_BOX),se=r.getParameter(r.VIEWPORT),oe=new We().fromArray(re),ge=new We().fromArray(se);function Q(M,L,I,Y){let O=new Uint8Array(4),Z=r.createTexture();r.bindTexture(M,Z),r.texParameteri(M,r.TEXTURE_MIN_FILTER,r.NEAREST),r.texParameteri(M,r.TEXTURE_MAG_FILTER,r.NEAREST);for(let ee=0;ee<I;ee++)M===r.TEXTURE_3D||M===r.TEXTURE_2D_ARRAY?r.texImage3D(L,0,r.RGBA,1,1,Y,0,r.RGBA,r.UNSIGNED_BYTE,O):r.texImage2D(L+ee,0,r.RGBA,1,1,0,r.RGBA,r.UNSIGNED_BYTE,O);return Z}let te={};function de(M){a[M]!==!0&&(r.enable(M),a[M]=!0)}function ce(M){a[M]!==!1&&(r.disable(M),a[M]=!1)}te[r.TEXTURE_2D]=Q(r.TEXTURE_2D,r.TEXTURE_2D,1),te[r.TEXTURE_CUBE_MAP]=Q(r.TEXTURE_CUBE_MAP,r.TEXTURE_CUBE_MAP_POSITIVE_X,6),te[r.TEXTURE_2D_ARRAY]=Q(r.TEXTURE_2D_ARRAY,r.TEXTURE_2D_ARRAY,1,1),te[r.TEXTURE_3D]=Q(r.TEXTURE_3D,r.TEXTURE_3D,1,1),e.setClear(0,0,0,1),t.setClear(1),n.setClear(0),de(r.DEPTH_TEST),t.setFunc(3),V(!1),A(1),de(r.CULL_FACE),D(0);let R={[Wn]:r.FUNC_ADD,101:r.FUNC_SUBTRACT,102:r.FUNC_REVERSE_SUBTRACT};R[103]=r.MIN,R[104]=r.MAX;let b={200:r.ZERO,201:r.ONE,202:r.SRC_COLOR,[ks]:r.SRC_ALPHA,210:r.SRC_ALPHA_SATURATE,208:r.DST_COLOR,206:r.DST_ALPHA,203:r.ONE_MINUS_SRC_COLOR,[Hs]:r.ONE_MINUS_SRC_ALPHA,209:r.ONE_MINUS_DST_COLOR,207:r.ONE_MINUS_DST_ALPHA,211:r.CONSTANT_COLOR,212:r.ONE_MINUS_CONSTANT_COLOR,213:r.CONSTANT_ALPHA,214:r.ONE_MINUS_CONSTANT_ALPHA};function D(M,L,I,Y,O,Z,ee,J,le,ue){if(M!==0){if(d===!1&&(de(r.BLEND),d=!0),M===5)O=O||L,Z=Z||I,ee=ee||Y,L===p&&O===_||(r.blendEquationSeparate(R[L],R[O]),p=L,_=O),I===f&&Y===y&&Z===m&&ee===g||(r.blendFuncSeparate(b[I],b[Y],b[Z],b[ee]),f=I,y=Y,m=Z,g=ee),J.equals(v)!==!1&&le===x||(r.blendColor(J.r,J.g,J.b,le),v.copy(J),x=le),u=M,T=!1;else if(M!==u||ue!==T){if(p===Wn&&_===Wn||(r.blendEquation(r.FUNC_ADD),p=Wn,_=Wn),ue)switch(M){case 1:r.blendFuncSeparate(r.ONE,r.ONE_MINUS_SRC_ALPHA,r.ONE,r.ONE_MINUS_SRC_ALPHA);break;case 2:r.blendFunc(r.ONE,r.ONE);break;case 3:r.blendFuncSeparate(r.ZERO,r.ONE_MINUS_SRC_COLOR,r.ZERO,r.ONE);break;case 4:r.blendFuncSeparate(r.ZERO,r.SRC_COLOR,r.ZERO,r.SRC_ALPHA);break;default:console.error("THREE.WebGLState: Invalid blending: ",M)}else switch(M){case 1:r.blendFuncSeparate(r.SRC_ALPHA,r.ONE_MINUS_SRC_ALPHA,r.ONE,r.ONE_MINUS_SRC_ALPHA);break;case 2:r.blendFunc(r.SRC_ALPHA,r.ONE);break;case 3:r.blendFuncSeparate(r.ZERO,r.ONE_MINUS_SRC_COLOR,r.ZERO,r.ONE);break;case 4:r.blendFunc(r.ZERO,r.SRC_COLOR);break;default:console.error("THREE.WebGLState: Invalid blending: ",M)}f=null,y=null,m=null,g=null,v.set(0,0,0),x=0,u=M,T=ue}}else d===!0&&(ce(r.BLEND),d=!1)}function V(M){E!==M&&(M?r.frontFace(r.CW):r.frontFace(r.CCW),E=M)}function A(M){M!==0?(de(r.CULL_FACE),M!==C&&(M===1?r.cullFace(r.BACK):M===2?r.cullFace(r.FRONT):r.cullFace(r.FRONT_AND_BACK))):ce(r.CULL_FACE),C=M}function P(M,L,I){M?(de(r.POLYGON_OFFSET_FILL),N===L&&k===I||(r.polygonOffset(L,I),N=L,k=I)):ce(r.POLYGON_OFFSET_FILL)}return{buffers:{color:e,depth:t,stencil:n},enable:de,disable:ce,bindFramebuffer:function(M,L){return o[M]!==L&&(r.bindFramebuffer(M,L),o[M]=L,M===r.DRAW_FRAMEBUFFER&&(o[r.FRAMEBUFFER]=L),M===r.FRAMEBUFFER&&(o[r.DRAW_FRAMEBUFFER]=L),!0)},drawBuffers:function(M,L){let I=c,Y=!1;if(M){I=l.get(L),I===void 0&&(I=[],l.set(L,I));let O=M.textures;if(I.length!==O.length||I[0]!==r.COLOR_ATTACHMENT0){for(let Z=0,ee=O.length;Z<ee;Z++)I[Z]=r.COLOR_ATTACHMENT0+Z;I.length=O.length,Y=!0}}else I[0]!==r.BACK&&(I[0]=r.BACK,Y=!0);Y&&r.drawBuffers(I)},useProgram:function(M){return h!==M&&(r.useProgram(M),h=M,!0)},setBlending:D,setMaterial:function(M,L){M.side===2?ce(r.CULL_FACE):de(r.CULL_FACE);let I=M.side===mt;L&&(I=!I),V(I),M.blending===1&&M.transparent===!1?D(0):D(M.blending,M.blendEquation,M.blendSrc,M.blendDst,M.blendEquationAlpha,M.blendSrcAlpha,M.blendDstAlpha,M.blendColor,M.blendAlpha,M.premultipliedAlpha),t.setFunc(M.depthFunc),t.setTest(M.depthTest),t.setMask(M.depthWrite),e.setMask(M.colorWrite);let Y=M.stencilWrite;n.setTest(Y),Y&&(n.setMask(M.stencilWriteMask),n.setFunc(M.stencilFunc,M.stencilRef,M.stencilFuncMask),n.setOp(M.stencilFail,M.stencilZFail,M.stencilZPass)),P(M.polygonOffset,M.polygonOffsetFactor,M.polygonOffsetUnits),M.alphaToCoverage===!0?de(r.SAMPLE_ALPHA_TO_COVERAGE):ce(r.SAMPLE_ALPHA_TO_COVERAGE)},setFlipSided:V,setCullFace:A,setLineWidth:function(M){M!==F&&(z&&r.lineWidth(M),F=M)},setPolygonOffset:P,setScissorTest:function(M){M?de(r.SCISSOR_TEST):ce(r.SCISSOR_TEST)},activeTexture:function(M){M===void 0&&(M=r.TEXTURE0+W-1),q!==M&&(r.activeTexture(M),q=M)},bindTexture:function(M,L,I){I===void 0&&(I=q===null?r.TEXTURE0+W-1:q);let Y=K[I];Y===void 0&&(Y={type:void 0,texture:void 0},K[I]=Y),Y.type===M&&Y.texture===L||(q!==I&&(r.activeTexture(I),q=I),r.bindTexture(M,L||te[M]),Y.type=M,Y.texture=L)},unbindTexture:function(){let M=K[q];M!==void 0&&M.type!==void 0&&(r.bindTexture(M.type,null),M.type=void 0,M.texture=void 0)},compressedTexImage2D:function(){try{r.compressedTexImage2D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},compressedTexImage3D:function(){try{r.compressedTexImage3D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},texImage2D:function(){try{r.texImage2D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},texImage3D:function(){try{r.texImage3D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},updateUBOMapping:function(M,L){let I=s.get(L);I===void 0&&(I=new WeakMap,s.set(L,I));let Y=I.get(M);Y===void 0&&(Y=r.getUniformBlockIndex(L,M.name),I.set(M,Y))},uniformBlockBinding:function(M,L){let I=s.get(L).get(M);i.get(L)!==I&&(r.uniformBlockBinding(L,I,M.__bindingPointIndex),i.set(L,I))},texStorage2D:function(){try{r.texStorage2D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},texStorage3D:function(){try{r.texStorage3D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},texSubImage2D:function(){try{r.texSubImage2D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},texSubImage3D:function(){try{r.texSubImage3D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},compressedTexSubImage2D:function(){try{r.compressedTexSubImage2D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},compressedTexSubImage3D:function(){try{r.compressedTexSubImage3D.apply(r,arguments)}catch(M){console.error("THREE.WebGLState:",M)}},scissor:function(M){oe.equals(M)===!1&&(r.scissor(M.x,M.y,M.z,M.w),oe.copy(M))},viewport:function(M){ge.equals(M)===!1&&(r.viewport(M.x,M.y,M.z,M.w),ge.copy(M))},reset:function(){r.disable(r.BLEND),r.disable(r.CULL_FACE),r.disable(r.DEPTH_TEST),r.disable(r.POLYGON_OFFSET_FILL),r.disable(r.SCISSOR_TEST),r.disable(r.STENCIL_TEST),r.disable(r.SAMPLE_ALPHA_TO_COVERAGE),r.blendEquation(r.FUNC_ADD),r.blendFunc(r.ONE,r.ZERO),r.blendFuncSeparate(r.ONE,r.ZERO,r.ONE,r.ZERO),r.blendColor(0,0,0,0),r.colorMask(!0,!0,!0,!0),r.clearColor(0,0,0,0),r.depthMask(!0),r.depthFunc(r.LESS),r.clearDepth(1),r.stencilMask(4294967295),r.stencilFunc(r.ALWAYS,0,4294967295),r.stencilOp(r.KEEP,r.KEEP,r.KEEP),r.clearStencil(0),r.cullFace(r.BACK),r.frontFace(r.CCW),r.polygonOffset(0,0),r.activeTexture(r.TEXTURE0),r.bindFramebuffer(r.FRAMEBUFFER,null),r.bindFramebuffer(r.DRAW_FRAMEBUFFER,null),r.bindFramebuffer(r.READ_FRAMEBUFFER,null),r.useProgram(null),r.lineWidth(1),r.scissor(0,0,r.canvas.width,r.canvas.height),r.viewport(0,0,r.canvas.width,r.canvas.height),a={},q=null,K={},o={},l=new WeakMap,c=[],h=null,d=!1,u=null,p=null,f=null,y=null,_=null,m=null,g=null,v=new Ee(0,0,0),x=0,T=!1,E=null,C=null,F=null,N=null,k=null,oe.set(0,0,r.canvas.width,r.canvas.height),ge.set(0,0,r.canvas.width,r.canvas.height),e.reset(),t.reset(),n.reset()}}}function Y1(r,e,t,n){let i=function(s){switch(s){case cn:case ol:return{byteLength:1,components:1};case ir:case ll:case pr:return{byteLength:2,components:1};case bo:case Mo:return{byteLength:2,components:4};case qn:case yo:case Yt:return{byteLength:4,components:1};case cl:return{byteLength:4,components:3}}throw new Error(`Unknown texture type ${s}.`)}(n);switch(t){case hl:case dl:return r*e;case pl:return r*e*2;case So:case wo:return r*e/i.components*i.byteLength;case ml:case To:return r*e*2/i.components*i.byteLength;case ul:return r*e*3/i.components*i.byteLength;case Ft:case Eo:return r*e*4/i.components*i.byteLength;case n0:case i0:return Math.floor((r+3)/4)*Math.floor((e+3)/4)*8;case r0:case s0:return Math.floor((r+3)/4)*Math.floor((e+3)/4)*16;case qs:case Zs:return Math.max(r,16)*Math.max(e,8)/4;case js:case Ys:return Math.max(r,8)*Math.max(e,8)/2;case Js:case Ks:return Math.floor((r+3)/4)*Math.floor((e+3)/4)*8;case $s:case Qs:return Math.floor((r+3)/4)*Math.floor((e+3)/4)*16;case ea:return Math.floor((r+4)/5)*Math.floor((e+3)/4)*16;case ta:return Math.floor((r+4)/5)*Math.floor((e+4)/5)*16;case na:return Math.floor((r+5)/6)*Math.floor((e+4)/5)*16;case ia:return Math.floor((r+5)/6)*Math.floor((e+5)/6)*16;case ra:return Math.floor((r+7)/8)*Math.floor((e+4)/5)*16;case sa:return Math.floor((r+7)/8)*Math.floor((e+5)/6)*16;case aa:return Math.floor((r+7)/8)*Math.floor((e+7)/8)*16;case oa:return Math.floor((r+9)/10)*Math.floor((e+4)/5)*16;case la:return Math.floor((r+9)/10)*Math.floor((e+5)/6)*16;case ca:return Math.floor((r+9)/10)*Math.floor((e+7)/8)*16;case ha:return Math.floor((r+9)/10)*Math.floor((e+9)/10)*16;case ua:return Math.floor((r+11)/12)*Math.floor((e+9)/10)*16;case da:return Math.floor((r+11)/12)*Math.floor((e+11)/12)*16;case a0:case pa:case ma:return Math.ceil(r/4)*Math.ceil(e/4)*16;case fl:case fa:return Math.ceil(r/4)*Math.ceil(e/4)*8;case ga:case va:return Math.ceil(r/4)*Math.ceil(e/4)*16}throw new Error(`Unable to determine texture byte length for ${t} format.`)}function eu(r,e,t,n,i,s,a){let o=e.has("WEBGL_multisampled_render_to_texture")?e.get("WEBGL_multisampled_render_to_texture"):null,l=typeof navigator<"u"&&/OculusBrowser/g.test(navigator.userAgent),c=new ne,h=new WeakMap,d,u=new WeakMap,p=!1;try{p=typeof OffscreenCanvas<"u"&&new OffscreenCanvas(1,1).getContext("2d")!==null}catch{}function f(R,b){return p?new OffscreenCanvas(R,b):m0("canvas")}function y(R,b,D){let V=1,A=ce(R);if((A.width>D||A.height>D)&&(V=D/Math.max(A.width,A.height)),V<1){if(typeof HTMLImageElement<"u"&&R instanceof HTMLImageElement||typeof HTMLCanvasElement<"u"&&R instanceof HTMLCanvasElement||typeof ImageBitmap<"u"&&R instanceof ImageBitmap||typeof VideoFrame<"u"&&R instanceof VideoFrame){let P=Math.floor(V*A.width),M=Math.floor(V*A.height);d===void 0&&(d=f(P,M));let L=b?f(P,M):d;return L.width=P,L.height=M,L.getContext("2d").drawImage(R,0,0,P,M),console.warn("THREE.WebGLRenderer: Texture has been resized from ("+A.width+"x"+A.height+") to ("+P+"x"+M+")."),L}return"data"in R&&console.warn("THREE.WebGLRenderer: Image in DataTexture is too big ("+A.width+"x"+A.height+")."),R}return R}function _(R){return R.generateMipmaps&&R.minFilter!==Et&&R.minFilter!==qt}function m(R){r.generateMipmap(R)}function g(R,b,D,V,A=!1){if(R!==null){if(r[R]!==void 0)return r[R];console.warn("THREE.WebGLRenderer: Attempt to use non-existing WebGL internal format '"+R+"'")}let P=b;if(b===r.RED&&(D===r.FLOAT&&(P=r.R32F),D===r.HALF_FLOAT&&(P=r.R16F),D===r.UNSIGNED_BYTE&&(P=r.R8)),b===r.RED_INTEGER&&(D===r.UNSIGNED_BYTE&&(P=r.R8UI),D===r.UNSIGNED_SHORT&&(P=r.R16UI),D===r.UNSIGNED_INT&&(P=r.R32UI),D===r.BYTE&&(P=r.R8I),D===r.SHORT&&(P=r.R16I),D===r.INT&&(P=r.R32I)),b===r.RG&&(D===r.FLOAT&&(P=r.RG32F),D===r.HALF_FLOAT&&(P=r.RG16F),D===r.UNSIGNED_BYTE&&(P=r.RG8)),b===r.RG_INTEGER&&(D===r.UNSIGNED_BYTE&&(P=r.RG8UI),D===r.UNSIGNED_SHORT&&(P=r.RG16UI),D===r.UNSIGNED_INT&&(P=r.RG32UI),D===r.BYTE&&(P=r.RG8I),D===r.SHORT&&(P=r.RG16I),D===r.INT&&(P=r.RG32I)),b===r.RGB_INTEGER&&(D===r.UNSIGNED_BYTE&&(P=r.RGB8UI),D===r.UNSIGNED_SHORT&&(P=r.RGB16UI),D===r.UNSIGNED_INT&&(P=r.RGB32UI),D===r.BYTE&&(P=r.RGB8I),D===r.SHORT&&(P=r.RGB16I),D===r.INT&&(P=r.RGB32I)),b===r.RGBA_INTEGER&&(D===r.UNSIGNED_BYTE&&(P=r.RGBA8UI),D===r.UNSIGNED_SHORT&&(P=r.RGBA16UI),D===r.UNSIGNED_INT&&(P=r.RGBA32UI),D===r.BYTE&&(P=r.RGBA8I),D===r.SHORT&&(P=r.RGBA16I),D===r.INT&&(P=r.RGBA32I)),b===r.RGB&&D===r.UNSIGNED_INT_5_9_9_9_REV&&(P=r.RGB9_E5),b===r.RGBA){let M=A?h0:Fe.getTransfer(V);D===r.FLOAT&&(P=r.RGBA32F),D===r.HALF_FLOAT&&(P=r.RGBA16F),D===r.UNSIGNED_BYTE&&(P=M===He?r.SRGB8_ALPHA8:r.RGBA8),D===r.UNSIGNED_SHORT_4_4_4_4&&(P=r.RGBA4),D===r.UNSIGNED_SHORT_5_5_5_1&&(P=r.RGB5_A1)}return P!==r.R16F&&P!==r.R32F&&P!==r.RG16F&&P!==r.RG32F&&P!==r.RGBA16F&&P!==r.RGBA32F||e.get("EXT_color_buffer_float"),P}function v(R,b){let D;return R?b===null||b===qn||b===Ai?D=r.DEPTH24_STENCIL8:b===Yt?D=r.DEPTH32F_STENCIL8:b===ir&&(D=r.DEPTH24_STENCIL8,console.warn("DepthTexture: 16 bit depth attachment is not supported with stencil. Using 24-bit attachment.")):b===null||b===qn||b===Ai?D=r.DEPTH_COMPONENT24:b===Yt?D=r.DEPTH_COMPONENT32F:b===ir&&(D=r.DEPTH_COMPONENT16),D}function x(R,b){return _(R)===!0||R.isFramebufferTexture&&R.minFilter!==Et&&R.minFilter!==qt?Math.log2(Math.max(b.width,b.height))+1:R.mipmaps!==void 0&&R.mipmaps.length>0?R.mipmaps.length:R.isCompressedTexture&&Array.isArray(R.image)?b.mipmaps.length:1}function T(R){let b=R.target;b.removeEventListener("dispose",T),function(D){let V=n.get(D);if(V.__webglInit===void 0)return;let A=D.source,P=u.get(A);if(P){let M=P[V.__cacheKey];M.usedTimes--,M.usedTimes===0&&C(D),Object.keys(P).length===0&&u.delete(A)}n.remove(D)}(b),b.isVideoTexture&&h.delete(b)}function E(R){let b=R.target;b.removeEventListener("dispose",E),function(D){let V=n.get(D);if(D.depthTexture&&D.depthTexture.dispose(),D.isWebGLCubeRenderTarget)for(let P=0;P<6;P++){if(Array.isArray(V.__webglFramebuffer[P]))for(let M=0;M<V.__webglFramebuffer[P].length;M++)r.deleteFramebuffer(V.__webglFramebuffer[P][M]);else r.deleteFramebuffer(V.__webglFramebuffer[P]);V.__webglDepthbuffer&&r.deleteRenderbuffer(V.__webglDepthbuffer[P])}else{if(Array.isArray(V.__webglFramebuffer))for(let P=0;P<V.__webglFramebuffer.length;P++)r.deleteFramebuffer(V.__webglFramebuffer[P]);else r.deleteFramebuffer(V.__webglFramebuffer);if(V.__webglDepthbuffer&&r.deleteRenderbuffer(V.__webglDepthbuffer),V.__webglMultisampledFramebuffer&&r.deleteFramebuffer(V.__webglMultisampledFramebuffer),V.__webglColorRenderbuffer)for(let P=0;P<V.__webglColorRenderbuffer.length;P++)V.__webglColorRenderbuffer[P]&&r.deleteRenderbuffer(V.__webglColorRenderbuffer[P]);V.__webglDepthRenderbuffer&&r.deleteRenderbuffer(V.__webglDepthRenderbuffer)}let A=D.textures;for(let P=0,M=A.length;P<M;P++){let L=n.get(A[P]);L.__webglTexture&&(r.deleteTexture(L.__webglTexture),a.memory.textures--),n.remove(A[P])}n.remove(D)}(b)}function C(R){let b=n.get(R);r.deleteTexture(b.__webglTexture);let D=R.source;delete u.get(D)[b.__cacheKey],a.memory.textures--}let F=0;function N(R,b){let D=n.get(R);if(R.isVideoTexture&&function(V){let A=a.render.frame;h.get(V)!==A&&(h.set(V,A),V.update())}(R),R.isRenderTargetTexture===!1&&R.version>0&&D.__version!==R.version){let V=R.image;if(V===null)console.warn("THREE.WebGLRenderer: Texture marked for update but no image data found.");else{if(V.complete!==!1)return void q(D,R,b);console.warn("THREE.WebGLRenderer: Texture marked for update but image is incomplete")}}t.bindTexture(r.TEXTURE_2D,D.__webglTexture,r.TEXTURE0+b)}let k={[Ws]:r.REPEAT,[nr]:r.CLAMP_TO_EDGE,[Xs]:r.MIRRORED_REPEAT},W={[Et]:r.NEAREST,[uc]:r.NEAREST_MIPMAP_NEAREST,[Ar]:r.NEAREST_MIPMAP_LINEAR,[qt]:r.LINEAR,[is]:r.LINEAR_MIPMAP_NEAREST,[bi]:r.LINEAR_MIPMAP_LINEAR},z={512:r.NEVER,519:r.ALWAYS,513:r.LESS,[gl]:r.LEQUAL,514:r.EQUAL,518:r.GEQUAL,516:r.GREATER,517:r.NOTEQUAL};function j(R,b){if(b.type!==Yt||e.has("OES_texture_float_linear")!==!1||b.magFilter!==qt&&b.magFilter!==is&&b.magFilter!==Ar&&b.magFilter!==bi&&b.minFilter!==qt&&b.minFilter!==is&&b.minFilter!==Ar&&b.minFilter!==bi||console.warn("THREE.WebGLRenderer: Unable to use linear filtering with floating point textures. OES_texture_float_linear not supported on this device."),r.texParameteri(R,r.TEXTURE_WRAP_S,k[b.wrapS]),r.texParameteri(R,r.TEXTURE_WRAP_T,k[b.wrapT]),R!==r.TEXTURE_3D&&R!==r.TEXTURE_2D_ARRAY||r.texParameteri(R,r.TEXTURE_WRAP_R,k[b.wrapR]),r.texParameteri(R,r.TEXTURE_MAG_FILTER,W[b.magFilter]),r.texParameteri(R,r.TEXTURE_MIN_FILTER,W[b.minFilter]),b.compareFunction&&(r.texParameteri(R,r.TEXTURE_COMPARE_MODE,r.COMPARE_REF_TO_TEXTURE),r.texParameteri(R,r.TEXTURE_COMPARE_FUNC,z[b.compareFunction])),e.has("EXT_texture_filter_anisotropic")===!0){if(b.magFilter===Et||b.minFilter!==Ar&&b.minFilter!==bi||b.type===Yt&&e.has("OES_texture_float_linear")===!1)return;if(b.anisotropy>1||n.get(b).__currentAnisotropy){let D=e.get("EXT_texture_filter_anisotropic");r.texParameterf(R,D.TEXTURE_MAX_ANISOTROPY_EXT,Math.min(b.anisotropy,i.getMaxAnisotropy())),n.get(b).__currentAnisotropy=b.anisotropy}}}function H(R,b){let D=!1;R.__webglInit===void 0&&(R.__webglInit=!0,b.addEventListener("dispose",T));let V=b.source,A=u.get(V);A===void 0&&(A={},u.set(V,A));let P=function(M){let L=[];return L.push(M.wrapS),L.push(M.wrapT),L.push(M.wrapR||0),L.push(M.magFilter),L.push(M.minFilter),L.push(M.anisotropy),L.push(M.internalFormat),L.push(M.format),L.push(M.type),L.push(M.generateMipmaps),L.push(M.premultiplyAlpha),L.push(M.flipY),L.push(M.unpackAlignment),L.push(M.colorSpace),L.join()}(b);if(P!==R.__cacheKey){A[P]===void 0&&(A[P]={texture:r.createTexture(),usedTimes:0},a.memory.textures++,D=!0),A[P].usedTimes++;let M=A[R.__cacheKey];M!==void 0&&(A[R.__cacheKey].usedTimes--,M.usedTimes===0&&C(b)),R.__cacheKey=P,R.__webglTexture=A[P].texture}return D}function q(R,b,D){let V=r.TEXTURE_2D;(b.isDataArrayTexture||b.isCompressedArrayTexture)&&(V=r.TEXTURE_2D_ARRAY),b.isData3DTexture&&(V=r.TEXTURE_3D);let A=H(R,b),P=b.source;t.bindTexture(V,R.__webglTexture,r.TEXTURE0+D);let M=n.get(P);if(P.version!==M.__version||A===!0){t.activeTexture(r.TEXTURE0+D);let L=Fe.getPrimaries(Fe.workingColorSpace),I=b.colorSpace===yi?null:Fe.getPrimaries(b.colorSpace),Y=b.colorSpace===yi||L===I?r.NONE:r.BROWSER_DEFAULT_WEBGL;r.pixelStorei(r.UNPACK_FLIP_Y_WEBGL,b.flipY),r.pixelStorei(r.UNPACK_PREMULTIPLY_ALPHA_WEBGL,b.premultiplyAlpha),r.pixelStorei(r.UNPACK_ALIGNMENT,b.unpackAlignment),r.pixelStorei(r.UNPACK_COLORSPACE_CONVERSION_WEBGL,Y);let O=y(b.image,!1,i.maxTextureSize);O=de(b,O);let Z=s.convert(b.format,b.colorSpace),ee=s.convert(b.type),J,le=g(b.internalFormat,Z,ee,b.colorSpace,b.isVideoTexture);j(V,b);let ue=b.mipmaps,pe=b.isVideoTexture!==!0,Se=M.__version===void 0||A===!0,Ie=P.dataReady,Pe=x(b,O);if(b.isDepthTexture)le=v(b.format===Ri,b.type),Se&&(pe?t.texStorage2D(r.TEXTURE_2D,1,le,O.width,O.height):t.texImage2D(r.TEXTURE_2D,0,le,O.width,O.height,0,Z,ee,null));else if(b.isDataTexture)if(ue.length>0){pe&&Se&&t.texStorage2D(r.TEXTURE_2D,Pe,le,ue[0].width,ue[0].height);for(let ve=0,De=ue.length;ve<De;ve++)J=ue[ve],pe?Ie&&t.texSubImage2D(r.TEXTURE_2D,ve,0,0,J.width,J.height,Z,ee,J.data):t.texImage2D(r.TEXTURE_2D,ve,le,J.width,J.height,0,Z,ee,J.data);b.generateMipmaps=!1}else pe?(Se&&t.texStorage2D(r.TEXTURE_2D,Pe,le,O.width,O.height),Ie&&t.texSubImage2D(r.TEXTURE_2D,0,0,0,O.width,O.height,Z,ee,O.data)):t.texImage2D(r.TEXTURE_2D,0,le,O.width,O.height,0,Z,ee,O.data);else if(b.isCompressedTexture)if(b.isCompressedArrayTexture){pe&&Se&&t.texStorage3D(r.TEXTURE_2D_ARRAY,Pe,le,ue[0].width,ue[0].height,O.depth);for(let ve=0,De=ue.length;ve<De;ve++)if(J=ue[ve],b.format!==Ft)if(Z!==null)if(pe){if(Ie)if(b.layerUpdates.size>0){let Be=Y1(J.width,J.height,b.format,b.type);for(let Xe of b.layerUpdates){let fe=J.data.subarray(Xe*Be/J.data.BYTES_PER_ELEMENT,(Xe+1)*Be/J.data.BYTES_PER_ELEMENT);t.compressedTexSubImage3D(r.TEXTURE_2D_ARRAY,ve,0,0,Xe,J.width,J.height,1,Z,fe,0,0)}b.clearLayerUpdates()}else t.compressedTexSubImage3D(r.TEXTURE_2D_ARRAY,ve,0,0,0,J.width,J.height,O.depth,Z,J.data,0,0)}else t.compressedTexImage3D(r.TEXTURE_2D_ARRAY,ve,le,J.width,J.height,O.depth,0,J.data,0,0);else console.warn("THREE.WebGLRenderer: Attempt to load unsupported compressed texture format in .uploadTexture()");else pe?Ie&&t.texSubImage3D(r.TEXTURE_2D_ARRAY,ve,0,0,0,J.width,J.height,O.depth,Z,ee,J.data):t.texImage3D(r.TEXTURE_2D_ARRAY,ve,le,J.width,J.height,O.depth,0,Z,ee,J.data)}else{pe&&Se&&t.texStorage2D(r.TEXTURE_2D,Pe,le,ue[0].width,ue[0].height);for(let ve=0,De=ue.length;ve<De;ve++)J=ue[ve],b.format!==Ft?Z!==null?pe?Ie&&t.compressedTexSubImage2D(r.TEXTURE_2D,ve,0,0,J.width,J.height,Z,J.data):t.compressedTexImage2D(r.TEXTURE_2D,ve,le,J.width,J.height,0,J.data):console.warn("THREE.WebGLRenderer: Attempt to load unsupported compressed texture format in .uploadTexture()"):pe?Ie&&t.texSubImage2D(r.TEXTURE_2D,ve,0,0,J.width,J.height,Z,ee,J.data):t.texImage2D(r.TEXTURE_2D,ve,le,J.width,J.height,0,Z,ee,J.data)}else if(b.isDataArrayTexture)if(pe){if(Se&&t.texStorage3D(r.TEXTURE_2D_ARRAY,Pe,le,O.width,O.height,O.depth),Ie)if(b.layerUpdates.size>0){let ve=Y1(O.width,O.height,b.format,b.type);for(let De of b.layerUpdates){let Be=O.data.subarray(De*ve/O.data.BYTES_PER_ELEMENT,(De+1)*ve/O.data.BYTES_PER_ELEMENT);t.texSubImage3D(r.TEXTURE_2D_ARRAY,0,0,0,De,O.width,O.height,1,Z,ee,Be)}b.clearLayerUpdates()}else t.texSubImage3D(r.TEXTURE_2D_ARRAY,0,0,0,0,O.width,O.height,O.depth,Z,ee,O.data)}else t.texImage3D(r.TEXTURE_2D_ARRAY,0,le,O.width,O.height,O.depth,0,Z,ee,O.data);else if(b.isData3DTexture)pe?(Se&&t.texStorage3D(r.TEXTURE_3D,Pe,le,O.width,O.height,O.depth),Ie&&t.texSubImage3D(r.TEXTURE_3D,0,0,0,0,O.width,O.height,O.depth,Z,ee,O.data)):t.texImage3D(r.TEXTURE_3D,0,le,O.width,O.height,O.depth,0,Z,ee,O.data);else if(b.isFramebufferTexture){if(Se)if(pe)t.texStorage2D(r.TEXTURE_2D,Pe,le,O.width,O.height);else{let ve=O.width,De=O.height;for(let Be=0;Be<Pe;Be++)t.texImage2D(r.TEXTURE_2D,Be,le,ve,De,0,Z,ee,null),ve>>=1,De>>=1}}else if(ue.length>0){if(pe&&Se){let ve=ce(ue[0]);t.texStorage2D(r.TEXTURE_2D,Pe,le,ve.width,ve.height)}for(let ve=0,De=ue.length;ve<De;ve++)J=ue[ve],pe?Ie&&t.texSubImage2D(r.TEXTURE_2D,ve,0,0,Z,ee,J):t.texImage2D(r.TEXTURE_2D,ve,le,Z,ee,J);b.generateMipmaps=!1}else if(pe){if(Se){let ve=ce(O);t.texStorage2D(r.TEXTURE_2D,Pe,le,ve.width,ve.height)}Ie&&t.texSubImage2D(r.TEXTURE_2D,0,0,0,Z,ee,O)}else t.texImage2D(r.TEXTURE_2D,0,le,Z,ee,O);_(b)&&m(V),M.__version=P.version,b.onUpdate&&b.onUpdate(b)}R.__version=b.version}function K(R,b,D,V,A,P){let M=s.convert(D.format,D.colorSpace),L=s.convert(D.type),I=g(D.internalFormat,M,L,D.colorSpace);if(!n.get(b).__hasExternalTextures){let Y=Math.max(1,b.width>>P),O=Math.max(1,b.height>>P);A===r.TEXTURE_3D||A===r.TEXTURE_2D_ARRAY?t.texImage3D(A,P,I,Y,O,b.depth,0,M,L,null):t.texImage2D(A,P,I,Y,O,0,M,L,null)}t.bindFramebuffer(r.FRAMEBUFFER,R),te(b)?o.framebufferTexture2DMultisampleEXT(r.FRAMEBUFFER,V,A,n.get(D).__webglTexture,0,Q(b)):(A===r.TEXTURE_2D||A>=r.TEXTURE_CUBE_MAP_POSITIVE_X&&A<=r.TEXTURE_CUBE_MAP_NEGATIVE_Z)&&r.framebufferTexture2D(r.FRAMEBUFFER,V,A,n.get(D).__webglTexture,P),t.bindFramebuffer(r.FRAMEBUFFER,null)}function re(R,b,D){if(r.bindRenderbuffer(r.RENDERBUFFER,R),b.depthBuffer){let V=b.depthTexture,A=V&&V.isDepthTexture?V.type:null,P=v(b.stencilBuffer,A),M=b.stencilBuffer?r.DEPTH_STENCIL_ATTACHMENT:r.DEPTH_ATTACHMENT,L=Q(b);te(b)?o.renderbufferStorageMultisampleEXT(r.RENDERBUFFER,L,P,b.width,b.height):D?r.renderbufferStorageMultisample(r.RENDERBUFFER,L,P,b.width,b.height):r.renderbufferStorage(r.RENDERBUFFER,P,b.width,b.height),r.framebufferRenderbuffer(r.FRAMEBUFFER,M,r.RENDERBUFFER,R)}else{let V=b.textures;for(let A=0;A<V.length;A++){let P=V[A],M=s.convert(P.format,P.colorSpace),L=s.convert(P.type),I=g(P.internalFormat,M,L,P.colorSpace),Y=Q(b);D&&te(b)===!1?r.renderbufferStorageMultisample(r.RENDERBUFFER,Y,I,b.width,b.height):te(b)?o.renderbufferStorageMultisampleEXT(r.RENDERBUFFER,Y,I,b.width,b.height):r.renderbufferStorage(r.RENDERBUFFER,I,b.width,b.height)}}r.bindRenderbuffer(r.RENDERBUFFER,null)}function se(R){let b=n.get(R),D=R.isWebGLCubeRenderTarget===!0;if(b.__boundDepthTexture!==R.depthTexture){let V=R.depthTexture;if(b.__depthDisposeCallback&&b.__depthDisposeCallback(),V){let A=()=>{delete b.__boundDepthTexture,delete b.__depthDisposeCallback,V.removeEventListener("dispose",A)};V.addEventListener("dispose",A),b.__depthDisposeCallback=A}b.__boundDepthTexture=V}if(R.depthTexture&&!b.__autoAllocateDepthBuffer){if(D)throw new Error("target.depthTexture not supported in Cube render targets");(function(V,A){if(A&&A.isWebGLCubeRenderTarget)throw new Error("Depth Texture with cube render targets is not supported");if(t.bindFramebuffer(r.FRAMEBUFFER,V),!A.depthTexture||!A.depthTexture.isDepthTexture)throw new Error("renderTarget.depthTexture must be an instance of THREE.DepthTexture");n.get(A.depthTexture).__webglTexture&&A.depthTexture.image.width===A.width&&A.depthTexture.image.height===A.height||(A.depthTexture.image.width=A.width,A.depthTexture.image.height=A.height,A.depthTexture.needsUpdate=!0),N(A.depthTexture,0);let P=n.get(A.depthTexture).__webglTexture,M=Q(A);if(A.depthTexture.format===rr)te(A)?o.framebufferTexture2DMultisampleEXT(r.FRAMEBUFFER,r.DEPTH_ATTACHMENT,r.TEXTURE_2D,P,0,M):r.framebufferTexture2D(r.FRAMEBUFFER,r.DEPTH_ATTACHMENT,r.TEXTURE_2D,P,0);else{if(A.depthTexture.format!==Ri)throw new Error("Unknown depthTexture format");te(A)?o.framebufferTexture2DMultisampleEXT(r.FRAMEBUFFER,r.DEPTH_STENCIL_ATTACHMENT,r.TEXTURE_2D,P,0,M):r.framebufferTexture2D(r.FRAMEBUFFER,r.DEPTH_STENCIL_ATTACHMENT,r.TEXTURE_2D,P,0)}})(b.__webglFramebuffer,R)}else if(D){b.__webglDepthbuffer=[];for(let V=0;V<6;V++)if(t.bindFramebuffer(r.FRAMEBUFFER,b.__webglFramebuffer[V]),b.__webglDepthbuffer[V]===void 0)b.__webglDepthbuffer[V]=r.createRenderbuffer(),re(b.__webglDepthbuffer[V],R,!1);else{let A=R.stencilBuffer?r.DEPTH_STENCIL_ATTACHMENT:r.DEPTH_ATTACHMENT,P=b.__webglDepthbuffer[V];r.bindRenderbuffer(r.RENDERBUFFER,P),r.framebufferRenderbuffer(r.FRAMEBUFFER,A,r.RENDERBUFFER,P)}}else if(t.bindFramebuffer(r.FRAMEBUFFER,b.__webglFramebuffer),b.__webglDepthbuffer===void 0)b.__webglDepthbuffer=r.createRenderbuffer(),re(b.__webglDepthbuffer,R,!1);else{let V=R.stencilBuffer?r.DEPTH_STENCIL_ATTACHMENT:r.DEPTH_ATTACHMENT,A=b.__webglDepthbuffer;r.bindRenderbuffer(r.RENDERBUFFER,A),r.framebufferRenderbuffer(r.FRAMEBUFFER,V,r.RENDERBUFFER,A)}t.bindFramebuffer(r.FRAMEBUFFER,null)}let oe=[],ge=[];function Q(R){return Math.min(i.maxSamples,R.samples)}function te(R){let b=n.get(R);return R.samples>0&&e.has("WEBGL_multisampled_render_to_texture")===!0&&b.__useRenderToTexture!==!1}function de(R,b){let D=R.colorSpace,V=R.format,A=R.type;return R.isCompressedTexture===!0||R.isVideoTexture===!0||D!==An&&D!==yi&&(Fe.getTransfer(D)===He?V===Ft&&A===cn||console.warn("THREE.WebGLTextures: sRGB encoded textures have to use RGBAFormat and UnsignedByteType."):console.error("THREE.WebGLTextures: Unsupported texture color space:",D)),b}function ce(R){return typeof HTMLImageElement<"u"&&R instanceof HTMLImageElement?(c.width=R.naturalWidth||R.width,c.height=R.naturalHeight||R.height):typeof VideoFrame<"u"&&R instanceof VideoFrame?(c.width=R.displayWidth,c.height=R.displayHeight):(c.width=R.width,c.height=R.height),c}this.allocateTextureUnit=function(){let R=F;return R>=i.maxTextures&&console.warn("THREE.WebGLTextures: Trying to use "+R+" texture units while this GPU supports only "+i.maxTextures),F+=1,R},this.resetTextureUnits=function(){F=0},this.setTexture2D=N,this.setTexture2DArray=function(R,b){let D=n.get(R);R.version>0&&D.__version!==R.version?q(D,R,b):t.bindTexture(r.TEXTURE_2D_ARRAY,D.__webglTexture,r.TEXTURE0+b)},this.setTexture3D=function(R,b){let D=n.get(R);R.version>0&&D.__version!==R.version?q(D,R,b):t.bindTexture(r.TEXTURE_3D,D.__webglTexture,r.TEXTURE0+b)},this.setTextureCube=function(R,b){let D=n.get(R);R.version>0&&D.__version!==R.version?function(V,A,P){if(A.image.length!==6)return;let M=H(V,A),L=A.source;t.bindTexture(r.TEXTURE_CUBE_MAP,V.__webglTexture,r.TEXTURE0+P);let I=n.get(L);if(L.version!==I.__version||M===!0){t.activeTexture(r.TEXTURE0+P);let Y=Fe.getPrimaries(Fe.workingColorSpace),O=A.colorSpace===yi?null:Fe.getPrimaries(A.colorSpace),Z=A.colorSpace===yi||Y===O?r.NONE:r.BROWSER_DEFAULT_WEBGL;r.pixelStorei(r.UNPACK_FLIP_Y_WEBGL,A.flipY),r.pixelStorei(r.UNPACK_PREMULTIPLY_ALPHA_WEBGL,A.premultiplyAlpha),r.pixelStorei(r.UNPACK_ALIGNMENT,A.unpackAlignment),r.pixelStorei(r.UNPACK_COLORSPACE_CONVERSION_WEBGL,Z);let ee=A.isCompressedTexture||A.image[0].isCompressedTexture,J=A.image[0]&&A.image[0].isDataTexture,le=[];for(let fe=0;fe<6;fe++)le[fe]=ee||J?J?A.image[fe].image:A.image[fe]:y(A.image[fe],!0,i.maxCubemapSize),le[fe]=de(A,le[fe]);let ue=le[0],pe=s.convert(A.format,A.colorSpace),Se=s.convert(A.type),Ie=g(A.internalFormat,pe,Se,A.colorSpace),Pe=A.isVideoTexture!==!0,ve=I.__version===void 0||M===!0,De=L.dataReady,Be,Xe=x(A,ue);if(j(r.TEXTURE_CUBE_MAP,A),ee){Pe&&ve&&t.texStorage2D(r.TEXTURE_CUBE_MAP,Xe,Ie,ue.width,ue.height);for(let fe=0;fe<6;fe++){Be=le[fe].mipmaps;for(let Le=0;Le<Be.length;Le++){let ze=Be[Le];A.format!==Ft?pe!==null?Pe?De&&t.compressedTexSubImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le,0,0,ze.width,ze.height,pe,ze.data):t.compressedTexImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le,Ie,ze.width,ze.height,0,ze.data):console.warn("THREE.WebGLRenderer: Attempt to load unsupported compressed texture format in .setTextureCube()"):Pe?De&&t.texSubImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le,0,0,ze.width,ze.height,pe,Se,ze.data):t.texImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le,Ie,ze.width,ze.height,0,pe,Se,ze.data)}}}else{if(Be=A.mipmaps,Pe&&ve){Be.length>0&&Xe++;let fe=ce(le[0]);t.texStorage2D(r.TEXTURE_CUBE_MAP,Xe,Ie,fe.width,fe.height)}for(let fe=0;fe<6;fe++)if(J){Pe?De&&t.texSubImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,0,0,0,le[fe].width,le[fe].height,pe,Se,le[fe].data):t.texImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,0,Ie,le[fe].width,le[fe].height,0,pe,Se,le[fe].data);for(let Le=0;Le<Be.length;Le++){let ze=Be[Le].image[fe].image;Pe?De&&t.texSubImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le+1,0,0,ze.width,ze.height,pe,Se,ze.data):t.texImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le+1,Ie,ze.width,ze.height,0,pe,Se,ze.data)}}else{Pe?De&&t.texSubImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,0,0,0,pe,Se,le[fe]):t.texImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,0,Ie,pe,Se,le[fe]);for(let Le=0;Le<Be.length;Le++){let ze=Be[Le];Pe?De&&t.texSubImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le+1,0,0,pe,Se,ze.image[fe]):t.texImage2D(r.TEXTURE_CUBE_MAP_POSITIVE_X+fe,Le+1,Ie,pe,Se,ze.image[fe])}}}_(A)&&m(r.TEXTURE_CUBE_MAP),I.__version=L.version,A.onUpdate&&A.onUpdate(A)}V.__version=A.version}(D,R,b):t.bindTexture(r.TEXTURE_CUBE_MAP,D.__webglTexture,r.TEXTURE0+b)},this.rebindTextures=function(R,b,D){let V=n.get(R);b!==void 0&&K(V.__webglFramebuffer,R,R.texture,r.COLOR_ATTACHMENT0,r.TEXTURE_2D,0),D!==void 0&&se(R)},this.setupRenderTarget=function(R){let b=R.texture,D=n.get(R),V=n.get(b);R.addEventListener("dispose",E);let A=R.textures,P=R.isWebGLCubeRenderTarget===!0,M=A.length>1;if(M||(V.__webglTexture===void 0&&(V.__webglTexture=r.createTexture()),V.__version=b.version,a.memory.textures++),P){D.__webglFramebuffer=[];for(let L=0;L<6;L++)if(b.mipmaps&&b.mipmaps.length>0){D.__webglFramebuffer[L]=[];for(let I=0;I<b.mipmaps.length;I++)D.__webglFramebuffer[L][I]=r.createFramebuffer()}else D.__webglFramebuffer[L]=r.createFramebuffer()}else{if(b.mipmaps&&b.mipmaps.length>0){D.__webglFramebuffer=[];for(let L=0;L<b.mipmaps.length;L++)D.__webglFramebuffer[L]=r.createFramebuffer()}else D.__webglFramebuffer=r.createFramebuffer();if(M)for(let L=0,I=A.length;L<I;L++){let Y=n.get(A[L]);Y.__webglTexture===void 0&&(Y.__webglTexture=r.createTexture(),a.memory.textures++)}if(R.samples>0&&te(R)===!1){D.__webglMultisampledFramebuffer=r.createFramebuffer(),D.__webglColorRenderbuffer=[],t.bindFramebuffer(r.FRAMEBUFFER,D.__webglMultisampledFramebuffer);for(let L=0;L<A.length;L++){let I=A[L];D.__webglColorRenderbuffer[L]=r.createRenderbuffer(),r.bindRenderbuffer(r.RENDERBUFFER,D.__webglColorRenderbuffer[L]);let Y=s.convert(I.format,I.colorSpace),O=s.convert(I.type),Z=g(I.internalFormat,Y,O,I.colorSpace,R.isXRRenderTarget===!0),ee=Q(R);r.renderbufferStorageMultisample(r.RENDERBUFFER,ee,Z,R.width,R.height),r.framebufferRenderbuffer(r.FRAMEBUFFER,r.COLOR_ATTACHMENT0+L,r.RENDERBUFFER,D.__webglColorRenderbuffer[L])}r.bindRenderbuffer(r.RENDERBUFFER,null),R.depthBuffer&&(D.__webglDepthRenderbuffer=r.createRenderbuffer(),re(D.__webglDepthRenderbuffer,R,!0)),t.bindFramebuffer(r.FRAMEBUFFER,null)}}if(P){t.bindTexture(r.TEXTURE_CUBE_MAP,V.__webglTexture),j(r.TEXTURE_CUBE_MAP,b);for(let L=0;L<6;L++)if(b.mipmaps&&b.mipmaps.length>0)for(let I=0;I<b.mipmaps.length;I++)K(D.__webglFramebuffer[L][I],R,b,r.COLOR_ATTACHMENT0,r.TEXTURE_CUBE_MAP_POSITIVE_X+L,I);else K(D.__webglFramebuffer[L],R,b,r.COLOR_ATTACHMENT0,r.TEXTURE_CUBE_MAP_POSITIVE_X+L,0);_(b)&&m(r.TEXTURE_CUBE_MAP),t.unbindTexture()}else if(M){for(let L=0,I=A.length;L<I;L++){let Y=A[L],O=n.get(Y);t.bindTexture(r.TEXTURE_2D,O.__webglTexture),j(r.TEXTURE_2D,Y),K(D.__webglFramebuffer,R,Y,r.COLOR_ATTACHMENT0+L,r.TEXTURE_2D,0),_(Y)&&m(r.TEXTURE_2D)}t.unbindTexture()}else{let L=r.TEXTURE_2D;if((R.isWebGL3DRenderTarget||R.isWebGLArrayRenderTarget)&&(L=R.isWebGL3DRenderTarget?r.TEXTURE_3D:r.TEXTURE_2D_ARRAY),t.bindTexture(L,V.__webglTexture),j(L,b),b.mipmaps&&b.mipmaps.length>0)for(let I=0;I<b.mipmaps.length;I++)K(D.__webglFramebuffer[I],R,b,r.COLOR_ATTACHMENT0,L,I);else K(D.__webglFramebuffer,R,b,r.COLOR_ATTACHMENT0,L,0);_(b)&&m(L),t.unbindTexture()}R.depthBuffer&&se(R)},this.updateRenderTargetMipmap=function(R){let b=R.textures;for(let D=0,V=b.length;D<V;D++){let A=b[D];if(_(A)){let P=R.isWebGLCubeRenderTarget?r.TEXTURE_CUBE_MAP:r.TEXTURE_2D,M=n.get(A).__webglTexture;t.bindTexture(P,M),m(P),t.unbindTexture()}}},this.updateMultisampleRenderTarget=function(R){if(R.samples>0){if(te(R)===!1){let b=R.textures,D=R.width,V=R.height,A=r.COLOR_BUFFER_BIT,P=R.stencilBuffer?r.DEPTH_STENCIL_ATTACHMENT:r.DEPTH_ATTACHMENT,M=n.get(R),L=b.length>1;if(L)for(let I=0;I<b.length;I++)t.bindFramebuffer(r.FRAMEBUFFER,M.__webglMultisampledFramebuffer),r.framebufferRenderbuffer(r.FRAMEBUFFER,r.COLOR_ATTACHMENT0+I,r.RENDERBUFFER,null),t.bindFramebuffer(r.FRAMEBUFFER,M.__webglFramebuffer),r.framebufferTexture2D(r.DRAW_FRAMEBUFFER,r.COLOR_ATTACHMENT0+I,r.TEXTURE_2D,null,0);t.bindFramebuffer(r.READ_FRAMEBUFFER,M.__webglMultisampledFramebuffer),t.bindFramebuffer(r.DRAW_FRAMEBUFFER,M.__webglFramebuffer);for(let I=0;I<b.length;I++){if(R.resolveDepthBuffer&&(R.depthBuffer&&(A|=r.DEPTH_BUFFER_BIT),R.stencilBuffer&&R.resolveStencilBuffer&&(A|=r.STENCIL_BUFFER_BIT)),L){r.framebufferRenderbuffer(r.READ_FRAMEBUFFER,r.COLOR_ATTACHMENT0,r.RENDERBUFFER,M.__webglColorRenderbuffer[I]);let Y=n.get(b[I]).__webglTexture;r.framebufferTexture2D(r.DRAW_FRAMEBUFFER,r.COLOR_ATTACHMENT0,r.TEXTURE_2D,Y,0)}r.blitFramebuffer(0,0,D,V,0,0,D,V,A,r.NEAREST),l===!0&&(oe.length=0,ge.length=0,oe.push(r.COLOR_ATTACHMENT0+I),R.depthBuffer&&R.resolveDepthBuffer===!1&&(oe.push(P),ge.push(P),r.invalidateFramebuffer(r.DRAW_FRAMEBUFFER,ge)),r.invalidateFramebuffer(r.READ_FRAMEBUFFER,oe))}if(t.bindFramebuffer(r.READ_FRAMEBUFFER,null),t.bindFramebuffer(r.DRAW_FRAMEBUFFER,null),L)for(let I=0;I<b.length;I++){t.bindFramebuffer(r.FRAMEBUFFER,M.__webglMultisampledFramebuffer),r.framebufferRenderbuffer(r.FRAMEBUFFER,r.COLOR_ATTACHMENT0+I,r.RENDERBUFFER,M.__webglColorRenderbuffer[I]);let Y=n.get(b[I]).__webglTexture;t.bindFramebuffer(r.FRAMEBUFFER,M.__webglFramebuffer),r.framebufferTexture2D(r.DRAW_FRAMEBUFFER,r.COLOR_ATTACHMENT0+I,r.TEXTURE_2D,Y,0)}t.bindFramebuffer(r.DRAW_FRAMEBUFFER,M.__webglMultisampledFramebuffer)}else if(R.depthBuffer&&R.resolveDepthBuffer===!1&&l){let b=R.stencilBuffer?r.DEPTH_STENCIL_ATTACHMENT:r.DEPTH_ATTACHMENT;r.invalidateFramebuffer(r.DRAW_FRAMEBUFFER,[b])}}},this.setupDepthRenderbuffer=se,this.setupFrameBufferTexture=K,this.useMultisampledRTT=te}function tu(r,e){return{convert:function(t,n=""){let i,s=Fe.getTransfer(n);if(t===cn)return r.UNSIGNED_BYTE;if(t===bo)return r.UNSIGNED_SHORT_4_4_4_4;if(t===Mo)return r.UNSIGNED_SHORT_5_5_5_1;if(t===cl)return r.UNSIGNED_INT_5_9_9_9_REV;if(t===ol)return r.BYTE;if(t===ll)return r.SHORT;if(t===ir)return r.UNSIGNED_SHORT;if(t===yo)return r.INT;if(t===qn)return r.UNSIGNED_INT;if(t===Yt)return r.FLOAT;if(t===pr)return r.HALF_FLOAT;if(t===hl)return r.ALPHA;if(t===ul)return r.RGB;if(t===Ft)return r.RGBA;if(t===dl)return r.LUMINANCE;if(t===pl)return r.LUMINANCE_ALPHA;if(t===rr)return r.DEPTH_COMPONENT;if(t===Ri)return r.DEPTH_STENCIL;if(t===So)return r.RED;if(t===wo)return r.RED_INTEGER;if(t===ml)return r.RG;if(t===To)return r.RG_INTEGER;if(t===Eo)return r.RGBA_INTEGER;if(t===n0||t===i0||t===r0||t===s0)if(s===He){if(i=e.get("WEBGL_compressed_texture_s3tc_srgb"),i===null)return null;if(t===n0)return i.COMPRESSED_SRGB_S3TC_DXT1_EXT;if(t===i0)return i.COMPRESSED_SRGB_ALPHA_S3TC_DXT1_EXT;if(t===r0)return i.COMPRESSED_SRGB_ALPHA_S3TC_DXT3_EXT;if(t===s0)return i.COMPRESSED_SRGB_ALPHA_S3TC_DXT5_EXT}else{if(i=e.get("WEBGL_compressed_texture_s3tc"),i===null)return null;if(t===n0)return i.COMPRESSED_RGB_S3TC_DXT1_EXT;if(t===i0)return i.COMPRESSED_RGBA_S3TC_DXT1_EXT;if(t===r0)return i.COMPRESSED_RGBA_S3TC_DXT3_EXT;if(t===s0)return i.COMPRESSED_RGBA_S3TC_DXT5_EXT}if(t===js||t===qs||t===Ys||t===Zs){if(i=e.get("WEBGL_compressed_texture_pvrtc"),i===null)return null;if(t===js)return i.COMPRESSED_RGB_PVRTC_4BPPV1_IMG;if(t===qs)return i.COMPRESSED_RGB_PVRTC_2BPPV1_IMG;if(t===Ys)return i.COMPRESSED_RGBA_PVRTC_4BPPV1_IMG;if(t===Zs)return i.COMPRESSED_RGBA_PVRTC_2BPPV1_IMG}if(t===Js||t===Ks||t===$s){if(i=e.get("WEBGL_compressed_texture_etc"),i===null)return null;if(t===Js||t===Ks)return s===He?i.COMPRESSED_SRGB8_ETC2:i.COMPRESSED_RGB8_ETC2;if(t===$s)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ETC2_EAC:i.COMPRESSED_RGBA8_ETC2_EAC}if(t===Qs||t===ea||t===ta||t===na||t===ia||t===ra||t===sa||t===aa||t===oa||t===la||t===ca||t===ha||t===ua||t===da){if(i=e.get("WEBGL_compressed_texture_astc"),i===null)return null;if(t===Qs)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_4x4_KHR:i.COMPRESSED_RGBA_ASTC_4x4_KHR;if(t===ea)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_5x4_KHR:i.COMPRESSED_RGBA_ASTC_5x4_KHR;if(t===ta)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_5x5_KHR:i.COMPRESSED_RGBA_ASTC_5x5_KHR;if(t===na)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_6x5_KHR:i.COMPRESSED_RGBA_ASTC_6x5_KHR;if(t===ia)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_6x6_KHR:i.COMPRESSED_RGBA_ASTC_6x6_KHR;if(t===ra)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_8x5_KHR:i.COMPRESSED_RGBA_ASTC_8x5_KHR;if(t===sa)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_8x6_KHR:i.COMPRESSED_RGBA_ASTC_8x6_KHR;if(t===aa)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_8x8_KHR:i.COMPRESSED_RGBA_ASTC_8x8_KHR;if(t===oa)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_10x5_KHR:i.COMPRESSED_RGBA_ASTC_10x5_KHR;if(t===la)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_10x6_KHR:i.COMPRESSED_RGBA_ASTC_10x6_KHR;if(t===ca)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_10x8_KHR:i.COMPRESSED_RGBA_ASTC_10x8_KHR;if(t===ha)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_10x10_KHR:i.COMPRESSED_RGBA_ASTC_10x10_KHR;if(t===ua)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_12x10_KHR:i.COMPRESSED_RGBA_ASTC_12x10_KHR;if(t===da)return s===He?i.COMPRESSED_SRGB8_ALPHA8_ASTC_12x12_KHR:i.COMPRESSED_RGBA_ASTC_12x12_KHR}if(t===a0||t===pa||t===ma){if(i=e.get("EXT_texture_compression_bptc"),i===null)return null;if(t===a0)return s===He?i.COMPRESSED_SRGB_ALPHA_BPTC_UNORM_EXT:i.COMPRESSED_RGBA_BPTC_UNORM_EXT;if(t===pa)return i.COMPRESSED_RGB_BPTC_SIGNED_FLOAT_EXT;if(t===ma)return i.COMPRESSED_RGB_BPTC_UNSIGNED_FLOAT_EXT}if(t===fl||t===fa||t===ga||t===va){if(i=e.get("EXT_texture_compression_rgtc"),i===null)return null;if(t===a0)return i.COMPRESSED_RED_RGTC1_EXT;if(t===fa)return i.COMPRESSED_SIGNED_RED_RGTC1_EXT;if(t===ga)return i.COMPRESSED_RED_GREEN_RGTC2_EXT;if(t===va)return i.COMPRESSED_SIGNED_RED_GREEN_RGTC2_EXT}return t===Ai?r.UNSIGNED_INT_24_8:r[t]!==void 0?r[t]:null}}}var Ua=class extends ut{constructor(e=[]){super(),this.isArrayCamera=!0,this.cameras=e}},At=class extends dt{constructor(){super(),this.isGroup=!0,this.type="Group"}},nu={type:"move"},Qi=class{constructor(){this._targetRay=null,this._grip=null,this._hand=null}getHandSpace(){return this._hand===null&&(this._hand=new At,this._hand.matrixAutoUpdate=!1,this._hand.visible=!1,this._hand.joints={},this._hand.inputState={pinching:!1}),this._hand}getTargetRaySpace(){return this._targetRay===null&&(this._targetRay=new At,this._targetRay.matrixAutoUpdate=!1,this._targetRay.visible=!1,this._targetRay.hasLinearVelocity=!1,this._targetRay.linearVelocity=new w,this._targetRay.hasAngularVelocity=!1,this._targetRay.angularVelocity=new w),this._targetRay}getGripSpace(){return this._grip===null&&(this._grip=new At,this._grip.matrixAutoUpdate=!1,this._grip.visible=!1,this._grip.hasLinearVelocity=!1,this._grip.linearVelocity=new w,this._grip.hasAngularVelocity=!1,this._grip.angularVelocity=new w),this._grip}dispatchEvent(e){return this._targetRay!==null&&this._targetRay.dispatchEvent(e),this._grip!==null&&this._grip.dispatchEvent(e),this._hand!==null&&this._hand.dispatchEvent(e),this}connect(e){if(e&&e.hand){let t=this._hand;if(t)for(let n of e.hand.values())this._getHandJoint(t,n)}return this.dispatchEvent({type:"connected",data:e}),this}disconnect(e){return this.dispatchEvent({type:"disconnected",data:e}),this._targetRay!==null&&(this._targetRay.visible=!1),this._grip!==null&&(this._grip.visible=!1),this._hand!==null&&(this._hand.visible=!1),this}update(e,t,n){let i=null,s=null,a=null,o=this._targetRay,l=this._grip,c=this._hand;if(e&&t.session.visibilityState!=="visible-blurred"){if(c&&e.hand){a=!0;for(let y of e.hand.values()){let _=t.getJointPose(y,n),m=this._getHandJoint(c,y);_!==null&&(m.matrix.fromArray(_.transform.matrix),m.matrix.decompose(m.position,m.rotation,m.scale),m.matrixWorldNeedsUpdate=!0,m.jointRadius=_.radius),m.visible=_!==null}let h=c.joints["index-finger-tip"],d=c.joints["thumb-tip"],u=h.position.distanceTo(d.position),p=.02,f=.005;c.inputState.pinching&&u>p+f?(c.inputState.pinching=!1,this.dispatchEvent({type:"pinchend",handedness:e.handedness,target:this})):!c.inputState.pinching&&u<=p-f&&(c.inputState.pinching=!0,this.dispatchEvent({type:"pinchstart",handedness:e.handedness,target:this}))}else l!==null&&e.gripSpace&&(s=t.getPose(e.gripSpace,n),s!==null&&(l.matrix.fromArray(s.transform.matrix),l.matrix.decompose(l.position,l.rotation,l.scale),l.matrixWorldNeedsUpdate=!0,s.linearVelocity?(l.hasLinearVelocity=!0,l.linearVelocity.copy(s.linearVelocity)):l.hasLinearVelocity=!1,s.angularVelocity?(l.hasAngularVelocity=!0,l.angularVelocity.copy(s.angularVelocity)):l.hasAngularVelocity=!1));o!==null&&(i=t.getPose(e.targetRaySpace,n),i===null&&s!==null&&(i=s),i!==null&&(o.matrix.fromArray(i.transform.matrix),o.matrix.decompose(o.position,o.rotation,o.scale),o.matrixWorldNeedsUpdate=!0,i.linearVelocity?(o.hasLinearVelocity=!0,o.linearVelocity.copy(i.linearVelocity)):o.hasLinearVelocity=!1,i.angularVelocity?(o.hasAngularVelocity=!0,o.angularVelocity.copy(i.angularVelocity)):o.hasAngularVelocity=!1,this.dispatchEvent(nu)))}return o!==null&&(o.visible=i!==null),l!==null&&(l.visible=s!==null),c!==null&&(c.visible=a!==null),this}_getHandJoint(e,t){if(e.joints[t.jointName]===void 0){let n=new At;n.matrixAutoUpdate=!1,n.visible=!1,e.joints[t.jointName]=n,e.add(n)}return e.joints[t.jointName]}},Da=class{constructor(){this.texture=null,this.mesh=null,this.depthNear=0,this.depthFar=0}init(e,t,n){if(this.texture===null){let i=new xt;e.properties.get(i).__webglTexture=t.texture,t.depthNear==n.depthNear&&t.depthFar==n.depthFar||(this.depthNear=t.depthNear,this.depthFar=t.depthFar),this.texture=i}}getMesh(e){if(this.texture!==null&&this.mesh===null){let t=e.cameras[0].viewport,n=new Zt({vertexShader:`
void main() {

	gl_Position = vec4( position, 1.0 );

}`,fragmentShader:`
uniform sampler2DArray depthColor;
uniform float depthWidth;
uniform float depthHeight;

void main() {

	vec2 coord = vec2( gl_FragCoord.x / depthWidth, gl_FragCoord.y / depthHeight );

	if ( coord.x >= 1.0 ) {

		gl_FragDepth = texture( depthColor, vec3( coord.x - 1.0, coord.y, 1 ) ).r;

	} else {

		gl_FragDepth = texture( depthColor, vec3( coord.x, coord.y, 0 ) ).r;

	}

}`,uniforms:{depthColor:{value:this.texture},depthWidth:{value:t.z},depthHeight:{value:t.w}}});this.mesh=new st(new ar(20,20),n)}return this.mesh}reset(){this.texture=null,this.mesh=null}getDepthTexture(){return this.texture}},Na=class extends En{constructor(e,t){super();let n=this,i=null,s=1,a=null,o="local-floor",l=1,c=null,h=null,d=null,u=null,p=null,f=null,y=new Da,_=t.getContextAttributes(),m=null,g=null,v=[],x=[],T=new ne,E=null,C=new ut;C.layers.enable(1),C.viewport=new We;let F=new ut;F.layers.enable(2),F.viewport=new We;let N=[C,F],k=new Ua;k.layers.enable(1),k.layers.enable(2);let W=null,z=null;function j(Q){let te=x.indexOf(Q.inputSource);if(te===-1)return;let de=v[te];de!==void 0&&(de.update(Q.inputSource,Q.frame,c||a),de.dispatchEvent({type:Q.type,data:Q.inputSource}))}function H(){i.removeEventListener("select",j),i.removeEventListener("selectstart",j),i.removeEventListener("selectend",j),i.removeEventListener("squeeze",j),i.removeEventListener("squeezestart",j),i.removeEventListener("squeezeend",j),i.removeEventListener("end",H),i.removeEventListener("inputsourceschange",q);for(let Q=0;Q<v.length;Q++){let te=x[Q];te!==null&&(x[Q]=null,v[Q].disconnect(te))}W=null,z=null,y.reset(),e.setRenderTarget(m),p=null,u=null,d=null,i=null,g=null,ge.stop(),n.isPresenting=!1,e.setPixelRatio(E),e.setSize(T.width,T.height,!1),n.dispatchEvent({type:"sessionend"})}function q(Q){for(let te=0;te<Q.removed.length;te++){let de=Q.removed[te],ce=x.indexOf(de);ce>=0&&(x[ce]=null,v[ce].disconnect(de))}for(let te=0;te<Q.added.length;te++){let de=Q.added[te],ce=x.indexOf(de);if(ce===-1){for(let b=0;b<v.length;b++){if(b>=x.length){x.push(de),ce=b;break}if(x[b]===null){x[b]=de,ce=b;break}}if(ce===-1)break}let R=v[ce];R&&R.connect(de)}}this.cameraAutoUpdate=!0,this.enabled=!1,this.isPresenting=!1,this.getController=function(Q){let te=v[Q];return te===void 0&&(te=new Qi,v[Q]=te),te.getTargetRaySpace()},this.getControllerGrip=function(Q){let te=v[Q];return te===void 0&&(te=new Qi,v[Q]=te),te.getGripSpace()},this.getHand=function(Q){let te=v[Q];return te===void 0&&(te=new Qi,v[Q]=te),te.getHandSpace()},this.setFramebufferScaleFactor=function(Q){s=Q,n.isPresenting===!0&&console.warn("THREE.WebXRManager: Cannot change framebuffer scale while presenting.")},this.setReferenceSpaceType=function(Q){o=Q,n.isPresenting===!0&&console.warn("THREE.WebXRManager: Cannot change reference space type while presenting.")},this.getReferenceSpace=function(){return c||a},this.setReferenceSpace=function(Q){c=Q},this.getBaseLayer=function(){return u!==null?u:p},this.getBinding=function(){return d},this.getFrame=function(){return f},this.getSession=function(){return i},this.setSession=async function(Q){if(i=Q,i!==null){if(m=e.getRenderTarget(),i.addEventListener("select",j),i.addEventListener("selectstart",j),i.addEventListener("selectend",j),i.addEventListener("squeeze",j),i.addEventListener("squeezestart",j),i.addEventListener("squeezeend",j),i.addEventListener("end",H),i.addEventListener("inputsourceschange",q),_.xrCompatible!==!0&&await t.makeXRCompatible(),E=e.getPixelRatio(),e.getSize(T),i.renderState.layers===void 0){let te={antialias:_.antialias,alpha:!0,depth:_.depth,stencil:_.stencil,framebufferScaleFactor:s};p=new XRWebGLLayer(i,t,te),i.updateRenderState({baseLayer:p}),e.setPixelRatio(1),e.setSize(p.framebufferWidth,p.framebufferHeight,!1),g=new hn(p.framebufferWidth,p.framebufferHeight,{format:Ft,type:cn,colorSpace:e.outputColorSpace,stencilBuffer:_.stencil})}else{let te=null,de=null,ce=null;_.depth&&(ce=_.stencil?t.DEPTH24_STENCIL8:t.DEPTH_COMPONENT24,te=_.stencil?Ri:rr,de=_.stencil?Ai:qn);let R={colorFormat:t.RGBA8,depthFormat:ce,scaleFactor:s};d=new XRWebGLBinding(i,t),u=d.createProjectionLayer(R),i.updateRenderState({layers:[u]}),e.setPixelRatio(1),e.setSize(u.textureWidth,u.textureHeight,!1),g=new hn(u.textureWidth,u.textureHeight,{format:Ft,type:cn,depthTexture:new S0(u.textureWidth,u.textureHeight,de,void 0,void 0,void 0,void 0,void 0,void 0,te),stencilBuffer:_.stencil,colorSpace:e.outputColorSpace,samples:_.antialias?4:0,resolveDepthBuffer:u.ignoreDepthValues===!1})}g.isXRRenderTarget=!0,this.setFoveation(l),c=null,a=await i.requestReferenceSpace(o),ge.setContext(i),ge.start(),n.isPresenting=!0,n.dispatchEvent({type:"sessionstart"})}},this.getEnvironmentBlendMode=function(){if(i!==null)return i.environmentBlendMode},this.getDepthTexture=function(){return y.getDepthTexture()};let K=new w,re=new w;function se(Q,te){te===null?Q.matrixWorld.copy(Q.matrix):Q.matrixWorld.multiplyMatrices(te.matrixWorld,Q.matrix),Q.matrixWorldInverse.copy(Q.matrixWorld).invert()}this.updateCamera=function(Q){if(i===null)return;let te=Q.near,de=Q.far;y.texture!==null&&(y.depthNear>0&&(te=y.depthNear),y.depthFar>0&&(de=y.depthFar)),k.near=F.near=C.near=te,k.far=F.far=C.far=de,W===k.near&&z===k.far||(i.updateRenderState({depthNear:k.near,depthFar:k.far}),W=k.near,z=k.far);let ce=Q.parent,R=k.cameras;se(k,ce);for(let b=0;b<R.length;b++)se(R[b],ce);R.length===2?function(b,D,V){K.setFromMatrixPosition(D.matrixWorld),re.setFromMatrixPosition(V.matrixWorld);let A=K.distanceTo(re),P=D.projectionMatrix.elements,M=V.projectionMatrix.elements,L=P[14]/(P[10]-1),I=P[14]/(P[10]+1),Y=(P[9]+1)/P[5],O=(P[9]-1)/P[5],Z=(P[8]-1)/P[0],ee=(M[8]+1)/M[0],J=L*Z,le=L*ee,ue=A/(-Z+ee),pe=ue*-Z;if(D.matrixWorld.decompose(b.position,b.quaternion,b.scale),b.translateX(pe),b.translateZ(ue),b.matrixWorld.compose(b.position,b.quaternion,b.scale),b.matrixWorldInverse.copy(b.matrixWorld).invert(),P[10]===-1)b.projectionMatrix.copy(D.projectionMatrix),b.projectionMatrixInverse.copy(D.projectionMatrixInverse);else{let Se=L+ue,Ie=I+ue,Pe=J-pe,ve=le+(A-pe),De=Y*I/Ie*Se,Be=O*I/Ie*Se;b.projectionMatrix.makePerspective(Pe,ve,De,Be,Se,Ie),b.projectionMatrixInverse.copy(b.projectionMatrix).invert()}}(k,C,F):k.projectionMatrix.copy(C.projectionMatrix),function(b,D,V){V===null?b.matrix.copy(D.matrixWorld):(b.matrix.copy(V.matrixWorld),b.matrix.invert(),b.matrix.multiply(D.matrixWorld)),b.matrix.decompose(b.position,b.quaternion,b.scale),b.updateMatrixWorld(!0),b.projectionMatrix.copy(D.projectionMatrix),b.projectionMatrixInverse.copy(D.projectionMatrixInverse),b.isPerspectiveCamera&&(b.fov=2*xa*Math.atan(1/b.projectionMatrix.elements[5]),b.zoom=1)}(Q,k,ce)},this.getCamera=function(){return k},this.getFoveation=function(){if(u!==null||p!==null)return l},this.setFoveation=function(Q){l=Q,u!==null&&(u.fixedFoveation=Q),p!==null&&p.fixedFoveation!==void 0&&(p.fixedFoveation=Q)},this.hasDepthSensing=function(){return y.texture!==null},this.getDepthSensingMesh=function(){return y.getMesh(k)};let oe=null,ge=new yl;ge.setAnimationLoop(function(Q,te){if(h=te.getViewerPose(c||a),f=te,h!==null){let de=h.views;p!==null&&(e.setRenderTargetFramebuffer(g,p.framebuffer),e.setRenderTarget(g));let ce=!1;de.length!==k.cameras.length&&(k.cameras.length=0,ce=!0);for(let b=0;b<de.length;b++){let D=de[b],V=null;if(p!==null)V=p.getViewport(D);else{let P=d.getViewSubImage(u,D);V=P.viewport,b===0&&(e.setRenderTargetTextures(g,P.colorTexture,u.ignoreDepthValues?void 0:P.depthStencilTexture),e.setRenderTarget(g))}let A=N[b];A===void 0&&(A=new ut,A.layers.enable(b),A.viewport=new We,N[b]=A),A.matrix.fromArray(D.transform.matrix),A.matrix.decompose(A.position,A.quaternion,A.scale),A.projectionMatrix.fromArray(D.projectionMatrix),A.projectionMatrixInverse.copy(A.projectionMatrix).invert(),A.viewport.set(V.x,V.y,V.width,V.height),b===0&&(k.matrix.copy(A.matrix),k.matrix.decompose(k.position,k.quaternion,k.scale)),ce===!0&&k.cameras.push(A)}let R=i.enabledFeatures;if(R&&R.includes("depth-sensing")){let b=d.getDepthInformation(de[0]);b&&b.isValid&&b.texture&&y.init(e,b,i.renderState)}}for(let de=0;de<v.length;de++){let ce=x[de],R=v[de];ce!==null&&R!==void 0&&R.update(ce,te,c||a)}oe&&oe(Q,te),te.detectedPlanes&&n.dispatchEvent({type:"planesdetected",data:te}),f=null}),this.setAnimationLoop=function(Q){oe=Q},this.dispose=function(){}}},Vn=new bt,iu=new xe;function ru(r,e){function t(i,s){i.matrixAutoUpdate===!0&&i.updateMatrix(),s.value.copy(i.matrix)}function n(i,s){i.opacity.value=s.opacity,s.color&&i.diffuse.value.copy(s.color),s.emissive&&i.emissive.value.copy(s.emissive).multiplyScalar(s.emissiveIntensity),s.map&&(i.map.value=s.map,t(s.map,i.mapTransform)),s.alphaMap&&(i.alphaMap.value=s.alphaMap,t(s.alphaMap,i.alphaMapTransform)),s.bumpMap&&(i.bumpMap.value=s.bumpMap,t(s.bumpMap,i.bumpMapTransform),i.bumpScale.value=s.bumpScale,s.side===mt&&(i.bumpScale.value*=-1)),s.normalMap&&(i.normalMap.value=s.normalMap,t(s.normalMap,i.normalMapTransform),i.normalScale.value.copy(s.normalScale),s.side===mt&&i.normalScale.value.negate()),s.displacementMap&&(i.displacementMap.value=s.displacementMap,t(s.displacementMap,i.displacementMapTransform),i.displacementScale.value=s.displacementScale,i.displacementBias.value=s.displacementBias),s.emissiveMap&&(i.emissiveMap.value=s.emissiveMap,t(s.emissiveMap,i.emissiveMapTransform)),s.specularMap&&(i.specularMap.value=s.specularMap,t(s.specularMap,i.specularMapTransform)),s.alphaTest>0&&(i.alphaTest.value=s.alphaTest);let a=e.get(s),o=a.envMap,l=a.envMapRotation;o&&(i.envMap.value=o,Vn.copy(l),Vn.x*=-1,Vn.y*=-1,Vn.z*=-1,o.isCubeTexture&&o.isRenderTargetTexture===!1&&(Vn.y*=-1,Vn.z*=-1),i.envMapRotation.value.setFromMatrix4(iu.makeRotationFromEuler(Vn)),i.flipEnvMap.value=o.isCubeTexture&&o.isRenderTargetTexture===!1?-1:1,i.reflectivity.value=s.reflectivity,i.ior.value=s.ior,i.refractionRatio.value=s.refractionRatio),s.lightMap&&(i.lightMap.value=s.lightMap,i.lightMapIntensity.value=s.lightMapIntensity,t(s.lightMap,i.lightMapTransform)),s.aoMap&&(i.aoMap.value=s.aoMap,i.aoMapIntensity.value=s.aoMapIntensity,t(s.aoMap,i.aoMapTransform))}return{refreshFogUniforms:function(i,s){s.color.getRGB(i.fogColor.value,xl(r)),s.isFog?(i.fogNear.value=s.near,i.fogFar.value=s.far):s.isFogExp2&&(i.fogDensity.value=s.density)},refreshMaterialUniforms:function(i,s,a,o,l){s.isMeshBasicMaterial||s.isMeshLambertMaterial?n(i,s):s.isMeshToonMaterial?(n(i,s),function(c,h){h.gradientMap&&(c.gradientMap.value=h.gradientMap)}(i,s)):s.isMeshPhongMaterial?(n(i,s),function(c,h){c.specular.value.copy(h.specular),c.shininess.value=Math.max(h.shininess,1e-4)}(i,s)):s.isMeshStandardMaterial?(n(i,s),function(c,h){c.metalness.value=h.metalness,h.metalnessMap&&(c.metalnessMap.value=h.metalnessMap,t(h.metalnessMap,c.metalnessMapTransform)),c.roughness.value=h.roughness,h.roughnessMap&&(c.roughnessMap.value=h.roughnessMap,t(h.roughnessMap,c.roughnessMapTransform)),h.envMap&&(c.envMapIntensity.value=h.envMapIntensity)}(i,s),s.isMeshPhysicalMaterial&&function(c,h,d){c.ior.value=h.ior,h.sheen>0&&(c.sheenColor.value.copy(h.sheenColor).multiplyScalar(h.sheen),c.sheenRoughness.value=h.sheenRoughness,h.sheenColorMap&&(c.sheenColorMap.value=h.sheenColorMap,t(h.sheenColorMap,c.sheenColorMapTransform)),h.sheenRoughnessMap&&(c.sheenRoughnessMap.value=h.sheenRoughnessMap,t(h.sheenRoughnessMap,c.sheenRoughnessMapTransform))),h.clearcoat>0&&(c.clearcoat.value=h.clearcoat,c.clearcoatRoughness.value=h.clearcoatRoughness,h.clearcoatMap&&(c.clearcoatMap.value=h.clearcoatMap,t(h.clearcoatMap,c.clearcoatMapTransform)),h.clearcoatRoughnessMap&&(c.clearcoatRoughnessMap.value=h.clearcoatRoughnessMap,t(h.clearcoatRoughnessMap,c.clearcoatRoughnessMapTransform)),h.clearcoatNormalMap&&(c.clearcoatNormalMap.value=h.clearcoatNormalMap,t(h.clearcoatNormalMap,c.clearcoatNormalMapTransform),c.clearcoatNormalScale.value.copy(h.clearcoatNormalScale),h.side===mt&&c.clearcoatNormalScale.value.negate())),h.dispersion>0&&(c.dispersion.value=h.dispersion),h.iridescence>0&&(c.iridescence.value=h.iridescence,c.iridescenceIOR.value=h.iridescenceIOR,c.iridescenceThicknessMinimum.value=h.iridescenceThicknessRange[0],c.iridescenceThicknessMaximum.value=h.iridescenceThicknessRange[1],h.iridescenceMap&&(c.iridescenceMap.value=h.iridescenceMap,t(h.iridescenceMap,c.iridescenceMapTransform)),h.iridescenceThicknessMap&&(c.iridescenceThicknessMap.value=h.iridescenceThicknessMap,t(h.iridescenceThicknessMap,c.iridescenceThicknessMapTransform))),h.transmission>0&&(c.transmission.value=h.transmission,c.transmissionSamplerMap.value=d.texture,c.transmissionSamplerSize.value.set(d.width,d.height),h.transmissionMap&&(c.transmissionMap.value=h.transmissionMap,t(h.transmissionMap,c.transmissionMapTransform)),c.thickness.value=h.thickness,h.thicknessMap&&(c.thicknessMap.value=h.thicknessMap,t(h.thicknessMap,c.thicknessMapTransform)),c.attenuationDistance.value=h.attenuationDistance,c.attenuationColor.value.copy(h.attenuationColor)),h.anisotropy>0&&(c.anisotropyVector.value.set(h.anisotropy*Math.cos(h.anisotropyRotation),h.anisotropy*Math.sin(h.anisotropyRotation)),h.anisotropyMap&&(c.anisotropyMap.value=h.anisotropyMap,t(h.anisotropyMap,c.anisotropyMapTransform))),c.specularIntensity.value=h.specularIntensity,c.specularColor.value.copy(h.specularColor),h.specularColorMap&&(c.specularColorMap.value=h.specularColorMap,t(h.specularColorMap,c.specularColorMapTransform)),h.specularIntensityMap&&(c.specularIntensityMap.value=h.specularIntensityMap,t(h.specularIntensityMap,c.specularIntensityMapTransform))}(i,s,l)):s.isMeshMatcapMaterial?(n(i,s),function(c,h){h.matcap&&(c.matcap.value=h.matcap)}(i,s)):s.isMeshDepthMaterial?n(i,s):s.isMeshDistanceMaterial?(n(i,s),function(c,h){let d=e.get(h).light;c.referencePosition.value.setFromMatrixPosition(d.matrixWorld),c.nearDistance.value=d.shadow.camera.near,c.farDistance.value=d.shadow.camera.far}(i,s)):s.isMeshNormalMaterial?n(i,s):s.isLineBasicMaterial?(function(c,h){c.diffuse.value.copy(h.color),c.opacity.value=h.opacity,h.map&&(c.map.value=h.map,t(h.map,c.mapTransform))}(i,s),s.isLineDashedMaterial&&function(c,h){c.dashSize.value=h.dashSize,c.totalSize.value=h.dashSize+h.gapSize,c.scale.value=h.scale}(i,s)):s.isPointsMaterial?function(c,h,d,u){c.diffuse.value.copy(h.color),c.opacity.value=h.opacity,c.size.value=h.size*d,c.scale.value=.5*u,h.map&&(c.map.value=h.map,t(h.map,c.uvTransform)),h.alphaMap&&(c.alphaMap.value=h.alphaMap,t(h.alphaMap,c.alphaMapTransform)),h.alphaTest>0&&(c.alphaTest.value=h.alphaTest)}(i,s,a,o):s.isSpriteMaterial?function(c,h){c.diffuse.value.copy(h.color),c.opacity.value=h.opacity,c.rotation.value=h.rotation,h.map&&(c.map.value=h.map,t(h.map,c.mapTransform)),h.alphaMap&&(c.alphaMap.value=h.alphaMap,t(h.alphaMap,c.alphaMapTransform)),h.alphaTest>0&&(c.alphaTest.value=h.alphaTest)}(i,s):s.isShadowMaterial?(i.color.value.copy(s.color),i.opacity.value=s.opacity):s.isShaderMaterial&&(s.uniformsNeedUpdate=!1)}}}function su(r,e,t,n){let i={},s={},a=[],o=r.getParameter(r.MAX_UNIFORM_BUFFER_BINDINGS);function l(d,u,p,f){let y=d.value,_=u+"_"+p;if(f[_]===void 0)return f[_]=typeof y=="number"||typeof y=="boolean"?y:y.clone(),!0;{let m=f[_];if(typeof y=="number"||typeof y=="boolean"){if(m!==y)return f[_]=y,!0}else if(m.equals(y)===!1)return m.copy(y),!0}return!1}function c(d){let u={boundary:0,storage:0};return typeof d=="number"||typeof d=="boolean"?(u.boundary=4,u.storage=4):d.isVector2?(u.boundary=8,u.storage=8):d.isVector3||d.isColor?(u.boundary=16,u.storage=12):d.isVector4?(u.boundary=16,u.storage=16):d.isMatrix3?(u.boundary=48,u.storage=48):d.isMatrix4?(u.boundary=64,u.storage=64):d.isTexture?console.warn("THREE.WebGLRenderer: Texture samplers can not be part of an uniforms group."):console.warn("THREE.WebGLRenderer: Unsupported uniform value type.",d),u}function h(d){let u=d.target;u.removeEventListener("dispose",h);let p=a.indexOf(u.__bindingPointIndex);a.splice(p,1),r.deleteBuffer(i[u.id]),delete i[u.id],delete s[u.id]}return{bind:function(d,u){let p=u.program;n.uniformBlockBinding(d,p)},update:function(d,u){let p=i[d.id];p===void 0&&(function(_){let m=_.uniforms,g=0,v=16;for(let T=0,E=m.length;T<E;T++){let C=Array.isArray(m[T])?m[T]:[m[T]];for(let F=0,N=C.length;F<N;F++){let k=C[F],W=Array.isArray(k.value)?k.value:[k.value];for(let z=0,j=W.length;z<j;z++){let H=c(W[z]),q=g%v,K=q%H.boundary,re=q+K;g+=K,re!==0&&v-re<H.storage&&(g+=v-re),k.__data=new Float32Array(H.storage/Float32Array.BYTES_PER_ELEMENT),k.__offset=g,g+=H.storage}}}let x=g%v;x>0&&(g+=v-x),_.__size=g,_.__cache={}}(d),p=function(_){let m=function(){for(let T=0;T<o;T++)if(a.indexOf(T)===-1)return a.push(T),T;return console.error("THREE.WebGLRenderer: Maximum number of simultaneously usable uniforms groups reached."),0}();_.__bindingPointIndex=m;let g=r.createBuffer(),v=_.__size,x=_.usage;return r.bindBuffer(r.UNIFORM_BUFFER,g),r.bufferData(r.UNIFORM_BUFFER,v,x),r.bindBuffer(r.UNIFORM_BUFFER,null),r.bindBufferBase(r.UNIFORM_BUFFER,m,g),g}(d),i[d.id]=p,d.addEventListener("dispose",h));let f=u.program;n.updateUBOMapping(d,f);let y=e.render.frame;s[d.id]!==y&&(function(_){let m=i[_.id],g=_.uniforms,v=_.__cache;r.bindBuffer(r.UNIFORM_BUFFER,m);for(let x=0,T=g.length;x<T;x++){let E=Array.isArray(g[x])?g[x]:[g[x]];for(let C=0,F=E.length;C<F;C++){let N=E[C];if(l(N,x,C,v)===!0){let k=N.__offset,W=Array.isArray(N.value)?N.value:[N.value],z=0;for(let j=0;j<W.length;j++){let H=W[j],q=c(H);typeof H=="number"||typeof H=="boolean"?(N.__data[0]=H,r.bufferSubData(r.UNIFORM_BUFFER,k+z,N.__data)):H.isMatrix3?(N.__data[0]=H.elements[0],N.__data[1]=H.elements[1],N.__data[2]=H.elements[2],N.__data[3]=0,N.__data[4]=H.elements[3],N.__data[5]=H.elements[4],N.__data[6]=H.elements[5],N.__data[7]=0,N.__data[8]=H.elements[6],N.__data[9]=H.elements[7],N.__data[10]=H.elements[8],N.__data[11]=0):(H.toArray(N.__data,z),z+=q.storage/Float32Array.BYTES_PER_ELEMENT)}r.bufferSubData(r.UNIFORM_BUFFER,k,N.__data)}}}r.bindBuffer(r.UNIFORM_BUFFER,null)}(d),s[d.id]=y)},dispose:function(){for(let d in i)r.deleteBuffer(i[d]);a=[],i={},s={}}}}var w0=class{constructor(e={}){let{canvas:t=pc(),context:n=null,depth:i=!0,stencil:s=!1,alpha:a=!1,antialias:o=!1,premultipliedAlpha:l=!0,preserveDrawingBuffer:c=!1,powerPreference:h="default",failIfMajorPerformanceCaveat:d=!1}=e,u;if(this.isWebGLRenderer=!0,n!==null){if(typeof WebGLRenderingContext<"u"&&n instanceof WebGLRenderingContext)throw new Error("THREE.WebGLRenderer: WebGL 1 is not supported since r163.");u=n.getContextAttributes().alpha}else u=a;let p=new Uint32Array(4),f=new Int32Array(4),y=null,_=null,m=[],g=[];this.domElement=t,this.debug={checkShaderErrors:!0,onShaderError:null},this.autoClear=!0,this.autoClearColor=!0,this.autoClearDepth=!0,this.autoClearStencil=!0,this.sortObjects=!0,this.clippingPlanes=[],this.localClippingEnabled=!1,this._outputColorSpace=Xt,this.toneMapping=Sn,this.toneMappingExposure=1;let v=this,x=!1,T=0,E=0,C=null,F=-1,N=null,k=new We,W=new We,z=null,j=new Ee(0),H=0,q=t.width,K=t.height,re=1,se=null,oe=null,ge=new We(0,0,q,K),Q=new We(0,0,q,K),te=!1,de=new Li,ce=!1,R=!1,b=new xe,D=new xe,V=new w,A=new We,P={background:null,fog:null,environment:null,overrideMaterial:null,isScene:!0},M=!1;function L(){return C===null?re:1}let I,Y,O,Z,ee,J,le,ue,pe,Se,Ie,Pe,ve,De,Be,Xe,fe,Le,ze,Sr,si,gt,en,Ln,U=n;function Un(S,B){return t.getContext(S,B)}try{let S={alpha:!0,depth:i,stencil:s,antialias:o,premultipliedAlpha:l,preserveDrawingBuffer:c,powerPreference:h,failIfMajorPerformanceCaveat:d};if("setAttribute"in t&&t.setAttribute("data-engine",`three.js r${zs}`),t.addEventListener("webglcontextlost",Vo,!1),t.addEventListener("webglcontextrestored",Go,!1),t.addEventListener("webglcontextcreationerror",Wo,!1),U===null){let B="webgl2";if(U=Un(B,S),U===null)throw Un(B)?new Error("Error creating WebGL context with your selected attributes."):new Error("Error creating WebGL context.")}}catch(S){throw console.error("THREE.WebGLRenderer: "+S.message),S}function Hi(){I=new zc(U),I.init(),gt=new tu(U,I),Y=new Nc(U,I,e,gt),O=new Qh(U),Y.reverseDepthBuffer&&O.buffers.depth.setReversed(!0),Z=new Vc(U),ee=new Gh,J=new eu(U,I,O,ee,Y,gt,Z),le=new Fc(v),ue=new Bc(v),pe=new Pc(U),en=new Uc(U,pe),Se=new kc(U,pe,Z,en),Ie=new Wc(U,Se,pe,Z),ze=new Gc(U,Y,J),Xe=new Oc(ee),Pe=new Vh(v,le,ue,I,Y,en,Xe),ve=new ru(v,ee),De=new Xh,Be=new Jh(I),Le=new Lc(v,le,ue,O,Ie,u,l),fe=new Kh(v,Ie,Y),Ln=new su(U,Z,Y,O),Sr=new Dc(U,I,Z),si=new Hc(U,I,Z),Z.programs=Pe.programs,v.capabilities=Y,v.extensions=I,v.properties=ee,v.renderLists=De,v.shadowMap=fe,v.state=O,v.info=Z}Hi();let nt=new Na(v,U);function Vo(S){S.preventDefault(),console.log("THREE.WebGLRenderer: Context Lost."),x=!0}function Go(){console.log("THREE.WebGLRenderer: Context Restored."),x=!1;let S=Z.autoReset,B=fe.enabled,X=fe.autoUpdate,$=fe.needsUpdate,G=fe.type;Hi(),Z.autoReset=S,fe.enabled=B,fe.autoUpdate=X,fe.needsUpdate=$,fe.type=G}function Wo(S){console.error("THREE.WebGLRenderer: A WebGL context could not be created. Reason: ",S.statusMessage)}function Xo(S){let B=S.target;B.removeEventListener("dispose",Xo),function(X){(function($){let G=ee.get($).programs;G!==void 0&&(G.forEach(function(ie){Pe.releaseProgram(ie)}),$.isShaderMaterial&&Pe.releaseShaderCache($))})(X),ee.remove(X)}(B)}function jo(S,B,X){S.transparent===!0&&S.side===2&&S.forceSinglePass===!1?(S.side=mt,S.needsUpdate=!0,Tr(S,B,X),S.side=Tn,S.needsUpdate=!0,Tr(S,B,X),S.side=2):Tr(S,B,X)}this.xr=nt,this.getContext=function(){return U},this.getContextAttributes=function(){return U.getContextAttributes()},this.forceContextLoss=function(){let S=I.get("WEBGL_lose_context");S&&S.loseContext()},this.forceContextRestore=function(){let S=I.get("WEBGL_lose_context");S&&S.restoreContext()},this.getPixelRatio=function(){return re},this.setPixelRatio=function(S){S!==void 0&&(re=S,this.setSize(q,K,!1))},this.getSize=function(S){return S.set(q,K)},this.setSize=function(S,B,X=!0){nt.isPresenting?console.warn("THREE.WebGLRenderer: Can't change size while VR device is presenting."):(q=S,K=B,t.width=Math.floor(S*re),t.height=Math.floor(B*re),X===!0&&(t.style.width=S+"px",t.style.height=B+"px"),this.setViewport(0,0,S,B))},this.getDrawingBufferSize=function(S){return S.set(q*re,K*re).floor()},this.setDrawingBufferSize=function(S,B,X){q=S,K=B,re=X,t.width=Math.floor(S*X),t.height=Math.floor(B*X),this.setViewport(0,0,S,B)},this.getCurrentViewport=function(S){return S.copy(k)},this.getViewport=function(S){return S.copy(ge)},this.setViewport=function(S,B,X,$){S.isVector4?ge.set(S.x,S.y,S.z,S.w):ge.set(S,B,X,$),O.viewport(k.copy(ge).multiplyScalar(re).round())},this.getScissor=function(S){return S.copy(Q)},this.setScissor=function(S,B,X,$){S.isVector4?Q.set(S.x,S.y,S.z,S.w):Q.set(S,B,X,$),O.scissor(W.copy(Q).multiplyScalar(re).round())},this.getScissorTest=function(){return te},this.setScissorTest=function(S){O.setScissorTest(te=S)},this.setOpaqueSort=function(S){se=S},this.setTransparentSort=function(S){oe=S},this.getClearColor=function(S){return S.copy(Le.getClearColor())},this.setClearColor=function(){Le.setClearColor.apply(Le,arguments)},this.getClearAlpha=function(){return Le.getClearAlpha()},this.setClearAlpha=function(){Le.setClearAlpha.apply(Le,arguments)},this.clear=function(S=!0,B=!0,X=!0){let $=0;if(S){let G=!1;if(C!==null){let ie=C.texture.format;G=ie===Eo||ie===To||ie===wo}if(G){let ie=C.texture.type,he=ie===cn||ie===qn||ie===ir||ie===Ai||ie===bo||ie===Mo,me=Le.getClearColor(),_e=Le.getClearAlpha(),we=me.r,Me=me.g,be=me.b;he?(p[0]=we,p[1]=Me,p[2]=be,p[3]=_e,U.clearBufferuiv(U.COLOR,0,p)):(f[0]=we,f[1]=Me,f[2]=be,f[3]=_e,U.clearBufferiv(U.COLOR,0,f))}else $|=U.COLOR_BUFFER_BIT}B&&($|=U.DEPTH_BUFFER_BIT,U.clearDepth(this.capabilities.reverseDepthBuffer?0:1)),X&&($|=U.STENCIL_BUFFER_BIT,this.state.buffers.stencil.setMask(4294967295)),U.clear($)},this.clearColor=function(){this.clear(!0,!1,!1)},this.clearDepth=function(){this.clear(!1,!0,!1)},this.clearStencil=function(){this.clear(!1,!1,!0)},this.dispose=function(){t.removeEventListener("webglcontextlost",Vo,!1),t.removeEventListener("webglcontextrestored",Go,!1),t.removeEventListener("webglcontextcreationerror",Wo,!1),De.dispose(),Be.dispose(),ee.dispose(),le.dispose(),ue.dispose(),Ie.dispose(),en.dispose(),Ln.dispose(),Pe.dispose(),nt.dispose(),nt.removeEventListener("sessionstart",qo),nt.removeEventListener("sessionend",Yo),Dn.stop()},this.renderBufferDirect=function(S,B,X,$,G,ie){B===null&&(B=P);let he=G.isMesh&&G.matrixWorld.determinant()<0,me=function(Oe,qe,at,Ce,Te){qe.isScene!==!0&&(qe=P),J.resetTextureUnits();let It=qe.fog,ql=Ce.isMeshStandardMaterial?qe.environment:null,Yl=C===null?v.outputColorSpace:C.isXRRenderTarget===!0?C.texture.colorSpace:An,Er=(Ce.isMeshStandardMaterial?ue:le).get(Ce.envMap||ql),Zl=Ce.vertexColors===!0&&!!at.attributes.color&&at.attributes.color.itemSize===4,Jl=!!at.attributes.tangent&&(!!Ce.normalMap||Ce.anisotropy>0),Kl=!!at.morphAttributes.position,$l=!!at.morphAttributes.normal,Ql=!!at.morphAttributes.color,e1=Sn;Ce.toneMapped&&(C!==null&&C.isXRRenderTarget!==!0||(e1=v.toneMapping));let t1=at.morphAttributes.position||at.morphAttributes.normal||at.morphAttributes.color,ec=t1!==void 0?t1.length:0,Ue=ee.get(Ce),tc=_.state.lights;if(ce===!0&&(R===!0||Oe!==N)){let wt=Oe===N&&Ce.id===F;Xe.setState(Ce,Oe,wt)}let Lt=!1;Ce.version===Ue.__version?Ue.needsLights&&Ue.lightsStateVersion!==tc.state.version||Ue.outputColorSpace!==Yl||Te.isBatchedMesh&&Ue.batching===!1?Lt=!0:Te.isBatchedMesh||Ue.batching!==!0?Te.isBatchedMesh&&Ue.batchingColor===!0&&Te.colorTexture===null||Te.isBatchedMesh&&Ue.batchingColor===!1&&Te.colorTexture!==null||Te.isInstancedMesh&&Ue.instancing===!1?Lt=!0:Te.isInstancedMesh||Ue.instancing!==!0?Te.isSkinnedMesh&&Ue.skinning===!1?Lt=!0:Te.isSkinnedMesh||Ue.skinning!==!0?Te.isInstancedMesh&&Ue.instancingColor===!0&&Te.instanceColor===null||Te.isInstancedMesh&&Ue.instancingColor===!1&&Te.instanceColor!==null||Te.isInstancedMesh&&Ue.instancingMorph===!0&&Te.morphTexture===null||Te.isInstancedMesh&&Ue.instancingMorph===!1&&Te.morphTexture!==null||Ue.envMap!==Er||Ce.fog===!0&&Ue.fog!==It?Lt=!0:Ue.numClippingPlanes===void 0||Ue.numClippingPlanes===Xe.numPlanes&&Ue.numIntersection===Xe.numIntersection?(Ue.vertexAlphas!==Zl||Ue.vertexTangents!==Jl||Ue.morphTargets!==Kl||Ue.morphNormals!==$l||Ue.morphColors!==Ql||Ue.toneMapping!==e1||Ue.morphTargetsCount!==ec)&&(Lt=!0):Lt=!0:Lt=!0:Lt=!0:Lt=!0:(Lt=!0,Ue.__version=Ce.version);let Nn=Ue.currentProgram;Lt===!0&&(Nn=Tr(Ce,qe,Te));let n1=!1,Vi=!1,ts=!1,Ke=Nn.getUniforms(),fn=Ue.uniforms;if(O.useProgram(Nn.program)&&(n1=!0,Vi=!0,ts=!0),Ce.id!==F&&(F=Ce.id,Vi=!0),n1||N!==Oe){Y.reverseDepthBuffer?(b.copy(Oe.projectionMatrix),function(On){let Ve=On.elements;Ve[2]=.5*Ve[2]+.5*Ve[3],Ve[6]=.5*Ve[6]+.5*Ve[7],Ve[10]=.5*Ve[10]+.5*Ve[11],Ve[14]=.5*Ve[14]+.5*Ve[15]}(b),function(On){let Ve=On.elements;Ve[11]===-1?(Ve[10]=-Ve[10]-1,Ve[14]=-Ve[14]):(Ve[10]=-Ve[10],Ve[14]=1-Ve[14])}(b),Ke.setValue(U,"projectionMatrix",b)):Ke.setValue(U,"projectionMatrix",Oe.projectionMatrix),Ke.setValue(U,"viewMatrix",Oe.matrixWorldInverse);let wt=Ke.map.cameraPosition;wt!==void 0&&wt.setValue(U,V.setFromMatrixPosition(Oe.matrixWorld)),Y.logarithmicDepthBuffer&&Ke.setValue(U,"logDepthBufFC",2/(Math.log(Oe.far+1)/Math.LN2)),(Ce.isMeshPhongMaterial||Ce.isMeshToonMaterial||Ce.isMeshLambertMaterial||Ce.isMeshBasicMaterial||Ce.isMeshStandardMaterial||Ce.isShaderMaterial)&&Ke.setValue(U,"isOrthographic",Oe.isOrthographicCamera===!0),N!==Oe&&(N=Oe,Vi=!0,ts=!0)}if(Te.isSkinnedMesh){Ke.setOptional(U,Te,"bindMatrix"),Ke.setOptional(U,Te,"bindMatrixInverse");let wt=Te.skeleton;wt&&(wt.boneTexture===null&&wt.computeBoneTexture(),Ke.setValue(U,"boneTexture",wt.boneTexture,J))}Te.isBatchedMesh&&(Ke.setOptional(U,Te,"batchingTexture"),Ke.setValue(U,"batchingTexture",Te._matricesTexture,J),Ke.setOptional(U,Te,"batchingIdTexture"),Ke.setValue(U,"batchingIdTexture",Te._indirectTexture,J),Ke.setOptional(U,Te,"batchingColorTexture"),Te._colorsTexture!==null&&Ke.setValue(U,"batchingColorTexture",Te._colorsTexture,J));let ns=at.morphAttributes;ns.position===void 0&&ns.normal===void 0&&ns.color===void 0||ze.update(Te,at,Nn),(Vi||Ue.receiveShadow!==Te.receiveShadow)&&(Ue.receiveShadow=Te.receiveShadow,Ke.setValue(U,"receiveShadow",Te.receiveShadow)),Ce.isMeshGouraudMaterial&&Ce.envMap!==null&&(fn.envMap.value=Er,fn.flipEnvMap.value=Er.isCubeTexture&&Er.isRenderTargetTexture===!1?-1:1),Ce.isMeshStandardMaterial&&Ce.envMap===null&&qe.environment!==null&&(fn.envMapIntensity.value=qe.environmentIntensity),Vi&&(Ke.setValue(U,"toneMappingExposure",v.toneMappingExposure),Ue.needsLights&&(Ut=ts,(Wt=fn).ambientLightColor.needsUpdate=Ut,Wt.lightProbe.needsUpdate=Ut,Wt.directionalLights.needsUpdate=Ut,Wt.directionalLightShadows.needsUpdate=Ut,Wt.pointLights.needsUpdate=Ut,Wt.pointLightShadows.needsUpdate=Ut,Wt.spotLights.needsUpdate=Ut,Wt.spotLightShadows.needsUpdate=Ut,Wt.rectAreaLights.needsUpdate=Ut,Wt.hemisphereLights.needsUpdate=Ut),It&&Ce.fog===!0&&ve.refreshFogUniforms(fn,It),ve.refreshMaterialUniforms(fn,Ce,re,K,_.state.transmissionRenderTarget[Oe.id]),wi.upload(U,$o(Ue),fn,J));var Wt,Ut;if(Ce.isShaderMaterial&&Ce.uniformsNeedUpdate===!0&&(wi.upload(U,$o(Ue),fn,J),Ce.uniformsNeedUpdate=!1),Ce.isSpriteMaterial&&Ke.setValue(U,"center",Te.center),Ke.setValue(U,"modelViewMatrix",Te.modelViewMatrix),Ke.setValue(U,"normalMatrix",Te.normalMatrix),Ke.setValue(U,"modelMatrix",Te.matrixWorld),Ce.isShaderMaterial||Ce.isRawShaderMaterial){let wt=Ce.uniformsGroups;for(let On=0,Ve=wt.length;On<Ve;On++){let i1=wt[On];Ln.update(i1,Nn),Ln.bind(i1,Nn)}}return Nn}(S,B,X,$,G);O.setMaterial($,he);let _e=X.index,we=1;if($.wireframe===!0){if(_e=Se.getWireframeAttribute(X),_e===void 0)return;we=2}let Me=X.drawRange,be=X.attributes.position,Ne=Me.start*we,Je=(Me.start+Me.count)*we;ie!==null&&(Ne=Math.max(Ne,ie.start*we),Je=Math.min(Je,(ie.start+ie.count)*we)),_e!==null?(Ne=Math.max(Ne,0),Je=Math.min(Je,_e.count)):be!=null&&(Ne=Math.max(Ne,0),Je=Math.min(Je,be.count));let je=Je-Ne;if(je<0||je===1/0)return;let it;en.setup(G,$,me,X,_e);let ke=Sr;if(_e!==null&&(it=pe.get(_e),ke=si,ke.setIndex(it)),G.isMesh)$.wireframe===!0?(O.setLineWidth($.wireframeLinewidth*L()),ke.setMode(U.LINES)):ke.setMode(U.TRIANGLES);else if(G.isLine){let Oe=$.linewidth;Oe===void 0&&(Oe=1),O.setLineWidth(Oe*L()),G.isLineSegments?ke.setMode(U.LINES):G.isLineLoop?ke.setMode(U.LINE_LOOP):ke.setMode(U.LINE_STRIP)}else G.isPoints?ke.setMode(U.POINTS):G.isSprite&&ke.setMode(U.TRIANGLES);if(G.isBatchedMesh)if(G._multiDrawInstances!==null)ke.renderMultiDrawInstances(G._multiDrawStarts,G._multiDrawCounts,G._multiDrawCount,G._multiDrawInstances);else if(I.get("WEBGL_multi_draw"))ke.renderMultiDraw(G._multiDrawStarts,G._multiDrawCounts,G._multiDrawCount);else{let Oe=G._multiDrawStarts,qe=G._multiDrawCounts,at=G._multiDrawCount,Ce=_e?pe.get(_e).bytesPerElement:1,Te=ee.get($).currentProgram.getUniforms();for(let It=0;It<at;It++)Te.setValue(U,"_gl_DrawID",It),ke.render(Oe[It]/Ce,qe[It])}else if(G.isInstancedMesh)ke.renderInstances(Ne,je,G.count);else if(X.isInstancedBufferGeometry){let Oe=X._maxInstanceCount!==void 0?X._maxInstanceCount:1/0,qe=Math.min(X.instanceCount,Oe);ke.renderInstances(Ne,je,qe)}else ke.render(Ne,je)},this.compile=function(S,B,X=null){X===null&&(X=S),_=Be.get(X),_.init(B),g.push(_),X.traverseVisible(function(G){G.isLight&&G.layers.test(B.layers)&&(_.pushLight(G),G.castShadow&&_.pushShadow(G))}),S!==X&&S.traverseVisible(function(G){G.isLight&&G.layers.test(B.layers)&&(_.pushLight(G),G.castShadow&&_.pushShadow(G))}),_.setupLights();let $=new Set;return S.traverse(function(G){if(!(G.isMesh||G.isPoints||G.isLine||G.isSprite))return;let ie=G.material;if(ie)if(Array.isArray(ie))for(let he=0;he<ie.length;he++){let me=ie[he];jo(me,X,G),$.add(me)}else jo(ie,X,G),$.add(ie)}),g.pop(),_=null,$},this.compileAsync=function(S,B,X=null){let $=this.compile(S,B,X);return new Promise(G=>{function ie(){$.forEach(function(he){ee.get(he).currentProgram.isReady()&&$.delete(he)}),$.size!==0?setTimeout(ie,10):G(S)}I.get("KHR_parallel_shader_compile")!==null?ie():setTimeout(ie,10)})};let Q0=null;function qo(){Dn.stop()}function Yo(){Dn.start()}let Dn=new yl;function es(S,B,X,$){if(S.visible===!1)return;if(S.layers.test(B.layers)){if(S.isGroup)X=S.renderOrder;else if(S.isLOD)S.autoUpdate===!0&&S.update(B);else if(S.isLight)_.pushLight(S),S.castShadow&&_.pushShadow(S);else if(S.isSprite){if(!S.frustumCulled||de.intersectsSprite(S)){$&&A.setFromMatrixPosition(S.matrixWorld).applyMatrix4(D);let ie=Ie.update(S),he=S.material;he.visible&&y.push(S,ie,he,X,A.z,null)}}else if((S.isMesh||S.isLine||S.isPoints)&&(!S.frustumCulled||de.intersectsObject(S))){let ie=Ie.update(S),he=S.material;if($&&(S.boundingSphere!==void 0?(S.boundingSphere===null&&S.computeBoundingSphere(),A.copy(S.boundingSphere.center)):(ie.boundingSphere===null&&ie.computeBoundingSphere(),A.copy(ie.boundingSphere.center)),A.applyMatrix4(S.matrixWorld).applyMatrix4(D)),Array.isArray(he)){let me=ie.groups;for(let _e=0,we=me.length;_e<we;_e++){let Me=me[_e],be=he[Me.materialIndex];be&&be.visible&&y.push(S,ie,be,X,A.z,Me)}}else he.visible&&y.push(S,ie,he,X,A.z,null)}}let G=S.children;for(let ie=0,he=G.length;ie<he;ie++)es(G[ie],B,X,$)}function Zo(S,B,X,$){let G=S.opaque,ie=S.transmissive,he=S.transparent;_.setupLightsView(X),ce===!0&&Xe.setGlobalState(v.clippingPlanes,X),$&&O.viewport(k.copy($)),G.length>0&&wr(G,B,X),ie.length>0&&wr(ie,B,X),he.length>0&&wr(he,B,X),O.buffers.depth.setTest(!0),O.buffers.depth.setMask(!0),O.buffers.color.setMask(!0),O.setPolygonOffset(!1)}function Jo(S,B,X,$){if((X.isScene===!0?X.overrideMaterial:null)!==null)return;_.state.transmissionRenderTarget[$.id]===void 0&&(_.state.transmissionRenderTarget[$.id]=new hn(1,1,{generateMipmaps:!0,type:I.has("EXT_color_buffer_half_float")||I.has("EXT_color_buffer_float")?pr:cn,minFilter:bi,samples:4,stencilBuffer:s,resolveDepthBuffer:!1,resolveStencilBuffer:!1,colorSpace:Fe.workingColorSpace}));let G=_.state.transmissionRenderTarget[$.id],ie=$.viewport||k;G.setSize(ie.z,ie.w);let he=v.getRenderTarget();v.setRenderTarget(G),v.getClearColor(j),H=v.getClearAlpha(),H<1&&v.setClearColor(16777215,.5),v.clear(),M&&Le.render(X);let me=v.toneMapping;v.toneMapping=Sn;let _e=$.viewport;if($.viewport!==void 0&&($.viewport=void 0),_.setupLightsView($),ce===!0&&Xe.setGlobalState(v.clippingPlanes,$),wr(S,X,$),J.updateMultisampleRenderTarget(G),J.updateRenderTargetMipmap(G),I.has("WEBGL_multisampled_render_to_texture")===!1){let we=!1;for(let Me=0,be=B.length;Me<be;Me++){let Ne=B[Me],Je=Ne.object,je=Ne.geometry,it=Ne.material,ke=Ne.group;if(it.side===2&&Je.layers.test($.layers)){let Oe=it.side;it.side=mt,it.needsUpdate=!0,Ko(Je,X,$,je,it,ke),it.side=Oe,it.needsUpdate=!0,we=!0}}we===!0&&(J.updateMultisampleRenderTarget(G),J.updateRenderTargetMipmap(G))}v.setRenderTarget(he),v.setClearColor(j,H),_e!==void 0&&($.viewport=_e),v.toneMapping=me}function wr(S,B,X){let $=B.isScene===!0?B.overrideMaterial:null;for(let G=0,ie=S.length;G<ie;G++){let he=S[G],me=he.object,_e=he.geometry,we=$===null?he.material:$,Me=he.group;me.layers.test(X.layers)&&Ko(me,B,X,_e,we,Me)}}function Ko(S,B,X,$,G,ie){S.onBeforeRender(v,B,X,$,G,ie),S.modelViewMatrix.multiplyMatrices(X.matrixWorldInverse,S.matrixWorld),S.normalMatrix.getNormalMatrix(S.modelViewMatrix),G.onBeforeRender(v,B,X,$,S,ie),G.transparent===!0&&G.side===2&&G.forceSinglePass===!1?(G.side=mt,G.needsUpdate=!0,v.renderBufferDirect(X,B,$,G,S,ie),G.side=Tn,G.needsUpdate=!0,v.renderBufferDirect(X,B,$,G,S,ie),G.side=2):v.renderBufferDirect(X,B,$,G,S,ie),S.onAfterRender(v,B,X,$,G,ie)}function Tr(S,B,X){B.isScene!==!0&&(B=P);let $=ee.get(S),G=_.state.lights,ie=_.state.shadowsArray,he=G.state.version,me=Pe.getParameters(S,G.state,ie,B,X),_e=Pe.getProgramCacheKey(me),we=$.programs;$.environment=S.isMeshStandardMaterial?B.environment:null,$.fog=B.fog,$.envMap=(S.isMeshStandardMaterial?ue:le).get(S.envMap||$.environment),$.envMapRotation=$.environment!==null&&S.envMap===null?B.environmentRotation:S.envMapRotation,we===void 0&&(S.addEventListener("dispose",Xo),we=new Map,$.programs=we);let Me=we.get(_e);if(Me!==void 0){if($.currentProgram===Me&&$.lightsStateVersion===he)return Qo(S,me),Me}else me.uniforms=Pe.getUniforms(S),S.onBeforeCompile(me,v),Me=Pe.acquireProgram(me,_e),we.set(_e,Me),$.uniforms=me.uniforms;let be=$.uniforms;return(S.isShaderMaterial||S.isRawShaderMaterial)&&S.clipping!==!0||(be.clippingPlanes=Xe.uniform),Qo(S,me),$.needsLights=function(Ne){return Ne.isMeshLambertMaterial||Ne.isMeshToonMaterial||Ne.isMeshPhongMaterial||Ne.isMeshStandardMaterial||Ne.isShadowMaterial||Ne.isShaderMaterial&&Ne.lights===!0}(S),$.lightsStateVersion=he,$.needsLights&&(be.ambientLightColor.value=G.state.ambient,be.lightProbe.value=G.state.probe,be.directionalLights.value=G.state.directional,be.directionalLightShadows.value=G.state.directionalShadow,be.spotLights.value=G.state.spot,be.spotLightShadows.value=G.state.spotShadow,be.rectAreaLights.value=G.state.rectArea,be.ltc_1.value=G.state.rectAreaLTC1,be.ltc_2.value=G.state.rectAreaLTC2,be.pointLights.value=G.state.point,be.pointLightShadows.value=G.state.pointShadow,be.hemisphereLights.value=G.state.hemi,be.directionalShadowMap.value=G.state.directionalShadowMap,be.directionalShadowMatrix.value=G.state.directionalShadowMatrix,be.spotShadowMap.value=G.state.spotShadowMap,be.spotLightMatrix.value=G.state.spotLightMatrix,be.spotLightMap.value=G.state.spotLightMap,be.pointShadowMap.value=G.state.pointShadowMap,be.pointShadowMatrix.value=G.state.pointShadowMatrix),$.currentProgram=Me,$.uniformsList=null,Me}function $o(S){if(S.uniformsList===null){let B=S.currentProgram.getUniforms();S.uniformsList=wi.seqWithValue(B.seq,S.uniforms)}return S.uniformsList}function Qo(S,B){let X=ee.get(S);X.outputColorSpace=B.outputColorSpace,X.batching=B.batching,X.batchingColor=B.batchingColor,X.instancing=B.instancing,X.instancingColor=B.instancingColor,X.instancingMorph=B.instancingMorph,X.skinning=B.skinning,X.morphTargets=B.morphTargets,X.morphNormals=B.morphNormals,X.morphColors=B.morphColors,X.morphTargetsCount=B.morphTargetsCount,X.numClippingPlanes=B.numClippingPlanes,X.numIntersection=B.numClipIntersection,X.vertexAlphas=B.vertexAlphas,X.vertexTangents=B.vertexTangents,X.toneMapping=B.toneMapping}Dn.setAnimationLoop(function(S){Q0&&Q0(S)}),typeof self<"u"&&Dn.setContext(self),this.setAnimationLoop=function(S){Q0=S,nt.setAnimationLoop(S),S===null?Dn.stop():Dn.start()},nt.addEventListener("sessionstart",qo),nt.addEventListener("sessionend",Yo),this.render=function(S,B){if(B!==void 0&&B.isCamera!==!0)return void console.error("THREE.WebGLRenderer.render: camera is not an instance of THREE.Camera.");if(x===!0)return;if(S.matrixWorldAutoUpdate===!0&&S.updateMatrixWorld(),B.parent===null&&B.matrixWorldAutoUpdate===!0&&B.updateMatrixWorld(),nt.enabled===!0&&nt.isPresenting===!0&&(nt.cameraAutoUpdate===!0&&nt.updateCamera(B),B=nt.getCamera()),S.isScene===!0&&S.onBeforeRender(v,S,B,C),_=Be.get(S,g.length),_.init(B),g.push(_),D.multiplyMatrices(B.projectionMatrix,B.matrixWorldInverse),de.setFromProjectionMatrix(D),R=this.localClippingEnabled,ce=Xe.init(this.clippingPlanes,R),y=De.get(S,m.length),y.init(),m.push(y),nt.enabled===!0&&nt.isPresenting===!0){let ie=v.xr.getDepthSensingMesh();ie!==null&&es(ie,B,-1/0,v.sortObjects)}es(S,B,0,v.sortObjects),y.finish(),v.sortObjects===!0&&y.sort(se,oe),M=nt.enabled===!1||nt.isPresenting===!1||nt.hasDepthSensing()===!1,M&&Le.addToRenderList(y,S),this.info.render.frame++,ce===!0&&Xe.beginShadows();let X=_.state.shadowsArray;fe.render(X,S,B),ce===!0&&Xe.endShadows(),this.info.autoReset===!0&&this.info.reset();let $=y.opaque,G=y.transmissive;if(_.setupLights(),B.isArrayCamera){let ie=B.cameras;if(G.length>0)for(let he=0,me=ie.length;he<me;he++)Jo($,G,S,ie[he]);M&&Le.render(S);for(let he=0,me=ie.length;he<me;he++){let _e=ie[he];Zo(y,S,_e,_e.viewport)}}else G.length>0&&Jo($,G,S,B),M&&Le.render(S),Zo(y,S,B);C!==null&&(J.updateMultisampleRenderTarget(C),J.updateRenderTargetMipmap(C)),S.isScene===!0&&S.onAfterRender(v,S,B),en.resetDefaultState(),F=-1,N=null,g.pop(),g.length>0?(_=g[g.length-1],ce===!0&&Xe.setGlobalState(v.clippingPlanes,_.state.camera)):_=null,m.pop(),y=m.length>0?m[m.length-1]:null},this.getActiveCubeFace=function(){return T},this.getActiveMipmapLevel=function(){return E},this.getRenderTarget=function(){return C},this.setRenderTargetTextures=function(S,B,X){ee.get(S.texture).__webglTexture=B,ee.get(S.depthTexture).__webglTexture=X;let $=ee.get(S);$.__hasExternalTextures=!0,$.__autoAllocateDepthBuffer=X===void 0,$.__autoAllocateDepthBuffer||I.has("WEBGL_multisampled_render_to_texture")===!0&&(console.warn("THREE.WebGLRenderer: Render-to-texture extension was disabled because an external texture was provided"),$.__useRenderToTexture=!1)},this.setRenderTargetFramebuffer=function(S,B){let X=ee.get(S);X.__webglFramebuffer=B,X.__useDefaultFramebuffer=B===void 0},this.setRenderTarget=function(S,B=0,X=0){C=S,T=B,E=X;let $=!0,G=null,ie=!1,he=!1;if(S){let me=ee.get(S);if(me.__useDefaultFramebuffer!==void 0)O.bindFramebuffer(U.FRAMEBUFFER,null),$=!1;else if(me.__webglFramebuffer===void 0)J.setupRenderTarget(S);else if(me.__hasExternalTextures)J.rebindTextures(S,ee.get(S.texture).__webglTexture,ee.get(S.depthTexture).__webglTexture);else if(S.depthBuffer){let Me=S.depthTexture;if(me.__boundDepthTexture!==Me){if(Me!==null&&ee.has(Me)&&(S.width!==Me.image.width||S.height!==Me.image.height))throw new Error("WebGLRenderTarget: Attached DepthTexture is initialized to the incorrect size.");J.setupDepthRenderbuffer(S)}}let _e=S.texture;(_e.isData3DTexture||_e.isDataArrayTexture||_e.isCompressedArrayTexture)&&(he=!0);let we=ee.get(S).__webglFramebuffer;S.isWebGLCubeRenderTarget?(G=Array.isArray(we[B])?we[B][X]:we[B],ie=!0):G=S.samples>0&&J.useMultisampledRTT(S)===!1?ee.get(S).__webglMultisampledFramebuffer:Array.isArray(we)?we[X]:we,k.copy(S.viewport),W.copy(S.scissor),z=S.scissorTest}else k.copy(ge).multiplyScalar(re).floor(),W.copy(Q).multiplyScalar(re).floor(),z=te;if(O.bindFramebuffer(U.FRAMEBUFFER,G)&&$&&O.drawBuffers(S,G),O.viewport(k),O.scissor(W),O.setScissorTest(z),ie){let me=ee.get(S.texture);U.framebufferTexture2D(U.FRAMEBUFFER,U.COLOR_ATTACHMENT0,U.TEXTURE_CUBE_MAP_POSITIVE_X+B,me.__webglTexture,X)}else if(he){let me=ee.get(S.texture),_e=B||0;U.framebufferTextureLayer(U.FRAMEBUFFER,U.COLOR_ATTACHMENT0,me.__webglTexture,X||0,_e)}F=-1},this.readRenderTargetPixels=function(S,B,X,$,G,ie,he){if(!S||!S.isWebGLRenderTarget)return void console.error("THREE.WebGLRenderer.readRenderTargetPixels: renderTarget is not THREE.WebGLRenderTarget.");let me=ee.get(S).__webglFramebuffer;if(S.isWebGLCubeRenderTarget&&he!==void 0&&(me=me[he]),me){O.bindFramebuffer(U.FRAMEBUFFER,me);try{let _e=S.texture,we=_e.format,Me=_e.type;if(!Y.textureFormatReadable(we))return void console.error("THREE.WebGLRenderer.readRenderTargetPixels: renderTarget is not in RGBA or implementation defined format.");if(!Y.textureTypeReadable(Me))return void console.error("THREE.WebGLRenderer.readRenderTargetPixels: renderTarget is not in UnsignedByteType or implementation defined type.");B>=0&&B<=S.width-$&&X>=0&&X<=S.height-G&&U.readPixels(B,X,$,G,gt.convert(we),gt.convert(Me),ie)}finally{let _e=C!==null?ee.get(C).__webglFramebuffer:null;O.bindFramebuffer(U.FRAMEBUFFER,_e)}}},this.readRenderTargetPixelsAsync=async function(S,B,X,$,G,ie,he){if(!S||!S.isWebGLRenderTarget)throw new Error("THREE.WebGLRenderer.readRenderTargetPixels: renderTarget is not THREE.WebGLRenderTarget.");let me=ee.get(S).__webglFramebuffer;if(S.isWebGLCubeRenderTarget&&he!==void 0&&(me=me[he]),me){let _e=S.texture,we=_e.format,Me=_e.type;if(!Y.textureFormatReadable(we))throw new Error("THREE.WebGLRenderer.readRenderTargetPixelsAsync: renderTarget is not in RGBA or implementation defined format.");if(!Y.textureTypeReadable(Me))throw new Error("THREE.WebGLRenderer.readRenderTargetPixelsAsync: renderTarget is not in UnsignedByteType or implementation defined type.");if(B>=0&&B<=S.width-$&&X>=0&&X<=S.height-G){O.bindFramebuffer(U.FRAMEBUFFER,me);let be=U.createBuffer();U.bindBuffer(U.PIXEL_PACK_BUFFER,be),U.bufferData(U.PIXEL_PACK_BUFFER,ie.byteLength,U.STREAM_READ),U.readPixels(B,X,$,G,gt.convert(we),gt.convert(Me),0);let Ne=C!==null?ee.get(C).__webglFramebuffer:null;O.bindFramebuffer(U.FRAMEBUFFER,Ne);let Je=U.fenceSync(U.SYNC_GPU_COMMANDS_COMPLETE,0);return U.flush(),await function(je,it,ke){return new Promise(function(Oe,qe){setTimeout(function at(){switch(je.clientWaitSync(it,je.SYNC_FLUSH_COMMANDS_BIT,0)){case je.WAIT_FAILED:qe();break;case je.TIMEOUT_EXPIRED:setTimeout(at,ke);break;default:Oe()}},ke)})}(U,Je,4),U.bindBuffer(U.PIXEL_PACK_BUFFER,be),U.getBufferSubData(U.PIXEL_PACK_BUFFER,0,ie),U.deleteBuffer(be),U.deleteSync(Je),ie}throw new Error("THREE.WebGLRenderer.readRenderTargetPixelsAsync: requested read bounds are out of range.")}},this.copyFramebufferToTexture=function(S,B=null,X=0){S.isTexture!==!0&&(l0("WebGLRenderer: copyFramebufferToTexture function signature has changed."),B=arguments[0]||null,S=arguments[1]);let $=Math.pow(2,-X),G=Math.floor(S.image.width*$),ie=Math.floor(S.image.height*$),he=B!==null?B.x:0,me=B!==null?B.y:0;J.setTexture2D(S,0),U.copyTexSubImage2D(U.TEXTURE_2D,X,0,0,he,me,G,ie),O.unbindTexture()},this.copyTextureToTexture=function(S,B,X=null,$=null,G=0){let ie,he,me,_e,we,Me;S.isTexture!==!0&&(l0("WebGLRenderer: copyTextureToTexture function signature has changed."),$=arguments[0]||null,S=arguments[1],B=arguments[2],G=arguments[3]||0,X=null),X!==null?(ie=X.max.x-X.min.x,he=X.max.y-X.min.y,me=X.min.x,_e=X.min.y):(ie=S.image.width,he=S.image.height,me=0,_e=0),$!==null?(we=$.x,Me=$.y):(we=0,Me=0);let be=gt.convert(B.format),Ne=gt.convert(B.type);J.setTexture2D(B,0),U.pixelStorei(U.UNPACK_FLIP_Y_WEBGL,B.flipY),U.pixelStorei(U.UNPACK_PREMULTIPLY_ALPHA_WEBGL,B.premultiplyAlpha),U.pixelStorei(U.UNPACK_ALIGNMENT,B.unpackAlignment);let Je=U.getParameter(U.UNPACK_ROW_LENGTH),je=U.getParameter(U.UNPACK_IMAGE_HEIGHT),it=U.getParameter(U.UNPACK_SKIP_PIXELS),ke=U.getParameter(U.UNPACK_SKIP_ROWS),Oe=U.getParameter(U.UNPACK_SKIP_IMAGES),qe=S.isCompressedTexture?S.mipmaps[G]:S.image;U.pixelStorei(U.UNPACK_ROW_LENGTH,qe.width),U.pixelStorei(U.UNPACK_IMAGE_HEIGHT,qe.height),U.pixelStorei(U.UNPACK_SKIP_PIXELS,me),U.pixelStorei(U.UNPACK_SKIP_ROWS,_e),S.isDataTexture?U.texSubImage2D(U.TEXTURE_2D,G,we,Me,ie,he,be,Ne,qe.data):S.isCompressedTexture?U.compressedTexSubImage2D(U.TEXTURE_2D,G,we,Me,qe.width,qe.height,be,qe.data):U.texSubImage2D(U.TEXTURE_2D,G,we,Me,ie,he,be,Ne,qe),U.pixelStorei(U.UNPACK_ROW_LENGTH,Je),U.pixelStorei(U.UNPACK_IMAGE_HEIGHT,je),U.pixelStorei(U.UNPACK_SKIP_PIXELS,it),U.pixelStorei(U.UNPACK_SKIP_ROWS,ke),U.pixelStorei(U.UNPACK_SKIP_IMAGES,Oe),G===0&&B.generateMipmaps&&U.generateMipmap(U.TEXTURE_2D),O.unbindTexture()},this.copyTextureToTexture3D=function(S,B,X=null,$=null,G=0){let ie,he,me,_e,we,Me,be,Ne,Je;S.isTexture!==!0&&(l0("WebGLRenderer: copyTextureToTexture3D function signature has changed."),X=arguments[0]||null,$=arguments[1]||null,S=arguments[2],B=arguments[3],G=arguments[4]||0);let je=S.isCompressedTexture?S.mipmaps[G]:S.image;X!==null?(ie=X.max.x-X.min.x,he=X.max.y-X.min.y,me=X.max.z-X.min.z,_e=X.min.x,we=X.min.y,Me=X.min.z):(ie=je.width,he=je.height,me=je.depth,_e=0,we=0,Me=0),$!==null?(be=$.x,Ne=$.y,Je=$.z):(be=0,Ne=0,Je=0);let it=gt.convert(B.format),ke=gt.convert(B.type),Oe;if(B.isData3DTexture)J.setTexture3D(B,0),Oe=U.TEXTURE_3D;else{if(!B.isDataArrayTexture&&!B.isCompressedArrayTexture)return void console.warn("THREE.WebGLRenderer.copyTextureToTexture3D: only supports THREE.DataTexture3D and THREE.DataTexture2DArray.");J.setTexture2DArray(B,0),Oe=U.TEXTURE_2D_ARRAY}U.pixelStorei(U.UNPACK_FLIP_Y_WEBGL,B.flipY),U.pixelStorei(U.UNPACK_PREMULTIPLY_ALPHA_WEBGL,B.premultiplyAlpha),U.pixelStorei(U.UNPACK_ALIGNMENT,B.unpackAlignment);let qe=U.getParameter(U.UNPACK_ROW_LENGTH),at=U.getParameter(U.UNPACK_IMAGE_HEIGHT),Ce=U.getParameter(U.UNPACK_SKIP_PIXELS),Te=U.getParameter(U.UNPACK_SKIP_ROWS),It=U.getParameter(U.UNPACK_SKIP_IMAGES);U.pixelStorei(U.UNPACK_ROW_LENGTH,je.width),U.pixelStorei(U.UNPACK_IMAGE_HEIGHT,je.height),U.pixelStorei(U.UNPACK_SKIP_PIXELS,_e),U.pixelStorei(U.UNPACK_SKIP_ROWS,we),U.pixelStorei(U.UNPACK_SKIP_IMAGES,Me),S.isDataTexture||S.isData3DTexture?U.texSubImage3D(Oe,G,be,Ne,Je,ie,he,me,it,ke,je.data):B.isCompressedArrayTexture?U.compressedTexSubImage3D(Oe,G,be,Ne,Je,ie,he,me,it,je.data):U.texSubImage3D(Oe,G,be,Ne,Je,ie,he,me,it,ke,je),U.pixelStorei(U.UNPACK_ROW_LENGTH,qe),U.pixelStorei(U.UNPACK_IMAGE_HEIGHT,at),U.pixelStorei(U.UNPACK_SKIP_PIXELS,Ce),U.pixelStorei(U.UNPACK_SKIP_ROWS,Te),U.pixelStorei(U.UNPACK_SKIP_IMAGES,It),G===0&&B.generateMipmaps&&U.generateMipmap(Oe),O.unbindTexture()},this.initRenderTarget=function(S){ee.get(S).__webglFramebuffer===void 0&&J.setupRenderTarget(S)},this.initTexture=function(S){S.isCubeTexture?J.setTextureCube(S,0):S.isData3DTexture?J.setTexture3D(S,0):S.isDataArrayTexture||S.isCompressedArrayTexture?J.setTexture2DArray(S,0):J.setTexture2D(S,0),O.unbindTexture()},this.resetState=function(){T=0,E=0,C=null,O.reset(),en.reset()},typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("observe",{detail:this}))}get coordinateSystem(){return Ci}get outputColorSpace(){return this._outputColorSpace}set outputColorSpace(e){this._outputColorSpace=e;let t=this.getContext();t.drawingBufferColorSpace=e===Ao?"display-p3":"srgb",t.unpackColorSpace=Fe.workingColorSpace===V0?"display-p3":"srgb"}};var T0=class r{constructor(e,t=1,n=1e3){this.isFog=!0,this.name="",this.color=new Ee(e),this.near=t,this.far=n}clone(){return new r(this.color,this.near,this.far)}toJSON(){return{type:"Fog",name:this.name,color:this.color.getHex(),near:this.near,far:this.far}}},E0=class extends dt{constructor(){super(),this.isScene=!0,this.type="Scene",this.background=null,this.environment=null,this.fog=null,this.backgroundBlurriness=0,this.backgroundIntensity=1,this.backgroundRotation=new bt,this.environmentIntensity=1,this.environmentRotation=new bt,this.overrideMaterial=null,typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("observe",{detail:this}))}copy(e,t){return super.copy(e,t),e.background!==null&&(this.background=e.background.clone()),e.environment!==null&&(this.environment=e.environment.clone()),e.fog!==null&&(this.fog=e.fog.clone()),this.backgroundBlurriness=e.backgroundBlurriness,this.backgroundIntensity=e.backgroundIntensity,this.backgroundRotation.copy(e.backgroundRotation),this.environmentIntensity=e.environmentIntensity,this.environmentRotation.copy(e.environmentRotation),e.overrideMaterial!==null&&(this.overrideMaterial=e.overrideMaterial.clone()),this.matrixAutoUpdate=e.matrixAutoUpdate,this}toJSON(e){let t=super.toJSON(e);return this.fog!==null&&(t.object.fog=this.fog.toJSON()),this.backgroundBlurriness>0&&(t.object.backgroundBlurriness=this.backgroundBlurriness),this.backgroundIntensity!==1&&(t.object.backgroundIntensity=this.backgroundIntensity),t.object.backgroundRotation=this.backgroundRotation.toArray(),this.environmentIntensity!==1&&(t.object.environmentIntensity=this.environmentIntensity),t.object.environmentRotation=this.environmentRotation.toArray(),t}};var zu=new w;var ku=new w,Hu=new w,Vu=new w,Gu=new ne,Wu=new ne,Xu=new xe,ju=new w,qu=new w,Yu=new w,Zu=new ne,Ju=new ne,Ku=new ne;var $u=new w,Qu=new w;var ed=new w,td=new We,nd=new We,id=new w,rd=new xe,sd=new w,ad=new kt,od=new xe,ld=new Pi;var Oa=class extends xt{constructor(e=null,t=1,n=1,i,s,a,o,l,c=1003,h=1003,d,u){super(null,a,o,l,c,h,i,s,d,u),this.isDataTexture=!0,this.image={data:e,width:t,height:n},this.generateMipmaps=!1,this.flipY=!1,this.unpackAlignment=1}},cd=new xe,hd=new xe;var A0=class extends yt{constructor(e,t,n,i=1){super(e,t,n),this.isInstancedBufferAttribute=!0,this.meshPerAttribute=i}copy(e){return super.copy(e),this.meshPerAttribute=e.meshPerAttribute,this}toJSON(){let e=super.toJSON();return e.meshPerAttribute=this.meshPerAttribute,e.isInstancedBufferAttribute=!0,e}},xi=new xe,Z1=new xe,Yr=[],J1=new zt,au=new xe,Ki=new st,$i=new kt,dn=class extends st{constructor(e,t,n){super(e,t),this.isInstancedMesh=!0,this.instanceMatrix=new A0(new Float32Array(16*n),16),this.instanceColor=null,this.morphTexture=null,this.count=n,this.boundingBox=null,this.boundingSphere=null;for(let i=0;i<n;i++)this.setMatrixAt(i,au)}computeBoundingBox(){let e=this.geometry,t=this.count;this.boundingBox===null&&(this.boundingBox=new zt),e.boundingBox===null&&e.computeBoundingBox(),this.boundingBox.makeEmpty();for(let n=0;n<t;n++)this.getMatrixAt(n,xi),J1.copy(e.boundingBox).applyMatrix4(xi),this.boundingBox.union(J1)}computeBoundingSphere(){let e=this.geometry,t=this.count;this.boundingSphere===null&&(this.boundingSphere=new kt),e.boundingSphere===null&&e.computeBoundingSphere(),this.boundingSphere.makeEmpty();for(let n=0;n<t;n++)this.getMatrixAt(n,xi),$i.copy(e.boundingSphere).applyMatrix4(xi),this.boundingSphere.union($i)}copy(e,t){return super.copy(e,t),this.instanceMatrix.copy(e.instanceMatrix),e.morphTexture!==null&&(this.morphTexture=e.morphTexture.clone()),e.instanceColor!==null&&(this.instanceColor=e.instanceColor.clone()),this.count=e.count,e.boundingBox!==null&&(this.boundingBox=e.boundingBox.clone()),e.boundingSphere!==null&&(this.boundingSphere=e.boundingSphere.clone()),this}getColorAt(e,t){t.fromArray(this.instanceColor.array,3*e)}getMatrixAt(e,t){t.fromArray(this.instanceMatrix.array,16*e)}getMorphAt(e,t){let n=t.morphTargetInfluences,i=this.morphTexture.source.data.data,s=e*(n.length+1)+1;for(let a=0;a<n.length;a++)n[a]=i[s+a]}raycast(e,t){let n=this.matrixWorld,i=this.count;if(Ki.geometry=this.geometry,Ki.material=this.material,Ki.material!==void 0&&(this.boundingSphere===null&&this.computeBoundingSphere(),$i.copy(this.boundingSphere),$i.applyMatrix4(n),e.ray.intersectsSphere($i)!==!1))for(let s=0;s<i;s++){this.getMatrixAt(s,xi),Z1.multiplyMatrices(n,xi),Ki.matrixWorld=Z1,Ki.raycast(e,Yr);for(let a=0,o=Yr.length;a<o;a++){let l=Yr[a];l.instanceId=s,l.object=this,t.push(l)}Yr.length=0}}setColorAt(e,t){this.instanceColor===null&&(this.instanceColor=new A0(new Float32Array(3*this.instanceMatrix.count).fill(1),3)),t.toArray(this.instanceColor.array,3*e)}setMatrixAt(e,t){t.toArray(this.instanceMatrix.array,16*e)}setMorphAt(e,t){let n=t.morphTargetInfluences,i=n.length+1;this.morphTexture===null&&(this.morphTexture=new Oa(new Float32Array(i*this.count),i,this.count,So,Yt));let s=this.morphTexture.source.data.data,a=0;for(let c=0;c<n.length;c++)a+=n[c];let o=this.geometry.morphTargetsRelative?1:1-a,l=i*e;s[l]=o,s.set(n,l+1)}updateMorphTargets(){}dispose(){return this.dispatchEvent({type:"dispose"}),this.morphTexture!==null&&(this.morphTexture.dispose(),this.morphTexture=null),this}};var Fa=class{constructor(){this.index=0,this.pool=[],this.list=[]}push(e,t,n){let i=this.pool,s=this.list;this.index>=i.length&&i.push({start:-1,count:-1,z:-1,index:-1});let a=i[this.index];s.push(a),this.index++,a.start=e.start,a.count=e.count,a.z=t,a.index=n}reset(){this.list.length=0,this.index=0}},ud=new xe,dd=new xe,pd=new xe,md=new Ee(1,1,1),fd=new xe,gd=new Li,vd=new zt,_d=new kt,xd=new w,yd=new w,bd=new w,Md=new Fa,Sd=new st;var wd=new w,Td=new w,Ed=new xe,Ad=new Pi,Rd=new kt,Cd=new w,Pd=new w;var Id=new w,Ld=new w;var Ud=new xe,Dd=new Pi,Nd=new kt,Od=new w;var Ct=class{constructor(){this.type="Curve",this.arcLengthDivisions=200}getPoint(){return console.warn("THREE.Curve: .getPoint() not implemented."),null}getPointAt(e,t){let n=this.getUtoTmapping(e);return this.getPoint(n,t)}getPoints(e=5){let t=[];for(let n=0;n<=e;n++)t.push(this.getPoint(n/e));return t}getSpacedPoints(e=5){let t=[];for(let n=0;n<=e;n++)t.push(this.getPointAt(n/e));return t}getLength(){let e=this.getLengths();return e[e.length-1]}getLengths(e=this.arcLengthDivisions){if(this.cacheArcLengths&&this.cacheArcLengths.length===e+1&&!this.needsUpdate)return this.cacheArcLengths;this.needsUpdate=!1;let t=[],n,i=this.getPoint(0),s=0;t.push(0);for(let a=1;a<=e;a++)n=this.getPoint(a/e),s+=n.distanceTo(i),t.push(s),i=n;return this.cacheArcLengths=t,t}updateArcLengths(){this.needsUpdate=!0,this.getLengths()}getUtoTmapping(e,t){let n=this.getLengths(),i=0,s=n.length,a;a=t||e*n[s-1];let o,l=0,c=s-1;for(;l<=c;)if(i=Math.floor(l+(c-l)/2),o=n[i]-a,o<0)l=i+1;else{if(!(o>0)){c=i;break}c=i-1}if(i=c,n[i]===a)return i/(s-1);let h=n[i];return(i+(a-h)/(n[i+1]-h))/(s-1)}getTangent(e,t){let i=e-1e-4,s=e+1e-4;i<0&&(i=0),s>1&&(s=1);let a=this.getPoint(i),o=this.getPoint(s),l=t||(a.isVector2?new ne:new w);return l.copy(o).sub(a).normalize(),l}getTangentAt(e,t){let n=this.getUtoTmapping(e);return this.getTangent(n,t)}computeFrenetFrames(e,t){let n=new w,i=[],s=[],a=[],o=new w,l=new xe;for(let p=0;p<=e;p++){let f=p/e;i[p]=this.getTangentAt(f,new w)}s[0]=new w,a[0]=new w;let c=Number.MAX_VALUE,h=Math.abs(i[0].x),d=Math.abs(i[0].y),u=Math.abs(i[0].z);h<=c&&(c=h,n.set(1,0,0)),d<=c&&(c=d,n.set(0,1,0)),u<=c&&n.set(0,0,1),o.crossVectors(i[0],n).normalize(),s[0].crossVectors(i[0],o),a[0].crossVectors(i[0],s[0]);for(let p=1;p<=e;p++){if(s[p]=s[p-1].clone(),a[p]=a[p-1].clone(),o.crossVectors(i[p-1],i[p]),o.length()>Number.EPSILON){o.normalize();let f=Math.acos(ot(i[p-1].dot(i[p]),-1,1));s[p].applyMatrix4(l.makeRotationAxis(o,f))}a[p].crossVectors(i[p],s[p])}if(t===!0){let p=Math.acos(ot(s[0].dot(s[e]),-1,1));p/=e,i[0].dot(o.crossVectors(s[0],s[e]))>0&&(p=-p);for(let f=1;f<=e;f++)s[f].applyMatrix4(l.makeRotationAxis(i[f],p*f)),a[f].crossVectors(i[f],s[f])}return{tangents:i,normals:s,binormals:a}}clone(){return new this.constructor().copy(this)}copy(e){return this.arcLengthDivisions=e.arcLengthDivisions,this}toJSON(){let e={metadata:{version:4.6,type:"Curve",generator:"Curve.toJSON"}};return e.arcLengthDivisions=this.arcLengthDivisions,e.type=this.type,e}fromJSON(e){return this.arcLengthDivisions=e.arcLengthDivisions,this}},or=class extends Ct{constructor(e=0,t=0,n=1,i=1,s=0,a=2*Math.PI,o=!1,l=0){super(),this.isEllipseCurve=!0,this.type="EllipseCurve",this.aX=e,this.aY=t,this.xRadius=n,this.yRadius=i,this.aStartAngle=s,this.aEndAngle=a,this.aClockwise=o,this.aRotation=l}getPoint(e,t=new ne){let n=t,i=2*Math.PI,s=this.aEndAngle-this.aStartAngle,a=Math.abs(s)<Number.EPSILON;for(;s<0;)s+=i;for(;s>i;)s-=i;s<Number.EPSILON&&(s=a?0:i),this.aClockwise!==!0||a||(s===i?s=-i:s-=i);let o=this.aStartAngle+e*s,l=this.aX+this.xRadius*Math.cos(o),c=this.aY+this.yRadius*Math.sin(o);if(this.aRotation!==0){let h=Math.cos(this.aRotation),d=Math.sin(this.aRotation),u=l-this.aX,p=c-this.aY;l=u*h-p*d+this.aX,c=u*d+p*h+this.aY}return n.set(l,c)}copy(e){return super.copy(e),this.aX=e.aX,this.aY=e.aY,this.xRadius=e.xRadius,this.yRadius=e.yRadius,this.aStartAngle=e.aStartAngle,this.aEndAngle=e.aEndAngle,this.aClockwise=e.aClockwise,this.aRotation=e.aRotation,this}toJSON(){let e=super.toJSON();return e.aX=this.aX,e.aY=this.aY,e.xRadius=this.xRadius,e.yRadius=this.yRadius,e.aStartAngle=this.aStartAngle,e.aEndAngle=this.aEndAngle,e.aClockwise=this.aClockwise,e.aRotation=this.aRotation,e}fromJSON(e){return super.fromJSON(e),this.aX=e.aX,this.aY=e.aY,this.xRadius=e.xRadius,this.yRadius=e.yRadius,this.aStartAngle=e.aStartAngle,this.aEndAngle=e.aEndAngle,this.aClockwise=e.aClockwise,this.aRotation=e.aRotation,this}},Ba=class extends or{constructor(e,t,n,i,s,a){super(e,t,n,n,i,s,a),this.isArcCurve=!0,this.type="ArcCurve"}};function Co(){let r=0,e=0,t=0,n=0;function i(s,a,o,l){r=s,e=o,t=-3*s+3*a-2*o-l,n=2*s-2*a+o+l}return{initCatmullRom:function(s,a,o,l,c){i(a,o,c*(o-s),c*(l-a))},initNonuniformCatmullRom:function(s,a,o,l,c,h,d){let u=(a-s)/c-(o-s)/(c+h)+(o-a)/h,p=(o-a)/h-(l-a)/(h+d)+(l-o)/d;u*=h,p*=h,i(a,o,u,p)},calc:function(s){let a=s*s;return r+e*s+t*a+n*(a*s)}}}var Zr=new w,Us=new Co,Ds=new Co,Ns=new Co,za=class extends Ct{constructor(e=[],t=!1,n="centripetal",i=.5){super(),this.isCatmullRomCurve3=!0,this.type="CatmullRomCurve3",this.points=e,this.closed=t,this.curveType=n,this.tension=i}getPoint(e,t=new w){let n=t,i=this.points,s=i.length,a=(s-(this.closed?0:1))*e,o,l,c=Math.floor(a),h=a-c;this.closed?c+=c>0?0:(Math.floor(Math.abs(c)/s)+1)*s:h===0&&c===s-1&&(c=s-2,h=1),this.closed||c>0?o=i[(c-1)%s]:(Zr.subVectors(i[0],i[1]).add(i[0]),o=Zr);let d=i[c%s],u=i[(c+1)%s];if(this.closed||c+2<s?l=i[(c+2)%s]:(Zr.subVectors(i[s-1],i[s-2]).add(i[s-1]),l=Zr),this.curveType==="centripetal"||this.curveType==="chordal"){let p=this.curveType==="chordal"?.5:.25,f=Math.pow(o.distanceToSquared(d),p),y=Math.pow(d.distanceToSquared(u),p),_=Math.pow(u.distanceToSquared(l),p);y<1e-4&&(y=1),f<1e-4&&(f=y),_<1e-4&&(_=y),Us.initNonuniformCatmullRom(o.x,d.x,u.x,l.x,f,y,_),Ds.initNonuniformCatmullRom(o.y,d.y,u.y,l.y,f,y,_),Ns.initNonuniformCatmullRom(o.z,d.z,u.z,l.z,f,y,_)}else this.curveType==="catmullrom"&&(Us.initCatmullRom(o.x,d.x,u.x,l.x,this.tension),Ds.initCatmullRom(o.y,d.y,u.y,l.y,this.tension),Ns.initCatmullRom(o.z,d.z,u.z,l.z,this.tension));return n.set(Us.calc(h),Ds.calc(h),Ns.calc(h)),n}copy(e){super.copy(e),this.points=[];for(let t=0,n=e.points.length;t<n;t++){let i=e.points[t];this.points.push(i.clone())}return this.closed=e.closed,this.curveType=e.curveType,this.tension=e.tension,this}toJSON(){let e=super.toJSON();e.points=[];for(let t=0,n=this.points.length;t<n;t++){let i=this.points[t];e.points.push(i.toArray())}return e.closed=this.closed,e.curveType=this.curveType,e.tension=this.tension,e}fromJSON(e){super.fromJSON(e),this.points=[];for(let t=0,n=e.points.length;t<n;t++){let i=e.points[t];this.points.push(new w().fromArray(i))}return this.closed=e.closed,this.curveType=e.curveType,this.tension=e.tension,this}};function K1(r,e,t,n,i){let s=.5*(n-e),a=.5*(i-t),o=r*r;return(2*t-2*n+s+a)*(r*o)+(-3*t+3*n-2*s-a)*o+s*r+t}function er(r,e,t,n){return function(i,s){let a=1-i;return a*a*s}(r,e)+function(i,s){return 2*(1-i)*i*s}(r,t)+function(i,s){return i*i*s}(r,n)}function tr(r,e,t,n,i){return function(s,a){let o=1-s;return o*o*o*a}(r,e)+function(s,a){let o=1-s;return 3*o*o*s*a}(r,t)+function(s,a){return 3*(1-s)*s*s*a}(r,n)+function(s,a){return s*s*s*a}(r,i)}var R0=class extends Ct{constructor(e=new ne,t=new ne,n=new ne,i=new ne){super(),this.isCubicBezierCurve=!0,this.type="CubicBezierCurve",this.v0=e,this.v1=t,this.v2=n,this.v3=i}getPoint(e,t=new ne){let n=t,i=this.v0,s=this.v1,a=this.v2,o=this.v3;return n.set(tr(e,i.x,s.x,a.x,o.x),tr(e,i.y,s.y,a.y,o.y)),n}copy(e){return super.copy(e),this.v0.copy(e.v0),this.v1.copy(e.v1),this.v2.copy(e.v2),this.v3.copy(e.v3),this}toJSON(){let e=super.toJSON();return e.v0=this.v0.toArray(),e.v1=this.v1.toArray(),e.v2=this.v2.toArray(),e.v3=this.v3.toArray(),e}fromJSON(e){return super.fromJSON(e),this.v0.fromArray(e.v0),this.v1.fromArray(e.v1),this.v2.fromArray(e.v2),this.v3.fromArray(e.v3),this}},ka=class extends Ct{constructor(e=new w,t=new w,n=new w,i=new w){super(),this.isCubicBezierCurve3=!0,this.type="CubicBezierCurve3",this.v0=e,this.v1=t,this.v2=n,this.v3=i}getPoint(e,t=new w){let n=t,i=this.v0,s=this.v1,a=this.v2,o=this.v3;return n.set(tr(e,i.x,s.x,a.x,o.x),tr(e,i.y,s.y,a.y,o.y),tr(e,i.z,s.z,a.z,o.z)),n}copy(e){return super.copy(e),this.v0.copy(e.v0),this.v1.copy(e.v1),this.v2.copy(e.v2),this.v3.copy(e.v3),this}toJSON(){let e=super.toJSON();return e.v0=this.v0.toArray(),e.v1=this.v1.toArray(),e.v2=this.v2.toArray(),e.v3=this.v3.toArray(),e}fromJSON(e){return super.fromJSON(e),this.v0.fromArray(e.v0),this.v1.fromArray(e.v1),this.v2.fromArray(e.v2),this.v3.fromArray(e.v3),this}},C0=class extends Ct{constructor(e=new ne,t=new ne){super(),this.isLineCurve=!0,this.type="LineCurve",this.v1=e,this.v2=t}getPoint(e,t=new ne){let n=t;return e===1?n.copy(this.v2):(n.copy(this.v2).sub(this.v1),n.multiplyScalar(e).add(this.v1)),n}getPointAt(e,t){return this.getPoint(e,t)}getTangent(e,t=new ne){return t.subVectors(this.v2,this.v1).normalize()}getTangentAt(e,t){return this.getTangent(e,t)}copy(e){return super.copy(e),this.v1.copy(e.v1),this.v2.copy(e.v2),this}toJSON(){let e=super.toJSON();return e.v1=this.v1.toArray(),e.v2=this.v2.toArray(),e}fromJSON(e){return super.fromJSON(e),this.v1.fromArray(e.v1),this.v2.fromArray(e.v2),this}},Ha=class extends Ct{constructor(e=new w,t=new w){super(),this.isLineCurve3=!0,this.type="LineCurve3",this.v1=e,this.v2=t}getPoint(e,t=new w){let n=t;return e===1?n.copy(this.v2):(n.copy(this.v2).sub(this.v1),n.multiplyScalar(e).add(this.v1)),n}getPointAt(e,t){return this.getPoint(e,t)}getTangent(e,t=new w){return t.subVectors(this.v2,this.v1).normalize()}getTangentAt(e,t){return this.getTangent(e,t)}copy(e){return super.copy(e),this.v1.copy(e.v1),this.v2.copy(e.v2),this}toJSON(){let e=super.toJSON();return e.v1=this.v1.toArray(),e.v2=this.v2.toArray(),e}fromJSON(e){return super.fromJSON(e),this.v1.fromArray(e.v1),this.v2.fromArray(e.v2),this}},P0=class extends Ct{constructor(e=new ne,t=new ne,n=new ne){super(),this.isQuadraticBezierCurve=!0,this.type="QuadraticBezierCurve",this.v0=e,this.v1=t,this.v2=n}getPoint(e,t=new ne){let n=t,i=this.v0,s=this.v1,a=this.v2;return n.set(er(e,i.x,s.x,a.x),er(e,i.y,s.y,a.y)),n}copy(e){return super.copy(e),this.v0.copy(e.v0),this.v1.copy(e.v1),this.v2.copy(e.v2),this}toJSON(){let e=super.toJSON();return e.v0=this.v0.toArray(),e.v1=this.v1.toArray(),e.v2=this.v2.toArray(),e}fromJSON(e){return super.fromJSON(e),this.v0.fromArray(e.v0),this.v1.fromArray(e.v1),this.v2.fromArray(e.v2),this}},I0=class extends Ct{constructor(e=new w,t=new w,n=new w){super(),this.isQuadraticBezierCurve3=!0,this.type="QuadraticBezierCurve3",this.v0=e,this.v1=t,this.v2=n}getPoint(e,t=new w){let n=t,i=this.v0,s=this.v1,a=this.v2;return n.set(er(e,i.x,s.x,a.x),er(e,i.y,s.y,a.y),er(e,i.z,s.z,a.z)),n}copy(e){return super.copy(e),this.v0.copy(e.v0),this.v1.copy(e.v1),this.v2.copy(e.v2),this}toJSON(){let e=super.toJSON();return e.v0=this.v0.toArray(),e.v1=this.v1.toArray(),e.v2=this.v2.toArray(),e}fromJSON(e){return super.fromJSON(e),this.v0.fromArray(e.v0),this.v1.fromArray(e.v1),this.v2.fromArray(e.v2),this}},L0=class extends Ct{constructor(e=[]){super(),this.isSplineCurve=!0,this.type="SplineCurve",this.points=e}getPoint(e,t=new ne){let n=t,i=this.points,s=(i.length-1)*e,a=Math.floor(s),o=s-a,l=i[a===0?a:a-1],c=i[a],h=i[a>i.length-2?i.length-1:a+1],d=i[a>i.length-3?i.length-1:a+2];return n.set(K1(o,l.x,c.x,h.x,d.x),K1(o,l.y,c.y,h.y,d.y)),n}copy(e){super.copy(e),this.points=[];for(let t=0,n=e.points.length;t<n;t++){let i=e.points[t];this.points.push(i.clone())}return this}toJSON(){let e=super.toJSON();e.points=[];for(let t=0,n=this.points.length;t<n;t++){let i=this.points[t];e.points.push(i.toArray())}return e}fromJSON(e){super.fromJSON(e),this.points=[];for(let t=0,n=e.points.length;t<n;t++){let i=e.points[t];this.points.push(new ne().fromArray(i))}return this}},U0=Object.freeze({__proto__:null,ArcCurve:Ba,CatmullRomCurve3:za,CubicBezierCurve:R0,CubicBezierCurve3:ka,EllipseCurve:or,LineCurve:C0,LineCurve3:Ha,QuadraticBezierCurve:P0,QuadraticBezierCurve3:I0,SplineCurve:L0}),Va=class extends Ct{constructor(){super(),this.type="CurvePath",this.curves=[],this.autoClose=!1}add(e){this.curves.push(e)}closePath(){let e=this.curves[0].getPoint(0),t=this.curves[this.curves.length-1].getPoint(1);if(!e.equals(t)){let n=e.isVector2===!0?"LineCurve":"LineCurve3";this.curves.push(new U0[n](t,e))}return this}getPoint(e,t){let n=e*this.getLength(),i=this.getCurveLengths(),s=0;for(;s<i.length;){if(i[s]>=n){let a=i[s]-n,o=this.curves[s],l=o.getLength(),c=l===0?0:1-a/l;return o.getPointAt(c,t)}s++}return null}getLength(){let e=this.getCurveLengths();return e[e.length-1]}updateArcLengths(){this.needsUpdate=!0,this.cacheLengths=null,this.getCurveLengths()}getCurveLengths(){if(this.cacheLengths&&this.cacheLengths.length===this.curves.length)return this.cacheLengths;let e=[],t=0;for(let n=0,i=this.curves.length;n<i;n++)t+=this.curves[n].getLength(),e.push(t);return this.cacheLengths=e,e}getSpacedPoints(e=40){let t=[];for(let n=0;n<=e;n++)t.push(this.getPoint(n/e));return this.autoClose&&t.push(t[0]),t}getPoints(e=12){let t=[],n;for(let i=0,s=this.curves;i<s.length;i++){let a=s[i],o=a.isEllipseCurve?2*e:a.isLineCurve||a.isLineCurve3?1:a.isSplineCurve?e*a.points.length:e,l=a.getPoints(o);for(let c=0;c<l.length;c++){let h=l[c];n&&n.equals(h)||(t.push(h),n=h)}}return this.autoClose&&t.length>1&&!t[t.length-1].equals(t[0])&&t.push(t[0]),t}copy(e){super.copy(e),this.curves=[];for(let t=0,n=e.curves.length;t<n;t++){let i=e.curves[t];this.curves.push(i.clone())}return this.autoClose=e.autoClose,this}toJSON(){let e=super.toJSON();e.autoClose=this.autoClose,e.curves=[];for(let t=0,n=this.curves.length;t<n;t++){let i=this.curves[t];e.curves.push(i.toJSON())}return e}fromJSON(e){super.fromJSON(e),this.autoClose=e.autoClose,this.curves=[];for(let t=0,n=e.curves.length;t<n;t++){let i=e.curves[t];this.curves.push(new U0[i.type]().fromJSON(i))}return this}},lr=class extends Va{constructor(e){super(),this.type="Path",this.currentPoint=new ne,e&&this.setFromPoints(e)}setFromPoints(e){this.moveTo(e[0].x,e[0].y);for(let t=1,n=e.length;t<n;t++)this.lineTo(e[t].x,e[t].y);return this}moveTo(e,t){return this.currentPoint.set(e,t),this}lineTo(e,t){let n=new C0(this.currentPoint.clone(),new ne(e,t));return this.curves.push(n),this.currentPoint.set(e,t),this}quadraticCurveTo(e,t,n,i){let s=new P0(this.currentPoint.clone(),new ne(e,t),new ne(n,i));return this.curves.push(s),this.currentPoint.set(n,i),this}bezierCurveTo(e,t,n,i,s,a){let o=new R0(this.currentPoint.clone(),new ne(e,t),new ne(n,i),new ne(s,a));return this.curves.push(o),this.currentPoint.set(s,a),this}splineThru(e){let t=[this.currentPoint.clone()].concat(e),n=new L0(t);return this.curves.push(n),this.currentPoint.copy(e[e.length-1]),this}arc(e,t,n,i,s,a){let o=this.currentPoint.x,l=this.currentPoint.y;return this.absarc(e+o,t+l,n,i,s,a),this}absarc(e,t,n,i,s,a){return this.absellipse(e,t,n,n,i,s,a),this}ellipse(e,t,n,i,s,a,o,l){let c=this.currentPoint.x,h=this.currentPoint.y;return this.absellipse(e+c,t+h,n,i,s,a,o,l),this}absellipse(e,t,n,i,s,a,o,l){let c=new or(e,t,n,i,s,a,o,l);if(this.curves.length>0){let d=c.getPoint(0);d.equals(this.currentPoint)||this.lineTo(d.x,d.y)}this.curves.push(c);let h=c.getPoint(1);return this.currentPoint.copy(h),this}copy(e){return super.copy(e),this.currentPoint.copy(e.currentPoint),this}toJSON(){let e=super.toJSON();return e.currentPoint=this.currentPoint.toArray(),e}fromJSON(e){return super.fromJSON(e),this.currentPoint.fromArray(e.currentPoint),this}},D0=class r extends Ze{constructor(e=[new ne(0,-.5),new ne(.5,0),new ne(0,.5)],t=12,n=0,i=2*Math.PI){super(),this.type="LatheGeometry",this.parameters={points:e,segments:t,phiStart:n,phiLength:i},t=Math.floor(t),i=ot(i,0,2*Math.PI);let s=[],a=[],o=[],l=[],c=[],h=1/t,d=new w,u=new ne,p=new w,f=new w,y=new w,_=0,m=0;for(let g=0;g<=e.length-1;g++)switch(g){case 0:_=e[g+1].x-e[g].x,m=e[g+1].y-e[g].y,p.x=1*m,p.y=-_,p.z=0*m,y.copy(p),p.normalize(),l.push(p.x,p.y,p.z);break;case e.length-1:l.push(y.x,y.y,y.z);break;default:_=e[g+1].x-e[g].x,m=e[g+1].y-e[g].y,p.x=1*m,p.y=-_,p.z=0*m,f.copy(p),p.x+=y.x,p.y+=y.y,p.z+=y.z,p.normalize(),l.push(p.x,p.y,p.z),y.copy(f)}for(let g=0;g<=t;g++){let v=n+g*h*i,x=Math.sin(v),T=Math.cos(v);for(let E=0;E<=e.length-1;E++){d.x=e[E].x*x,d.y=e[E].y,d.z=e[E].x*T,a.push(d.x,d.y,d.z),u.x=g/t,u.y=E/(e.length-1),o.push(u.x,u.y);let C=l[3*E+0]*x,F=l[3*E+1],N=l[3*E+0]*T;c.push(C,F,N)}}for(let g=0;g<t;g++)for(let v=0;v<e.length-1;v++){let x=v+g*e.length,T=x,E=x+e.length,C=x+e.length+1,F=x+1;s.push(T,E,F),s.push(C,F,E)}this.setIndex(s),this.setAttribute("position",new ye(a,3)),this.setAttribute("uv",new ye(o,2)),this.setAttribute("normal",new ye(c,3))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.points,e.segments,e.phiStart,e.phiLength)}},Ga=class r extends D0{constructor(e=1,t=1,n=4,i=8){let s=new lr;s.absarc(0,-t/2,e,1.5*Math.PI,0),s.absarc(0,t/2,e,0,.5*Math.PI),super(s.getPoints(n),i),this.type="CapsuleGeometry",this.parameters={radius:e,length:t,capSegments:n,radialSegments:i}}static fromJSON(e){return new r(e.radius,e.length,e.capSegments,e.radialSegments)}},cr=class r extends Ze{constructor(e=1,t=32,n=0,i=2*Math.PI){super(),this.type="CircleGeometry",this.parameters={radius:e,segments:t,thetaStart:n,thetaLength:i},t=Math.max(3,t);let s=[],a=[],o=[],l=[],c=new w,h=new ne;a.push(0,0,0),o.push(0,0,1),l.push(.5,.5);for(let d=0,u=3;d<=t;d++,u+=3){let p=n+d/t*i;c.x=e*Math.cos(p),c.y=e*Math.sin(p),a.push(c.x,c.y,c.z),o.push(0,0,1),h.x=(a[u]/e+1)/2,h.y=(a[u+1]/e+1)/2,l.push(h.x,h.y)}for(let d=1;d<=t;d++)s.push(d,d+1,0);this.setIndex(s),this.setAttribute("position",new ye(a,3)),this.setAttribute("normal",new ye(o,3)),this.setAttribute("uv",new ye(l,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.radius,e.segments,e.thetaStart,e.thetaLength)}},N0=class r extends Ze{constructor(e=1,t=1,n=1,i=32,s=1,a=!1,o=0,l=2*Math.PI){super(),this.type="CylinderGeometry",this.parameters={radiusTop:e,radiusBottom:t,height:n,radialSegments:i,heightSegments:s,openEnded:a,thetaStart:o,thetaLength:l};let c=this;i=Math.floor(i),s=Math.floor(s);let h=[],d=[],u=[],p=[],f=0,y=[],_=n/2,m=0;function g(v){let x=f,T=new ne,E=new w,C=0,F=v===!0?e:t,N=v===!0?1:-1;for(let W=1;W<=i;W++)d.push(0,_*N,0),u.push(0,N,0),p.push(.5,.5),f++;let k=f;for(let W=0;W<=i;W++){let z=W/i*l+o,j=Math.cos(z),H=Math.sin(z);E.x=F*H,E.y=_*N,E.z=F*j,d.push(E.x,E.y,E.z),u.push(0,N,0),T.x=.5*j+.5,T.y=.5*H*N+.5,p.push(T.x,T.y),f++}for(let W=0;W<i;W++){let z=x+W,j=k+W;v===!0?h.push(j,j+1,z):h.push(j+1,j,z),C+=3}c.addGroup(m,C,v===!0?1:2),m+=C}(function(){let v=new w,x=new w,T=0,E=(t-e)/n;for(let C=0;C<=s;C++){let F=[],N=C/s,k=N*(t-e)+e;for(let W=0;W<=i;W++){let z=W/i,j=z*l+o,H=Math.sin(j),q=Math.cos(j);x.x=k*H,x.y=-N*n+_,x.z=k*q,d.push(x.x,x.y,x.z),v.set(H,E,q).normalize(),u.push(v.x,v.y,v.z),p.push(z,1-N),F.push(f++)}y.push(F)}for(let C=0;C<i;C++)for(let F=0;F<s;F++){let N=y[F][C],k=y[F+1][C],W=y[F+1][C+1],z=y[F][C+1];e>0&&(h.push(N,k,z),T+=3),t>0&&(h.push(k,W,z),T+=3)}c.addGroup(m,T,0),m+=T})(),a===!1&&(e>0&&g(!0),t>0&&g(!1)),this.setIndex(h),this.setAttribute("position",new ye(d,3)),this.setAttribute("normal",new ye(u,3)),this.setAttribute("uv",new ye(p,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.radiusTop,e.radiusBottom,e.height,e.radialSegments,e.heightSegments,e.openEnded,e.thetaStart,e.thetaLength)}},Wa=class r extends N0{constructor(e=1,t=1,n=32,i=1,s=!1,a=0,o=2*Math.PI){super(0,e,t,n,i,s,a,o),this.type="ConeGeometry",this.parameters={radius:e,height:t,radialSegments:n,heightSegments:i,openEnded:s,thetaStart:a,thetaLength:o}}static fromJSON(e){return new r(e.radius,e.height,e.radialSegments,e.heightSegments,e.openEnded,e.thetaStart,e.thetaLength)}},Jn=class r extends Ze{constructor(e=[],t=[],n=1,i=0){super(),this.type="PolyhedronGeometry",this.parameters={vertices:e,indices:t,radius:n,detail:i};let s=[],a=[];function o(u,p,f,y){let _=y+1,m=[];for(let g=0;g<=_;g++){m[g]=[];let v=u.clone().lerp(f,g/_),x=p.clone().lerp(f,g/_),T=_-g;for(let E=0;E<=T;E++)m[g][E]=E===0&&g===_?v:v.clone().lerp(x,E/T)}for(let g=0;g<_;g++)for(let v=0;v<2*(_-g)-1;v++){let x=Math.floor(v/2);v%2==0?(l(m[g][x+1]),l(m[g+1][x]),l(m[g][x])):(l(m[g][x+1]),l(m[g+1][x+1]),l(m[g+1][x]))}}function l(u){s.push(u.x,u.y,u.z)}function c(u,p){let f=3*u;p.x=e[f+0],p.y=e[f+1],p.z=e[f+2]}function h(u,p,f,y){y<0&&u.x===1&&(a[p]=u.x-1),f.x===0&&f.z===0&&(a[p]=y/2/Math.PI+.5)}function d(u){return Math.atan2(u.z,-u.x)}(function(u){let p=new w,f=new w,y=new w;for(let _=0;_<t.length;_+=3)c(t[_+0],p),c(t[_+1],f),c(t[_+2],y),o(p,f,y,u)})(i),function(u){let p=new w;for(let f=0;f<s.length;f+=3)p.x=s[f+0],p.y=s[f+1],p.z=s[f+2],p.normalize().multiplyScalar(u),s[f+0]=p.x,s[f+1]=p.y,s[f+2]=p.z}(n),function(){let u=new w;for(let f=0;f<s.length;f+=3){u.x=s[f+0],u.y=s[f+1],u.z=s[f+2];let y=d(u)/2/Math.PI+.5,_=(p=u,Math.atan2(-p.y,Math.sqrt(p.x*p.x+p.z*p.z))/Math.PI+.5);a.push(y,1-_)}var p;(function(){let f=new w,y=new w,_=new w,m=new w,g=new ne,v=new ne,x=new ne;for(let T=0,E=0;T<s.length;T+=9,E+=6){f.set(s[T+0],s[T+1],s[T+2]),y.set(s[T+3],s[T+4],s[T+5]),_.set(s[T+6],s[T+7],s[T+8]),g.set(a[E+0],a[E+1]),v.set(a[E+2],a[E+3]),x.set(a[E+4],a[E+5]),m.copy(f).add(y).add(_).divideScalar(3);let C=d(m);h(g,E+0,f,C),h(v,E+2,y,C),h(x,E+4,_,C)}})(),function(){for(let f=0;f<a.length;f+=6){let y=a[f+0],_=a[f+2],m=a[f+4],g=Math.max(y,_,m),v=Math.min(y,_,m);g>.9&&v<.1&&(y<.2&&(a[f+0]+=1),_<.2&&(a[f+2]+=1),m<.2&&(a[f+4]+=1))}}()}(),this.setAttribute("position",new ye(s,3)),this.setAttribute("normal",new ye(s.slice(),3)),this.setAttribute("uv",new ye(a,2)),i===0?this.computeVertexNormals():this.normalizeNormals()}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.vertices,e.indices,e.radius,e.details)}},Xa=class r extends Jn{constructor(e=1,t=0){let n=(1+Math.sqrt(5))/2,i=1/n;super([-1,-1,-1,-1,-1,1,-1,1,-1,-1,1,1,1,-1,-1,1,-1,1,1,1,-1,1,1,1,0,-i,-n,0,-i,n,0,i,-n,0,i,n,-i,-n,0,-i,n,0,i,-n,0,i,n,0,-n,0,-i,n,0,-i,-n,0,i,n,0,i],[3,11,7,3,7,15,3,15,13,7,19,17,7,17,6,7,6,15,17,4,8,17,8,10,17,10,6,8,0,16,8,16,2,8,2,10,0,12,1,0,1,18,0,18,16,6,10,2,6,2,13,6,13,15,2,16,18,2,18,3,2,3,13,18,1,9,18,9,11,18,11,3,4,14,12,4,12,0,4,0,8,11,9,5,11,5,19,11,19,7,19,5,14,19,14,4,19,4,17,1,12,14,1,14,5,1,5,9],e,t),this.type="DodecahedronGeometry",this.parameters={radius:e,detail:t}}static fromJSON(e){return new r(e.radius,e.detail)}},Jr=new w,Kr=new w,Os=new w,$r=new Mn,ja=class extends Ze{constructor(e=null,t=1){if(super(),this.type="EdgesGeometry",this.parameters={geometry:e,thresholdAngle:t},e!==null){let i=Math.pow(10,4),s=Math.cos(o0*t),a=e.getIndex(),o=e.getAttribute("position"),l=a?a.count:o.count,c=[0,0,0],h=["a","b","c"],d=new Array(3),u={},p=[];for(let f=0;f<l;f+=3){a?(c[0]=a.getX(f),c[1]=a.getX(f+1),c[2]=a.getX(f+2)):(c[0]=f,c[1]=f+1,c[2]=f+2);let{a:y,b:_,c:m}=$r;if(y.fromBufferAttribute(o,c[0]),_.fromBufferAttribute(o,c[1]),m.fromBufferAttribute(o,c[2]),$r.getNormal(Os),d[0]=`${Math.round(y.x*i)},${Math.round(y.y*i)},${Math.round(y.z*i)}`,d[1]=`${Math.round(_.x*i)},${Math.round(_.y*i)},${Math.round(_.z*i)}`,d[2]=`${Math.round(m.x*i)},${Math.round(m.y*i)},${Math.round(m.z*i)}`,d[0]!==d[1]&&d[1]!==d[2]&&d[2]!==d[0])for(let g=0;g<3;g++){let v=(g+1)%3,x=d[g],T=d[v],E=$r[h[g]],C=$r[h[v]],F=`${x}_${T}`,N=`${T}_${x}`;N in u&&u[N]?(Os.dot(u[N].normal)<=s&&(p.push(E.x,E.y,E.z),p.push(C.x,C.y,C.z)),u[N]=null):F in u||(u[F]={index0:c[g],index1:c[v],normal:Os.clone()})}}for(let f in u)if(u[f]){let{index0:y,index1:_}=u[f];Jr.fromBufferAttribute(o,y),Kr.fromBufferAttribute(o,_),p.push(Jr.x,Jr.y,Jr.z),p.push(Kr.x,Kr.y,Kr.z)}this.setAttribute("position",new ye(p,3))}}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}},O0=class extends lr{constructor(e){super(e),this.uuid=Di(),this.type="Shape",this.holes=[]}getPointsHoles(e){let t=[];for(let n=0,i=this.holes.length;n<i;n++)t[n]=this.holes[n].getPoints(e);return t}extractPoints(e){return{shape:this.getPoints(e),holes:this.getPointsHoles(e)}}copy(e){super.copy(e),this.holes=[];for(let t=0,n=e.holes.length;t<n;t++){let i=e.holes[t];this.holes.push(i.clone())}return this}toJSON(){let e=super.toJSON();e.uuid=this.uuid,e.holes=[];for(let t=0,n=this.holes.length;t<n;t++){let i=this.holes[t];e.holes.push(i.toJSON())}return e}fromJSON(e){super.fromJSON(e),this.uuid=e.uuid,this.holes=[];for(let t=0,n=e.holes.length;t<n;t++){let i=e.holes[t];this.holes.push(new lr().fromJSON(i))}return this}},ou=function(r,e,t=2){let n=e&&e.length,i=n?e[0]*t:r.length,s=$1(r,0,i,t,!0),a=[];if(!s||s.next===s.prev)return a;let o,l,c,h,d,u,p;if(n&&(s=function(f,y,_,m){let g=[],v,x,T,E,C;for(v=0,x=y.length;v<x;v++)T=y[v]*m,E=v<x-1?y[v+1]*m:f.length,C=$1(f,T,E,m,!1),C===C.next&&(C.steiner=!0),g.push(fu(C));for(g.sort(du),v=0;v<g.length;v++)_=pu(g[v],_);return _}(r,e,s,t)),r.length>80*t){o=c=r[0],l=h=r[1];for(let f=t;f<i;f+=t)d=r[f],u=r[f+1],d<o&&(o=d),u<l&&(l=u),d>c&&(c=d),u>h&&(h=u);p=Math.max(c-o,h-l),p=p!==0?32767/p:0}return hr(s,a,t,o,l,p,0),a};function $1(r,e,t,n,i){let s,a;if(i===function(o,l,c,h){let d=0;for(let u=l,p=c-h;u<c;u+=h)d+=(o[p]-o[u])*(o[u+1]+o[p+1]),p=u;return d}(r,e,t,n)>0)for(s=e;s<t;s+=n)a=Q1(s,r[s],r[s+1],a);else for(s=t-n;s>=e;s-=n)a=Q1(s,r[s],r[s+1],a);return a&&W0(a,a.next)&&(dr(a),a=a.next),a}function Kn(r,e){if(!r)return r;e||(e=r);let t,n=r;do if(t=!1,n.steiner||!W0(n,n.next)&&Ye(n.prev,n,n.next)!==0)n=n.next;else{if(dr(n),n=e=n.prev,n===n.next)break;t=!0}while(t||n!==e);return e}function hr(r,e,t,n,i,s,a){if(!r)return;!a&&s&&function(h,d,u,p){let f=h;do f.z===0&&(f.z=qa(f.x,f.y,d,u,p)),f.prevZ=f.prev,f.nextZ=f.next,f=f.next;while(f!==h);f.prevZ.nextZ=null,f.prevZ=null,function(y){let _,m,g,v,x,T,E,C,F=1;do{for(m=y,y=null,x=null,T=0;m;){for(T++,g=m,E=0,_=0;_<F&&(E++,g=g.nextZ,g);_++);for(C=F;E>0||C>0&&g;)E!==0&&(C===0||!g||m.z<=g.z)?(v=m,m=m.nextZ,E--):(v=g,g=g.nextZ,C--),x?x.nextZ=v:y=v,v.prevZ=x,x=v;m=g}x.nextZ=null,F*=2}while(T>1)}(f)}(r,n,i,s);let o,l,c=r;for(;r.prev!==r.next;)if(o=r.prev,l=r.next,s?cu(r,n,i,s):lu(r))e.push(o.i/t|0),e.push(r.i/t|0),e.push(l.i/t|0),dr(r),r=l.next,c=l.next;else if((r=l)===c){a?a===1?hr(r=hu(Kn(r),e,t),e,t,n,i,s,2):a===2&&uu(r,e,t,n,i,s):hr(Kn(r),e,t,n,i,s,1);break}}function lu(r){let e=r.prev,t=r,n=r.next;if(Ye(e,t,n)>=0)return!1;let i=e.x,s=t.x,a=n.x,o=e.y,l=t.y,c=n.y,h=i<s?i<a?i:a:s<a?s:a,d=o<l?o<c?o:c:l<c?l:c,u=i>s?i>a?i:a:s>a?s:a,p=o>l?o>c?o:c:l>c?l:c,f=n.next;for(;f!==e;){if(f.x>=h&&f.x<=u&&f.y>=d&&f.y<=p&&Mi(i,o,s,l,a,c,f.x,f.y)&&Ye(f.prev,f,f.next)>=0)return!1;f=f.next}return!0}function cu(r,e,t,n){let i=r.prev,s=r,a=r.next;if(Ye(i,s,a)>=0)return!1;let o=i.x,l=s.x,c=a.x,h=i.y,d=s.y,u=a.y,p=o<l?o<c?o:c:l<c?l:c,f=h<d?h<u?h:u:d<u?d:u,y=o>l?o>c?o:c:l>c?l:c,_=h>d?h>u?h:u:d>u?d:u,m=qa(p,f,e,t,n),g=qa(y,_,e,t,n),v=r.prevZ,x=r.nextZ;for(;v&&v.z>=m&&x&&x.z<=g;){if(v.x>=p&&v.x<=y&&v.y>=f&&v.y<=_&&v!==i&&v!==a&&Mi(o,h,l,d,c,u,v.x,v.y)&&Ye(v.prev,v,v.next)>=0||(v=v.prevZ,x.x>=p&&x.x<=y&&x.y>=f&&x.y<=_&&x!==i&&x!==a&&Mi(o,h,l,d,c,u,x.x,x.y)&&Ye(x.prev,x,x.next)>=0))return!1;x=x.nextZ}for(;v&&v.z>=m;){if(v.x>=p&&v.x<=y&&v.y>=f&&v.y<=_&&v!==i&&v!==a&&Mi(o,h,l,d,c,u,v.x,v.y)&&Ye(v.prev,v,v.next)>=0)return!1;v=v.prevZ}for(;x&&x.z<=g;){if(x.x>=p&&x.x<=y&&x.y>=f&&x.y<=_&&x!==i&&x!==a&&Mi(o,h,l,d,c,u,x.x,x.y)&&Ye(x.prev,x,x.next)>=0)return!1;x=x.nextZ}return!0}function hu(r,e,t){let n=r;do{let i=n.prev,s=n.next.next;!W0(i,s)&&Tl(i,n,n.next,s)&&ur(i,s)&&ur(s,i)&&(e.push(i.i/t|0),e.push(n.i/t|0),e.push(s.i/t|0),dr(n),dr(n.next),n=r=s),n=n.next}while(n!==r);return Kn(n)}function uu(r,e,t,n,i,s){let a=r;do{let o=a.next.next;for(;o!==a.prev;){if(a.i!==o.i&&gu(a,o)){let l=El(a,o);return a=Kn(a,a.next),l=Kn(l,l.next),hr(a,e,t,n,i,s,0),void hr(l,e,t,n,i,s,0)}o=o.next}a=a.next}while(a!==r)}function du(r,e){return r.x-e.x}function pu(r,e){let t=function(i,s){let a,o=s,l=-1/0,c=i.x,h=i.y;do{if(h<=o.y&&h>=o.next.y&&o.next.y!==o.y){let _=o.x+(h-o.y)*(o.next.x-o.x)/(o.next.y-o.y);if(_<=c&&_>l&&(l=_,a=o.x<o.next.x?o:o.next,_===c))return a}o=o.next}while(o!==s);if(!a)return null;let d=a,u=a.x,p=a.y,f,y=1/0;o=a;do c>=o.x&&o.x>=u&&c!==o.x&&Mi(h<p?c:l,h,u,p,h<p?l:c,h,o.x,o.y)&&(f=Math.abs(h-o.y)/(c-o.x),ur(o,i)&&(f<y||f===y&&(o.x>a.x||o.x===a.x&&mu(a,o)))&&(a=o,y=f)),o=o.next;while(o!==d);return a}(r,e);if(!t)return e;let n=El(t,r);return Kn(n,n.next),Kn(t,t.next)}function mu(r,e){return Ye(r.prev,r,e.prev)<0&&Ye(e.next,r,r.next)<0}function qa(r,e,t,n,i){return(r=1431655765&((r=858993459&((r=252645135&((r=16711935&((r=(r-t)*i|0)|r<<8))|r<<4))|r<<2))|r<<1))|(e=1431655765&((e=858993459&((e=252645135&((e=16711935&((e=(e-n)*i|0)|e<<8))|e<<4))|e<<2))|e<<1))<<1}function fu(r){let e=r,t=r;do(e.x<t.x||e.x===t.x&&e.y<t.y)&&(t=e),e=e.next;while(e!==r);return t}function Mi(r,e,t,n,i,s,a,o){return(i-a)*(e-o)>=(r-a)*(s-o)&&(r-a)*(n-o)>=(t-a)*(e-o)&&(t-a)*(s-o)>=(i-a)*(n-o)}function gu(r,e){return r.next.i!==e.i&&r.prev.i!==e.i&&!function(t,n){let i=t;do{if(i.i!==t.i&&i.next.i!==t.i&&i.i!==n.i&&i.next.i!==n.i&&Tl(i,i.next,t,n))return!0;i=i.next}while(i!==t);return!1}(r,e)&&(ur(r,e)&&ur(e,r)&&function(t,n){let i=t,s=!1,a=(t.x+n.x)/2,o=(t.y+n.y)/2;do i.y>o!=i.next.y>o&&i.next.y!==i.y&&a<(i.next.x-i.x)*(o-i.y)/(i.next.y-i.y)+i.x&&(s=!s),i=i.next;while(i!==t);return s}(r,e)&&(Ye(r.prev,r,e.prev)||Ye(r,e.prev,e))||W0(r,e)&&Ye(r.prev,r,r.next)>0&&Ye(e.prev,e,e.next)>0)}function Ye(r,e,t){return(e.y-r.y)*(t.x-e.x)-(e.x-r.x)*(t.y-e.y)}function W0(r,e){return r.x===e.x&&r.y===e.y}function Tl(r,e,t,n){let i=e0(Ye(r,e,t)),s=e0(Ye(r,e,n)),a=e0(Ye(t,n,r)),o=e0(Ye(t,n,e));return i!==s&&a!==o||!(i!==0||!Qr(r,t,e))||!(s!==0||!Qr(r,n,e))||!(a!==0||!Qr(t,r,n))||!(o!==0||!Qr(t,e,n))}function Qr(r,e,t){return e.x<=Math.max(r.x,t.x)&&e.x>=Math.min(r.x,t.x)&&e.y<=Math.max(r.y,t.y)&&e.y>=Math.min(r.y,t.y)}function e0(r){return r>0?1:r<0?-1:0}function ur(r,e){return Ye(r.prev,r,r.next)<0?Ye(r,e,r.next)>=0&&Ye(r,r.prev,e)>=0:Ye(r,e,r.prev)<0||Ye(r,r.next,e)<0}function El(r,e){let t=new Ya(r.i,r.x,r.y),n=new Ya(e.i,e.x,e.y),i=r.next,s=e.prev;return r.next=e,e.prev=r,t.next=i,i.prev=t,n.next=t,t.prev=n,s.next=n,n.prev=s,n}function Q1(r,e,t,n){let i=new Ya(r,e,t);return n?(i.next=n.next,i.prev=n,n.next.prev=i,n.next=i):(i.prev=i,i.next=i),i}function dr(r){r.next.prev=r.prev,r.prev.next=r.next,r.prevZ&&(r.prevZ.nextZ=r.nextZ),r.nextZ&&(r.nextZ.prevZ=r.prevZ)}function Ya(r,e,t){this.i=r,this.x=e,this.y=t,this.prev=null,this.next=null,this.z=0,this.prevZ=null,this.nextZ=null,this.steiner=!1}var wn=class r{static area(e){let t=e.length,n=0;for(let i=t-1,s=0;s<t;i=s++)n+=e[i].x*e[s].y-e[s].x*e[i].y;return .5*n}static isClockWise(e){return r.area(e)<0}static triangulateShape(e,t){let n=[],i=[],s=[];el(e),tl(n,e);let a=e.length;t.forEach(el);for(let l=0;l<t.length;l++)i.push(a),a+=t[l].length,tl(n,t[l]);let o=ou(n,i);for(let l=0;l<o.length;l+=3)s.push(o.slice(l,l+3));return s}};function el(r){let e=r.length;e>2&&r[e-1].equals(r[0])&&r.pop()}function tl(r,e){for(let t=0;t<e.length;t++)r.push(e[t].x),r.push(e[t].y)}var Za=class r extends Ze{constructor(e=new O0([new ne(.5,.5),new ne(-.5,.5),new ne(-.5,-.5),new ne(.5,-.5)]),t={}){super(),this.type="ExtrudeGeometry",this.parameters={shapes:e,options:t},e=Array.isArray(e)?e:[e];let n=this,i=[],s=[];for(let o=0,l=e.length;o<l;o++)a(e[o]);function a(o){let l=[],c=t.curveSegments!==void 0?t.curveSegments:12,h=t.steps!==void 0?t.steps:1,d=t.depth!==void 0?t.depth:1,u=t.bevelEnabled===void 0||t.bevelEnabled,p=t.bevelThickness!==void 0?t.bevelThickness:.2,f=t.bevelSize!==void 0?t.bevelSize:p-.1,y=t.bevelOffset!==void 0?t.bevelOffset:0,_=t.bevelSegments!==void 0?t.bevelSegments:3,m=t.extrudePath,g=t.UVGenerator!==void 0?t.UVGenerator:vu,v,x,T,E,C,F=!1;m&&(v=m.getSpacedPoints(h),F=!0,u=!1,x=m.computeFrenetFrames(h,!1),T=new w,E=new w,C=new w),u||(_=0,p=0,f=0,y=0);let N=o.extractPoints(c),k=N.shape,W=N.holes;if(!wn.isClockWise(k)){k=k.reverse();for(let A=0,P=W.length;A<P;A++){let M=W[A];wn.isClockWise(M)&&(W[A]=M.reverse())}}let z=wn.triangulateShape(k,W),j=k;for(let A=0,P=W.length;A<P;A++){let M=W[A];k=k.concat(M)}function H(A,P,M){return P||console.error("THREE.ExtrudeGeometry: vec does not exist"),A.clone().addScaledVector(P,M)}let q=k.length,K=z.length;function re(A,P,M){let L,I,Y,O=A.x-P.x,Z=A.y-P.y,ee=M.x-A.x,J=M.y-A.y,le=O*O+Z*Z,ue=O*J-Z*ee;if(Math.abs(ue)>Number.EPSILON){let pe=Math.sqrt(le),Se=Math.sqrt(ee*ee+J*J),Ie=P.x-Z/pe,Pe=P.y+O/pe,ve=((M.x-J/Se-Ie)*J-(M.y+ee/Se-Pe)*ee)/(O*J-Z*ee);L=Ie+O*ve-A.x,I=Pe+Z*ve-A.y;let De=L*L+I*I;if(De<=2)return new ne(L,I);Y=Math.sqrt(De/2)}else{let pe=!1;O>Number.EPSILON?ee>Number.EPSILON&&(pe=!0):O<-Number.EPSILON?ee<-Number.EPSILON&&(pe=!0):Math.sign(Z)===Math.sign(J)&&(pe=!0),pe?(L=-Z,I=O,Y=Math.sqrt(le)):(L=O,I=Z,Y=Math.sqrt(le/2))}return new ne(L/Y,I/Y)}let se=[];for(let A=0,P=j.length,M=P-1,L=A+1;A<P;A++,M++,L++)M===P&&(M=0),L===P&&(L=0),se[A]=re(j[A],j[M],j[L]);let oe=[],ge,Q=se.concat();for(let A=0,P=W.length;A<P;A++){let M=W[A];ge=[];for(let L=0,I=M.length,Y=I-1,O=L+1;L<I;L++,Y++,O++)Y===I&&(Y=0),O===I&&(O=0),ge[L]=re(M[L],M[Y],M[O]);oe.push(ge),Q=Q.concat(ge)}for(let A=0;A<_;A++){let P=A/_,M=p*Math.cos(P*Math.PI/2),L=f*Math.sin(P*Math.PI/2)+y;for(let I=0,Y=j.length;I<Y;I++){let O=H(j[I],se[I],L);ce(O.x,O.y,-M)}for(let I=0,Y=W.length;I<Y;I++){let O=W[I];ge=oe[I];for(let Z=0,ee=O.length;Z<ee;Z++){let J=H(O[Z],ge[Z],L);ce(J.x,J.y,-M)}}}let te=f+y;for(let A=0;A<q;A++){let P=u?H(k[A],Q[A],te):k[A];F?(E.copy(x.normals[0]).multiplyScalar(P.x),T.copy(x.binormals[0]).multiplyScalar(P.y),C.copy(v[0]).add(E).add(T),ce(C.x,C.y,C.z)):ce(P.x,P.y,0)}for(let A=1;A<=h;A++)for(let P=0;P<q;P++){let M=u?H(k[P],Q[P],te):k[P];F?(E.copy(x.normals[A]).multiplyScalar(M.x),T.copy(x.binormals[A]).multiplyScalar(M.y),C.copy(v[A]).add(E).add(T),ce(C.x,C.y,C.z)):ce(M.x,M.y,d/h*A)}for(let A=_-1;A>=0;A--){let P=A/_,M=p*Math.cos(P*Math.PI/2),L=f*Math.sin(P*Math.PI/2)+y;for(let I=0,Y=j.length;I<Y;I++){let O=H(j[I],se[I],L);ce(O.x,O.y,d+M)}for(let I=0,Y=W.length;I<Y;I++){let O=W[I];ge=oe[I];for(let Z=0,ee=O.length;Z<ee;Z++){let J=H(O[Z],ge[Z],L);F?ce(J.x,J.y+v[h-1].y,v[h-1].x+M):ce(J.x,J.y,d+M)}}}function de(A,P){let M=A.length;for(;--M>=0;){let L=M,I=M-1;I<0&&(I=A.length-1);for(let Y=0,O=h+2*_;Y<O;Y++){let Z=q*Y,ee=q*(Y+1);b(P+L+Z,P+I+Z,P+I+ee,P+L+ee)}}}function ce(A,P,M){l.push(A),l.push(P),l.push(M)}function R(A,P,M){D(A),D(P),D(M);let L=i.length/3,I=g.generateTopUV(n,i,L-3,L-2,L-1);V(I[0]),V(I[1]),V(I[2])}function b(A,P,M,L){D(A),D(P),D(L),D(P),D(M),D(L);let I=i.length/3,Y=g.generateSideWallUV(n,i,I-6,I-3,I-2,I-1);V(Y[0]),V(Y[1]),V(Y[3]),V(Y[1]),V(Y[2]),V(Y[3])}function D(A){i.push(l[3*A+0]),i.push(l[3*A+1]),i.push(l[3*A+2])}function V(A){s.push(A.x),s.push(A.y)}(function(){let A=i.length/3;if(u){let P=0,M=q*P;for(let L=0;L<K;L++){let I=z[L];R(I[2]+M,I[1]+M,I[0]+M)}P=h+2*_,M=q*P;for(let L=0;L<K;L++){let I=z[L];R(I[0]+M,I[1]+M,I[2]+M)}}else{for(let P=0;P<K;P++){let M=z[P];R(M[2],M[1],M[0])}for(let P=0;P<K;P++){let M=z[P];R(M[0]+q*h,M[1]+q*h,M[2]+q*h)}}n.addGroup(A,i.length/3-A,0)})(),function(){let A=i.length/3,P=0;de(j,P),P+=j.length;for(let M=0,L=W.length;M<L;M++){let I=W[M];de(I,P),P+=I.length}n.addGroup(A,i.length/3-A,1)}()}this.setAttribute("position",new ye(i,3)),this.setAttribute("uv",new ye(s,2)),this.computeVertexNormals()}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}toJSON(){let e=super.toJSON();return function(t,n,i){if(i.shapes=[],Array.isArray(t))for(let s=0,a=t.length;s<a;s++){let o=t[s];i.shapes.push(o.uuid)}else i.shapes.push(t.uuid);return i.options=Object.assign({},n),n.extrudePath!==void 0&&(i.options.extrudePath=n.extrudePath.toJSON()),i}(this.parameters.shapes,this.parameters.options,e)}static fromJSON(e,t){let n=[];for(let s=0,a=e.shapes.length;s<a;s++){let o=t[e.shapes[s]];n.push(o)}let i=e.options.extrudePath;return i!==void 0&&(e.options.extrudePath=new U0[i.type]().fromJSON(i)),new r(n,e.options)}},vu={generateTopUV:function(r,e,t,n,i){let s=e[3*t],a=e[3*t+1],o=e[3*n],l=e[3*n+1],c=e[3*i],h=e[3*i+1];return[new ne(s,a),new ne(o,l),new ne(c,h)]},generateSideWallUV:function(r,e,t,n,i,s){let a=e[3*t],o=e[3*t+1],l=e[3*t+2],c=e[3*n],h=e[3*n+1],d=e[3*n+2],u=e[3*i],p=e[3*i+1],f=e[3*i+2],y=e[3*s],_=e[3*s+1],m=e[3*s+2];return Math.abs(o-h)<Math.abs(a-c)?[new ne(a,1-l),new ne(c,1-d),new ne(u,1-f),new ne(y,1-m)]:[new ne(o,1-l),new ne(h,1-d),new ne(p,1-f),new ne(_,1-m)]}},Ja=class r extends Jn{constructor(e=1,t=0){let n=(1+Math.sqrt(5))/2;super([-1,n,0,1,n,0,-1,-n,0,1,-n,0,0,-1,n,0,1,n,0,-1,-n,0,1,-n,n,0,-1,n,0,1,-n,0,-1,-n,0,1],[0,11,5,0,5,1,0,1,7,0,7,10,0,10,11,1,5,9,5,11,4,11,10,2,10,7,6,7,1,8,3,9,4,3,4,2,3,2,6,3,6,8,3,8,9,4,9,5,2,4,11,6,2,10,8,6,7,9,8,1],e,t),this.type="IcosahedronGeometry",this.parameters={radius:e,detail:t}}static fromJSON(e){return new r(e.radius,e.detail)}},Ka=class r extends Jn{constructor(e=1,t=0){super([1,0,0,-1,0,0,0,1,0,0,-1,0,0,0,1,0,0,-1],[0,2,4,0,4,3,0,3,5,0,5,2,1,2,5,1,5,3,1,3,4,1,4,2],e,t),this.type="OctahedronGeometry",this.parameters={radius:e,detail:t}}static fromJSON(e){return new r(e.radius,e.detail)}},$a=class r extends Ze{constructor(e=.5,t=1,n=32,i=1,s=0,a=2*Math.PI){super(),this.type="RingGeometry",this.parameters={innerRadius:e,outerRadius:t,thetaSegments:n,phiSegments:i,thetaStart:s,thetaLength:a},n=Math.max(3,n);let o=[],l=[],c=[],h=[],d=e,u=(t-e)/(i=Math.max(1,i)),p=new w,f=new ne;for(let y=0;y<=i;y++){for(let _=0;_<=n;_++){let m=s+_/n*a;p.x=d*Math.cos(m),p.y=d*Math.sin(m),l.push(p.x,p.y,p.z),c.push(0,0,1),f.x=(p.x/t+1)/2,f.y=(p.y/t+1)/2,h.push(f.x,f.y)}d+=u}for(let y=0;y<i;y++){let _=y*(n+1);for(let m=0;m<n;m++){let g=m+_,v=g,x=g+n+1,T=g+n+2,E=g+1;o.push(v,x,E),o.push(x,T,E)}}this.setIndex(o),this.setAttribute("position",new ye(l,3)),this.setAttribute("normal",new ye(c,3)),this.setAttribute("uv",new ye(h,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.innerRadius,e.outerRadius,e.thetaSegments,e.phiSegments,e.thetaStart,e.thetaLength)}},Qa=class r extends Ze{constructor(e=new O0([new ne(0,.5),new ne(-.5,-.5),new ne(.5,-.5)]),t=12){super(),this.type="ShapeGeometry",this.parameters={shapes:e,curveSegments:t};let n=[],i=[],s=[],a=[],o=0,l=0;if(Array.isArray(e)===!1)c(e);else for(let h=0;h<e.length;h++)c(e[h]),this.addGroup(o,l,h),o+=l,l=0;function c(h){let d=i.length/3,u=h.extractPoints(t),p=u.shape,f=u.holes;wn.isClockWise(p)===!1&&(p=p.reverse());for(let _=0,m=f.length;_<m;_++){let g=f[_];wn.isClockWise(g)===!0&&(f[_]=g.reverse())}let y=wn.triangulateShape(p,f);for(let _=0,m=f.length;_<m;_++){let g=f[_];p=p.concat(g)}for(let _=0,m=p.length;_<m;_++){let g=p[_];i.push(g.x,g.y,0),s.push(0,0,1),a.push(g.x,g.y)}for(let _=0,m=y.length;_<m;_++){let g=y[_],v=g[0]+d,x=g[1]+d,T=g[2]+d;n.push(v,x,T),l+=3}}this.setIndex(n),this.setAttribute("position",new ye(i,3)),this.setAttribute("normal",new ye(s,3)),this.setAttribute("uv",new ye(a,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}toJSON(){let e=super.toJSON();return function(t,n){if(n.shapes=[],Array.isArray(t))for(let i=0,s=t.length;i<s;i++){let a=t[i];n.shapes.push(a.uuid)}else n.shapes.push(t.uuid);return n}(this.parameters.shapes,e)}static fromJSON(e,t){let n=[];for(let i=0,s=e.shapes.length;i<s;i++){let a=t[e.shapes[i]];n.push(a)}return new r(n,e.curveSegments)}},eo=class r extends Ze{constructor(e=1,t=32,n=16,i=0,s=2*Math.PI,a=0,o=Math.PI){super(),this.type="SphereGeometry",this.parameters={radius:e,widthSegments:t,heightSegments:n,phiStart:i,phiLength:s,thetaStart:a,thetaLength:o},t=Math.max(3,Math.floor(t)),n=Math.max(2,Math.floor(n));let l=Math.min(a+o,Math.PI),c=0,h=[],d=new w,u=new w,p=[],f=[],y=[],_=[];for(let m=0;m<=n;m++){let g=[],v=m/n,x=0;m===0&&a===0?x=.5/t:m===n&&l===Math.PI&&(x=-.5/t);for(let T=0;T<=t;T++){let E=T/t;d.x=-e*Math.cos(i+E*s)*Math.sin(a+v*o),d.y=e*Math.cos(a+v*o),d.z=e*Math.sin(i+E*s)*Math.sin(a+v*o),f.push(d.x,d.y,d.z),u.copy(d).normalize(),y.push(u.x,u.y,u.z),_.push(E+x,1-v),g.push(c++)}h.push(g)}for(let m=0;m<n;m++)for(let g=0;g<t;g++){let v=h[m][g+1],x=h[m][g],T=h[m+1][g],E=h[m+1][g+1];(m!==0||a>0)&&p.push(v,x,E),(m!==n-1||l<Math.PI)&&p.push(x,T,E)}this.setIndex(p),this.setAttribute("position",new ye(f,3)),this.setAttribute("normal",new ye(y,3)),this.setAttribute("uv",new ye(_,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.radius,e.widthSegments,e.heightSegments,e.phiStart,e.phiLength,e.thetaStart,e.thetaLength)}},to=class r extends Jn{constructor(e=1,t=0){super([1,1,1,-1,-1,1,-1,1,-1,1,-1,-1],[2,1,0,0,3,2,1,3,0,2,3,1],e,t),this.type="TetrahedronGeometry",this.parameters={radius:e,detail:t}}static fromJSON(e){return new r(e.radius,e.detail)}},no=class r extends Ze{constructor(e=1,t=.4,n=12,i=48,s=2*Math.PI){super(),this.type="TorusGeometry",this.parameters={radius:e,tube:t,radialSegments:n,tubularSegments:i,arc:s},n=Math.floor(n),i=Math.floor(i);let a=[],o=[],l=[],c=[],h=new w,d=new w,u=new w;for(let p=0;p<=n;p++)for(let f=0;f<=i;f++){let y=f/i*s,_=p/n*Math.PI*2;d.x=(e+t*Math.cos(_))*Math.cos(y),d.y=(e+t*Math.cos(_))*Math.sin(y),d.z=t*Math.sin(_),o.push(d.x,d.y,d.z),h.x=e*Math.cos(y),h.y=e*Math.sin(y),u.subVectors(d,h).normalize(),l.push(u.x,u.y,u.z),c.push(f/i),c.push(p/n)}for(let p=1;p<=n;p++)for(let f=1;f<=i;f++){let y=(i+1)*p+f-1,_=(i+1)*(p-1)+f-1,m=(i+1)*(p-1)+f,g=(i+1)*p+f;a.push(y,_,g),a.push(_,m,g)}this.setIndex(a),this.setAttribute("position",new ye(o,3)),this.setAttribute("normal",new ye(l,3)),this.setAttribute("uv",new ye(c,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.radius,e.tube,e.radialSegments,e.tubularSegments,e.arc)}},io=class r extends Ze{constructor(e=1,t=.4,n=64,i=8,s=2,a=3){super(),this.type="TorusKnotGeometry",this.parameters={radius:e,tube:t,tubularSegments:n,radialSegments:i,p:s,q:a},n=Math.floor(n),i=Math.floor(i);let o=[],l=[],c=[],h=[],d=new w,u=new w,p=new w,f=new w,y=new w,_=new w,m=new w;for(let v=0;v<=n;++v){let x=v/n*s*Math.PI*2;g(x,s,a,e,p),g(x+.01,s,a,e,f),_.subVectors(f,p),m.addVectors(f,p),y.crossVectors(_,m),m.crossVectors(y,_),y.normalize(),m.normalize();for(let T=0;T<=i;++T){let E=T/i*Math.PI*2,C=-t*Math.cos(E),F=t*Math.sin(E);d.x=p.x+(C*m.x+F*y.x),d.y=p.y+(C*m.y+F*y.y),d.z=p.z+(C*m.z+F*y.z),l.push(d.x,d.y,d.z),u.subVectors(d,p).normalize(),c.push(u.x,u.y,u.z),h.push(v/n),h.push(T/i)}}for(let v=1;v<=n;v++)for(let x=1;x<=i;x++){let T=(i+1)*(v-1)+(x-1),E=(i+1)*v+(x-1),C=(i+1)*v+x,F=(i+1)*(v-1)+x;o.push(T,E,F),o.push(E,C,F)}function g(v,x,T,E,C){let F=Math.cos(v),N=Math.sin(v),k=T/x*v,W=Math.cos(k);C.x=E*(2+W)*.5*F,C.y=E*(2+W)*N*.5,C.z=E*Math.sin(k)*.5}this.setIndex(o),this.setAttribute("position",new ye(l,3)),this.setAttribute("normal",new ye(c,3)),this.setAttribute("uv",new ye(h,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new r(e.radius,e.tube,e.tubularSegments,e.radialSegments,e.p,e.q)}},ro=class r extends Ze{constructor(e=new I0(new w(-1,-1,0),new w(-1,1,0),new w(1,1,0)),t=64,n=1,i=8,s=!1){super(),this.type="TubeGeometry",this.parameters={path:e,tubularSegments:t,radius:n,radialSegments:i,closed:s};let a=e.computeFrenetFrames(t,s);this.tangents=a.tangents,this.normals=a.normals,this.binormals=a.binormals;let o=new w,l=new w,c=new ne,h=new w,d=[],u=[],p=[],f=[];function y(_){h=e.getPointAt(_/t,h);let m=a.normals[_],g=a.binormals[_];for(let v=0;v<=i;v++){let x=v/i*Math.PI*2,T=Math.sin(x),E=-Math.cos(x);l.x=E*m.x+T*g.x,l.y=E*m.y+T*g.y,l.z=E*m.z+T*g.z,l.normalize(),u.push(l.x,l.y,l.z),o.x=h.x+n*l.x,o.y=h.y+n*l.y,o.z=h.z+n*l.z,d.push(o.x,o.y,o.z)}}(function(){for(let _=0;_<t;_++)y(_);y(s===!1?t:0),function(){for(let _=0;_<=t;_++)for(let m=0;m<=i;m++)c.x=_/t,c.y=m/i,p.push(c.x,c.y)}(),function(){for(let _=1;_<=t;_++)for(let m=1;m<=i;m++){let g=(i+1)*(_-1)+(m-1),v=(i+1)*_+(m-1),x=(i+1)*_+m,T=(i+1)*(_-1)+m;f.push(g,v,T),f.push(v,x,T)}}()})(),this.setIndex(f),this.setAttribute("position",new ye(d,3)),this.setAttribute("normal",new ye(u,3)),this.setAttribute("uv",new ye(p,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}toJSON(){let e=super.toJSON();return e.path=this.parameters.path.toJSON(),e}static fromJSON(e){return new r(new U0[e.path.type]().fromJSON(e.path),e.tubularSegments,e.radius,e.radialSegments,e.closed)}},so=class extends Ze{constructor(e=null){if(super(),this.type="WireframeGeometry",this.parameters={geometry:e},e!==null){let t=[],n=new Set,i=new w,s=new w;if(e.index!==null){let a=e.attributes.position,o=e.index,l=e.groups;l.length===0&&(l=[{start:0,count:o.count,materialIndex:0}]);for(let c=0,h=l.length;c<h;++c){let d=l[c],u=d.start;for(let p=u,f=u+d.count;p<f;p+=3)for(let y=0;y<3;y++){let _=o.getX(p+y),m=o.getX(p+(y+1)%3);i.fromBufferAttribute(a,_),s.fromBufferAttribute(a,m),nl(i,s,n)===!0&&(t.push(i.x,i.y,i.z),t.push(s.x,s.y,s.z))}}}else{let a=e.attributes.position;for(let o=0,l=a.count/3;o<l;o++)for(let c=0;c<3;c++){let h=3*o+c,d=3*o+(c+1)%3;i.fromBufferAttribute(a,h),s.fromBufferAttribute(a,d),nl(i,s,n)===!0&&(t.push(i.x,i.y,i.z),t.push(s.x,s.y,s.z))}}this.setAttribute("position",new ye(t,3))}}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}};function nl(r,e,t){let n=`${r.x},${r.y},${r.z}-${e.x},${e.y},${e.z}`,i=`${e.x},${e.y},${e.z}-${r.x},${r.y},${r.z}`;return t.has(n)!==!0&&t.has(i)!==!0&&(t.add(n),t.add(i),!0)}var Fd=Object.freeze({__proto__:null,BoxGeometry:un,CapsuleGeometry:Ga,CircleGeometry:cr,ConeGeometry:Wa,CylinderGeometry:N0,DodecahedronGeometry:Xa,EdgesGeometry:ja,ExtrudeGeometry:Za,IcosahedronGeometry:Ja,LatheGeometry:D0,OctahedronGeometry:Ka,PlaneGeometry:ar,PolyhedronGeometry:Jn,RingGeometry:$a,ShapeGeometry:Qa,SphereGeometry:eo,TetrahedronGeometry:to,TorusGeometry:no,TorusKnotGeometry:io,TubeGeometry:ro,WireframeGeometry:so});var pn=class extends Yn{constructor(e){super(),this.isMeshLambertMaterial=!0,this.type="MeshLambertMaterial",this.color=new Ee(16777215),this.map=null,this.lightMap=null,this.lightMapIntensity=1,this.aoMap=null,this.aoMapIntensity=1,this.emissive=new Ee(0),this.emissiveIntensity=1,this.emissiveMap=null,this.bumpMap=null,this.bumpScale=1,this.normalMap=null,this.normalMapType=0,this.normalScale=new ne(1,1),this.displacementMap=null,this.displacementScale=1,this.displacementBias=0,this.specularMap=null,this.alphaMap=null,this.envMap=null,this.envMapRotation=new bt,this.combine=xo,this.reflectivity=1,this.refractionRatio=.98,this.wireframe=!1,this.wireframeLinewidth=1,this.wireframeLinecap="round",this.wireframeLinejoin="round",this.flatShading=!1,this.fog=!0,this.setValues(e)}copy(e){return super.copy(e),this.color.copy(e.color),this.map=e.map,this.lightMap=e.lightMap,this.lightMapIntensity=e.lightMapIntensity,this.aoMap=e.aoMap,this.aoMapIntensity=e.aoMapIntensity,this.emissive.copy(e.emissive),this.emissiveMap=e.emissiveMap,this.emissiveIntensity=e.emissiveIntensity,this.bumpMap=e.bumpMap,this.bumpScale=e.bumpScale,this.normalMap=e.normalMap,this.normalMapType=e.normalMapType,this.normalScale.copy(e.normalScale),this.displacementMap=e.displacementMap,this.displacementScale=e.displacementScale,this.displacementBias=e.displacementBias,this.specularMap=e.specularMap,this.alphaMap=e.alphaMap,this.envMap=e.envMap,this.envMapRotation.copy(e.envMapRotation),this.combine=e.combine,this.reflectivity=e.reflectivity,this.refractionRatio=e.refractionRatio,this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this.wireframeLinecap=e.wireframeLinecap,this.wireframeLinejoin=e.wireframeLinejoin,this.flatShading=e.flatShading,this.fog=e.fog,this}};function t0(r,e,t){return!r||!t&&r.constructor===e?r:typeof e.BYTES_PER_ELEMENT=="number"?new e(r):Array.prototype.slice.call(r)}function _u(r){return ArrayBuffer.isView(r)&&!(r instanceof DataView)}var Ui=class{constructor(e,t,n,i){this.parameterPositions=e,this._cachedIndex=0,this.resultBuffer=i!==void 0?i:new t.constructor(n),this.sampleValues=t,this.valueSize=n,this.settings=null,this.DefaultSettings_={}}evaluate(e){let t=this.parameterPositions,n=this._cachedIndex,i=t[n],s=t[n-1];t:{e:{let a;n:{i:if(!(e<i)){for(let o=n+2;;){if(i===void 0){if(e<s)break i;return n=t.length,this._cachedIndex=n,this.copySampleValue_(n-1)}if(n===o)break;if(s=i,i=t[++n],e<i)break e}a=t.length;break n}if(e>=s)break t;{let o=t[1];e<o&&(n=2,s=o);for(let l=n-2;;){if(s===void 0)return this._cachedIndex=0,this.copySampleValue_(0);if(n===l)break;if(i=s,s=t[--n-1],e>=s)break e}a=n,n=0}}for(;n<a;){let o=n+a>>>1;e<t[o]?a=o:n=o+1}if(i=t[n],s=t[n-1],s===void 0)return this._cachedIndex=0,this.copySampleValue_(0);if(i===void 0)return n=t.length,this._cachedIndex=n,this.copySampleValue_(n-1)}this._cachedIndex=n,this.intervalChanged_(n,s,i)}return this.interpolate_(n,s,e,i)}getSettings_(){return this.settings||this.DefaultSettings_}copySampleValue_(e){let t=this.resultBuffer,n=this.sampleValues,i=this.valueSize,s=e*i;for(let a=0;a!==i;++a)t[a]=n[s+a];return t}interpolate_(){throw new Error("call to abstract method")}intervalChanged_(){}},ao=class extends Ui{constructor(e,t,n,i){super(e,t,n,i),this._weightPrev=-0,this._offsetPrev=-0,this._weightNext=-0,this._offsetNext=-0,this.DefaultSettings_={endingStart:r1,endingEnd:r1}}intervalChanged_(e,t,n){let i=this.parameterPositions,s=e-2,a=e+1,o=i[s],l=i[a];if(o===void 0)switch(this.getSettings_().endingStart){case s1:s=e,o=2*t-n;break;case a1:s=i.length-2,o=t+i[s]-i[s+1];break;default:s=e,o=n}if(l===void 0)switch(this.getSettings_().endingEnd){case s1:a=e,l=2*n-t;break;case a1:a=1,l=n+i[1]-i[0];break;default:a=e-1,l=t}let c=.5*(n-t),h=this.valueSize;this._weightPrev=c/(t-o),this._weightNext=c/(l-n),this._offsetPrev=s*h,this._offsetNext=a*h}interpolate_(e,t,n,i){let s=this.resultBuffer,a=this.sampleValues,o=this.valueSize,l=e*o,c=l-o,h=this._offsetPrev,d=this._offsetNext,u=this._weightPrev,p=this._weightNext,f=(n-t)/(i-t),y=f*f,_=y*f,m=-u*_+2*u*y-u*f,g=(1+u)*_+(-1.5-2*u)*y+(-.5+u)*f+1,v=(-1-p)*_+(1.5+p)*y+.5*f,x=p*_-p*y;for(let T=0;T!==o;++T)s[T]=m*a[h+T]+g*a[c+T]+v*a[l+T]+x*a[d+T];return s}},oo=class extends Ui{constructor(e,t,n,i){super(e,t,n,i)}interpolate_(e,t,n,i){let s=this.resultBuffer,a=this.sampleValues,o=this.valueSize,l=e*o,c=l-o,h=(n-t)/(i-t),d=1-h;for(let u=0;u!==o;++u)s[u]=a[c+u]*d+a[l+u]*h;return s}},lo=class extends Ui{constructor(e,t,n,i){super(e,t,n,i)}interpolate_(e){return this.copySampleValue_(e-1)}},Bt=class{constructor(e,t,n,i){if(e===void 0)throw new Error("THREE.KeyframeTrack: track name is undefined");if(t===void 0||t.length===0)throw new Error("THREE.KeyframeTrack: no keyframes in track named "+e);this.name=e,this.times=t0(t,this.TimeBufferType),this.values=t0(n,this.ValueBufferType),this.setInterpolation(i||this.DefaultInterpolation)}static toJSON(e){let t=e.constructor,n;if(t.toJSON!==this.toJSON)n=t.toJSON(e);else{n={name:e.name,times:t0(e.times,Array),values:t0(e.values,Array)};let i=e.getInterpolation();i!==e.DefaultInterpolation&&(n.interpolation=i)}return n.type=e.ValueTypeName,n}InterpolantFactoryMethodDiscrete(e){return new lo(this.times,this.values,this.getValueSize(),e)}InterpolantFactoryMethodLinear(e){return new oo(this.times,this.values,this.getValueSize(),e)}InterpolantFactoryMethodSmooth(e){return new ao(this.times,this.values,this.getValueSize(),e)}setInterpolation(e){let t;switch(e){case c0:t=this.InterpolantFactoryMethodDiscrete;break;case _a:t=this.InterpolantFactoryMethodLinear;break;case rs:t=this.InterpolantFactoryMethodSmooth}if(t===void 0){let n="unsupported interpolation for "+this.ValueTypeName+" keyframe track named "+this.name;if(this.createInterpolant===void 0){if(e===this.DefaultInterpolation)throw new Error(n);this.setInterpolation(this.DefaultInterpolation)}return console.warn("THREE.KeyframeTrack:",n),this}return this.createInterpolant=t,this}getInterpolation(){switch(this.createInterpolant){case this.InterpolantFactoryMethodDiscrete:return c0;case this.InterpolantFactoryMethodLinear:return _a;case this.InterpolantFactoryMethodSmooth:return rs}}getValueSize(){return this.values.length/this.times.length}shift(e){if(e!==0){let t=this.times;for(let n=0,i=t.length;n!==i;++n)t[n]+=e}return this}scale(e){if(e!==1){let t=this.times;for(let n=0,i=t.length;n!==i;++n)t[n]*=e}return this}trim(e,t){let n=this.times,i=n.length,s=0,a=i-1;for(;s!==i&&n[s]<e;)++s;for(;a!==-1&&n[a]>t;)--a;if(++a,s!==0||a!==i){s>=a&&(a=Math.max(a,1),s=a-1);let o=this.getValueSize();this.times=n.slice(s,a),this.values=this.values.slice(s*o,a*o)}return this}validate(){let e=!0,t=this.getValueSize();t-Math.floor(t)!=0&&(console.error("THREE.KeyframeTrack: Invalid value size in track.",this),e=!1);let n=this.times,i=this.values,s=n.length;s===0&&(console.error("THREE.KeyframeTrack: Track is empty.",this),e=!1);let a=null;for(let o=0;o!==s;o++){let l=n[o];if(typeof l=="number"&&isNaN(l)){console.error("THREE.KeyframeTrack: Time is not a valid number.",this,o,l),e=!1;break}if(a!==null&&a>l){console.error("THREE.KeyframeTrack: Out of order keys.",this,o,l,a),e=!1;break}a=l}if(i!==void 0&&_u(i))for(let o=0,l=i.length;o!==l;++o){let c=i[o];if(isNaN(c)){console.error("THREE.KeyframeTrack: Value is not a valid number.",this,o,c),e=!1;break}}return e}optimize(){let e=this.times.slice(),t=this.values.slice(),n=this.getValueSize(),i=this.getInterpolation()===rs,s=e.length-1,a=1;for(let o=1;o<s;++o){let l=!1,c=e[o];if(c!==e[o+1]&&(o!==1||c!==e[0]))if(i)l=!0;else{let h=o*n,d=h-n,u=h+n;for(let p=0;p!==n;++p){let f=t[h+p];if(f!==t[d+p]||f!==t[u+p]){l=!0;break}}}if(l){if(o!==a){e[a]=e[o];let h=o*n,d=a*n;for(let u=0;u!==n;++u)t[d+u]=t[h+u]}++a}}if(s>0){e[a]=e[s];for(let o=s*n,l=a*n,c=0;c!==n;++c)t[l+c]=t[o+c];++a}return a!==e.length?(this.times=e.slice(0,a),this.values=t.slice(0,a*n)):(this.times=e,this.values=t),this}clone(){let e=this.times.slice(),t=this.values.slice(),n=new this.constructor(this.name,e,t);return n.createInterpolant=this.createInterpolant,n}};Bt.prototype.TimeBufferType=Float32Array,Bt.prototype.ValueBufferType=Float32Array,Bt.prototype.DefaultInterpolation=_a;var Xn=class extends Bt{constructor(e,t,n){super(e,t,n)}};Xn.prototype.ValueTypeName="bool",Xn.prototype.ValueBufferType=Array,Xn.prototype.DefaultInterpolation=c0,Xn.prototype.InterpolantFactoryMethodLinear=void 0,Xn.prototype.InterpolantFactoryMethodSmooth=void 0;var co=class extends Bt{};co.prototype.ValueTypeName="color";var ho=class extends Bt{};ho.prototype.ValueTypeName="number";var uo=class extends Ui{constructor(e,t,n,i){super(e,t,n,i)}interpolate_(e,t,n,i){let s=this.resultBuffer,a=this.sampleValues,o=this.valueSize,l=(n-t)/(i-t),c=e*o;for(let h=c+o;c!==h;c+=4)Rt.slerpFlat(s,0,a,c-o,a,c,l);return s}},F0=class extends Bt{InterpolantFactoryMethodLinear(e){return new uo(this.times,this.values,this.getValueSize(),e)}};F0.prototype.ValueTypeName="quaternion",F0.prototype.InterpolantFactoryMethodSmooth=void 0;var jn=class extends Bt{constructor(e,t,n){super(e,t,n)}};jn.prototype.ValueTypeName="string",jn.prototype.ValueBufferType=Array,jn.prototype.DefaultInterpolation=c0,jn.prototype.InterpolantFactoryMethodLinear=void 0,jn.prototype.InterpolantFactoryMethodSmooth=void 0;var po=class extends Bt{};po.prototype.ValueTypeName="vector";var mo=class{constructor(e,t,n){let i=this,s,a=!1,o=0,l=0,c=[];this.onStart=void 0,this.onLoad=e,this.onProgress=t,this.onError=n,this.itemStart=function(h){l++,a===!1&&i.onStart!==void 0&&i.onStart(h,o,l),a=!0},this.itemEnd=function(h){o++,i.onProgress!==void 0&&i.onProgress(h,o,l),o===l&&(a=!1,i.onLoad!==void 0&&i.onLoad())},this.itemError=function(h){i.onError!==void 0&&i.onError(h)},this.resolveURL=function(h){return s?s(h):h},this.setURLModifier=function(h){return s=h,this},this.addHandler=function(h,d){return c.push(h,d),this},this.removeHandler=function(h){let d=c.indexOf(h);return d!==-1&&c.splice(d,2),this},this.getHandler=function(h){for(let d=0,u=c.length;d<u;d+=2){let p=c[d],f=c[d+1];if(p.global&&(p.lastIndex=0),p.test(h))return f}return null}}},xu=new mo,fo=class{constructor(e){this.manager=e!==void 0?e:xu,this.crossOrigin="anonymous",this.withCredentials=!1,this.path="",this.resourcePath="",this.requestHeader={}}load(){}loadAsync(e,t){let n=this;return new Promise(function(i,s){n.load(e,i,t,s)})}parse(){}setCrossOrigin(e){return this.crossOrigin=e,this}setWithCredentials(e){return this.withCredentials=e,this}setPath(e){return this.path=e,this}setResourcePath(e){return this.resourcePath=e,this}setRequestHeader(e){return this.requestHeader=e,this}};fo.DEFAULT_MATERIAL_NAME="__DEFAULT";var B0=class extends dt{constructor(e,t=1){super(),this.isLight=!0,this.type="Light",this.color=new Ee(e),this.intensity=t}dispose(){}copy(e,t){return super.copy(e,t),this.color.copy(e.color),this.intensity=e.intensity,this}toJSON(e){let t=super.toJSON(e);return t.object.color=this.color.getHex(),t.object.intensity=this.intensity,this.groundColor!==void 0&&(t.object.groundColor=this.groundColor.getHex()),this.distance!==void 0&&(t.object.distance=this.distance),this.angle!==void 0&&(t.object.angle=this.angle),this.decay!==void 0&&(t.object.decay=this.decay),this.penumbra!==void 0&&(t.object.penumbra=this.penumbra),this.shadow!==void 0&&(t.object.shadow=this.shadow.toJSON()),this.target!==void 0&&(t.object.target=this.target.uuid),t}},z0=class extends B0{constructor(e,t,n){super(e,n),this.isHemisphereLight=!0,this.type="HemisphereLight",this.position.copy(dt.DEFAULT_UP),this.updateMatrix(),this.groundColor=new Ee(t)}copy(e,t){return super.copy(e,t),this.groundColor.copy(e.groundColor),this}},Fs=new xe,il=new w,rl=new w,go=class{constructor(e){this.camera=e,this.intensity=1,this.bias=0,this.normalBias=0,this.radius=1,this.blurSamples=8,this.mapSize=new ne(512,512),this.map=null,this.mapPass=null,this.matrix=new xe,this.autoUpdate=!0,this.needsUpdate=!1,this._frustum=new Li,this._frameExtents=new ne(1,1),this._viewportCount=1,this._viewports=[new We(0,0,1,1)]}getViewportCount(){return this._viewportCount}getFrustum(){return this._frustum}updateMatrices(e){let t=this.camera,n=this.matrix;il.setFromMatrixPosition(e.matrixWorld),t.position.copy(il),rl.setFromMatrixPosition(e.target.matrixWorld),t.lookAt(rl),t.updateMatrixWorld(),Fs.multiplyMatrices(t.projectionMatrix,t.matrixWorldInverse),this._frustum.setFromProjectionMatrix(Fs),n.set(.5,0,0,.5,0,.5,0,.5,0,0,.5,.5,0,0,0,1),n.multiply(Fs)}getViewport(e){return this._viewports[e]}getFrameExtents(){return this._frameExtents}dispose(){this.map&&this.map.dispose(),this.mapPass&&this.mapPass.dispose()}copy(e){return this.camera=e.camera.clone(),this.intensity=e.intensity,this.bias=e.bias,this.radius=e.radius,this.mapSize.copy(e.mapSize),this}clone(){return new this.constructor().copy(this)}toJSON(){let e={};return this.intensity!==1&&(e.intensity=this.intensity),this.bias!==0&&(e.bias=this.bias),this.normalBias!==0&&(e.normalBias=this.normalBias),this.radius!==1&&(e.radius=this.radius),this.mapSize.x===512&&this.mapSize.y===512||(e.mapSize=this.mapSize.toArray()),e.camera=this.camera.toJSON(!1).object,delete e.camera.matrix,e}};var Bd=new xe,zd=new w,kd=new w;var vo=class extends go{constructor(){super(new b0(-5,5,5,-5,.5,500)),this.isDirectionalLightShadow=!0}},k0=class extends B0{constructor(e,t){super(e,t),this.isDirectionalLight=!0,this.type="DirectionalLight",this.position.copy(dt.DEFAULT_UP),this.updateMatrix(),this.target=new dt,this.shadow=new vo}dispose(){this.shadow.dispose()}copy(e){return super.copy(e),this.target=e.target.clone(),this.shadow=e.shadow.clone(),this}};var Hd=new xe,Vd=new xe,Gd=new xe;var Wd=new w,Xd=new Rt,jd=new w,qd=new w;var Yd=new w,Zd=new Rt,Jd=new w,Kd=new w;var Po="\\[\\]\\.:\\/",yu=new RegExp("["+Po+"]","g"),Bs="[^"+Po+"]",bu="[^"+Po.replace("\\.","")+"]",Mu=new RegExp("^"+/((?:WC+[\/:])*)/.source.replace("WC",Bs)+/(WCOD+)?/.source.replace("WCOD",bu)+/(?:\.(WC+)(?:\[(.+)\])?)?/.source.replace("WC",Bs)+/\.(WC+)(?:\[(.+)\])?/.source.replace("WC",Bs)+"$"),Su=["material","materials","bones","map"],Ge=class r{constructor(e,t,n){this.path=t,this.parsedPath=n||r.parseTrackName(t),this.node=r.findNode(e,this.parsedPath.nodeName),this.rootNode=e,this.getValue=this._getValue_unbound,this.setValue=this._setValue_unbound}static create(e,t,n){return e&&e.isAnimationObjectGroup?new r.Composite(e,t,n):new r(e,t,n)}static sanitizeNodeName(e){return e.replace(/\s/g,"_").replace(yu,"")}static parseTrackName(e){let t=Mu.exec(e);if(t===null)throw new Error("PropertyBinding: Cannot parse trackName: "+e);let n={nodeName:t[2],objectName:t[3],objectIndex:t[4],propertyName:t[5],propertyIndex:t[6]},i=n.nodeName&&n.nodeName.lastIndexOf(".");if(i!==void 0&&i!==-1){let s=n.nodeName.substring(i+1);Su.indexOf(s)!==-1&&(n.nodeName=n.nodeName.substring(0,i),n.objectName=s)}if(n.propertyName===null||n.propertyName.length===0)throw new Error("PropertyBinding: can not parse propertyName from trackName: "+e);return n}static findNode(e,t){if(t===void 0||t===""||t==="."||t===-1||t===e.name||t===e.uuid)return e;if(e.skeleton){let n=e.skeleton.getBoneByName(t);if(n!==void 0)return n}if(e.children){let n=function(s){for(let a=0;a<s.length;a++){let o=s[a];if(o.name===t||o.uuid===t)return o;let l=n(o.children);if(l)return l}return null},i=n(e.children);if(i)return i}return null}_getValue_unavailable(){}_setValue_unavailable(){}_getValue_direct(e,t){e[t]=this.targetObject[this.propertyName]}_getValue_array(e,t){let n=this.resolvedProperty;for(let i=0,s=n.length;i!==s;++i)e[t++]=n[i]}_getValue_arrayElement(e,t){e[t]=this.resolvedProperty[this.propertyIndex]}_getValue_toArray(e,t){this.resolvedProperty.toArray(e,t)}_setValue_direct(e,t){this.targetObject[this.propertyName]=e[t]}_setValue_direct_setNeedsUpdate(e,t){this.targetObject[this.propertyName]=e[t],this.targetObject.needsUpdate=!0}_setValue_direct_setMatrixWorldNeedsUpdate(e,t){this.targetObject[this.propertyName]=e[t],this.targetObject.matrixWorldNeedsUpdate=!0}_setValue_array(e,t){let n=this.resolvedProperty;for(let i=0,s=n.length;i!==s;++i)n[i]=e[t++]}_setValue_array_setNeedsUpdate(e,t){let n=this.resolvedProperty;for(let i=0,s=n.length;i!==s;++i)n[i]=e[t++];this.targetObject.needsUpdate=!0}_setValue_array_setMatrixWorldNeedsUpdate(e,t){let n=this.resolvedProperty;for(let i=0,s=n.length;i!==s;++i)n[i]=e[t++];this.targetObject.matrixWorldNeedsUpdate=!0}_setValue_arrayElement(e,t){this.resolvedProperty[this.propertyIndex]=e[t]}_setValue_arrayElement_setNeedsUpdate(e,t){this.resolvedProperty[this.propertyIndex]=e[t],this.targetObject.needsUpdate=!0}_setValue_arrayElement_setMatrixWorldNeedsUpdate(e,t){this.resolvedProperty[this.propertyIndex]=e[t],this.targetObject.matrixWorldNeedsUpdate=!0}_setValue_fromArray(e,t){this.resolvedProperty.fromArray(e,t)}_setValue_fromArray_setNeedsUpdate(e,t){this.resolvedProperty.fromArray(e,t),this.targetObject.needsUpdate=!0}_setValue_fromArray_setMatrixWorldNeedsUpdate(e,t){this.resolvedProperty.fromArray(e,t),this.targetObject.matrixWorldNeedsUpdate=!0}_getValue_unbound(e,t){this.bind(),this.getValue(e,t)}_setValue_unbound(e,t){this.bind(),this.setValue(e,t)}bind(){let e=this.node,t=this.parsedPath,n=t.objectName,i=t.propertyName,s=t.propertyIndex;if(e||(e=r.findNode(this.rootNode,t.nodeName),this.node=e),this.getValue=this._getValue_unavailable,this.setValue=this._setValue_unavailable,!e)return void console.warn("THREE.PropertyBinding: No target node found for track: "+this.path+".");if(n){let c=t.objectIndex;switch(n){case"materials":if(!e.material)return void console.error("THREE.PropertyBinding: Can not bind to material as node does not have a material.",this);if(!e.material.materials)return void console.error("THREE.PropertyBinding: Can not bind to material.materials as node.material does not have a materials array.",this);e=e.material.materials;break;case"bones":if(!e.skeleton)return void console.error("THREE.PropertyBinding: Can not bind to bones as node does not have a skeleton.",this);e=e.skeleton.bones;for(let h=0;h<e.length;h++)if(e[h].name===c){c=h;break}break;case"map":if("map"in e){e=e.map;break}if(!e.material)return void console.error("THREE.PropertyBinding: Can not bind to material as node does not have a material.",this);if(!e.material.map)return void console.error("THREE.PropertyBinding: Can not bind to material.map as node.material does not have a map.",this);e=e.material.map;break;default:if(e[n]===void 0)return void console.error("THREE.PropertyBinding: Can not bind to objectName of node undefined.",this);e=e[n]}if(c!==void 0){if(e[c]===void 0)return void console.error("THREE.PropertyBinding: Trying to bind to objectIndex of objectName, but is undefined.",this,e);e=e[c]}}let a=e[i];if(a===void 0){let c=t.nodeName;return void console.error("THREE.PropertyBinding: Trying to update property for track: "+c+"."+i+" but it wasn't found.",e)}let o=this.Versioning.None;this.targetObject=e,e.needsUpdate!==void 0?o=this.Versioning.NeedsUpdate:e.matrixWorldNeedsUpdate!==void 0&&(o=this.Versioning.MatrixWorldNeedsUpdate);let l=this.BindingType.Direct;if(s!==void 0){if(i==="morphTargetInfluences"){if(!e.geometry)return void console.error("THREE.PropertyBinding: Can not bind to morphTargetInfluences because node does not have a geometry.",this);if(!e.geometry.morphAttributes)return void console.error("THREE.PropertyBinding: Can not bind to morphTargetInfluences because node does not have a geometry.morphAttributes.",this);e.morphTargetDictionary[s]!==void 0&&(s=e.morphTargetDictionary[s])}l=this.BindingType.ArrayElement,this.resolvedProperty=a,this.propertyIndex=s}else a.fromArray!==void 0&&a.toArray!==void 0?(l=this.BindingType.HasFromToArray,this.resolvedProperty=a):Array.isArray(a)?(l=this.BindingType.EntireArray,this.resolvedProperty=a):this.propertyName=i;this.getValue=this.GetterByBindingType[l],this.setValue=this.SetterByBindingTypeAndVersioning[l][o]}unbind(){this.node=null,this.getValue=this._getValue_unbound,this.setValue=this._setValue_unbound}};Ge.Composite=class{constructor(r,e,t){let n=t||Ge.parseTrackName(e);this._targetGroup=r,this._bindings=r.subscribe_(e,n)}getValue(r,e){this.bind();let t=this._targetGroup.nCachedObjects_,n=this._bindings[t];n!==void 0&&n.getValue(r,e)}setValue(r,e){let t=this._bindings;for(let n=this._targetGroup.nCachedObjects_,i=t.length;n!==i;++n)t[n].setValue(r,e)}bind(){let r=this._bindings;for(let e=this._targetGroup.nCachedObjects_,t=r.length;e!==t;++e)r[e].bind()}unbind(){let r=this._bindings;for(let e=this._targetGroup.nCachedObjects_,t=r.length;e!==t;++e)r[e].unbind()}},Ge.prototype.BindingType={Direct:0,EntireArray:1,ArrayElement:2,HasFromToArray:3},Ge.prototype.Versioning={None:0,NeedsUpdate:1,MatrixWorldNeedsUpdate:2},Ge.prototype.GetterByBindingType=[Ge.prototype._getValue_direct,Ge.prototype._getValue_array,Ge.prototype._getValue_arrayElement,Ge.prototype._getValue_toArray],Ge.prototype.SetterByBindingTypeAndVersioning=[[Ge.prototype._setValue_direct,Ge.prototype._setValue_direct_setNeedsUpdate,Ge.prototype._setValue_direct_setMatrixWorldNeedsUpdate],[Ge.prototype._setValue_array,Ge.prototype._setValue_array_setNeedsUpdate,Ge.prototype._setValue_array_setMatrixWorldNeedsUpdate],[Ge.prototype._setValue_arrayElement,Ge.prototype._setValue_arrayElement_setNeedsUpdate,Ge.prototype._setValue_arrayElement_setMatrixWorldNeedsUpdate],[Ge.prototype._setValue_fromArray,Ge.prototype._setValue_fromArray_setNeedsUpdate,Ge.prototype._setValue_fromArray_setMatrixWorldNeedsUpdate]];var $d=new Float32Array(1);var Qd=new xe;var e2=new ne;var t2=new w,n2=new w;var i2=new w;var r2=new w,s2=new xe,a2=new xe;var o2=new w,l2=new Ee,c2=new Ee;var h2=new w,u2=new w,d2=new w;var p2=new w,m2=new sr;var f2=new zt;var g2=new w;typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("register",{detail:{revision:zs}})),typeof window<"u"&&(window.__THREE__?console.warn("WARNING: Multiple instances of Three.js being imported."):window.__THREE__=zs);var Al={hall:{size:[21,34,18],pal:[["#77553b",0],["#74aa4c",0],["#7f7f7f",0],["#888888",0],["#837f7e",0],["#6e765e",0],["#725430",0],["#596d2d",0],["#848685",0],["#7a797a",0],["#588c3c",0],["#4f7992",0],["#737969",0],["#767576",0],["#968264",0],["#77492a",0],["#755e3b",0],["#422b14",0],["#a02722",0],["#675743",0],["#86643a",0],["#4c3319",0],["#7c6036",0],["#707940",0],["#aad2d9",0],["#777677",0],["#ad8953",0],["#6a5c54",1],["#6193d0",0],["#483824",0],["#3c2e1a",0],["#d1b2a1",0],["#e8c899",0],["#363637",0],["#636264",0],["#ece6df",0],["#b86449",0],["#353038",0],["#fdeb6e",0],["#f6d03d",0],["#c46f53",0]],b:[0,0,0,0,0,1,0,0,1,0,2,0,0,1,0,3,0,0,1,0,4,0,0,1,0,5,0,0,1,0,6,0,0,1,0,7,0,0,1,0,8,0,0,1,0,9,0,0,0,0,10,0,0,1,0,11,0,0,1,0,12,0,0,1,0,13,0,0,1,0,14,0,0,1,0,15,0,0,1,0,16,0,0,1,0,17,0,0,1,0,18,0,0,0,0,19,0,0,1,0,20,0,0,1,0,0,0,1,1,0,1,0,1,2,0,2,0,1,3,0,3,0,1,2,0,4,0,1,2,0,5,0,1,2,0,6,0,1,3,0,7,0,1,2,0,8,0,1,4,0,9,0,1,5,0,10,0,1,2,0,11,0,1,2,0,12,0,1,2,0,13,0,1,2,0,14,0,1,2,0,15,0,1,3,0,16,0,1,3,0,17,0,1,2,0,18,0,1,2,0,19,0,1,3,0,20,0,1,1,0,0,0,2,1,0,1,0,2,2,0,19,0,2,2,0,20,0,2,1,0,0,0,3,1,0,1,0,3,2,0,3,0,3,6,0,5,0,3,6,0,6,0,3,6,0,7,0,3,6,0,13,0,3,6,0,14,0,3,6,0,15,0,3,6,0,19,0,3,3,0,20,0,3,1,0,0,0,4,1,0,1,0,4,4,0,3,0,4,6,0,4,0,4,6,0,5,0,4,6,0,6,0,4,6,0,7,0,4,6,0,13,0,4,6,0,14,0,4,6,0,15,0,4,6,0,16,0,4,6,0,19,0,4,2,0,20,0,4,1,0,0,0,5,1,0,1,0,5,3,0,3,0,5,6,0,4,0,5,6,0,5,0,5,6,0,6,0,5,6,0,7,0,5,6,0,8,0,5,6,0,9,0,5,6,0,10,0,5,6,0,11,0,5,6,0,12,0,5,6,0,13,0,5,6,0,14,0,5,6,0,15,0,5,6,0,16,0,5,6,0,19,0,5,2,0,20,0,5,1,0,0,0,6,1,0,1,0,6,5,0,4,0,6,6,0,5,0,6,6,0,6,0,6,6,0,7,0,6,6,0,8,0,6,6,0,9,0,6,6,0,10,0,6,6,0,11,0,6,6,0,12,0,6,6,0,13,0,6,6,0,14,0,6,6,0,15,0,6,6,0,16,0,6,6,0,17,0,6,6,0,19,0,6,2,0,20,0,6,1,0,0,0,7,7,0,1,0,7,4,0,4,0,7,6,0,5,0,7,6,0,6,0,7,6,0,7,0,7,6,0,8,0,7,6,0,9,0,7,6,0,10,0,7,6,0,11,0,7,6,0,12,0,7,6,0,13,0,7,6,0,14,0,7,6,0,15,0,7,6,0,19,0,7,2,0,20,0,7,1,0,0,0,8,1,0,1,0,8,4,0,4,0,8,6,0,5,0,8,6,0,6,0,8,6,0,7,0,8,6,0,8,0,8,6,0,9,0,8,6,0,10,0,8,6,0,11,0,8,6,0,12,0,8,6,0,13,0,8,6,0,14,0,8,6,0,15,0,8,6,0,16,0,8,6,0,17,0,8,6,0,19,0,8,4,0,20,0,8,1,0,0,0,9,1,0,1,0,9,2,0,4,0,9,6,0,5,0,9,6,0,6,0,9,6,0,7,0,9,6,0,8,0,9,6,0,9,0,9,6,0,10,0,9,6,0,11,0,9,6,0,12,0,9,6,0,13,0,9,6,0,14,0,9,6,0,15,0,9,6,0,16,0,9,6,0,17,0,9,6,0,19,0,9,2,0,20,0,9,1,0,0,0,10,1,0,1,0,10,3,0,4,0,10,6,0,5,0,10,6,0,6,0,10,6,0,7,0,10,6,0,8,0,10,6,0,9,0,10,6,0,10,0,10,6,0,11,0,10,6,0,12,0,10,6,0,13,0,10,6,0,19,0,10,2,0,20,0,10,1,0,0,0,11,1,0,1,0,11,2,0,3,0,11,6,0,4,0,11,6,0,5,0,11,6,0,6,0,11,6,0,7,0,11,6,0,8,0,11,6,0,9,0,11,6,0,10,0,11,6,0,11,0,11,6,0,12,0,11,6,0,13,0,11,6,0,14,0,11,6,0,15,0,11,6,0,17,0,11,6,0,19,0,11,4,0,20,0,11,1,0,0,0,12,1,0,1,0,12,5,0,10,0,12,6,0,15,0,12,6,0,16,0,12,6,0,17,0,12,6,0,19,0,12,2,0,20,0,12,1,0,0,0,13,1,0,1,0,13,4,0,2,0,13,2,0,3,0,13,3,0,4,0,13,3,0,5,0,13,4,0,6,0,13,4,0,7,0,13,2,0,8,0,13,8,0,9,0,13,8,0,10,0,13,9,0,11,0,13,8,0,12,0,13,8,0,13,0,13,2,0,15,0,13,3,0,16,0,13,4,0,17,0,13,4,0,19,0,13,2,0,20,0,13,0,0,0,0,14,1,0,1,0,14,4,0,2,0,14,4,0,3,0,14,1,0,4,0,14,1,0,5,0,14,1,0,6,0,14,2,0,8,0,14,8,0,9,0,14,8,0,10,0,14,9,0,11,0,14,8,0,12,0,14,8,0,19,0,14,4,0,20,0,14,1,0,0,0,15,1,0,1,0,15,4,0,2,0,15,4,0,3,0,15,2,0,4,0,15,4,0,5,0,15,3,0,6,0,15,2,0,7,0,15,4,0,8,0,15,8,0,9,0,15,8,0,10,0,15,9,0,11,0,15,8,0,12,0,15,8,0,13,0,15,2,0,14,0,15,2,0,15,0,15,4,0,16,0,15,4,0,17,0,15,2,0,18,0,15,4,0,19,0,15,4,0,20,0,15,1,0,0,0,16,1,0,1,0,16,4,0,2,0,16,1,0,3,0,16,2,0,4,0,16,2,0,5,0,16,2,0,6,0,16,4,0,7,0,16,2,0,8,0,16,8,0,9,0,16,8,0,10,0,16,9,0,11,0,16,8,0,12,0,16,8,0,13,0,16,4,0,14,0,16,3,0,15,0,16,4,0,16,0,16,1,0,17,0,16,2,0,18,0,16,1,0,19,0,16,3,0,20,0,16,1,0,0,0,17,0,0,1,0,17,1,0,2,0,17,1,0,3,0,17,1,0,4,0,17,1,0,5,0,17,1,0,6,0,17,1,0,7,0,17,1,0,8,0,17,8,0,9,0,17,8,0,10,0,17,9,0,11,0,17,8,0,12,0,17,8,0,13,0,17,1,0,14,0,17,1,0,15,0,17,1,0,16,0,17,1,0,17,0,17,1,0,18,0,17,1,0,19,0,17,1,0,20,0,17,1,0,5,1,0,10,0,10,1,0,11,12,15,1,0,10,0,4,1,1,9,6,8,1,1,9,6,12,1,1,9,6,16,1,1,9,6,2,1,2,12,0,3,1,2,12,0,4,1,2,2,0,5,1,2,9,0,6,1,2,13,0,7,1,2,9,0,8,1,2,9,0,9,1,2,9,0,10,1,2,9,0,11,1,2,9,0,12,1,2,3,0,13,1,2,13,0,14,1,2,9,0,15,1,2,9,0,16,1,2,9,0,17,1,2,2,0,18,1,2,2,0,2,1,3,9,0,3,1,3,14,0,4,1,3,15,0,8,1,3,8,0,10,1,3,8,0,12,1,3,8,0,16,1,3,16,0,18,1,3,3,0,1,1,4,9,8,2,1,4,12,0,8,1,4,8,0,9,1,4,8,0,10,1,4,8,0,11,1,4,8,0,12,1,4,8,0,17,1,4,16,0,18,1,4,12,0,19,1,4,9,7,1,1,5,9,8,2,1,5,2,0,8,1,5,8,1,9,1,5,8,1,10,1,5,8,1,11,1,5,8,1,12,1,5,8,1,17,1,5,16,0,18,1,5,2,0,19,1,5,9,7,2,1,6,9,0,3,1,6,17,0,10,1,6,18,11,18,1,6,2,0,2,1,7,3,0,3,1,7,17,0,10,1,7,18,11,16,1,7,19,0,17,1,7,20,0,18,1,7,9,0,2,1,8,9,0,3,1,8,17,0,6,1,8,6,2,7,1,8,6,2,8,1,8,6,2,10,1,8,18,11,12,1,8,6,2,13,1,8,6,2,14,1,8,6,2,18,1,8,12,0,1,1,9,9,8,2,1,9,9,0,3,1,9,17,0,10,1,9,18,11,18,1,9,9,0,19,1,9,9,7,1,1,10,9,8,2,1,10,9,0,3,1,10,17,0,10,1,10,18,11,14,1,10,2,0,15,1,10,13,0,16,1,10,9,0,17,1,10,2,0,18,1,10,8,0,19,1,10,9,7,2,1,11,2,0,3,1,11,17,1,10,1,11,18,11,14,1,11,21,14,16,1,11,22,0,18,1,11,9,0,2,1,12,12,0,3,1,12,9,0,4,1,12,2,0,5,1,12,2,0,6,1,12,12,0,7,1,12,13,0,8,1,12,12,0,9,1,12,3,0,10,1,12,21,14,11,1,12,9,0,12,1,12,9,0,13,1,12,3,0,14,1,12,9,0,18,1,12,9,0,4,1,13,9,5,14,1,13,2,0,18,1,13,9,0,3,1,14,10,0,4,1,14,23,12,5,1,14,10,0,7,1,14,13,0,13,1,14,13,0,14,1,14,8,0,15,1,14,3,0,16,1,14,9,0,17,1,14,9,0,18,1,14,8,0,2,1,16,11,12,16,1,16,23,12,18,1,16,10,0,7,1,17,9,12,13,1,17,9,12,2,2,2,13,0,3,2,2,9,0,4,2,2,24,13,5,2,2,2,0,6,2,2,9,0,7,2,2,9,0,8,2,2,24,13,9,2,2,9,0,10,2,2,9,0,11,2,2,13,0,12,2,2,24,13,13,2,2,3,0,14,2,2,9,0,15,2,2,9,0,16,2,2,24,13,17,2,2,2,0,18,2,2,9,0,2,2,3,9,0,9,2,3,25,0,10,2,3,17,1,11,2,3,25,0,16,2,3,16,0,18,2,3,3,0,2,2,4,24,13,8,2,4,26,0,17,2,4,16,0,18,2,4,24,13,2,2,5,24,13,17,2,5,16,0,18,2,5,24,13,2,2,6,9,0,3,2,6,17,0,18,2,6,3,0,2,2,7,9,0,3,2,7,17,0,18,2,7,13,0,2,2,8,3,0,3,2,8,17,0,18,2,8,2,0,2,2,9,24,13,3,2,9,17,0,18,2,9,24,13,2,2,10,24,13,3,2,10,17,1,14,2,10,9,0,15,2,10,9,0,16,2,10,3,0,17,2,10,13,0,18,2,10,8,0,2,2,11,9,0,14,2,11,21,14,16,2,11,22,0,18,2,11,9,0,2,2,12,9,0,3,2,12,9,0,4,2,12,24,13,5,2,12,9,0,6,2,12,9,0,7,2,12,9,0,8,2,12,24,13,9,2,12,9,0,10,2,12,21,14,11,2,12,3,0,12,2,12,24,13,13,2,12,9,0,14,2,12,9,0,18,2,12,9,0,19,2,12,9,7,14,2,13,13,0,18,2,13,9,0,7,2,14,3,0,13,2,14,2,0,14,2,14,8,0,15,2,14,2,0,16,2,14,9,0,17,2,14,3,0,18,2,14,8,0,16,2,15,9,5,7,2,17,9,12,13,2,17,9,12,2,3,2,9,0,3,3,2,9,0,4,3,2,24,13,5,3,2,9,0,6,3,2,9,0,7,3,2,9,0,8,3,2,24,13,9,3,2,9,0,10,3,2,9,0,11,3,2,9,0,12,3,2,24,13,13,3,2,9,0,14,3,2,9,0,15,3,2,9,0,16,3,2,24,13,17,3,2,9,0,18,3,2,9,0,2,3,3,9,0,9,3,3,27,12,11,3,3,27,12,16,3,3,16,0,17,3,3,16,0,18,3,3,9,0,2,3,4,24,13,17,3,4,16,0,18,3,4,24,13,2,3,5,24,13,17,3,5,16,0,18,3,5,24,13,2,3,6,9,0,3,3,6,17,0,18,3,6,9,0,2,3,7,9,0,3,3,7,17,0,18,3,7,9,0,2,3,8,9,0,3,3,8,17,0,18,3,8,9,0,2,3,9,24,13,3,3,9,17,1,18,3,9,24,13,2,3,10,24,13,14,3,10,9,0,15,3,10,9,0,16,3,10,9,0,17,3,10,9,0,18,3,10,8,0,2,3,11,13,0,14,3,11,9,0,16,3,11,22,0,18,3,11,3,0,2,3,12,9,0,3,3,12,9,0,4,3,12,24,13,5,3,12,9,0,6,3,12,9,0,7,3,12,3,0,8,3,12,24,13,9,3,12,9,0,10,3,12,25,0,11,3,12,13,0,12,3,12,24,13,13,3,12,9,0,14,3,12,9,0,18,3,12,28,13,14,3,13,9,0,18,3,13,9,0,7,3,14,9,0,13,3,14,9,0,14,3,14,8,0,15,3,14,13,0,16,3,14,28,13,17,3,14,9,0,18,3,14,8,0,7,3,17,9,12,13,3,17,9,12,2,4,2,9,0,3,4,2,9,0,4,4,2,24,13,5,4,2,9,0,6,4,2,9,0,7,4,2,9,0,8,4,2,24,13,9,4,2,9,0,10,4,2,9,0,11,4,2,9,0,12,4,2,24,13,13,4,2,13,0,14,4,2,9,0,15,4,2,9,0,16,4,2,24,13,17,4,2,9,0,18,4,2,9,0,2,4,3,9,0,18,4,3,9,0,2,4,4,24,13,18,4,4,24,13,2,4,5,24,13,18,4,5,24,13,2,4,6,3,0,3,4,6,17,0,18,4,6,9,0,2,4,7,9,0,3,4,7,17,0,18,4,7,9,0,2,4,8,9,0,3,4,8,17,1,18,4,8,9,0,2,4,9,24,13,18,4,9,24,13,2,4,10,24,13,14,4,10,9,0,15,4,10,9,0,16,4,10,9,0,17,4,10,9,0,18,4,10,8,0,2,4,11,9,0,14,4,11,13,0,16,4,11,22,0,18,4,11,13,0,2,4,12,9,0,3,4,12,9,0,4,4,12,24,13,5,4,12,9,0,6,4,12,9,0,7,4,12,9,0,8,4,12,24,13,9,4,12,9,0,10,4,12,9,0,11,4,12,9,0,12,4,12,24,13,13,4,12,9,0,14,4,12,9,0,18,4,12,28,13,14,4,13,9,0,18,4,13,9,0,7,4,14,9,0,13,4,14,9,0,14,4,14,8,0,15,4,14,9,0,16,4,14,28,13,17,4,14,9,0,18,4,14,8,0,7,4,17,27,12,13,4,17,27,12,1,5,2,17,8,2,5,2,9,0,3,5,2,9,0,4,5,2,9,0,5,5,2,9,0,6,5,2,13,0,7,5,2,9,0,8,5,2,9,0,9,5,2,9,0,10,5,2,9,0,11,5,2,9,0,12,5,2,9,0,13,5,2,9,0,14,5,2,9,0,15,5,2,9,0,16,5,2,13,0,17,5,2,3,0,18,5,2,9,0,19,5,2,17,7,2,5,3,3,0,18,5,3,9,0,2,5,4,9,0,18,5,4,9,0,2,5,5,13,0,6,5,5,27,12,14,5,5,27,12,18,5,5,9,0,2,5,6,9,0,3,5,6,17,0,18,5,6,9,0,1,5,7,17,8,2,5,7,3,0,3,5,7,17,1,10,5,7,27,12,18,5,7,9,0,19,5,7,17,7,2,5,8,9,0,18,5,8,9,0,2,5,9,9,0,18,5,9,9,0,2,5,10,9,0,14,5,10,9,0,15,5,10,9,0,16,5,10,9,0,17,5,10,3,0,18,5,10,8,0,2,5,11,9,0,14,5,11,9,0,16,5,11,22,0,18,5,11,9,0,1,5,12,17,8,2,5,12,9,0,3,5,12,9,0,4,5,12,9,0,5,5,12,9,0,6,5,12,9,0,7,5,12,9,0,8,5,12,9,0,9,5,12,13,0,10,5,12,9,0,11,5,12,9,0,12,5,12,9,0,13,5,12,9,0,14,5,12,9,0,16,5,12,27,12,18,5,12,13,0,19,5,12,17,7,7,5,13,29,0,10,5,13,27,12,13,5,13,29,0,14,5,13,9,0,18,5,13,9,0,7,5,14,9,0,8,5,14,9,7,12,5,14,9,8,13,5,14,9,0,14,5,14,8,0,15,5,14,13,0,16,5,14,9,0,17,5,14,9,0,18,5,14,8,0,3,6,1,17,6,7,6,1,17,6,8,6,1,17,6,12,6,1,17,6,13,6,1,17,6,17,6,1,17,6,1,6,2,30,0,2,6,2,29,0,3,6,2,29,0,4,6,2,29,0,5,6,2,30,0,6,6,2,29,0,7,6,2,29,0,8,6,2,29,0,9,6,2,29,0,10,6,2,30,0,11,6,2,29,0,12,6,2,29,0,13,6,2,29,0,14,6,2,29,0,15,6,2,30,0,16,6,2,29,0,17,6,2,29,0,18,6,2,29,0,19,6,2,30,0,1,6,3,29,0,3,6,3,6,0,4,6,3,6,0,5,6,3,6,0,6,6,3,6,0,7,6,3,6,0,8,6,3,6,0,9,6,3,6,0,10,6,3,6,0,11,6,3,6,0,12,6,3,6,0,13,6,3,6,0,14,6,3,6,0,15,6,3,6,0,16,6,3,6,0,17,6,3,6,0,19,6,3,29,0,0,6,4,17,8,1,6,4,29,0,3,6,4,6,0,4,6,4,6,0,5,6,4,6,0,6,6,4,6,0,7,6,4,6,0,8,6,4,6,0,9,6,4,6,0,10,6,4,6,0,11,6,4,6,0,12,6,4,6,0,13,6,4,6,0,14,6,4,6,0,15,6,4,6,0,16,6,4,6,0,17,6,4,6,0,19,6,4,29,0,20,6,4,17,7,0,6,5,17,8,1,6,5,29,0,3,6,5,6,0,4,6,5,6,0,5,6,5,6,0,6,6,5,6,0,7,6,5,6,0,8,6,5,6,0,9,6,5,6,0,10,6,5,6,0,11,6,5,6,0,12,6,5,6,0,13,6,5,6,0,14,6,5,6,0,15,6,5,6,0,16,6,5,6,0,17,6,5,6,0,19,6,5,29,0,20,6,5,17,7,1,6,6,29,0,3,6,6,17,1,4,6,6,6,0,5,6,6,6,0,6,6,6,6,0,7,6,6,6,0,8,6,6,6,0,9,6,6,6,0,10,6,6,6,0,11,6,6,6,0,12,6,6,6,0,13,6,6,6,0,14,6,6,6,0,15,6,6,6,0,16,6,6,6,0,17,6,6,6,0,19,6,6,29,0,1,6,7,30,0,4,6,7,6,0,5,6,7,6,0,6,6,7,6,0,7,6,7,6,0,8,6,7,6,0,9,6,7,6,0,10,6,7,6,0,11,6,7,6,0,12,6,7,6,0,13,6,7,6,0,14,6,7,6,0,15,6,7,6,0,16,6,7,6,0,17,6,7,6,0,19,6,7,30,0,1,6,8,29,0,4,6,8,6,0,5,6,8,6,0,6,6,8,6,0,7,6,8,6,0,8,6,8,6,0,9,6,8,6,0,10,6,8,6,0,11,6,8,6,0,12,6,8,6,0,13,6,8,6,0,14,6,8,6,0,15,6,8,6,0,16,6,8,6,0,17,6,8,6,0,19,6,8,29,0,0,6,9,17,8,1,6,9,29,0,4,6,9,6,0,5,6,9,6,0,6,6,9,6,0,7,6,9,6,0,8,6,9,6,0,9,6,9,6,0,10,6,9,6,0,11,6,9,6,0,12,6,9,6,0,13,6,9,6,0,14,6,9,6,0,15,6,9,6,0,16,6,9,6,0,17,6,9,6,0,19,6,9,29,0,20,6,9,17,7,0,6,10,17,8,1,6,10,29,0,4,6,10,6,0,5,6,10,6,0,6,6,10,6,0,7,6,10,6,0,8,6,10,6,0,9,6,10,6,0,10,6,10,6,0,11,6,10,6,0,12,6,10,6,0,13,6,10,6,0,18,6,10,8,0,19,6,10,29,0,20,6,10,17,7,1,6,11,29,0,4,6,11,6,0,5,6,11,6,0,6,6,11,6,0,7,6,11,6,0,8,6,11,6,0,9,6,11,6,0,10,6,11,6,0,11,6,11,6,0,12,6,11,6,0,13,6,11,6,0,14,6,11,13,0,15,6,11,6,0,17,6,11,6,0,19,6,11,29,0,1,6,12,30,0,2,6,12,29,0,3,6,12,29,0,4,6,12,29,0,5,6,12,30,0,6,6,12,29,0,8,6,12,6,0,9,6,12,6,0,10,6,12,6,0,11,6,12,6,0,12,6,12,6,0,15,6,12,6,0,16,6,12,6,0,17,6,12,6,0,19,6,12,30,0,3,6,13,17,5,7,6,13,31,0,8,6,13,6,0,9,6,13,6,0,10,6,13,6,0,11,6,13,6,0,12,6,13,6,0,15,6,13,6,0,16,6,13,6,0,17,6,13,6,0,18,6,13,8,0,7,6,14,30,0,8,6,14,29,0,9,6,14,29,0,10,6,14,29,0,11,6,14,29,0,12,6,14,29,0,13,6,14,30,0,14,6,14,8,0,15,6,14,8,0,16,6,14,8,0,17,6,14,8,0,18,6,14,8,0,8,6,15,17,5,9,6,15,17,5,10,6,15,17,5,11,6,15,17,5,12,6,15,17,5,1,7,2,30,0,2,7,2,31,0,3,7,2,24,13,4,7,2,31,0,5,7,2,30,0,6,7,2,31,0,7,7,2,24,13,8,7,2,24,13,9,7,2,31,0,10,7,2,30,0,11,7,2,31,0,12,7,2,24,13,13,7,2,24,13,14,7,2,31,0,15,7,2,30,0,16,7,2,31,0,17,7,2,24,13,18,7,2,31,0,19,7,2,30,0,1,7,3,31,0,2,7,3,16,0,16,7,3,19,0,18,7,3,16,0,19,7,3,31,0,1,7,4,24,13,2,7,4,16,0,18,7,4,16,0,19,7,4,24,13,1,7,5,24,13,2,7,5,16,0,8,7,5,6,1,10,7,5,6,1,12,7,5,6,1,18,7,5,16,0,19,7,5,24,13,1,7,6,31,0,8,7,6,17,0,9,7,6,17,0,10,7,6,17,0,11,7,6,17,0,12,7,6,17,0,19,7,6,31,0,1,7,7,30,0,4,7,7,17,12,8,7,7,17,0,9,7,7,17,0,10,7,7,17,0,11,7,7,17,0,12,7,7,17,0,19,7,7,30,0,1,7,8,31,0,4,7,8,17,12,8,7,8,6,2,10,7,8,6,2,12,7,8,6,2,18,7,8,14,0,19,7,8,31,0,1,7,9,24,13,4,7,9,17,12,19,7,9,24,13,1,7,10,24,13,4,7,10,17,12,14,7,10,8,0,15,7,10,9,0,16,7,10,9,0,17,7,10,9,0,18,7,10,8,0,19,7,10,24,13,1,7,11,31,0,4,7,11,17,12,16,7,11,22,0,18,7,11,9,0,19,7,11,31,0,1,7,12,30,0,2,7,12,31,0,3,7,12,24,13,4,7,12,31,0,5,7,12,30,0,6,7,12,31,0,7,7,12,31,0,13,7,12,31,0,14,7,12,9,0,18,7,12,3,0,19,7,12,30,0,7,7,13,31,0,13,7,13,31,0,14,7,13,9,0,15,7,13,14,0,17,7,13,16,0,18,7,13,9,0,7,7,14,30,0,8,7,14,24,13,9,7,14,24,13,10,7,14,30,0,11,7,14,24,13,12,7,14,24,13,13,7,14,30,0,14,7,14,8,0,15,7,14,9,0,16,7,14,9,0,17,7,14,9,0,18,7,14,8,0,0,8,1,9,5,20,8,1,9,5,1,8,2,30,0,2,8,2,31,0,3,8,2,24,13,4,8,2,31,0,5,8,2,30,0,6,8,2,31,0,7,8,2,24,13,8,8,2,24,13,9,8,2,31,0,10,8,2,30,0,11,8,2,31,0,12,8,2,24,13,13,8,2,24,13,14,8,2,31,0,15,8,2,30,0,16,8,2,31,0,17,8,2,24,13,18,8,2,31,0,19,8,2,30,0,1,8,3,31,0,2,8,3,16,0,18,8,3,16,0,19,8,3,31,0,1,8,4,24,13,2,8,4,16,0,18,8,4,16,0,19,8,4,24,13,1,8,5,24,13,2,8,5,16,0,18,8,5,16,0,19,8,5,24,13,1,8,6,31,0,9,8,6,32,0,19,8,6,31,0,1,8,7,30,0,11,8,7,32,0,19,8,7,30,0,1,8,8,31,0,19,8,8,31,0,1,8,9,24,13,19,8,9,24,13,1,8,10,24,13,14,8,10,8,0,15,8,10,9,0,16,8,10,9,0,17,8,10,9,0,18,8,10,8,0,19,8,10,24,13,1,8,11,31,0,16,8,11,22,0,18,8,11,9,0,19,8,11,31,0,1,8,12,30,0,2,8,12,31,0,3,8,12,24,13,4,8,12,31,0,5,8,12,30,0,6,8,12,31,0,7,8,12,31,0,13,8,12,31,0,14,8,12,9,0,18,8,12,9,0,19,8,12,9,7,0,8,13,9,6,7,8,13,31,0,13,8,13,31,0,14,8,13,9,0,17,8,13,16,0,18,8,13,9,0,20,8,13,9,6,7,8,14,30,0,8,8,14,24,13,9,8,14,24,13,10,8,14,30,0,11,8,14,24,13,12,8,14,24,13,13,8,14,30,0,14,8,14,8,0,15,8,14,9,0,16,8,14,9,0,17,8,14,3,0,18,8,14,8,0,6,8,15,9,7,14,8,15,9,8,16,8,15,9,5,2,9,0,9,7,6,9,0,9,8,14,9,0,9,7,18,9,0,9,8,0,9,1,9,2,1,9,1,33,2,7,9,1,33,2,8,9,1,33,2,9,9,1,33,2,10,9,1,33,2,11,9,1,33,2,12,9,1,33,2,13,9,1,33,2,19,9,1,33,2,20,9,1,9,2,0,9,2,9,5,1,9,2,30,0,2,9,2,29,0,3,9,2,29,0,4,9,2,29,0,5,9,2,30,0,6,9,2,29,0,7,9,2,29,0,8,9,2,29,0,9,9,2,29,0,10,9,2,30,0,11,9,2,29,0,12,9,2,29,0,13,9,2,29,0,14,9,2,29,0,15,9,2,30,0,16,9,2,29,0,17,9,2,29,0,18,9,2,29,0,19,9,2,30,0,20,9,2,9,5,1,9,3,29,0,19,9,3,29,0,1,9,4,29,0,19,9,4,29,0,1,9,5,29,0,19,9,5,29,0,1,9,6,29,0,19,9,6,29,0,1,9,7,30,0,5,9,7,27,12,15,9,7,27,12,19,9,7,30,0,1,9,8,29,0,19,9,8,29,0,1,9,9,29,0,19,9,9,29,0,1,9,10,29,0,14,9,10,8,0,15,9,10,9,0,16,9,10,3,0,17,9,10,9,0,18,9,10,8,0,19,9,10,29,0,1,9,11,29,0,14,9,11,9,0,16,9,11,22,0,18,9,11,9,0,19,9,11,29,0,0,9,12,9,6,1,9,12,30,0,2,9,12,29,0,3,9,12,29,0,4,9,12,29,0,5,9,12,30,0,6,9,12,29,0,7,9,12,29,0,13,9,12,29,0,14,9,12,9,0,18,9,12,28,13,19,9,12,30,0,20,9,12,9,6,0,9,13,9,1,1,9,13,33,1,2,9,13,33,1,3,9,13,33,1,4,9,13,33,1,5,9,13,33,1,6,9,13,33,1,14,9,13,9,0,18,9,13,9,0,19,9,13,33,1,20,9,13,9,1,6,9,14,33,4,7,9,14,30,0,8,9,14,29,0,9,9,14,29,0,10,9,14,29,0,11,9,14,29,0,12,9,14,29,0,13,9,14,30,0,14,9,14,8,0,15,9,14,9,0,16,9,14,28,13,17,9,14,9,0,18,9,14,8,0,6,9,15,9,4,7,9,15,9,7,13,9,15,9,8,14,9,15,9,3,2,10,0,9,4,3,10,0,9,7,5,10,0,9,8,6,10,0,9,3,14,10,0,9,4,15,10,0,9,7,17,10,0,9,8,18,10,0,9,3,2,10,1,33,4,6,10,1,33,3,14,10,1,33,4,18,10,1,33,3,0,10,2,9,2,1,10,2,33,2,2,10,2,33,2,6,10,2,33,2,7,10,2,33,2,8,10,2,33,2,9,10,2,33,2,10,10,2,33,2,11,10,2,33,2,12,10,2,33,2,13,10,2,33,2,14,10,2,33,2,18,10,2,33,2,19,10,2,33,2,20,10,2,9,2,0,10,3,9,5,1,10,3,31,0,5,10,3,29,0,15,10,3,29,0,19,10,3,31,0,20,10,3,9,5,1,10,4,29,0,5,10,4,29,0,15,10,4,29,0,19,10,4,29,0,1,10,5,29,0,5,10,5,29,0,15,10,5,29,0,19,10,5,29,0,1,10,6,29,0,5,10,6,29,0,15,10,6,29,0,19,10,6,29,0,1,10,7,29,0,5,10,7,29,0,15,10,7,29,0,19,10,7,29,0,1,10,8,29,0,5,10,8,29,0,15,10,8,29,0,19,10,8,29,0,1,10,9,29,0,5,10,9,29,0,15,10,9,29,0,19,10,9,29,0,1,10,10,29,0,5,10,10,29,0,14,10,10,8,0,15,10,10,9,0,16,10,10,9,0,17,10,10,9,0,18,10,10,8,0,19,10,10,29,0,0,10,11,9,6,1,10,11,31,0,5,10,11,29,0,14,10,11,9,0,16,10,11,22,0,18,10,11,9,0,19,10,11,31,0,20,10,11,9,6,0,10,12,9,1,1,10,12,33,1,2,10,12,33,1,3,10,12,33,1,4,10,12,33,1,5,10,12,33,1,6,10,12,33,1,7,10,12,33,1,13,10,12,33,1,14,10,12,9,0,18,10,12,28,13,19,10,12,33,1,20,10,12,9,1,7,10,13,33,4,13,10,13,33,3,14,10,13,9,0,18,10,13,3,0,7,10,14,33,4,8,10,14,31,0,9,10,14,31,0,10,10,14,31,0,11,10,14,31,0,12,10,14,31,0,13,10,14,33,3,14,10,14,8,0,15,10,14,9,0,16,10,14,28,13,17,10,14,13,0,18,10,14,8,0,7,10,15,9,4,8,10,15,9,7,12,10,15,9,8,13,10,15,9,3,3,11,0,9,4,5,11,0,9,3,15,11,0,9,4,17,11,0,9,3,3,11,1,33,4,4,11,1,31,0,5,11,1,33,3,15,11,1,33,4,16,11,1,31,0,17,11,1,33,3,3,11,2,33,4,5,11,2,33,3,15,11,2,33,4,17,11,2,33,3,0,11,3,9,2,1,11,3,33,2,2,11,3,33,2,3,11,3,33,2,5,11,3,33,2,6,11,3,33,2,7,11,3,33,2,8,11,3,33,2,9,11,3,33,2,10,11,3,33,2,11,11,3,33,2,12,11,3,33,2,13,11,3,33,2,14,11,3,33,2,15,11,3,33,2,17,11,3,33,2,18,11,3,33,2,19,11,3,33,2,20,11,3,9,2,0,11,4,9,5,1,11,4,31,0,19,11,4,31,0,20,11,4,9,5,1,11,5,31,0,19,11,5,31,0,1,11,6,24,13,19,11,6,24,13,1,11,7,24,13,19,11,7,24,13,1,11,8,24,13,19,11,8,24,13,1,11,9,31,0,19,11,9,31,0,0,11,10,9,6,1,11,10,31,0,14,11,10,8,0,15,11,10,9,0,16,11,10,9,0,17,11,10,9,0,18,11,10,8,0,19,11,10,31,0,20,11,10,9,6,0,11,11,9,1,1,11,11,33,1,2,11,11,33,1,3,11,11,33,1,4,11,11,33,1,5,11,11,33,1,6,11,11,33,1,7,11,11,33,1,8,11,11,33,1,12,11,11,33,1,13,11,11,33,1,14,11,11,9,0,16,11,11,22,0,18,11,11,9,0,19,11,11,33,1,20,11,11,9,1,8,11,12,33,4,12,11,12,33,3,14,11,12,9,0,18,11,12,9,0,8,11,13,33,4,12,11,13,33,3,14,11,13,9,0,18,11,13,9,0,8,11,14,33,4,9,11,14,24,13,10,11,14,24,13,11,11,14,24,13,12,11,14,33,3,14,11,14,8,0,15,11,14,9,0,16,11,14,9,0,17,11,14,9,0,18,11,14,8,0,8,11,15,9,4,9,11,15,9,7,11,11,15,9,8,12,11,15,9,3,4,12,0,9,9,16,12,0,9,9,4,12,1,33,9,16,12,1,33,9,4,12,2,33,9,16,12,2,33,9,4,12,3,33,9,16,12,3,33,9,0,12,4,9,2,1,12,4,33,2,2,12,4,33,2,3,12,4,33,2,4,12,4,33,2,5,12,4,33,2,6,12,4,33,2,7,12,4,33,2,8,12,4,33,2,9,12,4,33,2,10,12,4,33,2,11,12,4,33,2,12,12,4,33,2,13,12,4,33,2,14,12,4,33,2,15,12,4,33,2,16,12,4,33,2,17,12,4,33,2,18,12,4,33,2,19,12,4,33,2,20,12,4,9,2,0,12,5,9,5,1,12,5,31,0,19,12,5,31,0,20,12,5,9,5,1,12,6,24,13,19,12,6,24,13,1,12,7,24,13,19,12,7,24,13,1,12,8,24,13,19,12,8,24,13,0,12,9,9,6,1,12,9,31,0,19,12,9,31,0,20,12,9,9,6,0,12,10,9,1,1,12,10,33,1,2,12,10,33,1,3,12,10,33,1,4,12,10,33,1,5,12,10,33,1,6,12,10,33,1,7,12,10,33,1,8,12,10,33,1,9,12,10,33,1,11,12,10,33,1,12,12,10,33,1,13,12,10,33,1,14,12,10,8,0,15,12,10,9,0,16,12,10,9,0,17,12,10,9,0,18,12,10,8,0,19,12,10,33,1,20,12,10,9,1,9,12,11,33,4,11,12,11,33,3,14,12,11,9,0,16,12,11,22,0,18,12,11,9,0,9,12,12,33,4,11,12,12,33,3,14,12,12,9,0,16,12,12,27,12,18,12,12,9,0,9,12,13,33,4,11,12,13,33,3,14,12,13,13,0,18,12,13,3,0,9,12,14,33,4,10,12,14,31,0,11,12,14,33,3,14,12,14,8,0,15,12,14,9,0,16,12,14,9,0,17,12,14,9,0,18,12,14,8,0,9,12,15,9,4,11,12,15,9,3,0,13,5,9,2,1,13,5,33,2,2,13,5,33,2,3,13,5,33,2,4,13,5,33,2,5,13,5,33,2,6,13,5,33,2,7,13,5,33,2,8,13,5,33,2,9,13,5,33,2,10,13,5,33,2,11,13,5,33,2,12,13,5,33,2,13,13,5,33,2,14,13,5,33,2,15,13,5,33,2,16,13,5,33,2,17,13,5,33,2,18,13,5,33,2,19,13,5,33,2,20,13,5,9,2,0,13,6,9,5,1,13,6,31,0,19,13,6,31,0,20,13,6,9,5,1,13,7,31,0,19,13,7,31,0,0,13,8,9,6,1,13,8,31,0,19,13,8,31,0,20,13,8,9,6,0,13,9,9,1,1,13,9,33,1,2,13,9,33,1,3,13,9,33,1,4,13,9,33,1,5,13,9,33,1,6,13,9,33,1,7,13,9,33,1,8,13,9,33,1,9,13,9,33,1,10,13,9,33,1,11,13,9,33,1,12,13,9,33,1,13,13,9,33,1,14,13,9,33,1,15,13,9,33,1,16,13,9,33,1,17,13,9,33,1,18,13,9,33,1,19,13,9,33,1,20,13,9,9,1,10,13,10,33,9,14,13,10,8,0,15,13,10,8,0,16,13,10,9,0,17,13,10,8,0,18,13,10,8,0,10,13,11,33,9,14,13,11,8,0,15,13,11,6,0,17,13,11,6,0,18,13,11,8,0,10,13,12,33,9,14,13,12,8,0,15,13,12,6,0,16,13,12,6,0,17,13,12,6,0,18,13,12,8,0,10,13,13,33,9,14,13,13,8,0,15,13,13,6,0,16,13,13,6,0,17,13,13,6,0,18,13,13,8,0,10,13,14,33,9,14,13,14,8,0,15,13,14,8,0,16,13,14,8,0,17,13,14,8,0,18,13,14,8,0,10,13,15,9,9,0,14,6,9,2,1,14,6,33,2,2,14,6,33,2,3,14,6,33,2,4,14,6,33,2,5,14,6,33,2,6,14,6,33,2,7,14,6,33,2,8,14,6,33,2,9,14,6,33,2,10,14,6,33,2,11,14,6,33,2,12,14,6,33,2,13,14,6,33,2,14,14,6,33,2,15,14,6,33,2,16,14,6,33,2,17,14,6,33,2,18,14,6,33,2,19,14,6,33,2,20,14,6,9,2,1,14,7,31,0,19,14,7,31,0,0,14,8,9,1,1,14,8,33,1,2,14,8,33,1,3,14,8,33,1,4,14,8,33,1,5,14,8,33,1,6,14,8,33,1,7,14,8,33,1,8,14,8,33,1,9,14,8,33,1,10,14,8,33,1,11,14,8,33,1,12,14,8,33,1,13,14,8,33,1,14,14,8,33,1,15,14,8,33,1,16,14,8,33,1,17,14,8,33,1,18,14,8,33,1,19,14,8,33,1,20,14,8,9,1,14,14,10,8,0,15,14,10,9,0,16,14,10,9,0,17,14,10,9,0,18,14,10,8,0,14,14,11,9,0,16,14,11,22,0,18,14,11,9,0,14,14,12,9,0,18,14,12,9,0,14,14,13,9,0,15,14,13,34,0,16,14,13,34,0,17,14,13,34,0,18,14,13,9,0,14,14,14,8,0,15,14,14,9,0,16,14,14,9,0,17,14,14,9,0,18,14,14,8,0,0,15,7,9,9,1,15,7,33,9,2,15,7,33,9,3,15,7,33,9,4,15,7,33,9,5,15,7,33,9,6,15,7,33,9,7,15,7,33,9,8,15,7,33,9,9,15,7,33,9,10,15,7,33,9,11,15,7,33,9,12,15,7,33,9,13,15,7,33,9,14,15,7,33,9,15,15,7,33,9,16,15,7,33,9,17,15,7,33,9,18,15,7,33,9,19,15,7,33,9,20,15,7,9,9,14,15,10,8,0,15,15,10,35,0,16,15,10,35,0,17,15,10,35,0,18,15,10,8,0,14,15,11,35,0,16,15,11,22,0,18,15,11,35,0,14,15,12,35,0,18,15,12,35,0,14,15,13,35,0,16,15,13,36,0,18,15,13,35,0,14,15,14,8,0,15,15,14,35,0,16,15,14,35,0,17,15,14,35,0,18,15,14,8,0,14,16,10,8,0,15,16,10,35,0,16,16,10,37,0,17,16,10,37,0,18,16,10,8,0,14,16,11,35,0,16,16,11,22,0,18,16,11,35,0,14,16,12,37,0,18,16,12,37,0,14,16,13,37,0,18,16,13,37,0,14,16,14,8,0,15,16,14,35,0,16,16,14,37,0,17,16,14,37,0,18,16,14,8,0,14,17,10,8,0,15,17,10,35,0,16,17,10,37,0,17,17,10,35,0,18,17,10,8,0,14,17,11,35,0,16,17,11,22,0,18,17,11,35,0,14,17,12,37,0,18,17,12,37,0,14,17,13,35,0,18,17,13,35,0,14,17,14,8,0,15,17,14,35,0,16,17,14,37,0,17,17,14,35,0,18,17,14,8,0,14,18,10,8,0,15,18,10,8,0,16,18,10,9,0,17,18,10,8,0,18,18,10,8,0,14,18,11,8,0,16,18,11,22,0,18,18,11,8,0,14,18,12,8,0,16,18,12,27,12,18,18,12,8,0,14,18,13,8,0,18,18,13,8,0,14,18,14,8,0,15,18,14,8,0,16,18,14,8,0,17,18,14,8,0,18,18,14,8,0,14,19,10,8,0,15,19,10,8,0,16,19,10,9,0,17,19,10,8,0,18,19,10,8,0,14,19,11,8,0,15,19,11,8,0,16,19,11,22,0,17,19,11,8,0,18,19,11,8,0,14,19,12,8,0,15,19,12,8,0,16,19,12,8,0,17,19,12,8,0,18,19,12,8,0,14,19,13,8,0,15,19,13,8,0,16,19,13,8,0,17,19,13,8,0,18,19,13,8,0,14,19,14,8,0,15,19,14,8,0,16,19,14,8,0,17,19,14,8,0,18,19,14,8,0,14,20,10,9,0,15,20,10,9,12,16,20,10,9,12,17,20,10,9,12,18,20,10,9,0,14,20,11,9,12,18,20,11,9,12,14,20,12,9,12,18,20,12,9,12,14,20,13,9,12,18,20,13,9,12,14,20,14,9,0,15,20,14,9,12,16,20,14,9,12,17,20,14,9,12,18,20,14,9,0,14,21,10,9,0,18,21,10,9,0,14,21,14,9,0,18,21,14,9,0,14,22,10,9,0,18,22,10,9,0,14,22,14,9,0,18,22,14,9,0,14,23,10,9,0,15,23,10,9,7,17,23,10,9,8,18,23,10,9,0,14,23,11,9,5,18,23,11,9,5,14,23,13,9,6,18,23,13,9,6,14,23,14,9,0,15,23,14,9,7,17,23,14,9,8,18,23,14,9,0,14,24,10,8,0,15,24,10,8,0,16,24,10,8,0,17,24,10,8,0,18,24,10,8,0,14,24,11,8,0,18,24,11,8,0,14,24,12,8,0,16,24,12,38,0,18,24,12,8,0,14,24,13,8,0,18,24,13,8,0,14,24,14,8,0,15,24,14,8,0,16,24,14,8,0,17,24,14,8,0,18,24,14,8,0,13,25,9,9,2,14,25,9,9,2,15,25,9,9,2,16,25,9,9,2,17,25,9,9,2,18,25,9,9,2,19,25,9,9,2,13,25,10,9,4,14,25,10,33,0,15,25,10,33,0,16,25,10,33,0,17,25,10,33,0,18,25,10,33,0,19,25,10,9,3,13,25,11,9,4,14,25,11,33,0,15,25,11,33,0,16,25,11,33,0,17,25,11,33,0,18,25,11,33,0,19,25,11,9,3,13,25,12,9,4,14,25,12,33,0,15,25,12,33,0,17,25,12,33,0,18,25,12,33,0,19,25,12,9,3,13,25,13,9,4,14,25,13,33,0,15,25,13,33,0,16,25,13,33,0,17,25,13,33,0,18,25,13,33,0,19,25,13,9,3,13,25,14,9,4,14,25,14,33,0,15,25,14,33,0,16,25,14,33,0,17,25,14,33,0,18,25,14,33,0,19,25,14,9,3,13,25,15,9,1,14,25,15,9,1,15,25,15,9,1,16,25,15,9,1,17,25,15,9,1,18,25,15,9,1,19,25,15,9,1,14,26,10,33,0,15,26,10,33,0,16,26,10,33,0,17,26,10,33,0,18,26,10,33,0,14,26,11,33,0,18,26,11,33,0,14,26,12,33,0,18,26,12,33,0,14,26,13,33,0,18,26,13,33,0,14,26,14,33,0,15,26,14,33,0,16,26,14,33,0,17,26,14,33,0,18,26,14,33,0,14,27,10,33,2,15,27,10,33,2,16,27,10,33,2,17,27,10,33,2,18,27,10,33,2,14,27,11,33,4,15,27,11,33,0,16,27,11,33,0,17,27,11,33,0,18,27,11,33,3,14,27,12,33,4,15,27,12,33,0,17,27,12,33,0,18,27,12,33,3,14,27,13,33,4,15,27,13,33,0,16,27,13,33,0,17,27,13,33,0,18,27,13,33,3,14,27,14,33,1,15,27,14,33,1,16,27,14,33,1,17,27,14,33,1,18,27,14,33,1,15,28,11,33,0,16,28,11,33,0,17,28,11,33,0,15,28,12,33,0,17,28,12,33,0,15,28,13,33,0,16,28,13,33,0,17,28,13,33,0,15,29,11,33,2,16,29,11,33,2,17,29,11,33,2,15,29,12,33,4,16,29,12,33,0,17,29,12,33,3,15,29,13,33,1,16,29,13,33,1,17,29,13,33,1,16,30,12,39,0,16,31,12,33,12,16,32,12,33,12,16,33,12,40,12]},house:{size:[11,11,11],pal:[["#7f7f7f",0],["#7a797a",0],["#a2824e",0],["#3c2e1a",0],["#4c3319",0],["#86643a",0],["#77492a",0],["#968264",0],["#aad2d9",0],["#6a5c54",1],["#725430",0]],b:[0,0,0,0,0,1,0,0,0,0,2,0,0,0,0,3,0,0,0,0,4,0,0,1,0,5,0,0,1,0,6,0,0,1,0,7,0,0,0,0,8,0,0,0,0,9,0,0,0,0,10,0,0,0,0,0,0,1,0,0,1,0,1,0,0,2,0,1,0,0,3,0,1,0,0,4,0,1,1,0,5,0,1,1,0,6,0,1,1,0,7,0,1,0,0,8,0,1,0,0,9,0,1,0,0,10,0,1,0,0,0,0,2,0,0,1,0,2,0,0,5,0,2,2,0,9,0,2,0,0,10,0,2,0,0,0,0,3,0,0,1,0,3,0,0,4,0,3,2,0,5,0,3,2,0,6,0,3,2,0,9,0,3,0,0,10,0,3,0,0,0,0,4,0,0,1,0,4,0,0,3,0,4,2,0,4,0,4,2,0,5,0,4,2,0,6,0,4,2,0,7,0,4,2,0,9,0,4,0,0,10,0,4,0,0,0,0,5,0,0,1,0,5,0,0,3,0,5,2,0,4,0,5,2,0,5,0,5,2,0,6,0,5,2,0,7,0,5,2,0,9,0,5,0,0,10,0,5,0,0,0,0,6,0,0,1,0,6,0,0,4,0,6,2,0,6,0,6,2,0,9,0,6,0,0,10,0,6,0,0,0,0,7,0,0,1,0,7,0,0,4,0,7,2,0,6,0,7,2,0,9,0,7,0,0,10,0,7,0,0,0,0,8,0,0,1,0,8,0,0,9,0,8,0,0,10,0,8,0,0,0,0,9,0,0,1,0,9,0,0,2,0,9,0,0,3,0,9,0,0,4,0,9,0,0,5,0,9,0,0,6,0,9,0,0,7,0,9,0,0,8,0,9,0,0,9,0,9,0,0,10,0,9,0,0,0,0,10,0,0,1,0,10,0,0,2,0,10,0,0,3,0,10,0,0,4,0,10,0,0,5,0,10,0,0,6,0,10,0,0,7,0,10,0,0,8,0,10,0,0,9,0,10,0,0,10,0,10,0,0,2,1,2,3,0,3,1,2,0,0,4,1,2,0,0,5,1,2,4,14,6,1,2,0,0,7,1,2,0,0,8,1,2,3,0,2,1,3,0,0,3,1,3,5,0,7,1,3,6,0,8,1,3,0,0,2,1,4,0,0,8,1,4,0,0,2,1,5,0,0,8,1,5,0,0,2,1,6,0,0,3,1,6,7,0,5,1,6,7,0,7,1,6,7,0,8,1,6,0,0,2,1,7,0,0,3,1,7,7,0,5,1,7,7,0,7,1,7,7,0,8,1,7,0,0,2,1,8,3,0,3,1,8,0,0,4,1,8,0,0,5,1,8,0,0,6,1,8,0,0,7,1,8,0,0,8,1,8,3,0,2,2,2,3,0,3,2,2,8,13,4,2,2,0,0,5,2,2,4,14,6,2,2,0,0,7,2,2,8,13,8,2,2,3,0,2,2,3,0,0,8,2,3,0,0,2,2,4,8,13,8,2,4,8,13,2,2,5,8,13,8,2,5,8,13,2,2,6,8,13,8,2,6,8,13,2,2,7,0,0,8,2,7,0,0,2,2,8,3,0,3,2,8,0,0,4,2,8,0,0,5,2,8,0,0,6,2,8,0,0,7,2,8,0,0,8,2,8,3,0,5,3,1,9,12,2,3,2,3,0,3,3,2,0,0,4,3,2,0,0,5,3,2,0,0,6,3,2,0,0,7,3,2,0,0,8,3,2,3,0,2,3,3,0,0,8,3,3,0,0,2,3,4,0,0,8,3,4,0,0,2,3,5,0,0,5,3,5,9,12,8,3,5,0,0,2,3,6,0,0,8,3,6,0,0,2,3,7,0,0,8,3,7,0,0,2,3,8,3,0,3,3,8,0,0,4,3,8,0,0,5,3,8,0,0,6,3,8,0,0,7,3,8,0,0,8,3,8,3,0,1,4,1,3,0,2,4,1,7,0,3,4,1,7,0,4,4,1,7,0,5,4,1,7,0,6,4,1,7,0,7,4,1,7,0,8,4,1,7,0,9,4,1,3,0,1,4,2,7,0,2,4,2,2,0,3,4,2,2,0,4,4,2,2,0,5,4,2,2,0,6,4,2,2,0,7,4,2,2,0,8,4,2,2,0,9,4,2,7,0,1,4,3,7,0,2,4,3,2,0,3,4,3,2,0,4,4,3,2,0,5,4,3,2,0,6,4,3,2,0,7,4,3,2,0,8,4,3,2,0,9,4,3,7,0,1,4,4,7,0,2,4,4,2,0,3,4,4,2,0,4,4,4,2,0,5,4,4,2,0,6,4,4,2,0,7,4,4,2,0,8,4,4,2,0,9,4,4,7,0,1,4,5,7,0,2,4,5,2,0,3,4,5,2,0,4,4,5,2,0,5,4,5,2,0,6,4,5,2,0,7,4,5,2,0,8,4,5,2,0,9,4,5,7,0,1,4,6,7,0,2,4,6,2,0,3,4,6,2,0,4,4,6,2,0,5,4,6,2,0,6,4,6,2,0,7,4,6,2,0,8,4,6,2,0,9,4,6,7,0,1,4,7,7,0,2,4,7,2,0,3,4,7,2,0,4,4,7,2,0,5,4,7,2,0,6,4,7,2,0,7,4,7,2,0,8,4,7,2,0,9,4,7,7,0,1,4,8,7,0,2,4,8,2,0,3,4,8,2,0,4,4,8,2,0,5,4,8,2,0,6,4,8,2,0,7,4,8,2,0,8,4,8,2,0,9,4,8,7,0,1,4,9,3,0,2,4,9,7,0,3,4,9,7,0,4,4,9,7,0,5,4,9,7,0,6,4,9,7,0,7,4,9,7,0,8,4,9,7,0,9,4,9,3,0,1,5,1,3,0,2,5,1,7,0,3,5,1,8,13,4,5,1,7,0,5,5,1,7,0,6,5,1,7,0,7,5,1,8,13,8,5,1,7,0,9,5,1,3,0,1,5,2,7,0,9,5,2,7,0,1,5,3,7,0,9,5,3,7,0,1,5,4,8,13,9,5,4,8,13,1,5,5,8,13,9,5,5,8,13,1,5,6,8,13,9,5,6,8,13,1,5,7,7,0,9,5,7,7,0,1,5,8,7,0,9,5,8,7,0,1,5,9,3,0,2,5,9,7,0,3,5,9,8,13,4,5,9,7,0,5,5,9,7,0,6,5,9,7,0,7,5,9,8,13,8,5,9,7,0,9,5,9,3,0,0,6,0,10,2,1,6,0,10,2,2,6,0,10,2,3,6,0,10,2,4,6,0,10,2,5,6,0,10,2,6,6,0,10,2,7,6,0,10,2,8,6,0,10,2,9,6,0,10,2,10,6,0,10,2,0,6,1,10,5,1,6,1,7,0,9,6,1,7,0,10,6,1,10,5,1,6,2,7,0,9,6,2,7,0,1,6,3,7,0,9,6,3,7,0,1,6,4,7,0,9,6,4,7,0,1,6,5,7,0,9,6,5,7,0,1,6,6,7,0,9,6,6,7,0,1,6,7,7,0,9,6,7,7,0,1,6,8,7,0,9,6,8,7,0,0,6,9,10,6,1,6,9,7,0,9,6,9,7,0,10,6,9,10,6,0,6,10,10,1,1,6,10,10,1,2,6,10,10,1,3,6,10,10,1,4,6,10,10,1,5,6,10,10,1,6,6,10,10,1,7,6,10,10,1,8,6,10,10,1,9,6,10,10,1,10,6,10,10,1,0,7,1,10,2,1,7,1,10,2,2,7,1,10,2,3,7,1,10,2,4,7,1,10,2,5,7,1,10,2,6,7,1,10,2,7,7,1,10,2,8,7,1,10,2,9,7,1,10,2,10,7,1,10,2,0,7,2,10,5,1,7,2,7,0,9,7,2,7,0,10,7,2,10,5,1,7,3,7,0,9,7,3,7,0,1,7,4,7,0,9,7,4,7,0,1,7,5,7,0,9,7,5,7,0,1,7,6,7,0,9,7,6,7,0,1,7,7,7,0,9,7,7,7,0,0,7,8,10,6,1,7,8,7,0,9,7,8,7,0,10,7,8,10,6,0,7,9,10,1,1,7,9,10,1,2,7,9,10,1,3,7,9,10,1,4,7,9,10,1,5,7,9,10,1,6,7,9,10,1,7,7,9,10,1,8,7,9,10,1,9,7,9,10,1,10,7,9,10,1,0,8,2,10,2,1,8,2,10,2,2,8,2,10,2,3,8,2,10,2,4,8,2,10,2,5,8,2,10,2,6,8,2,10,2,7,8,2,10,2,8,8,2,10,2,9,8,2,10,2,10,8,2,10,2,0,8,3,10,5,1,8,3,7,0,9,8,3,7,0,10,8,3,10,5,1,8,4,7,0,9,8,4,7,0,1,8,5,7,0,9,8,5,7,0,1,8,6,7,0,9,8,6,7,0,0,8,7,10,6,1,8,7,7,0,9,8,7,7,0,10,8,7,10,6,0,8,8,10,1,1,8,8,10,1,2,8,8,10,1,3,8,8,10,1,4,8,8,10,1,5,8,8,10,1,6,8,8,10,1,7,8,8,10,1,8,8,8,10,1,9,8,8,10,1,10,8,8,10,1,0,9,3,10,2,1,9,3,10,2,2,9,3,10,2,3,9,3,10,2,4,9,3,10,2,5,9,3,10,2,6,9,3,10,2,7,9,3,10,2,8,9,3,10,2,9,9,3,10,2,10,9,3,10,2,0,9,4,10,5,1,9,4,7,0,9,9,4,7,0,10,9,4,10,5,1,9,5,7,0,9,9,5,7,0,0,9,6,10,6,1,9,6,7,0,9,9,6,7,0,10,9,6,10,6,0,9,7,10,1,1,9,7,10,1,2,9,7,10,1,3,9,7,10,1,4,9,7,10,1,5,9,7,10,1,6,9,7,10,1,7,9,7,10,1,8,9,7,10,1,9,9,7,10,1,10,9,7,10,1,0,10,4,10,2,1,10,4,10,2,2,10,4,10,2,3,10,4,10,2,4,10,4,10,2,5,10,4,10,2,6,10,4,10,2,7,10,4,10,2,8,10,4,10,2,9,10,4,10,2,10,10,4,10,2,0,10,5,10,0,1,10,5,10,0,2,10,5,10,0,3,10,5,10,0,4,10,5,10,0,5,10,5,10,0,6,10,5,10,0,7,10,5,10,0,8,10,5,10,0,9,10,5,10,0,10,10,5,10,0,0,10,6,10,1,1,10,6,10,1,2,10,6,10,1,3,10,6,10,1,4,10,6,10,1,5,10,6,10,1,6,10,6,10,1,7,10,6,10,1,8,10,6,10,1,9,10,6,10,1,10,10,6,10,1]},house2:{size:[11,12,11],pal:[["#7f7f7f",0],["#7a797a",0],["#a2824e",0],["#6a5030",0],["#968264",0],["#755e3b",0],["#77492a",0],["#86643a",0],["#aad2d9",0],["#6a5c54",1],["#3a2510",0],["#d1b2a1",0],["#725430",0],["#422b14",0]],b:[0,0,0,0,0,1,0,0,0,0,2,0,0,0,0,3,0,0,0,0,4,0,0,0,0,5,0,0,0,0,6,0,0,0,0,7,0,0,0,0,8,0,0,0,0,9,0,0,0,0,10,0,0,0,0,0,0,1,0,0,1,0,1,1,0,2,0,1,1,0,3,0,1,1,0,4,0,1,1,0,5,0,1,1,0,6,0,1,1,0,7,0,1,1,0,8,0,1,1,0,9,0,1,1,0,10,0,1,0,0,0,0,2,0,0,1,0,2,1,0,5,0,2,2,0,9,0,2,1,0,10,0,2,0,0,0,0,3,0,0,1,0,3,1,0,5,0,3,2,0,6,0,3,2,0,9,0,3,1,0,10,0,3,0,0,0,0,4,0,0,1,0,4,1,0,3,0,4,2,0,4,0,4,2,0,5,0,4,2,0,6,0,4,2,0,9,0,4,1,0,10,0,4,0,0,0,0,5,0,0,1,0,5,1,0,5,0,5,2,0,6,0,5,2,0,9,0,5,1,0,10,0,5,0,0,0,0,6,0,0,1,0,6,1,0,3,0,6,2,0,4,0,6,2,0,5,0,6,2,0,6,0,6,2,0,9,0,6,1,0,10,0,6,0,0,0,0,7,0,0,1,0,7,1,0,5,0,7,2,0,6,0,7,2,0,7,0,7,2,0,9,0,7,1,0,10,0,7,0,0,0,0,8,0,0,1,0,8,1,0,9,0,8,1,0,10,0,8,0,0,0,0,9,0,0,1,0,9,1,0,2,0,9,1,0,3,0,9,1,0,4,0,9,1,0,5,0,9,1,0,6,0,9,1,0,7,0,9,1,0,8,0,9,1,0,9,0,9,1,0,10,0,9,0,0,0,0,10,0,0,1,0,10,0,0,2,0,10,0,0,3,0,10,0,0,4,0,10,0,0,5,0,10,0,0,6,0,10,0,0,7,0,10,0,0,8,0,10,0,0,9,0,10,0,0,10,0,10,0,0,2,1,2,1,0,3,1,2,1,0,4,1,2,1,0,5,1,2,3,14,6,1,2,1,0,7,1,2,1,0,8,1,2,1,0,2,1,3,1,0,3,1,3,4,0,4,1,3,4,0,7,1,3,5,0,8,1,3,1,0,2,1,4,1,0,7,1,4,5,0,8,1,4,1,0,2,1,5,1,0,3,1,5,4,0,4,1,5,4,0,7,1,5,6,0,8,1,5,1,0,2,1,6,1,0,7,1,6,7,0,8,1,6,1,0,2,1,7,1,0,3,1,7,4,0,4,1,7,4,0,8,1,7,1,0,2,1,8,1,0,3,1,8,1,0,4,1,8,1,0,5,1,8,1,0,6,1,8,1,0,7,1,8,1,0,8,1,8,1,0,2,2,2,1,0,3,2,2,8,13,4,2,2,1,0,5,2,2,3,14,6,2,2,1,0,7,2,2,8,13,8,2,2,1,0,2,2,3,8,13,8,2,3,8,13,2,2,4,1,0,8,2,4,1,0,2,2,5,1,0,8,2,5,1,0,2,2,6,1,0,8,2,6,1,0,2,2,7,8,13,8,2,7,8,13,2,2,8,1,0,3,2,8,1,0,4,2,8,1,0,5,2,8,1,0,6,2,8,1,0,7,2,8,1,0,8,2,8,1,0,5,3,1,9,12,2,3,2,1,0,3,3,2,1,0,4,3,2,1,0,5,3,2,1,0,6,3,2,1,0,7,3,2,1,0,8,3,2,1,0,2,3,3,1,0,8,3,3,1,0,2,3,4,1,0,8,3,4,1,0,2,3,5,1,0,5,3,5,9,12,8,3,5,1,0,2,3,6,1,0,8,3,6,1,0,2,3,7,1,0,8,3,7,1,0,2,3,8,1,0,3,3,8,1,0,4,3,8,1,0,5,3,8,1,0,6,3,8,1,0,7,3,8,1,0,8,3,8,1,0,1,4,1,10,0,2,4,1,11,0,3,4,1,11,0,4,4,1,11,0,5,4,1,11,0,6,4,1,11,0,7,4,1,11,0,8,4,1,11,0,9,4,1,10,0,1,4,2,11,0,2,4,2,12,0,3,4,2,12,0,4,4,2,12,0,5,4,2,12,0,6,4,2,12,0,7,4,2,12,0,8,4,2,12,0,9,4,2,11,0,1,4,3,11,0,2,4,3,12,0,3,4,3,12,0,4,4,3,12,0,5,4,3,12,0,6,4,3,12,0,7,4,3,12,0,8,4,3,12,0,9,4,3,11,0,1,4,4,11,0,2,4,4,12,0,3,4,4,12,0,4,4,4,12,0,5,4,4,12,0,6,4,4,12,0,7,4,4,12,0,8,4,4,12,0,9,4,4,11,0,1,4,5,11,0,2,4,5,12,0,3,4,5,12,0,4,4,5,12,0,5,4,5,12,0,6,4,5,12,0,7,4,5,12,0,8,4,5,12,0,9,4,5,11,0,1,4,6,11,0,2,4,6,12,0,3,4,6,12,0,4,4,6,12,0,5,4,6,12,0,6,4,6,12,0,7,4,6,12,0,8,4,6,12,0,9,4,6,11,0,1,4,7,11,0,2,4,7,12,0,3,4,7,12,0,4,4,7,12,0,5,4,7,12,0,6,4,7,12,0,7,4,7,12,0,8,4,7,12,0,9,4,7,11,0,1,4,8,11,0,2,4,8,12,0,3,4,8,12,0,4,4,8,12,0,5,4,8,12,0,6,4,8,12,0,7,4,8,12,0,9,4,8,11,0,1,4,9,10,0,2,4,9,11,0,3,4,9,11,0,4,4,9,11,0,5,4,9,11,0,6,4,9,11,0,7,4,9,11,0,8,4,9,11,0,9,4,9,10,0,1,5,1,10,0,2,5,1,11,0,3,5,1,8,13,4,5,1,11,0,5,5,1,11,0,6,5,1,11,0,7,5,1,8,13,8,5,1,11,0,9,5,1,10,0,1,5,2,11,0,9,5,2,11,0,1,5,3,8,13,3,5,3,4,0,4,5,3,4,0,9,5,3,8,13,1,5,4,11,0,9,5,4,11,0,1,5,5,11,0,3,5,5,4,0,4,5,5,4,0,9,5,5,11,0,1,5,6,11,0,9,5,6,11,0,1,5,7,8,13,3,5,7,4,0,4,5,7,4,0,9,5,7,8,13,1,5,8,11,0,8,5,8,1,0,9,5,8,11,0,1,5,9,10,0,2,5,9,11,0,3,5,9,8,13,4,5,9,11,0,5,5,9,11,0,6,5,9,11,0,7,5,9,8,13,8,5,9,11,0,9,5,9,10,0,1,6,1,10,0,2,6,1,11,0,3,6,1,11,0,4,6,1,11,0,5,6,1,11,0,6,6,1,11,0,7,6,1,11,0,8,6,1,11,0,9,6,1,10,0,1,6,2,11,0,9,6,2,11,0,1,6,3,11,0,9,6,3,11,0,1,6,4,11,0,9,6,4,11,0,1,6,5,11,0,5,6,5,9,12,9,6,5,11,0,1,6,6,11,0,9,6,6,11,0,1,6,7,11,0,9,6,7,11,0,1,6,8,11,0,8,6,8,1,0,9,6,8,11,0,1,6,9,10,0,2,6,9,11,0,3,6,9,11,0,4,6,9,11,0,5,6,9,11,0,6,6,9,11,0,7,6,9,11,0,8,6,9,11,0,9,6,9,10,0,0,7,0,13,4,1,7,0,13,7,9,7,0,13,8,10,7,0,13,3,0,7,1,13,4,1,7,1,11,0,2,7,1,11,0,3,7,1,11,0,4,7,1,11,0,5,7,1,11,0,6,7,1,11,0,7,7,1,11,0,8,7,1,11,0,9,7,1,11,0,10,7,1,13,3,0,7,2,13,4,10,7,2,13,3,0,7,3,13,4,10,7,3,13,3,0,7,4,13,4,10,7,4,13,3,0,7,5,13,4,10,7,5,13,3,0,7,6,13,4,10,7,6,13,3,0,7,7,13,4,10,7,7,13,3,0,7,8,13,4,8,7,8,1,0,10,7,8,13,3,0,7,9,13,4,1,7,9,11,0,2,7,9,11,0,3,7,9,11,0,4,7,9,11,0,5,7,9,11,0,6,7,9,11,0,7,7,9,11,0,8,7,9,11,0,9,7,9,11,0,10,7,9,13,3,0,7,10,13,4,1,7,10,13,7,9,7,10,13,8,10,7,10,13,3,1,8,0,13,4,2,8,0,13,7,8,8,0,13,8,9,8,0,13,3,1,8,1,13,4,2,8,1,11,0,3,8,1,11,0,4,8,1,11,0,5,8,1,8,13,6,8,1,11,0,7,8,1,11,0,8,8,1,11,0,9,8,1,13,3,1,8,2,13,4,9,8,2,13,3,1,8,3,13,4,9,8,3,13,3,1,8,4,13,4,9,8,4,13,3,1,8,5,13,4,9,8,5,13,3,1,8,6,13,4,9,8,6,13,3,1,8,7,13,4,9,8,7,13,3,1,8,8,13,4,8,8,8,1,0,9,8,8,13,3,1,8,9,13,4,2,8,9,11,0,3,8,9,11,0,4,8,9,11,0,5,8,9,11,0,6,8,9,11,0,7,8,9,11,0,8,8,9,11,0,9,8,9,13,3,1,8,10,13,4,2,8,10,13,7,8,8,10,13,8,9,8,10,13,3,2,9,0,13,4,3,9,0,13,7,7,9,0,13,8,8,9,0,13,3,2,9,1,13,4,3,9,1,11,0,4,9,1,11,0,5,9,1,11,0,6,9,1,11,0,7,9,1,11,0,8,9,1,13,3,2,9,2,13,4,8,9,2,13,3,2,9,3,13,4,8,9,3,13,3,2,9,4,13,4,8,9,4,13,3,2,9,5,13,4,8,9,5,13,3,2,9,6,13,4,8,9,6,13,3,2,9,7,13,4,8,9,7,13,3,2,9,8,13,4,8,9,8,1,0,2,9,9,13,4,3,9,9,11,0,4,9,9,11,0,5,9,9,11,0,6,9,9,11,0,7,9,9,11,0,8,9,9,13,3,2,9,10,13,4,3,9,10,13,7,7,9,10,13,8,8,9,10,13,3,3,10,0,13,4,4,10,0,13,7,6,10,0,13,8,7,10,0,13,3,3,10,1,13,4,4,10,1,11,0,5,10,1,11,0,6,10,1,11,0,7,10,1,13,3,3,10,2,13,4,7,10,2,13,3,3,10,3,13,4,7,10,3,13,3,3,10,4,13,4,7,10,4,13,3,3,10,5,13,4,7,10,5,13,3,3,10,6,13,4,7,10,6,13,3,3,10,7,13,4,7,10,7,13,3,3,10,8,13,4,7,10,8,13,3,8,10,8,1,0,3,10,9,13,4,4,10,9,11,0,5,10,9,11,0,6,10,9,11,0,7,10,9,13,3,3,10,10,13,4,4,10,10,13,7,6,10,10,13,8,7,10,10,13,3,4,11,0,13,4,5,11,0,13,0,6,11,0,13,3,4,11,1,13,4,5,11,1,13,0,6,11,1,13,3,4,11,2,13,4,5,11,2,13,0,6,11,2,13,3,4,11,3,13,4,5,11,3,13,0,6,11,3,13,3,4,11,4,13,4,5,11,4,13,0,6,11,4,13,3,4,11,5,13,4,5,11,5,13,0,6,11,5,13,3,4,11,6,13,4,5,11,6,13,0,6,11,6,13,3,4,11,7,13,4,5,11,7,13,0,6,11,7,13,3,4,11,8,13,4,5,11,8,13,0,6,11,8,13,3,8,11,8,1,0,4,11,9,13,4,5,11,9,13,0,6,11,9,13,3,4,11,10,13,4,5,11,10,13,0,6,11,10,13,3]},ware:{size:[15,12,14],pal:[["#464647",0],["#3c2e1a",0],["#725430",0],["#86643a",0],["#77492a",0],["#ad8953",0],["#393a46",0],["#968264",0],["#6a5030",0],["#a58b0c",0],["#422b14",0],["#aad2d9",0],["#d07a30",0],["#6a5c54",1],["#888b87",0]],b:[1,0,1,0,0,2,0,1,0,0,3,0,1,0,0,4,0,1,0,0,5,0,1,0,0,6,0,1,0,0,7,0,1,0,0,8,0,1,0,0,9,0,1,0,0,10,0,1,0,0,11,0,1,0,0,12,0,1,0,0,13,0,1,0,0,1,0,2,0,0,13,0,2,0,0,1,0,3,0,0,13,0,3,0,0,1,0,4,0,0,13,0,4,0,0,1,0,5,0,0,13,0,5,0,0,1,0,6,0,0,13,0,6,0,0,1,0,7,0,0,13,0,7,0,0,1,0,8,0,0,13,0,8,0,0,1,0,9,0,0,13,0,9,0,0,1,0,10,0,0,13,0,10,0,0,1,0,11,0,0,13,0,11,0,0,1,0,12,0,0,2,0,12,0,0,3,0,12,0,0,4,0,12,0,0,10,0,12,0,0,11,0,12,0,0,12,0,12,0,0,13,0,12,0,0,5,0,13,0,0,6,0,13,0,0,7,0,13,0,0,8,0,13,0,0,9,0,13,0,0,2,1,2,1,0,3,1,2,0,0,4,1,2,0,0,5,1,2,0,0,6,1,2,0,0,7,1,2,1,0,8,1,2,0,0,9,1,2,0,0,10,1,2,0,0,11,1,2,0,0,12,1,2,1,0,2,1,3,0,0,5,1,3,2,0,7,1,3,2,0,9,1,3,2,0,12,1,3,0,0,2,1,4,0,0,3,1,4,2,0,4,1,4,2,0,5,1,4,2,0,6,1,4,2,0,7,1,4,2,0,8,1,4,2,0,9,1,4,2,0,10,1,4,2,0,11,1,4,2,0,12,1,4,0,0,2,1,5,1,0,3,1,5,2,0,4,1,5,2,0,5,1,5,2,0,6,1,5,2,0,7,1,5,2,0,8,1,5,2,0,9,1,5,2,0,10,1,5,2,0,11,1,5,2,0,12,1,5,1,0,2,1,6,0,0,3,1,6,2,0,4,1,6,2,0,5,1,6,2,0,6,1,6,2,0,7,1,6,2,0,8,1,6,2,0,9,1,6,2,0,10,1,6,2,0,11,1,6,2,0,12,1,6,0,0,2,1,7,0,0,3,1,7,2,0,4,1,7,2,0,5,1,7,2,0,6,1,7,2,0,7,1,7,2,0,8,1,7,2,0,9,1,7,2,0,10,1,7,2,0,11,1,7,2,0,12,1,7,0,0,2,1,8,0,0,3,1,8,2,0,4,1,8,2,0,5,1,8,2,0,6,1,8,2,0,7,1,8,2,0,8,1,8,2,0,9,1,8,2,0,10,1,8,2,0,11,1,8,2,0,12,1,8,0,0,2,1,9,1,0,6,1,9,0,0,8,1,9,0,0,12,1,9,1,0,2,1,10,2,0,5,1,10,2,0,6,1,10,2,0,7,1,10,2,0,8,1,10,2,0,9,1,10,2,0,12,1,10,2,0,2,1,11,2,0,3,1,11,2,0,4,1,11,2,0,5,1,11,2,0,6,1,11,2,0,7,1,11,2,0,8,1,11,2,0,9,1,11,2,0,10,1,11,2,0,11,1,11,2,0,12,1,11,2,0,2,1,12,2,0,3,1,12,2,0,4,1,12,2,0,5,1,12,2,0,6,1,12,2,0,7,1,12,2,0,8,1,12,2,0,9,1,12,2,0,10,1,12,2,0,11,1,12,2,0,12,1,12,2,0,5,1,13,0,1,6,1,13,0,1,7,1,13,0,1,8,1,13,0,1,9,1,13,0,1,2,2,2,1,0,3,2,2,0,0,4,2,2,0,0,5,2,2,0,0,6,2,2,0,0,7,2,2,1,0,8,2,2,0,0,9,2,2,0,0,10,2,2,0,0,11,2,2,0,0,12,2,2,1,0,2,2,3,0,0,3,2,3,3,0,4,2,3,3,0,6,2,3,4,0,7,2,3,5,0,8,2,3,6,0,10,2,3,3,0,11,2,3,3,0,12,2,3,0,0,2,2,4,0,0,12,2,4,0,0,2,2,5,1,0,3,2,5,7,0,11,2,5,7,0,12,2,5,1,0,2,2,6,0,0,3,2,6,7,0,11,2,6,7,0,12,2,6,0,0,2,2,7,0,0,3,2,7,7,0,11,2,7,7,0,12,2,7,0,0,2,2,8,0,0,12,2,8,0,0,2,2,9,1,0,3,2,9,0,0,4,2,9,0,0,5,2,9,0,0,6,2,9,8,14,7,2,9,1,0,8,2,9,8,14,9,2,9,0,0,10,2,9,0,0,11,2,9,0,0,12,2,9,1,0,3,2,10,9,0,4,2,10,3,0,10,2,10,3,0,11,2,10,9,0,2,2,12,10,12,5,2,12,10,12,9,2,12,10,12,12,2,12,10,12,2,3,2,1,0,3,3,2,11,13,4,3,2,11,13,5,3,2,2,0,6,3,2,2,0,7,3,2,1,0,8,3,2,2,0,9,3,2,2,0,10,3,2,11,13,11,3,2,11,13,12,3,2,1,0,2,3,3,11,13,3,3,3,3,0,4,3,3,3,0,10,3,3,3,0,11,3,3,3,0,12,3,3,11,13,2,3,4,11,13,12,3,4,11,13,2,3,5,1,0,3,3,5,2,9,11,3,5,2,9,12,3,5,1,0,2,3,6,11,13,3,3,6,2,9,11,3,6,2,9,12,3,6,11,13,2,3,7,11,13,3,3,7,2,9,11,3,7,2,9,12,3,7,11,13,2,3,8,11,13,12,3,8,11,13,2,3,9,1,0,3,3,9,11,13,4,3,9,11,13,5,3,9,2,0,6,3,9,8,14,7,3,9,1,0,8,3,9,8,14,9,3,9,2,0,10,3,9,11,13,11,3,9,11,13,12,3,9,1,0,2,3,12,10,12,5,3,12,10,12,9,3,12,10,12,12,3,12,10,12,2,4,2,1,0,3,4,2,11,13,4,4,2,11,13,5,4,2,2,0,6,4,2,2,0,7,4,2,1,0,8,4,2,2,0,9,4,2,2,0,10,4,2,11,13,11,4,2,11,13,12,4,2,1,0,2,4,3,11,13,3,4,3,3,0,4,4,3,3,0,10,4,3,3,0,11,4,3,3,0,12,4,3,11,13,2,4,4,11,13,12,4,4,11,13,2,4,5,1,0,3,4,5,3,0,11,4,5,3,0,12,4,5,1,0,2,4,6,11,13,3,4,6,3,0,11,4,6,3,0,12,4,6,11,13,2,4,7,11,13,3,4,7,3,0,11,4,7,3,0,12,4,7,11,13,2,4,8,11,13,12,4,8,11,13,2,4,9,1,0,3,4,9,11,13,4,4,9,11,13,5,4,9,2,0,6,4,9,12,13,7,4,9,12,13,8,4,9,12,13,9,4,9,2,0,10,4,9,11,13,11,4,9,11,13,12,4,9,1,0,4,4,11,13,12,10,4,11,13,12,2,4,12,10,12,5,4,12,10,12,9,4,12,10,12,12,4,12,10,12,2,5,2,1,0,3,5,2,2,0,4,5,2,2,0,5,5,2,2,0,6,5,2,2,0,7,5,2,1,0,8,5,2,2,0,9,5,2,2,0,10,5,2,2,0,11,5,2,2,0,12,5,2,1,0,2,5,3,2,0,12,5,3,2,0,2,5,4,2,0,12,5,4,2,0,2,5,5,1,0,4,5,5,13,12,10,5,5,13,12,12,5,5,1,0,2,5,6,2,0,12,5,6,2,0,2,5,7,2,0,12,5,7,2,0,2,5,8,2,0,12,5,8,2,0,2,5,9,1,0,3,5,9,2,0,4,5,9,2,0,5,5,9,2,0,6,5,9,2,0,7,5,9,1,0,8,5,9,2,0,9,5,9,2,0,10,5,9,2,0,11,5,9,2,0,12,5,9,1,0,2,5,10,10,10,3,5,10,10,10,4,5,10,10,10,5,5,10,10,10,6,5,10,10,10,7,5,10,10,10,8,5,10,10,10,9,5,10,10,10,10,5,10,10,10,11,5,10,10,10,12,5,10,10,10,2,5,11,10,9,3,5,11,10,9,4,5,11,10,9,5,5,11,10,9,6,5,11,10,9,7,5,11,10,9,8,5,11,10,9,9,5,11,10,9,10,5,11,10,9,11,5,11,10,9,12,5,11,10,9,2,5,12,10,9,3,5,12,10,9,4,5,12,10,9,5,5,12,10,9,6,5,12,10,9,7,5,12,9,0,8,5,12,10,9,9,5,12,10,9,10,5,12,10,9,11,5,12,10,9,12,5,12,10,9,1,6,1,0,2,2,6,1,10,2,3,6,1,10,2,4,6,1,10,2,5,6,1,10,2,6,6,1,10,2,7,6,1,10,2,8,6,1,10,2,9,6,1,10,2,10,6,1,10,2,11,6,1,10,2,12,6,1,10,2,13,6,1,0,2,2,6,2,2,0,12,6,2,2,0,2,6,3,2,0,3,6,3,2,0,4,6,3,2,0,5,6,3,2,0,6,6,3,2,0,7,6,3,2,0,8,6,3,2,0,9,6,3,2,0,10,6,3,2,0,11,6,3,2,0,12,6,3,2,0,2,6,4,2,0,3,6,4,2,0,4,6,4,2,0,5,6,4,2,0,6,6,4,2,0,7,6,4,2,0,8,6,4,2,0,9,6,4,2,0,10,6,4,2,0,11,6,4,2,0,12,6,4,2,0,2,6,5,2,0,3,6,5,2,0,4,6,5,2,0,5,6,5,2,0,6,6,5,2,0,7,6,5,2,0,8,6,5,2,0,9,6,5,2,0,10,6,5,2,0,11,6,5,2,0,12,6,5,2,0,2,6,6,2,0,3,6,6,2,0,4,6,6,2,0,5,6,6,2,0,6,6,6,2,0,7,6,6,2,0,8,6,6,2,0,9,6,6,2,0,10,6,6,2,0,11,6,6,2,0,12,6,6,2,0,2,6,7,2,0,3,6,7,2,0,4,6,7,2,0,5,6,7,2,0,6,6,7,2,0,7,6,7,2,0,8,6,7,2,0,9,6,7,2,0,10,6,7,2,0,11,6,7,2,0,12,6,7,2,0,2,6,8,2,0,3,6,8,2,0,4,6,8,2,0,5,6,8,2,0,6,6,8,2,0,7,6,8,2,0,8,6,8,2,0,9,6,8,2,0,10,6,8,2,0,11,6,8,2,0,12,6,8,2,0,2,6,9,2,0,12,6,9,2,0,1,6,10,0,1,2,6,10,10,1,3,6,10,10,1,4,6,10,10,1,5,6,10,10,1,6,6,10,10,1,7,6,10,10,1,8,6,10,10,1,9,6,10,10,1,10,6,10,10,1,11,6,10,10,1,12,6,10,10,1,13,6,10,0,1,7,6,12,14,12,1,7,2,0,2,2,7,2,10,2,3,7,2,10,2,4,7,2,10,2,5,7,2,10,2,6,7,2,10,2,7,7,2,10,2,8,7,2,10,2,9,7,2,10,2,10,7,2,10,2,11,7,2,10,2,12,7,2,10,2,13,7,2,0,2,2,7,3,2,0,12,7,3,2,0,2,7,4,2,0,12,7,4,2,0,2,7,5,2,0,12,7,5,2,0,2,7,6,2,0,12,7,6,2,0,2,7,7,2,0,12,7,7,2,0,2,7,8,2,0,12,7,8,2,0,1,7,9,0,1,2,7,9,10,1,3,7,9,10,1,4,7,9,10,1,5,7,9,10,1,6,7,9,10,1,7,7,9,10,1,8,7,9,10,1,9,7,9,10,1,10,7,9,10,1,11,7,9,10,1,12,7,9,10,1,13,7,9,0,1,7,7,12,14,12,1,8,3,0,2,2,8,3,10,2,3,8,3,10,2,4,8,3,10,2,5,8,3,10,2,6,8,3,10,2,7,8,3,10,2,8,8,3,10,2,9,8,3,10,2,10,8,3,10,2,11,8,3,10,2,12,8,3,10,2,13,8,3,0,2,2,8,4,2,0,12,8,4,2,0,2,8,5,2,0,12,8,5,2,0,2,8,6,2,0,12,8,6,2,0,2,8,7,2,0,12,8,7,2,0,1,8,8,0,1,2,8,8,10,1,3,8,8,10,1,4,8,8,10,1,5,8,8,10,1,6,8,8,10,1,7,8,8,10,1,8,8,8,10,1,9,8,8,10,1,10,8,8,10,1,11,8,8,10,1,12,8,8,10,1,13,8,8,0,1,7,8,9,1,0,7,8,10,1,0,7,8,11,1,0,7,8,12,1,0,1,9,4,0,2,2,9,4,10,2,3,9,4,10,2,4,9,4,10,2,5,9,4,10,2,6,9,4,10,2,7,9,4,10,2,8,9,4,10,2,9,9,4,10,2,10,9,4,10,2,11,9,4,10,2,12,9,4,10,2,13,9,4,0,2,2,9,5,2,0,12,9,5,2,0,2,9,6,2,0,12,9,6,2,0,1,9,7,0,1,2,9,7,10,1,3,9,7,10,1,4,9,7,10,1,5,9,7,10,1,6,9,7,10,1,7,9,7,10,1,8,9,7,10,1,9,9,7,10,1,10,9,7,10,1,11,9,7,10,1,12,9,7,10,1,13,9,7,0,1,1,10,5,0,2,2,10,5,10,0,3,10,5,10,0,4,10,5,10,0,5,10,5,10,0,6,10,5,10,0,7,10,5,10,0,8,10,5,10,0,9,10,5,10,0,10,10,5,10,0,11,10,5,10,0,12,10,5,10,0,13,10,5,0,2,1,10,6,0,1,2,10,6,10,0,3,10,6,10,0,4,10,6,10,0,5,10,6,10,0,6,10,6,10,0,7,10,6,10,0,8,10,6,10,0,9,10,6,10,0,10,10,6,10,0,11,10,6,10,0,12,10,6,10,0,13,10,6,0,1,1,11,5,0,9,2,11,5,0,9,3,11,5,0,9,4,11,5,0,9,5,11,5,0,9,6,11,5,0,9,7,11,5,0,9,8,11,5,0,9,9,11,5,0,9,10,11,5,0,9,11,11,5,0,9,12,11,5,0,9,13,11,5,0,9,1,11,6,0,9,2,11,6,0,9,3,11,6,0,9,4,11,6,0,9,5,11,6,0,9,6,11,6,0,9,7,11,6,0,9,8,11,6,0,9,9,11,6,0,9,10,11,6,0,9,11,11,6,0,9,12,11,6,0,9,13,11,6,0,9]},square:{size:[13,11,13],pal:[["#7a797a",0],["#7f7f7f",0],["#848685",0],["#74aa4c",0],["#725430",0],["#a58b0c",0],["#86643a",0],["#5a722c",0],["#777677",0],["#fdeb6e",0],["#a02722",0],["#e9ecec",0],["#35399d",0],["#735934",0],["#f8c527",0],["#6a5c54",1],["#464647",0]],b:[0,0,0,0,0,1,0,0,0,0,2,0,0,0,0,3,0,0,0,0,4,0,0,0,0,5,0,0,1,0,6,0,0,1,0,7,0,0,1,0,8,0,0,0,0,9,0,0,0,0,10,0,0,0,0,11,0,0,0,0,12,0,0,0,0,0,0,1,0,0,1,0,1,2,0,3,0,1,2,0,4,0,1,2,0,5,0,1,2,0,6,0,1,2,0,7,0,1,2,0,8,0,1,2,0,9,0,1,2,0,11,0,1,2,0,12,0,1,0,0,0,0,2,0,0,1,0,2,2,0,3,0,2,0,0,4,0,2,0,0,5,0,2,0,0,6,0,2,2,0,7,0,2,0,0,8,0,2,0,0,9,0,2,0,0,11,0,2,2,0,12,0,2,0,0,0,0,3,0,0,1,0,3,2,0,2,0,3,0,0,3,0,3,2,0,4,0,3,2,0,5,0,3,2,0,6,0,3,2,0,7,0,3,2,0,8,0,3,2,0,9,0,3,2,0,10,0,3,0,0,11,0,3,2,0,12,0,3,0,0,0,0,4,0,0,1,0,4,3,0,2,0,4,0,0,3,0,4,2,0,5,0,4,0,0,6,0,4,2,0,7,0,4,0,0,9,0,4,2,0,10,0,4,0,0,11,0,4,3,0,12,0,4,0,0,0,0,5,1,0,1,0,5,2,0,2,0,5,0,0,3,0,5,2,0,4,0,5,0,0,5,0,5,0,0,6,0,5,2,0,7,0,5,0,0,8,0,5,0,0,9,0,5,2,0,10,0,5,0,0,11,0,5,2,0,12,0,5,1,0,0,0,6,1,0,1,0,6,2,0,2,0,6,2,0,3,0,6,2,0,4,0,6,2,0,5,0,6,2,0,7,0,6,2,0,8,0,6,2,0,9,0,6,2,0,10,0,6,2,0,11,0,6,2,0,12,0,6,1,0,0,0,7,1,0,1,0,7,2,0,2,0,7,0,0,3,0,7,2,0,4,0,7,0,0,5,0,7,0,0,6,0,7,2,0,7,0,7,0,0,8,0,7,0,0,9,0,7,2,0,10,0,7,0,0,11,0,7,2,0,12,0,7,1,0,0,0,8,0,0,1,0,8,3,0,2,0,8,0,0,3,0,8,2,0,5,0,8,0,0,6,0,8,2,0,7,0,8,0,0,9,0,8,2,0,10,0,8,0,0,11,0,8,3,0,12,0,8,0,0,0,0,9,0,0,1,0,9,2,0,2,0,9,0,0,3,0,9,2,0,4,0,9,2,0,5,0,9,2,0,6,0,9,2,0,7,0,9,2,0,8,0,9,2,0,9,0,9,2,0,10,0,9,0,0,11,0,9,2,0,12,0,9,0,0,0,0,10,0,0,1,0,10,2,0,3,0,10,0,0,4,0,10,0,0,5,0,10,0,0,6,0,10,2,0,7,0,10,0,0,8,0,10,0,0,9,0,10,0,0,11,0,10,2,0,12,0,10,0,0,0,0,11,0,0,1,0,11,2,0,3,0,11,2,0,4,0,11,2,0,5,0,11,2,0,6,0,11,2,0,7,0,11,2,0,8,0,11,2,0,9,0,11,2,0,11,0,11,2,0,12,0,11,0,0,0,0,12,0,0,1,0,12,0,0,2,0,12,0,0,3,0,12,0,0,4,0,12,0,0,5,0,12,1,0,6,0,12,1,0,7,0,12,1,0,8,0,12,0,0,9,0,12,0,0,10,0,12,0,0,11,0,12,0,0,12,0,12,0,0,1,1,1,4,12,2,1,1,5,0,3,1,1,4,12,4,1,1,0,12,8,1,1,0,12,9,1,1,4,12,10,1,1,5,0,11,1,1,4,12,2,1,2,6,0,10,1,2,6,0,1,1,3,4,12,3,1,3,4,12,9,1,3,4,12,11,1,3,4,12,1,1,4,7,0,4,1,4,0,0,8,1,4,0,0,11,1,4,7,0,5,1,5,0,9,6,1,5,0,9,7,1,5,0,9,5,1,6,0,9,6,1,6,8,0,7,1,6,0,9,5,1,7,0,9,6,1,7,0,9,7,1,7,0,9,1,1,8,7,0,4,1,8,0,0,8,1,8,0,0,11,1,8,7,0,1,1,9,4,12,3,1,9,4,12,9,1,9,4,12,11,1,9,4,12,2,1,10,6,0,10,1,10,6,0,1,1,11,4,12,2,1,11,5,0,3,1,11,4,12,4,1,11,0,12,8,1,11,0,12,9,1,11,4,12,10,1,11,5,0,11,1,11,4,12,1,2,1,4,12,3,2,1,4,12,4,2,1,4,12,8,2,1,4,12,9,2,1,4,12,11,2,1,4,12,1,2,3,4,12,3,2,3,4,12,9,2,3,4,12,11,2,3,4,12,4,2,4,0,12,8,2,4,0,12,6,2,6,9,0,4,2,8,0,12,8,2,8,0,12,1,2,9,4,12,3,2,9,4,12,9,2,9,4,12,11,2,9,4,12,1,2,11,4,12,3,2,11,4,12,4,2,11,4,12,8,2,11,4,12,9,2,11,4,12,11,2,11,4,12,1,3,1,10,0,2,3,1,11,0,3,3,1,10,0,4,3,1,4,12,8,3,1,4,12,9,3,1,12,0,10,3,1,11,0,11,3,1,12,0,1,3,2,11,0,2,3,2,10,0,3,3,2,11,0,9,3,2,11,0,10,3,2,12,0,11,3,2,11,0,1,3,3,10,0,2,3,3,11,0,3,3,3,10,0,9,3,3,12,0,10,3,3,11,0,11,3,3,12,0,4,3,4,13,0,8,3,4,13,0,4,3,8,13,0,8,3,8,13,0,1,3,9,14,0,2,3,9,11,0,3,3,9,14,0,9,3,9,10,0,10,3,9,11,0,11,3,9,10,0,1,3,10,11,0,2,3,10,14,0,3,3,10,11,0,9,3,10,11,0,10,3,10,10,0,11,3,10,11,0,1,3,11,14,0,2,3,11,11,0,3,3,11,14,0,4,3,11,4,12,8,3,11,4,12,9,3,11,10,0,10,3,11,11,0,11,3,11,10,0,4,4,1,15,12,8,4,1,15,12,4,4,4,13,0,5,4,4,4,7,6,4,4,15,12,7,4,4,4,8,8,4,4,13,0,4,4,5,4,5,8,4,5,4,5,4,4,6,15,12,8,4,6,15,12,4,4,7,4,6,8,4,7,4,6,4,4,8,13,0,5,4,8,4,7,6,4,8,15,12,7,4,8,4,8,8,4,8,13,0,4,4,11,15,12,8,4,11,15,12,4,5,4,4,0,5,5,4,4,10,6,5,4,4,10,7,5,4,4,10,8,5,4,4,0,4,5,5,4,10,8,5,5,4,10,4,5,6,4,10,8,5,6,4,10,4,5,7,4,10,8,5,7,4,10,4,5,8,4,0,5,5,8,4,10,6,5,8,4,10,7,5,8,4,10,8,5,8,4,0,4,6,4,16,2,5,6,4,16,2,6,6,4,16,2,7,6,4,16,2,8,6,4,16,2,4,6,5,16,4,8,6,5,16,3,4,6,6,16,4,8,6,6,16,3,4,6,7,16,4,8,6,7,16,3,4,6,8,16,1,5,6,8,16,1,6,6,8,16,1,7,6,8,16,1,8,6,8,16,1,5,7,5,16,2,6,7,5,16,2,7,7,5,16,2,5,7,6,16,4,6,7,6,16,0,7,7,6,16,3,5,7,7,16,1,6,7,7,16,1,7,7,7,16,1,6,8,6,0,12,6,9,6,15,12]},station:{size:[23,14,15],pal:[["#837f7e",0],["#422b14",0],["#af1805",0],["#7a797a",0],["#74aa4c",0],["#7d6f58",0],["#896d4a",0],["#484849",0],["#848685",0],["#725430",0],["#588c3c",0],["#968264",0],["#6a5030",0],["#755e3b",0],["#ad8953",0],["#675743",0],["#86643a",0],["#a02722",0],["#77492a",0],["#a58b0c",0],["#735934",0],["#966153",0],["#6193d0",0],["#aad2d9",0],["#6a5c54",1],["#fdeb6e",0],["#363637",0],["#d1b2a1",0],["#ab4f2c",0],["#777677",0],["#f6d03d",0],["#888b87",0]],b:[0,0,0,0,0,1,0,0,0,0,2,0,0,0,0,3,0,0,0,0,4,0,0,0,0,5,0,0,0,0,6,0,0,0,0,7,0,0,0,0,8,0,0,0,0,9,0,0,0,0,10,0,0,0,0,11,0,0,0,0,12,0,0,0,0,13,0,0,0,0,14,0,0,0,0,15,0,0,0,0,16,0,0,0,0,17,0,0,0,0,18,0,0,0,0,19,0,0,0,0,20,0,0,0,0,21,0,0,0,0,22,0,0,0,0,0,0,1,0,0,1,0,1,1,0,2,0,1,0,0,3,0,1,0,0,4,0,1,1,0,5,0,1,0,0,6,0,1,0,0,7,0,1,1,0,8,0,1,0,0,9,0,1,0,0,10,0,1,1,0,11,0,1,0,0,12,0,1,0,0,13,0,1,1,0,14,0,1,0,0,15,0,1,0,0,16,0,1,1,0,17,0,1,0,0,18,0,1,0,0,19,0,1,1,0,20,0,1,0,0,21,0,1,0,0,22,0,1,0,0,0,0,2,0,0,1,0,2,1,0,2,0,2,0,0,3,0,2,0,0,4,0,2,1,0,5,0,2,2,0,6,0,2,0,0,7,0,2,1,0,8,0,2,0,0,9,0,2,0,0,10,0,2,1,0,11,0,2,2,0,12,0,2,0,0,13,0,2,1,0,14,0,2,0,0,15,0,2,0,0,16,0,2,1,0,17,0,2,2,0,18,0,2,0,0,19,0,2,1,0,20,0,2,0,0,21,0,2,0,0,22,0,2,0,0,0,0,3,0,0,1,0,3,1,0,2,0,3,0,0,3,0,3,0,0,4,0,3,1,0,5,0,3,0,0,6,0,3,0,0,7,0,3,1,0,8,0,3,0,0,9,0,3,0,0,10,0,3,1,0,11,0,3,0,0,12,0,3,0,0,13,0,3,1,0,14,0,3,0,0,15,0,3,0,0,16,0,3,1,0,17,0,3,0,0,18,0,3,0,0,19,0,3,1,0,20,0,3,0,0,21,0,3,0,0,22,0,3,0,0,0,0,4,0,0,1,0,4,3,0,2,0,4,3,0,3,0,4,3,0,4,0,4,3,0,5,0,4,3,0,6,0,4,3,0,7,0,4,3,0,8,0,4,3,0,9,0,4,3,0,10,0,4,3,0,11,0,4,3,0,12,0,4,3,0,13,0,4,3,0,14,0,4,3,0,15,0,4,3,0,16,0,4,3,0,17,0,4,3,0,18,0,4,3,0,19,0,4,3,0,20,0,4,3,0,21,0,4,3,0,22,0,4,0,0,1,0,5,3,0,21,0,5,3,0,0,0,6,3,0,22,0,6,3,0,0,0,7,3,0,22,0,7,3,0,0,0,8,3,0,22,0,8,3,0,1,0,9,3,0,21,0,9,3,0,1,0,10,3,0,21,0,10,3,0,1,0,11,3,0,21,0,11,3,0,1,0,12,3,0,21,0,12,3,0,1,0,13,3,0,2,0,13,3,0,3,0,13,3,0,4,0,13,3,0,5,0,13,3,0,17,0,13,3,0,18,0,13,3,0,19,0,13,3,0,20,0,13,3,0,21,0,13,3,0,6,0,14,4,0,7,0,14,4,0,8,0,14,4,0,9,0,14,3,0,10,0,14,3,0,11,0,14,3,0,12,0,14,3,0,13,0,14,3,0,14,0,14,4,0,15,0,14,4,0,16,0,14,4,0,0,1,2,5,11,1,1,2,5,11,2,1,2,5,11,3,1,2,5,11,4,1,2,6,11,5,1,2,6,11,6,1,2,6,11,7,1,2,5,11,8,1,2,5,11,9,1,2,5,11,10,1,2,6,11,11,1,2,6,11,12,1,2,6,11,13,1,2,5,11,14,1,2,5,11,15,1,2,5,11,16,1,2,6,11,17,1,2,6,11,18,1,2,6,11,19,1,2,5,11,20,1,2,5,11,21,1,2,5,11,22,1,2,5,11,1,1,5,7,0,2,1,5,7,0,3,1,5,7,0,4,1,5,7,0,5,1,5,7,0,6,1,5,7,0,7,1,5,7,0,8,1,5,7,0,9,1,5,7,0,10,1,5,7,0,11,1,5,7,0,12,1,5,7,0,13,1,5,7,0,14,1,5,7,0,15,1,5,7,0,16,1,5,7,0,17,1,5,7,0,18,1,5,7,0,19,1,5,7,0,20,1,5,7,0,21,1,5,7,0,0,1,6,3,4,1,1,6,8,0,2,1,6,8,0,3,1,6,8,0,4,1,6,8,0,5,1,6,8,0,6,1,6,8,0,7,1,6,8,0,8,1,6,8,0,9,1,6,8,0,10,1,6,8,0,11,1,6,8,0,12,1,6,8,0,13,1,6,8,0,14,1,6,8,0,15,1,6,8,0,16,1,6,8,0,17,1,6,8,0,18,1,6,8,0,19,1,6,8,0,20,1,6,8,0,21,1,6,8,0,22,1,6,3,3,0,1,7,3,4,1,1,7,8,0,2,1,7,3,0,3,1,7,8,0,4,1,7,3,0,5,1,7,8,0,6,1,7,3,0,7,1,7,8,0,8,1,7,3,0,9,1,7,8,0,10,1,7,3,0,11,1,7,8,0,12,1,7,3,0,13,1,7,8,0,14,1,7,3,0,15,1,7,8,0,16,1,7,3,0,17,1,7,8,0,18,1,7,3,0,19,1,7,8,0,20,1,7,3,0,21,1,7,8,0,22,1,7,3,3,0,1,8,3,4,1,1,8,8,0,2,1,8,8,0,3,1,8,8,0,4,1,8,8,0,5,1,8,8,0,6,1,8,8,0,7,1,8,8,0,8,1,8,8,0,9,1,8,8,0,10,1,8,8,0,11,1,8,8,0,12,1,8,8,0,13,1,8,8,0,14,1,8,8,0,15,1,8,8,0,16,1,8,8,0,17,1,8,8,0,18,1,8,8,0,19,1,8,8,0,20,1,8,8,0,21,1,8,8,0,22,1,8,3,3,1,1,9,8,0,2,1,9,8,0,3,1,9,8,0,6,1,9,8,0,16,1,9,8,0,19,1,9,8,0,20,1,9,8,0,21,1,9,8,0,1,1,10,8,0,2,1,10,8,0,3,1,10,8,0,6,1,10,9,0,7,1,10,9,0,8,1,10,9,0,9,1,10,9,0,10,1,10,9,0,11,1,10,9,0,12,1,10,9,0,13,1,10,9,0,15,1,10,9,0,16,1,10,9,0,17,1,10,9,0,20,1,10,8,0,21,1,10,8,0,1,1,11,8,0,2,1,11,8,0,3,1,11,8,0,5,1,11,9,0,6,1,11,9,0,7,1,11,9,0,8,1,11,9,0,9,1,11,9,0,10,1,11,9,0,11,1,11,9,0,12,1,11,9,0,13,1,11,9,0,14,1,11,9,0,15,1,11,9,0,16,1,11,9,0,17,1,11,9,0,21,1,11,8,0,1,1,12,8,0,2,1,12,8,0,3,1,12,8,0,5,1,12,9,0,6,1,12,9,0,7,1,12,9,0,8,1,12,9,0,9,1,12,9,0,10,1,12,9,0,11,1,12,9,0,12,1,12,9,0,13,1,12,9,0,14,1,12,9,0,15,1,12,9,0,16,1,12,9,0,21,1,12,8,0,1,1,13,8,0,2,1,13,8,0,3,1,13,8,0,4,1,13,8,0,5,1,13,8,0,6,1,13,8,0,7,1,13,8,0,8,1,13,8,0,9,1,13,8,0,10,1,13,8,0,11,1,13,8,0,12,1,13,8,0,13,1,13,8,0,14,1,13,8,0,15,1,13,8,0,16,1,13,8,0,17,1,13,8,0,18,1,13,8,0,19,1,13,8,0,20,1,13,8,0,21,1,13,8,0,6,1,14,10,0,7,1,14,10,0,8,1,14,10,0,9,1,14,3,1,10,1,14,3,1,11,1,14,3,1,12,1,14,3,1,13,1,14,3,1,14,1,14,10,0,15,1,14,10,0,16,1,14,10,0,1,2,5,3,12,21,2,5,3,12,2,2,6,3,12,6,2,6,3,12,11,2,6,3,12,16,2,6,3,12,20,2,6,3,12,3,2,8,9,2,4,2,8,9,2,8,2,8,11,12,10,2,8,3,10,11,2,8,3,10,12,2,8,3,10,14,2,8,11,12,18,2,8,9,2,19,2,8,9,2,1,2,9,3,12,4,2,9,3,0,5,2,9,3,0,6,2,9,12,14,7,2,9,3,0,8,2,9,3,0,9,2,9,3,0,10,2,9,3,0,11,2,9,3,0,12,2,9,3,0,13,2,9,3,0,14,2,9,3,0,15,2,9,3,0,16,2,9,12,14,17,2,9,3,0,18,2,9,3,0,21,2,9,3,12,1,2,10,3,12,4,2,10,3,0,5,2,10,13,0,8,2,10,11,12,10,2,10,9,10,11,2,10,9,10,12,2,10,9,10,13,2,10,14,0,14,2,10,15,0,18,2,10,3,0,19,2,10,16,0,20,2,10,11,0,21,2,10,3,12,1,2,11,3,12,4,2,11,3,0,10,2,11,17,11,11,2,11,17,11,12,2,11,17,11,18,2,11,3,0,19,2,11,18,0,20,2,11,16,0,21,2,11,3,12,1,2,12,3,12,4,2,12,3,0,5,2,12,9,1,6,2,12,9,1,7,2,12,9,1,8,2,12,9,1,10,2,12,17,11,11,2,12,17,11,12,2,12,17,11,15,2,12,11,0,17,2,12,16,0,18,2,12,3,0,19,2,12,19,0,20,2,12,19,0,21,2,12,3,12,1,2,13,3,12,2,2,13,3,12,3,2,13,3,12,4,2,13,3,0,5,2,13,3,0,6,2,13,3,0,7,2,13,3,0,8,2,13,3,0,9,2,13,3,0,10,2,13,3,0,11,2,13,12,14,12,2,13,3,0,13,2,13,3,0,14,2,13,3,0,15,2,13,3,0,16,2,13,3,0,17,2,13,3,0,18,2,13,3,0,19,2,13,3,12,20,2,13,3,12,21,2,13,3,12,1,3,5,9,12,21,3,5,9,12,2,3,6,20,0,6,3,6,20,0,11,3,6,20,0,16,3,6,20,0,20,3,6,20,0,4,3,9,20,0,5,3,9,21,0,6,3,9,12,14,7,3,9,22,13,8,3,9,22,13,9,3,9,20,0,10,3,9,23,13,12,3,9,23,13,13,3,9,20,0,14,3,9,22,13,15,3,9,22,13,16,3,9,12,14,17,3,9,21,0,18,3,9,20,0,4,3,10,22,13,5,3,10,13,0,18,3,10,22,13,4,3,11,22,13,18,3,11,22,13,4,3,12,22,13,18,3,12,22,13,4,3,13,20,0,5,3,13,21,0,6,3,13,22,13,7,3,13,22,13,8,3,13,21,0,9,3,13,20,0,10,3,13,22,13,11,3,13,12,14,12,3,13,22,13,13,3,13,20,0,14,3,13,21,0,15,3,13,22,13,16,3,13,22,13,17,3,13,21,0,18,3,13,20,0,1,4,5,9,12,21,4,5,9,12,2,4,6,20,0,3,4,6,9,7,4,4,6,24,12,5,4,6,9,8,6,4,6,20,0,7,4,6,9,7,8,4,6,25,0,9,4,6,24,12,10,4,6,9,8,11,4,6,20,0,12,4,6,9,7,13,4,6,24,12,15,4,6,9,8,16,4,6,20,0,17,4,6,9,7,18,4,6,24,12,19,4,6,9,8,20,4,6,20,0,4,4,9,20,0,5,4,9,21,0,6,4,9,21,0,7,4,9,22,13,8,4,9,22,13,9,4,9,20,0,10,4,9,21,0,11,4,9,21,0,12,4,9,21,0,13,4,9,20,0,14,4,9,22,13,15,4,9,22,13,16,4,9,21,0,17,4,9,21,0,18,4,9,20,0,4,4,10,22,13,5,4,10,13,0,18,4,10,22,13,4,4,11,22,13,18,4,11,22,13,4,4,12,22,13,18,4,12,22,13,4,4,13,20,0,5,4,13,21,0,6,4,13,22,13,7,4,13,22,13,8,4,13,21,0,9,4,13,20,0,10,4,13,21,0,11,4,13,21,0,12,4,13,21,0,13,4,13,20,0,14,4,13,21,0,15,4,13,22,13,16,4,13,22,13,17,4,13,21,0,18,4,13,20,0,1,5,5,9,12,2,5,5,26,9,3,5,5,26,9,4,5,5,26,9,5,5,5,26,9,6,5,5,26,9,7,5,5,26,9,8,5,5,26,9,9,5,5,26,9,10,5,5,26,9,11,5,5,26,9,12,5,5,26,9,13,5,5,26,9,14,5,5,26,9,15,5,5,26,9,16,5,5,26,9,17,5,5,26,9,18,5,5,26,9,19,5,5,26,9,20,5,5,26,9,21,5,5,9,12,2,5,6,20,0,3,5,6,20,0,4,5,6,20,0,5,5,6,20,0,6,5,6,20,0,7,5,6,20,0,8,5,6,20,0,9,5,6,20,0,10,5,6,20,0,11,5,6,20,0,12,5,6,20,0,13,5,6,20,0,14,5,6,20,0,15,5,6,20,0,16,5,6,20,0,17,5,6,20,0,18,5,6,20,0,19,5,6,20,0,20,5,6,20,0,4,5,9,20,0,5,5,9,27,0,6,5,9,27,0,7,5,9,27,0,8,5,9,27,0,9,5,9,20,0,10,5,9,27,0,11,5,9,27,0,12,5,9,27,0,13,5,9,20,0,14,5,9,27,0,15,5,9,27,0,16,5,9,27,0,17,5,9,27,0,18,5,9,20,0,4,5,10,27,0,18,5,10,27,0,4,5,11,27,0,7,5,11,24,12,11,5,11,24,12,15,5,11,24,12,18,5,11,27,0,4,5,12,27,0,18,5,12,27,0,4,5,13,20,0,5,5,13,27,0,6,5,13,27,0,7,5,13,27,0,8,5,13,27,0,9,5,13,20,0,10,5,13,27,0,11,5,13,27,0,12,5,13,27,0,13,5,13,20,0,14,5,13,27,0,15,5,13,27,0,16,5,13,27,0,17,5,13,27,0,18,5,13,20,0,9,5,14,24,12,13,5,14,24,12,1,6,5,28,12,21,6,5,24,12,2,6,6,26,9,3,6,6,26,9,4,6,6,26,9,5,6,6,26,9,6,6,6,26,9,7,6,6,26,9,8,6,6,26,9,9,6,6,26,9,10,6,6,26,9,11,6,6,26,9,12,6,6,26,9,13,6,6,26,9,14,6,6,26,9,15,6,6,26,9,16,6,6,26,9,17,6,6,26,9,18,6,6,26,9,19,6,6,26,9,20,6,6,26,9,2,6,7,26,10,3,6,7,26,10,4,6,7,26,10,5,6,7,26,10,6,6,7,26,10,7,6,7,26,10,8,6,7,26,10,9,6,7,26,10,10,6,7,26,10,11,6,7,26,10,12,6,7,26,10,13,6,7,26,10,14,6,7,26,10,15,6,7,26,10,16,6,7,26,10,17,6,7,26,10,18,6,7,26,10,19,6,7,26,10,20,6,7,26,10,3,6,8,3,2,4,6,8,26,2,5,6,8,26,2,6,6,8,26,2,7,6,8,26,2,8,6,8,26,2,9,6,8,26,2,10,6,8,3,10,11,6,8,3,10,12,6,8,3,10,13,6,8,26,2,14,6,8,26,2,15,6,8,26,2,16,6,8,26,2,17,6,8,26,2,18,6,8,26,2,19,6,8,3,2,4,6,9,27,0,9,6,9,3,0,10,6,9,3,0,11,6,9,3,0,12,6,9,3,0,13,6,9,3,0,18,6,9,27,0,4,6,10,27,0,5,6,10,9,0,6,6,10,9,0,7,6,10,9,0,8,6,10,9,0,9,6,10,27,0,10,6,10,27,0,11,6,10,27,0,12,6,10,27,0,13,6,10,27,0,14,6,10,9,0,15,6,10,9,0,16,6,10,9,0,17,6,10,9,0,18,6,10,27,0,4,6,11,27,0,5,6,11,9,0,6,6,11,9,0,7,6,11,9,0,8,6,11,9,0,9,6,11,27,0,10,6,11,27,0,11,6,11,27,0,12,6,11,27,0,13,6,11,27,0,14,6,11,9,0,15,6,11,9,0,16,6,11,9,0,17,6,11,9,0,18,6,11,27,0,4,6,12,27,0,5,6,12,9,0,6,6,12,9,0,7,6,12,9,0,8,6,12,9,0,9,6,12,3,0,10,6,12,3,0,11,6,12,3,0,12,6,12,3,0,13,6,12,3,0,14,6,12,9,0,15,6,12,9,0,16,6,12,21,0,17,6,12,9,0,18,6,12,27,0,4,6,13,27,0,10,6,13,3,10,11,6,13,3,10,12,6,13,3,10,18,6,13,27,0,3,6,14,3,1,4,6,14,26,1,5,6,14,26,1,6,6,14,26,1,7,6,14,26,1,8,6,14,26,1,9,6,14,26,1,10,6,14,26,1,11,6,14,26,1,12,6,14,26,1,13,6,14,26,1,14,6,14,26,1,15,6,14,26,1,16,6,14,26,1,17,6,14,26,1,18,6,14,26,1,19,6,14,3,1,2,7,8,26,9,9,7,8,3,12,13,7,8,3,12,20,7,8,26,9,3,7,9,3,2,4,7,9,26,2,5,7,9,26,2,6,7,9,26,2,7,7,9,26,2,8,7,9,26,2,9,7,9,3,0,10,7,9,20,0,11,7,9,22,13,12,7,9,20,0,13,7,9,3,0,14,7,9,26,2,15,7,9,26,2,16,7,9,26,2,17,7,9,26,2,18,7,9,26,2,19,7,9,3,2,4,7,10,27,0,9,7,10,27,0,13,7,10,27,0,18,7,10,27,0,4,7,11,27,0,9,7,11,27,0,13,7,11,27,0,18,7,11,27,0,4,7,12,27,0,9,7,12,3,0,10,7,12,20,0,11,7,12,22,13,12,7,12,20,0,13,7,12,3,0,16,7,12,21,0,18,7,12,27,0,3,7,13,3,1,4,7,13,26,1,5,7,13,26,1,6,7,13,26,1,7,7,13,26,1,8,7,13,26,1,9,7,13,3,12,10,7,13,26,1,11,7,13,26,1,12,7,13,26,1,13,7,13,3,12,14,7,13,26,1,15,7,13,26,1,16,7,13,26,1,17,7,13,26,1,18,7,13,26,1,19,7,13,3,1,9,8,8,3,12,13,8,8,3,12,9,8,9,3,0,10,8,9,20,0,11,8,9,22,13,12,8,9,20,0,13,8,9,3,0,3,8,10,3,2,4,8,10,26,2,5,8,10,26,2,6,8,10,26,2,7,8,10,26,2,8,8,10,26,2,9,8,10,22,13,13,8,10,22,13,14,8,10,26,2,15,8,10,26,2,16,8,10,26,2,17,8,10,26,2,18,8,10,26,2,19,8,10,3,2,4,8,11,27,0,9,8,11,22,13,13,8,11,22,13,18,8,11,27,0,3,8,12,3,1,4,8,12,26,1,5,8,12,26,1,6,8,12,26,1,7,8,12,26,1,8,8,12,26,1,9,8,12,3,0,10,8,12,20,0,11,8,12,22,13,12,8,12,20,0,13,8,12,3,0,14,8,12,26,1,15,8,12,26,1,16,8,12,21,0,17,8,12,26,1,18,8,12,26,1,19,8,12,3,1,9,8,13,3,12,13,8,13,3,12,9,9,8,3,12,13,9,8,3,12,9,9,9,3,0,10,9,9,29,0,11,9,9,30,0,12,9,9,29,0,13,9,9,3,0,9,9,10,22,13,13,9,10,22,13,3,9,11,3,9,4,9,11,26,9,5,9,11,26,9,6,9,11,26,9,7,9,11,26,9,8,9,11,26,9,9,9,11,22,13,13,9,11,22,13,14,9,11,26,9,15,9,11,26,9,16,9,11,26,9,17,9,11,26,9,18,9,11,26,9,19,9,11,3,9,9,9,12,3,0,10,9,12,29,0,11,9,12,30,0,12,9,12,29,0,13,9,12,3,0,16,9,12,21,0,9,9,13,3,12,13,9,13,3,12,8,10,8,3,4,9,10,8,3,7,13,10,8,3,8,14,10,8,3,3,8,10,9,26,4,9,10,9,3,0,10,10,9,27,0,11,10,9,29,0,12,10,9,27,0,13,10,9,3,0,14,10,9,26,3,8,10,10,26,4,9,10,10,27,0,10,10,10,27,0,11,10,10,27,0,12,10,10,27,0,13,10,10,27,0,14,10,10,26,3,8,10,11,26,4,9,10,11,27,0,10,10,11,27,0,11,10,11,27,0,12,10,11,27,0,13,10,11,27,0,14,10,11,26,3,8,10,12,26,4,9,10,12,3,0,10,10,12,27,0,11,10,12,29,0,12,10,12,27,0,13,10,12,3,0,14,10,12,26,3,16,10,12,21,0,8,10,13,3,4,9,10,13,3,7,13,10,13,3,8,14,10,13,3,3,9,11,8,3,4,10,11,8,3,7,11,11,8,24,12,12,11,8,3,8,13,11,8,3,3,9,11,9,26,4,10,11,9,27,0,11,11,9,27,0,12,11,9,27,0,13,11,9,26,3,9,11,10,26,4,13,11,10,26,3,9,11,11,26,4,13,11,11,26,3,9,11,12,26,4,10,11,12,27,0,11,11,12,27,0,12,11,12,27,0,13,11,12,26,3,16,11,12,21,0,9,11,13,3,4,10,11,13,3,7,11,11,13,24,12,12,11,13,3,8,13,11,13,3,3,10,12,8,3,4,11,12,8,26,0,12,12,8,3,3,10,12,9,26,4,11,12,9,26,0,12,12,9,26,3,10,12,10,26,4,11,12,10,26,0,12,12,10,26,3,10,12,11,26,4,11,12,11,26,0,12,12,11,26,3,10,12,12,26,4,11,12,12,26,0,12,12,12,26,3,16,12,12,21,12,10,12,13,3,4,11,12,13,26,0,12,12,13,3,3,11,13,8,3,9,11,13,9,3,9,11,13,10,3,9,11,13,11,31,12,11,13,12,3,9,11,13,13,3,9]},guns:{size:[13,15,14],pal:[["#74aa4c",0],["#77553b",0],["#7f7f7f",0],["#725430",0],["#888888",0],["#837f7e",0],["#848685",0],["#a58b0c",0],["#3c2e1a",0],["#767576",0],["#7a797a",0],["#86643a",0],["#968264",0],["#737969",0],["#7c7c7c",0],["#393a46",0],["#3a2510",0],["#c5b485",0],["#444444",0],["#588c3c",0],["#422b14",0],["#4f7992",0],["#4c3319",0],["#8b8b8b",0],["#a02722",0],["#e2aa9d",0],["#966153",0],["#505051",0],["#8e8576",0],["#aad2d9",0],["#e8c899",0],["#6a5c54",1],["#464647",0],["#956755",0],["#483824",0],["#d1b2a1",0],["#724728",0],["#755e3b",0],["#77492a",0],["#674f2f",0]],b:[0,0,0,0,0,1,0,0,0,0,2,0,0,0,0,3,0,0,0,0,4,0,0,0,0,5,0,0,0,0,6,0,0,0,0,7,0,0,0,0,8,0,0,0,0,9,0,0,1,0,10,0,0,1,0,11,0,0,1,0,12,0,0,1,0,0,0,1,0,0,1,0,1,2,0,2,0,1,2,0,3,0,1,2,0,4,0,1,2,0,5,0,1,2,0,6,0,1,2,0,7,0,1,2,0,8,0,1,2,0,9,0,1,1,0,10,0,1,1,0,11,0,1,1,0,12,0,1,1,0,0,0,2,0,0,1,0,2,2,0,12,0,2,2,0,0,0,3,0,0,1,0,3,2,0,6,0,3,3,0,7,0,3,3,0,12,0,3,2,0,0,0,4,0,0,1,0,4,2,0,3,0,4,3,0,4,0,4,3,0,5,0,4,3,0,6,0,4,3,0,7,0,4,3,0,9,0,4,2,0,10,0,4,2,0,11,0,4,4,0,12,0,4,5,0,0,0,5,0,0,1,0,5,2,0,4,0,5,3,0,5,0,5,3,0,6,0,5,3,0,7,0,5,3,0,10,0,5,5,0,12,0,5,2,0,0,0,6,0,0,1,0,6,2,0,4,0,6,3,0,5,0,6,3,0,6,0,6,3,0,9,0,6,5,0,11,0,6,2,0,12,0,6,4,0,0,0,7,0,0,1,0,7,2,0,3,0,7,3,0,4,0,7,3,0,5,0,7,3,0,6,0,7,3,0,7,0,7,3,0,9,0,7,5,0,10,0,7,4,0,11,0,7,2,0,12,0,7,4,0,0,0,8,0,0,1,0,8,2,0,3,0,8,3,0,4,0,8,3,0,5,0,8,3,0,6,0,8,3,0,7,0,8,3,0,8,0,8,2,0,10,0,8,2,0,11,0,8,5,0,12,0,8,2,0,0,0,9,0,0,1,0,9,2,0,3,0,9,3,0,4,0,9,3,0,5,0,9,3,0,6,0,9,3,0,7,0,9,3,0,9,0,9,2,0,10,0,9,2,0,12,0,9,2,0,0,0,10,0,0,1,0,10,2,0,3,0,10,3,0,4,0,10,3,0,5,0,10,3,0,6,0,10,3,0,7,0,10,3,0,9,0,10,2,0,10,0,10,5,0,11,0,10,4,0,12,0,10,2,0,0,0,11,0,0,1,0,11,2,0,6,0,11,2,0,9,0,11,2,0,10,0,11,2,0,11,0,11,2,0,12,0,11,2,0,0,0,12,0,0,1,0,12,2,0,3,0,12,2,0,4,0,12,2,0,5,0,12,4,0,6,0,12,6,0,7,0,12,2,0,8,0,12,4,0,9,0,12,2,0,10,0,12,2,0,11,0,12,2,0,12,0,12,2,0,0,0,13,0,0,1,0,13,0,0,2,0,13,2,0,3,0,13,5,0,4,0,13,5,0,5,0,13,5,0,6,0,13,6,0,7,0,13,2,0,8,0,13,2,0,9,0,13,0,0,10,0,13,0,0,11,0,13,0,0,12,0,13,0,0,12,1,0,7,0,2,1,2,8,0,3,1,2,2,0,4,1,2,2,0,5,1,2,8,0,6,1,2,9,0,7,1,2,10,0,8,1,2,8,0,9,1,2,10,0,10,1,2,10,0,11,1,2,10,0,2,1,3,10,0,3,1,3,11,0,4,1,3,3,0,5,1,3,3,0,6,1,3,3,3,8,1,3,10,0,9,1,3,2,0,10,1,3,12,0,11,1,3,2,0,2,1,4,2,0,8,1,4,13,0,0,1,5,14,12,2,1,5,2,0,3,1,5,15,0,7,1,5,12,0,8,1,5,2,0,9,1,5,12,0,11,1,5,8,0,12,1,5,16,0,2,1,6,10,0,3,1,6,17,0,7,1,6,11,0,8,1,6,10,0,10,1,6,18,0,12,1,6,16,0,1,1,7,19,0,2,1,7,8,0,8,1,7,10,0,11,1,7,20,12,0,1,8,21,12,2,1,8,10,0,3,1,8,20,10,4,1,8,20,10,5,1,8,20,10,8,1,8,22,14,9,1,8,23,0,2,1,9,10,0,6,1,9,24,11,7,1,9,24,11,8,1,9,10,0,11,1,9,8,0,12,1,9,11,0,2,1,10,10,0,6,1,10,24,11,7,1,10,24,11,8,1,10,2,0,12,1,10,11,0,2,1,11,8,0,3,1,11,2,0,4,1,11,10,0,5,1,11,2,0,6,1,11,22,14,7,1,11,2,0,8,1,11,8,0,0,1,12,19,0,2,1,12,11,0,3,1,12,20,10,4,1,12,20,10,5,1,12,20,10,9,1,12,20,12,1,1,13,19,0,12,2,0,25,0,2,2,2,8,0,3,2,2,26,0,4,2,2,26,0,5,2,2,8,0,6,2,2,26,0,7,2,2,26,0,8,2,2,8,0,9,2,2,26,0,10,2,2,26,0,11,2,2,26,0,2,2,3,26,0,3,2,3,3,0,4,2,3,3,0,5,2,3,3,3,8,2,3,26,0,9,2,3,27,0,11,2,3,26,0,2,2,4,26,0,7,2,4,28,0,8,2,4,26,0,2,2,5,29,13,7,2,5,28,0,8,2,5,26,0,11,2,5,8,0,2,2,6,26,0,3,2,6,28,0,7,2,6,28,0,8,2,6,26,0,2,2,7,8,0,8,2,7,26,0,2,2,8,26,0,4,2,8,30,0,8,2,8,22,14,2,2,9,29,13,8,2,9,26,0,11,2,9,8,0,2,2,10,26,0,8,2,10,26,0,2,2,11,8,0,3,2,11,29,13,4,2,11,29,13,5,2,11,29,13,6,2,11,22,14,7,2,11,26,0,8,2,11,8,0,3,2,12,12,12,5,2,12,31,12,9,2,12,31,12,2,3,2,8,0,3,3,2,26,0,4,3,2,26,0,5,3,2,8,0,6,3,2,26,0,7,3,2,26,0,8,3,2,8,0,9,3,2,26,0,10,3,2,26,0,11,3,2,26,0,2,3,3,26,0,3,3,3,3,0,4,3,3,3,3,8,3,3,26,0,9,3,3,26,0,10,3,3,26,0,11,3,3,26,0,2,3,4,26,0,3,3,4,28,0,7,3,4,28,0,8,3,4,26,0,12,3,4,32,3,2,3,5,29,13,7,3,5,28,0,8,3,5,26,0,11,3,5,8,0,12,3,5,20,3,2,3,6,26,0,3,3,6,28,0,5,3,6,31,12,7,3,6,28,0,8,3,6,26,0,11,3,6,20,5,12,3,6,20,3,2,3,7,8,0,8,3,7,26,0,12,3,7,20,3,2,3,8,26,0,8,3,8,33,0,11,3,8,20,6,12,3,8,20,3,2,3,9,29,13,8,3,9,33,0,10,3,9,31,12,11,3,9,8,0,12,3,9,20,3,2,3,10,33,0,4,3,10,31,12,8,3,10,26,0,12,3,10,32,3,2,3,11,8,0,3,3,11,29,13,4,3,11,29,13,5,3,11,29,13,6,3,11,34,0,7,3,11,34,0,8,3,11,8,0,2,3,12,20,5,8,3,12,20,5,2,3,13,25,0,2,4,2,8,0,3,4,2,26,0,4,4,2,26,0,5,4,2,8,0,6,4,2,26,0,7,4,2,26,0,8,4,2,8,0,9,4,2,26,0,10,4,2,26,0,11,4,2,26,0,2,4,3,26,0,3,4,3,3,3,8,4,3,26,0,9,4,3,26,0,10,4,3,26,0,11,4,3,26,0,2,4,4,26,0,3,4,4,3,0,4,4,4,3,0,5,4,4,3,0,6,4,4,3,0,7,4,4,3,0,8,4,4,26,0,11,4,4,32,3,2,4,5,26,0,3,4,5,34,0,4,4,5,34,0,5,4,5,34,0,6,4,5,34,0,7,4,5,34,0,9,4,5,34,0,10,4,5,34,0,11,4,5,20,3,2,4,6,33,0,3,4,6,3,0,4,4,6,3,0,5,4,6,3,0,6,4,6,3,0,7,4,6,3,0,8,4,6,26,0,11,4,6,20,3,2,4,7,8,0,3,4,7,3,0,4,4,7,3,0,5,4,7,3,0,6,4,7,3,0,7,4,7,3,0,8,4,7,8,0,11,4,7,20,3,2,4,8,26,0,3,4,8,34,0,4,4,8,34,0,5,4,8,34,0,6,4,8,34,0,7,4,8,34,0,8,4,8,26,0,11,4,8,20,3,2,4,9,26,0,3,4,9,3,0,4,4,9,3,0,5,4,9,3,0,6,4,9,3,0,7,4,9,3,0,9,4,9,34,0,10,4,9,34,0,11,4,9,20,3,2,4,10,26,0,3,4,10,3,0,4,4,10,3,0,5,4,10,3,0,6,4,10,3,0,7,4,10,3,0,8,4,10,33,0,11,4,10,32,3,2,4,11,8,0,3,4,11,3,0,4,4,11,3,0,5,4,11,3,0,6,4,11,3,0,8,4,11,8,0,2,4,12,8,0,3,4,12,34,0,4,4,12,34,0,5,4,12,34,0,6,4,12,34,0,7,4,12,34,0,8,4,12,8,0,2,4,13,12,12,2,5,2,8,0,3,5,2,35,0,4,5,2,35,0,5,5,2,8,0,6,5,2,35,0,7,5,2,35,0,8,5,2,8,0,9,5,2,26,0,10,5,2,26,0,11,5,2,26,0,2,5,3,35,0,8,5,3,35,0,9,5,3,26,0,10,5,3,26,0,11,5,3,26,0,1,5,4,20,8,2,5,4,35,0,4,5,4,20,12,5,5,4,20,12,6,5,4,20,12,7,5,4,20,12,8,5,4,35,0,10,5,4,32,3,2,5,5,35,0,8,5,5,35,0,9,5,5,34,0,10,5,5,20,3,2,5,6,35,0,8,5,6,35,0,10,5,6,20,3,2,5,7,8,0,6,5,7,20,3,7,5,7,20,10,8,5,7,8,0,10,5,7,20,3,2,5,8,35,0,5,5,8,36,11,6,5,8,36,11,8,5,8,35,0,10,5,8,20,3,2,5,9,35,0,5,5,9,36,11,6,5,9,36,11,8,5,9,35,0,9,5,9,34,0,10,5,9,20,3,1,5,10,20,8,2,5,10,35,0,3,5,10,12,0,5,5,10,36,11,6,5,10,36,11,7,5,10,37,0,8,5,10,35,0,10,5,10,32,3,2,5,11,35,0,3,5,11,12,0,4,5,11,12,0,7,5,11,38,0,8,5,11,35,0,2,5,12,8,0,3,5,12,35,0,4,5,12,35,0,5,5,12,8,0,6,5,12,35,0,7,5,12,35,0,8,5,12,8,0,2,5,13,34,0,0,6,1,32,7,10,6,1,32,8,2,6,2,8,0,3,6,2,35,0,4,6,2,29,13,5,6,2,8,0,6,6,2,29,13,7,6,2,35,0,8,6,2,8,0,9,6,2,26,4,10,6,2,26,0,11,6,2,26,3,1,6,3,39,14,2,6,3,35,0,8,6,3,35,0,9,6,3,26,1,10,6,3,26,1,11,6,3,26,1,2,6,4,29,13,8,6,4,35,0,9,6,4,32,3,1,6,5,39,14,2,6,5,35,0,8,6,5,35,0,9,6,5,20,3,2,6,6,35,0,8,6,6,35,0,9,6,6,20,3,2,6,7,8,0,7,6,7,30,0,8,6,7,8,0,9,6,7,20,3,2,6,8,35,0,8,6,8,35,0,9,6,8,20,3,1,6,9,39,14,2,6,9,35,0,8,6,9,35,0,9,6,9,20,3,2,6,10,29,13,8,6,10,35,0,9,6,10,32,3,1,6,11,39,14,2,6,11,35,0,8,6,11,29,13,2,6,12,8,0,3,6,12,29,13,4,6,12,29,13,5,6,12,8,0,6,6,12,29,13,7,6,12,29,13,8,6,12,8,0,0,6,13,32,7,10,6,13,32,8,0,7,1,32,4,1,7,1,32,7,9,7,1,32,8,10,7,1,32,3,0,7,2,20,4,2,7,2,8,0,3,7,2,35,0,4,7,2,29,13,5,7,2,8,0,6,7,2,29,13,7,7,2,35,0,8,7,2,8,0,10,7,2,26,0,0,7,3,20,4,1,7,3,39,14,2,7,3,35,0,8,7,3,35,0,10,7,3,20,3,0,7,4,20,4,2,7,4,29,13,8,7,4,35,0,10,7,4,20,3,0,7,5,20,4,1,7,5,39,14,2,7,5,35,0,8,7,5,35,0,10,7,5,20,3,0,7,6,20,4,2,7,6,35,0,8,7,6,35,0,10,7,6,20,3,0,7,7,20,4,2,7,7,8,0,5,7,7,31,12,8,7,7,8,0,10,7,7,20,3,0,7,8,20,4,2,7,8,35,0,8,7,8,35,0,10,7,8,20,3,0,7,9,20,4,1,7,9,39,14,2,7,9,35,0,8,7,9,35,0,10,7,9,20,3,0,7,10,20,4,2,7,10,29,13,8,7,10,35,0,10,7,10,20,3,0,7,11,20,4,1,7,11,39,14,2,7,11,35,0,8,7,11,29,13,10,7,11,20,3,0,7,12,20,4,2,7,12,8,0,3,7,12,29,13,4,7,12,29,13,5,7,12,8,0,6,7,12,29,13,7,7,12,29,13,8,7,12,8,0,10,7,12,20,3,0,7,13,32,4,1,7,13,32,7,9,7,13,32,8,10,7,13,32,3,1,8,1,32,4,2,8,1,32,7,8,8,1,32,8,9,8,1,32,3,1,8,2,20,4,2,8,2,34,0,3,8,2,34,0,4,8,2,34,0,5,8,2,34,0,6,8,2,34,0,7,8,2,34,0,8,8,2,34,0,9,8,2,20,3,10,8,2,26,0,1,8,3,20,4,2,8,3,34,0,8,8,3,34,0,9,8,3,20,3,1,8,4,20,4,2,8,4,34,0,8,8,4,34,0,9,8,4,20,3,1,8,5,20,4,2,8,5,34,0,8,8,5,34,0,9,8,5,20,3,1,8,6,20,4,2,8,6,34,0,8,8,6,34,0,9,8,6,20,3,1,8,7,20,4,2,8,7,34,0,3,8,7,34,0,4,8,7,34,0,5,8,7,34,0,6,8,7,34,0,7,8,7,34,0,8,8,7,34,0,9,8,7,20,3,1,8,8,20,4,2,8,8,34,0,8,8,8,34,0,9,8,8,20,3,1,8,9,20,4,2,8,9,34,0,8,8,9,34,0,9,8,9,20,3,1,8,10,20,4,2,8,10,34,0,8,8,10,34,0,9,8,10,20,3,1,8,11,20,4,2,8,11,34,0,8,8,11,34,0,9,8,11,20,3,1,8,12,20,4,2,8,12,34,0,3,8,12,34,0,4,8,12,34,0,5,8,12,34,0,6,8,12,34,0,7,8,12,34,0,8,8,12,34,0,9,8,12,20,3,1,8,13,32,4,2,8,13,32,7,8,8,13,32,8,9,8,13,32,3,2,9,1,32,4,3,9,1,32,7,7,9,1,32,8,8,9,1,32,3,2,9,2,20,4,3,9,2,35,0,4,9,2,35,0,5,9,2,8,0,6,9,2,35,0,7,9,2,35,0,8,9,2,20,3,10,9,2,26,0,2,9,3,20,4,8,9,3,20,3,2,9,4,20,4,8,9,4,20,3,1,9,5,32,2,2,9,5,20,4,8,9,5,20,3,9,9,5,32,2,2,9,6,35,0,8,9,6,35,0,2,9,7,29,13,8,9,7,29,13,2,9,8,35,0,8,9,8,35,0,1,9,9,32,1,2,9,9,20,4,8,9,9,20,3,9,9,9,32,1,2,9,10,20,4,8,9,10,20,3,2,9,11,20,4,8,9,11,20,3,2,9,12,20,4,3,9,12,35,0,4,9,12,35,0,5,9,12,8,0,6,9,12,35,0,7,9,12,35,0,8,9,12,20,3,2,9,13,32,4,3,9,13,32,7,7,9,13,32,8,8,9,13,32,3,3,10,1,32,4,4,10,1,32,7,6,10,1,32,8,7,10,1,32,3,3,10,2,20,4,4,10,2,35,0,5,10,2,8,0,6,10,2,35,0,7,10,2,20,3,10,10,2,26,0,3,10,3,20,4,7,10,3,20,3,3,10,4,20,4,7,10,4,20,3,3,10,5,20,4,7,10,5,20,3,1,10,6,32,2,2,10,6,20,2,3,10,6,20,4,7,10,6,20,3,8,10,6,20,2,9,10,6,32,2,2,10,7,29,13,8,10,7,29,13,1,10,8,32,1,2,10,8,20,1,3,10,8,20,4,7,10,8,20,3,8,10,8,20,1,9,10,8,32,1,3,10,9,20,4,7,10,9,20,3,3,10,10,20,4,7,10,10,20,3,3,10,11,20,4,7,10,11,20,3,3,10,12,20,4,4,10,12,35,0,5,10,12,8,0,6,10,12,35,0,7,10,12,20,3,3,10,13,32,4,4,10,13,32,7,6,10,13,32,8,7,10,13,32,3,4,11,1,32,4,6,11,1,32,3,4,11,2,20,4,5,11,2,8,0,6,11,2,20,3,10,11,2,26,0,4,11,3,20,4,6,11,3,20,3,4,11,4,20,4,6,11,4,20,3,4,11,5,20,4,6,11,5,20,3,4,11,6,20,4,6,11,6,20,3,1,11,7,32,9,2,11,7,20,9,3,11,7,20,9,4,11,7,20,4,6,11,7,20,3,7,11,7,20,9,8,11,7,20,9,9,11,7,32,9,4,11,8,20,4,6,11,8,20,3,4,11,9,20,4,6,11,9,20,3,4,11,10,20,4,6,11,10,20,3,4,11,11,20,4,6,11,11,20,3,4,11,12,20,4,5,11,12,8,0,6,11,12,20,3,4,11,13,32,4,6,11,13,32,3,5,12,1,32,9,5,12,2,20,9,10,12,2,26,0,5,12,3,20,9,5,12,4,20,9,5,12,5,20,9,5,12,6,20,9,5,12,7,20,9,5,12,8,20,9,5,12,9,20,9,5,12,10,20,9,5,12,11,20,9,5,12,12,20,9,5,12,13,32,9,10,13,2,12,0]},radar:{size:[18,21,18],pal:[["#77553b",0],["#74aa4c",0],["#9e9e9e",0],["#848685",0],["#888888",0],["#ece6df",0],["#596d2d",0],["#36393d",0],["#888b87",0],["#588c3c",0],["#7c6036",0],["#422b14",0],["#c06b4f",0],["#968264",0],["#939393",0],["#4c3319",0],["#7d7d73",0],["#6193d0",0],["#cfd5d6",0],["#b86449",0],["#5f361e",0],["#667f33",0],["#acc8be",1],["#a7a7a7",0],["#cacaca",0],["#484849",0],["#cfc6bb",0],["#8e2020",0]],b:[0,0,0,0,0,1,0,0,1,0,2,0,0,1,0,3,0,0,1,0,4,0,0,1,0,5,0,0,1,0,6,0,0,1,0,7,0,0,1,0,8,0,0,1,0,9,0,0,0,0,10,0,0,1,0,11,0,0,1,0,12,0,0,1,0,13,0,0,1,0,14,0,0,1,0,15,0,0,1,0,16,0,0,1,0,17,0,0,1,0,0,0,1,1,0,1,0,1,2,0,2,0,1,2,0,3,0,1,2,0,4,0,1,2,0,5,0,1,2,0,6,0,1,2,0,7,0,1,2,0,8,0,1,3,0,9,0,1,2,0,10,0,1,2,0,11,0,1,2,0,12,0,1,2,0,13,0,1,2,0,14,0,1,2,0,15,0,1,2,0,16,0,1,2,0,17,0,1,1,0,0,0,2,1,0,1,0,2,2,0,2,0,2,2,0,3,0,2,2,0,4,0,2,2,0,5,0,2,2,0,6,0,2,2,0,7,0,2,4,0,8,0,2,2,0,9,0,2,2,0,10,0,2,4,0,11,0,2,4,0,12,0,2,2,0,13,0,2,2,0,14,0,2,2,0,15,0,2,2,0,16,0,2,3,0,17,0,2,1,0,0,0,3,1,0,1,0,3,2,0,2,0,3,3,0,3,0,3,2,0,4,0,3,2,0,5,0,3,2,0,6,0,3,3,0,7,0,3,2,0,8,0,3,2,0,9,0,3,2,0,10,0,3,4,0,11,0,3,3,0,12,0,3,2,0,13,0,3,2,0,14,0,3,2,0,15,0,3,3,0,16,0,3,2,0,17,0,3,1,0,0,0,4,1,0,1,0,4,3,0,2,0,4,2,0,15,0,4,2,0,16,0,4,2,0,17,0,4,1,0,0,0,5,1,0,1,0,5,2,0,2,0,5,2,0,5,0,5,5,0,6,0,5,5,0,7,0,5,5,0,15,0,5,4,0,16,0,5,3,0,17,0,5,1,0,0,0,6,1,0,1,0,6,2,0,2,0,6,2,0,4,0,6,5,0,5,0,6,5,0,6,0,6,5,0,7,0,6,5,0,8,0,6,5,0,9,0,6,5,0,10,0,6,5,0,11,0,6,5,0,12,0,6,5,0,13,0,6,5,0,15,0,6,2,0,16,0,6,2,0,17,0,6,1,0,0,0,7,6,0,1,0,7,3,0,2,0,7,2,0,4,0,7,5,0,5,0,7,5,0,6,0,7,5,0,7,0,7,5,0,8,0,7,5,0,9,0,7,5,0,10,0,7,5,0,11,0,7,5,0,12,0,7,5,0,13,0,7,5,0,15,0,7,3,0,16,0,7,3,0,17,0,7,1,0,0,0,8,1,0,1,0,8,3,0,2,0,8,2,0,4,0,8,5,0,5,0,8,5,0,6,0,8,5,0,7,0,8,5,0,8,0,8,5,0,9,0,8,5,0,10,0,8,5,0,11,0,8,5,0,12,0,8,5,0,15,0,8,2,0,16,0,8,2,0,17,0,8,0,0,0,0,9,1,0,1,0,9,2,0,2,0,9,2,0,4,0,9,5,0,5,0,9,5,0,6,0,9,5,0,7,0,9,5,0,11,0,9,5,0,12,0,9,5,0,15,0,9,2,0,16,0,9,3,0,17,0,9,1,0,0,0,10,1,0,1,0,10,2,0,2,0,10,2,0,4,0,10,5,0,5,0,10,5,0,6,0,10,5,0,7,0,10,5,0,11,0,10,5,0,12,0,10,5,0,15,0,10,2,0,16,0,10,2,0,17,0,10,1,0,0,0,11,1,0,1,0,11,2,0,2,0,11,2,0,4,0,11,5,0,5,0,11,5,0,6,0,11,5,0,7,0,11,5,0,8,0,11,5,0,9,0,11,5,0,10,0,11,5,0,11,0,11,5,0,12,0,11,5,0,13,0,11,5,0,15,0,11,2,0,16,0,11,2,0,17,0,11,1,0,0,0,12,1,0,1,0,12,2,0,2,0,12,2,0,4,0,12,5,0,5,0,12,5,0,6,0,12,5,0,7,0,12,5,0,8,0,12,5,0,9,0,12,5,0,10,0,12,5,0,11,0,12,5,0,12,0,12,5,0,13,0,12,5,0,15,0,12,4,0,16,0,12,2,0,17,0,12,1,0,0,0,13,1,0,1,0,13,4,0,2,0,13,2,0,5,0,13,4,0,6,0,13,3,0,7,0,13,2,0,17,0,13,1,0,0,0,14,1,0,1,0,14,3,0,2,0,14,4,0,3,0,14,2,0,4,0,14,4,0,5,0,14,2,0,6,0,14,2,0,7,0,14,2,0,8,0,14,2,0,9,0,14,2,0,10,0,14,3,0,11,0,14,2,0,12,0,14,2,0,13,0,14,2,0,14,0,14,2,0,17,0,14,1,0,0,0,15,1,0,1,0,15,3,0,2,0,15,3,0,3,0,15,2,0,4,0,15,3,0,5,0,15,4,0,6,0,15,2,0,7,0,15,3,0,8,0,15,2,0,9,0,15,3,0,10,0,15,2,0,11,0,15,2,0,12,0,15,2,0,13,0,15,2,0,14,0,15,2,0,17,0,15,1,0,0,0,16,1,0,1,0,16,3,0,2,0,16,3,0,3,0,16,2,0,4,0,16,2,0,5,0,16,2,0,6,0,16,4,0,7,0,16,2,0,8,0,16,2,0,9,0,16,2,0,10,0,16,3,0,11,0,16,3,0,12,0,16,4,0,13,0,16,4,0,14,0,16,2,0,15,0,16,3,0,16,0,16,2,0,17,0,16,1,0,0,0,17,0,0,1,0,17,1,0,2,0,17,1,0,3,0,17,1,0,4,0,17,1,0,5,0,17,1,0,6,0,17,1,0,7,0,17,1,0,8,0,17,1,0,9,0,17,1,0,10,0,17,6,0,11,0,17,1,0,12,0,17,1,0,13,0,17,1,0,14,0,17,1,0,15,0,17,1,0,16,0,17,1,0,17,0,17,1,0,0,1,0,7,0,1,1,0,8,12,2,1,0,8,12,3,1,0,8,12,4,1,0,7,0,5,1,0,8,12,6,1,0,8,12,7,1,0,8,12,8,1,0,7,0,9,1,0,8,12,10,1,0,8,12,11,1,0,8,12,12,1,0,7,0,13,1,0,8,12,14,1,0,8,12,15,1,0,8,12,16,1,0,7,0,17,1,0,8,12,0,1,1,8,12,1,1,1,9,0,16,1,1,9,0,17,1,1,8,12,0,1,2,8,12,17,1,2,8,12,0,1,3,8,12,17,1,3,7,0,0,1,4,7,0,3,1,4,7,0,4,1,4,7,0,5,1,4,7,0,6,1,4,7,0,7,1,4,7,0,8,1,4,7,0,9,1,4,7,0,10,1,4,7,0,11,1,4,7,0,12,1,4,7,0,13,1,4,7,0,14,1,4,7,0,17,1,4,8,12,0,1,5,8,12,3,1,5,7,0,4,1,5,10,0,8,1,5,5,0,9,1,5,5,0,10,1,5,5,0,11,1,5,5,0,12,1,5,5,0,13,1,5,5,0,14,1,5,7,0,17,1,5,8,12,0,1,6,8,12,3,1,6,7,0,9,1,6,11,2,11,1,6,11,2,14,1,6,7,0,17,1,6,8,12,0,1,7,8,12,3,1,7,7,0,14,1,7,7,0,17,1,7,7,0,0,1,8,7,0,3,1,8,7,0,13,1,8,12,0,14,1,8,7,0,17,1,8,8,12,0,1,9,8,12,3,1,9,7,0,4,1,9,13,0,8,1,9,5,0,9,1,9,5,0,10,1,9,5,0,13,1,9,12,0,14,1,9,7,0,17,1,9,8,12,0,1,10,8,12,1,1,10,9,0,3,1,10,7,0,8,1,10,5,0,9,1,10,5,0,10,1,10,5,0,13,1,10,12,0,14,1,10,7,0,17,1,10,8,12,0,1,11,8,12,3,1,11,7,0,14,1,11,7,0,17,1,11,7,0,0,1,12,7,0,3,1,12,7,0,14,1,12,7,0,17,1,12,8,12,0,1,13,8,12,3,1,13,7,0,4,1,13,7,0,5,1,13,14,13,6,1,13,15,14,7,1,13,14,13,8,1,13,7,0,9,1,13,7,0,10,1,13,7,0,11,1,13,7,0,12,1,13,7,0,13,1,13,7,0,14,1,13,7,0,15,1,13,16,0,16,1,13,16,0,17,1,13,8,12,0,1,14,8,12,15,1,14,16,0,16,1,14,16,0,17,1,14,8,12,0,1,15,8,12,12,1,15,9,0,15,1,15,16,0,16,1,15,16,0,17,1,15,7,0,0,1,16,7,0,17,1,16,8,12,0,1,17,8,12,1,1,17,8,12,2,1,17,8,12,3,1,17,7,0,9,1,17,8,12,10,1,17,8,12,11,1,17,7,0,12,1,17,8,12,13,1,17,8,12,14,1,17,8,12,15,1,17,7,0,16,1,17,8,12,17,1,17,8,12,0,2,0,7,0,4,2,0,7,0,8,2,0,7,0,12,2,0,7,0,16,2,0,7,0,17,2,3,7,0,0,2,4,7,0,3,2,4,7,0,4,2,4,5,0,5,2,4,17,13,6,2,4,17,13,7,2,4,17,13,8,2,4,18,0,9,2,4,7,0,10,2,4,18,0,11,2,4,17,13,12,2,4,17,13,13,2,4,18,0,14,2,4,7,0,3,2,5,18,0,4,2,5,10,0,8,2,5,19,0,9,2,5,20,0,10,2,5,19,0,11,2,5,20,0,12,2,5,19,0,14,2,5,18,0,3,2,6,17,13,14,2,6,17,13,3,2,7,18,0,14,2,7,18,0,17,2,7,7,0,0,2,8,7,0,3,2,8,7,0,13,2,8,12,0,14,2,8,7,0,3,2,9,18,0,9,2,9,21,13,13,2,9,12,0,14,2,9,18,0,3,2,10,17,13,13,2,10,12,0,14,2,10,17,13,3,2,11,17,13,14,2,11,17,13,17,2,11,7,0,0,2,12,7,0,3,2,12,18,0,14,2,12,18,0,3,2,13,7,0,4,2,13,18,0,5,2,13,14,13,6,2,13,15,14,7,2,13,14,13,8,2,13,18,0,9,2,13,18,0,10,2,13,17,13,11,2,13,17,13,12,2,13,17,13,13,2,13,18,0,14,2,13,7,0,15,2,13,16,0,16,2,13,16,0,15,2,14,16,0,16,2,14,16,0,15,2,15,16,0,16,2,15,16,0,17,2,15,7,0,0,2,16,7,0,3,2,17,7,0,11,2,17,7,0,15,2,17,7,0,3,3,4,7,0,4,3,4,18,0,5,3,4,17,13,6,3,4,17,13,7,3,4,17,13,8,3,4,18,0,9,3,4,7,0,10,3,4,18,0,11,3,4,17,13,12,3,4,17,13,13,3,4,18,0,14,3,4,7,0,3,3,5,18,0,4,3,5,10,0,14,3,5,18,0,3,3,6,17,13,14,3,6,17,13,3,3,7,18,0,14,3,7,18,0,3,3,8,7,0,13,3,8,12,0,14,3,8,7,0,3,3,9,18,0,13,3,9,12,0,14,3,9,18,0,3,3,10,17,13,13,3,10,12,0,14,3,10,17,13,3,3,11,17,13,14,3,11,17,13,3,3,12,18,0,14,3,12,18,0,3,3,13,7,0,4,3,13,18,0,5,3,13,22,12,6,3,13,22,12,7,3,13,22,12,8,3,13,18,0,9,3,13,18,0,10,3,13,17,13,11,3,13,17,13,12,3,13,17,13,13,3,13,18,0,14,3,13,7,0,3,4,4,7,0,4,4,4,18,0,5,4,4,18,0,6,4,4,5,0,7,4,4,18,0,8,4,4,18,0,9,4,4,7,0,10,4,4,18,0,11,4,4,5,0,12,4,4,18,0,13,4,4,18,0,14,4,4,7,0,3,4,5,18,0,4,4,5,10,0,14,4,5,18,0,3,4,6,18,0,14,4,6,18,0,3,4,7,18,0,14,4,7,18,0,3,4,8,7,0,14,4,8,7,0,3,4,9,18,0,14,4,9,18,0,3,4,10,5,0,14,4,10,18,0,3,4,11,5,0,14,4,11,18,0,3,4,12,18,0,14,4,12,18,0,3,4,13,7,0,4,4,13,18,0,5,4,13,18,0,6,4,13,18,0,7,4,13,18,0,8,4,13,5,0,9,4,13,18,0,10,4,13,18,0,11,4,13,18,0,12,4,13,18,0,13,4,13,18,0,14,4,13,7,0,4,4,14,23,9,5,4,14,23,9,6,4,14,23,9,7,4,14,23,9,8,4,14,23,9,4,4,15,23,9,5,4,15,23,9,6,4,15,23,9,7,4,15,23,9,8,4,15,23,9,3,5,4,7,0,4,5,4,7,0,5,5,4,7,0,6,5,4,7,0,7,5,4,7,0,8,5,4,7,0,9,5,4,7,0,10,5,4,7,0,11,5,4,7,0,12,5,4,7,0,13,5,4,7,0,14,5,4,7,0,3,5,5,7,0,4,5,5,10,0,5,5,5,7,0,6,5,5,7,0,7,5,5,7,0,8,5,5,7,0,9,5,5,7,0,10,5,5,7,0,11,5,5,7,0,12,5,5,7,0,13,5,5,7,0,14,5,5,7,0,3,5,6,7,0,4,5,6,7,0,5,5,6,7,0,6,5,6,7,0,7,5,6,7,0,8,5,6,7,0,9,5,6,7,0,10,5,6,7,0,11,5,6,7,0,12,5,6,7,0,13,5,6,7,0,14,5,6,7,0,3,5,7,7,0,4,5,7,7,0,5,5,7,7,0,6,5,7,7,0,7,5,7,7,0,8,5,7,7,0,9,5,7,7,0,10,5,7,7,0,11,5,7,7,0,12,5,7,7,0,13,5,7,7,0,14,5,7,7,0,3,5,8,7,0,4,5,8,7,0,5,5,8,7,0,6,5,8,22,12,7,5,8,7,0,8,5,8,7,0,9,5,8,7,0,10,5,8,7,0,11,5,8,22,12,12,5,8,7,0,13,5,8,7,0,14,5,8,7,0,3,5,9,7,0,4,5,9,7,0,5,5,9,7,0,6,5,9,7,0,7,5,9,7,0,8,5,9,7,0,9,5,9,7,0,10,5,9,7,0,11,5,9,7,0,12,5,9,7,0,13,5,9,7,0,14,5,9,7,0,3,5,10,7,0,4,5,10,7,0,5,5,10,7,0,6,5,10,7,0,7,5,10,7,0,8,5,10,7,0,9,5,10,7,0,10,5,10,7,0,11,5,10,7,0,12,5,10,7,0,13,5,10,7,0,14,5,10,7,0,3,5,11,7,0,4,5,11,7,0,5,5,11,7,0,6,5,11,7,0,7,5,11,7,0,8,5,11,7,0,9,5,11,7,0,10,5,11,7,0,11,5,11,22,12,12,5,11,7,0,13,5,11,7,0,14,5,11,7,0,3,5,12,7,0,4,5,12,7,0,5,5,12,7,0,6,5,12,7,0,7,5,12,7,0,8,5,12,7,0,9,5,12,7,0,10,5,12,7,0,11,5,12,7,0,12,5,12,7,0,13,5,12,7,0,14,5,12,7,0,3,5,13,7,0,4,5,13,7,0,5,5,13,7,0,6,5,13,7,0,7,5,13,7,0,8,5,13,7,0,9,5,13,7,0,10,5,13,7,0,11,5,13,7,0,12,5,13,7,0,13,5,13,7,0,14,5,13,7,0,3,6,4,18,0,4,6,4,18,0,5,6,4,18,0,6,6,4,18,0,7,6,4,18,0,8,6,4,18,0,9,6,4,18,0,10,6,4,18,0,11,6,4,5,0,12,6,4,18,0,13,6,4,18,0,14,6,4,18,0,3,6,5,18,0,14,6,5,18,0,3,6,6,18,0,8,6,6,18,0,9,6,6,18,0,10,6,6,18,0,14,6,6,18,0,3,6,7,18,0,7,6,7,18,0,11,6,7,18,0,14,6,7,18,0,3,6,8,18,0,7,6,8,18,0,11,6,8,18,0,14,6,8,18,0,3,6,9,18,0,7,6,9,18,0,11,6,9,18,0,14,6,9,18,0,3,6,10,18,0,8,6,10,18,0,9,6,10,18,0,10,6,10,18,0,14,6,10,18,0,3,6,11,18,0,4,6,11,8,12,12,6,11,16,0,13,6,11,16,0,14,6,11,18,0,3,6,12,18,0,12,6,12,16,0,13,6,12,16,0,14,6,12,18,0,3,6,13,18,0,4,6,13,18,0,5,6,13,18,0,6,6,13,18,0,7,6,13,18,0,8,6,13,18,0,9,6,13,18,0,10,6,13,18,0,11,6,13,5,0,12,6,13,18,0,13,6,13,18,0,14,6,13,18,0,3,7,4,23,9,4,7,4,23,9,5,7,4,23,9,6,7,4,23,9,7,7,4,23,9,8,7,4,23,9,9,7,4,23,9,10,7,4,23,9,11,7,4,23,9,12,7,4,23,9,13,7,4,23,9,14,7,4,23,9,3,7,5,23,9,14,7,5,23,9,3,7,6,23,9,8,7,6,18,0,9,7,6,18,0,10,7,6,18,0,14,7,6,23,9,3,7,7,23,9,7,7,7,18,0,11,7,7,18,0,14,7,7,23,9,3,7,8,23,9,7,7,8,18,0,11,7,8,18,0,14,7,8,23,9,3,7,9,23,9,7,7,9,18,0,11,7,9,18,0,14,7,9,23,9,3,7,10,23,9,8,7,10,18,0,9,7,10,18,0,10,7,10,18,0,14,7,10,23,9,3,7,11,23,9,4,7,11,8,12,12,7,11,24,14,13,7,11,24,14,14,7,11,23,9,3,7,12,23,9,12,7,12,24,14,13,7,12,24,14,14,7,12,23,9,3,7,13,23,9,4,7,13,23,9,5,7,13,23,9,6,7,13,23,9,7,7,13,23,9,8,7,13,23,9,9,7,13,23,9,10,7,13,23,9,11,7,13,23,9,12,7,13,23,9,13,7,13,23,9,14,7,13,23,9,8,8,6,18,0,9,8,6,18,0,10,8,6,18,0,7,8,7,18,0,11,8,7,18,0,7,8,8,18,0,11,8,8,18,0,7,8,9,18,0,11,8,9,18,0,8,8,10,18,0,9,8,10,18,0,10,8,10,18,0,4,8,11,8,12,8,9,6,7,0,9,9,6,7,0,10,9,6,7,0,7,9,7,7,0,8,9,7,7,0,9,9,7,7,0,10,9,7,7,0,11,9,7,7,0,7,9,8,7,0,11,9,8,7,0,7,9,9,7,0,8,9,9,7,0,10,9,9,7,0,11,9,9,7,0,8,9,10,7,0,9,9,10,7,0,10,9,10,7,0,4,9,11,8,12,8,10,8,25,0,9,10,8,25,0,10,10,8,25,0,9,10,9,18,0,7,10,10,18,0,8,10,10,18,0,9,10,10,7,0,10,10,10,18,0,11,10,10,18,0,4,10,11,8,12,7,10,11,7,0,8,10,11,7,0,10,10,11,7,0,11,10,11,7,0,8,11,8,25,0,9,11,8,25,0,10,11,8,25,0,6,11,9,18,0,7,11,9,18,0,8,11,9,18,0,10,11,9,18,0,11,11,9,18,0,12,11,9,18,0,6,11,10,7,0,7,11,10,5,0,8,11,10,5,0,9,11,10,5,0,10,11,10,5,0,11,11,10,5,0,12,11,10,7,0,4,11,11,8,12,7,12,8,18,0,8,12,8,18,0,9,12,8,18,0,10,12,8,18,0,11,12,8,18,0,5,12,9,18,0,6,12,9,18,0,7,12,9,5,0,8,12,9,5,0,9,12,9,5,0,10,12,9,5,0,11,12,9,5,0,12,12,9,18,0,13,12,9,18,0,5,12,10,7,0,6,12,10,5,0,12,12,10,5,0,13,12,10,7,0,4,12,11,20,0,6,13,8,18,0,7,13,8,18,0,8,13,8,5,0,9,13,8,5,0,10,13,8,5,0,11,13,8,18,0,12,13,8,18,0,5,13,9,18,0,6,13,9,5,0,7,13,9,5,0,11,13,9,5,0,12,13,9,5,0,13,13,9,18,0,4,13,10,18,0,5,13,10,5,0,13,13,10,5,0,14,13,10,18,0,4,13,11,7,0,14,13,11,7,0,6,14,8,18,0,7,14,8,5,0,8,14,8,5,0,9,14,8,5,0,10,14,8,5,0,11,14,8,5,0,12,14,8,18,0,5,14,9,18,0,6,14,9,5,0,12,14,9,5,0,13,14,9,18,0,4,14,10,18,0,5,14,10,5,0,13,14,10,5,0,14,14,10,18,0,4,14,11,7,0,14,14,11,7,0,6,15,8,18,0,7,15,8,5,0,8,15,8,5,0,9,15,8,5,0,10,15,8,5,0,11,15,8,5,0,12,15,8,18,0,4,15,9,18,0,5,15,9,18,0,6,15,9,5,0,9,15,9,26,12,12,15,9,5,0,13,15,9,18,0,14,15,9,18,0,4,15,10,7,0,5,15,10,5,0,9,15,10,26,12,13,15,10,5,0,14,15,10,7,0,9,15,11,26,12,9,15,12,26,12,9,15,13,27,0,6,16,8,18,0,7,16,8,5,0,8,16,8,5,0,9,16,8,5,0,10,16,8,5,0,11,16,8,5,0,12,16,8,18,0,5,16,9,18,0,6,16,9,5,0,12,16,9,5,0,13,16,9,18,0,4,16,10,18,0,5,16,10,5,0,13,16,10,5,0,14,16,10,18,0,4,16,11,7,0,14,16,11,7,0,6,17,8,18,0,7,17,8,18,0,8,17,8,5,0,9,17,8,5,0,10,17,8,5,0,11,17,8,18,0,12,17,8,18,0,5,17,9,18,0,6,17,9,5,0,7,17,9,5,0,11,17,9,5,0,12,17,9,5,0,13,17,9,18,0,4,17,10,18,0,5,17,10,5,0,13,17,10,5,0,14,17,10,18,0,4,17,11,7,0,14,17,11,7,0,7,18,8,18,0,8,18,8,18,0,9,18,8,18,0,10,18,8,18,0,11,18,8,18,0,5,18,9,18,0,6,18,9,18,0,7,18,9,5,0,8,18,9,5,0,9,18,9,5,0,10,18,9,5,0,11,18,9,5,0,12,18,9,18,0,13,18,9,18,0,5,18,10,7,0,6,18,10,5,0,12,18,10,5,0,13,18,10,7,0,6,19,9,18,0,7,19,9,18,0,8,19,9,18,0,9,19,9,18,0,10,19,9,18,0,11,19,9,18,0,12,19,9,18,0,6,19,10,7,0,7,19,10,5,0,8,19,10,5,0,9,19,10,5,0,10,19,10,5,0,11,19,10,5,0,12,19,10,7,0,9,20,9,18,0,7,20,10,18,0,8,20,10,18,0,9,20,10,7,0,10,20,10,18,0,11,20,10,18,0,7,20,11,7,0,8,20,11,7,0,10,20,11,7,0,11,20,11,7,0]},wall:{size:[119,20,7],pal:[["#7f7f7f",0],["#725430",0],["#848685",0],["#7a797a",0],["#767576",0],["#888888",0],["#737969",0],["#86643a",0],["#7c6036",0],["#777677",0],["#968264",0],["#8b8b8b",0],["#6a5030",0],["#888b87",0],["#6a5c54",1],["#735934",0],["#3a2510",0],["#c5b485",0],["#e2aa9d",0],["#c46f53",0]],b:[0,0,0,0,0,1,0,0,0,0,2,0,0,0,0,3,0,0,0,0,4,0,0,0,0,5,0,0,0,0,6,0,0,0,0,112,0,0,0,0,113,0,0,0,0,114,0,0,0,0,115,0,0,0,0,116,0,0,0,0,117,0,0,0,0,118,0,0,0,0,0,0,1,0,0,2,0,1,1,0,3,0,1,1,0,4,0,1,1,0,6,0,1,0,0,112,0,1,0,0,114,0,1,1,0,115,0,1,1,0,116,0,1,1,0,118,0,1,0,0,0,0,2,0,0,2,0,2,1,0,3,0,2,1,0,4,0,2,1,0,5,0,2,1,0,7,0,2,0,0,8,0,2,0,0,9,0,2,0,0,10,0,2,0,0,11,0,2,0,0,12,0,2,0,0,13,0,2,0,0,14,0,2,0,0,15,0,2,0,0,16,0,2,0,0,17,0,2,0,0,18,0,2,0,0,19,0,2,0,0,20,0,2,0,0,21,0,2,0,0,22,0,2,0,0,23,0,2,0,0,24,0,2,0,0,25,0,2,0,0,26,0,2,0,0,27,0,2,0,0,28,0,2,0,0,29,0,2,0,0,30,0,2,0,0,31,0,2,0,0,32,0,2,0,0,33,0,2,0,0,34,0,2,0,0,35,0,2,0,0,36,0,2,0,0,37,0,2,0,0,38,0,2,0,0,39,0,2,0,0,40,0,2,0,0,41,0,2,0,0,42,0,2,0,0,43,0,2,0,0,44,0,2,0,0,45,0,2,0,0,46,0,2,0,0,47,0,2,0,0,48,0,2,0,0,49,0,2,0,0,50,0,2,0,0,51,0,2,0,0,52,0,2,0,0,53,0,2,0,0,54,0,2,0,0,55,0,2,2,0,56,0,2,2,0,62,0,2,2,0,63,0,2,2,0,64,0,2,0,0,65,0,2,0,0,66,0,2,0,0,67,0,2,0,0,68,0,2,0,0,69,0,2,0,0,70,0,2,0,0,71,0,2,0,0,72,0,2,0,0,73,0,2,0,0,74,0,2,0,0,75,0,2,0,0,76,0,2,0,0,77,0,2,0,0,78,0,2,0,0,79,0,2,0,0,80,0,2,0,0,81,0,2,0,0,82,0,2,0,0,83,0,2,0,0,84,0,2,0,0,85,0,2,0,0,86,0,2,0,0,87,0,2,0,0,88,0,2,0,0,89,0,2,0,0,90,0,2,0,0,91,0,2,0,0,92,0,2,0,0,93,0,2,0,0,94,0,2,0,0,95,0,2,0,0,96,0,2,0,0,97,0,2,0,0,98,0,2,0,0,99,0,2,0,0,100,0,2,0,0,101,0,2,0,0,102,0,2,0,0,103,0,2,0,0,104,0,2,0,0,105,0,2,0,0,106,0,2,0,0,107,0,2,0,0,108,0,2,0,0,109,0,2,0,0,110,0,2,0,0,111,0,2,0,0,114,0,2,1,0,115,0,2,1,0,116,0,2,1,0,117,0,2,1,0,118,0,2,0,0,0,0,3,0,0,1,0,3,1,0,2,0,3,1,0,3,0,3,1,0,4,0,3,1,0,5,0,3,1,0,56,0,3,2,0,62,0,3,2,0,113,0,3,1,0,114,0,3,1,0,115,0,3,1,0,116,0,3,1,0,117,0,3,1,0,118,0,3,0,0,0,0,4,0,0,1,0,4,1,0,2,0,4,1,0,3,0,4,1,0,4,0,4,1,0,5,0,4,1,0,7,0,4,0,0,8,0,4,0,0,9,0,4,0,0,10,0,4,0,0,11,0,4,0,0,12,0,4,0,0,13,0,4,0,0,14,0,4,0,0,15,0,4,0,0,16,0,4,0,0,17,0,4,0,0,18,0,4,0,0,19,0,4,0,0,20,0,4,0,0,21,0,4,0,0,22,0,4,0,0,23,0,4,0,0,24,0,4,0,0,25,0,4,0,0,26,0,4,0,0,27,0,4,0,0,28,0,4,0,0,29,0,4,0,0,30,0,4,0,0,31,0,4,0,0,32,0,4,0,0,33,0,4,0,0,34,0,4,0,0,35,0,4,0,0,36,0,4,0,0,37,0,4,0,0,38,0,4,0,0,39,0,4,0,0,40,0,4,0,0,41,0,4,0,0,42,0,4,0,0,43,0,4,0,0,44,0,4,0,0,45,0,4,0,0,46,0,4,0,0,47,0,4,0,0,48,0,4,0,0,49,0,4,0,0,50,0,4,0,0,51,0,4,0,0,52,0,4,0,0,53,0,4,0,0,54,0,4,0,0,55,0,4,2,0,56,0,4,2,0,62,0,4,2,0,63,0,4,2,0,64,0,4,0,0,65,0,4,0,0,66,0,4,0,0,67,0,4,0,0,68,0,4,0,0,69,0,4,0,0,70,0,4,0,0,71,0,4,0,0,72,0,4,0,0,73,0,4,0,0,74,0,4,0,0,75,0,4,0,0,76,0,4,0,0,77,0,4,0,0,78,0,4,0,0,79,0,4,0,0,80,0,4,0,0,81,0,4,0,0,82,0,4,0,0,83,0,4,0,0,84,0,4,0,0,85,0,4,0,0,86,0,4,0,0,87,0,4,0,0,88,0,4,0,0,89,0,4,0,0,90,0,4,0,0,91,0,4,0,0,92,0,4,0,0,93,0,4,0,0,94,0,4,0,0,95,0,4,0,0,96,0,4,0,0,97,0,4,0,0,98,0,4,0,0,99,0,4,0,0,100,0,4,0,0,101,0,4,0,0,102,0,4,0,0,103,0,4,0,0,104,0,4,0,0,105,0,4,0,0,106,0,4,0,0,107,0,4,0,0,108,0,4,0,0,109,0,4,0,0,110,0,4,0,0,111,0,4,0,0,113,0,4,1,0,114,0,4,1,0,115,0,4,1,0,116,0,4,1,0,117,0,4,1,0,118,0,4,0,0,0,0,5,0,0,1,0,5,1,0,2,0,5,1,0,3,0,5,1,0,4,0,5,1,0,6,0,5,0,0,112,0,5,0,0,113,0,5,1,0,114,0,5,1,0,115,0,5,1,0,116,0,5,1,0,118,0,5,0,0,0,0,6,0,0,1,0,6,0,0,2,0,6,0,0,3,0,6,0,0,4,0,6,0,0,5,0,6,0,0,6,0,6,0,0,112,0,6,0,0,113,0,6,0,0,114,0,6,0,0,115,0,6,0,0,116,0,6,0,0,117,0,6,0,0,118,0,6,0,0,0,1,0,3,0,1,1,0,0,0,2,1,0,4,0,3,1,0,5,0,4,1,0,4,0,5,1,0,0,0,6,1,0,3,0,112,1,0,3,0,113,1,0,0,0,114,1,0,4,0,115,1,0,5,0,116,1,0,4,0,117,1,0,0,0,118,1,0,3,0,0,1,1,6,0,1,1,1,7,0,5,1,1,8,0,6,1,1,3,0,112,1,1,6,0,113,1,1,7,0,117,1,1,8,0,118,1,1,3,0,0,1,2,3,0,1,1,2,7,0,6,1,2,4,0,7,1,2,3,0,8,1,2,3,0,9,1,2,3,0,10,1,2,3,0,11,1,2,3,0,12,1,2,3,0,13,1,2,3,0,14,1,2,3,0,15,1,2,3,0,16,1,2,3,0,17,1,2,3,0,18,1,2,3,0,19,1,2,3,0,20,1,2,3,0,21,1,2,3,0,22,1,2,3,0,23,1,2,3,0,24,1,2,3,0,25,1,2,3,0,26,1,2,3,0,27,1,2,3,0,28,1,2,3,0,29,1,2,3,0,30,1,2,3,0,31,1,2,3,0,32,1,2,3,0,33,1,2,3,0,34,1,2,3,0,35,1,2,3,0,36,1,2,3,0,37,1,2,3,0,38,1,2,3,0,39,1,2,3,0,40,1,2,3,0,41,1,2,3,0,42,1,2,3,0,43,1,2,3,0,44,1,2,3,0,45,1,2,3,0,46,1,2,3,0,47,1,2,3,0,48,1,2,3,0,49,1,2,3,0,50,1,2,3,0,51,1,2,3,0,52,1,2,3,0,53,1,2,3,0,54,1,2,3,0,55,1,2,9,0,56,1,2,3,0,62,1,2,3,0,63,1,2,9,0,64,1,2,3,0,65,1,2,3,0,66,1,2,3,0,67,1,2,3,0,68,1,2,3,0,69,1,2,3,0,70,1,2,3,0,71,1,2,3,0,72,1,2,3,0,73,1,2,3,0,74,1,2,3,0,75,1,2,3,0,76,1,2,3,0,77,1,2,3,0,78,1,2,3,0,79,1,2,3,0,80,1,2,3,0,81,1,2,3,0,82,1,2,3,0,83,1,2,3,0,84,1,2,3,0,85,1,2,3,0,86,1,2,3,0,87,1,2,3,0,88,1,2,3,0,89,1,2,3,0,90,1,2,3,0,91,1,2,3,0,92,1,2,3,0,93,1,2,3,0,94,1,2,3,0,95,1,2,3,0,96,1,2,3,0,97,1,2,3,0,98,1,2,3,0,99,1,2,3,0,100,1,2,3,0,101,1,2,3,0,102,1,2,3,0,103,1,2,3,0,104,1,2,3,0,105,1,2,3,0,106,1,2,3,0,107,1,2,3,0,108,1,2,3,0,109,1,2,3,0,110,1,2,3,0,111,1,2,3,0,113,1,2,7,0,118,1,2,4,0,0,1,3,3,0,6,1,3,0,0,56,1,3,3,0,62,1,3,3,0,112,1,3,3,0,118,1,3,0,0,0,1,4,5,0,6,1,4,3,0,7,1,4,4,0,8,1,4,3,0,9,1,4,4,0,10,1,4,3,0,11,1,4,4,0,12,1,4,3,0,13,1,4,4,0,14,1,4,3,0,15,1,4,4,0,16,1,4,3,0,17,1,4,4,0,18,1,4,3,0,19,1,4,4,0,20,1,4,3,0,21,1,4,4,0,22,1,4,3,0,23,1,4,4,0,24,1,4,3,0,25,1,4,4,0,26,1,4,3,0,27,1,4,4,0,28,1,4,3,0,29,1,4,4,0,30,1,4,3,0,31,1,4,4,0,32,1,4,3,0,33,1,4,4,0,34,1,4,3,0,35,1,4,4,0,36,1,4,3,0,37,1,4,4,0,38,1,4,3,0,39,1,4,4,0,40,1,4,3,0,41,1,4,4,0,42,1,4,3,0,43,1,4,4,0,44,1,4,3,0,45,1,4,4,0,46,1,4,3,0,47,1,4,4,0,48,1,4,3,0,49,1,4,4,0,50,1,4,3,0,51,1,4,4,0,52,1,4,3,0,53,1,4,4,0,54,1,4,3,0,55,1,4,9,0,56,1,4,6,0,62,1,4,6,0,63,1,4,9,0,64,1,4,4,0,65,1,4,3,0,66,1,4,4,0,67,1,4,3,0,68,1,4,4,0,69,1,4,3,0,70,1,4,4,0,71,1,4,3,0,72,1,4,4,0,73,1,4,3,0,74,1,4,4,0,75,1,4,3,0,76,1,4,4,0,77,1,4,3,0,78,1,4,4,0,79,1,4,3,0,80,1,4,4,0,81,1,4,3,0,82,1,4,4,0,83,1,4,3,0,84,1,4,4,0,85,1,4,3,0,86,1,4,4,0,87,1,4,3,0,88,1,4,4,0,89,1,4,3,0,90,1,4,4,0,91,1,4,3,0,92,1,4,4,0,93,1,4,3,0,94,1,4,4,0,95,1,4,3,0,96,1,4,4,0,97,1,4,3,0,98,1,4,4,0,99,1,4,3,0,100,1,4,4,0,101,1,4,3,0,102,1,4,4,0,103,1,4,3,0,104,1,4,4,0,105,1,4,3,0,106,1,4,4,0,107,1,4,3,0,108,1,4,4,0,109,1,4,3,0,110,1,4,4,0,111,1,4,3,0,112,1,4,5,0,118,1,4,3,0,0,1,5,4,0,1,1,5,10,0,5,1,5,11,0,6,1,5,6,0,112,1,5,4,0,113,1,5,10,0,117,1,5,11,0,118,1,5,6,0,0,1,6,3,0,1,1,6,0,0,2,1,6,3,0,3,1,6,12,14,4,1,6,0,0,5,1,6,0,0,6,1,6,3,0,112,1,6,3,0,113,1,6,0,0,114,1,6,3,0,115,1,6,12,14,116,1,6,0,0,117,1,6,0,0,118,1,6,3,0,0,2,0,3,0,1,2,0,3,0,2,2,0,6,0,3,2,0,13,12,4,2,0,6,0,5,2,0,3,0,6,2,0,3,0,112,2,0,3,0,113,2,0,3,0,114,2,0,6,0,115,2,0,13,12,116,2,0,6,0,117,2,0,3,0,118,2,0,3,0,0,2,1,4,0,5,2,1,8,0,6,2,1,0,0,112,2,1,4,0,117,2,1,8,0,118,2,1,0,0,0,2,2,5,0,6,2,2,3,0,7,2,2,3,0,8,2,2,3,0,9,2,2,3,0,10,2,2,3,0,11,2,2,3,0,12,2,2,3,0,13,2,2,3,0,14,2,2,3,0,15,2,2,3,0,16,2,2,3,0,17,2,2,3,0,18,2,2,3,0,19,2,2,3,0,20,2,2,3,0,21,2,2,3,0,22,2,2,3,0,23,2,2,3,0,24,2,2,3,0,25,2,2,3,0,26,2,2,3,0,27,2,2,3,0,28,2,2,3,0,29,2,2,3,0,30,2,2,3,0,31,2,2,3,0,32,2,2,3,0,33,2,2,3,0,34,2,2,3,0,35,2,2,3,0,36,2,2,3,0,37,2,2,3,0,38,2,2,3,0,39,2,2,3,0,40,2,2,3,0,41,2,2,3,0,42,2,2,3,0,43,2,2,3,0,44,2,2,3,0,45,2,2,3,0,46,2,2,3,0,47,2,2,3,0,48,2,2,3,0,49,2,2,3,0,50,2,2,3,0,51,2,2,3,0,52,2,2,3,0,53,2,2,3,0,54,2,2,3,0,55,2,2,3,0,56,2,2,3,0,62,2,2,3,0,63,2,2,3,0,64,2,2,3,0,65,2,2,3,0,66,2,2,3,0,67,2,2,3,0,68,2,2,3,0,69,2,2,3,0,70,2,2,3,0,71,2,2,3,0,72,2,2,3,0,73,2,2,3,0,74,2,2,3,0,75,2,2,3,0,76,2,2,3,0,77,2,2,3,0,78,2,2,3,0,79,2,2,3,0,80,2,2,3,0,81,2,2,3,0,82,2,2,3,0,83,2,2,3,0,84,2,2,3,0,85,2,2,3,0,86,2,2,3,0,87,2,2,3,0,88,2,2,3,0,89,2,2,3,0,90,2,2,3,0,91,2,2,3,0,92,2,2,3,0,93,2,2,3,0,94,2,2,3,0,95,2,2,3,0,96,2,2,3,0,97,2,2,3,0,98,2,2,3,0,99,2,2,3,0,100,2,2,3,0,101,2,2,3,0,102,2,2,3,0,103,2,2,3,0,104,2,2,3,0,105,2,2,3,0,106,2,2,3,0,107,2,2,3,0,108,2,2,3,0,109,2,2,3,0,110,2,2,3,0,111,2,2,3,0,112,2,2,5,0,118,2,2,3,0,0,2,3,13,12,6,2,3,13,12,7,2,3,3,0,56,2,3,3,0,62,2,3,3,0,111,2,3,3,0,112,2,3,13,12,118,2,3,13,12,0,2,4,0,0,6,2,4,6,0,7,2,4,3,0,8,2,4,3,0,9,2,4,3,0,10,2,4,3,0,11,2,4,3,0,12,2,4,3,0,13,2,4,3,0,14,2,4,3,0,15,2,4,3,0,16,2,4,3,0,17,2,4,3,0,18,2,4,3,0,19,2,4,3,0,20,2,4,3,0,21,2,4,3,0,22,2,4,3,0,23,2,4,3,0,24,2,4,3,0,25,2,4,3,0,26,2,4,3,0,27,2,4,3,0,28,2,4,3,0,29,2,4,3,0,30,2,4,3,0,31,2,4,3,0,32,2,4,3,0,33,2,4,3,0,34,2,4,3,0,35,2,4,3,0,36,2,4,3,0,37,2,4,3,0,38,2,4,3,0,39,2,4,3,0,40,2,4,3,0,41,2,4,3,0,42,2,4,3,0,43,2,4,3,0,44,2,4,3,0,45,2,4,3,0,46,2,4,3,0,47,2,4,3,0,48,2,4,3,0,49,2,4,3,0,50,2,4,3,0,51,2,4,3,0,52,2,4,3,0,53,2,4,3,0,54,2,4,3,0,55,2,4,3,0,56,2,4,3,1,62,2,4,3,1,63,2,4,3,0,64,2,4,3,0,65,2,4,3,0,66,2,4,3,0,67,2,4,3,0,68,2,4,3,0,69,2,4,3,0,70,2,4,3,0,71,2,4,3,0,72,2,4,3,0,73,2,4,3,0,74,2,4,3,0,75,2,4,3,0,76,2,4,3,0,77,2,4,3,0,78,2,4,3,0,79,2,4,3,0,80,2,4,3,0,81,2,4,3,0,82,2,4,3,0,83,2,4,3,0,84,2,4,3,0,85,2,4,3,0,86,2,4,3,0,87,2,4,3,0,88,2,4,3,0,89,2,4,3,0,90,2,4,3,0,91,2,4,3,0,92,2,4,3,0,93,2,4,3,0,94,2,4,3,0,95,2,4,3,0,96,2,4,3,0,97,2,4,3,0,98,2,4,3,0,99,2,4,3,0,100,2,4,3,0,101,2,4,3,0,102,2,4,3,0,103,2,4,3,0,104,2,4,3,0,105,2,4,3,0,106,2,4,3,0,107,2,4,3,0,108,2,4,3,0,109,2,4,3,0,110,2,4,3,0,111,2,4,3,0,112,2,4,0,0,118,2,4,6,0,0,2,5,5,0,6,2,5,6,0,112,2,5,5,0,118,2,5,6,0,0,2,6,3,0,1,2,6,3,0,2,2,6,3,0,3,2,6,12,14,4,2,6,3,0,5,2,6,6,0,6,2,6,3,0,112,2,6,3,0,113,2,6,3,0,114,2,6,3,0,115,2,6,12,14,116,2,6,3,0,117,2,6,6,0,118,2,6,3,0,0,3,0,3,0,1,3,0,3,0,2,3,0,3,0,3,3,0,4,0,4,3,0,3,0,5,3,0,3,0,6,3,0,3,0,112,3,0,3,0,113,3,0,3,0,114,3,0,3,0,115,3,0,4,0,116,3,0,3,0,117,3,0,3,0,118,3,0,3,0,0,3,1,3,0,5,3,1,8,0,6,3,1,5,0,112,3,1,3,0,117,3,1,8,0,118,3,1,5,0,0,3,2,5,0,6,3,2,5,0,7,3,2,3,0,8,3,2,3,0,9,3,2,3,0,10,3,2,3,0,11,3,2,3,0,12,3,2,3,0,13,3,2,3,0,14,3,2,3,0,15,3,2,3,0,16,3,2,3,0,17,3,2,3,0,18,3,2,3,0,19,3,2,3,0,20,3,2,3,0,21,3,2,3,0,22,3,2,3,0,23,3,2,3,0,24,3,2,3,0,25,3,2,3,0,26,3,2,3,0,27,3,2,3,0,28,3,2,3,0,29,3,2,3,0,30,3,2,3,0,31,3,2,3,0,32,3,2,3,0,33,3,2,3,0,34,3,2,3,0,35,3,2,3,0,36,3,2,3,0,37,3,2,3,0,38,3,2,3,0,39,3,2,3,0,40,3,2,3,0,41,3,2,3,0,42,3,2,3,0,43,3,2,3,0,44,3,2,3,0,45,3,2,3,0,46,3,2,3,0,47,3,2,3,0,48,3,2,3,0,49,3,2,3,0,50,3,2,3,0,51,3,2,3,0,52,3,2,3,0,53,3,2,3,0,54,3,2,3,0,55,3,2,3,0,56,3,2,3,0,62,3,2,3,0,63,3,2,3,0,64,3,2,3,0,65,3,2,3,0,66,3,2,3,0,67,3,2,3,0,68,3,2,3,0,69,3,2,3,0,70,3,2,3,0,71,3,2,3,0,72,3,2,3,0,73,3,2,3,0,74,3,2,3,0,75,3,2,3,0,76,3,2,3,0,77,3,2,3,0,78,3,2,3,0,79,3,2,3,0,80,3,2,3,0,81,3,2,3,0,82,3,2,3,0,83,3,2,3,0,84,3,2,3,0,85,3,2,3,0,86,3,2,3,0,87,3,2,3,0,88,3,2,3,0,89,3,2,3,0,90,3,2,3,0,91,3,2,3,0,92,3,2,3,0,93,3,2,3,0,94,3,2,3,0,95,3,2,3,0,96,3,2,3,0,97,3,2,3,0,98,3,2,3,0,99,3,2,3,0,100,3,2,3,0,101,3,2,3,0,102,3,2,3,0,103,3,2,3,0,104,3,2,3,0,105,3,2,3,0,106,3,2,3,0,107,3,2,3,0,108,3,2,3,0,109,3,2,3,0,110,3,2,3,0,111,3,2,3,0,112,3,2,5,0,118,3,2,5,0,0,3,3,3,0,3,3,3,14,12,6,3,3,3,0,7,3,3,3,0,8,3,3,3,0,9,3,3,3,0,10,3,3,3,0,11,3,3,3,0,12,3,3,3,0,13,3,3,3,0,14,3,3,3,0,15,3,3,3,0,16,3,3,3,0,17,3,3,3,0,18,3,3,3,0,19,3,3,3,0,20,3,3,3,0,21,3,3,3,0,22,3,3,3,0,23,3,3,3,0,24,3,3,3,0,25,3,3,3,0,26,3,3,3,0,27,3,3,3,0,28,3,3,3,0,29,3,3,3,0,30,3,3,3,0,31,3,3,3,0,32,3,3,3,0,33,3,3,3,0,34,3,3,3,0,35,3,3,3,0,36,3,3,3,0,37,3,3,3,0,38,3,3,3,0,39,3,3,3,0,40,3,3,3,0,41,3,3,3,0,42,3,3,3,0,43,3,3,3,0,44,3,3,3,0,45,3,3,3,0,46,3,3,3,0,47,3,3,3,0,48,3,3,3,0,49,3,3,3,0,50,3,3,3,0,51,3,3,3,0,52,3,3,3,0,53,3,3,3,0,54,3,3,3,0,55,3,3,3,0,56,3,3,3,0,62,3,3,3,0,63,3,3,3,0,64,3,3,3,0,65,3,3,3,0,66,3,3,3,0,67,3,3,3,0,68,3,3,3,0,69,3,3,3,0,70,3,3,3,0,71,3,3,3,0,72,3,3,3,0,73,3,3,3,0,74,3,3,3,0,75,3,3,3,0,76,3,3,3,0,77,3,3,3,0,78,3,3,3,0,79,3,3,3,0,80,3,3,3,0,81,3,3,3,0,82,3,3,3,0,83,3,3,3,0,84,3,3,3,0,85,3,3,3,0,86,3,3,3,0,87,3,3,3,0,88,3,3,3,0,89,3,3,3,0,90,3,3,3,0,91,3,3,3,0,92,3,3,3,0,93,3,3,3,0,94,3,3,3,0,95,3,3,3,0,96,3,3,3,0,97,3,3,3,0,98,3,3,3,0,99,3,3,3,0,100,3,3,3,0,101,3,3,3,0,102,3,3,3,0,103,3,3,3,0,104,3,3,3,0,105,3,3,3,0,106,3,3,3,0,107,3,3,3,0,108,3,3,3,0,109,3,3,3,0,110,3,3,3,0,111,3,3,3,0,112,3,3,3,0,115,3,3,14,12,118,3,3,3,0,0,3,4,3,0,6,3,4,3,0,7,3,4,3,0,8,3,4,6,0,9,3,4,3,0,10,3,4,6,0,11,3,4,3,0,12,3,4,6,0,13,3,4,3,0,14,3,4,6,0,15,3,4,3,0,16,3,4,6,0,17,3,4,3,0,18,3,4,6,0,19,3,4,3,0,20,3,4,6,0,21,3,4,3,0,22,3,4,6,0,23,3,4,3,0,24,3,4,6,0,25,3,4,3,0,26,3,4,6,0,27,3,4,3,0,28,3,4,6,0,29,3,4,3,0,30,3,4,6,0,31,3,4,3,0,32,3,4,6,0,33,3,4,3,0,34,3,4,6,0,35,3,4,3,0,36,3,4,6,0,37,3,4,3,0,38,3,4,6,0,39,3,4,3,0,40,3,4,6,0,41,3,4,3,0,42,3,4,6,0,43,3,4,3,0,44,3,4,6,0,45,3,4,3,0,46,3,4,6,0,47,3,4,3,0,48,3,4,6,0,49,3,4,3,0,50,3,4,6,0,51,3,4,3,0,52,3,4,6,0,53,3,4,3,0,54,3,4,6,0,55,3,4,13,12,56,3,4,4,0,62,3,4,4,0,63,3,4,13,12,64,3,4,3,0,65,3,4,6,0,66,3,4,3,0,67,3,4,6,0,68,3,4,3,0,69,3,4,6,0,70,3,4,3,0,71,3,4,6,0,72,3,4,3,0,73,3,4,6,0,74,3,4,3,0,75,3,4,6,0,76,3,4,3,0,77,3,4,6,0,78,3,4,3,0,79,3,4,6,0,80,3,4,3,0,81,3,4,6,0,82,3,4,3,0,83,3,4,6,0,84,3,4,3,0,85,3,4,6,0,86,3,4,3,0,87,3,4,6,0,88,3,4,3,0,89,3,4,6,0,90,3,4,3,0,91,3,4,6,0,92,3,4,3,0,93,3,4,6,0,94,3,4,3,0,95,3,4,6,0,96,3,4,3,0,97,3,4,6,0,98,3,4,3,0,99,3,4,6,0,100,3,4,3,0,101,3,4,6,0,102,3,4,3,0,103,3,4,6,0,104,3,4,3,0,105,3,4,6,0,106,3,4,3,0,107,3,4,6,0,108,3,4,3,0,109,3,4,6,0,110,3,4,3,0,111,3,4,6,0,112,3,4,3,0,118,3,4,3,0,0,3,5,3,0,6,3,5,3,0,112,3,5,3,0,118,3,5,3,0,0,3,6,3,0,1,3,6,0,0,2,3,6,3,0,3,3,6,9,0,4,3,6,3,0,5,3,6,3,0,6,3,6,3,0,112,3,6,3,0,113,3,6,0,0,114,3,6,3,0,115,3,6,9,0,116,3,6,3,0,117,3,6,3,0,118,3,6,3,0,0,4,0,3,0,1,4,0,15,0,2,4,0,15,0,3,4,0,15,0,4,4,0,15,0,5,4,0,15,0,6,4,0,3,0,112,4,0,3,0,113,4,0,15,0,114,4,0,15,0,115,4,0,15,0,116,4,0,15,0,117,4,0,15,0,118,4,0,3,0,0,4,1,3,0,1,4,1,1,0,2,4,1,1,0,3,4,1,1,0,4,4,1,1,0,6,4,1,3,0,112,4,1,3,0,113,4,1,1,0,114,4,1,1,0,115,4,1,1,0,116,4,1,1,0,118,4,1,3,0,0,4,2,3,0,1,4,2,1,0,2,4,2,1,0,3,4,2,1,0,4,4,2,1,0,5,4,2,1,0,6,4,2,3,0,7,4,2,3,0,8,4,2,3,0,9,4,2,3,0,10,4,2,3,0,11,4,2,3,0,12,4,2,3,0,13,4,2,3,0,14,4,2,3,0,15,4,2,3,0,16,4,2,3,0,17,4,2,3,0,18,4,2,3,0,19,4,2,3,0,20,4,2,3,0,21,4,2,3,0,22,4,2,3,0,23,4,2,3,0,24,4,2,3,0,25,4,2,3,0,26,4,2,3,0,27,4,2,3,0,28,4,2,3,0,29,4,2,3,0,30,4,2,3,0,31,4,2,3,0,32,4,2,3,0,33,4,2,3,0,34,4,2,3,0,35,4,2,3,0,36,4,2,3,0,37,4,2,3,0,38,4,2,3,0,39,4,2,3,0,40,4,2,3,0,41,4,2,3,0,42,4,2,3,0,43,4,2,3,0,44,4,2,3,0,45,4,2,3,0,46,4,2,3,0,47,4,2,3,0,48,4,2,3,0,49,4,2,3,0,50,4,2,3,0,51,4,2,3,0,52,4,2,3,0,53,4,2,3,0,54,4,2,3,0,55,4,2,3,0,56,4,2,10,12,62,4,2,10,12,63,4,2,3,0,64,4,2,3,0,65,4,2,3,0,66,4,2,3,0,67,4,2,3,0,68,4,2,3,0,69,4,2,3,0,70,4,2,3,0,71,4,2,3,0,72,4,2,3,0,73,4,2,3,0,74,4,2,3,0,75,4,2,3,0,76,4,2,3,0,77,4,2,3,0,78,4,2,3,0,79,4,2,3,0,80,4,2,3,0,81,4,2,3,0,82,4,2,3,0,83,4,2,3,0,84,4,2,3,0,85,4,2,3,0,86,4,2,3,0,87,4,2,3,0,88,4,2,3,0,89,4,2,3,0,90,4,2,3,0,91,4,2,3,0,92,4,2,3,0,93,4,2,3,0,94,4,2,3,0,95,4,2,3,0,96,4,2,3,0,97,4,2,3,0,98,4,2,3,0,99,4,2,3,0,100,4,2,3,0,101,4,2,3,0,102,4,2,3,0,103,4,2,3,0,104,4,2,3,0,105,4,2,3,0,106,4,2,3,0,107,4,2,3,0,108,4,2,3,0,109,4,2,3,0,110,4,2,3,0,111,4,2,3,0,112,4,2,3,0,113,4,2,1,0,114,4,2,1,0,115,4,2,1,0,116,4,2,1,0,117,4,2,1,0,118,4,2,3,0,0,4,3,3,0,1,4,3,1,0,2,4,3,1,0,3,4,3,1,0,4,4,3,1,0,5,4,3,1,0,6,4,3,3,0,7,4,3,3,10,8,4,3,3,10,9,4,3,3,10,10,4,3,3,10,11,4,3,3,10,12,4,3,3,10,13,4,3,3,10,14,4,3,3,10,15,4,3,3,10,16,4,3,3,10,17,4,3,3,10,18,4,3,3,10,19,4,3,3,10,20,4,3,3,10,21,4,3,3,10,22,4,3,3,10,23,4,3,3,10,24,4,3,3,10,25,4,3,3,10,26,4,3,3,10,27,4,3,3,10,28,4,3,3,10,29,4,3,3,10,30,4,3,3,10,31,4,3,3,10,32,4,3,3,10,33,4,3,3,10,34,4,3,3,10,35,4,3,3,10,36,4,3,3,10,37,4,3,3,10,38,4,3,3,10,39,4,3,3,10,40,4,3,3,10,41,4,3,3,10,42,4,3,3,10,43,4,3,3,10,44,4,3,3,10,45,4,3,3,10,46,4,3,3,10,47,4,3,3,10,48,4,3,3,10,49,4,3,3,10,50,4,3,3,10,51,4,3,3,10,52,4,3,3,10,53,4,3,3,10,54,4,3,3,10,55,4,3,3,0,56,4,3,3,0,62,4,3,3,0,63,4,3,3,0,64,4,3,3,10,65,4,3,3,10,66,4,3,3,10,67,4,3,3,10,68,4,3,3,10,69,4,3,3,10,70,4,3,3,10,71,4,3,3,10,72,4,3,3,10,73,4,3,3,10,74,4,3,3,10,75,4,3,3,10,76,4,3,3,10,77,4,3,3,10,78,4,3,3,10,79,4,3,3,10,80,4,3,3,10,81,4,3,3,10,82,4,3,3,10,83,4,3,3,10,84,4,3,3,10,85,4,3,3,10,86,4,3,3,10,87,4,3,3,10,88,4,3,3,10,89,4,3,3,10,90,4,3,3,10,91,4,3,3,10,92,4,3,3,10,93,4,3,3,10,94,4,3,3,10,95,4,3,3,10,96,4,3,3,10,97,4,3,3,10,98,4,3,3,10,99,4,3,3,10,100,4,3,3,10,101,4,3,3,10,102,4,3,3,10,103,4,3,3,10,104,4,3,3,10,105,4,3,3,10,106,4,3,3,10,107,4,3,3,10,108,4,3,3,10,109,4,3,3,10,110,4,3,3,10,111,4,3,3,10,112,4,3,3,0,113,4,3,1,0,114,4,3,1,0,115,4,3,1,0,116,4,3,1,0,117,4,3,1,0,118,4,3,3,0,0,4,4,3,0,1,4,4,1,0,2,4,4,1,0,3,4,4,1,0,4,4,4,1,0,5,4,4,1,0,6,4,4,5,0,7,4,4,3,0,8,4,4,3,0,9,4,4,3,0,10,4,4,3,0,11,4,4,3,0,12,4,4,3,0,13,4,4,3,0,14,4,4,3,0,15,4,4,3,0,16,4,4,3,0,17,4,4,3,0,18,4,4,3,0,19,4,4,3,0,20,4,4,3,0,21,4,4,3,0,22,4,4,3,0,23,4,4,3,0,24,4,4,3,0,25,4,4,3,0,26,4,4,3,0,27,4,4,3,0,28,4,4,3,0,29,4,4,3,0,30,4,4,3,0,31,4,4,3,0,32,4,4,3,0,33,4,4,3,0,34,4,4,3,0,35,4,4,3,0,36,4,4,3,0,37,4,4,3,0,38,4,4,3,0,39,4,4,3,0,40,4,4,3,0,41,4,4,3,0,42,4,4,3,0,43,4,4,3,0,44,4,4,3,0,45,4,4,3,0,46,4,4,3,0,47,4,4,3,0,48,4,4,3,0,49,4,4,3,0,50,4,4,3,0,51,4,4,3,0,52,4,4,3,0,53,4,4,3,0,54,4,4,3,0,55,4,4,3,0,56,4,4,3,5,62,4,4,3,5,63,4,4,3,0,64,4,4,3,0,65,4,4,3,0,66,4,4,3,0,67,4,4,3,0,68,4,4,3,0,69,4,4,3,0,70,4,4,3,0,71,4,4,3,0,72,4,4,3,0,73,4,4,3,0,74,4,4,3,0,75,4,4,3,0,76,4,4,3,0,77,4,4,3,0,78,4,4,3,0,79,4,4,3,0,80,4,4,3,0,81,4,4,3,0,82,4,4,3,0,83,4,4,3,0,84,4,4,3,0,85,4,4,3,0,86,4,4,3,0,87,4,4,3,0,88,4,4,3,0,89,4,4,3,0,90,4,4,3,0,91,4,4,3,0,92,4,4,3,0,93,4,4,3,0,94,4,4,3,0,95,4,4,3,0,96,4,4,3,0,97,4,4,3,0,98,4,4,3,0,99,4,4,3,0,100,4,4,3,0,101,4,4,3,0,102,4,4,3,0,103,4,4,3,0,104,4,4,3,0,105,4,4,3,0,106,4,4,3,0,107,4,4,3,0,108,4,4,3,0,109,4,4,3,0,110,4,4,3,0,111,4,4,3,0,112,4,4,3,0,113,4,4,1,0,114,4,4,1,0,115,4,4,1,0,116,4,4,1,0,117,4,4,1,0,118,4,4,5,0,0,4,5,3,0,1,4,5,1,0,2,4,5,1,0,3,4,5,1,0,4,4,5,1,0,5,4,5,1,0,6,4,5,3,0,112,4,5,3,0,113,4,5,1,0,114,4,5,1,0,115,4,5,1,0,116,4,5,1,0,117,4,5,1,0,118,4,5,3,0,0,4,6,3,0,1,4,6,15,0,2,4,6,15,0,3,4,6,15,0,4,4,6,15,0,5,4,6,15,0,6,4,6,3,0,112,4,6,3,0,113,4,6,15,0,114,4,6,15,0,115,4,6,15,0,116,4,6,15,0,117,4,6,15,0,118,4,6,3,0,0,5,0,3,0,1,5,0,3,0,2,5,0,3,0,3,5,0,4,0,4,5,0,3,0,5,5,0,4,0,6,5,0,3,0,112,5,0,3,0,113,5,0,3,0,114,5,0,3,0,115,5,0,4,0,116,5,0,3,0,117,5,0,4,0,118,5,0,3,0,0,5,1,3,0,5,5,1,8,0,6,5,1,5,0,112,5,1,3,0,117,5,1,8,0,118,5,1,5,0,7,5,2,3,9,8,5,2,3,9,9,5,2,3,9,10,5,2,3,9,12,5,2,3,9,13,5,2,3,9,14,5,2,3,9,15,5,2,3,9,16,5,2,3,9,17,5,2,3,9,18,5,2,3,9,20,5,2,3,9,21,5,2,3,9,22,5,2,3,9,23,5,2,3,9,24,5,2,3,9,25,5,2,3,9,26,5,2,3,9,28,5,2,3,9,29,5,2,3,9,30,5,2,3,9,31,5,2,3,9,32,5,2,3,9,33,5,2,3,9,34,5,2,3,9,36,5,2,3,9,37,5,2,3,9,38,5,2,3,9,39,5,2,3,9,40,5,2,3,9,41,5,2,3,9,42,5,2,3,9,44,5,2,3,9,45,5,2,3,9,46,5,2,3,9,47,5,2,3,9,48,5,2,3,9,49,5,2,3,9,50,5,2,3,9,52,5,2,3,9,53,5,2,3,9,54,5,2,3,9,55,5,2,9,0,56,5,2,3,0,62,5,2,3,0,63,5,2,9,0,64,5,2,3,9,65,5,2,3,9,66,5,2,3,9,67,5,2,3,9,69,5,2,3,9,70,5,2,3,9,71,5,2,3,9,72,5,2,3,9,73,5,2,3,9,74,5,2,3,9,75,5,2,3,9,77,5,2,3,9,78,5,2,3,9,79,5,2,3,9,80,5,2,3,9,81,5,2,3,9,82,5,2,3,9,83,5,2,3,9,85,5,2,3,9,86,5,2,3,9,87,5,2,3,9,88,5,2,3,9,89,5,2,3,9,90,5,2,3,9,91,5,2,3,9,93,5,2,3,9,94,5,2,3,9,95,5,2,3,9,96,5,2,3,9,97,5,2,3,9,98,5,2,3,9,99,5,2,3,9,101,5,2,3,9,102,5,2,3,9,103,5,2,3,9,104,5,2,3,9,105,5,2,3,9,106,5,2,3,9,107,5,2,3,9,109,5,2,3,9,110,5,2,3,9,111,5,2,3,9,55,5,3,3,0,56,5,3,3,0,62,5,3,3,0,63,5,3,3,0,7,5,4,3,0,9,5,4,3,0,11,5,4,3,0,13,5,4,3,0,15,5,4,3,0,17,5,4,3,0,19,5,4,3,0,21,5,4,3,0,23,5,4,3,0,25,5,4,3,0,27,5,4,3,0,29,5,4,3,0,31,5,4,3,0,33,5,4,3,0,35,5,4,3,0,37,5,4,3,0,39,5,4,3,0,41,5,4,3,0,43,5,4,3,0,45,5,4,3,0,47,5,4,3,0,49,5,4,3,0,51,5,4,3,0,53,5,4,3,0,55,5,4,9,0,56,5,4,3,0,62,5,4,3,0,63,5,4,9,0,64,5,4,3,0,66,5,4,3,0,68,5,4,3,0,70,5,4,3,0,72,5,4,3,0,74,5,4,3,0,76,5,4,3,0,78,5,4,3,0,80,5,4,3,0,82,5,4,3,0,84,5,4,3,0,86,5,4,3,0,88,5,4,3,0,90,5,4,3,0,92,5,4,3,0,94,5,4,3,0,96,5,4,3,0,98,5,4,3,0,100,5,4,3,0,102,5,4,3,0,104,5,4,3,0,106,5,4,3,0,108,5,4,3,0,110,5,4,3,0,0,5,5,5,0,6,5,5,3,0,112,5,5,5,0,118,5,5,3,0,0,5,6,3,0,1,5,6,3,0,2,5,6,3,0,3,5,6,3,0,4,5,6,3,0,5,5,6,3,0,6,5,6,3,0,112,5,6,3,0,113,5,6,3,0,114,5,6,3,0,115,5,6,3,0,116,5,6,3,0,117,5,6,3,0,118,5,6,3,0,0,6,0,3,0,1,6,0,3,0,2,6,0,13,12,3,6,0,3,0,4,6,0,13,12,5,6,0,3,0,6,6,0,3,0,112,6,0,3,0,113,6,0,3,0,114,6,0,13,12,115,6,0,3,0,116,6,0,13,12,117,6,0,3,0,118,6,0,3,0,0,6,1,3,0,5,6,1,8,0,6,6,1,3,0,112,6,1,3,0,117,6,1,8,0,118,6,1,3,0,55,6,2,3,0,56,6,2,3,0,57,6,2,3,8,58,6,2,3,0,59,6,2,9,0,60,6,2,3,0,61,6,2,3,7,62,6,2,3,0,63,6,2,3,0,55,6,3,3,0,56,6,3,3,0,57,6,3,3,0,58,6,3,13,12,59,6,3,13,12,60,6,3,13,12,61,6,3,3,0,62,6,3,3,0,63,6,3,3,0,55,6,4,3,0,56,6,4,3,0,57,6,4,3,8,58,6,4,3,0,59,6,4,9,0,60,6,4,3,0,61,6,4,3,7,62,6,4,3,0,63,6,4,3,0,0,6,5,3,0,6,6,5,3,0,112,6,5,3,0,118,6,5,3,0,0,6,6,3,0,1,6,6,3,0,2,6,6,13,12,3,6,6,9,0,4,6,6,13,12,5,6,6,3,0,6,6,6,3,0,112,6,6,3,0,113,6,6,3,0,114,6,6,13,12,115,6,6,9,0,116,6,6,13,12,117,6,6,3,0,118,6,6,3,0,0,7,0,3,0,1,7,0,3,0,2,7,0,13,12,3,7,0,3,0,4,7,0,13,12,5,7,0,3,0,6,7,0,3,0,112,7,0,3,0,113,7,0,3,0,114,7,0,13,12,115,7,0,3,0,116,7,0,13,12,117,7,0,3,0,118,7,0,3,0,0,7,1,3,0,5,7,1,8,0,6,7,1,3,0,112,7,1,3,0,117,7,1,8,0,118,7,1,3,0,0,7,2,3,5,6,7,2,3,5,55,7,2,3,0,56,7,2,3,9,57,7,2,3,9,58,7,2,3,9,60,7,2,3,9,61,7,2,3,9,62,7,2,3,9,63,7,2,3,0,112,7,2,3,5,118,7,2,3,5,55,7,3,14,12,63,7,3,14,12,0,7,4,3,6,6,7,4,3,6,55,7,4,3,0,56,7,4,3,9,57,7,4,3,0,58,7,4,3,9,59,7,4,3,0,60,7,4,3,9,61,7,4,3,0,62,7,4,3,9,63,7,4,3,0,112,7,4,3,6,118,7,4,3,6,0,7,5,3,0,6,7,5,3,0,112,7,5,3,0,118,7,5,3,0,0,7,6,3,0,1,7,6,3,0,2,7,6,13,12,3,7,6,9,0,4,7,6,13,12,5,7,6,3,0,6,7,6,3,0,112,7,6,3,0,113,7,6,3,0,114,7,6,13,12,115,7,6,9,0,116,7,6,13,12,117,7,6,3,0,118,7,6,3,0,0,8,0,3,0,1,8,0,3,0,2,8,0,4,0,3,8,0,3,0,4,8,0,3,0,5,8,0,3,0,6,8,0,3,0,112,8,0,3,0,113,8,0,3,0,114,8,0,4,0,115,8,0,3,0,116,8,0,3,0,117,8,0,3,0,118,8,0,3,0,0,8,1,3,0,5,8,1,8,0,6,8,1,3,0,112,8,1,3,0,117,8,1,8,0,118,8,1,3,0,0,8,2,3,0,6,8,2,3,0,112,8,2,3,0,118,8,2,3,0,0,8,3,5,0,3,8,3,14,12,6,8,3,4,0,112,8,3,5,0,115,8,3,14,12,118,8,3,4,0,0,8,4,3,0,6,8,4,4,0,112,8,4,3,0,118,8,4,4,0,0,8,5,3,0,6,8,5,3,0,112,8,5,3,0,118,8,5,3,0,0,8,6,3,0,1,8,6,3,0,2,8,6,3,0,3,8,6,3,0,4,8,6,3,0,5,8,6,3,0,6,8,6,3,0,112,8,6,3,0,113,8,6,3,0,114,8,6,3,0,115,8,6,3,0,116,8,6,3,0,117,8,6,3,0,118,8,6,3,0,0,9,0,3,0,1,9,0,15,0,2,9,0,15,0,3,9,0,15,0,4,9,0,15,0,5,9,0,15,0,6,9,0,3,0,112,9,0,3,0,113,9,0,15,0,114,9,0,15,0,115,9,0,15,0,116,9,0,15,0,117,9,0,15,0,118,9,0,3,0,0,9,1,15,0,1,9,1,1,0,2,9,1,1,0,3,9,1,1,0,4,9,1,1,0,5,9,1,8,0,6,9,1,15,0,112,9,1,15,0,113,9,1,1,0,114,9,1,1,0,115,9,1,1,0,116,9,1,1,0,117,9,1,8,0,118,9,1,15,0,0,9,2,15,0,1,9,2,1,0,2,9,2,1,0,3,9,2,1,0,4,9,2,1,0,5,9,2,1,0,6,9,2,15,0,112,9,2,15,0,113,9,2,1,0,114,9,2,1,0,115,9,2,1,0,116,9,2,1,0,117,9,2,1,0,118,9,2,15,0,0,9,3,15,0,1,9,3,1,0,2,9,3,1,0,3,9,3,1,0,4,9,3,1,0,5,9,3,1,0,6,9,3,15,0,112,9,3,15,0,113,9,3,1,0,114,9,3,1,0,115,9,3,1,0,116,9,3,1,0,117,9,3,1,0,118,9,3,15,0,0,9,4,15,0,1,9,4,1,0,2,9,4,1,0,3,9,4,1,0,4,9,4,1,0,5,9,4,1,0,6,9,4,15,0,112,9,4,15,0,113,9,4,1,0,114,9,4,1,0,115,9,4,1,0,116,9,4,1,0,117,9,4,1,0,118,9,4,15,0,0,9,5,15,0,1,9,5,1,0,2,9,5,1,0,3,9,5,1,0,4,9,5,1,0,5,9,5,1,0,6,9,5,15,0,112,9,5,15,0,113,9,5,1,0,114,9,5,1,0,115,9,5,1,0,116,9,5,1,0,117,9,5,1,0,118,9,5,15,0,0,9,6,3,0,1,9,6,15,0,2,9,6,15,0,3,9,6,15,0,4,9,6,15,0,5,9,6,15,0,6,9,6,3,0,112,9,6,3,0,113,9,6,15,0,114,9,6,15,0,115,9,6,15,0,116,9,6,15,0,117,9,6,15,0,118,9,6,3,0,0,10,0,16,0,1,10,0,3,0,2,10,0,3,0,3,10,0,3,0,4,10,0,3,0,5,10,0,3,0,6,10,0,16,0,112,10,0,16,0,113,10,0,3,0,114,10,0,3,0,115,10,0,3,0,116,10,0,3,0,117,10,0,3,0,118,10,0,16,0,0,10,1,3,0,1,10,1,7,0,6,10,1,3,0,112,10,1,3,0,113,10,1,7,0,118,10,1,3,0,0,10,2,3,0,6,10,2,3,0,112,10,2,3,0,118,10,2,3,0,0,10,3,3,0,6,10,3,3,0,112,10,3,3,0,118,10,3,3,0,0,10,4,3,0,6,10,4,3,0,112,10,4,3,0,118,10,4,3,0,0,10,5,3,0,1,10,5,17,0,5,10,5,18,0,6,10,5,3,0,112,10,5,3,0,113,10,5,17,0,117,10,5,18,0,118,10,5,3,0,0,10,6,16,0,1,10,6,3,0,2,10,6,3,0,4,10,6,3,0,5,10,6,3,0,6,10,6,16,0,112,10,6,16,0,113,10,6,3,0,114,10,6,3,0,116,10,6,3,0,117,10,6,3,0,118,10,6,16,0,0,11,0,16,0,1,11,0,3,9,2,11,0,3,0,3,11,0,3,9,4,11,0,3,0,5,11,0,3,9,6,11,0,16,0,112,11,0,16,0,113,11,0,3,9,114,11,0,3,0,115,11,0,3,9,116,11,0,3,0,117,11,0,3,9,118,11,0,16,0,0,11,1,3,9,6,11,1,3,9,112,11,1,3,9,118,11,1,3,9,0,11,2,3,0,6,11,2,3,0,112,11,2,3,0,118,11,2,3,0,0,11,3,3,9,6,11,3,3,9,112,11,3,3,9,118,11,3,3,9,0,11,4,3,0,6,11,4,3,0,112,11,4,3,0,118,11,4,3,0,0,11,5,3,9,6,11,5,3,9,112,11,5,3,9,118,11,5,3,9,0,11,6,16,0,2,11,6,3,0,4,11,6,3,0,6,11,6,16,0,112,11,6,16,0,114,11,6,3,0,116,11,6,3,0,118,11,6,16,0,0,12,0,16,0,6,12,0,16,0,112,12,0,16,0,118,12,0,16,0,0,12,6,16,0,6,12,6,16,0,112,12,6,16,0,118,12,6,16,0,0,13,0,16,0,1,13,0,1,7,5,13,0,1,8,6,13,0,16,0,112,13,0,16,0,113,13,0,1,7,117,13,0,1,8,118,13,0,16,0,0,13,1,1,5,6,13,1,1,5,112,13,1,1,5,118,13,1,1,5,3,13,3,14,12,115,13,3,14,12,0,13,5,1,6,6,13,5,1,6,112,13,5,1,6,118,13,5,1,6,0,13,6,16,0,1,13,6,1,7,5,13,6,1,8,6,13,6,16,0,112,13,6,16,0,113,13,6,1,7,117,13,6,1,8,118,13,6,16,0,0,14,0,0,2,1,14,0,0,2,2,14,0,0,2,3,14,0,0,2,4,14,0,0,2,5,14,0,0,2,6,14,0,0,2,112,14,0,0,2,113,14,0,0,2,114,14,0,0,2,115,14,0,0,2,116,14,0,0,2,117,14,0,0,2,118,14,0,0,2,0,14,1,0,4,1,14,1,1,0,5,14,1,1,0,6,14,1,0,3,112,14,1,0,4,113,14,1,1,0,117,14,1,1,0,118,14,1,0,3,0,14,2,0,4,6,14,2,0,3,112,14,2,0,4,118,14,2,0,3,0,14,3,0,4,1,14,3,15,0,2,14,3,15,0,3,14,3,15,0,4,14,3,15,0,5,14,3,15,0,6,14,3,0,3,112,14,3,0,4,113,14,3,15,0,114,14,3,15,0,115,14,3,15,0,116,14,3,15,0,117,14,3,15,0,118,14,3,0,3,0,14,4,0,4,6,14,4,0,3,112,14,4,0,4,118,14,4,0,3,0,14,5,0,4,1,14,5,1,0,5,14,5,1,0,6,14,5,0,3,112,14,5,0,4,113,14,5,1,0,117,14,5,1,0,118,14,5,0,3,0,14,6,0,1,1,14,6,0,1,2,14,6,0,1,3,14,6,0,1,4,14,6,0,1,5,14,6,0,1,6,14,6,0,1,112,14,6,0,1,113,14,6,0,1,114,14,6,0,1,115,14,6,0,1,116,14,6,0,1,117,14,6,0,1,118,14,6,0,1,1,15,1,1,2,2,15,1,1,2,3,15,1,1,2,4,15,1,1,2,5,15,1,1,2,113,15,1,1,2,114,15,1,1,2,115,15,1,1,2,116,15,1,1,2,117,15,1,1,2,1,15,2,1,4,2,15,2,1,0,4,15,2,1,0,5,15,2,1,3,113,15,2,1,4,114,15,2,1,0,116,15,2,1,0,117,15,2,1,3,1,15,3,1,4,5,15,3,1,3,113,15,3,1,4,117,15,3,1,3,1,15,4,1,4,2,15,4,1,0,4,15,4,1,0,5,15,4,1,3,113,15,4,1,4,114,15,4,1,0,116,15,4,1,0,117,15,4,1,3,1,15,5,1,1,2,15,5,1,1,3,15,5,1,1,4,15,5,1,1,5,15,5,1,1,113,15,5,1,1,114,15,5,1,1,115,15,5,1,1,116,15,5,1,1,117,15,5,1,1,2,16,2,1,2,3,16,2,1,2,4,16,2,1,2,114,16,2,1,2,115,16,2,1,2,116,16,2,1,2,2,16,3,1,4,3,16,3,1,0,4,16,3,1,3,114,16,3,1,4,115,16,3,1,0,116,16,3,1,3,2,16,4,1,1,3,16,4,1,1,4,16,4,1,1,114,16,4,1,1,115,16,4,1,1,116,16,4,1,1,3,17,3,1,9,115,17,3,1,9,3,18,3,1,12,115,18,3,1,12,3,19,3,19,12,115,19,3,19,12]}};var Rl={spear:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#TEAM",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.54,.22,.54,0,1.88,0,"m#6d757d",0,0,0],[.44,.1,.44,0,2.02,0,"m#6d757d",0,0,0],[.07,.3,.05,0,1.72,.27,"m#6d757d",0,0,0],[.2,.2,.5,-.35,1.28,.16,"m#6d757d",12,0,0],[.2,.2,.5,.34,1.2,.2,"m#6d757d",0,0,0],[.62,.86,.09,.34,1.1,.48,"c#TEAM",0,0,0],[.68,.1,.1,.34,1.52,.48,"m#6d757d",0,0,0],[.68,.1,.1,.34,.68,.48,"m#6d757d",0,0,0],[.2,.2,.06,.34,1.1,.54,"m#b98a3a",0,0,0],[.07,2.9,.07,-.36,1.62,.44,"w#6b4226",9,0,0],[.13,.4,.06,-.36,3.18,.69,"m#6d757d",9,0,0],[.52,.3,.3,0,1.34,0,"m#6d757d",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#8b7a50",0,0,0],[.24,.2,.3,.125,.1,.02,"c#5d3f28",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#8b7a50",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#5d3f28",0,0,0]]}],sword:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#TEAM",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.54,.22,.54,0,1.88,0,"m#6d757d",0,0,0],[.44,.1,.44,0,2.02,0,"m#6d757d",0,0,0],[.07,.3,.05,0,1.72,.27,"m#6d757d",0,0,0],[.2,.55,.22,-.36,1.38,.16,"m#6d757d",-70,0,0],[.2,.2,.5,.34,1.2,.2,"m#6d757d",0,0,0],[.62,.86,.09,.34,1.1,.48,"c#TEAM",0,0,0],[.2,.86,.1,.34,1.1,.485,"c#TRIM",0,0,0],[.08,1,.05,-.36,1.98,.62,"m#c9d1d8",24,0,0],[.28,.07,.08,-.36,1.5,.42,"m#b98a3a",24,0,0],[.52,.3,.3,0,1.34,0,"m#6d757d",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"m#565d64",0,0,0],[.24,.2,.3,.125,.1,.02,"c#5d3f28",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"m#565d64",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#5d3f28",0,0,0]]}],archer:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#5d3f28",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.54,.3,.54,0,1.84,-.03,"c#TEAM",0,0,0],[.54,.4,.12,0,1.6,-.24,"c#TEAM",0,0,0],[.2,.2,.66,.27,1.36,.34,"c#TEAM",0,0,0],[.2,.2,.4,-.32,1.36,.02,"c#TEAM",0,0,0],[.06,.5,.07,.27,1.62,.74,"w#6b4226",-14,0,0],[.06,.5,.07,.27,1.14,.74,"w#6b4226",14,0,0],[.06,.3,.06,.27,1.94,.6,"w#6b4226",-42,0,0],[.06,.3,.06,.27,.82,.6,"w#6b4226",42,0,0],[.02,.72,.02,.27,1.69,.33,"c#d8c9a4",-29,0,0],[.02,.72,.02,.27,1.07,.33,"c#d8c9a4",29,0,0],[.03,.03,.8,.27,1.38,.5,"w#b58d58",0,0,0],[.22,.6,.14,-.1,1.2,-.22,"c#5d3f28",0,0,18]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#8b7a50",0,0,0],[.24,.2,.3,.125,.1,.02,"c#5d3f28",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#8b7a50",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#5d3f28",0,0,0]]}],horse:[{n:"body",p:[0,0,0],b:[[.62,.64,1.5,0,1.18,0,"c#5b3a22",0,0,0],[.72,.72,.9,0,1.17,-.05,"c#TEAM",0,0,0],[.76,.1,.94,0,.84,-.05,"c#TRIM",0,0,0],[.32,.8,.42,0,1.72,.82,"c#5b3a22",28,0,0],[.32,.36,.66,0,2.1,1.12,"c#5b3a22",14,0,0],[.1,.7,.16,0,1.92,.64,"c#1f1611",28,0,0],[.14,.7,.14,0,1,-.82,"c#1f1611",-14,0,0],[.34,.1,.3,0,2.14,1.2,"c#5d3f28",14,0,0],[.5,.72,.27,0,1.8,-.1,"c#TEAM",0,0,0],[.52,.09,.29,0,1.52,-.1,"c#5d3f28",0,0,0],[.46,.46,.46,0,2.4,-.1,"s#c58f6b",0,0,0],[.48,.14,.48,0,2.57,-.11,"c#4a2f1d",0,0,0],[.48,.3,.1,0,2.44,-.3,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,2.4,.135,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,2.4,.135,"c#1b2a3a",0,0,0],[.12,.08,.06,0,2.33,.15,"s#b57c59",0,0,0],[.54,.22,.54,0,2.6,-.1,"m#6d757d",0,0,0],[.44,.1,.44,0,2.74,-.1,"m#6d757d",0,0,0],[.07,.3,.05,0,2.44,.17,"m#6d757d",0,0,0],[.2,.2,.5,-.35,2,.06,"m#6d757d",0,0,0],[.2,.2,.5,.34,1.92,.1,"m#6d757d",0,0,0],[.08,.08,3.4,-.42,1.96,.8,"w#6b4226",0,0,0],[.12,.12,.3,-.42,1.96,2.6,"m#6d757d",0,0,0],[.52,.3,.3,0,2.06,-.1,"m#6d757d",0,0,0],[.24,.62,.26,.34,1.34,-.04,"c#8b7a50",0,0,0],[.24,.62,.26,-.34,1.34,-.04,"c#8b7a50",0,0,0]]},{n:"legL",p:[.2,.9,.58],b:[[.2,.75,.2,.2,.5,.58,"c#5b3a22",0,0,0],[.21,.16,.21,.2,.08,.58,"c#1f1611",0,0,0]]},{n:"legR",p:[-.2,.9,.58],b:[[.2,.75,.2,-.2,.5,.58,"c#5b3a22",0,0,0],[.21,.16,.21,-.2,.08,.58,"c#1f1611",0,0,0]]},{n:"legR",p:[.2,.9,-.58],b:[[.2,.75,.2,.2,.5,-.58,"c#5b3a22",0,0,0],[.21,.16,.21,.2,.08,-.58,"c#1f1611",0,0,0]]},{n:"legL",p:[-.2,.9,-.58],b:[[.2,.75,.2,-.2,.5,-.58,"c#5b3a22",0,0,0],[.21,.16,.21,-.2,.08,-.58,"c#1f1611",0,0,0]]}],musketeer:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#TEAM",0,0,0],[.52,.09,.29,0,.8,0,"c#ece6d6",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.2,.2,.62,-.31,1.3,.24,"c#TEAM",-4,24,0],[.2,.2,.7,.28,1.27,.32,"c#TEAM",-6,-28,0],[.17,.17,.14,-.19,1.31,.52,"s#c58f6b",0,0,0],[.17,.17,.14,.11,1.29,.66,"s#c58f6b",0,0,0],[.064,.074,.966,-.12,1.38,.706,"w#6b4226",0,0,0],[.051,.051,1.15,-.12,1.435,.89,"m#6d757d",0,0,0],[.064,.138,.386,-.12,1.316,.062,"w#6b4226",-14,0,0],[.037,.092,.11,-.074,1.454,.338,"m#b98a3a",0,0,0],[.028,.074,.046,-.074,1.509,.292,"m#3b4148",-30,0,0],[.074,.083,.037,-.12,1.408,.78,"m#b98a3a",0,0,0],[.074,.083,.037,-.12,1.408,1.102,"m#b98a3a",0,0,0],[.028,.046,.11,-.12,1.306,.338,"m#b98a3a",0,0,0],[.5,.14,.5,0,1.96,0,"m#1d2125",0,0,0],[.86,.07,.7,0,1.9,.02,"m#1d2125",0,0,0],[.86,.15,.06,0,1.95,-.3,"m#1d2125",0,0,0],[.06,.15,.5,.4,1.95,0,"m#1d2125",0,0,0],[.06,.15,.5,-.4,1.95,0,"m#1d2125",0,0,0],[.1,.1,.04,.22,2,.27,"c#TRIM",0,0,0],[.1,.78,.3,0,1.08,0,"c#ece6d6",0,0,34],[.1,.78,.3,0,1.08,0,"c#ece6d6",0,0,-34],[.5,.24,.06,0,.66,-.13,"c#TEAM",0,0,0],[.2,.2,.12,-.27,.76,-.12,"m#1d2125",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#d9d3c4",0,0,0],[.24,.2,.3,.125,.1,.02,"c#1f1c1a",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#d9d3c4",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#1f1c1a",0,0,0]]}],rifleman:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#7c6d48",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.2,.2,.62,-.31,1.3,.24,"c#7c6d48",-4,24,0],[.2,.2,.7,.28,1.27,.32,"c#7c6d48",-6,-28,0],[.17,.17,.14,-.19,1.31,.52,"s#c58f6b",0,0,0],[.17,.17,.14,.11,1.29,.66,"s#c58f6b",0,0,0],[.064,.074,.874,-.12,1.38,.642,"w#6b4226",0,0,0],[.046,.046,.966,-.12,1.435,.798,"m#3b4148",0,0,0],[.064,.156,.386,-.12,1.316,.044,"w#6b4226",-10,0,0],[.055,.064,.239,-.12,1.444,.302,"m#6d757d",0,0,0],[.11,.032,.032,-.056,1.454,.265,"m#6d757d",0,0,0],[.046,.046,.046,.009,1.435,.265,"m#6d757d",0,0,0],[.055,.092,.138,-.12,1.306,.412,"m#3b4148",0,0,0],[.028,.046,.028,-.12,1.49,1.24,"m#3b4148",0,0,0],[.037,.037,.055,-.12,1.49,.504,"m#3b4148",0,0,0],[.028,.046,.092,-.12,1.297,.265,"m#3b4148",0,0,0],[.5,.18,.5,0,1.95,0,"m#6d757d",0,0,0],[.68,.06,.68,0,1.87,0,"m#6d757d",0,0,0],[.52,.1,.3,0,1.36,0,"c#TEAM",0,0,0],[.44,.44,.2,0,1.12,-.24,"c#5f5236",0,0,0],[.54,.3,.29,0,.66,0,"c#7c6d48",0,0,0],[.22,.2,.1,.14,.84,.17,"c#5d3f28",0,0,0],[.22,.2,.1,-.14,.84,.17,"c#5d3f28",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#6f6242",0,0,0],[.24,.2,.3,.125,.1,.02,"c#5d3f28",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#6f6242",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#5d3f28",0,0,0]]}],gunner:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#7c6d48",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.5,.18,.5,0,1.95,0,"m#6d757d",0,0,0],[.68,.06,.68,0,1.87,0,"m#6d757d",0,0,0],[.52,.1,.3,0,1.36,0,"c#TEAM",0,0,0],[.18,.18,.6,.28,1.2,.3,"c#7c6d48",0,0,0],[.18,.18,.6,-.28,1.2,.3,"c#7c6d48",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#6f6242",0,0,0],[.24,.2,.3,.125,.1,.02,"c#5d3f28",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#6f6242",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#5d3f28",0,0,0]]}],assaulter:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#5a6440",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.2,.2,.62,-.31,1.3,.24,"c#5a6440",-4,24,0],[.2,.2,.7,.28,1.27,.32,"c#5a6440",-6,-28,0],[.17,.17,.14,-.19,1.31,.52,"s#c58f6b",0,0,0],[.17,.17,.14,.11,1.29,.66,"s#c58f6b",0,0,0],[.064,.083,.386,-.12,1.408,.375,"m#3b4148",0,0,0],[.046,.046,.276,-.12,1.417,.688,"m#3b4148",0,0,0],[.083,.074,.166,-.12,1.417,.614,"m#6d757d",0,0,0],[.051,.294,.074,-.12,1.233,.467,"m#1d2125",-6,0,0],[.055,.166,.074,-.12,1.288,.246,"w#6b4226",18,0,0],[.055,.12,.276,-.12,1.362,.062,"w#6b4226",-10,0,0],[.028,.046,.028,-.12,1.472,.78,"m#3b4148",0,0,0],[.037,.037,.046,-.12,1.472,.274,"m#3b4148",0,0,0],[.56,.22,.56,0,1.92,-.01,"m#465030",0,0,0],[.6,.1,.62,0,1.84,-.02,"m#465030",0,0,0],[.42,.46,.2,0,1.14,-.24,"c#3f472c",0,0,0],[.52,.1,.29,0,1.36,0,"c#TEAM",0,0,0],[.16,.22,.1,.15,.95,.17,"c#5d3f28",0,0,0],[.16,.22,.1,-.15,.95,.17,"c#5d3f28",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#4f5838",0,0,0],[.24,.2,.3,.125,.1,.02,"c#5d3f28",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#4f5838",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#5d3f28",0,0,0]]}],trooper:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#6a7258",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.2,.2,.62,-.31,1.3,.24,"c#6a7258",-4,24,0],[.2,.2,.7,.28,1.27,.32,"c#6a7258",-6,-28,0],[.17,.17,.14,-.19,1.31,.52,"s#c58f6b",0,0,0],[.17,.17,.14,.11,1.29,.66,"s#c58f6b",0,0,0],[.064,.12,.368,-.12,1.398,.32,"m#1d2125",0,0,0],[.074,.083,.313,-.12,1.417,.651,"m#3b4148",0,0,0],[.037,.037,.239,-.12,1.426,.909,"m#1d2125",0,0,0],[.055,.055,.074,-.12,1.426,1.038,"m#1d2125",0,0,0],[.051,.248,.101,-.12,1.242,.44,"m#1d2125",-14,0,0],[.051,.166,.074,-.12,1.27,.21,"m#1d2125",20,0,0],[.046,.055,.184,-.12,1.408,.062,"m#3b4148",0,0,0],[.055,.156,.12,-.12,1.371,-.048,"m#1d2125",0,0,0],[.046,.028,.506,-.12,1.472,.486,"m#3b4148",0,0,0],[.064,.092,.129,-.12,1.527,.338,"m#3b4148",0,0,0],[.046,.055,.009,-.12,1.536,.407,"e#ff3b2f",0,0,0],[.037,.12,.046,-.12,1.325,.725,"m#1d2125",0,0,0],[.56,.3,.56,0,1.9,-.01,"c#4b5342",0,0,0],[.58,.12,.3,0,1.78,-.14,"c#4b5342",0,0,0],[.5,.1,.1,0,1.8,.24,"m#1d2125",0,0,0],[.14,.1,.14,0,2.02,.26,"m#1d2125",0,0,0],[.54,.5,.34,0,1.16,0,"c#3a4034",0,0,0],[.44,.5,.2,0,1.18,-.26,"c#4b5342",0,0,0],[.14,.18,.08,.16,1,.2,"c#6a7258",0,0,0],[.14,.18,.08,0,1,.2,"c#6a7258",0,0,0],[.14,.18,.08,-.16,1,.2,"c#6a7258",0,0,0],[.22,.08,.24,.36,1.32,.06,"c#TEAM",0,0,0],[.05,.4,.05,.18,1.62,-.3,"m#1d2125",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#4b5342",0,0,0],[.24,.2,.3,.125,.1,.02,"c#26231f",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#4b5342",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#26231f",0,0,0]]}],missileer:[{n:"body",p:[0,0,0],b:[[.5,.72,.27,0,1.08,0,"c#6a7258",0,0,0],[.52,.09,.29,0,.8,0,"c#5d3f28",0,0,0],[.46,.46,.46,0,1.68,0,"s#c58f6b",0,0,0],[.48,.14,.48,0,1.85,-.01,"c#4a2f1d",0,0,0],[.48,.3,.1,0,1.72,-.2,"c#4a2f1d",0,0,0],[.07,.06,.02,.11,1.68,.235,"c#1b2a3a",0,0,0],[.07,.06,.02,-.11,1.68,.235,"c#1b2a3a",0,0,0],[.12,.08,.06,0,1.61,.25,"s#b57c59",0,0,0],[.56,.3,.56,0,1.9,-.01,"c#4b5342",0,0,0],[.5,.1,.1,0,1.8,.24,"m#1d2125",0,0,0],[.54,.5,.34,0,1.16,0,"c#3a4034",0,0,0],[.2,.5,.2,-.35,1.42,.06,"c#6a7258",-140,0,0],[.2,.2,.6,.3,1.36,.28,"c#6a7258",-20,-20,0],[.264,.109,1.265,-.32,1.808,.188,"m#59653a",0,0,0],[.109,.264,1.265,-.32,1.808,.188,"m#59653a",0,0,0],[.187,.187,1.265,-.32,1.808,.188,"m#59653a",0,0,0],[.33,.33,.11,-.32,1.808,.826,"m#465030",0,0,0],[.33,.33,.11,-.32,1.808,-.45,"m#465030",0,0,0],[.22,.22,.022,-.32,1.808,.886,"m#1d2125",0,0,0],[.176,.286,.33,-.54,1.83,.276,"m#3b4148",0,0,0],[.132,.132,.022,-.54,1.874,.447,"g#4d8aa8",0,0,0],[.077,.22,.099,-.32,1.566,.342,"m#1d2125",14,0,0],[.055,.176,.077,-.32,1.588,.078,"m#1d2125",0,0,0],[.066,.055,.44,-.298,1.973,.155,"m#3b4148",0,0,0]]},{n:"legL",p:[.125,.74,0],b:[[.23,.56,.25,.125,.46,0,"c#4b5342",0,0,0],[.24,.2,.3,.125,.1,.02,"c#26231f",0,0,0]]},{n:"legR",p:[-.125,.74,0],b:[[.23,.56,.25,-.125,.46,0,"c#4b5342",0,0,0],[.24,.2,.3,-.125,.1,.02,"c#26231f",0,0,0]]}],catapult:[{n:"body",p:[0,0,0],b:[[.3,.3,3.8,.95,.75,0,"w#8d6238",0,0,0],[.3,.3,3.8,-.95,.75,0,"w#8d6238",0,0,0],[2.2,.25,.3,0,.75,1.7,"w#6b4226",0,0,0],[2.2,.25,.3,0,.75,-1.7,"w#6b4226",0,0,0],[.26,2.2,.3,.95,1.9,.35,"w#8d6238",0,0,0],[.26,2.2,.3,-.95,1.9,.35,"w#8d6238",0,0,0],[.2,2.3,.2,.95,1.8,-.4,"w#6b4226",38,0,0],[.2,2.3,.2,-.95,1.8,-.4,"w#6b4226",38,0,0],[2.3,.34,.34,0,2.9,.4,"c#5d3f28",0,0,0],[2.4,.16,.16,0,1,.2,"m#3b4148",0,0,0],[.5,.34,.4,0,.95,.2,"c#d8c9a4",0,0,0],[.22,.456,1.1,1.25,.55,1.25,"w#6b4226",0,0,0],[.22,.456,1.1,1.25,.55,1.25,"w#6b4226",45,0,0],[.22,.456,1.1,1.25,.55,1.25,"w#6b4226",90,0,0],[.22,.456,1.1,1.25,.55,1.25,"w#6b4226",135,0,0],[.3,.44,.44,1.25,.55,1.25,"m#3b4148",0,0,0],[.22,.456,1.1,1.25,.55,-1.25,"w#6b4226",0,0,0],[.22,.456,1.1,1.25,.55,-1.25,"w#6b4226",45,0,0],[.22,.456,1.1,1.25,.55,-1.25,"w#6b4226",90,0,0],[.22,.456,1.1,1.25,.55,-1.25,"w#6b4226",135,0,0],[.3,.44,.44,1.25,.55,-1.25,"m#3b4148",0,0,0],[.22,.456,1.1,-1.25,.55,1.25,"w#6b4226",0,0,0],[.22,.456,1.1,-1.25,.55,1.25,"w#6b4226",45,0,0],[.22,.456,1.1,-1.25,.55,1.25,"w#6b4226",90,0,0],[.22,.456,1.1,-1.25,.55,1.25,"w#6b4226",135,0,0],[.3,.44,.44,-1.25,.55,1.25,"m#3b4148",0,0,0],[.22,.456,1.1,-1.25,.55,-1.25,"w#6b4226",0,0,0],[.22,.456,1.1,-1.25,.55,-1.25,"w#6b4226",45,0,0],[.22,.456,1.1,-1.25,.55,-1.25,"w#6b4226",90,0,0],[.22,.456,1.1,-1.25,.55,-1.25,"w#6b4226",135,0,0],[.3,.44,.44,-1.25,.55,-1.25,"m#3b4148",0,0,0]]},{n:"arm",p:[0,1,.2],b:[[.22,.22,3.4,0,1.95,-1.35,"w#b58d58",32,0,0],[.8,.16,.8,0,2.86,-2.8,"w#6b4226",32,0,0],[.56,.56,.56,0,3.2,-2.9,"r#77736d",32,0,0]]}],cannon:[{n:"body",p:[0,0,0],b:[[.48,.199,2.3,0,1.2,.55,"m#2f3338",-5,0,0],[.199,.48,2.3,0,1.2,.55,"m#2f3338",-5,0,0],[.341,.341,2.3,0,1.2,.55,"m#2f3338",-5,0,0],[.6,.249,.5,0,1.15,-.35,"m#2f3338",-5,0,0],[.249,.6,.5,0,1.15,-.35,"m#2f3338",-5,0,0],[.426,.426,.5,0,1.15,-.35,"m#2f3338",-5,0,0],[.58,.24,.16,0,1.29,1.62,"m#b98a3a",-5,0,0],[.24,.58,.16,0,1.29,1.62,"m#b98a3a",-5,0,0],[.412,.412,.16,0,1.29,1.62,"m#b98a3a",-5,0,0],[.54,.224,.1,0,1.22,.7,"m#b98a3a",-5,0,0],[.224,.54,.1,0,1.22,.7,"m#b98a3a",-5,0,0],[.383,.383,.1,0,1.22,.7,"m#b98a3a",-5,0,0],[.2,.2,.2,0,1.12,-.7,"m#b98a3a",0,0,0],[.24,.34,2.6,.34,.82,-.5,"w#8d6238",-18,0,0],[.24,.34,2.6,-.34,.82,-.5,"w#8d6238",-18,0,0],[.86,.2,.3,0,.5,-1.5,"w#6b4226",0,0,0],[1.8,.18,.18,0,.82,.3,"m#3b4148",0,0,0],[.32,.3,.4,0,.3,-1.85,"m#3b4148",0,0,0],[.16,.693,.148,.84,.82,1.046,"w#8d6238",-0,0,0],[.16,.693,.148,.84,1.348,.828,"w#8d6238",-45,0,0],[.16,.693,.148,.84,1.566,.3,"w#8d6238",-90,0,0],[.16,.693,.148,.84,1.348,-.228,"w#8d6238",-135,0,0],[.16,.693,.148,.84,.82,-.446,"w#8d6238",-180,0,0],[.16,.693,.148,.84,.292,-.228,"w#8d6238",-225,0,0],[.16,.693,.148,.84,.074,.3,"w#8d6238",-270,0,0],[.16,.693,.148,.84,.292,.828,"w#8d6238",-315,0,0],[.096,.082,1.476,.84,.82,.3,"w#6b4226",0,0,0],[.096,.082,1.476,.84,.82,.3,"w#6b4226",45,0,0],[.096,.082,1.476,.84,.82,.3,"w#6b4226",90,0,0],[.096,.082,1.476,.84,.82,.3,"w#6b4226",135,0,0],[.272,.246,.246,.84,.82,.3,"m#3b4148",0,0,0],[.16,.693,.148,-.84,.82,1.046,"w#8d6238",-0,0,0],[.16,.693,.148,-.84,1.348,.828,"w#8d6238",-45,0,0],[.16,.693,.148,-.84,1.566,.3,"w#8d6238",-90,0,0],[.16,.693,.148,-.84,1.348,-.228,"w#8d6238",-135,0,0],[.16,.693,.148,-.84,.82,-.446,"w#8d6238",-180,0,0],[.16,.693,.148,-.84,.292,-.228,"w#8d6238",-225,0,0],[.16,.693,.148,-.84,.074,.3,"w#8d6238",-270,0,0],[.16,.693,.148,-.84,.292,.828,"w#8d6238",-315,0,0],[.096,.082,1.476,-.84,.82,.3,"w#6b4226",0,0,0],[.096,.082,1.476,-.84,.82,.3,"w#6b4226",45,0,0],[.096,.082,1.476,-.84,.82,.3,"w#6b4226",90,0,0],[.096,.082,1.476,-.84,.82,.3,"w#6b4226",135,0,0],[.272,.246,.246,-.84,.82,.3,"m#3b4148",0,0,0],[.26,.26,.26,1.5,.13,-1.2,"m#1d2125",0,0,0],[.26,.26,.26,1.77,.13,-1.2,"m#1d2125",0,0,0],[.26,.26,.26,1.63,.13,-.95,"m#1d2125",0,0,0],[.26,.26,.26,1.63,.35,-1.1,"m#1d2125",0,0,0]]}],fieldgun:[{n:"body",p:[0,0,0],b:[[.24,.099,2.6,0,1.25,1.35,"m#465030",-8,0,0],[.099,.24,2.6,0,1.25,1.35,"m#465030",-8,0,0],[.17,.17,2.6,0,1.25,1.35,"m#465030",-8,0,0],[.34,.141,1.1,0,1.12,.5,"m#59653a",-8,0,0],[.141,.34,1.1,0,1.12,.5,"m#59653a",-8,0,0],[.241,.241,1.1,0,1.12,.5,"m#59653a",-8,0,0],[.34,.141,.2,0,1.42,2.6,"m#3b4148",-8,0,0],[.141,.34,.2,0,1.42,2.6,"m#3b4148",-8,0,0],[.241,.241,.2,0,1.42,2.6,"m#3b4148",-8,0,0],[1.9,1.15,.08,0,1.25,.35,"m#59653a",-8,0,0],[1.9,.45,.08,0,.5,.3,"m#59653a",12,0,0],[.34,.4,.9,0,1.08,-.15,"m#465030",-8,0,0],[.16,.2,2.6,.4,.5,-1.3,"m#59653a",-12,10,0],[.16,.2,2.6,-.4,.5,-1.3,"m#59653a",-12,-10,0],[1.9,.14,.14,0,.65,.1,"m#3b4148",0,0,0],[.24,.538,1.3,.98,.65,.1,"m#1d2125",0,0,0],[.24,.538,1.3,.98,.65,.1,"m#1d2125",45,0,0],[.24,.538,1.3,.98,.65,.1,"m#1d2125",90,0,0],[.24,.538,1.3,.98,.65,.1,"m#1d2125",135,0,0],[.32,.52,.52,.98,.65,.1,"m#59653a",0,0,0],[.24,.538,1.3,-.98,.65,.1,"m#1d2125",0,0,0],[.24,.538,1.3,-.98,.65,.1,"m#1d2125",45,0,0],[.24,.538,1.3,-.98,.65,.1,"m#1d2125",90,0,0],[.24,.538,1.3,-.98,.65,.1,"m#1d2125",135,0,0],[.32,.52,.52,-.98,.65,.1,"m#59653a",0,0,0],[.14,.14,.5,1.5,.07,-1.4,"m#b98a3a",0,0,0],[.14,.14,.5,1.67,.07,-1.4,"m#b98a3a",0,0,0],[.14,.14,.5,1.84,.07,-1.4,"m#b98a3a",0,0,0],[.14,.14,.5,1.5,.22,-1.4,"m#b98a3a",0,0,0],[.14,.14,.5,1.67,.22,-1.4,"m#b98a3a",0,0,0],[.14,.14,.5,1.84,.22,-1.4,"m#b98a3a",0,0,0]]}],tank:[{n:"body",p:[0,0,0],b:[[.56,.14,4,1.18,.09,0,"m#1d2125",0,0,0],[.56,.14,4.6,1.18,1,0,"m#1d2125",0,0,0],[.56,.75,.16,1.18,.56,2.35,"m#1d2125",18,0,0],[.56,.75,.16,1.18,.56,-2.35,"m#1d2125",-18,0,0],[.28,.8,4.3,1.18,.52,0,"m#1d2125",0,0,0],[.403,.298,.72,1.18,.42,-1.6,"m#465030",0,0,0],[.403,.298,.72,1.18,.42,-1.6,"m#465030",45,0,0],[.403,.298,.72,1.18,.42,-1.6,"m#465030",90,0,0],[.403,.298,.72,1.18,.42,-1.6,"m#465030",135,0,0],[.483,.288,.288,1.18,.42,-1.6,"m#3b4148",0,0,0],[.403,.298,.72,1.18,.42,-.8,"m#465030",0,0,0],[.403,.298,.72,1.18,.42,-.8,"m#465030",45,0,0],[.403,.298,.72,1.18,.42,-.8,"m#465030",90,0,0],[.403,.298,.72,1.18,.42,-.8,"m#465030",135,0,0],[.483,.288,.288,1.18,.42,-.8,"m#3b4148",0,0,0],[.403,.298,.72,1.18,.42,0,"m#465030",0,0,0],[.403,.298,.72,1.18,.42,0,"m#465030",45,0,0],[.403,.298,.72,1.18,.42,0,"m#465030",90,0,0],[.403,.298,.72,1.18,.42,0,"m#465030",135,0,0],[.483,.288,.288,1.18,.42,0,"m#3b4148",0,0,0],[.403,.298,.72,1.18,.42,.8,"m#465030",0,0,0],[.403,.298,.72,1.18,.42,.8,"m#465030",45,0,0],[.403,.298,.72,1.18,.42,.8,"m#465030",90,0,0],[.403,.298,.72,1.18,.42,.8,"m#465030",135,0,0],[.483,.288,.288,1.18,.42,.8,"m#3b4148",0,0,0],[.403,.298,.72,1.18,.42,1.6,"m#465030",0,0,0],[.403,.298,.72,1.18,.42,1.6,"m#465030",45,0,0],[.403,.298,.72,1.18,.42,1.6,"m#465030",90,0,0],[.403,.298,.72,1.18,.42,1.6,"m#465030",135,0,0],[.483,.288,.288,1.18,.42,1.6,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-2.1,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-1.8,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-1.5,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-1.2,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-.9,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-.6,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,-.3,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,0,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,.3,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,.6,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,.9,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,1.2,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,1.5,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,1.8,"m#3b4148",0,0,0],[.59,.06,.1,1.18,1.08,2.1,"m#3b4148",0,0,0],[.56,.14,4,-1.18,.09,0,"m#1d2125",0,0,0],[.56,.14,4.6,-1.18,1,0,"m#1d2125",0,0,0],[.56,.75,.16,-1.18,.56,2.35,"m#1d2125",18,0,0],[.56,.75,.16,-1.18,.56,-2.35,"m#1d2125",-18,0,0],[.28,.8,4.3,-1.18,.52,0,"m#1d2125",0,0,0],[.403,.298,.72,-1.18,.42,-1.6,"m#465030",0,0,0],[.403,.298,.72,-1.18,.42,-1.6,"m#465030",45,0,0],[.403,.298,.72,-1.18,.42,-1.6,"m#465030",90,0,0],[.403,.298,.72,-1.18,.42,-1.6,"m#465030",135,0,0],[.483,.288,.288,-1.18,.42,-1.6,"m#3b4148",0,0,0],[.403,.298,.72,-1.18,.42,-.8,"m#465030",0,0,0],[.403,.298,.72,-1.18,.42,-.8,"m#465030",45,0,0],[.403,.298,.72,-1.18,.42,-.8,"m#465030",90,0,0],[.403,.298,.72,-1.18,.42,-.8,"m#465030",135,0,0],[.483,.288,.288,-1.18,.42,-.8,"m#3b4148",0,0,0],[.403,.298,.72,-1.18,.42,0,"m#465030",0,0,0],[.403,.298,.72,-1.18,.42,0,"m#465030",45,0,0],[.403,.298,.72,-1.18,.42,0,"m#465030",90,0,0],[.403,.298,.72,-1.18,.42,0,"m#465030",135,0,0],[.483,.288,.288,-1.18,.42,0,"m#3b4148",0,0,0],[.403,.298,.72,-1.18,.42,.8,"m#465030",0,0,0],[.403,.298,.72,-1.18,.42,.8,"m#465030",45,0,0],[.403,.298,.72,-1.18,.42,.8,"m#465030",90,0,0],[.403,.298,.72,-1.18,.42,.8,"m#465030",135,0,0],[.483,.288,.288,-1.18,.42,.8,"m#3b4148",0,0,0],[.403,.298,.72,-1.18,.42,1.6,"m#465030",0,0,0],[.403,.298,.72,-1.18,.42,1.6,"m#465030",45,0,0],[.403,.298,.72,-1.18,.42,1.6,"m#465030",90,0,0],[.403,.298,.72,-1.18,.42,1.6,"m#465030",135,0,0],[.483,.288,.288,-1.18,.42,1.6,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-2.1,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-1.8,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-1.5,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-1.2,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-.9,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-.6,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,-.3,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,0,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,.3,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,.6,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,.9,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,1.2,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,1.5,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,1.8,"m#3b4148",0,0,0],[.59,.06,.1,-1.18,1.08,2.1,"m#3b4148",0,0,0],[1.86,.8,4.5,0,.85,0,"m#59653a",0,0,0],[2.9,.16,4.7,0,1.2,-.05,"m#59653a",0,0,0],[2.4,.5,3.4,0,1.45,-.35,"m#59653a",0,0,0],[2.4,.16,1.15,0,1.3,1.75,"m#465030",38,0,0],[.3,.24,.3,.7,1.45,1.6,"m#465030",0,0,0],[.08,.08,.5,.7,1.45,1.9,"m#1d2125",0,0,0],[1.6,.1,1.1,0,1.73,-1.45,"m#3b4148",0,0,0],[.22,.22,.7,.8,1.35,-2.35,"m#1d2125",0,0,0],[.22,.22,.7,-.8,1.35,-2.35,"m#1d2125",0,0,0],[.5,.34,.9,1.3,1.45,-1.2,"m#465030",0,0,0],[.16,.16,1.9,-1.28,1.36,-.4,"w#6b4226",0,0,0],[.24,.24,.1,.95,1.42,2.2,"e#ffe9b0",0,0,0],[.24,.24,.1,-.95,1.42,2.2,"e#ffe9b0",0,0,0],[.62,.08,.3,-.6,.7,2.32,"m#1d2125",20,0,0],[.62,.08,.3,0,.7,2.32,"m#1d2125",20,0,0],[.62,.08,.3,.6,.7,2.32,"m#1d2125",20,0,0]]},{n:"turret",p:[0,1.8,-.1],b:[[1.9,.66,1.9,0,2.03,-.1,"m#59653a",0,0,0],[1.5,.62,2.3,0,2.02,-.15,"m#465030",0,0,0],[1,.56,.4,0,2.03,.98,"m#465030",0,0,0],[1.92,.2,.5,0,2.05,-.2,"c#TEAM",0,0,0],[.7,.2,.7,.42,2.46,-.4,"m#465030",0,0,0],[.56,.1,.56,.42,2.6,-.4,"m#3b4148",0,0,0],[.06,1.7,.06,-.75,3.1,-.85,"m#1d2125",0,0,0],[.1,.1,.8,-.35,2.62,.1,"m#1d2125",0,0,0],[.16,.22,.4,-.35,2.5,-.2,"m#3b4148",0,0,0],[1.2,.4,.5,0,2.05,-1.4,"m#59653a",0,0,0],[.24,.099,2.5,0,2.06,2.3,"m#465030",0,0,0],[.099,.24,2.5,0,2.06,2.3,"m#465030",0,0,0],[.17,.17,2.5,0,2.06,2.3,"m#465030",0,0,0],[.36,.149,.34,0,2.06,3.55,"m#3b4148",0,0,0],[.149,.36,.34,0,2.06,3.55,"m#3b4148",0,0,0],[.256,.256,.34,0,2.06,3.55,"m#3b4148",0,0,0],[.38,.157,.5,0,2.06,1.3,"m#59653a",0,0,0],[.157,.38,.5,0,2.06,1.3,"m#59653a",0,0,0],[.27,.27,.5,0,2.06,1.3,"m#59653a",0,0,0]]}],battletank:[{n:"body",p:[0,0,0],b:[[.6,.14,4.96,1.42,.09,0,"m#1d2125",0,0,0],[.6,.14,5.704,1.42,1,0,"m#1d2125",0,0,0],[.6,.75,.16,1.42,.56,2.914,"m#1d2125",18,0,0],[.6,.75,.16,1.42,.56,-2.914,"m#1d2125",-18,0,0],[.3,.8,5.332,1.42,.52,0,"m#1d2125",0,0,0],[.432,.298,.72,1.42,.42,-2.067,"m#535c49",0,0,0],[.432,.298,.72,1.42,.42,-2.067,"m#535c49",45,0,0],[.432,.298,.72,1.42,.42,-2.067,"m#535c49",90,0,0],[.432,.298,.72,1.42,.42,-2.067,"m#535c49",135,0,0],[.512,.288,.288,1.42,.42,-2.067,"m#3b4148",0,0,0],[.432,.298,.72,1.42,.42,-1.24,"m#535c49",0,0,0],[.432,.298,.72,1.42,.42,-1.24,"m#535c49",45,0,0],[.432,.298,.72,1.42,.42,-1.24,"m#535c49",90,0,0],[.432,.298,.72,1.42,.42,-1.24,"m#535c49",135,0,0],[.512,.288,.288,1.42,.42,-1.24,"m#3b4148",0,0,0],[.432,.298,.72,1.42,.42,-.413,"m#535c49",0,0,0],[.432,.298,.72,1.42,.42,-.413,"m#535c49",45,0,0],[.432,.298,.72,1.42,.42,-.413,"m#535c49",90,0,0],[.432,.298,.72,1.42,.42,-.413,"m#535c49",135,0,0],[.512,.288,.288,1.42,.42,-.413,"m#3b4148",0,0,0],[.432,.298,.72,1.42,.42,.413,"m#535c49",0,0,0],[.432,.298,.72,1.42,.42,.413,"m#535c49",45,0,0],[.432,.298,.72,1.42,.42,.413,"m#535c49",90,0,0],[.432,.298,.72,1.42,.42,.413,"m#535c49",135,0,0],[.512,.288,.288,1.42,.42,.413,"m#3b4148",0,0,0],[.432,.298,.72,1.42,.42,1.24,"m#535c49",0,0,0],[.432,.298,.72,1.42,.42,1.24,"m#535c49",45,0,0],[.432,.298,.72,1.42,.42,1.24,"m#535c49",90,0,0],[.432,.298,.72,1.42,.42,1.24,"m#535c49",135,0,0],[.512,.288,.288,1.42,.42,1.24,"m#3b4148",0,0,0],[.432,.298,.72,1.42,.42,2.067,"m#535c49",0,0,0],[.432,.298,.72,1.42,.42,2.067,"m#535c49",45,0,0],[.432,.298,.72,1.42,.42,2.067,"m#535c49",90,0,0],[.432,.298,.72,1.42,.42,2.067,"m#535c49",135,0,0],[.512,.288,.288,1.42,.42,2.067,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-2.635,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-2.325,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-2.015,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-1.705,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-1.395,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-1.085,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-.775,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-.465,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,-.155,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,.155,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,.465,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,.775,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,1.085,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,1.395,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,1.705,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,2.015,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,2.325,"m#3b4148",0,0,0],[.63,.06,.1,1.42,1.08,2.635,"m#3b4148",0,0,0],[.6,.14,4.96,-1.42,.09,0,"m#1d2125",0,0,0],[.6,.14,5.704,-1.42,1,0,"m#1d2125",0,0,0],[.6,.75,.16,-1.42,.56,2.914,"m#1d2125",18,0,0],[.6,.75,.16,-1.42,.56,-2.914,"m#1d2125",-18,0,0],[.3,.8,5.332,-1.42,.52,0,"m#1d2125",0,0,0],[.432,.298,.72,-1.42,.42,-2.067,"m#535c49",0,0,0],[.432,.298,.72,-1.42,.42,-2.067,"m#535c49",45,0,0],[.432,.298,.72,-1.42,.42,-2.067,"m#535c49",90,0,0],[.432,.298,.72,-1.42,.42,-2.067,"m#535c49",135,0,0],[.512,.288,.288,-1.42,.42,-2.067,"m#3b4148",0,0,0],[.432,.298,.72,-1.42,.42,-1.24,"m#535c49",0,0,0],[.432,.298,.72,-1.42,.42,-1.24,"m#535c49",45,0,0],[.432,.298,.72,-1.42,.42,-1.24,"m#535c49",90,0,0],[.432,.298,.72,-1.42,.42,-1.24,"m#535c49",135,0,0],[.512,.288,.288,-1.42,.42,-1.24,"m#3b4148",0,0,0],[.432,.298,.72,-1.42,.42,-.413,"m#535c49",0,0,0],[.432,.298,.72,-1.42,.42,-.413,"m#535c49",45,0,0],[.432,.298,.72,-1.42,.42,-.413,"m#535c49",90,0,0],[.432,.298,.72,-1.42,.42,-.413,"m#535c49",135,0,0],[.512,.288,.288,-1.42,.42,-.413,"m#3b4148",0,0,0],[.432,.298,.72,-1.42,.42,.413,"m#535c49",0,0,0],[.432,.298,.72,-1.42,.42,.413,"m#535c49",45,0,0],[.432,.298,.72,-1.42,.42,.413,"m#535c49",90,0,0],[.432,.298,.72,-1.42,.42,.413,"m#535c49",135,0,0],[.512,.288,.288,-1.42,.42,.413,"m#3b4148",0,0,0],[.432,.298,.72,-1.42,.42,1.24,"m#535c49",0,0,0],[.432,.298,.72,-1.42,.42,1.24,"m#535c49",45,0,0],[.432,.298,.72,-1.42,.42,1.24,"m#535c49",90,0,0],[.432,.298,.72,-1.42,.42,1.24,"m#535c49",135,0,0],[.512,.288,.288,-1.42,.42,1.24,"m#3b4148",0,0,0],[.432,.298,.72,-1.42,.42,2.067,"m#535c49",0,0,0],[.432,.298,.72,-1.42,.42,2.067,"m#535c49",45,0,0],[.432,.298,.72,-1.42,.42,2.067,"m#535c49",90,0,0],[.432,.298,.72,-1.42,.42,2.067,"m#535c49",135,0,0],[.512,.288,.288,-1.42,.42,2.067,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-2.635,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-2.325,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-2.015,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-1.705,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-1.395,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-1.085,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-.775,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-.465,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,-.155,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,.155,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,.465,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,.775,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,1.085,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,1.395,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,1.705,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,2.015,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,2.325,"m#3b4148",0,0,0],[.63,.06,.1,-1.42,1.08,2.635,"m#3b4148",0,0,0],[2.3,.8,5.9,0,.85,0,"m#535c49",0,0,0],[3.44,.3,5.8,0,1.28,-.1,"m#6f7862",0,0,0],[3.3,.14,1.5,0,1.24,2.65,"m#6f7862",12,0,0],[2.6,.5,.14,0,.8,3,"m#6f7862",-30,0,0],[3,.3,1.8,0,1.5,-2,"m#535c49",0,0,0],[2.4,.06,1.2,0,1.68,-2,"m#1d2125",0,0,0],[.1,.62,1.08,1.76,.98,-2.3,"m#535c49",0,0,0],[.1,.62,1.08,1.76,.98,-1.16,"m#6f7862",0,0,0],[.1,.62,1.08,1.76,.98,-.02,"m#535c49",0,0,0],[.1,.62,1.08,1.76,.98,1.12,"m#6f7862",0,0,0],[.1,.62,1.08,1.76,.98,2.26,"m#535c49",0,0,0],[.3,.18,.08,1.2,1.3,3.18,"e#fff0c4",0,0,0],[.1,.62,1.08,-1.76,.98,-2.3,"m#535c49",0,0,0],[.1,.62,1.08,-1.76,.98,-1.16,"m#6f7862",0,0,0],[.1,.62,1.08,-1.76,.98,-.02,"m#535c49",0,0,0],[.1,.62,1.08,-1.76,.98,1.12,"m#6f7862",0,0,0],[.1,.62,1.08,-1.76,.98,2.26,"m#535c49",0,0,0],[.3,.18,.08,-1.2,1.3,3.18,"e#fff0c4",0,0,0]]},{n:"turret",p:[0,1.6,-.4],b:[[2.5,.66,2.4,0,1.86,-.35,"m#6f7862",0,0,0],[2.9,.5,1.6,0,1.84,-.7,"m#535c49",0,0,0],[1.1,.56,1.4,.72,1.82,1.05,"m#6f7862",0,-24,0],[1.1,.56,1.4,-.72,1.82,1.05,"m#6f7862",0,24,0],[2.3,.5,.9,0,1.86,-1.95,"m#6f7862",0,0,0],[2.94,.16,.4,0,1.92,-.7,"c#TEAM",0,0,0],[.8,.16,.8,.6,2.26,-.5,"m#535c49",0,0,0],[.4,.4,.4,-.55,2.36,.1,"m#3b4148",0,0,0],[.26,.22,.02,-.55,2.4,.31,"g#7fd0ff",0,0,0],[.2,.26,.5,.6,2.46,-.3,"m#3b4148",0,0,0],[.09,.09,1,.6,2.5,.3,"m#1d2125",0,0,0],[.05,2,.05,1,3,-1.9,"m#1d2125",0,0,0],[.05,2,.05,-1,3,-1.9,"m#1d2125",0,0,0],[.16,.16,.36,1.4,1.95,.1,"m#1d2125",-25,25,0],[.16,.16,.36,1.4,1.95,.34,"m#1d2125",-25,25,0],[.16,.16,.36,1.4,1.95,.58,"m#1d2125",-25,25,0],[.16,.16,.36,-1.4,1.95,.1,"m#1d2125",-25,-25,0],[.16,.16,.36,-1.4,1.95,.34,"m#1d2125",-25,-25,0],[.16,.16,.36,-1.4,1.95,.58,"m#1d2125",-25,-25,0],[.26,.108,3.9,0,1.9,3.1,"m#6f7862",0,0,0],[.108,.26,3.9,0,1.9,3.1,"m#6f7862",0,0,0],[.185,.185,3.9,0,1.9,3.1,"m#6f7862",0,0,0],[.4,.166,.8,0,1.9,2.9,"m#535c49",0,0,0],[.166,.4,.8,0,1.9,2.9,"m#535c49",0,0,0],[.284,.284,.8,0,1.9,2.9,"m#535c49",0,0,0],[.34,.141,.22,0,1.9,5,"m#3b4148",0,0,0],[.141,.34,.22,0,1.9,5,"m#3b4148",0,0,0],[.241,.241,.22,0,1.9,5,"m#3b4148",0,0,0],[.7,.5,.6,0,1.88,1.35,"m#535c49",0,0,0]]}],fighter:[{n:"body",p:[0,0,0],b:[[1.24,.514,3.4,0,0,.6,"m#59653a",0,0,0],[.514,1.24,3.4,0,0,.6,"m#59653a",0,0,0],[.88,.88,3.4,0,0,.6,"m#59653a",0,0,0],[.92,.381,2.6,0,.05,-2.2,"m#59653a",0,0,0],[.381,.92,2.6,0,.05,-2.2,"m#59653a",0,0,0],[.653,.653,2.6,0,.05,-2.2,"m#59653a",0,0,0],[1.36,.563,.9,0,0,2.1,"m#3b4148",0,0,0],[.563,1.36,.9,0,0,2.1,"m#3b4148",0,0,0],[.966,.966,.9,0,0,2.1,"m#3b4148",0,0,0],[.56,.232,1.2,0,.1,-3.6,"m#59653a",0,0,0],[.232,.56,1.2,0,.1,-3.6,"m#59653a",0,0,0],[.398,.398,1.2,0,.1,-3.6,"m#59653a",0,0,0],[9.6,.17,1.7,0,-.28,.7,"m#59653a",0,0,0],[5.2,.22,2.1,0,-.28,.6,"m#465030",0,0,0],[1,.19,1.72,3.6,-.28,.7,"c#TEAM",0,0,0],[1,.19,1.72,-3.6,-.28,.7,"c#TEAM",0,0,0],[.26,.2,1.74,2.95,-.28,.7,"c#TRIM",0,0,0],[.26,.2,1.74,-2.95,-.28,.7,"c#TRIM",0,0,0],[3.7,.12,.95,0,.2,-3.75,"m#59653a",0,0,0],[.14,1.5,1,0,.95,-3.85,"m#59653a",0,0,0],[.16,.5,1.02,0,1.4,-3.86,"c#TEAM",0,0,0],[.7,.5,1.7,0,.72,.1,"g#2b4a5c",0,0,0],[.74,.08,.1,0,.98,.5,"m#465030",0,0,0],[.74,.54,.08,0,.72,.1,"m#465030",0,0,0],[.6,.4,.8,0,.62,-1,"m#59653a",0,0,0],[.12,.12,.9,1.6,-.24,1.8,"m#1d2125",0,0,0],[.12,.12,.9,-1.6,-.24,1.8,"m#1d2125",0,0,0],[.12,.12,.9,1.9,-.24,1.7,"m#1d2125",0,0,0],[.12,.12,.9,-1.9,-.24,1.7,"m#1d2125",0,0,0],[.7,.4,1.4,0,-.72,.2,"m#465030",0,0,0],[.1,.1,.5,.62,.14,2.2,"m#1d2125",0,0,0],[.1,.1,.5,-.62,.14,2.2,"m#1d2125",0,0,0]]},{n:"prop",p:[0,0,2.7],b:[[.28,3,.08,0,0,2.72,"m#1d2125",0,0,0],[.28,3,.08,0,0,2.72,"m#1d2125",0,0,60],[.28,3,.08,0,0,2.72,"m#1d2125",0,0,120],[.3,.3,.08,0,0,2.8,"m#d9b23a",0,0,0],[.36,.36,.4,0,0,2.86,"m#3b4148",0,0,0]]}],bomber:[{n:"body",p:[0,0,0],b:[[1.9,.787,9,0,0,.6,"m#59653a",0,0,0],[.787,1.9,9,0,0,.6,"m#59653a",0,0,0],[1.349,1.349,9,0,0,.6,"m#59653a",0,0,0],[1.4,.58,4,0,.15,-5.4,"m#59653a",0,0,0],[.58,1.4,4,0,.15,-5.4,"m#59653a",0,0,0],[.994,.994,4,0,.15,-5.4,"m#59653a",0,0,0],[1.44,.596,1.2,0,0,5.4,"g#2b4a5c",0,0,0],[.596,1.44,1.2,0,0,5.4,"g#2b4a5c",0,0,0],[1.022,1.022,1.2,0,0,5.4,"g#2b4a5c",0,0,0],[19,.3,2.6,0,.35,1.2,"m#59653a",0,0,0],[9,.36,3.1,0,.35,1.1,"m#465030",0,0,0],[1.6,.32,2.62,7.4,.35,1.2,"c#TEAM",0,0,0],[1.6,.32,2.62,-7.4,.35,1.2,"c#TEAM",0,0,0],[6.8,.2,1.6,0,.5,-6.9,"m#59653a",0,0,0],[.24,2.6,2,0,1.8,-6.9,"m#59653a",0,0,0],[.26,.8,2.02,0,2.6,-6.9,"c#TEAM",0,0,0],[1,.6,2,0,1,3.6,"g#2b4a5c",0,0,0],[.9,.6,.9,0,1.1,-.8,"g#2b4a5c",0,0,0],[.1,.1,.9,.16,1.2,-1.5,"m#1d2125",0,0,0],[.1,.1,.9,-.16,1.2,-1.5,"m#1d2125",0,0,0],[1.2,.1,3,0,-.94,.8,"m#1d2125",0,0,0],[1,.414,2.6,2.9,.25,2.5,"m#465030",0,0,0],[.414,1,2.6,2.9,.25,2.5,"m#465030",0,0,0],[.71,.71,2.6,2.9,.25,2.5,"m#465030",0,0,0],[1.08,.447,.5,2.9,.25,3.6,"m#3b4148",0,0,0],[.447,1.08,.5,2.9,.25,3.6,"m#3b4148",0,0,0],[.767,.767,.5,2.9,.25,3.6,"m#3b4148",0,0,0],[1,.414,2.6,-2.9,.25,2.5,"m#465030",0,0,0],[.414,1,2.6,-2.9,.25,2.5,"m#465030",0,0,0],[.71,.71,2.6,-2.9,.25,2.5,"m#465030",0,0,0],[1.08,.447,.5,-2.9,.25,3.6,"m#3b4148",0,0,0],[.447,1.08,.5,-2.9,.25,3.6,"m#3b4148",0,0,0],[.767,.767,.5,-2.9,.25,3.6,"m#3b4148",0,0,0],[1,.414,2.6,5.6,.25,2.5,"m#465030",0,0,0],[.414,1,2.6,5.6,.25,2.5,"m#465030",0,0,0],[.71,.71,2.6,5.6,.25,2.5,"m#465030",0,0,0],[1.08,.447,.5,5.6,.25,3.6,"m#3b4148",0,0,0],[.447,1.08,.5,5.6,.25,3.6,"m#3b4148",0,0,0],[.767,.767,.5,5.6,.25,3.6,"m#3b4148",0,0,0],[1,.414,2.6,-5.6,.25,2.5,"m#465030",0,0,0],[.414,1,2.6,-5.6,.25,2.5,"m#465030",0,0,0],[.71,.71,2.6,-5.6,.25,2.5,"m#465030",0,0,0],[1.08,.447,.5,-5.6,.25,3.6,"m#3b4148",0,0,0],[.447,1.08,.5,-5.6,.25,3.6,"m#3b4148",0,0,0],[.767,.767,.5,-5.6,.25,3.6,"m#3b4148",0,0,0]]},{n:"prop",p:[2.9,.25,3.98],b:[[.22,2.5,.07,2.9,.25,3.98,"m#1d2125",0,0,0],[.22,2.5,.07,2.9,.25,3.98,"m#1d2125",0,0,60],[.22,2.5,.07,2.9,.25,3.98,"m#1d2125",0,0,120],[.28,.28,.3,2.9,.25,4,"m#d9b23a",0,0,0]]},{n:"prop",p:[-2.9,.25,3.98],b:[[.22,2.5,.07,-2.9,.25,3.98,"m#1d2125",0,0,0],[.22,2.5,.07,-2.9,.25,3.98,"m#1d2125",0,0,60],[.22,2.5,.07,-2.9,.25,3.98,"m#1d2125",0,0,120],[.28,.28,.3,-2.9,.25,4,"m#d9b23a",0,0,0]]},{n:"prop",p:[5.6,.25,3.98],b:[[.22,2.5,.07,5.6,.25,3.98,"m#1d2125",0,0,0],[.22,2.5,.07,5.6,.25,3.98,"m#1d2125",0,0,60],[.22,2.5,.07,5.6,.25,3.98,"m#1d2125",0,0,120],[.28,.28,.3,5.6,.25,4,"m#d9b23a",0,0,0]]},{n:"prop",p:[-5.6,.25,3.98],b:[[.22,2.5,.07,-5.6,.25,3.98,"m#1d2125",0,0,0],[.22,2.5,.07,-5.6,.25,3.98,"m#1d2125",0,0,60],[.22,2.5,.07,-5.6,.25,3.98,"m#1d2125",0,0,120],[.28,.28,.3,-5.6,.25,4,"m#d9b23a",0,0,0]]}],jet:[{n:"body",p:[0,0,0],b:[[1.5,.8,7.6,0,0,-1,"m#8b969f",0,0,0],[.95,.8,3,0,.12,3.6,"m#8b969f",0,0,0],[.68,.6,1.5,0,.1,5.6,"m#69747d",0,0,0],[.4,.36,.9,0,.08,6.6,"m#69747d",0,0,0],[.16,.16,.7,0,.08,7.3,"m#1d2125",0,0,0],[.72,.55,2.2,0,.66,3,"g#c79a3c",0,0,0],[.76,.1,.12,0,.9,3.2,"m#69747d",0,0,0],[.8,.5,2.4,0,.5,1,"m#8b969f",0,0,0],[.7,.75,3.2,1,-.1,1,"m#69747d",0,0,0],[.7,.75,3.2,-1,-.1,1,"m#69747d",0,0,0],[.56,.56,.06,1,-.1,2.63,"m#1d2125",0,0,0],[.56,.56,.06,-1,-.1,2.63,"m#1d2125",0,0,0],[2,.16,4.2,1.6,0,-1,"m#8b969f",0,0,0],[1.4,.15,3,2.9,0,-1.7,"m#8b969f",0,0,0],[1.3,.14,1.9,4,0,-2.3,"m#69747d",0,0,0],[.5,.16,1.92,4.5,0,-2.3,"c#TEAM",0,0,0],[3.6,.15,.5,2.5,0,.1,"m#69747d",0,40,0],[1.7,.13,1.4,1.9,-.05,-5.2,"m#8b969f",0,0,0],[.8,.12,.9,2.8,-.05,-5.6,"m#69747d",0,0,0],[.13,1.9,1.6,.95,1.1,-4.3,"m#8b969f",-14,0,-14],[.15,.5,1.3,1.16,1.86,-4.5,"c#TEAM",-14,0,-14],[.92,.381,1.2,.5,0,-5.2,"m#3b4148",0,0,0],[.381,.92,1.2,.5,0,-5.2,"m#3b4148",0,0,0],[.653,.653,1.2,.5,0,-5.2,"m#3b4148",0,0,0],[.6,.6,.06,.5,0,-5.82,"e#ff9a3d",0,0,0],[.2,.083,2,3.2,-.35,-1.2,"m#d7dbde",0,0,0],[.083,.2,2,3.2,-.35,-1.2,"m#d7dbde",0,0,0],[.142,.142,2,3.2,-.35,-1.2,"m#d7dbde",0,0,0],[.4,.04,.4,3.2,-.35,-2,"m#d7dbde",0,0,0],[.04,.4,.4,3.2,-.35,-2,"m#d7dbde",0,0,0],[2,.16,4.2,-1.6,0,-1,"m#8b969f",0,0,0],[1.4,.15,3,-2.9,0,-1.7,"m#8b969f",0,0,0],[1.3,.14,1.9,-4,0,-2.3,"m#69747d",0,0,0],[.5,.16,1.92,-4.5,0,-2.3,"c#TEAM",0,0,0],[3.6,.15,.5,-2.5,0,.1,"m#69747d",0,-40,0],[1.7,.13,1.4,-1.9,-.05,-5.2,"m#8b969f",0,0,0],[.8,.12,.9,-2.8,-.05,-5.6,"m#69747d",0,0,0],[.13,1.9,1.6,-.95,1.1,-4.3,"m#8b969f",-14,0,14],[.15,.5,1.3,-1.16,1.86,-4.5,"c#TEAM",-14,0,14],[.92,.381,1.2,-.5,0,-5.2,"m#3b4148",0,0,0],[.381,.92,1.2,-.5,0,-5.2,"m#3b4148",0,0,0],[.653,.653,1.2,-.5,0,-5.2,"m#3b4148",0,0,0],[.6,.6,.06,-.5,0,-5.82,"e#ff9a3d",0,0,0],[.2,.083,2,-3.2,-.35,-1.2,"m#d7dbde",0,0,0],[.083,.2,2,-3.2,-.35,-1.2,"m#d7dbde",0,0,0],[.142,.142,2,-3.2,-.35,-1.2,"m#d7dbde",0,0,0],[.4,.04,.4,-3.2,-.35,-2,"m#d7dbde",0,0,0],[.04,.4,.4,-3.2,-.35,-2,"m#d7dbde",0,0,0]]}],helicopter:[{n:"body",p:[0,0,0],b:[[1.3,1.5,3.6,0,.1,.3,"m#5d6752",0,0,0],[1.1,1,1.4,0,-.1,2.5,"m#5d6752",0,0,0],[.8,.6,.7,0,-.3,3.4,"m#454e3d",0,0,0],[.86,.72,1.3,0,.66,2.4,"g#2b4a5c",0,0,0],[.96,.8,1.3,0,1.12,1.1,"g#2b4a5c",0,0,0],[.98,.08,1.32,0,1.54,1.1,"m#5d6752",0,0,0],[.9,.74,.1,0,.7,1.75,"m#5d6752",0,0,0],[.88,.5,.1,0,.9,3.02,"m#5d6752",-40,0,0],[1.5,.8,2,0,1.2,-.7,"m#454e3d",0,0,0],[.5,.5,.6,.7,1.25,-1.6,"m#1d2125",0,0,0],[.5,.5,.6,-.7,1.25,-1.6,"m#1d2125",0,0,0],[.7,.8,2,0,.4,-2.4,"m#5d6752",0,0,0],[.5,.55,3,0,.55,-4.6,"m#5d6752",0,0,0],[.52,.57,.5,0,.55,-4.2,"c#TEAM",0,0,0],[.2,1.9,.9,0,1.4,-6.2,"m#5d6752",-22,0,0],[2.6,.12,.7,0,.6,-5.9,"m#454e3d",0,0,0],[5.2,.16,.9,0,.1,.1,"m#454e3d",0,0,0],[.6,.18,.92,2.2,.1,.1,"c#TEAM",0,0,0],[.6,.18,.92,-2.2,.1,.1,"c#TEAM",0,0,0],[.44,.36,.5,0,-.72,2.7,"m#3b4148",0,0,0],[.36,.36,.5,0,-.35,3.85,"m#1d2125",0,0,0],[.14,.058,1.3,0,-.82,3.3,"m#1d2125",0,0,0],[.058,.14,1.3,0,-.82,3.3,"m#1d2125",0,0,0],[.099,.099,1.3,0,-.82,3.3,"m#1d2125",0,0,0],[.6,.249,1.5,1.5,-.3,.2,"m#3b4148",0,0,0],[.249,.6,1.5,1.5,-.3,.2,"m#3b4148",0,0,0],[.426,.426,1.5,1.5,-.3,.2,"m#3b4148",0,0,0],[.4,.4,.03,1.5,-.3,.97,"m#1d2125",0,0,0],[.14,.14,1.3,2.16,-.34,.25,"m#d7dbde",0,0,0],[.14,.14,1.3,2.16,-.06,.25,"m#d7dbde",0,0,0],[.14,.14,1.3,2.44,-.34,.25,"m#d7dbde",0,0,0],[.14,.14,1.3,2.44,-.06,.25,"m#d7dbde",0,0,0],[.12,.9,.12,.85,-.95,1.3,"m#3b4148",0,0,20],[.18,.249,.6,1.02,-1.3,1.3,"m#1d2125",0,0,0],[.18,.249,.6,1.02,-1.3,1.3,"m#1d2125",45,0,0],[.18,.249,.6,1.02,-1.3,1.3,"m#1d2125",90,0,0],[.18,.249,.6,1.02,-1.3,1.3,"m#1d2125",135,0,0],[.26,.24,.24,1.02,-1.3,1.3,"m#3b4148",0,0,0],[.6,.249,1.5,-1.5,-.3,.2,"m#3b4148",0,0,0],[.249,.6,1.5,-1.5,-.3,.2,"m#3b4148",0,0,0],[.426,.426,1.5,-1.5,-.3,.2,"m#3b4148",0,0,0],[.4,.4,.03,-1.5,-.3,.97,"m#1d2125",0,0,0],[.14,.14,1.3,-2.44,-.34,.25,"m#d7dbde",0,0,0],[.14,.14,1.3,-2.44,-.06,.25,"m#d7dbde",0,0,0],[.14,.14,1.3,-2.16,-.34,.25,"m#d7dbde",0,0,0],[.14,.14,1.3,-2.16,-.06,.25,"m#d7dbde",0,0,0],[.12,.9,.12,-.85,-.95,1.3,"m#3b4148",0,0,-20],[.18,.249,.6,-1.02,-1.3,1.3,"m#1d2125",0,0,0],[.18,.249,.6,-1.02,-1.3,1.3,"m#1d2125",45,0,0],[.18,.249,.6,-1.02,-1.3,1.3,"m#1d2125",90,0,0],[.18,.249,.6,-1.02,-1.3,1.3,"m#1d2125",135,0,0],[.26,.24,.24,-1.02,-1.3,1.3,"m#3b4148",0,0,0],[.14,.166,.4,0,-.2,-5.8,"m#1d2125",0,0,0],[.14,.166,.4,0,-.2,-5.8,"m#1d2125",45,0,0],[.14,.166,.4,0,-.2,-5.8,"m#1d2125",90,0,0],[.14,.166,.4,0,-.2,-5.8,"m#1d2125",135,0,0],[.22,.16,.16,0,-.2,-5.8,"m#3b4148",0,0,0]]},{n:"rotor",p:[0,2.2,-.4],b:[[.42,.07,11.4,0,2.2,-.4,"m#1d2125",0,18,0],[.42,.07,11.4,0,2.2,-.4,"m#1d2125",0,108,0],[.6,.16,.6,0,2.15,-.4,"m#3b4148",0,0,0],[.26,.7,.26,0,1.85,-.4,"m#3b4148",0,0,0]]},{n:"tail",p:[.24,2,-6.4],b:[[.06,2,.18,.24,2,-6.4,"m#1d2125",20,0,0],[.06,2,.18,.24,2,-6.4,"m#1d2125",110,0,0],[.12,.24,.24,.2,2,-6.4,"m#3b4148",0,0,0]]}],balloon:[{n:"body",p:[0,0,0],b:[[1.4,1,.868,0,5.9,0,"c#d8c9a4",0,0,0],[.868,1,1.4,0,5.9,0,"c#d8c9a4",0,0,0],[1.204,1,1.204,0,5.9,0,"c#d8c9a4",0,0,0],[3,1,1.86,0,6.6,0,"c#TEAM",0,0,0],[1.86,1,3,0,6.6,0,"c#TEAM",0,0,0],[2.58,1,2.58,0,6.6,0,"c#TEAM",0,0,0],[4.6,1,2.852,0,7.5,0,"c#d8c9a4",0,0,0],[2.852,1,4.6,0,7.5,0,"c#d8c9a4",0,0,0],[3.956,1,3.956,0,7.5,0,"c#d8c9a4",0,0,0],[5.6,1,3.472,0,8.5,0,"c#TEAM",0,0,0],[3.472,1,5.6,0,8.5,0,"c#TEAM",0,0,0],[4.816,1,4.816,0,8.5,0,"c#TEAM",0,0,0],[6,1,3.72,0,9.5,0,"c#d8c9a4",0,0,0],[3.72,1,6,0,9.5,0,"c#d8c9a4",0,0,0],[5.16,1,5.16,0,9.5,0,"c#d8c9a4",0,0,0],[5.6,1,3.472,0,10.5,0,"c#TEAM",0,0,0],[3.472,1,5.6,0,10.5,0,"c#TEAM",0,0,0],[4.816,1,4.816,0,10.5,0,"c#TEAM",0,0,0],[4.6,1,2.852,0,11.5,0,"c#d8c9a4",0,0,0],[2.852,1,4.6,0,11.5,0,"c#d8c9a4",0,0,0],[3.956,1,3.956,0,11.5,0,"c#d8c9a4",0,0,0],[3,1,1.86,0,12.3,0,"c#TEAM",0,0,0],[1.86,1,3,0,12.3,0,"c#TEAM",0,0,0],[2.58,1,2.58,0,12.3,0,"c#TEAM",0,0,0],[1.5,.8,1.5,0,2.4,0,"w#b58d58",0,0,0],[1.62,.16,1.62,0,2.84,0,"c#5d3f28",0,0,0],[.06,3,.06,.75,4.2,.75,"c#5d3f28",0,0,0],[.06,3,.06,.75,4.2,-.75,"c#5d3f28",0,0,0],[.06,3,.06,-.75,4.2,.75,"c#5d3f28",0,0,0],[.06,3,.06,-.75,4.2,-.75,"c#5d3f28",0,0,0]]}],loco:[{n:"body",p:[0,0,0],b:[[2.6,.3,7.2,0,1,0,"m#1d2125",0,0,0],[2.5,2.2,7,0,2.2,0,"m#4a5157",0,0,0],[1.9,.7,6.4,0,3.5,0,"m#5d666d",0,0,0],[2.54,.3,7.04,0,2.6,0,"c#TEAM",0,0,0],[2.4,1.6,.6,0,1.9,3.7,"m#5d666d",24,0,0],[.7,1.1,.7,0,4.2,2.4,"m#1d2125",0,0,0],[1.6,.9,1.8,0,4.1,-1.6,"m#4a5157",0,0,0],[.5,.5,.2,0,3.4,3.3,"e#ffe2a0",0,0,0],[2.4,.3,.5,0,.7,4,"m#3b4148",30,0,0],[.06,.2,.8,1.27,1.9,-2.2,"m#1d2125",0,0,0],[.06,.2,.8,1.27,1.9,-.7,"m#1d2125",0,0,0],[.06,.2,.8,1.27,1.9,.8,"m#1d2125",0,0,0],[.06,.2,.8,1.27,1.9,2.3,"m#1d2125",0,0,0],[.1,.1,.1,1.27,3.1,-3.2,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,-2.4,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,-1.6,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,-.8,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,0,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,.8,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,1.6,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,2.4,"m#5d666d",0,0,0],[.1,.1,.1,1.27,3.1,3.2,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,-2.6,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,-1.3,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,-1.3,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,-1.3,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,-1.3,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,-1.3,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,0,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,0,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,0,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,0,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,0,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,1.3,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,1.3,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,1.3,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,1.3,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,1.3,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,2.6,"m#5d666d",0,0,0],[.06,.2,.8,-1.27,1.9,-2.2,"m#1d2125",0,0,0],[.06,.2,.8,-1.27,1.9,-.7,"m#1d2125",0,0,0],[.06,.2,.8,-1.27,1.9,.8,"m#1d2125",0,0,0],[.06,.2,.8,-1.27,1.9,2.3,"m#1d2125",0,0,0],[.1,.1,.1,-1.27,3.1,-3.2,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,-2.4,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,-1.6,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,-.8,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,0,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,.8,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,1.6,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,2.4,"m#5d666d",0,0,0],[.1,.1,.1,-1.27,3.1,3.2,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,-2.6,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,-1.3,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,-1.3,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,-1.3,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,-1.3,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,-1.3,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,0,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,0,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,0,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,0,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,0,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,1.3,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,1.3,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,1.3,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,1.3,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,1.3,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,2.6,"m#5d666d",0,0,0]]}],guncar:[{n:"body",p:[0,0,0],b:[[2.6,.3,7.4,0,1,0,"m#1d2125",0,0,0],[2.5,1.3,7.2,0,1.75,0,"m#4a5157",0,0,0],[2.54,.24,7.24,0,2.2,0,"c#TEAM",0,0,0],[.06,.2,.8,1.27,1.7,-2.2,"m#1d2125",0,0,0],[.06,.2,.8,1.27,1.7,-.7,"m#1d2125",0,0,0],[.06,.2,.8,1.27,1.7,.8,"m#1d2125",0,0,0],[.06,.2,.8,1.27,1.7,2.3,"m#1d2125",0,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,-2.6,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,-2.6,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,-1.4,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,-1.4,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,-1.4,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,-1.4,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,-1.4,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,1.4,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,1.4,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,1.4,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,1.4,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,1.4,"m#5d666d",0,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",0,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",45,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",90,0,0],[.2,.414,1,.95,.5,2.6,"m#3b4148",135,0,0],[.28,.4,.4,.95,.5,2.6,"m#5d666d",0,0,0],[.06,.2,.8,-1.27,1.7,-2.2,"m#1d2125",0,0,0],[.06,.2,.8,-1.27,1.7,-.7,"m#1d2125",0,0,0],[.06,.2,.8,-1.27,1.7,.8,"m#1d2125",0,0,0],[.06,.2,.8,-1.27,1.7,2.3,"m#1d2125",0,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,-2.6,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,-2.6,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,-1.4,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,-1.4,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,-1.4,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,-1.4,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,-1.4,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,1.4,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,1.4,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,1.4,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,1.4,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,1.4,"m#5d666d",0,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",0,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",45,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",90,0,0],[.2,.414,1,-.95,.5,2.6,"m#3b4148",135,0,0],[.28,.4,.4,-.95,.5,2.6,"m#5d666d",0,0,0]]},{n:"turret",p:[0,2.4,0],b:[[2.2,1,2.4,0,2.95,0,"m#5d666d",0,0,0],[1.7,.9,2.9,0,2.95,0,"m#4a5157",0,0,0],[1.3,.2,1.3,0,3.52,0,"m#3b4148",0,0,0],[.28,.116,2.6,.35,3,2.5,"m#3b4148",-8,0,0],[.116,.28,2.6,.35,3,2.5,"m#3b4148",-8,0,0],[.199,.199,2.6,.35,3,2.5,"m#3b4148",-8,0,0],[.28,.116,2.6,-.35,3,2.5,"m#3b4148",-8,0,0],[.116,.28,2.6,-.35,3,2.5,"m#3b4148",-8,0,0],[.199,.199,2.6,-.35,3,2.5,"m#3b4148",-8,0,0]]}],missiletruck:[{n:"body",p:[0,0,0],b:[[2.4,.4,8,0,1,0,"m#454e3d",0,0,0],[2.5,1.5,1.8,0,1.9,3,"m#5d6752",0,0,0],[2.3,.6,.1,0,2.2,3.92,"g#2b4a5c",0,0,0],[2.54,.5,.9,0,2.2,3.1,"g#2b4a5c",0,0,0],[2.52,.24,1.82,0,1.55,3,"c#TEAM",0,0,0],[2.4,.5,1.6,0,1.4,1,"m#5d6752",0,0,0],[.4,.2,.08,.8,1.3,3.94,"e#fff0c4",0,0,0],[.4,.2,.08,-.8,1.3,3.94,"e#fff0c4",0,0,0],[.42,.514,1.24,1.08,.62,3,"m#1d2125",0,0,0],[.42,.514,1.24,1.08,.62,3,"m#1d2125",45,0,0],[.42,.514,1.24,1.08,.62,3,"m#1d2125",90,0,0],[.42,.514,1.24,1.08,.62,3,"m#1d2125",135,0,0],[.5,.496,.496,1.08,.62,3,"m#454e3d",0,0,0],[.42,.514,1.24,1.08,.62,.9,"m#1d2125",0,0,0],[.42,.514,1.24,1.08,.62,.9,"m#1d2125",45,0,0],[.42,.514,1.24,1.08,.62,.9,"m#1d2125",90,0,0],[.42,.514,1.24,1.08,.62,.9,"m#1d2125",135,0,0],[.5,.496,.496,1.08,.62,.9,"m#454e3d",0,0,0],[.42,.514,1.24,1.08,.62,-1.5,"m#1d2125",0,0,0],[.42,.514,1.24,1.08,.62,-1.5,"m#1d2125",45,0,0],[.42,.514,1.24,1.08,.62,-1.5,"m#1d2125",90,0,0],[.42,.514,1.24,1.08,.62,-1.5,"m#1d2125",135,0,0],[.5,.496,.496,1.08,.62,-1.5,"m#454e3d",0,0,0],[.42,.514,1.24,1.08,.62,-2.8,"m#1d2125",0,0,0],[.42,.514,1.24,1.08,.62,-2.8,"m#1d2125",45,0,0],[.42,.514,1.24,1.08,.62,-2.8,"m#1d2125",90,0,0],[.42,.514,1.24,1.08,.62,-2.8,"m#1d2125",135,0,0],[.5,.496,.496,1.08,.62,-2.8,"m#454e3d",0,0,0],[.42,.514,1.24,-1.08,.62,3,"m#1d2125",0,0,0],[.42,.514,1.24,-1.08,.62,3,"m#1d2125",45,0,0],[.42,.514,1.24,-1.08,.62,3,"m#1d2125",90,0,0],[.42,.514,1.24,-1.08,.62,3,"m#1d2125",135,0,0],[.5,.496,.496,-1.08,.62,3,"m#454e3d",0,0,0],[.42,.514,1.24,-1.08,.62,.9,"m#1d2125",0,0,0],[.42,.514,1.24,-1.08,.62,.9,"m#1d2125",45,0,0],[.42,.514,1.24,-1.08,.62,.9,"m#1d2125",90,0,0],[.42,.514,1.24,-1.08,.62,.9,"m#1d2125",135,0,0],[.5,.496,.496,-1.08,.62,.9,"m#454e3d",0,0,0],[.42,.514,1.24,-1.08,.62,-1.5,"m#1d2125",0,0,0],[.42,.514,1.24,-1.08,.62,-1.5,"m#1d2125",45,0,0],[.42,.514,1.24,-1.08,.62,-1.5,"m#1d2125",90,0,0],[.42,.514,1.24,-1.08,.62,-1.5,"m#1d2125",135,0,0],[.5,.496,.496,-1.08,.62,-1.5,"m#454e3d",0,0,0],[.42,.514,1.24,-1.08,.62,-2.8,"m#1d2125",0,0,0],[.42,.514,1.24,-1.08,.62,-2.8,"m#1d2125",45,0,0],[.42,.514,1.24,-1.08,.62,-2.8,"m#1d2125",90,0,0],[.42,.514,1.24,-1.08,.62,-2.8,"m#1d2125",135,0,0],[.5,.496,.496,-1.08,.62,-2.8,"m#454e3d",0,0,0],[.3,2.4,.3,.7,2.2,-.6,"m#3b4148",30,0,0],[.3,2.4,.3,-.7,2.2,-.6,"m#3b4148",30,0,0]]},{n:"rack",p:[0,1.4,-3.4],b:[[1.05,.85,5.6,-.6,3.05,-.9,"m#5d6752",-38,0,0],[1.05,.85,5.6,-.6,3.791,-1.489,"m#454e3d",-38,0,0],[1.05,.85,5.6,.6,3.05,-.9,"m#454e3d",-38,0,0],[1.05,.85,5.6,.6,3.791,-1.489,"m#5d6752",-38,0,0]]}],warship:[{n:"body",p:[0,0,0],b:[[5.04,3.4,1.591,0,.51,-10.214,"w#6b4226",0,0,0],[5.09,.544,1.591,0,.34,-10.214,"w#c9a15a",0,0,0],[4.939,.12,1.591,0,2.23,-10.214,"w#b58d58",0,0,0],[5.04,3.4,1.591,0,.51,-8.643,"w#6b4226",0,0,0],[5.09,.544,1.591,0,.34,-8.643,"w#c9a15a",0,0,0],[4.939,.12,1.591,0,2.23,-8.643,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,-7.071,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,-7.071,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,-7.071,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,-5.5,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,-5.5,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,-5.5,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,-3.929,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,-3.929,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,-3.929,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,-2.357,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,-2.357,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,-2.357,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,-.786,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,-.786,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,-.786,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,.786,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,.786,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,.786,"w#b58d58",0,0,0],[6,3.4,1.591,0,.51,2.357,"w#6b4226",0,0,0],[6.05,.544,1.591,0,.34,2.357,"w#c9a15a",0,0,0],[5.88,.12,1.591,0,2.23,2.357,"w#b58d58",0,0,0],[5.46,3.4,1.591,0,.51,3.929,"w#6b4226",0,0,0],[5.51,.544,1.591,0,.34,3.929,"w#c9a15a",0,0,0],[5.351,.12,1.591,0,2.23,3.929,"w#b58d58",0,0,0],[4.46,3.512,1.591,0,.566,5.5,"w#6b4226",0,0,0],[4.51,.544,1.591,0,.34,5.5,"w#c9a15a",0,0,0],[4.371,.12,1.591,0,2.342,5.5,"w#b58d58",0,0,0],[3.46,3.779,1.591,0,.7,7.071,"w#6b4226",0,0,0],[3.51,.544,1.591,0,.34,7.071,"w#c9a15a",0,0,0],[3.391,.12,1.591,0,2.609,7.071,"w#b58d58",0,0,0],[2.46,4.046,1.591,0,.833,8.643,"w#6b4226",0,0,0],[2.51,.544,1.591,0,.34,8.643,"w#c9a15a",0,0,0],[2.411,.12,1.591,0,2.876,8.643,"w#b58d58",0,0,0],[1.46,4.314,1.591,0,.967,10.214,"w#6b4226",0,0,0],[1.51,.544,1.591,0,.34,10.214,"w#c9a15a",0,0,0],[1.431,.12,1.591,0,3.144,10.214,"w#b58d58",0,0,0],[5.2,2,4.6,0,3.4,-8.4,"w#6b4226",0,0,0],[5.3,.3,4.7,0,4.3,-8.4,"w#c9a15a",0,0,0],[4.4,.8,.1,0,3.4,-10.75,"e#ffd98a",0,0,0],[.3,.3,6,0,5.2,12.4,"w#6b4226",-22,0,0],[.5,15,.5,0,9.5,6.2,"w#6b4226",0,0,0],[7.4,4.5,.12,0,7.2,6.7,"c#d8c9a4",0,0,0],[6.808,2.25,.12,0,6.75,6.86,"c#d8c9a4",0,0,0],[7.9,.18,.18,0,9.45,6.7,"w#6b4226",0,0,0],[6.2,3.75,.12,0,11.7,6.7,"c#d8c9a4",0,0,0],[5.704,1.875,.12,0,11.325,6.86,"c#d8c9a4",0,0,0],[6.7,.18,.18,0,13.575,6.7,"w#6b4226",0,0,0],[4.4,2.55,.12,0,15.15,6.7,"c#d8c9a4",0,0,0],[4.048,1.275,.12,0,14.895,6.86,"c#d8c9a4",0,0,0],[4.9,.18,.18,0,16.425,6.7,"w#6b4226",0,0,0],[.1,.7,1.8,0,17.6,5.3,"c#TEAM",0,0,0],[.5,18,.5,0,11,0,"w#6b4226",0,0,0],[7.4,5.4,.12,0,7.92,.5,"c#d8c9a4",0,0,0],[6.808,2.7,.12,0,7.38,.66,"c#d8c9a4",0,0,0],[7.9,.18,.18,0,10.62,.5,"w#6b4226",0,0,0],[6.2,4.5,.12,0,13.32,.5,"c#d8c9a4",0,0,0],[5.704,2.25,.12,0,12.87,.66,"c#d8c9a4",0,0,0],[6.7,.18,.18,0,15.57,.5,"w#6b4226",0,0,0],[4.4,3.06,.12,0,17.46,.5,"c#d8c9a4",0,0,0],[4.048,1.53,.12,0,17.154,.66,"c#d8c9a4",0,0,0],[4.9,.18,.18,0,18.99,.5,"w#6b4226",0,0,0],[.1,.7,1.8,0,20.6,-.9,"c#TEAM",0,0,0],[.5,13,.5,0,8.5,-6.6,"w#6b4226",0,0,0],[7.4,3.9,.12,0,6.72,-6.1,"c#d8c9a4",0,0,0],[6.808,1.95,.12,0,6.33,-5.94,"c#d8c9a4",0,0,0],[7.9,.18,.18,0,8.67,-6.1,"w#6b4226",0,0,0],[6.2,3.25,.12,0,10.62,-6.1,"c#d8c9a4",0,0,0],[5.704,1.625,.12,0,10.295,-5.94,"c#d8c9a4",0,0,0],[6.7,.18,.18,0,12.245,-6.1,"w#6b4226",0,0,0],[4.4,2.21,.12,0,13.61,-6.1,"c#d8c9a4",0,0,0],[4.048,1.105,.12,0,13.389,-5.94,"c#d8c9a4",0,0,0],[4.9,.18,.18,0,14.715,-6.1,"w#6b4226",0,0,0],[.1,.7,1.8,0,15.6,-7.5,"c#TEAM",0,0,0],[.7,.5,.6,2.95,1.3,-7,"m#1d2125",0,0,0],[.7,.5,.6,2.95,1.3,-5,"m#1d2125",0,0,0],[.7,.5,.6,2.95,1.3,-3,"m#1d2125",0,0,0],[.7,.5,.6,2.95,1.3,-1,"m#1d2125",0,0,0],[.7,.5,.6,2.95,1.3,1,"m#1d2125",0,0,0],[.7,.5,.6,2.95,1.3,3,"m#1d2125",0,0,0],[.9,.26,.26,3.2,1.3,-7,"m#2f3338",0,0,0],[.9,.26,.26,3.2,1.3,-5,"m#2f3338",0,0,0],[.9,.26,.26,3.2,1.3,-3,"m#2f3338",0,0,0],[.9,.26,.26,3.2,1.3,-1,"m#2f3338",0,0,0],[.9,.26,.26,3.2,1.3,1,"m#2f3338",0,0,0],[.9,.26,.26,3.2,1.3,3,"m#2f3338",0,0,0],[.7,.5,.6,-2.95,1.3,-7,"m#1d2125",0,0,0],[.7,.5,.6,-2.95,1.3,-5,"m#1d2125",0,0,0],[.7,.5,.6,-2.95,1.3,-3,"m#1d2125",0,0,0],[.7,.5,.6,-2.95,1.3,-1,"m#1d2125",0,0,0],[.7,.5,.6,-2.95,1.3,1,"m#1d2125",0,0,0],[.7,.5,.6,-2.95,1.3,3,"m#1d2125",0,0,0],[.9,.26,.26,-3.2,1.3,-7,"m#2f3338",0,0,0],[.9,.26,.26,-3.2,1.3,-5,"m#2f3338",0,0,0],[.9,.26,.26,-3.2,1.3,-3,"m#2f3338",0,0,0],[.9,.26,.26,-3.2,1.3,-1,"m#2f3338",0,0,0],[.9,.26,.26,-3.2,1.3,1,"m#2f3338",0,0,0],[.9,.26,.26,-3.2,1.3,3,"m#2f3338",0,0,0]]}],ironclad:[{n:"body",p:[0,0,0],b:[[4.704,2.8,1.734,0,.42,-11.143,"m#3f464d",0,0,0],[4.754,.448,1.734,0,.28,-11.143,"m#8d2b28",0,0,0],[4.61,.12,1.734,0,1.84,-11.143,"m#626d76",0,0,0],[4.704,2.8,1.734,0,.42,-9.429,"m#3f464d",0,0,0],[4.754,.448,1.734,0,.28,-9.429,"m#8d2b28",0,0,0],[4.61,.12,1.734,0,1.84,-9.429,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,-7.714,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,-7.714,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,-7.714,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,-6,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,-6,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,-6,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,-4.286,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,-4.286,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,-4.286,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,-2.571,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,-2.571,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,-2.571,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,-.857,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,-.857,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,-.857,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,.857,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,.857,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,.857,"m#626d76",0,0,0],[5.6,2.8,1.734,0,.42,2.571,"m#3f464d",0,0,0],[5.65,.448,1.734,0,.28,2.571,"m#8d2b28",0,0,0],[5.488,.12,1.734,0,1.84,2.571,"m#626d76",0,0,0],[5.096,2.8,1.734,0,.42,4.286,"m#3f464d",0,0,0],[5.146,.448,1.734,0,.28,4.286,"m#8d2b28",0,0,0],[4.994,.12,1.734,0,1.84,4.286,"m#626d76",0,0,0],[4.163,2.892,1.734,0,.466,6,"m#3f464d",0,0,0],[4.213,.448,1.734,0,.28,6,"m#8d2b28",0,0,0],[4.079,.12,1.734,0,1.932,6,"m#626d76",0,0,0],[3.229,3.112,1.734,0,.576,7.714,"m#3f464d",0,0,0],[3.279,.448,1.734,0,.28,7.714,"m#8d2b28",0,0,0],[3.165,.12,1.734,0,2.152,7.714,"m#626d76",0,0,0],[2.296,3.332,1.734,0,.686,9.429,"m#3f464d",0,0,0],[2.346,.448,1.734,0,.28,9.429,"m#8d2b28",0,0,0],[2.25,.12,1.734,0,2.372,9.429,"m#626d76",0,0,0],[1.363,3.552,1.734,0,.796,11.143,"m#3f464d",0,0,0],[1.413,.448,1.734,0,.28,11.143,"m#8d2b28",0,0,0],[1.335,.12,1.734,0,2.592,11.143,"m#626d76",0,0,0],[3.6,1.6,5.4,0,2.7,-1,"m#5b646c",0,0,0],[2.6,1.3,1.8,0,4,1,"m#6c757d",0,0,0],[2.7,.4,1.82,0,4.1,1,"g#2b4a5c",0,0,0],[1,4.4,1,0,5,-1.4,"m#c79a4a",0,0,0],[1.04,.8,1.04,0,7,-1.4,"m#1d2125",0,0,0],[1,4,1,0,4.8,-3.2,"m#c79a4a",0,0,0],[1.04,.8,1.04,0,6.6,-3.2,"m#1d2125",0,0,0],[.24,7,.24,0,5.5,3.2,"w#6b4226",0,0,0],[.08,.8,1.4,0,8.5,2.5,"c#TEAM",0,0,0],[3,1.1,2.8,0,2.7,6,"m#5b646c",0,0,0],[2.4,1.1,3.3,0,2.7,6,"m#5b646c",0,0,0],[.4,.166,2.8,.5,2.9,8.6,"m#3b4148",0,0,0],[.166,.4,2.8,.5,2.9,8.6,"m#3b4148",0,0,0],[.284,.284,2.8,.5,2.9,8.6,"m#3b4148",0,0,0],[.4,.166,2.8,-.5,2.9,8.6,"m#3b4148",0,0,0],[.166,.4,2.8,-.5,2.9,8.6,"m#3b4148",0,0,0],[.284,.284,2.8,-.5,2.9,8.6,"m#3b4148",0,0,0],[3,1.1,2.8,0,2.7,-7.4,"m#5b646c",0,0,0],[2.4,1.1,3.3,0,2.7,-7.4,"m#5b646c",0,0,0],[.4,.166,2.8,.5,2.9,-10,"m#3b4148",0,0,0],[.166,.4,2.8,.5,2.9,-10,"m#3b4148",0,0,0],[.284,.284,2.8,.5,2.9,-10,"m#3b4148",0,0,0],[.4,.166,2.8,-.5,2.9,-10,"m#3b4148",0,0,0],[.166,.4,2.8,-.5,2.9,-10,"m#3b4148",0,0,0],[.284,.284,2.8,-.5,2.9,-10,"m#3b4148",0,0,0]]}],destroyer:[{n:"body",p:[0,0,0],b:[[4.536,2.8,2.306,0,.42,-14.857,"m#7d8890",0,0,0],[4.586,.448,2.306,0,.28,-14.857,"m#8d2b28",0,0,0],[4.445,.12,2.306,0,1.84,-14.857,"m#626d76",0,0,0],[4.536,2.8,2.306,0,.42,-12.571,"m#7d8890",0,0,0],[4.586,.448,2.306,0,.28,-12.571,"m#8d2b28",0,0,0],[4.445,.12,2.306,0,1.84,-12.571,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,-10.286,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,-10.286,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,-10.286,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,-8,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,-8,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,-8,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,-5.714,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,-5.714,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,-5.714,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,-3.429,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,-3.429,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,-3.429,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,-1.143,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,-1.143,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,-1.143,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,1.143,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,1.143,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,1.143,"m#626d76",0,0,0],[5.4,2.8,2.306,0,.42,3.429,"m#7d8890",0,0,0],[5.45,.448,2.306,0,.28,3.429,"m#8d2b28",0,0,0],[5.292,.12,2.306,0,1.84,3.429,"m#626d76",0,0,0],[4.914,2.8,2.306,0,.42,5.714,"m#7d8890",0,0,0],[4.964,.448,2.306,0,.28,5.714,"m#8d2b28",0,0,0],[4.816,.12,2.306,0,1.84,5.714,"m#626d76",0,0,0],[4.014,2.892,2.306,0,.466,8,"m#7d8890",0,0,0],[4.064,.448,2.306,0,.28,8,"m#8d2b28",0,0,0],[3.934,.12,2.306,0,1.932,8,"m#626d76",0,0,0],[3.114,3.112,2.306,0,.576,10.286,"m#7d8890",0,0,0],[3.164,.448,2.306,0,.28,10.286,"m#8d2b28",0,0,0],[3.052,.12,2.306,0,2.152,10.286,"m#626d76",0,0,0],[2.214,3.332,2.306,0,.686,12.571,"m#7d8890",0,0,0],[2.264,.448,2.306,0,.28,12.571,"m#8d2b28",0,0,0],[2.17,.12,2.306,0,2.372,12.571,"m#626d76",0,0,0],[1.314,3.552,2.306,0,.796,14.857,"m#7d8890",0,0,0],[1.364,.448,2.306,0,.28,14.857,"m#8d2b28",0,0,0],[1.288,.12,2.306,0,2.592,14.857,"m#626d76",0,0,0],[3.8,1.8,9,0,2.8,1,"m#7d8890",0,0,0],[3.4,1.6,4,0,4.4,3,"m#8f9aa2",0,0,0],[3.44,.5,2.4,0,4.6,3.9,"g#2b4a5c",0,0,0],[2.2,2.4,2,0,6,2.2,"m#7d8890",0,0,0],[.4,5,.4,0,8.6,2,"m#626d76",0,0,0],[2.6,.2,.2,0,9.4,2,"m#626d76",0,0,0],[1.8,1.4,.3,0,10.6,2,"m#626d76",0,0,0],[1.4,1.4,.1,0,6.2,3.25,"m#4a545c",0,0,0],[2,2.6,2.6,0,4.6,-3,"m#626d76",0,0,0],[2.02,.4,2.62,0,5.6,-3,"m#1d2125",0,0,0],[3.4,1.4,4,0,2.7,-7,"m#7d8890",0,0,0],[.08,.9,1.6,0,5.4,-14.2,"c#TEAM",0,0,0],[.12,3,.12,0,4,-13.4,"m#626d76",0,0,0],[3.4,.06,4.4,0,1.98,-12,"m#4a545c",0,0,0],[.6,.08,.6,-.9,3.72,7,"m#1d2125",0,0,0],[.6,.08,.6,0,3.72,7,"m#1d2125",0,0,0],[.6,.08,.6,.9,3.72,7,"m#1d2125",0,0,0],[1.6,1.1,2,0,3.1,9,"m#8f9aa2",0,0,0],[.24,.099,2.6,0,3.25,10.9,"m#3b4148",0,0,0],[.099,.24,2.6,0,3.25,10.9,"m#3b4148",0,0,0],[.17,.17,2.6,0,3.25,10.9,"m#3b4148",0,0,0],[.7,.5,2.6,1,4,-7,"m#4a545c",-18,20,0],[.7,.5,2.6,-1,4,-7,"m#4a545c",-18,-20,0]]}]};var Pn=matchMedia("(prefers-reduced-motion: reduce)").matches,Tu=document.querySelector("canvas"),yr=new w0({canvas:Tu,antialias:!0,powerPreference:"high-performance"});yr.shadowMap.enabled=!0;yr.shadowMap.type=_o;var ft=new E0;ft.fog=new T0(16777215,120,290);var Qn=new ut(32,1,1,600),Pt=new k0(16777215,3);Pt.castShadow=!0;Pt.shadow.mapSize.set(2048,2048);Object.assign(Pt.shadow.camera,{left:-80,right:80,top:80,bottom:-80,near:10,far:300});Pt.shadow.bias=-6e-4;Pt.shadow.normalBias=.06;var Uo=new z0(16777215,7311189,1.6);ft.add(Pt,Pt.target,Uo);var $e=(r=>()=>(r=r*16807%2147483647)/2147483647)(41),Cn=r=>{let e=r.map(([n,i,s,a,o,l])=>new un(n,i,s).translate(a,o,l)),t=new Ze;for(let n of["position","normal"])t.setAttribute(n,new ye(e.flatMap(i=>[...i.attributes[n].array]),3));return t.setIndex(e.flatMap((n,i)=>[...n.index.array].map(s=>s+i*24))),t},Rn=(r,e,t)=>Cn([[1,.5,1,0,t?.25:-.25,0],[r?.5:1,.5,e?.5:1,r*.25,t?-.25:.25,e*.25]]),ki=[Cn([[1,1,1,0,0,0]]),Rn(0,-1),Rn(0,1),Rn(-1,0),Rn(1,0),Rn(0,-1,1),Rn(0,1,1),Rn(-1,0,1),Rn(1,0,1),Cn([[1,.5,1,0,-.25,0]]),Cn([[1,.5,1,0,.25,0]]),Cn([[1,.08,1,0,-.46,0]]),Cn([[.36,.9,.36,0,-.05,0]]),Cn([[.98,1,.98,0,0,0]]),Cn([[.9,1,.9,0,0,0]])],Fo=new pn,Nl=new pn({transparent:!0,opacity:.72,emissive:16757066,emissiveIntensity:0}),Eu=new Zn({color:16769952}),Au=[0,2,1,4,3,6,5,8,7,9,10,11,12,13,14],Ru=new xe().makeScale(0,0,0),br=new xe,Jt=new Ee,Ht=(r,e,t,n,i)=>{let{size:s,pal:a,b:o}=Al[r],l=[],c={};for(let d=0;d<o.length;d+=5){let[u,p,f,y,_]=o.slice(d,d+5);i&&(u=s[0]-1-u,f=s[2]-1-f,_=Au[_]);let[m,g]=a[y],v=_+(g?100:0);c[v]=(c[v]||0)+1,l.push({x:t+u+.5,y:p+.5,z:n+f+.5,colour:m,group:v,slot:c[v]-1})}let h={};for(let d in c){let u=d%100,p=new dn(ki[u],d>=100?Eu:u===13?Nl:Fo,c[d]);p.castShadow=u!==13&&u!==11,p.receiveShadow=!0,p.frustumCulled=!1,h[d]=p,ft.add(p)}for(let d of l)h[d.group].setMatrixAt(d.slot,Ru),h[d.group].setColorAt(d.slot,Jt.set(d.colour).multiplyScalar((d.group>=100?1:.93)+$e()*.13));return l.sort((d,u)=>d.y-u.y||Math.sin(d.x*.8)+d.z*.2-Math.sin(u.x*.8)-u.z*.2),{label:e,blocks:l,meshes:h,placed:0,x0:t,z0:n,w:s[0],d:s[2],h:s[1]}},_r=(r,e)=>{r.meshes[e.group].setMatrixAt(e.slot,br.makeTranslation(e.x,e.y,e.z)),r.meshes[e.group].instanceMatrix.needsUpdate=!0},ei={hall:Ht("hall","Town hall",-10,-34),square:Ht("square","Town square",-6,-9),houseA:Ht("house","House",-27,-30,!0),houseB:Ht("house2","House",-41,-28,!0),houseC:Ht("house2","House",17,-30,!0),houseD:Ht("house","House",31,-28,!0),ware:Ht("ware","Warehouse",-37,-8),station:Ht("station","Train station",17,4,!0),wall:Ht("wall","Town wall",-60,25),guns:Ht("guns","Gunsmith",-58,-30),radar:Ht("radar","Radar station",45,-32)},Bo=Object.values(ei),ri=new dn(ki[0],Fo,9e3);ri.receiveShadow=ri.castShadow=!0;ri.frustumCulled=!1;var Do=0,$t=(r,e,t,n,i=1,s=1,a=1)=>{ri.setMatrixAt(Do,br.makeScale(i,s,a).setPosition(r,e,t)),ri.setColorAt(Do++,Jt.set(n).multiplyScalar(.93+$e()*.14))},Ol=new st(new cr(330,48).rotateX(-Math.PI/2),new pn({color:7974478}));Ol.receiveShadow=!0;ft.add(Ol);var zo=(r,e,t)=>Bo.some(n=>r>n.x0-t&&r<n.x0+n.w+t&&e>n.z0-t&&e<n.z0+n.d+t),Qt=16.5;for(let r=-48;r<48;r++)for(let e=-14;e<-10;e++)zo(r,e,0)||$t(r+.5,.02,e+.5,$e()<.5?"#a9a39a":"#8f8b85",1,.1,1);for(let r=-16;r<110;r++)for(let e=-3;e<2;e++)(!zo(e,r,0)||r>24&&r<33)&&$t(e+.5,.02,r+.5,$e()<.5?"#a9a39a":"#8f8b85",1,.1,1);for(let r=-190;r<190;r++)r>=17&&r<40||($t(r+.5,.3,Qt,"#8d8681",1,.6,3),$t(r+.5,.68,Qt,"#6b4a30",.3,.16,2.4));$t(0,.84,Qt-.7,"#c9ced3",380,.16,.16);$t(0,.84,Qt+.7,"#c9ced3",380,.16,.16);for(let r=0;r<260;r++){let e=($e()-.5)*120,t=36+$e()*70;Math.abs(e)>4&&$t(e,.12,t,["#8dbd58","#6a9c44","#a5c765"][r%3],.3+$e()*.5,.4+$e()*.3,.3)}for(let r=0,e=0;r<2600&&e<330;r++){let t=Math.round(($e()-.5)*230),n=Math.round(-95+$e()*150),i=Math.abs(t)<50&&n>-40&&n<40;if(zo(t,n,3)||Math.abs(n-Qt)<5||Math.abs(n+12)<5&&Math.abs(t)<52||Math.abs(t)<6||n>20&&Math.abs(t)<95||i&&$e()<.8)continue;e++;let s=3+Math.floor($e()*3),a=["#4d8a3a","#5a9a41","#417a37","#6fa84a"][e%4];$t(t,s/2,n,"#6a4a2c",1,s,1),$t(t,s+1,n,a,5,2,5),$t(t,s+2.6,n,a,3,1.4,3)}ri.count=Do;ft.add(ri);var St=(r,e,t,n,i,s,a)=>{let o=new st(ki[0],new pn({color:n}));return o.scale.set(r,e,t),o.position.set(i,s,a),o.castShadow=!0,o},Fi=new At;Fi.add(St(7,1,2.6,2895667,0,1.7,0),St(4.4,2,2,9381414,1.1,3,0),St(2.2,3.2,2.6,3811872,-2.3,3.7,0),St(.8,1.6,.8,2895667,2.5,4.8,0),St(2.8,.3,3,9381414,-2.3,5.4,0));for(let r=1;r<4;r++)Fi.add(St(8,.7,2.6,2895667,-r*9-1,1.6,0),St(7.6,2.8,2.5,r===3?9067060:3107678,-r*9-1,3.3,0),St(8,.4,2.9,15260867,-r*9-1,4.9,0));Fi.position.set(-150,0,Qt);ft.add(Fi);var Cl=Array.from({length:24},(r,e)=>{let t=new At,n=[8014637,5008266,9190196,6123588,11569724][e%5],i=St(.55,.55,.55,13218442,0,1.1,.62);return t.add(St(.62,1.15,.42,n,0,.62,0),St(.52,.6,.52,12881772,0,1.5,0),St(.13,.26,.16,11565656,0,1.4,.32),St(.86,.26,.34,n,0,.98,.24),i),t.position.set(($e()-.5)*20,0,4+$e()*5),t.scale.setScalar(1.25),ft.add(t),{g:t,load:i,goal:new w,rest:0}}),Fl=new pn({vertexColors:!0}),Pl={red:["#a8262b","#e9c34f"],blue:["#2b5fae","#e8ecf0"]},Cu={},Bl=(r,e)=>Cu[r+e]||=Rl[r].map(({n:t,p:n,b:i})=>{let s=i.map(([o,l,c,h,d,u,p,f,y,_])=>{let m=p.slice(1),g=new un(o,l,c);return g.applyMatrix4(br.makeRotationFromEuler(new bt(f*Math.PI/180,y*Math.PI/180,_*Math.PI/180))),g.translate(h-n[0],d-n[1],u-n[2]),Jt.set(m==="#TEAM"?Pl[e][0]:m==="#TRIM"?Pl[e][1]:m),{g,c:[Jt.r,Jt.g,Jt.b]}}),a=new Ze;for(let o of["position","normal"])a.setAttribute(o,new ye(s.flatMap(l=>[...l.g.attributes[o].array]),3));return a.setAttribute("color",new ye(s.flatMap(o=>Array(24).fill(o.c).flat()),3)),a.setIndex(s.flatMap((o,l)=>[...o.g.index.array].map(c=>c+l*24))),{n:t,p:n,geo:a}}),J0=(r,e,t,n)=>{let i=new At,s=[];for(let{n:a,p:o,geo:l}of Bl(r,e)){let c=new st(l,Fl);c.position.set(...o),c.castShadow=c.receiveShadow=!0,i.add(c),a!=="body"&&s.push({n:a,m:c})}return i.scale.setScalar(t),n.add(i),{g:i,moving:s}},ti=[],ko=47,Ho=76,Mr=r=>{let e=new At,t=[],n={};e.visible=!1,ft.add(e);let i=(o,l,c,h,d,u=0)=>{let p=o+l,f=n[p]||={name:o,team:l,men:[]};for(let y=0;y<h;y++){let _=(y-(h-1)/2)*d,m=_<0?-3.5:3.5,g={x:_+m+($e()-.5)*u,z:(l==="red"?ko-c:Ho+c)+($e()-.5)*u,team:l,down:0,phase:$e()*6,turn:($e()-.5)*.16};f.men.push(g),t.push(g)}};r.lines.forEach(o=>i(...o));for(let o in n){let l=n[o];l.parts=Bl(l.name,l.team).map(({n:c,p:h,geo:d})=>{let u=new dn(d,Fl,l.men.length);return u.castShadow=!0,u.frustumCulled=!1,e.add(u),{n:c,p:h,mesh:u}})}let s=r.craft.map(([o,l,c,h,d=1.15])=>({...J0(o,l,d,e),name:o,team:l,x:c,z:h,kick:0})),a=r.flyers.map(([o,l,c,h=1])=>({...J0(o,l,h,e),name:o,team:l,path:c}));ti.push({...r,home:e,soldiers:t,pools:Object.values(n),craft:s,flyers:a,since:0,on:!1,next:2.5})};Mr({word:"Loose arrows",fires:"arrow",lines:[["spear","red",0,22,2.1],["sword","red",3,18,2.5],["archer","red",6.5,20,2.3],["sword","blue",0,20,2.2],["spear","blue",3,18,2.4],["archer","blue",6,16,2.6],["horse","red",1,2,62]],craft:[["catapult","red",-34,41,1.5],["catapult","red",34,41,1.5],["catapult","blue",-24,86,1.5],["catapult","blue",24,86,1.5]],flyers:[]});Mr({word:"Fire",fires:"musket",lines:[["musketeer","red",0,24,1.9],["musketeer","red",2.4,24,1.9],["musketeer","blue",0,22,2],["musketeer","blue",2.4,22,2]],craft:[["cannon","red",-30,44,1.5],["cannon","red",0,41,1.5],["cannon","red",31,44,1.5],["cannon","blue",-28,80,1.5],["cannon","blue",28,80,1.5]],flyers:[]});Mr({word:"Fire",fires:"rifle",lines:[["rifleman","red",0,20,2.5,1],["rifleman","red",4,14,3.4,1],["rifleman","blue",0,18,2.7,1],["rifleman","blue",4,14,3.2,1]],craft:[["fieldgun","red",-30,40,1.4],["fieldgun","red",30,40,1.4],["fieldgun","blue",-22,84,1.4],["fieldgun","blue",22,84,1.4]],flyers:[["balloon","red","hang",1.4]],rails:!0,trench:!0});Mr({word:"Fire",fires:"shell",lines:[["assaulter","red",-4,14,3.6,2],["assaulter","red",3,14,3.6,2],["assaulter","blue",-3,14,3.4,2],["assaulter","blue",3,12,3.6,2]],craft:[["tank","red",-26,45],["tank","red",-10,48],["tank","red",12,47],["tank","red",28,44],["tank","blue",-18,78],["tank","blue",3,81],["tank","blue",22,78]],flyers:[["fighter","red","circle",1.3],["fighter","red","circle2",1.3],["bomber","red","pass",1.2]]});Mr({word:"Fire",fires:"missile",lines:[["trooper","red",-4,12,4,2.4],["missileer","red",2,8,5.5,2],["trooper","blue",-3,14,3.8,2.4]],craft:[["battletank","red",-24,45],["battletank","red",9,47],["battletank","red",28,44],["missiletruck","red",-40,40],["battletank","blue",-16,79],["battletank","blue",16,79]],flyers:[["helicopter","red","hover",1.25],["helicopter","red","hover2",1.25],["jet","red","dash",1.3],["jet","red","dash2",1.3]]});var Io={...J0("helicopter","red",1.35,ft),name:"helicopter",path:"tour"},Bi=new At;[["loco",0],["guncar",-9],["guncar",-17.4],["guncar",-25.8]].forEach(([r,e])=>{let t=J0(r,"red",1.1,Bi);t.g.position.x=e,t.g.rotation.y=Math.PI/2,t.moving.filter(n=>n.n==="turret").forEach(n=>{n.m.rotation.y=-Math.PI/2})});Bi.position.set(-150,.3,Qt);ft.add(Bi);var zi=new dn(ki[0],Fo,260),No=0;for(let r of[ko+2.4,Ho-2.4])for(let e=-34;e<34;e+=1.1)Math.abs(e)>3.5&&(zi.setMatrixAt(No,br.makeScale(1.05,.9+$e()*.4,1.2).setPosition(e,.45,r+Math.sin(e*.5)*.9)),zi.setColorAt(No++,Jt.set($e()<.3?"#cbb98d":"#7b5a3c").multiplyScalar(.9+$e()*.2)));zi.count=No;zi.castShadow=zi.receiveShadow=!0;ti[2].home.add(zi);var $0=700,q0=new dn(ki[0],new pn,$0),Y0=new dn(ki[0],new Zn,$0);for(let r of[q0,Y0]){r.frustumCulled=!1,r.count=0;for(let e=0;e<$0;e++)r.setColorAt(e,Jt.set("#ffffff"));ft.add(r)}var ni=[],In=(r,e,t,n)=>{ni.length<$0&&ni.push({x:r,y:e,z:t,vx:0,vy:0,vz:0,fall:0,life:1,age:0,size:.5,grow:0,long:1,colour:"#fff",lit:!1,spin:Math.random()*6,...n})},xr=(r,e,t,n,i,s,a=0)=>{for(let o=0;o<n;o++)In(r+(Math.random()-.5)*i,e+Math.random()*i*.6,t+(Math.random()-.5)*i,{vx:(Math.random()-.5)*1.4,vy:.6+Math.random()*1.1,vz:a*Math.random()*3,life:1.4+Math.random()*1.6,size:i*(.4+Math.random()*.5),grow:.5,colour:s})},Pu=(r,e,t,n)=>{for(let i=0;i<12;i++)In(r,e,t,{vx:(Math.random()-.5)*9*n,vy:Math.random()*9*n,vz:(Math.random()-.5)*9*n,fall:6,life:.35+Math.random()*.35,size:(.5+Math.random()*.7)*n,colour:["#ffd36a","#ff9a3d","#fff0b8"][i%3],lit:!0});for(let i=0;i<9;i++)In(r,e,t,{vx:(Math.random()-.5)*11*n,vy:5+Math.random()*8*n,vz:(Math.random()-.5)*11*n,fall:20,life:1,size:.35*n,colour:"#6b4d33"});xr(r,e+.5,t,9,2.2*n,"#5a524b")},zl=(r,e,t,n,i)=>r.soldiers.forEach(s=>{s.team===e&&!s.down&&Math.hypot(s.x-t,s.z-n)<i&&(s.down=3+Math.random()*2)}),$n=(r,e,t,n,i,s,a,o)=>{let l=o.time,c=(0-n+.5*o.fall*l*l)/l;In(t,n,i,{vx:(s-t)/l,vy:c,vz:(a-i)/l,fall:o.fall,life:l,size:o.size,long:o.long||1,colour:o.colour,lit:o.lit,aimed:!0,trail:o.trail,done:()=>{o.boom&&Pu(s,.6,a,o.boom),zl(r,e==="red"?"blue":"red",s,a,o.reach)}})},gr=[],mr=(r,e)=>gr.push({t:r,run:e}),kl=(r,e)=>{let t=e==="red"?1:-1,n=()=>[(Math.random()-.5)*56,(e==="red"?Ho:ko)+(Math.random()-.5)*7];r.soldiers.forEach(i=>{if(!(i.team!==e||i.down)){if(r.fires==="arrow"){Math.random()<.55&&mr(Math.random()*.7,()=>{let[s,a]=n();$n(r,e,i.x,2.6,i.now,s,a,{time:1.5,fall:16,size:.16,long:9,colour:"#4a3423",reach:1})});return}Math.random()>(r.fires==="musket"?.85:.6)||mr(Math.random()*(r.fires==="musket"?.5:1.4),()=>{let s=i.now+t*2;if(In(i.x,1.9,s,{life:.09,size:.7,colour:"#ffe08a",lit:!0}),xr(i.x,1.8,s+t*.4,r.fires==="musket"?3:1,r.fires==="musket"?1.2:.6,"#f1ede4",t),Math.random()<.1){let[a,o]=n();zl(r,e==="red"?"blue":"red",a,o,2.2)}})}}),r.craft.forEach(i=>{i.team!==e||i.name==="missiletruck"&&Math.random()<.3||mr(Math.random()*1.1,()=>{let[s,a]=n(),o=i.g.position;if(i.kick=1,i.name==="catapult")return $n(r,e,o.x,5,o.z,s,a,{time:2,fall:18,size:.9,colour:"#77736c",boom:.6,reach:3.4});if(i.name==="missiletruck")return $n(r,e,o.x,5,o.z,s,a,{time:1.6,fall:14,size:.5,long:4,colour:"#f3f3f3",trail:"#efe9e2",boom:1.3,reach:4});let l=i.name.includes("tank")?6:3;In(o.x,2.6,o.z+t*l,{life:.12,size:1.8,colour:"#ffcf6b",lit:!0}),xr(o.x,2.2,o.z+t*l,8,2,"#ece7dd",t),$n(r,e,o.x,2.6,o.z+t*l,s,a,{time:.7,fall:8,size:.4,long:2,colour:"#2b2a29",boom:i.name==="cannon"?.6:1,reach:3})})}),e==="red"&&r.flyers.filter(i=>i.name==="helicopter").forEach(i=>{for(let s=0;s<4;s++)mr(.2+s*.22,()=>{let[a,o]=n(),l=i.g.position;$n(r,e,l.x+(s%2?2:-2),l.y,l.z+2,a,o,{time:.8,fall:3,size:.35,long:4,colour:"#f3f3f3",trail:"#efe9e2",boom:.8,reach:3})})}),r.rails&&e==="red"&&[-9,-17.4,-25.8].forEach((i,s)=>mr(.3+s*.25,()=>{let[a,o]=n(),l=Bi.position.x+i;In(l,4.6,Qt+5,{life:.12,size:2,colour:"#ffcf6b",lit:!0}),xr(l,4.4,Qt+5,8,2,"#ece7dd",1),$n(r,e,l,5,Qt+5,a,o,{time:1.2,fall:14,size:.5,colour:"#2b2a29",boom:1.2,reach:3.6})}))},vr=[{site:"hall",eye:[34,17,64],aim:[0,16,-20],sky:"#a8d4f2",sun:[40,52,46],power:3.2,light:"#fff3dc",night:0},{site:"hall",eye:[25,13,19],aim:[0,10,-24],sky:"#8fc8f0",sun:[30,60,40],power:3.4,light:"#fffaf0",night:0},{site:"station",eye:[-46,15,34],aim:[4,4,2],sky:"#b5dbef",sun:[-20,60,44],power:3.4,light:"#fff6e4",night:0},{site:"wall",army:0,eye:[50,17,90],aim:[-3,4,50],sky:"#a9d6f0",sun:[40,56,70],power:3.4,light:"#fff3dc",night:0},{site:"guns",army:1,eye:[-58,17,66],aim:[0,1,60],sky:"#c5dceb",sun:[-40,50,80],power:3.2,light:"#fff0d6",night:0},{site:"guns",army:2,eye:[46,19,78],aim:[-6,4,44],sky:"#bfc6c9",sun:[44,48,70],power:2.4,light:"#ffe6cc",night:.1},{site:"radar",army:3,eye:[-50,11,84],aim:[4,11,46],sky:"#f0c79c",sun:[-60,34,80],power:3.3,light:"#ffcf94",night:.2},{site:"radar",army:4,eye:[47,9,82],aim:[-4,13,44],sky:"#93a0c6",sun:[62,26,74],power:2.7,light:"#ff9f6b",night:.5},{site:"radar",eye:[46,44,92],aim:[0,4,-4],sky:"#16233f",sun:[30,50,30],power:.75,light:"#9db8ff",night:1}].map(r=>({...r,eye:new w(...r.eye),aim:new w(...r.aim),sun:new w(...r.sun),sky:new Ee(r.sky),light:new Ee(r.light)})),Mt=r=>document.getElementById(r),Iu=[...document.querySelectorAll("[data-look]")],Kt=6,Lo=0,Vt=0,Il=performance.now(),X0=0,ii=0,Oi=0,fr=[];Mt("more").onclick=()=>{Kt=Math.min(24,Kt+2),Mt("crew").textContent=Kt};Mt("less").onclick=()=>{Kt=Math.max(2,Kt-2),Mt("crew").textContent=Kt};Mt("fire").onclick=()=>{let r=ti.find(e=>e.on);r&&kl(r,"red")};Mt("charge").onclick=()=>{ii=ii>0?0:7};var Hl=()=>{let r=innerHeight*.5,e=0;return Iu.forEach((t,n)=>{let i=t.getBoundingClientRect(),s=(i.top+i.height/2-r)/innerHeight;n>0&&s<1&&(e=Math.max(e,n-Math.max(0,s)))}),e},Vl=()=>{let r=innerWidth,e=innerHeight,t=r<800;yr.setPixelRatio(Math.min(devicePixelRatio,1.75)),yr.setSize(r,e,!1),Qn.aspect=r/e,Qn.fov=t?52:32,Qn.setViewOffset(r,e,t?0:-r*.17,t?-e*.1:0,r,e)};addEventListener("resize",Vl);Vl();var Lu=()=>{let r=ei[vr[Math.round(Vt)].site];return r.placed<r.blocks.length?r:Bo.find(e=>e.placed<e.blocks.length)},Uu=(r,e)=>{let t=Math.floor(Math.random()*3),n=Math.random();t===0?r.goal.set(e.x0+n*e.w,0,e.z0+e.d+1.5):r.goal.set(t===1?e.x0-1.5:e.x0+e.w+1.5,0,e.z0+n*e.d)},Gt=new w,Gl=new w,mn=new w,Ll=new w,j0=new Ee,Du=r=>{r.blocks.forEach(e=>_r(r,e)),r.placed=r.blocks.length};Pn&&Bo.forEach(Du);Vt=Hl();if(!Pn)for(;ei.hall.placed<760;)_r(ei.hall,ei.hall.blocks[ei.hall.placed++]);var K0=new xe,Ul=new xe,Oo=new bt,Z0=new Rt,Wl=new w,Nu={hang:r=>[[-26,27+Math.sin(r*.6)*.8,52],0,0,0],circle:r=>{let e=r*.55;return[[Math.sin(e)*42,24+Math.sin(e*2)*3,58+Math.cos(e)*26],Math.atan2(Math.cos(e)*42,-Math.sin(e)*26),0,-.55]},circle2:r=>{let e=r*.55-.32;return[[Math.sin(e)*46,27+Math.sin(e*2)*3,58+Math.cos(e)*30],Math.atan2(Math.cos(e)*46,-Math.sin(e)*30),0,-.55]},pass:r=>[[-95+r*13%190,33,74],Math.PI/2,0,0],hover:r=>[[-15+Math.sin(r*.5)*6,17+Math.sin(r*.9),50+Math.sin(r*.37)*4],Math.sin(r*.4)*.3,.14,Math.cos(r*.5)*-.16],hover2:r=>[[17+Math.sin(r*.45+2)*6,21+Math.sin(r*.8+1),45+Math.sin(r*.33)*4],Math.sin(r*.36+1)*.3-.2,.14,Math.cos(r*.45+2)*-.16],dash:r=>[[120-r*62%520,31,62],-Math.PI/2,0,-.1],dash2:r=>[[134-r*62%520,34,70],-Math.PI/2,0,-.1],tour:r=>{let e=r*.3+1;return[[Math.sin(e)*40,29+Math.sin(r*.7),-26+Math.cos(e)*26],Math.atan2(Math.cos(e)*40,-Math.sin(e)*26),.16,-.18]}},Xl=(r,e,t)=>{let[n,i,s,a]=Nu[r.path](e);r.g.position.set(...n),r.g.rotation.set(s,i,a,"YXZ"),r.moving.forEach(({n:o,m:l})=>{o==="rotor"&&(l.rotation.y=t/38),o==="prop"&&(l.rotation.z=t/30),o==="tail"&&(l.rotation.x=t/34)})},Ou=(r,e,t)=>{let n=r.since+=e,i=Pn?1:1-(1-Math.min(1,n/3.2))**2.4,s=i<.985;Oi+=((ii>0?13:0)-Oi)*Math.min(1,e*1.6);let a=Math.abs((ii>0?13:0)-Oi)>.6;for(let o of r.pools)o.men.forEach((l,c)=>{let h=l.team==="red";l.now=l.z+(h?-16:34)*(1-i)+(h?Oi:0),l.down&&(l.down-=e,l.down<=0&&(l.down=0,l.back=1)),l.back=Math.max(0,(l.back||0)-e*.7);let d=l.down?Math.min(1,(6-l.down)*3):0,u=s||h&&a||l.back?Math.sin(t/95+l.phase)*.65:0;Oo.set(-d*1.5,(h?0:Math.PI)+l.turn,0,"YXZ"),K0.compose(Gt.set(l.x,l.down&&l.down<.6?(l.down-.6)*2:Math.abs(u)*.1,l.now+(h?-1:1)*l.back*9),Z0.setFromEuler(Oo),Wl.setScalar(1.3));for(let{n:p,p:f,mesh:y}of o.parts)Ul.makeRotationX(p==="legL"?u:p==="legR"?-u:0).setPosition(...f),y.setMatrixAt(c,Ul.premultiply(K0))}),o.parts.forEach(l=>{l.mesh.instanceMatrix.needsUpdate=!0});for(let o of r.craft){let l=o.team==="red",c=o.name.includes("tank");o.kick=Math.max(0,o.kick-e*1.6),o.g.position.set(o.x,0,o.z+(l?-18:34)*(1-i)+(l&&c?Oi:0)-(l?1:-1)*o.kick*.8),o.g.rotation.y=l?0:Math.PI,o.moving.forEach(({n:h,m:d})=>{h==="turret"&&(d.rotation.y=Math.sin(t/1900+o.x)*.3),h==="arm"&&(d.rotation.x=o.kick>0?o.kick*1.3:0)}),c&&(s||l&&a)&&Math.random()<e*9&&xr(o.x+(Math.random()-.5)*3,.3,o.g.position.z-(l?3:-3),1,.8,"#b9a57e")}r.flyers.forEach(o=>{Xl(o,n,t),o.name==="bomber"&&Math.abs(o.g.position.x)<34&&Math.random()<e*3.4&&$n(r,"red",o.g.position.x,31,74,o.g.position.x+6,79,{time:1.7,fall:21,size:.5,long:2,colour:"#33362b",boom:1.2,reach:3.4})}),r.next-=e,r.next<0&&(r.next=3.4+Math.random(),r.side=r.side==="red"?"blue":"red",kl(r,r.side))},Fu=r=>{let e=0,t=0;for(let n=ni.length-1;n>=0;n--){let i=ni[n];if(i.age+=r,i.age>=i.life){ni.splice(n,1),i.done&&i.done();continue}i.vy-=i.fall*r,i.x+=i.vx*r,i.y+=i.vy*r,i.z+=i.vz*r,!i.aimed&&i.y<.1&&(i.y=.1,i.vy=0),i.trail&&Math.random()<.6&&In(i.x,i.y,i.z,{life:.8,size:.5,grow:.8,colour:i.trail})}for(let n of ni){let i=Math.min(1,Math.max(0,(Math.hypot(n.x-mn.x,n.y-mn.y,n.z-mn.z)-24)/16));if(!i)continue;let s=n.age/n.life,a=n.size*(1+n.grow*n.age)*(n.aimed?1:s>.6?(1-s)/.4:1)*i;n.aimed?(Gt.set(n.vx,n.vy,n.vz).normalize(),Z0.setFromUnitVectors(Gl.set(0,0,1),Gt)):Z0.setFromEuler(Oo.set(n.spin,n.spin*2,0)),K0.compose(Gt.set(n.x,n.y,n.z),Z0,Wl.set(a,a,a*n.long));let o=n.lit?Y0:q0,l=n.lit?t++:e++;o.setMatrixAt(l,K0),o.setColorAt(l,Jt.set(n.colour))}q0.count=e,Y0.count=t;for(let n of[q0,Y0])n.instanceMatrix.needsUpdate=!0,n.instanceColor.needsUpdate=!0},Dl="";new IntersectionObserver(([r])=>document.querySelector(".orders").classList.toggle("away",r.isIntersecting),{rootMargin:"-45% 0px -45% 0px"}).observe(document.querySelector(".shots"));var jl=r=>{let e=Math.min(.05,(r-Il)/1e3);Il=r,Vt+=(Hl()-Vt)*(Pn?1:1-Math.exp(-e*5));let t=Math.min(vr.length-2,Math.floor(Vt)),n=Vt-t,i=n*n*(3-2*n),s=vr[t],a=vr[t+1];mn.lerpVectors(s.eye,a.eye,i),Ll.lerpVectors(s.aim,a.aim,i),s.army!==void 0&&a.army!==void 0&&(mn.z+=Math.sin(i*Math.PI)*26,mn.y+=Math.sin(i*Math.PI)*9),Pn||(mn.x+=Math.sin(r/5200)*.8,mn.y+=Math.sin(r/4100)*.35),Qn.position.copy(mn),Qn.lookAt(Ll),j0.lerpColors(s.sky,a.sky,i),ft.background=j0,ft.fog.color.copy(j0);let o=(s.army===void 0?0:1-i)+(a.army===void 0?0:i);Pt.target.position.set(0,0,o*44),Pt.position.lerpVectors(s.sun,a.sun,i),Pt.position.z+=o*24,Pt.color.lerpColors(s.light,a.light,i),Pt.intensity=s.power+(a.power-s.power)*i;let l=s.night+(a.night-s.night)*i;Uo.intensity=1.7-l*1.15,Uo.color.copy(j0).lerp(Jt.set("#ffffff"),.6-l*.3),Nl.emissiveIntensity=l*1.1;let c=Lu();if(c){if(Vt>2.6&&c===ei.wall&&!Pn&&c.placed<1300)for(;c.placed<1300;)_r(c,c.blocks[c.placed++]);for(Lo+=e*Kt*(Vt>2.6?80:18);Lo>=1&&c.placed<c.blocks.length;){Lo--;let g=c.blocks[c.placed++],v=Cl[c.placed%Kt];fr.length<90?fr.push({site:c,k:g,t:0,x:v.g.position.x,z:v.g.position.z}):_r(c,g)}}for(let g=fr.length-1;g>=0;g--){let v=fr[g],x=v.k;if(v.t+=e/.55,v.t>=1){_r(v.site,x),fr.splice(g,1);continue}let T=1-(1-v.t)**3;Gt.set(v.x,1.6,v.z).lerp(Gl.set(x.x,x.y,x.z),T),Gt.y+=Math.sin(v.t*Math.PI)*3,v.site.meshes[x.group].setMatrixAt(x.slot,br.makeScale(.5+T*.5,.5+T*.5,.5+T*.5).setPosition(Gt)),v.site.meshes[x.group].instanceMatrix.needsUpdate=!0}Cl.forEach((g,v)=>{g.g.visible=v<Kt,g.load.visible=v<Kt&&!!c,g.rest-=e;let x=g.goal.distanceTo(g.g.position);if((g.site!==c||x<.4&&g.rest<0)&&(g.site=c,g.rest=.6+Math.random()*2,c?Uu(g,c):g.goal.set((Math.random()-.5)*40,0,-12+Math.random()*3)),x>.4){let T=Math.min(x,e*(x>20?14:5));Gt.subVectors(g.goal,g.g.position).normalize(),g.g.position.addScaledVector(Gt,T),g.g.rotation.y=Math.atan2(Gt.x,Gt.z),g.g.position.y=Math.abs(Math.sin(r/90+v))*.22}});let h=vr[Math.round(Vt)].army;ti.forEach((g,v)=>{let x=v===h;x&&!g.on&&(g.since=0,g.next=3.4,g.side="blue",g.soldiers.forEach(T=>{T.down=T.back=0}),ii=Oi=0),!x&&g.on&&(gr.length=0,ni.forEach(T=>{T.done=null})),g.on=g.home.visible=x,x&&Ou(g,e,r)}),ii=Math.max(0,ii-e);for(let g=gr.length-1;g>=0;g--)(gr[g].t-=e)<=0&&gr.splice(g,1)[0].run();Fu(e),Io.g.visible=Vt<1.6||Vt>7.6,Io.g.visible&&Xl(Io,r/1e3,r),X0=(X0+e)%26;let d=Math.min(1,X0/9),u=Math.max(0,(X0-15)/11),p=h===2;Fi.visible=h===void 0,Fi.position.x=Pn?40:-150+190*(1-(1-d)**3)+170*u**2.4,Bi.visible=p,p&&(Bi.position.x=Pn?14:-60+74*(1-(1-Math.min(1,ti[2].since/5))**3));let f=h===void 0?"build":"war"+h;f!==Dl&&(Dl=f,Mt("build").hidden=h!==void 0,Mt("war").hidden=h===void 0,h!==void 0&&(Mt("fire").textContent=ti[h].word));let y=h===void 0?null:ti[h].soldiers.filter(g=>g.team==="red"&&!g.down).length,_=h!==void 0?"Your army":c?c.label:"Nothing left to build";Mt("job").textContent!==_&&(Mt("job").textContent=_);let m=h!==void 0?`${y} soldiers standing`:c?`${c.placed.toLocaleString("en")} / ${c.blocks.length.toLocaleString("en")} blocks`:"";Mt("done").textContent!==m&&(Mt("done").textContent=m),Qn.updateProjectionMatrix(),yr.render(ft,Qn),requestAnimationFrame(jl)};requestAnimationFrame(jl);})();
/**
 * @license
 * Copyright 2010-2024 Three.js Authors
 * SPDX-License-Identifier: MIT
 */
