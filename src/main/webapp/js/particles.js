/**
 * Smart UI Particle Background — Enhanced v3
 * Three.js 粒子特效 — 全局背景层
 * 功能：点击轮转 · 颜色切换 · 鼠标滚轮缩放 · 自动变体
 */
import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import { EffectComposer } from 'three/addons/postprocessing/EffectComposer.js';
import { RenderPass } from 'three/addons/postprocessing/RenderPass.js';
import { UnrealBloomPass } from 'three/addons/postprocessing/UnrealBloomPass.js';

// ---- State ----
let scene, camera, renderer, clock, composer, controls;
let particlesGeometry, particlesMaterial, particleSystem;
let currentPositions, sourcePositions, targetPositions;
let isInitialized = false;
let morphTimer = null;
let isMorphing = false;
let currentShapeIdx = 0;
let morphStartTime = 0;
let currentScheme = 'ocean';

// ---- Config ----
const CONFIG = {
    particleCount: 6000,
    shapeSize: 10,
    bloomStrength: 0.9,
    bloomRadius: 0.35,
    bloomThreshold: 0.12,
    autoMorphInterval: 18000,
    morphDuration: 3500,
    idleFlowStrength: 0.18,
    idleFlowSpeed: 0.05,
    autoRotateSpeed: 0.3,
};

// ---- Color Schemes (hueStart, hueEnd, saturation, lightness) ----
const SCHEMES = {
    ocean:   { hueStart: 0.55, hueEnd: 0.65, sat: 0.80, lit: 0.60, name: 'Ocean' },
    fire:    { hueStart: 0.00, hueEnd: 0.12, sat: 0.90, lit: 0.58, name: 'Fire' },
    purple:  { hueStart: 0.72, hueEnd: 0.85, sat: 0.85, lit: 0.62, name: 'Purple' },
    nature:  { hueStart: 0.22, hueEnd: 0.42, sat: 0.78, lit: 0.58, name: 'Nature' },
    rainbow: { hueStart: 0,    hueEnd: 1.0,  sat: 0.85, lit: 0.60, name: 'Rainbow' },
};

// ---- Shapes ----
const SHAPES = [
    { name: 'Sphere',   generator: genSphere },
    { name: 'Torus',    generator: genTorus },
    { name: 'DNA',      generator: genDNA },
    { name: 'Heart',    generator: genHeart },
    { name: 'Infinity', generator: genInfinity },
    { name: 'Spiral',   generator: genSpiral },
];

function genSphere(count, size) {
    const p = new Float32Array(count * 3);
    for (let i = 0; i < count; i++) {
        const th = Math.random() * Math.PI * 2, ph = Math.acos(2 * Math.random() - 1);
        const r = size * (0.8 + Math.random() * 0.2);
        p[i*3]=r*Math.sin(ph)*Math.cos(th); p[i*3+1]=r*Math.sin(ph)*Math.sin(th); p[i*3+2]=r*Math.cos(ph);
    }
    return p;
}
function genTorus(count, size) {
    const p = new Float32Array(count * 3), R = size * 0.65, r = size * 0.28;
    for (let i = 0; i < count; i++) {
        const th = Math.random() * Math.PI * 2, ph = Math.random() * Math.PI * 2;
        p[i*3]=(R+r*Math.cos(ph))*Math.cos(th); p[i*3+1]=r*Math.sin(ph); p[i*3+2]=(R+r*Math.cos(ph))*Math.sin(th);
    }
    return p;
}
function genDNA(count, size) {
    const p = new Float32Array(count * 3), rad = size * 0.35, h = size * 1.1;
    for (let i = 0; i < count; i++) {
        const t = (i/count)*Math.PI*4, y = (i/count-0.5)*h, s = Math.floor(Math.random()*2);
        p[i*3]=Math.cos(t+s*Math.PI)*rad; p[i*3+1]=y; p[i*3+2]=Math.sin(t+s*Math.PI)*rad;
    }
    return p;
}
function genHeart(count, size) {
    const p = new Float32Array(count * 3), sc = size * 0.7;
    for (let i = 0; i < count; i++) {
        const t = Math.random()*Math.PI*2, r = Math.random();
        p[i*3]=r*16*Math.pow(Math.sin(t),3)*sc*0.04;
        p[i*3+1]=r*(13*Math.cos(t)-5*Math.cos(2*t)-2*Math.cos(3*t)-Math.cos(4*t))*sc*0.04;
        p[i*3+2]=(Math.random()-0.5)*size*0.25;
    }
    return p;
}
function genInfinity(count, size) {
    const p = new Float32Array(count * 3), sc = size * 0.45;
    for (let i = 0; i < count; i++) {
        const t = Math.random()*Math.PI*2, th = (Math.random()-0.5)*size*0.08;
        p[i*3]=sc*Math.cos(t)/(1+Math.sin(t)*Math.sin(t)); p[i*3+1]=th;
        p[i*3+2]=sc*Math.sin(t)*Math.cos(t)/(1+Math.sin(t)*Math.sin(t));
    }
    return p;
}
function genSpiral(count, size) {
    const p = new Float32Array(count * 3);
    for (let i = 0; i < count; i++) {
        const t = (i/count)*Math.PI*8, r = (t/(Math.PI*8))*size;
        p[i*3]=r*Math.cos(t)+(Math.random()-0.5)*size*0.08;
        p[i*3+1]=(i/count-0.5)*size*0.25;
        p[i*3+2]=r*Math.sin(t)+(Math.random()-0.5)*size*0.08;
    }
    return p;
}

// ---- Colors ----
function updateColors() {
    if (!particlesGeometry) return;
    const scheme = SCHEMES[currentScheme];
    const colors = particlesGeometry.attributes.color.array;
    const positions = particlesGeometry.attributes.position.array;
    const maxR = CONFIG.shapeSize * 1.1;
    const center = new THREE.Vector3(0, 0, 0);
    const temp = new THREE.Vector3();
    for (let i = 0; i < CONFIG.particleCount; i++) {
        const i3 = i * 3;
        temp.fromArray(positions, i3);
        const dist = temp.distanceTo(center);
        let hue;
        if (currentScheme === 'rainbow') {
            // Spatial rainbow: map x/y/z to hue
            hue = ((temp.x / maxR + 1) / 2 * 0.3 + (temp.y / maxR + 1) / 2 * 0.35 + (temp.z / maxR + 1) / 2 * 0.35) % 1.0;
        } else {
            hue = THREE.MathUtils.mapLinear(dist, 0, maxR, scheme.hueStart, scheme.hueEnd);
        }
        const sat = scheme.sat * (0.85 + Math.random() * 0.15);
        const lit = scheme.lit * (0.85 + Math.random() * 0.15);
        new THREE.Color().setHSL(hue % 1, sat, lit).toArray(colors, i3);
    }
    particlesGeometry.attributes.color.needsUpdate = true;
}

function setColorScheme(name) {
    if (!SCHEMES[name]) return;
    currentScheme = name;
    updateColors();
    // Update active dot in DOM
    document.querySelectorAll('.smart-scheme').forEach((el, i) => {
        el.classList.toggle('active', el.dataset.id === name || Object.keys(SCHEMES).indexOf(name) === i);
    });
}

// ---- Morph ----
function triggerMorph() {
    if (isMorphing || !isInitialized) return;
    isMorphing = true;
    sourcePositions.set(currentPositions);
    const nextIdx = (currentShapeIdx + 1) % SHAPES.length;
    targetPositions.set(SHAPES[nextIdx].generator(CONFIG.particleCount, CONFIG.shapeSize));
    currentShapeIdx = nextIdx;
    morphStartTime = performance.now();
    showShapeBadge(SHAPES[nextIdx].name);
    if (morphTimer) clearTimeout(morphTimer);
    morphTimer = setTimeout(() => { triggerMorph(); scheduleNextMorph(); }, CONFIG.autoMorphInterval + Math.random() * 4000);
}

function showShapeBadge(name) {
    let badge = document.getElementById('particleShapeBadge');
    if (!badge) {
        badge = document.createElement('div');
        badge.id = 'particleShapeBadge';
        badge.style.cssText = 'position:fixed;top:20px;left:50%;transform:translateX(-50%);z-index:9999;' +
            'padding:8px 20px;background:rgba(25,30,50,0.6);backdrop-filter:blur(14px);' +
            'border:1px solid rgba(255,255,255,0.12);border-radius:20px;' +
            'color:#fff;font-family:"Space Mono",monospace;font-size:13px;letter-spacing:2px;' +
            'pointer-events:none;transition:opacity 0.6s ease;opacity:0;' +
            'text-shadow:0 0 10px rgba(77,168,255,0.5);';
        document.body.appendChild(badge);
    }
    badge.textContent = '✦ ' + name + ' ✦';
    badge.style.opacity = '1';
    clearTimeout(badge._timeout);
    badge._timeout = setTimeout(() => { badge.style.opacity = '0'; }, 2000);
}

function updateMorph(now) {
    const elapsed = now - morphStartTime;
    const raw = Math.min(elapsed / CONFIG.morphDuration, 1.0);
    const t = raw < 0.5 ? 4*raw*raw*raw : 1 - Math.pow(-2*raw + 2, 3) / 2;
    const positions = particlesGeometry.attributes.position.array;
    const swirl = Math.sin(t * Math.PI);
    for (let i = 0; i < CONFIG.particleCount; i++) {
        const i3 = i * 3;
        const sx = sourcePositions[i3], sy = sourcePositions[i3+1], sz = sourcePositions[i3+2];
        const tx = targetPositions[i3], ty = targetPositions[i3+1], tz = targetPositions[i3+2];
        const n = Math.sin(i * 0.7 + now * 0.003) * swirl * 1.5;
        positions[i3]   = sx + (tx - sx) * t + n;
        positions[i3+1] = sy + (ty - sy) * t + Math.cos(i*0.7 + now*0.003) * swirl * 1.5;
        positions[i3+2] = sz + (tz - sz) * t + Math.sin(i*0.7 + now*0.004) * swirl * 1.5;
    }
    particlesGeometry.attributes.position.needsUpdate = true;
    if (raw >= 1.0) {
        currentPositions.set(targetPositions);
        particlesGeometry.attributes.position.needsUpdate = true;
        updateColors();
        isMorphing = false;
    }
}

function updateIdle(now) {
    const positions = particlesGeometry.attributes.position.array;
    const t = now * CONFIG.idleFlowSpeed * 0.001;
    for (let i = 0; i < CONFIG.particleCount; i++) {
        const i3 = i * 3;
        const ox = sourcePositions[i3], oy = sourcePositions[i3+1], oz = sourcePositions[i3+2];
        const fx = Math.sin(ox*0.15+t)*Math.cos(oz*0.12+t*0.7)*CONFIG.idleFlowStrength;
        const fy = Math.cos(oy*0.15+t*1.3)*Math.sin(ox*0.12+t*0.5)*CONFIG.idleFlowStrength;
        const fz = Math.sin(oz*0.15+t*0.9)*Math.cos(oy*0.12+t*0.6)*CONFIG.idleFlowStrength;
        positions[i3]   += (ox + fx - positions[i3]) * 0.04;
        positions[i3+1] += (oy + fy - positions[i3+1]) * 0.04;
        positions[i3+2] += (oz + fz - positions[i3+2]) * 0.04;
    }
    particlesGeometry.attributes.position.needsUpdate = true;
}

// ---- Starfield ----
function createStarfield() {
    const n = 2000;
    const geo = new THREE.BufferGeometry();
    const v = new Float32Array(n * 3), c = new Float32Array(n * 3);
    for (let i = 0; i < n; i++) {
        const vec = new THREE.Vector3(THREE.MathUtils.randFloatSpread(400), THREE.MathUtils.randFloatSpread(400), THREE.MathUtils.randFloatSpread(400));
        if (vec.length() < 100) vec.setLength(100 + Math.random() * 200);
        v[i*3]=vec.x; v[i*3+1]=vec.y; v[i*3+2]=vec.z;
        const color = new THREE.Color().setHSL(0.58+Math.random()*0.1, 0.4, 0.7+Math.random()*0.3);
        c[i*3]=color.r; c[i*3+1]=color.g; c[i*3+2]=color.b;
    }
    geo.setAttribute('position', new THREE.Float32BufferAttribute(v, 3));
    geo.setAttribute('color', new THREE.Float32BufferAttribute(c, 3));
    const mat = new THREE.PointsMaterial({ size: 0.25, vertexColors: true, blending: THREE.AdditiveBlending, depthWrite: false, transparent: true, opacity: 0.7 });
    scene.add(new THREE.Points(geo, mat));
}

function createGlowTexture() {
    const s = 64, c = document.createElement('canvas');
    c.width = c.height = s;
    const ctx = c.getContext('2d');
    const g = ctx.createRadialGradient(s/2, s/2, 0, s/2, s/2, s/2);
    g.addColorStop(0, 'rgba(255,255,255,1)'); g.addColorStop(0.2, 'rgba(255,255,255,0.7)');
    g.addColorStop(0.5, 'rgba(255,255,255,0.2)'); g.addColorStop(1, 'rgba(255,255,255,0)');
    ctx.fillStyle = g; ctx.fillRect(0, 0, s, s);
    return new THREE.CanvasTexture(c);
}

// ---- Init ----
function init(canvas) {
    clock = new THREE.Clock();
    scene = new THREE.Scene();
    scene.fog = new THREE.FogExp2(0x000308, 0.02);

    camera = new THREE.PerspectiveCamera(70, window.innerWidth / window.innerHeight, 0.1, 1000);
    camera.position.set(0, 3, 18);
    camera.lookAt(scene.position);

    renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
    renderer.setSize(window.innerWidth, window.innerHeight);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.5));
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.1;

    // OrbitControls — scroll to zoom, drag to rotate
    controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.dampingFactor = 0.08;
    controls.minDistance = 5;
    controls.maxDistance = 50;
    controls.autoRotate = true;
    controls.autoRotateSpeed = CONFIG.autoRotateSpeed;
    controls.enablePan = false;       // disable pan for cleaner UX
    controls.target.set(0, 0, 0);

    composer = new EffectComposer(renderer);
    composer.addPass(new RenderPass(scene, camera));
    composer.addPass(new UnrealBloomPass(new THREE.Vector2(window.innerWidth, window.innerHeight), CONFIG.bloomStrength, CONFIG.bloomRadius, CONFIG.bloomThreshold));

    scene.add(new THREE.AmbientLight(0x304060));
    const d1 = new THREE.DirectionalLight(0xffffff, 1.5); d1.position.set(8, 12, 8); scene.add(d1);
    const d2 = new THREE.DirectionalLight(0x88aaff, 0.8); d2.position.set(-8, -6, -8); scene.add(d2);

    createStarfield();
    setupParticles();

    // Click to morph — only respond to direct clicks on the canvas
    canvas.addEventListener('click', (e) => {
        if (e.target === canvas) {
            triggerMorph();
        }
    });

    window.addEventListener('resize', () => {
        camera.aspect = window.innerWidth / window.innerHeight;
        camera.updateProjectionMatrix();
        renderer.setSize(window.innerWidth, window.innerHeight);
        composer.setSize(window.innerWidth, window.innerHeight);
    });

    isInitialized = true;
    scheduleNextMorph();
    animate();
}

function setupParticles() {
    const shape = SHAPES[currentShapeIdx];
    targetPositions = shape.generator(CONFIG.particleCount, CONFIG.shapeSize);
    sourcePositions = new Float32Array(targetPositions);
    currentPositions = new Float32Array(targetPositions);

    particlesGeometry = new THREE.BufferGeometry();
    particlesGeometry.setAttribute('position', new THREE.BufferAttribute(currentPositions, 3));

    const sizes = new Float32Array(CONFIG.particleCount);
    for (let i = 0; i < CONFIG.particleCount; i++) sizes[i] = 0.04 + Math.random() * 0.12;
    particlesGeometry.setAttribute('size', new THREE.BufferAttribute(sizes, 1));

    const colors = new Float32Array(CONFIG.particleCount * 3);
    particlesGeometry.setAttribute('color', new THREE.BufferAttribute(colors, 3));
    updateColors();

    const texture = createGlowTexture();
    particlesMaterial = new THREE.ShaderMaterial({
        uniforms: { pointTexture: { value: texture } },
        vertexShader: 'attribute float size; varying vec3 vColor; void main() { vColor = color; vec4 mv = modelViewMatrix * vec4(position, 1.0); gl_PointSize = size * (400.0 / -mv.z); gl_Position = projectionMatrix * mv; }',
        fragmentShader: 'uniform sampler2D pointTexture; varying vec3 vColor; void main() { float a = texture2D(pointTexture, gl_PointCoord).a; if (a < 0.06) discard; gl_FragColor = vec4(vColor, a * 0.85); }',
        blending: THREE.AdditiveBlending, depthTest: true, depthWrite: false, transparent: true, vertexColors: true,
    });
    particleSystem = new THREE.Points(particlesGeometry, particlesMaterial);
    scene.add(particleSystem);
}

function scheduleNextMorph() {
    if (morphTimer) clearTimeout(morphTimer);
    morphTimer = setTimeout(() => { triggerMorph(); scheduleNextMorph(); }, CONFIG.autoMorphInterval + Math.random() * 4000);
}

function animate() {
    requestAnimationFrame(animate);
    if (!isInitialized) return;
    const now = performance.now();
    controls.update();  // OrbitControls handles auto-rotate + damping
    if (isMorphing) updateMorph(now); else updateIdle(now);
    composer.render();
}

// ---- Public API ----
export function startParticles(canvasId) {
    const canvas = document.getElementById(canvasId);
    if (!canvas) { console.warn('[Particles] Canvas not found:', canvasId); return; }
    init(canvas);
}
export function morphParticle() {
    triggerMorph();
}
export function changeParticleColor(schemeName) {
    setColorScheme(schemeName);
}
export function stopParticles() {
    if (morphTimer) clearTimeout(morphTimer);
    isInitialized = false;
    if (controls) controls.dispose();
    if (renderer) renderer.dispose();
    if (composer) composer.reset();
    if (scene) scene.clear();
}
