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
- **Pavé latéral du casque** : sans le service Samsung, Android ne le voit que comme une souris très simplifiée
  (doigt posé / doigt levé / tape, sans position). MoonlightGVR s'en sert pour la **tape** (clic) et
  l'**appui long** (recentrer). Les glissements ne sont pas disponibles : utilisez la manette.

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

### Pavé du casque

| Commande | Action |
|---|---|
| Tape | clic gauche à l'endroit visé (manette, ou centre du regard sans manette) |
| Appui long (1 s) | recentrer la vue |

Une manette de jeu Bluetooth classique fonctionne comme dans Moonlight.

## Préparer le téléphone (obligatoire)

Quand le téléphone est branché dans le casque, le service système Samsung `com.samsung.android.hmt.vrsvc`
prend la main : il affiche son environnement VR, réclame l'assistant d'installation Oculus (qui ne fonctionne
plus) et lance l'interface Oculus. Il ne faut **pas** le désactiver (Samsung le réactive tout seul au
branchement du casque) : on lui demande plutôt de ne rien faire, en deux réglages, **sans root** et
**réversibles**.

### 1. Activer le « Mirroring mode » de Gear VR Service

Hors du casque, sur le téléphone :

1. Paramètres > Applications > **Gear VR Service** > Stockage > **Gérer le stockage** ;
2. si la rubrique « Options de développement » n'apparaît pas, toucher 6 fois **VR Service Version** ;
3. activer **Mirroring mode** (« Mirroring phone screen when GearVR is docked »).

Le service n'ouvre alors plus son accueil VR : l'écran du téléphone (donc MoonlightGVR ou OpenGVR) reste
affiché tel quel dans le casque.

### 2. Marquer l'assistant d'installation Oculus comme terminé

Sans cela, le service affiche à chaque branchement un message demandant de retirer le téléphone pour finir
l'installation. Depuis un ordinateur avec [adb](https://developer.android.com/tools/releases/platform-tools)
(débogage USB activé : Paramètres > À propos du téléphone > Informations sur le logiciel, toucher 7 fois
« Numéro de version », puis Options de développement > Débogage USB) :

```
adb shell settings put global vr_setupwizard_completed 1
```

Pour revenir en arrière :

```
adb shell settings put global vr_setupwizard_completed 0
```

### Utilisation

Lancer MoonlightGVR (ou le lanceur OpenGVR) **avant** de glisser le téléphone dans le casque, et ne pas toucher
le pavé du casque pendant l'insertion.

Pour retrouver les jeux Gear VR/Oculus d'origine : désactiver le « Mirroring mode ».

### Bon à savoir

- **Charge** : si un chargeur est branché sur le casque, le service Samsung **coupe la charge de la batterie
  pendant que le casque est porté** (capteur de présence) et la rétablit quand on le retire. C'est une
  protection contre la surchauffe : le chargeur limite seulement la décharge pendant l'utilisation.
- Ne **pas** déclarer MoonlightGVR comme « application VR » Samsung (méta-données
  `com.samsung.android.vr.application.mode` / `com.samsung.android.vr.activity`) : le framework Samsung
  (`GearVrManagerService`) refuse alors de lancer l'écran tant que l'assistant Gear VR n'est pas terminé.
- Le téléphone passe en mode d'affichage VR (basse persistance) dans le casque, ce qui est souhaitable.
  Les captures d'écran adb ne fonctionnent pas dans ce mode (image blanche).
- Si le service a été désactivé avec `pm disable-user`, le réactiver : `adb shell pm enable com.samsung.android.hmt.vrsvc`.

## Mise en route

1. Préparer le téléphone (voir ci-dessus).
2. Installer l'APK (identifiant `org.opengvr.moonlight`, il cohabite avec le Moonlight officiel).
3. Appairer la manette Gear VR dans Réglages > Bluetooth (maintenir Home jusqu'au clignotement), ou laisser
   l'appli la trouver toute seule.
4. Dans MoonlightGVR : Paramètres > **Casque Gear VR** > cocher **Mode Gear VR**.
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
