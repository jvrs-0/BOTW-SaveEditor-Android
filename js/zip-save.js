/* Buka & simpan ekspor save berbentuk ZIP, plus backup file asli (Android) */
(function(){
function b64(u){var t='';for(var i=0;i<u.length;i+=32768)t+=String.fromCharCode.apply(null,u.subarray(i,i+32768));return btoa(t);}
function backup(name,buf){if(window.AndroidSave&&AndroidSave.backup)AndroidSave.backup(name,b64(new Uint8Array(buf)));}
function open(zip,zipName,path){
	zip.file(path).async('uint8array').then(function(bytes){
		tempFile=new MarcFile(new File([bytes],'game_data.sav'),function(){
			tempFile.save=function(){
				zip.file(path,this._u8array,{createFolders:false});
				zip.generateAsync({type:'uint8array',compression:'DEFLATE'}).then(function(out){
					var name=zipName.replace(/\.zip$/i,'')+'-edit.zip';
					if(window.AndroidSave)AndroidSave.save(name,b64(out));
					else saveAs(new Blob([out],{type:'application/zip'}),name);
				});
			};
			_tempFileLoadFunction();
		});
	});
}
document.addEventListener('change',function(e){
	var input=e.target;
	if(input.id!=='file-load'||!input.files.length)return;
	var file=input.files[0];
	file.arrayBuffer().then(function(buf){
		backup(file.name,buf);
	});
	if(!/\.zip$/i.test(file.name))return;
	e.stopImmediatePropagation();
	JSZip.loadAsync(file).then(function(zip){
		var list=Object.keys(zip.files).filter(function(p){return /(^|\/)game_data\.sav$/i.test(p)&&p.indexOf('__MACOSX')<0;}).sort();
		input.value='';
		if(!list.length)return MarcDialogs.alert('Tidak ada game_data.sav di dalam ZIP ini');
		if(list.length===1)return open(zip,file.name,list[0]);
		var box=document.createElement('div');
		box.style.cssText='position:fixed;inset:0;z-index:9000;background:#111;color:#eee;overflow:auto;padding:48px 16px';
		box.innerHTML='<p>Pilih slot save:</p>';
		list.concat([null]).forEach(function(p){
			var b=document.createElement('button');
			b.textContent=p||'Batal';
			b.style.cssText='display:block;width:100%;margin:8px 0;padding:14px';
			b.onclick=function(){box.remove();if(p)open(zip,file.name,p);};
			box.appendChild(b);
		});
		document.body.appendChild(box);
	}).catch(function(){input.value='';MarcDialogs.alert('ZIP tidak bisa dibuka');});
},true);
})();
