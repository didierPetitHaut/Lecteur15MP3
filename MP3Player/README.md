# Lecteur MP3 (Android 14)

Au lancement : liste de tous les MP3 (mémoire interne + carte SD).
- ▶ Lecture aléatoire (continue, en arrière-plan, notification avec bouton Suivant)
- ⏭ Titre suivant
- 📁 Choisir un répertoire : nouvelle liste = ce dossier + sous-dossiers
- 🔎 Recherche en ligne (API YouTube Data) + lecture dans le lecteur intégré officiel. Mettre la clé dans app/src/main/res/values/secrets.xml

## Installation automatique
1. Téléphone : Options développeur > Débogage USB, relié en USB.
2. PC avec JDK 17 + Android SDK (ANDROID_HOME) + adb : lancer `./install.sh` (ou `install.bat`).

Sans PC configuré : poussez le dossier sur GitHub, l'action « Build APK » produit l'APK à installer.

Au premier lancement, autorisez « Accès à tous les fichiers » et les notifications.
