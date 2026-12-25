(function(){
  var last=0;
  function report(){
    var d=document.documentElement;
    var max=d.scrollHeight-window.innerHeight;
    var p=max>8?Math.min(1,Math.max(0,window.scrollY/max)):0;
    if(window.Android&&Android.onScroll)Android.onScroll(Math.round(p*1000));
  }
  window.addEventListener('scroll',function(){
    var n=Date.now();
    if(n-last>180){last=n;report();}
  },{passive:true});
  window.__apply=function(fs,night){
    document.documentElement.style.setProperty('--fs',fs+'px');
    document.documentElement.style.backgroundColor=night?'#14161a':'#f6efdf';
    document.body.classList.toggle('night',!!night);
  };
  window.__goto=function(p){
    var d=document.documentElement;
    var max=d.scrollHeight-window.innerHeight;
    window.scrollTo(0,Math.round(max*p/1000));
  };
})();
