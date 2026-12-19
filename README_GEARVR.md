# OpenGVR — Moonlight VR pour Samsung Gear VR

Fork de [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) qui fait revivre le
**Samsung Gear VR** sans le logiciel Oculus/Meta (abandonné) : le stream de votre PC s'affiche sur un
**écran de cinéma virtuel en 3D**, avec suivi de la tête, et la **manette Gear VR** sert de souris.

Testé sur Galaxy S9 (SM-G960F, Android 10). Devrait fonctionner sur tous les téléphones compatibles Gear VR
(S6 à S10, Note 5 à Note 10), sans root.

## Fonctionnement

- **Affichage** : rendu stéréoscopique avec correction de la distorsion des lentilles et des aberrations
  chromatiques (profil d'origine du Gear VR), à partir des dimensions physiques de l'écran du téléphone.
- **Suivi de la tête** : capteurs du téléphone (vecteur de rotation + gyroscope, avec prédiction).
- **Manette Gear VR** : pilote Bluetooth LE indépendant (protocole repris de Gear VR Service), aucun logiciel
  Samsung/Oculus nécessaire. Gâchette, Home, Retour, volume, clic et position du pavé, capteurs de mouvement.
- **Pavé et bouton Retour du casque** : pris en charge s'ils remontent comme des touches Android.

## Commandes de la manette dans Moonlight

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

Une manette de jeu Bluetooth classique fonctionne comme dans Moonlight.

## Mise en route

1. Installer l'APK (identifiant `org.opengvr.moonlight`, il cohabite avec le Moonlight officiel).
2. Appairer la manette Gear VR dans Réglages > Bluetooth (maintenir Home jusqu'au clignotement), ou laisser
   l'appli la trouver toute seule.
3. Dans Moonlight VR : Paramètres > **Casque Gear VR** > cocher **Mode Gear VR**.
4. *Réglage optique dans le casque* : une mire permet d'ajuster la distorsion, l'écart des lentilles et l'écran
   virtuel avec la manette (glisser ←/→ pour choisir, ↑/↓ pour modifier, Home pour recentrer).
5. *Diagnostic* : affiche l'état de la manette et les événements des boutons du casque.
6. Choisir le jeu sur le téléphone, puis glisser le téléphone dans le casque.

### Empêcher le logiciel Oculus de se lancer

Quand on branche le téléphone dans le casque, le service Samsung lance l'interface Oculus. Pour l'en empêcher
(réversible, sans root), depuis un ordinateur avec adb :

```
adb shell pm disable-user --user 0 com.samsung.android.hmt.vrsvc
```

Pour le réactiver :

```
adb shell pm enable com.samsung.android.hmt.vrsvc
```

## Organisation du code

- `gvrcore/` : bibliothèque VR réutilisable (rendu stéréo et distorsion, suivi de la tête, pilote de la manette,
  écran de cinéma virtuel, écrans de diagnostic et de réglage).
- `app/src/main/java/com/limelight/vr/GameVr.java` : intégration dans Moonlight (surface vidéo, souris, touches).
- Modifications de `Game.java` limitées à quelques crochets marqués `gameVr`.

## Compilation

JDK 17+ (avec javac), SDK Android (plateforme 37) et NDK 30 :

```
./gradlew assembleNonRootDebug
```

## Licence

GPL v3, comme Moonlight.
