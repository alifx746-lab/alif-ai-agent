# Hey Boys

## Push to GitHub
1. Unzip, and create an empty repository on github.com.
2. In the `HeyBoys` folder:

       git init -b main
       git add .
       git commit -m "Initial commit"
       git remote add origin https://github.com/YOUR_USER/HeyBoys.git
       git push -u origin main

3. Actions tab > Build debug APK > download `heyboys-debug-apk`, unzip and install.

Use git rather than web drag-and-drop, which can skip the hidden `.github` folder.

## Phone setup
1. Add a Gemini API key (from Google AI Studio).
2. Allow microphone, floating logo, brightness and exact alarms.
3. Turn on Hey Boys under Accessibility. Android 13+ may block this for sideloaded apps:
   App info > menu > Allow restricted settings.
4. Tap Start listening. Say "Hey Boys, open YouTube" or "হে বয়েজ, ইউটিউব খোলো" (select বাংলা first).

## Limits
- Wake word uses Android's speech recognizer in a loop: it uses battery, may beep, may send audio
  to the speech provider and can miss words. For production use an on-device engine (e.g. Porcupine).
- Android does not let apps silently toggle Wi-Fi/Bluetooth; the settings screen opens instead.
- Listening must be started again after a reboot (Android microphone restriction).
- Scheduled app actions need an unlocked screen and the overlay permission.
- AI commands send the command, installed app names and your app rules to Google.
- Per-app rules guide the AI; only the connect and automation switches are enforced in code.
- The API key is stored in app-private storage. Do not distribute this as-is with a shared key.
- Debug APKs from different CI runs have different signatures: uninstall before installing a new one.