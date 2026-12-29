# Bulle

Dicte tes messages en français sans changer de clavier. Bulle ajoute un micro déplaçable au-dessus du clavier Samsung. [TinyASR](https://github.com/dkaraush/tinyasr) transcrit ta voix sur le téléphone, même en mode avion.

**[Télécharger Bulle 0.1.0 pour Android](https://github.com/ThomasToum/bulle/releases/download/v0.1.0/Bulle.apk)** · [Notes de version et sources](https://github.com/ThomasToum/bulle/releases/tag/v0.1.0) · [Licence GPL v3 ou ultérieure](LICENSE)

- **Configuration visée** — Samsung Galaxy sous Android 13 ou plus récent, système ARM 64 bits, clavier Samsung sélectionné.
- **Commandes** — Appuie pour parler, touche le carré rouge pour insérer le texte au curseur, maintiens pour annuler. Fais glisser le bouton pour le déplacer.
- **Confidentialité** — Le modèle français est inclus. Bulle ne demande aucune permission Internet. Le service d’accessibilité peut lire l’écran et écrire dans le champ actif.

> **Version de test.** La transcription française et les règles de filtrage ont été testées sur Mac. L’affichage, l’accès au micro et l’insertion sous One UI restent à vérifier sur un Galaxy. Commence par le champ d’essai intégré.

## Essai sur le téléphone

1. Télécharger et installer [Bulle.apk](https://github.com/ThomasToum/bulle/releases/download/v0.1.0/Bulle.apk) sur le téléphone. Ouvrir Bulle, autoriser le microphone pendant l’utilisation puis ouvrir les paramètres d’accessibilité depuis Bulle.
2. Lire l’avertissement du système avant d’activer Bulle dans Accessibilité → Applications installées. Ce service peut accéder au contenu des fenêtres et écrire dans le champ actif. Ne l’activer que si on accorde cette confiance à l’application. Si Android réserve ce réglage aux applications approuvées, lire [l’aide Android](https://support.google.com/android/answer/12623953?hl=fr). Respecter les restrictions d’un téléphone administré. Les intitulés varient selon One UI.
3. Vérifier que le clavier Samsung est sélectionné. De retour dans Bulle, toucher le champ d’essai, appuyer sur la bulle verte et parler. Appuyer sur le carré rouge pour arrêter. Un appui long annule. Le modèle est décompressé au premier essai. Prévoir environ 100 Mo de stockage disponible pour l’installation et la décompression.
4. Essayer aussi en mode avion. Pour un SMS, placer le curseur dans le message et dicter. Le texte sélectionné sera remplacé comme lors d’une frappe normale. Relire avant d’envoyer. Bulle n’envoie pas le message.
5. Pour masquer le bouton, utiliser l’interrupteur dans Bulle. Pour révoquer les accès, désactiver le service d’accessibilité et l’autorisation Microphone dans Android, ou désinstaller l’application.

Une dictée dure au maximum 60 secondes. L’arrêt automatique est facultatif, désactivé à l’installation et repose sur un seuil de volume pendant deux secondes. Dans un lieu bruyant ou si la voix est faible, préférer l’arrêt manuel.

## Périmètre et accès

- Le service utilise la méthode de saisie d’accessibilité introduite dans Android 13. Il vérifie la méthode sélectionnée dans Android (com.samsung.android.honeyboard ou com.sec.android.inputmethod), la présence d’une fenêtre de clavier d’au moins 80 dp et le focus d’une fenêtre d’application. Le bouton utilise TYPE_ACCESSIBILITY_OVERLAY et ne réclame pas la permission générale de superposition.
- Bulle consulte les métadonnées des fenêtres et de l’éditeur. Pour les espaces, elle demande à l’éditeur la sélection avec au maximum un caractère de chaque côté. Le texte n’est ni journalisé ni copié dans le presse-papiers. Pas d’accès réseau, pas de compte, pas de lecture ou d’envoi de SMS. La voix est traitée en mémoire. Seuls les modèles et les préférences sont stockés par l’application.
- L’application exclut les champs numériques et les mots de passe déclarés à Android. Une application peut mal déclarer ses champs. Éviter la dictée d’informations sensibles. Le clavier et l’application qui reçoit le texte conservent leurs propres réglages.
- Certaines applications ou versions de One UI peuvent masquer les fenêtres, restreindre le microphone, ignorer l’insertion ou ne pas exposer un éditeur Android standard. La prise en charge du mode DeX, des écrans secondaires et des claviers réduits n’est pas garantie.
- Si le bouton manque, essayer d’abord le champ de Bulle avec le clavier Samsung en plein format. Vérifier les deux autorisations et l’interrupteur d’affichage. En cas de silence, vérifier l’accès global au micro et arrêter tout appel ou autre enregistrement.

## Compilation

Depuis la racine des sources, avec un JDK récent (testé avec 25), Rust stable avec la cible aarch64-linux-android, Android SDK Platform 35, Build Tools 35.0.0, NDK r28c, zip et openssl. Le SDK doit contenir platforms/android-35/android.jar et build-tools/35.0.0. Les sources TinyASR, le modèle et Silero sont inclus. Aucune dépendance Gradle ni téléchargement de modèle à l’exécution.

```sh
export ANDROID_HOME="/chemin/vers/sdk"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/28.2.13676358"
rustup target add aarch64-linux-android
./build.sh
```

Le script fabrique build/Bulle.apk avec une nouvelle signature locale au premier lancement. Conserver build/signing.p12 et build/password hors de tout partage. La clé utilisée pour le prototype fourni est exclue du dépôt. Un APK recompilé avec une autre signature exige de désinstaller le précédent.

## Vérifications

```sh
mkdir -p build/test
javac -encoding UTF-8 -d build/test src/fr/bulle/dictee/Rules.java tests/RulesTest.java
java -ea -cp build/test fr.bulle.dictee.RulesTest
```

Le test Smoke.java vérifie le moteur natif sur Mac avec un extrait de synthèse vocale de test contenant « train » et « minutes », puis du silence. Voir tests/mac.sh. Le JAR org.json est réservé au test sur ordinateur. Android fournit ses propres classes JSON.

Avant une utilisation régulière, essayer sur le Galaxy cible les cas suivants.

- Vérifier que la bulle apparaît avec le clavier Samsung, disparaît quand on le ferme et reste absente avec un autre clavier.
- Déplacer la bulle et rouvrir le clavier. Tester un enregistrement, un appui long d’annulation et une fermeture du clavier pendant la dictée.
- Vérifier le résultat en mode avion dans le champ de Bulle puis dans un brouillon SMS. Essayer une insertion au milieu du texte.
- Vérifier que le bouton reste absent dans un champ mot de passe de démonstration et sur l’écran verrouillé.

Voir [NOTICE.md](NOTICE.md) et [LICENSE](LICENSE) pour les crédits et la licence.
