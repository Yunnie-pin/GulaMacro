// Usage: node branding/svg-to-vector.js branding/gula-white.svg app/src/main/res/drawable
const fs=require('fs');
const [,,src,outDir]=process.argv;
const svg=fs.readFileSync(src,'utf8');
const re=/<path\s+d="([^"]+)"\s+fill="([^"]+)"\s+transform="translate\(([^,]+),([^)]+)\)"\s*\/>/g;
let m, paths=[];
while((m=re.exec(svg))) paths.push({d:m[1].trim(),tx:+m[3],ty:+m[4]});
console.log('paths',paths.length);
const groups=(color)=>paths.map(p=>`        <group android:translateX="${p.tx}" android:translateY="${p.ty}">
            <path android:fillColor="${color}" android:pathData="${p.d}" />
        </group>`).join('\n');
const hdr=`<?xml version="1.0" encoding="utf-8"?>
<!-- Generated from branding/gula-white.svg. Do not edit by hand; regenerate instead. -->
`;
// plain logo (white, tintable)
fs.writeFileSync(outDir+'/ic_gula_logo.xml', hdr+`<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="96dp" android:height="96dp"
    android:viewportWidth="500" android:viewportHeight="500">
    <group>
${groups('#FFFFFFFF')}
    </group>
</vector>
`);
// adaptive foreground: 108dp canvas, logo scaled into 66dp safe zone
fs.writeFileSync(outDir+'/ic_launcher_foreground.xml', hdr+`<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="500" android:viewportHeight="500">
    <group android:pivotX="250" android:pivotY="250" android:scaleX="0.78" android:scaleY="0.78">
${groups('#FFFFFFFF')}
    </group>
</vector>
`);
