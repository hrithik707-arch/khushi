// Android WebView me webkitSpeechRecognition nahi hota. Ye shim usse Capacitor plugin se jod deta hai.
(function(){
  var C=window.Capacitor;
  if(!C||!C.isNativePlatform||!C.isNativePlatform())return;
  var SR=C.Plugins&&C.Plugins.SpeechRecognition;
  if(!SR)return;
  function Rec(){this.lang='hi-IN';this.continuous=false;this.interimResults=false;this.maxAlternatives=1;this._h=null}
  Rec.prototype.start=function(){
    var s=this;
    SR.requestPermissions().then(function(p){
      if(p.speechRecognition!=='granted'){s.onerror&&s.onerror({error:'not-allowed'});s.onend&&s.onend();return}
      s.onstart&&s.onstart();
      return SR.start({language:s.lang,maxResults:1,partialResults:false,popup:false}).then(function(r){
        var t=(r&&r.matches&&r.matches[0])||'';
        if(t){var a=[{transcript:t,confidence:1}];s.onresult&&s.onresult({results:[a]})}
        s.onend&&s.onend();
      });
    }).catch(function(){s.onerror&&s.onerror({error:'aborted'});s.onend&&s.onend()});
  };
  Rec.prototype.stop=Rec.prototype.abort=function(){try{SR.stop()}catch(e){}};
  window.SpeechRecognition=window.webkitSpeechRecognition=Rec;
})();
