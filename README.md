# Khushi AI - Android (Capacitor) v2.9.2

Pehli baar:   `./setup.sh`   (Git Bash)  ->  Android Studio khulega: Build > Build APK(s)
Pehle se android folder hai:   `./apply.sh`  ->  phir Build > Build APK(s)

Phone: Settings > Accessibility > Installed apps > Khushi AI > ON
(grey ho to: Settings > Apps > Khushi AI > teen dot > "Allow restricted settings")

## v2.9.2 me naya
- BUBBLE ke time PEECHE BHI SUNNA: minimize karke bubble aane par app ka sunna BubbleService (mic wali foreground service) sambhal leti hai. "Khushi" bolne par jawab phone ki apni awaaz me aata hai. App wapas kholte hi bubble band aur andar wala sunna phir chalu.
- Vivo/Samsung: Settings > Apps > Khushi AI > Battery > Unrestricted. Vivo me Autostart bhi ON.
- Dhyan: bubble dikhte waqt mic ON rehta hai (hara nishaan, thodi zyada battery). Call jaise dusre app ke mic lene par sunna ruk jaata hai.
- Permission pages: jo cheez band ho uske liye Khushi page kholne se pehle pehle se hi bolti hai ("Veer, ... ON karo"), isme badlav nahi.

## v2.9.1 me naya
- GALTI THEEK: index.html me do function ka naam ek hi (pick) tha, isse app ki main script beech me ruk jaati thi aur zyadatar button kaam nahi karte the. Ab sab button chalte hain.
- ZOOM: do ungli se pinch karke poora interface bada-chhota, bada karke ungli se khinch kar left/right/up/down. App phone ki full screen me chalti hai.
- LOCATION permission bhi app khulte hi maangti hai (camera, mic, contacts, phone call, notification pehle se).
- App khulte hi (9 sec baad) zaroori pages seedhe khulte hain, ek ek karke, jo ON nahi hai wahi: app ki Notifications, Accessibility, Notification access (WhatsApp padhna), Do Not Disturb. Har page din me ek hi baar. Wahan bas Allow/ON dabao, wapas aate hi agla page.
- Purana Khushi AI (version 1.0) phone se uninstall karke ye naya APK lagao.

## v2.9.0 me naya
- CALL: "khushi Rohit ko call karo" -> naam phone ke contacts me (ya Khushi ki saved list me) dhoondhti hai, "laga doon?" puchti hai, "haan" par call lagati hai. Call me baat aapko khud karni hai.
- WHATSAPP MESSAGE: "khushi whatsapp me Rohit ko message karo ki aaj nahi aa paunga" ya "khushi Rohit ko bolo ki ..." ya "Rohit ko phone karo aur bolo ki ..." -> hamesha pehle puchti hai, "bhej do" par bhejti hai.
- Contacts ab phone ki list se bhi milte hain (Hindi naam bhi, jaise "रोहित" = Rohit). Contacts aur Call ki permission ek baar allow karo.
- WHATSAPP PADHNA: "khushi whatsapp me kya message aaya" -> naye message padh ke sunati hai. Ek baar Settings > Notification access me Khushi AI ON karo (app khud page kholti hai).

## v2.8.0 me naya
- DO NOT DISTURB: raat 10 baje phone poora silent, subah 4 baje (brahma muhurat se pehle) apne aap normal. Ek baar:
  Settings > Do Not Disturb access (ya Notification policy access) > Khushi AI > ON. App khud ye page kholti hai.
  Dhyan: poora silent me subah 4 se pehle ka alarm bhi nahi bajega.
- Subah 4 se 10 ke beech app kholo: pehli 3 baar aaj ki taaza khabar (Google News) + mausam bolegi, uske baad sirf
  "Hello Veer, kaise ho? Aaj ka din kaisa hai?". Ginti roz nayi shuru hoti hai.
- Upar camera button ke bagal me MINIMIZE button (app peeche, bubble home screen par). Teen dot wala bekaar button hata diya.

## v2.7.0 me naya
- API KEYS me ab sirf ek AUTO DETECT box. Koi bhi AI key (free ya paid) dalo, app khud pehchanti hai:
  ChatGPT, Claude, Gemini, Groq, OpenRouter, Grok(xAI), DeepSeek, Mistral, Together, Fireworks, Cerebras, NVIDIA, SambaNova, Perplexity.
  Free key ki limit khatam ho ya model na chale to usi service ka doosra model try hota hai.
  Purani OpenAI / Auto Detect 2 / 3 key apne aap Auto Detect me aa jaati hai.
- World News, India News aur chat wale alag boxes hata diye (khabar ke commands ab AI se jawab dete hain).
- Voice API (Khushi / Venom) jaisa tha waisa hi.
- YouTube: "youtube pe <kuch bhi> search karo" -> pehla video. "sabse naya / latest" bologe to naye video (upload date) me se pehla.
- WhatsApp message (bhej do bologe tabhi bhejti hai), alarm, settings toggle, phone band (haan bologe tabhi),
  galti sirf ek baar bolna ("galti kya thi" pucho), phone ki apni awaaz.

## Dhyan
- YouTube / WhatsApp / Settings / Phone band Accessibility ON hone par hi chalte hain.
- Alag company ke phone me button ke naam alag ho sakte hain; kaam na ho to "galti kya thi" pucho.
- Koi anjaan company ki key tabhi chalegi jab uska server browser/WebView se call hone deta ho.
