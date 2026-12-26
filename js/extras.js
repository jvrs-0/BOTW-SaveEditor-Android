/* Preset, edit massal, dan pulihkan backup */
(function(){
var ARROW=/Arrow(_A)?$/, MASTER=/^Weapon_Sword_07\d$/;
function $(id){return document.getElementById(id);}
function indo(){return !!document.querySelector('#lang-switch [data-lang=id][aria-pressed=true]');}
function tr(id,en){return indo()?id:en;}
function el(tag,text,cls){var e=document.createElement(tag);if(text)e.textContent=text;if(cls)e.className=cls;return e;}
function btn(text,fn){var b=el('button',text);b.type='button';b.onclick=fn;return b;}
function set(id,v){var e=$('number-'+id)||$('select-'+id);if(e)e.value=v;}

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
	presets.forEach(function(p){card.appendChild(btn(tr(p[0],p[1]),function(){p[2]();done();}));});
	$('tab-home').prepend(card);
	['weapons','bows','shields','materials'].forEach(function(t){$('tab-'+t).insertBefore(bulk(t),$('container-'+t));});
	if(window.AndroidSave&&AndroidSave.listBackups){
		var b=btn(tr('Pulihkan backup','Restore backup'),restoreList);b.className='restore-open';
		document.body.insertBefore(b,$('credit'));
	}
}
window.addEventListener('load',render);
$('lang-switch').addEventListener('click',function(){setTimeout(render,0);});
})();
