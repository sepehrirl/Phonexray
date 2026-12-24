import React from "react";
import {Audio} from "@remotion/media";
import {
  AbsoluteFill,
  Easing,
  Img,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
} from "remotion";

const GREEN = "#9BEA70";
const BG = "#070A08";
const SURFACE = "#101511";
const RAISED = "#1A231C";
const TEXT = "#EAF2EB";
const MUTED = "#ACB9AE";
const FONT = "Estedad, Tahoma, Arial, sans-serif";
const LOGO_URL = "https://raw.githubusercontent.com/sepehrirl/Phonexray/main/app/src/main/res/drawable-nodpi/phonexray_logo.png";
const clamp = {extrapolateLeft:"clamp" as const, extrapolateRight:"clamp" as const};
const ease = Easing.bezier(0.16, 1, 0.3, 1);

const GlobalStyle: React.FC = () => (
  <style>{`
    @font-face {
      font-family: "Estedad";
      src: url("https://raw.githubusercontent.com/sepehrirl/Phonexray/main/app/src/main/res/font/estedad_variable.ttf") format("truetype");
      font-weight: 100 900;
      font-display: swap;
    }
    * { box-sizing: border-box; }
  `}</style>
);

const Backdrop: React.FC<{accent?: number}> = ({accent=0.22}) => (
  <AbsoluteFill style={{
    backgroundColor:BG,
    backgroundImage:`radial-gradient(ellipse at 50% 34%, rgba(155,234,112,${accent}) 0%, rgba(7,10,8,0) 48%), linear-gradient(rgba(155,234,112,.035) 1px, transparent 1px), linear-gradient(90deg, rgba(155,234,112,.035) 1px, transparent 1px)`,
    backgroundSize:"100% 100%, 64px 64px, 64px 64px",
  }}/>
);

const Eyebrow: React.FC<{children:React.ReactNode}> = ({children}) => (
  <div style={{
    color:GREEN, fontFamily:FONT, fontSize:24, fontWeight:800,
    letterSpacing:2, textTransform:"uppercase",
    padding:"12px 22px", borderRadius:999,
    border:"1px solid rgba(155,234,112,.32)",
    background:"rgba(155,234,112,.07)", display:"inline-flex",
    alignItems:"center", gap:12,
  }}>
    <span style={{width:9,height:9,borderRadius:9,background:GREEN,boxShadow:"0 0 18px rgba(155,234,112,.9)"}}/>
    {children}
  </div>
);

const Headline: React.FC<{children:React.ReactNode; size?:number; color?:string; align?:"center"|"right"|"left"}> = ({children,size=76,color=TEXT,align="center"}) => (
  <div style={{
    fontFamily:FONT, fontSize:size, lineHeight:1.28, fontWeight:900,
    color, textAlign:align, direction:"rtl", textWrap:"balance",
    textShadow:"0 8px 36px rgba(0,0,0,.4)",
  }}>{children}</div>
);

const Subline: React.FC<{children:React.ReactNode}> = ({children}) => (
  <div style={{fontFamily:FONT,fontSize:34,lineHeight:1.65,fontWeight:500,color:MUTED,textAlign:"center",direction:"rtl"}}>{children}</div>
);

const BrandFooter: React.FC<{index:string}> = ({index}) => (
  <div style={{
    position:"absolute",left:76,right:76,bottom:72,
    display:"flex",justifyContent:"space-between",alignItems:"center",
    color:"rgba(234,242,235,.48)",fontFamily:FONT,fontSize:20,
    letterSpacing:1,
  }}>
    <span>PHONEXRAY</span>
    <span>{index} / 07</span>
  </div>
);

const PhoneFrame: React.FC<{scale?:number;tilt?:number}> = ({scale=1,tilt=0}) => (
  <div style={{
    width:440,height:820,transform:`scale(${scale}) rotate(${tilt}deg)`,
    transformOrigin:"center center",borderRadius:72,padding:15,
    background:"linear-gradient(145deg,#39473b,#111912 42%,#64715e)",
    border:"2px solid rgba(216,248,200,.42)",
    boxShadow:"0 48px 120px rgba(0,0,0,.72), 0 0 90px rgba(155,234,112,.15)",
  }}>
    <div style={{height:"100%",borderRadius:58,overflow:"hidden",position:"relative",background:"linear-gradient(160deg,#111a13,#080b09 65%)",border:"1px solid rgba(255,255,255,.12)"}}>
      <div style={{position:"absolute",top:13,left:"50%",transform:"translateX(-50%)",width:92,height:18,borderRadius:20,background:"#030504",zIndex:4}}/>
      <div style={{padding:"72px 28px 30px",height:"100%",display:"flex",flexDirection:"column",gap:25}}>
        <div style={{display:"flex",alignItems:"center",justifyContent:"space-between"}}>
          <div style={{fontFamily:FONT,color:TEXT,fontSize:29,fontWeight:900}}>PhoneXray</div>
          <div style={{width:42,height:42,borderRadius:14,background:"rgba(155,234,112,.12)",border:"1px solid rgba(155,234,112,.3)",display:"grid",placeItems:"center",color:GREEN,fontSize:26}}>⌁</div>
        </div>
        <div style={{fontFamily:FONT,color:MUTED,fontSize:19}}>DEVICE OVERVIEW</div>
        <div style={{borderRadius:24,padding:22,background:"rgba(155,234,112,.08)",border:"1px solid rgba(155,234,112,.24)"}}>
          <div style={{fontFamily:FONT,fontSize:22,color:TEXT,fontWeight:800}}>Hardware diagnostics</div>
          <div style={{fontFamily:FONT,fontSize:17,color:MUTED,marginTop:8}}>A clearer view of your device</div>
          <div style={{display:"flex",gap:8,marginTop:24}}>
            {["CPU","BATTERY","DISPLAY"].map((item)=><span key={item} style={{padding:"7px 12px",borderRadius:999,border:"1px solid rgba(155,234,112,.2)",background:"rgba(155,234,112,.07)",color:GREEN,fontFamily:FONT,fontSize:13,letterSpacing:1}}>{item}</span>)}
          </div>
        </div>
        {["Processor & memory","Battery diagnostics","Display information","Sensor inventory"].map((item,i)=>(
          <div key={item} style={{display:"flex",alignItems:"center",gap:16,padding:18,borderRadius:20,background:"rgba(255,255,255,.045)",border:"1px solid rgba(255,255,255,.075)"}}>
            <div style={{width:42,height:42,borderRadius:14,background:"rgba(155,234,112,.11)",display:"grid",placeItems:"center",color:GREEN,fontSize:20}}>{["◈","ϟ","▦","⌖"][i]}</div>
            <div style={{fontFamily:FONT,color:TEXT,fontSize:19,fontWeight:700}}>{item}</div>
          </div>
        ))}
        <div style={{marginTop:"auto",height:65,borderRadius:24,background:"rgba(155,234,112,.10)",border:"1px solid rgba(155,234,112,.24)",display:"grid",placeItems:"center",fontFamily:FONT,color:GREEN,fontSize:19,fontWeight:800}}>Explore diagnostics</div>
      </div>
    </div>
  </div>
);

const HookScene: React.FC = () => {
  const f=useCurrentFrame();
  const opacity=interpolate(f,[0,12],[0,1],clamp);
  const rise=interpolate(f,[0,24],[90,0],{...clamp,easing:ease});
  const scan=interpolate(f,[10,78],[-520,520],clamp);
  const phone=interpolate(f,[0,28],[0.84,1],{...clamp,easing:Easing.out(Easing.back(1.25))});
  return <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={0.16}/>
    <div style={{position:"absolute",top:230,opacity:.55}}><Eyebrow>یک نگاه عمیق‌تر</Eyebrow></div>
    <div style={{position:"absolute",top:410,transform:`translateY(${rise}px)`,opacity}}>
      <Headline size={83}>گوشی‌ات رو</Headline>
      <Headline size={94} color={GREEN}>واقعاً می‌شناسی؟</Headline>
    </div>
    <div style={{position:"absolute",top:810,transform:`scale(${phone})`}}>
      <PhoneFrame scale={0.72} tilt={-5}/>
    </div>
    <div style={{position:"absolute",top:690,left:40,right:40,height:4,transform:`translateY(${scan}px)`,background:"linear-gradient(90deg,transparent,rgba(155,234,112,.2),#CFFFB5,rgba(155,234,112,.2),transparent)",boxShadow:"0 0 30px rgba(155,234,112,.9)"}}/>
    <BrandFooter index="01"/>
  </AbsoluteFill>;
};

const XrayScene: React.FC = () => {
  const f=useCurrentFrame();
  const rotate=interpolate(f,[0,90],[-14,8],clamp);
  const scale=interpolate(f,[0,24],[.8,1],{...clamp,easing:ease});
  const layer=interpolate(f,[12,72],[0,120],{...clamp,easing:ease});
  return <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={0.28}/>
    <div style={{position:"absolute",top:250}}><Eyebrow>از بیرون تا درون</Eyebrow></div>
    <div style={{position:"absolute",top:480,width:760,height:760,transform:`scale(${scale}) rotate(${rotate}deg)`,display:"grid",placeItems:"center"}}>
      <div style={{position:"absolute",inset:30,border:"1px solid rgba(155,234,112,.32)",borderRadius:"50%",boxShadow:"0 0 80px rgba(155,234,112,.08)"}}/>
      <div style={{position:"absolute",inset:115,border:"1px dashed rgba(155,234,112,.35)",borderRadius:"50%"}}/>
      <div style={{width:390,height:660,borderRadius:52,border:"2px solid rgba(216,248,200,.72)",background:"linear-gradient(140deg,rgba(155,234,112,.12),rgba(255,255,255,.015))",boxShadow:"0 0 80px rgba(155,234,112,.18)",position:"relative",overflow:"hidden",display:"grid",placeItems:"center"}}>
        <div style={{position:"absolute",inset:22,borderRadius:36,border:"1px solid rgba(155,234,112,.26)"}}/>
        <div style={{width:150,height:150,borderRadius:34,background:"linear-gradient(145deg,#203126,#0b100c)",border:"1px solid rgba(155,234,112,.6)",display:"grid",placeItems:"center",color:GREEN,fontSize:62,fontWeight:900}}>PX</div>
        <div style={{position:"absolute",left:24,right:24,top:140,height:2,background:GREEN,boxShadow:"0 0 22px rgba(155,234,112,1)",transform:`translateY(${layer}px)`}}/>
        <div style={{position:"absolute",bottom:65,left:38,right:38,display:"grid",gap:12}}>
          {[1,2,3].map(x=><div key={x} style={{height:9,borderRadius:8,background:"rgba(155,234,112,.18)",overflow:"hidden"}}><div style={{height:"100%",width:`${32+x*17}%`,background:GREEN,borderRadius:8}}/></div>)}
        </div>
      </div>
    </div>
    <div style={{position:"absolute",top:1300,left:110,right:110}}>
      <Headline size={76}>وقتشه از درون</Headline>
      <Headline size={82} color={GREEN}>بشناسیش.</Headline>
    </div>
    <BrandFooter index="02"/>
  </AbsoluteFill>;
};

const FeatureCard: React.FC<{icon:string;title:string;subtitle:string;delay:number}> = ({icon,title,subtitle,delay}) => {
  const f=useCurrentFrame();
  const x=interpolate(f,[delay,delay+22],[100,0],{...clamp,easing:ease});
  const op=interpolate(f,[delay,delay+14],[0,1],clamp);
  return <div style={{opacity:op,transform:`translateX(${x}px)`,display:"flex",alignItems:"center",gap:22,padding:"25px 28px",borderRadius:26,background:"linear-gradient(120deg,rgba(26,35,28,.96),rgba(16,21,17,.92))",border:"1px solid rgba(155,234,112,.18)",boxShadow:"0 16px 40px rgba(0,0,0,.24)"}}>
    <div style={{width:76,height:76,borderRadius:22,background:"rgba(155,234,112,.12)",border:"1px solid rgba(155,234,112,.22)",display:"grid",placeItems:"center",color:GREEN,fontSize:38,fontWeight:900}}>{icon}</div>
    <div style={{display:"flex",flexDirection:"column",gap:5}}>
      <div style={{fontFamily:FONT,fontSize:36,color:TEXT,fontWeight:900,direction:"rtl"}}>{title}</div>
      <div style={{fontFamily:FONT,fontSize:22,color:MUTED,direction:"rtl"}}>{subtitle}</div>
    </div>
  </div>;
};

const FeaturesScene: React.FC = () => (
  <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={0.18}/>
    <div style={{position:"absolute",top:230}}><Eyebrow>یک اپلیکیشن، دید کامل‌تر</Eyebrow></div>
    <div style={{position:"absolute",top:390,left:90,right:90}}>
      <Headline size={79}>همه‌چیز رو</Headline><Headline size={88} color={GREEN}>بررسی کن.</Headline>
    </div>
    <div style={{position:"absolute",top:700,left:92,right:92,display:"flex",flexDirection:"column",gap:22}}>
      <FeatureCard icon="◈" title="پردازنده و حافظه" subtitle="اطلاعات سیستم و سخت‌افزار" delay={5}/>
      <FeatureCard icon="ϟ" title="باتری و دما" subtitle="وضعیت و جزئیات قابل‌دسترسی" delay={17}/>
      <FeatureCard icon="▦" title="نمایشگر" subtitle="رزولوشن، نرخ نوسازی و تراکم" delay={29}/>
      <FeatureCard icon="⌖" title="حسگرها" subtitle="فهرست و نمونه‌برداری اختیاری" delay={41}/>
    </div>
    <div style={{position:"absolute",bottom:245,left:105,right:105}}><Subline>اطلاعاتی که اندروید واقعاً در اختیار اپ می‌گذارد.</Subline></div>
    <BrandFooter index="03"/>
  </AbsoluteFill>
);

const ReportRow: React.FC<{name:string;detail:string;delay:number}> = ({name,detail,delay}) => {
  const f=useCurrentFrame();
  const op=interpolate(f,[delay,delay+12],[0,1],clamp);
  const x=interpolate(f,[delay,delay+18],[55,0],{...clamp,easing:ease});
  return <div style={{opacity:op,transform:`translateX(${x}px)`,padding:"22px 24px",display:"flex",justifyContent:"space-between",alignItems:"center",borderRadius:20,background:"rgba(255,255,255,.045)",border:"1px solid rgba(255,255,255,.08)"}}>
    <div style={{fontFamily:FONT,fontSize:29,color:TEXT,fontWeight:800}}>{name}</div>
    <div style={{fontFamily:FONT,fontSize:20,color:GREEN}}>{detail}</div>
  </div>;
};

const ReportScene: React.FC = () => {
  const f=useCurrentFrame();
  const scale=interpolate(f,[0,22],[.9,1],{...clamp,easing:ease});
  return <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={0.24}/>
    <div style={{position:"absolute",top:225}}><Eyebrow>از داده تا درک</Eyebrow></div>
    <div style={{position:"absolute",top:380,left:90,right:90}}>
      <Headline size={78}>گزارش تشخیصی</Headline><Headline size={84} color={GREEN}>یکپارچه</Headline>
    </div>
    <div style={{position:"absolute",top:690,left:82,right:82,padding:30,borderRadius:36,background:"linear-gradient(145deg,rgba(26,35,28,.98),rgba(12,17,13,.98))",border:"1px solid rgba(155,234,112,.32)",boxShadow:"0 35px 100px rgba(0,0,0,.5)",transform:`scale(${scale})`}}>
      <div style={{display:"flex",justifyContent:"space-between",alignItems:"center",marginBottom:28}}>
        <div style={{fontFamily:FONT,fontSize:34,color:TEXT,fontWeight:900}}>Device report</div>
        <div style={{color:GREEN,fontSize:38}}>⌁</div>
      </div>
      <div style={{display:"flex",gap:12,marginBottom:25}}>
        {["VALUE","SOURCE","STATUS"].map(x=><div key={x} style={{flex:1,fontFamily:FONT,fontSize:16,color:MUTED,textAlign:"center",letterSpacing:1}}>{x}</div>)}
      </div>
      <div style={{display:"flex",flexDirection:"column",gap:14}}>
        <ReportRow name="Battery" detail="Source tracked" delay={12}/>
        <ReportRow name="Display" detail="Status tracked" delay={20}/>
        <ReportRow name="Sensors" detail="Availability-aware" delay={28}/>
        <ReportRow name="System" detail="Time recorded" delay={36}/>
      </div>
      <div style={{marginTop:24,padding:22,borderRadius:18,background:"rgba(155,234,112,.07)",border:"1px solid rgba(155,234,112,.18)"}}>
        <div style={{fontFamily:FONT,fontSize:22,color:GREEN,fontWeight:800}}>Source-aware readings</div>
        <div style={{fontFamily:FONT,fontSize:18,color:MUTED,marginTop:8}}>Status • confidence • capture time</div>
      </div>
    </div>
    <div style={{position:"absolute",bottom:235,left:105,right:105}}><Subline>مقادیر ناموجود یا محدود، شفاف نمایش داده می‌شن.</Subline></div>
    <BrandFooter index="04"/>
  </AbsoluteFill>;
};

const OfflineScene: React.FC = () => {
  const f=useCurrentFrame();
  const s=interpolate(f,[0,22],[.75,1],{...clamp,easing:Easing.out(Easing.back(1.15))});
  return <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={0.3}/>
    <div style={{position:"absolute",top:260}}><Eyebrow>حریم خصوصی، از پایه</Eyebrow></div>
    <div style={{position:"absolute",top:500,display:"flex",gap:24,transform:`scale(${s})`}}>
      {[
        {symbol:"⌁",title:"بدون Root",sub:"بدون دسترسی ریشه"},
        {symbol:"◉",title:"بدون حساب",sub:"بدون ساخت اکانت"},
      ].map(item=>(
        <div key={item.title} style={{width:365,height:340,borderRadius:32,background:"rgba(26,35,28,.88)",border:"1px solid rgba(155,234,112,.25)",display:"flex",flexDirection:"column",justifyContent:"center",alignItems:"center",gap:17,boxShadow:"0 25px 80px rgba(0,0,0,.3)"}}>
          <div style={{fontSize:76,color:GREEN}}>{item.symbol}</div>
          <div style={{fontFamily:FONT,fontSize:42,color:TEXT,fontWeight:900}}>{item.title}</div>
          <div style={{fontFamily:FONT,fontSize:22,color:MUTED}}>{item.sub}</div>
        </div>
      ))}
    </div>
    <div style={{position:"absolute",top:1000,left:100,right:100}}>
      <Headline size={76}>ابزارهای اصلی،</Headline><Headline size={88} color={GREEN}>آفلاین کار می‌کنن.</Headline>
    </div>
    <div style={{position:"absolute",top:1260,left:125,right:125}}><Subline>گزارش‌ها و تاریخچه روی خود دستگاه پردازش و نگهداری می‌شن.</Subline></div>
    <BrandFooter index="05"/>
  </AbsoluteFill>;
};

const AiScene: React.FC = () => {
  const f=useCurrentFrame();
  const x=interpolate(f,[0,20],[100,0],{...clamp,easing:ease});
  const opacity=interpolate(f,[0,15],[0,1],clamp);
  return <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={0.2}/>
    <div style={{position:"absolute",top:255}}><Eyebrow>وقتی سؤال داری</Eyebrow></div>
    <div style={{position:"absolute",top:420,left:90,right:90}}>
      <Headline size={78}>یک دستیار برای</Headline><Headline size={86} color={GREEN}>فهم بهتر گزارش</Headline>
    </div>
    <div style={{position:"absolute",top:750,left:100,right:100,padding:30,borderRadius:34,background:"rgba(16,21,17,.96)",border:"1px solid rgba(155,234,112,.28)",boxShadow:"0 35px 90px rgba(0,0,0,.5)"}}>
      <div style={{display:"flex",alignItems:"center",gap:16,marginBottom:35}}>
        <div style={{width:60,height:60,borderRadius:20,background:"rgba(155,234,112,.15)",display:"grid",placeItems:"center",fontSize:32,color:GREEN}}>✦</div>
        <div style={{fontFamily:FONT,color:TEXT,fontSize:31,fontWeight:900}}>PhoneXray AI</div>
        <div style={{marginRight:"auto",fontFamily:FONT,fontSize:19,color:GREEN}}>ONLINE</div>
      </div>
      <div style={{opacity,transform:`translateX(${x}px)`,padding:22,borderRadius:"24px 24px 24px 7px",background:"rgba(255,255,255,.07)",fontFamily:FONT,fontSize:28,color:TEXT,direction:"rtl",lineHeight:1.7}}>
        این بخش از گزارش چی رو نشون می‌ده؟
      </div>
      <div style={{opacity,transform:`translateX(${-x}px)`,marginTop:20,marginRight:"auto",maxWidth:"88%",padding:22,borderRadius:"24px 24px 7px 24px",background:"rgba(155,234,112,.12)",border:"1px solid rgba(155,234,112,.2)",fontFamily:FONT,fontSize:26,color:TEXT,direction:"rtl",lineHeight:1.7}}>
        می‌تونم معنی وضعیت، منبع داده و محدودیت‌های این مورد رو توضیح بدم.
      </div>
      <div style={{marginTop:28,fontFamily:FONT,fontSize:19,color:MUTED,direction:"rtl"}}>دستیار اختیاری • نیازمند اینترنت</div>
    </div>
    <BrandFooter index="06"/>
  </AbsoluteFill>;
};

const EndScene: React.FC = () => {
  const f=useCurrentFrame();
  const op=interpolate(f,[0,20],[0,1],clamp);
  const scale=interpolate(f,[0,26],[.84,1],{...clamp,easing:Easing.out(Easing.back(1.1))});
  const glow=interpolate(f,[0,70],[.08,.32],clamp);
  return <AbsoluteFill style={{justifyContent:"center",alignItems:"center"}}>
    <Backdrop accent={glow}/>
    <div style={{opacity:op,transform:`scale(${scale})`,display:"flex",flexDirection:"column",alignItems:"center",gap:28}}>
      <Img src={LOGO_URL} style={{width:330,height:330,objectFit:"contain",filter:"drop-shadow(0 0 65px rgba(155,234,112,.24))"}}/>
      <div style={{fontFamily:FONT,fontSize:86,fontWeight:900,color:TEXT,letterSpacing:-2}}>PhoneXray</div>
      <div style={{fontFamily:FONT,fontSize:31,color:GREEN,fontWeight:800,letterSpacing:3}}>KNOW YOUR PHONE.</div>
      <div style={{fontFamily:FONT,fontSize:26,color:MUTED,letterSpacing:2}}>DOWN TO ITS CORE.</div>
      <div style={{marginTop:58,padding:"22px 42px",borderRadius:999,background:GREEN,color:BG,fontFamily:FONT,fontSize:29,fontWeight:900}}>
        گوشی‌ات رو بهتر بشناس.
      </div>
      <div style={{fontFamily:FONT,fontSize:21,color:"rgba(234,242,235,.62)",marginTop:12}}>github.com/sepehrirl/Phonexray</div>
    </div>
    <div style={{position:"absolute",bottom:85,fontFamily:FONT,fontSize:18,color:"rgba(234,242,235,.35)",letterSpacing:3}}>BUILT WITH TRANSPARENCY</div>
  </AbsoluteFill>;
};

export const PhoneXrayAd: React.FC = () => (
  <AbsoluteFill style={{backgroundColor:BG,fontFamily:FONT,overflow:"hidden"}}>
    <GlobalStyle/>
    <Sequence from={0} durationInFrames={90}><HookScene/></Sequence>
    <Sequence from={90} durationInFrames={90}><XrayScene/></Sequence>
    <Sequence from={180} durationInFrames={120}><FeaturesScene/></Sequence>
    <Sequence from={300} durationInFrames={120}><ReportScene/></Sequence>
    <Sequence from={420} durationInFrames={120}><OfflineScene/></Sequence>
    <Sequence from={540} durationInFrames={90}><AiScene/></Sequence>
    <Sequence from={630} durationInFrames={150}><EndScene/></Sequence>
    <Audio src={staticFile("audio/bed.wav")} volume={0.27}/>
    <Sequence from={0}><Audio src={staticFile("audio/impact.wav")} volume={0.5}/></Sequence>
    <Sequence from={48}><Audio src={staticFile("audio/sweep.wav")} volume={0.32}/></Sequence>
    <Sequence from={90}><Audio src={staticFile("audio/impact.wav")} volume={0.38}/></Sequence>
    <Sequence from={180}><Audio src={staticFile("audio/tick.wav")} volume={0.26}/></Sequence>
    <Sequence from={208}><Audio src={staticFile("audio/tick.wav")} volume={0.24}/></Sequence>
    <Sequence from={236}><Audio src={staticFile("audio/tick.wav")} volume={0.24}/></Sequence>
    <Sequence from={264}><Audio src={staticFile("audio/tick.wav")} volume={0.24}/></Sequence>
    <Sequence from={300}><Audio src={staticFile("audio/sweep.wav")} volume={0.36}/></Sequence>
    <Sequence from={420}><Audio src={staticFile("audio/impact.wav")} volume={0.32}/></Sequence>
    <Sequence from={540}><Audio src={staticFile("audio/sweep.wav")} volume={0.3}/></Sequence>
    <Sequence from={630}><Audio src={staticFile("audio/impact.wav")} volume={0.52}/></Sequence>
  </AbsoluteFill>
);
