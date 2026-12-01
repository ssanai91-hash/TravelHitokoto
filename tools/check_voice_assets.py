#!/usr/bin/env python3
"""Build gate: every reachable phrase must have its fixed male audio asset."""
import base64,hashlib,os,pathlib,subprocess
root=pathlib.Path(__file__).resolve().parents[1]
out=root/'build/voice-export';out.mkdir(parents=True,exist_ok=True)
# Pure-Java sources only (no Android/AndroidX/ML Kit/JNA), so this runs without the Android SDK.
sources=[str(f) for f in sorted((root/'app/src/main/java/kr/travel/hitokoto').glob('*.java'))
         if not any(line.startswith(('import android','import androidx','import com.google','import com.sun.jna')) for line in f.read_text(encoding='utf-8').splitlines())]
subprocess.run(['javac','-encoding','UTF-8','--release','11','-d',str(out),*sources,str(root/'tools/ExportVoice.java')],check=True)
corpus=subprocess.check_output(['java','-cp',str(out),'kr.travel.hitokoto.ExportVoice'],text=True)
missing=[];count=0
for line in corpus.splitlines():
    text=base64.b64decode(line);key=hashlib.sha256(text).hexdigest();file=root/'app/src/main/assets/voice/male'/(key+'.ogg');count+=1
    if not file.is_file() or file.stat().st_size<100:missing.append(text.decode())
if missing:raise SystemExit(f'Missing fixed male audio for {len(missing)} phrases. Regenerate with tools/generate_male_voice.py. First: {missing[0]}')
print(f'Bundled male audio: {count} / {count} phrases')
