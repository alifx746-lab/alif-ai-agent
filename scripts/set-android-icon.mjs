import { mkdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';

const res = 'android/app/src/main/res';
await mkdir(join(res, 'drawable'), { recursive: true });
await mkdir(join(res, 'values'), { recursive: true });
await mkdir(join(res, 'mipmap-anydpi-v26'), { recursive: true });

const foreground = `<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="512" android:viewportHeight="512">
  <path android:fillColor="#07133D" android:pathData="M0,0h512v512h-512z"/>
  <path android:strokeColor="#F13CFF" android:strokeWidth="58" android:strokeLineCap="round" android:strokeLineJoin="round" android:fillColor="@android:color/transparent" android:pathData="M145,365 L145,145 L256,256"/>
  <path android:strokeColor="#00DFFF" android:strokeWidth="58" android:strokeLineCap="round" android:strokeLineJoin="round" android:fillColor="@android:color/transparent" android:pathData="M256,256 L367,367 L367,145"/>
  <path android:fillColor="#FFFFFF" android:pathData="M225,218 L317,272 L225,326 Z"/>
  <path android:strokeColor="#6B49FF" android:strokeWidth="22" android:strokeLineCap="round" android:fillColor="@android:color/transparent" android:pathData="M78,345 C145,455 354,420 432,264"/>
  <path android:fillColor="#00DFFF" android:pathData="M350,75h31v31h-31z"/>
  <path android:fillColor="#A735FF" android:pathData="M103,94h19v19h-19z"/>
</vector>`;
const adaptive = (round = false) => `<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@color/nexora_icon_background"/>
  <foreground android:drawable="@drawable/nexora_launcher_foreground"/>
</adaptive-icon>`;
await writeFile(join(res, 'drawable/nexora_launcher_foreground.xml'), foreground);
await writeFile(join(res, 'values/nexora_icon_colors.xml'), '<resources><color name="nexora_icon_background">#07133D</color></resources>');
await writeFile(join(res, 'mipmap-anydpi-v26/ic_launcher.xml'), adaptive());
await writeFile(join(res, 'mipmap-anydpi-v26/ic_launcher_round.xml'), adaptive(true));
console.log('NEXORA YEA adaptive launcher icons installed.');
