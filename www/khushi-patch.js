// Khushi v2.9.1 patch (+ youtube "latest", + khulte hi zaroori permission pages)
// Galti hone par sirf EK baar bolegi; dobara tabhi jab aap poochho ("galti kya thi").
(function(){
  var N=(typeof NAT!=='undefined')?NAT:null;
  function wait(ms){return new Promise(function(r){setTimeout(r,ms)})}
  function ls(k,d){try{var v=localStorage.getItem(k);return v?JSON.parse(v):d}catch(e){return d}}
  function ss(k,v){try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}}

  // ---------- galti sirf ek baar ----------
  var ERRSEEN=ls('k_err_seen',{});
  var lastErr=ls('k_err_last','');
  function errSay(key,msg){
    lastErr=msg;ss('k_err_last',msg);
    if(ERRSEEN[key]){return Promise.resolve()}
    ERRSEEN[key]=1;ss('k_err_seen',ERRSEEN);
    return say(msg);
  }

  // ---------- 1) native awaaz ----------
  if(N&&N.speak&&typeof speak0==='function'){
    var oldSpeak0=speak0;
    speak0=function(t){
      try{
        if(!spkOn)return;
        stopRec();
        var txt=String(t).replace(EM,'').replace(/\s+/g,' ').trim();
        if(!txt){if(vm)setTimeout(listen,400);return}
        var p=VS(persona);
        $('C').className='C speak';$('stt').textContent='SPEAKING';
        var fin=function(){$('C').className='C';$('stt').textContent='ONLINE';if(vm)setTimeout(listen,500)};
        N.speak({text:txt,lang:'hi-IN',rate:Math.max(.6,p.r),pitch:Math.max(.3,p.p)}).then(fin).catch(function(){fin();try{oldSpeak0(t)}catch(e){}});
      }catch(e){oldSpeak0(t)}
    };
  }

  // ---------- 2) hisaab ----------
  var OPS=[
    ['+',/\+|plus|प्लस|jod|जो[ड\u095c]|जमा|jama|\badd\b|\byog\b|योग/],
    ['-',/\s-\s|\u2212|minus|माइनस|मायनस|ghata|घटा|ऋण|\brin\b/],
    ['*',/\u00d7|\*|guna|gunaa|गुणा|गुना|multiply|\btimes\b|\binto\b|इंटू|इन्टू|\bx\b/],
    ['/',/\u00f7|\/|bhag|bhaag|भाग|divide|divided/]
  ];
  var WORD={'+':'plus','-':'minus','*':'guna','/':'bhag'};
  function clean(s){
    return s.toLowerCase().replace(/[\u0966-\u096f]/g,function(c){return String(c.charCodeAt(0)-0x0966)})
            .replace(/(\d),(?=\d{3}\b)/g,'$1');
  }
  function parseMath(raw){
    var s=clean(raw),nums=s.match(/\d+(?:\.\d+)?/g);
    if(!nums||nums.length<2)return null;
    var best=null,bi=1e9;
    OPS.forEach(function(o){var m=o[1].exec(s);if(m&&m.index<bi){bi=m.index;best=o[0]}});
    if(!best)return null;
    return{op:best,nums:nums.map(Number),raw:nums};
  }
  function calcVal(m){
    var r=m.nums[0];
    for(var i=1;i<m.nums.length;i++){
      var b=m.nums[i];
      if(m.op==='+')r+=b;else if(m.op==='-')r-=b;else if(m.op==='*')r*=b;
      else{if(b===0)return null;r/=b}
    }
    return Math.round(r*1e6)/1e6;
  }
  async function accOn(){
    if(N&&N.calcEnabled){try{return (await N.calcEnabled()).on}catch(e){}}
    return false;
  }
  async function runMath(raw,m){
    add(raw.trim(),true);
    var val=calcVal(m);
    if(val===null)return say('Veer, zero se bhag nahi de sakte 😅');
    var expr=m.raw.join(m.op);
    var ans='Veer, '+m.raw.join(' '+WORD[m.op]+' ')+' ka jawab '+val+' hai.';
    if(await accOn()){
      var pa=(typeof findPhoneApp==='function')?findPhoneApp('calculator'):null;
      if(pa){
        add('Calculator me '+expr+' type kar rahi hu…',false);
        try{await N.calc({expr:expr,pkg:pa.pkg});return say(ans+' 😊')}
        catch(e){lastErr='Calculator me type nahi ho paya: '+((e&&e.message)||e);ss('k_err_last',lastErr);return say(ans+' 😊')}
      }
    }else if(N&&N.askAccess&&!window._accHint){
      window._accHint=1;
      add('Tip: calculator me khud type karwana ho to bolo "accessibility on karo" aur list me Khushi AI ko chalu karo.',false);
    }
    return say(ans+' 😊');
  }

  // ---------- helpers ----------
  function has(s,re){return re.test(s)}
  function tokens(s){return s.split(/\s+/).filter(Boolean)}
  var FILLER=['pe','par','पर','पे','में','me','mein','ko','को','ki','की','ke','के','kar','karo','करो','kardo','कर','do','दो','de','दे','dena','देना','ye','ये','ek','एक','search','सर्च','chalao','चलाओ','chala','चला','play','lagao','लगाओ','laga','dhundo','ढूंढो','khojo','खोजो','sunao','सुनाओ','dikhao','दिखाओ','video','वीडियो','aur','और','phir','फिर','uska','उसका','pehla','पहला','link','लिंक','on','ऑन','open','kholo','खोलो','ka','का','wala','वाला','jo'];
  var YT=/youtube|you tube|यूट्यूब|यूटूब/;
  var LATEST=/latest|लेटेस्ट|newest|sabse\s*naya|सबसे\s*नया|सबसे\s*नई|taza|ताज़ा|ताजा/i;
  var LW=['latest','लेटेस्ट','newest','sabse','सबसे','naya','नया','nayi','नई','taza','ताज़ा','ताजा'];
  var WA=/whatsapp|whats app|व्हाट्सएप|व्हाट्सऐप|वाट्सएप|वॉट्सऐप|वॉट्सएप|व्हाट्सअप/;
  var YES=/^(haan|han|हाँ|हां|हा|ji|जी|ok|okay|ओके|theek|ठीक|bhej do|bhej de|bhejo|भेज दो|भेज दे|भेजो|send|kar do|कर दो|yes)(\s|$)|भेज दो|भेज दे|bhej do|bhej de/;
  var NO=/nahi|नहीं|ruko|रुको|cancel|\bmat\b|मत|\bno\b/;
  var pend=null;

  // ---------- 4) youtube ----------
  async function runYT(raw){
    add(raw.trim(),true);
    var latest=LATEST.test(raw);
    var q=tokens(raw.replace(YT,' ')).filter(function(w){var l=w.toLowerCase();return FILLER.indexOf(l)<0&&!(latest&&LW.indexOf(l)>=0)}).join(' ').trim();
    if(!q)return say('Veer, youtube pe kya search karu?');
    if(!(N&&N.youtubePlay))return errSay('yt-old','Veer, ye naya kaam hai, naya APK banana padega.');
    if(!(await accOn()))return errSay('acc','Veer, ye kaam Accessibility ON hone par hota hai. Bolo "accessibility on karo".');
    say(q+(latest?' ka sabse naya video':'')+' youtube pe laga rahi hu.');
    try{await N.youtubePlay({query:q,latest:latest})}
    catch(e){return errSay('yt','Veer, youtube me pehla video nahi chal paya: '+((e&&e.message)||e))}
  }

  // ---------- 5) whatsapp ----------
  function digits(s){return clean(s).replace(/[^0-9]/g,'')}
  function saveContact(raw){
    var t=clean(raw),m=t.match(/(.+?)\s+(?:ka|ki|के|का)\s+(?:number|नंबर|नम्बर)\s+([\d\s\-+]+)/);
    if(!m)return false;
    var name=tokens(m[1]).filter(function(w){return FILLER.indexOf(w)<0}).join(' ').trim().toLowerCase();
    var d=digits(m[2]);if(!name||d.length<10)return false;
    var c=ls('k_contacts',{});c[name]=d.length===10?'91'+d:d;ss('k_contacts',c);
    return name;
  }
  // ---- Devanagari naam ko roman me (contacts me "Rohit" dhoondhne ke liye) ----
  var DV_V={'अ':'a','आ':'aa','इ':'i','ई':'i','उ':'u','ऊ':'oo','ए':'e','ऐ':'ai','ओ':'o','औ':'au','ऋ':'ri','ऑ':'o'};
  var DV_M={'ा':'a','ि':'i','ी':'i','ु':'u','ू':'oo','े':'e','ै':'ai','ो':'o','ौ':'au','ृ':'ri','ॉ':'o'};
  var DV_N={'ं':'n','ँ':'n','ः':'h'};
  var DV_C={'क':'k','ख':'kh','ग':'g','घ':'gh','ङ':'n','च':'ch','छ':'chh','ज':'j','झ':'jh','ञ':'n','ट':'t','ठ':'th','ड':'d','ढ':'dh','ण':'n','त':'t','थ':'th','द':'d','ध':'dh','न':'n','प':'p','फ':'f','ब':'b','भ':'bh','म':'m','य':'y','र':'r','ल':'l','व':'v','श':'sh','ष':'sh','स':'s','ह':'h'};
  function translit(s){
    var out='',i,ch,nx;
    s=s.replace(/\u0958/g,'\u0915\u093c').replace(/\u0959/g,'\u0916\u093c').replace(/\u095a/g,'\u0917\u093c').replace(/\u095b/g,'\u091c\u093c').replace(/\u095c/g,'\u0921\u093c').replace(/\u095d/g,'\u0922\u093c').replace(/\u095e/g,'\u092b\u093c');
    for(i=0;i<s.length;i++){
      ch=s.charAt(i);
      if(DV_C[ch]!==undefined){
        out+=DV_C[ch];nx=s.charAt(i+1);
        if(nx==='\u093c'){i++;nx=s.charAt(i+1)}
        if(DV_M[nx]!==undefined){out+=DV_M[nx];i++}
        else if(nx==='\u094d'){i++}
        else if(nx&&/[\u0900-\u097f]/.test(nx)){out+='a'}
      }
      else if(DV_V[ch]!==undefined)out+=DV_V[ch];
      else if(DV_N[ch]!==undefined)out+=DV_N[ch];
      else if(ch==='\u093c'||ch==='\u094d'){}
      else out+=ch;
    }
    return out.toLowerCase();
  }
  function nameVariants(n){
    var v=[n];
    if(/[\u0900-\u097f]/.test(n)){var t=translit(n);if(t&&v.indexOf(t)<0)v.push(t)}
    return v;
  }
  function digitsNum(s){
    var d=String(s||'').replace(/[^0-9]/g,'').replace(/^0+/,'');
    if(d.length===10)d='91'+d;
    return d.length>=10?d:'';
  }
  function nscore(n,q){n=String(n).toLowerCase();q=String(q).toLowerCase();return n===q?0:(n.indexOf(q)===0?1:2)}
  // naam se number: pehle bola hua number, phir Khushi ki saved list, phir phone ke contacts
  async function lookup(name){
    var d=digits(name);
    if(d.length>=10)return{num:digitsNum(d),name:name};
    var low=name.toLowerCase().trim();
    var c=ls('k_contacts',{});
    if(c[low])return{num:digitsNum(c[low]),name:name};
    if(N&&N.contactFind){
      var vs=nameVariants(low);
      for(var i=0;i<vs.length;i++){
        try{
          var r=await N.contactFind({name:vs[i]});
          var ms=(r&&r.matches)||[];
          if(ms.length){
            ms.sort(function(a,b){return nscore(a.name,vs[i])-nscore(b.name,vs[i])});
            for(var j=0;j<ms.length;j++){var num=digitsNum(ms[j].number);if(num)return{num:num,name:ms[j].name}}
          }
        }catch(e){
          if(/permission/i.test((e&&e.message)||''))return{perm:true};
        }
      }
    }
    return null;
  }
  var KHW=/khushi|ख़ुशी|खुशी|ख़ुशि/gi;
  function parseWA(raw){
    var s=raw.replace(WA,' ').replace(KHW,' ').replace(/\s+/g,' ').trim();
    var m=s.match(/^(?:.*?\s)?(\S+(?:\s\S+)?)\s+(?:ko|को)\s+(.*)$/);
    if(!m)return null;
    var name=tokens(m[1]).filter(function(w){var l=w.toLowerCase();return FILLER.indexOf(l)<0&&!/^(message|मैसेज|msg|text|sms|karo|करो)$/.test(l)}).join(' ').trim();
    var rest=m[2];
    var k=rest.match(/(?:^|\s)(?:ki|कि)\s+(.+)$/);
    var text;
    if(k)text=k[1];
    else{
      text=rest.replace(/^(?:\S+\s+){0,3}?(?:call|कॉल|काल|phone|फोन|फ़ोन)\s+(?:karo|करो|kar|कर|lagao|लगाओ)?\s*(?:aur|और|phir|फिर)\s+/i,'');
      text=text.replace(/^(?:message|मैसेज|msg|text)\s+(?:karo|करो)?\s*/i,'');
      text=text.replace(/\s*(?:bolo|बोलो|bol do|बोल दो|keh do|कह दो|kah do|कह दो|bhejo|भेजो|likho|लिखो|karo|करो)\s*$/i,'');
      text=text.replace(/^(?:bolo|बोलो|keh do|कह दो)\s+/i,'').trim();
    }
    if(!name||!text)return null;
    return{name:name,text:text.trim()};
  }
  async function askWA(raw){
    add(raw.trim(),true);
    var p=parseWA(raw);
    if(!p)return say('Veer, kisko aur kya message bhejna hai? Jaise: khushi whatsapp me Rohit ko message karo ki aaj nahi aa paunga.');
    var f=await lookup(p.name);
    if(f&&f.perm)return say('Veer, contacts ki permission nahi hai. Settings me Khushi AI ko Contacts allow karo, ya bolo: '+p.name+' ka number ... save karo.');
    if(!f||!f.num)return say('Veer, '+p.name+' ka number na meri list me hai na phone ke contacts me. Bolo: '+p.name+' ka number ... save karo.');
    var nm=f.name||p.name;
    pend={type:'wa',num:f.num,text:p.text,name:nm};
    return say('Veer, '+nm+' ko ye message hai: '+p.text+'. Bhej doon? Bolo "bhej do".');
  }
  // ---------- phone call ----------
  var CALLW=/^(call|कॉल|काल|phone|फोन|फ़ोन|fone|dial|डायल|lagao|लगाओ|laga|लगा|lagana|लगाना|kardo|please|plz|zara|jara|ज़रा|जरा|baar|बार)$/i;
  function callName(raw){
    return tokens(raw.replace(KHW,' ')).filter(function(w){var l=w.toLowerCase();return FILLER.indexOf(l)<0&&!CALLW.test(l)}).join(' ').trim();
  }
  async function askCall(raw){
    add(raw.trim(),true);
    var name=callName(raw);
    if(!name)return say('Veer, kisko call karna hai? Jaise: khushi Rohit ko call karo.');
    var f=await lookup(name);
    if(f&&f.perm)return say('Veer, contacts ki permission nahi hai. Settings me Khushi AI ko Contacts allow karo, ya bolo: '+name+' ka number ... save karo.');
    if(!f||!f.num)return say('Veer, '+name+' ka number na meri list me hai na phone ke contacts me. Bolo: '+name+' ka number ... save karo.');
    var nm=f.name||name;
    pend={type:'call',num:f.num,name:nm};
    return say('Veer, '+nm+' ko call laga doon? Bolo "haan". Call me baat aap khud karna.');
  }
  async function doCall(p){
    if(!(N&&N.callNumber))return errSay('call-old','Veer, ye naya kaam hai, naya APK banana padega.');
    say('Theek hai Veer, '+p.name+' ko call laga rahi hu.');
    await wait(2200);
    try{
      var r=await N.callNumber({phone:'+'+p.num});
      if(r&&r.direct===false)lastErr='Call ki permission nahi thi, isliye number dial screen par khola. Hara button aap dabao.';
    }catch(e){return errSay('call','Veer, call nahi lag paya: '+((e&&e.message)||e))}
  }
  // ---------- whatsapp ke aaye message padhna ----------
  async function readWA(raw){
    add(raw.trim(),true);
    if(!(N&&N.waInbox&&N.notifAccessAsk))return errSay('wi-old','Veer, ye naya kaam hai, naya APK banana padega.');
    var r;
    try{r=await N.waInbox()}catch(e){return errSay('wi','Veer, whatsapp ke message nahi padh paayi: '+((e&&e.message)||e))}
    if(!r||!r.access){
      say('Veer, whatsapp ke message padhne ke liye Notification access me Khushi AI ko ON karna hoga. Settings khol rahi hu.');
      try{N.notifAccessAsk()}catch(e){}
      return;
    }
    var now=Date.now(),last=ls('k_wa_read',0);
    var items=(r.items||[]).filter(function(x){return now-x.at<86400000}).sort(function(a,b){return a.at-b.at});
    if(!items.length)return say('Veer, abhi koi whatsapp message nahi mila. Naya message aayega to bata dungi.');
    var fresh=items.filter(function(x){return x.at>last});
    var use=(fresh.length?fresh:items).slice(-8);
    ss('k_wa_read',now);
    var pre=fresh.length?(fresh.length+' naye message aaye hain.'):'Koi naya message nahi hai. Pichle 24 ghante ke ye hain.';
    var parts=use.map(function(x){return x.who+' ne likha: '+String(x.text).slice(0,160)});
    return say('Veer, '+pre+' '+parts.join('. ')+'.');
  }
  function findNumber(name){
    var d=digits(name);if(d.length>=10)return d.length===10?'91'+d:d;
    var c=ls('k_contacts',{});return c[name.toLowerCase()]||null;
  }
  async function sendWA(p){
    if(!(N&&N.waFill&&N.waSend))return errSay('wa-old','Veer, ye naya kaam hai, naya APK banana padega.');
    if(!(await accOn()))return errSay('acc','Veer, ye kaam Accessibility ON hone par hota hai. Bolo "accessibility on karo".');
    try{
      await N.waFill({phone:p.num,text:p.text});
      await wait(1500);
      await N.waSend();
      return say('Veer, '+p.name+' ko message bhej diya.');
    }catch(e){return errSay('wa','Veer, whatsapp me message nahi ja paya: '+((e&&e.message)||e))}
  }

  // ---------- 6) alarm ----------
  function parseAlarm(raw){
    var s=clean(raw);
    var mm=0,hh=null,m;
    if((m=s.match(/(\d{1,2})\s*[:.]\s*(\d{2})/))){hh=+m[1];mm=+m[2]}
    else if((m=s.match(/(?:sade|साढ़े|साढे)\s*(\d{1,2})/))){hh=+m[1];mm=30}
    else if((m=s.match(/(?:sava|सवा)\s*(\d{1,2})/))){hh=+m[1];mm=15}
    else if((m=s.match(/(\d{1,2})/))){hh=+m[1]}
    if(hh===null||hh>24||mm>59)return null;
    var pm=/shaam|sham|शाम|raat|रात|dopahar|दोपहर|\bpm\b/.test(s),am=/subah|सुबह|\bam\b/.test(s);
    if(pm&&hh<12)hh+=12;
    if(am&&hh===12)hh=0;
    if(hh===24)hh=0;
    return{h:hh,m:mm};
  }
  async function runAlarm(raw){
    add(raw.trim(),true);
    var a=parseAlarm(raw);
    if(!a)return say('Veer, alarm kitne baje ka lagana hai?');
    if(!(N&&N.setAlarm))return errSay('al-old','Veer, ye naya kaam hai, naya APK banana padega.');
    try{
      await N.setAlarm({hour:a.h,minute:a.m,message:'Khushi alarm'});
      var h12=a.h%12===0?12:a.h%12,ap=a.h<12?'subah':(a.h<16?'dopahar':(a.h<20?'shaam':'raat'));
      var mn=a.m<10?'0'+a.m:''+a.m;
      return say('Veer, '+ap+' '+h12+':'+mn+' ka alarm laga diya.');
    }catch(e){return errSay('al','Veer, alarm nahi lag paya: '+((e&&e.message)||e))}
  }

  // ---------- 7) settings ----------
  var SET=[
    [/wi-?fi|वाई-?फाई|वाईफाई|वाई फाई/,'wifi','Wi-Fi','Wi-Fi'],
    [/bluetooth|ब्लूटूथ|ब्लू टूथ/,'bluetooth','Bluetooth','Bluetooth'],
    [/airplane|flight mode|एयरप्लेन|हवाई|फ्लाइट/,'airplane','Airplane mode','Airplane mode'],
    [/location|लोकेशन/,'location','Location','Location'],
    [/brightness|ब्राइटनेस|display|डिस्प्ले/,'display','','Display'],
    [/sound|साउंड|आवाज़|आवाज/,'sound','','Sound']
  ];
  async function runSettings(raw,item){
    add(raw.trim(),true);
    if(!(N&&N.settingsDo))return errSay('st-old','Veer, ye naya kaam hai, naya APK banana padega.');
    if(item[2]&&!(await accOn()))return errSay('acc','Veer, ye kaam Accessibility ON hone par hota hai. Bolo "accessibility on karo".');
    try{
      await N.settingsDo({page:item[1],label:item[2]});
      if(!item[2])return say('Veer, '+item[3]+' settings khol di, isme aap khud badal lo.');
      return say('Veer, '+item[3]+' ka switch daba diya (on tha to off, off tha to on).');
    }catch(e){return errSay('st-'+item[1],'Veer, '+item[3]+' me badlav nahi ho paya: '+((e&&e.message)||e))}
  }

  // ---------- 8) phone band ----------
  async function runPower(){
    if(!(N&&N.powerOff))return errSay('po-old','Veer, ye naya kaam hai, naya APK banana padega.');
    if(!(await accOn()))return errSay('acc','Veer, ye kaam Accessibility ON hone par hota hai. Bolo "accessibility on karo".');
    say('Theek hai Veer, phone band kar rahi hu. Chalu aap button se karna.');
    await wait(2500);
    try{await N.powerOff()}
    catch(e){return errSay('po','Veer, phone band nahi ho paya: '+((e&&e.message)||e))}
  }

  // ---------- handle() ke aage hook ----------
  if(typeof handle==='function'){
    var oldHandle=handle;
    handle=function(raw){
      try{
        var t=(raw||'').trim();
        if(t&&(typeof chatOn==='undefined'||chatOn)){
          var s=t.toLowerCase();

          if(pend){
            var p=pend;
            if(YES.test(s)){pend=null;add(t,true);return p.type==='wa'?sendWA(p):(p.type==='call'?doCall(p):runPower())}
            if(NO.test(s)){pend=null;add(t,true);return say('Theek hai Veer, rok diya.')}
            pend=null;
          }

          if(/galti|गलती|error|एरर|dikkat|दिक्कत|problem|प्रॉब्लम/.test(s)&&/kya|क्या|batao|बताओ|bata|बता/.test(s)){
            add(t,true);
            return say(lastErr?lastErr:'Veer, abhi koi galti nahi hui.');
          }

          if(N&&N.askAccess&&/accessibility|एक्सेसिबिलिटी|ऐक्सेसिबिलिटी/.test(s)){
            add(t,true);N.askAccess();
            return say('Ji Veer, settings khol rahi hu. Khushi AI ko dhoondh ke chalu kar do.');
          }

          var sc=saveContact(t);
          if(sc){add(t,true);return say('Theek hai Veer, '+sc+' ka number save kar liya.')}

          var KO=/\sko\s|\sको\s/.test(s);
          if(has(s,WA)&&/(aaya|आया|aayi|आई|aaye|आए|आये|naya|नया|\bnew\b|padho|पढ़ो|padh|पढ़|dekho|देखो|check|sunao|सुनाओ|unread)/.test(s)&&!KO)return readWA(t);
          if(has(s,WA)&&/message|मैसेज|msg|bhejo|भेजो|likho|लिखो|karo|करो/.test(s)&&/\sko\s|\sको\s/.test(s))return askWA(t);
          if(has(s,YT)&&/search|सर्च|chalao|चलाओ|play|लगाओ|lagao|dhundo|ढूंढो|khojo|खोजो|sunao|सुनाओ|dikhao|दिखाओ/.test(s))return runYT(t);
          var TELL=/(bolo|बोलो|bol do|बोल दो|keh do|कह दो|kah do|bata do|बता दो)/.test(s);
          var CALLWORD=/(call|कॉल|काल|dial|डायल)/.test(s)||(/(phone|फोन|फ़ोन|fone)/.test(s)&&/(kar|कर|lagao|लगा|laga)/.test(s)&&!/(band|बंद|off|ऑफ|shut|शट)/.test(s));
          if(KO&&TELL&&!has(s,YT))return askWA(t);
          if(KO&&CALLWORD&&!has(s,WA)&&!has(s,YT))return askCall(t);
          if(/alarm|अलार्म/.test(s)&&/\d/.test(clean(s)))return runAlarm(t);
          if(/(settings|setting|सेटिंग)/.test(s)){
            for(var i=0;i<SET.length;i++){if(SET[i][0].test(s))return runSettings(t,SET[i]);}
          }
          if(/(phone|फ़ोन|फोन|mobile|मोबाइल).*(band|बंद|off|ऑफ|shut ?down|शट ?डाउन|switch off|स्विच ऑफ)|power ?off|पावर ऑफ|shut ?down|शट ?डाउन/.test(s)){
            add(t,true);pend={type:'power'};
            return say('Veer, phone band kar doon? Bolo "haan".');
          }

          var m=parseMath(t);
          if(m)return runMath(t,m);
        }
      }catch(e){}
      return oldHandle(raw);
    };
  }
})();

// ===== v2.9.1: app khulte hi zaroori permission pages seedhe khol do =====
// Ek ek karke: app Notifications, Accessibility, Notification access (WhatsApp padhna), Do Not Disturb.
// Jo pehle se ON hai use chhod deti hai. Har page din me sirf ek baar kholti hai.
(function(){
  var N=(typeof NAT!=='undefined')?NAT:null;
  if(!N||!N.askAccess||!N.calcEnabled)return; // sirf Android app me
  var running=false;
  function wait(ms){return new Promise(function(r){setTimeout(r,ms)})}
  function day(){return new Date().toDateString()}
  function doneToday(k){try{return localStorage.getItem(k)===day()}catch(e){return false}}
  function mark(k){try{localStorage.setItem(k,day())}catch(e){}}
  function away(){return new Promise(function(res){
    var gone=document.visibilityState==='hidden',done=false,to;
    function fin(){if(done)return;done=true;document.removeEventListener('visibilitychange',h);clearTimeout(to);setTimeout(res,1200)}
    function h(){if(document.visibilityState==='hidden')gone=true;else if(gone)fin()}
    document.addEventListener('visibilitychange',h);
    to=setTimeout(function(){if(!gone)fin()},10000);
  })}
  var STEPS=[
    {k:'k_su_notif',need:'appNotifOn',ask:'askAppNotif',chk:function(){return N.appNotifOn().then(function(r){return r.on})},
     msg:'Veer, Khushi AI ki Notifications band hain. Abhi us page par le chalti hu, wahan ON kar do.'},
    {k:'k_su_acc',need:'calcEnabled',ask:'askAccess',chk:function(){return N.calcEnabled().then(function(r){return r.on})},
     msg:'Veer, Accessibility me Khushi AI ko ON karo, tabhi YouTube, WhatsApp aur settings wale kaam honge. Abhi page khol rahi hu.'},
    {k:'k_su_wa',need:'waInbox',ask:'notifAccessAsk',chk:function(){return N.waInbox().then(function(r){return r.access})},
     msg:'Veer, Notification access me Khushi AI ko ON karo, tabhi WhatsApp ke message padh paungi. Abhi page khol rahi hu.'},
    {k:'k_su_dnd',need:'dndStatus',ask:'dndAskAccess',chk:function(){return N.dndStatus().then(function(r){return r.access})},
     msg:'Veer, Do Not Disturb access me Khushi AI ko ON karo, tabhi raat ko phone apne aap silent hoga. Abhi page khol rahi hu.'}
  ];
  async function run(){
    if(running)return;running=true;
    try{
      for(var i=0;i<STEPS.length;i++){
        var S=STEPS[i];
        try{
          if(!N[S.need]||!N[S.ask])continue;
          if(doneToday(S.k))continue;
          if(await S.chk())continue;
          mark(S.k);
          try{say(S.msg)}catch(e){}
          await wait(5500);
          var back=away();
          await N[S.ask]();
          await back;
        }catch(e){}
      }
    }finally{running=false}
  }
  if(typeof enterApp==='function'){
    var oldEnter=enterApp;
    enterApp=function(){
      var r=oldEnter.apply(this,arguments);
      setTimeout(run,9000);
      return r;
    };
  }
})();

// ===== v2.9.2: bubble chalu ho to app peeche jaane par bhi "Khushi" sunna =====
(function(){
  var N=(typeof NAT!=='undefined')?NAT:null;
  if(!N||!N.addListener)return;
  window.BG=false;
  // BG me app ka apna sunna band (native service sun rahi hai)
  var l0=listen;
  listen=function(){if(window.BG)return;return l0.apply(this,arguments)};
  // minimize ke baad BG chalu (jab bubble sach me ban sake)
  var g0=goMinimize;
  goMinimize=async function(){
    var r=await g0();
    try{if(r&&(await N.canOverlay()).granted)window.BG=true}catch(e){}
    return r;
  };
  // app wapas saamne aate hi BG band, apna sunna phir chalu
  document.addEventListener('visibilitychange',function(){
    if(!document.hidden&&window.BG){window.BG=false;setTimeout(function(){try{listen()}catch(e){}},600)}
  });
  // native se suna hua text: sirf naam bolne par (ya 25 sec ki baatcheet me) jawab
  N.addListener('bgHeard',function(e){
    try{
      var x=((e&&e.text)||'').trim();
      if(!x||!window.BG)return;
      if(typeof WK==='function'&&!WK().test(x)&&Date.now()>=awakeUntil)return;
      gate(x);
    }catch(err){}
  });
})();
