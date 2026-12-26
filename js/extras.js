/* Preset, edit massal, dan pulihkan backup */
(function(){
var ARROW=/Arrow(_A)?$/, MASTER=/^Weapon_Sword_07\d$/;
function $(id){return document.getElementById(id);}
function indo(){return !!document.querySelector('#lang-switch [data-lang=id][aria-pressed=true]');}
function tr(id,en){return indo()?id:en;}
function el(tag,text,cls){var e=document.createElement(tag);if(text)e.textContent=text;if(cls)e.className=cls;return e;}
function btn(text,fn){var b=el('button',text);b.type='button';b.onclick=fn;return b;}
var changed=null,undoLog=null,base=null;
function set(id,v){
	var e=$('number-'+id)||$('select-'+id);if(!e)return;
	var old=e.value;e.value=v;
	if(changed&&e.value!==old)changed.push([e.id,old]);
}
function count(){var i=0;while($('number-item'+i)||$('select-item'+i))i++;return i;}

function ask(title,lines,yes,fn){
	var box=el('div',null,'overlay');box.id='ask';
	box.appendChild(el('h3',title));
	lines.forEach(function(t){box.appendChild(el('p',t));});
	box.appendChild(btn(yes,function(){box.remove();fn();}));
	box.appendChild(btn(tr('Batal','Cancel'),function(){box.remove();}));
	document.body.appendChild(box);
}

/* tambahkan versi dasar tiap pakaian yang belum dimiliki */
function allArmor(){
	var items=BOTW_Data.Translations.filter(function(t){return t.id==='clothes';})[0].items;
	function baseName(n){return n.replace(/\s*★+/,'');}
	var owned={};each(function(i,id,c){if(c==='clothes'&&items[id])owned[baseName(items[id])]=true;});
	var n=count();
	Object.keys(items).forEach(function(id){
		var name=items[id];
		if(/[★?]|Divine Helm/.test(name)||owned[name]||n>=SavegameEditor.Constants.MAX_ITEMS)return;
		SavegameEditor._writeItemName(n,id);
		tempFile.writeU32(SavegameEditor._getItemQuantityOffset(n),BOTW_Data.DYE_COLORS[0].value);
		$('container-clothes').appendChild(SavegameEditor._createItemRow(n,'clothes'));
		owned[name]=true;n++;
	});
	BOTW_Icons.startLoadingIcons();
}

function run(fn){
	var before=count();changed=[];
	fn();
	undoLog={fields:changed,from:before,to:count()};changed=null;
	$('undo-preset').disabled=false;
}
function undo(){
	if(!undoLog)return;
	undoLog.fields.forEach(function(f){if($(f[0]))$(f[0]).value=f[1];});
	/* hapus item tambahan hanya jika masih berada di urutan terakhir */
	if(count()===undoLog.to){
		for(var i=undoLog.to-1;i>=undoLog.from;i--){
			var row=($('number-item'+i)||$('select-item'+i)).parentElement.parentElement;
			SavegameEditor._writeItemName(i,'');
			tempFile.writeU32(SavegameEditor._getItemQuantityOffset(i),0);
			row.remove();
		}
	}
	undoLog=null;$('undo-preset').disabled=true;
}

/* ringkasan perubahan */
function fields(){
	var out={};
	[].forEach.call($('the-editor').querySelectorAll('input[id],select[id]'),function(e){
		if(e.disabled||e.closest('#tab-master,.bulk,.presets'))return;
		out[e.id]=e.type==='checkbox'?String(e.checked):e.value;
	});
	return out;
}
function show(id,v){
	var e=$(id);
	if(e.tagName==='SELECT'){var o=[].filter.call(e.options,function(o){return o.value===v;})[0];if(o)return o.textContent;}
	if(e.type==='checkbox')return v==='true'?tr('ya','yes'):tr('tidak','no');
	return v;
}
function label(id){
	var m=id.match(/item(\d+)$/);
	if(m)return SavegameEditor._getItemTranslation(SavegameEditor._loadItemName(+m[1]))+' #'+m[1];
	var l=document.querySelector('label[for="'+id+'"]');
	return l?l.textContent:id.replace(/^(number|select|float|input|checkbox)-/,'');
}
function summary(){
	var now=fields(),lines=[];
	Object.keys(now).forEach(function(id){
		if(id in base.fields&&base.fields[id]!==now[id])lines.push(label(id)+': '+show(id,base.fields[id])+' → '+show(id,now[id]));
	});
	var added=count()-base.items;
	if(added>0)lines.push(tr('Item ditambahkan: ','Items added: ')+added);
	var a=tempFile._u8array;
	if(a.some(function(v,i){return v!==base.bytes[i];}))lines.push(tr('Ada perubahan data lain (item, korok, lokasi, peta, atau editor master).','Other data changed (items, koroks, locations, map, or master editor).'));
	return lines;
}

/* jalankan fn untuk tiap item yang sedang dimuat */
function each(fn){
	for(var i=0;$('number-item'+i)||$('select-item'+i);i++){
		var id=SavegameEditor._loadItemName(i);
		fn(i,id,SavegameEditor._getItemCategory(id));
	}
}
function isGear(id,cat){return (cat==='weapons'||cat==='bows'||cat==='shields')&&!ARROW.test(id)&&!MASTER.test(id);}

var presets=[
	['Rupee & Mon maksimal','Max rupees & mons',function(){set('rupees',999999);set('mons',999999);}],
	['Senjata, busur, perisai awet','Max durability',function(){each(function(i,id,c){if(isGear(id,c))set('item'+i,6553500);});}],
	['Hati & stamina penuh','Max hearts & stamina',function(){set('max-hearts',120);set('max-stamina',1161527296);}],
	['Semua pakaian','All armor',function(){allArmor();}],
	['Bahan & panah 999','Materials & arrows 999',function(){each(function(i,id,c){if(c==='materials'||ARROW.test(id))set('item'+i,999);});}]
];
function done(){MarcDialogs.alert(tr('Sudah diubah. Tekan Simpan perubahan untuk menulisnya ke file.','Done. Press Save changes to write it to the file.'));}

/* edit massal per tab */
function bulk(tab){
	var box=el('section',null,'card bulk'),gear=tab!=='materials';
	var num=el('input');num.type='number';num.min=0;num.max=gear?6553500:999;
	num.placeholder=gear?tr('Durability (x100)','Durability (x100)'):tr('Jumlah','Quantity');
	box.append(el('h3',tr('Ubah semua','Change all')),num,btn(tr('Terapkan ke semua','Apply to all'),function(){
		if(num.value==='')return;
		var v=Math.max(0,Math.min(+num.max,Math.floor(+num.value)));
		each(function(i,id,c){if(c===tab&&(!gear||isGear(id,c)))set('item'+i,v);});
		done();
	}));
	if(gear){
		var mod=el('select'),val=el('input');val.type='number';val.min=0;val.placeholder=tr('Nilai modifier','Modifier value');
		BOTW_Data.MODIFIERS.forEach(function(m){var o=el('option',m.name);o.value=m.value;mod.appendChild(o);});
		box.append(mod,val,btn(tr('Terapkan modifier','Apply modifier'),function(){
			var v=Math.max(0,Math.min(0xffffffff,Math.floor(+val.value)));
			for(var i=0;$('select-modifier-'+tab+'-'+i);i++){set('modifier-'+tab+'-'+i,mod.value);set('modifier-'+tab+'-value-'+i,v);}
			done();
		}));
	}
	return box;
}

function restoreList(){
	var list=JSON.parse(AndroidSave.listBackups());
	var box=el('div',null,'overlay');box.id='restore';
	box.appendChild(el('p',list.length?tr('Pilih backup, lalu pilih tempat menyimpannya.','Pick a backup, then choose where to save it.'):tr('Belum ada backup.','No backups yet.')));
	list.forEach(function(x){
		box.appendChild(btn(new Date(x.time).toLocaleString()+' — '+x.name,function(){box.remove();AndroidSave.restore(x.file);}));
	});
	box.appendChild(btn(tr('Tutup','Close'),function(){box.remove();}));
	document.body.appendChild(box);
}

function render(){
	[].forEach.call(document.querySelectorAll('.presets,.bulk,.restore-open'),function(e){e.remove();});
	var card=el('section',null,'card presets');
	card.appendChild(el('h3',tr('Preset sekali tekan','One-tap presets')));
	presets.forEach(function(p){card.appendChild(btn(tr(p[0],p[1]),function(){
		ask(tr(p[0],p[1])+'?',[],tr('Terapkan','Apply'),function(){run(p[2]);done();});
	}));});
	var u=btn(tr('Urungkan preset terakhir','Undo last preset'),undo);u.id='undo-preset';u.disabled=!undoLog;card.appendChild(u);
	$('tab-home').prepend(card);
	['weapons','bows','shields','materials'].forEach(function(t){$('tab-'+t).insertBefore(bulk(t),$('container-'+t));});
	if(window.AndroidSave&&AndroidSave.listBackups){
		var b=btn(tr('Pulihkan backup','Restore backup'),restoreList);b.className='restore-open';
		document.body.insertBefore(b,$('credit'));
	}
}
var load=SavegameEditor.load;
SavegameEditor.load=function(){
	var r=load.apply(this,arguments);
	undoLog=null;if($('undo-preset'))$('undo-preset').disabled=true;
	base={fields:fields(),items:count(),bytes:new Uint8Array(tempFile._u8array)};
	return r;
};
var saveNow=window.saveChanges;
window.saveChanges=function(){
	if(!base)return saveNow();
	var lines=summary();
	if(lines.length>40)lines=lines.slice(0,40).concat(tr('…dan lainnya: ','…and more: ')+(lines.length-40));
	ask(tr('Simpan perubahan ini?','Save these changes?'),lines.length?lines:[tr('Tidak ada perubahan.','No changes.')],tr('Simpan','Save'),saveNow);
};
window.addEventListener('load',render);
$('lang-switch').addEventListener('click',function(){setTimeout(render,0);});
})();
