import {mkdir, writeFile} from "node:fs/promises";

const SAMPLE_RATE = 44100;
const OUT = new URL("../public/audio/", import.meta.url);

const clamp = (n, min=-1, max=1) => Math.max(min, Math.min(max, n));
const env = (t, duration, attack=0.04, release=0.25) => {
  const a = Math.min(1, t / attack);
  const r = Math.min(1, (duration - t) / release);
  return Math.max(0, Math.min(a, r));
};

async function writeWav(name, duration, sampleFn) {
  const samples = Math.floor(SAMPLE_RATE * duration);
  const bytes = Buffer.alloc(44 + samples * 2);
  bytes.write("RIFF",0); bytes.writeUInt32LE(36 + samples*2,4);
  bytes.write("WAVE",8); bytes.write("fmt ",12); bytes.writeUInt32LE(16,16);
  bytes.writeUInt16LE(1,20); bytes.writeUInt16LE(1,22);
  bytes.writeUInt32LE(SAMPLE_RATE,24); bytes.writeUInt32LE(SAMPLE_RATE*2,28);
  bytes.writeUInt16LE(2,32); bytes.writeUInt16LE(16,34);
  bytes.write("data",36); bytes.writeUInt32LE(samples*2,40);
  for (let i=0;i<samples;i++) {
    const t=i/SAMPLE_RATE;
    const value=clamp(sampleFn(t,duration));
    bytes.writeInt16LE(Math.round(value*32767),44+i*2);
  }
  await writeFile(new URL(name, OUT), bytes);
}

await mkdir(OUT,{recursive:true});

// Original procedural ambient bed. No third-party or copyrighted recording.
await writeWav("bed.wav",26,(t) => {
  const fadeIn=Math.min(1,t/1.6);
  const fadeOut=Math.min(1,(26-t)/1.8);
  const chord=[55,82.41,110,164.81,220];
  let pad=0;
  chord.forEach((hz,i)=>{
    const swell=0.55+0.45*Math.sin((2*Math.PI*t/8)+(i*.8));
    pad += Math.sin(2*Math.PI*hz*t)*swell*(i<2?.13:.055);
  });
  const pulse=Math.pow(Math.max(0,Math.sin(2*Math.PI*t*1.35)),10)*.085;
  const shimmer=Math.sin(2*Math.PI*(440+18*Math.sin(t*.7))*t)*.018;
  return (pad+pulse+shimmer)*fadeIn*fadeOut*.62;
});

// Short cinematic sweep with a rising sine and shaped noise texture.
await writeWav("sweep.wav",0.85,(t,d)=>{
  const e=env(t,d,.08,.28);
  const hz=120+1100*(t/d)*(t/d);
  const tone=Math.sin(2*Math.PI*hz*t)*.26;
  const noise=(Math.random()*2-1)*.12;
  return (tone+noise)*e;
});

// Low soft impact, intentionally restrained for mobile speakers.
await writeWav("impact.wav",0.48,(t,d)=>{
  const e=Math.exp(-t*9);
  const drop=95-58*(t/d);
  return (Math.sin(2*Math.PI*drop*t)*.42+Math.sin(2*Math.PI*drop*2.03*t)*.1)*e;
});

// Bright UI tick.
await writeWav("tick.wav",0.16,(t,d)=>{
  const e=Math.exp(-t*27);
  return Math.sin(2*Math.PI*(1050+260*t/d)*t)*e*.23;
});

console.log("Generated original PhoneXray audio bed and UI sound effects.");
