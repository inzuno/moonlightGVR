# MoonlightGVR — Moonlight pour Samsung Gear VR

Fork de [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) qui fait revivre le
**Samsung Gear VR** sans le logiciel Oculus/Meta (abandonné) : le stream de votre PC s'affiche sur un
**écran de cinéma virtuel en 3D**, avec suivi de la tête, et la **manette Gear VR** sert de souris.

MoonlightGVR fait partie du projet **[OpenGVR](https://github.com/inzuno/OpenGVR)**, un lanceur VR libre pour
Gear VR qui affiche les jeux de vos PC et lance le stream directement depuis le casque.

Testé sur Galaxy S9 (SM-G960F, Android 10). Devrait fonctionner sur tous les téléphones compatibles Gear VR
(S6 à S10, Note 5 à Note 10), sans root.

## Fonctionnement

- **Affichage** : rendu stéréoscopique avec correction de la distorsion des lentilles et des aberrations
  chromatiques (profil d'origine du Gear VR), à partir des dimensions physiques de l'écran du téléphone.
- **Suivi de la tête** : capteurs du téléphone (vecteur de rotation + gyroscope, avec prédiction).
- **Manette Gear VR** : pilote Bluetooth LE indépendant (protocole repris de Gear VR Service), aucun logiciel
  Samsung/Oculus nécessaire. Gâchette, Home, Retour, volume, clic et position du pavé, capteurs de mouvement.
- **Pavé et boutons du casque** : utilisables sans manette (tape, glissements, Retour, Home), grâce au mode VR
  Android (voir « Préparer le téléphone », étape 3).

## Commandes

### Manette Gear VR

| Commande | Action |
|---|---|
| Viser l'écran | déplace la souris du PC (mode « pointeur laser ») |
| Glisser sur le pavé | molette (mode pointeur) ou souris (mode « pavé tactile ») |
| Gâchette | clic gauche |
| Clic du pavé | clic droit (mode pointeur) / clic gauche (mode pavé) |
| Retour | Échap |
| Retour (appui long) | quitter le stream |
| Home | recentrer la vue et la manette |
| Volume +/− | volume du téléphone |

### Casque (sans manette)

Sans manette, le curseur du PC **suit le regard**.

| Commande | Action |
|---|---|
| Tape sur le pavé | clic gauche à l'endroit visé (ou bouton de la barre / touche du clavier visé) |
| Glisser haut / bas | molette |
| Appui long sur le pavé (1 s) | recentrer la vue |
| Bouton Retour | Échap ; appui long : quitter le stream |
| Bouton Home | recentrer la vue |
| Volume | volume du téléphone |

Une manette de jeu Bluetooth classique fonctionne comme dans Moonlight.

## Préparer le téléphone (obligatoire)

Quand le téléphone est branché dans le casque, le service système Samsung `com.samsung.android.hmt.vrsvc`
prend la main : il réclame l'assistant d'installation Oculus (qui ne fonctionne plus), puis lance l'accueil
Oculus. Il ne faut **pas** le désactiver (Samsung le réactive tout seul au branchement du casque) : on lui
demande de laisser tourner nos applications, **sans root** et de façon **réversible**.

### 1. Installer l'application Oculus

Le service vérifie à chaque branchement que l'application Oculus (`com.oculus.horizon`) est installée ;
sinon il considère l'installation comme non faite et affiche le guide « retirez votre appareil pour démarrer
la configuration ». Elle fait partie du
[paquet d'installation Gear VR](https://vault.gearvr.net/app/setup-installer-package/) (`Oculus.apk`).
Google Play Protect peut la bloquer (« conçue pour une ancienne version d'Android ») : choisir « Plus de
détails > Installer quand même », ou suspendre Play Protect le temps de l'installation. Aucun compte Meta
n'est nécessaire.

### 2. Activer le « Mode développeur » de Gear VR Service (et PAS le « Mirroring mode »)

Hors du casque, sur le téléphone :

1. Paramètres > Applications > **Gear VR Service** > Stockage > **Gérer le stockage** ;
2. si la rubrique « Options de développement » n'apparaît pas, toucher 6 fois **VR Service Version** ;
3. activer **Mode développeur** ;
4. laisser **Mirroring mode désactivé** : ce mode affiche l'écran du téléphone comme un panneau plat dans
   l'environnement VR de Samsung, ce qui réduit et déforme deux fois l'image stéréo de nos applications.

Avec le mode développeur, quand une **application VR** est au premier plan au moment du branchement, le
service ne lance pas l'accueil Oculus (« developerMode=true && vrActivity=true : ignore launch default
launcher »). OpenGVR et MoonlightGVR sont déclarés comme applications VR Samsung (`com.samsung.android.vr.application.mode =
vr_only`) : lancé hors du casque, Samsung affiche « Insérez votre appareil dans le Gear VR », puis OpenGVR
démarre dans le casque.

Le mode développeur peut aussi s'activer par adb :

```
adb shell settings put global vrmode_developer_mode 1
```

### 3. Autoriser le « service d'aide pour la réalité virtuelle »

Sans lui, l'écran virtuel Samsung garde le focus et reçoit le pavé et les boutons du casque à la place de
nos applications. Paramètres > Applications > (menu) Accès spécial > **Services d'aide pour la réalité
virtuelle** > activer **OpenGVR** et **MoonlightGVR** ; ou par adb :

```
adb shell settings put secure enabled_vr_listeners "org.opengvr.launcher/org.opengvr.core.VrListener:org.opengvr.moonlight/org.opengvr.core.VrListener"
```

(ajouter `.debug` aux noms de paquets pour les versions de test.) Nos applications activent alors le mode
VR standard d'Android, et le service Samsung coupe son écran virtuel.

### 4. (Si besoin) Marquer l'assistant d'installation comme terminé

```
adb shell settings put global vr_setupwizard_completed 1
```

Le service remet cette valeur à 0 si un paquet Oculus manque (voir étape 1).

Au redémarrage du téléphone, l'assistant « Gear VR SetupWizard » peut aussi la remettre à 2 et
afficher « Mise à jour du logiciel » (il cherche des mises à jour Oculus qui n'existent plus).
Ne pas appuyer sur « Démarrer » : remettre la valeur à 1 et désactiver cet assistant :

```
adb shell pm disable-user --user 0 com.samsung.android.app.vrsetupwizard
```

### Utilisation

Ouvrir OpenGVR, **mettre le casque**, puis choisir les tuiles dans le casque (jeux PC, vidéos, Mode test…).

### Bon à savoir

- **Charge** : si un chargeur est branché sur le casque, le service Samsung **coupe la charge de la batterie
  pendant que le casque est porté** (capteur de présence) et la rétablit quand on le retire. C'est une
  protection contre la surchauffe : le chargeur limite seulement la décharge pendant l'utilisation.
- L'application Gear 360 (« Voir dans Gear VR ») fonctionne sans compte Meta : elle lance la galerie VR
  Samsung (`com.samsung.android.app.vr.gallery2`), une application VR déclarée, par le même mécanisme.
- Les captures d'écran adb ne fonctionnent pas quand le téléphone est en mode d'affichage VR (image blanche).

## Mise en route

1. Préparer le téléphone (voir ci-dessus).
2. Installer l'APK (identifiant `org.opengvr.moonlight`, il cohabite avec le Moonlight officiel).
3. Appairer la manette Gear VR dans Réglages > Bluetooth (maintenir Home jusqu'au clignotement), ou laisser
   l'appli la trouver toute seule.
4. MoonlightGVR est **toujours en mode Gear VR** (application distincte du Moonlight officiel, déclarée
   « application VR » auprès de Samsung) : il n'y a rien à activer.
5. *Réglage optique dans le casque* : une mire permet d'ajuster la distorsion, l'écart des lentilles et l'écran
   virtuel avec la manette (glisser ←/→ pour choisir, ↑/↓ pour modifier, Home pour recentrer).
6. *Diagnostic* : affiche l'état de la manette et les événements des boutons du casque.
7. Appairer le PC comme dans Moonlight, choisir le jeu sur le téléphone, puis glisser le téléphone dans le casque.

## Organisation du code

- `opengvr/gvrcore/` (sous-module git [OpenGVR](https://github.com/inzuno/OpenGVR)) : bibliothèque VR réutilisable, partagée avec le lanceur OpenGVR (rendu stéréo et distorsion,
  suivi de la tête, pilote de la manette, pavé du casque, écran de cinéma virtuel, écrans de diagnostic et
  de réglage).
- `app/src/main/java/com/limelight/vr/GameVr.java` : intégration dans Moonlight (surface vidéo, souris, touches).
- Modifications de `Game.java` limitées à quelques crochets marqués `gameVr`.

## Compilation

JDK 17+ (avec javac), SDK Android (plateforme 37) et NDK 30 :

```
git clone --recurse-submodules https://github.com/inzuno/moonlightGVR.git
cd moonlightGVR
./gradlew assembleNonRootDebug
```

## Licence

GPL v3, comme Moonlight.
