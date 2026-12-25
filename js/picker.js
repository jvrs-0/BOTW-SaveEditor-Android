/* Panel pilih barang: cari + urut A-Z, hanya kategori tab aktif */
(function(){
var css='#picker{position:fixed;inset:0;z-index:8000;display:flex;flex-direction:column;background:var(--bg);padding:env(safe-area-inset-top,0) 0 env(safe-area-inset-bottom,0)}'+
'#picker header{display:flex;gap:8px;padding:12px;border-bottom:1px solid var(--line)}#picker header input{flex:1}#picker header button{flex:none}'+
'#picker ul{list-style:none;margin:0;padding:0 12px 12px;overflow:auto;flex:1;width:100%;max-width:760px;align-self:center}'+
'#picker li button{display:flex;align-items:center;gap:12px;width:100%;text-align:left;border:0;border-bottom:1px solid var(--line);border-radius:0;background:none;padding:8px 4px;min-height:60px}'+
'#picker li img{width:44px;height:44px;object-fit:contain;flex:none}#picker li small{display:block;color:var(--mut);font-size:11px}#picker li [aria-current]{color:var(--a);font-weight:700}#picker p{color:var(--mut);text-align:center}';
var style=document.createElement('style');style.textContent=css;document.head.appendChild(style);

function norm(s){return s.toLowerCase().replace(/[’'"]/g,'').trim();}
function el(tag,text){var e=document.createElement(tag);if(text)e.textContent=text;return e;}

SavegameEditor.editItem=function(i){
	var group=this.selectItem.categories[currentTab];
	if(!group||document.getElementById('picker'))return;
	var id=this._loadItemName(i);
	var indo=!!document.querySelector('#lang-switch [data-lang=id][aria-pressed=true]');
	var items=[].map.call(group.children,function(o){return {id:o.value,name:o.textContent};})
		.sort(function(a,b){return a.name.localeCompare(b.name,'en',{numeric:true})||a.id.localeCompare(b.id);});
	var count={};items.forEach(function(x){count[x.name]=(count[x.name]||0)+1;});

	var box=el('div'),head=el('header'),search=el('input'),close=el('button',indo?'Tutup':'Close'),list=el('ul'),empty=el('p',indo?'Barang tidak ditemukan.':'No items found.');
	box.id='picker';search.type='text';search.placeholder=indo?'Cari nama barang':'Search item name';
	head.append(search,close);
	var observer=new IntersectionObserver(function(entries){
		entries.forEach(function(en){
			if(!en.isIntersecting)return;
			observer.unobserve(en.target);
			try{var src=BOTW_Icons._getItemIcon(en.target.dataset.id);if(src)en.target.src=src;}catch(e){}
		});
	},{root:list});

	function done(){observer.disconnect();box.remove();}
	var current=null;
	items.forEach(function(x){
		var li=el('li'),b=el('button'),img=el('img'),label=el('span',x.name);
		img.alt='';img.src=BOTW_Icons.getBlankIcon();img.dataset.id=x.id;
		if(count[x.name]>1)label.appendChild(el('small',x.id));
		if(x.id===id){b.setAttribute('aria-current','true');current=li;}
		b.type='button';b.append(img,label);
		b.onclick=function(){
			done();
			if(x.id===id)return;
			SavegameEditor.selectItem.value=x.id;
			SavegameEditor.editItem2(i,x.id);
			var dye=document.getElementById('select-item'+i);
			if(dye)BOTW_Icons.setIcon(document.getElementById('icon'+i),x.id,parseInt(dye.value));
		};
		li.dataset.key=norm(x.name+' '+x.id);
		li.appendChild(b);list.appendChild(li);observer.observe(img);
	});
	empty.hidden=true;list.appendChild(empty);
	search.oninput=function(){
		var words=norm(search.value).split(/\s+/),found=0;
		[].forEach.call(list.querySelectorAll('li'),function(li){
			var ok=words.every(function(w){return li.dataset.key.indexOf(w)>=0;});
			li.hidden=!ok;if(ok)found++;
		});
		empty.hidden=found>0;list.scrollTop=0;
	};
	close.onclick=done;
	box.append(head,list);document.body.appendChild(box);
	if(current)current.scrollIntoView({block:'center'});
};
})();
