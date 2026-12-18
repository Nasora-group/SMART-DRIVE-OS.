SMART DRIVE OS 1.2 – BASE INSTALLABLE ANDROID

Configuration visée : autoradio Android 8.0 (API 26), écran 1024x600 paysage.
Application native Kotlin. Cette archive contient le projet source, pas encore l'APK.

POUR OBTENIR L'APK SANS PC :
1. Créez un dépôt GitHub (gratuit) et importez le contenu de cette archive.
2. Ouvrez l'onglet Actions du dépôt.
3. Lancez "Build SMART DRIVE OS APK" avec Run workflow.
4. À la fin, ouvrez le résultat du workflow et téléchargez l'artefact
   SMART-DRIVE-OS-APK. Décompressez-le : app-debug.apk est le fichier à installer.
5. Transférez l'APK sur l'autoradio (clé USB ou téléchargement navigateur), ouvrez-le
   et autorisez l'installation depuis cette source si Android le demande.

IMPORTANT
- L'installation et le démarrage automatique dépendent du firmware de l'autoradio.
- Le lancement après démarrage peut être bloqué par Android ou le fabricant.
- Les boutons ouvrent les applications si elles sont installées.
- La caméra de recul reste volontairement laissée au système d'origine :
  ce projet ne se connecte pas au flux vidéo et ne doit pas remplacer son déclenchement.
- L'assistant vocal utilise la reconnaissance vocale Android et peut nécessiter Internet
  ou les services Google.
- Cette version est une première application de base. Tester à l'arrêt avant usage.
- Ne manipulez pas l'écran en conduisant.

MISE À JOUR : le wrapper Gradle (gradlew) est maintenant inclus ; le workflow GitHub
Actions peut donc compiler l'APK directement après l'import du dépôt.
