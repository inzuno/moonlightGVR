# MoonlightGVR — Moonlight pour Samsung Gear VR

Fork de [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) qui fait revivre le
**Samsung Gear VR** sans le logiciel Oculus/Meta (abandonné) : le stream de votre PC s'affiche sur un
**écran de cinéma virtuel en 3D**, avec suivi de la tête, et la **manette Gear VR** sert de souris.

MoonlightGVR fait partie du projet **OpenGVR**, un lanceur VR libre pour Gear VR (à venir), qui pourra lancer
MoonlightGVR depuis le casque.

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

## Désactiver le service Samsung Gear VR (obligatoire)

Quand le téléphone est branché dans le casque, le service système Samsung
`com.samsung.android.hmt.vrsvc` prend la main : il affiche son propre environnement, lance l'assistant
d'installation Oculus (qui ne fonctionne plus) et **chasse toute application qui n'est pas une application
Oculus**. Il faut donc le désactiver pour utiliser MoonlightGVR dans le casque.

C'est **sans root** et **réversible**, depuis un ordinateur avec [adb](https://developer.android.com/tools/releases/platform-tools)
(débogage USB activé sur le téléphone : Paramètres > À propos du téléphone > Informations sur le logiciel,
toucher 7 fois « Numéro de version », puis Options de développement > Débogage USB).

Désactiver le service :

```
adb shell pm disable-user --user 0 com.samsung.android.hmt.vrsvc
```

Le réactiver (pour retrouver les applications Oculus / Gear VR d'origine) :

```
adb shell pm enable com.samsung.android.hmt.vrsvc
```

Vérifier son état (il apparaît dans la liste s'il est désactivé) :

```
adb shell pm list packages -d
```

Conséquences tant qu'il est désactivé :

- les jeux et applications Gear VR/Oculus ne se lancent plus (ils dépendent de ce service) ;
- brancher le casque ne déclenche plus rien : lancez MoonlightGVR vous-même avant de glisser le téléphone dans le casque ;
- la boucle de mise à jour quotidienne de l'assistant Oculus disparaît aussi (NetGuard devient inutile).

Remarques techniques :

- Il ne faut **pas** déclarer MoonlightGVR comme « application VR » Samsung (méta-données
  `com.samsung.android.vr.application.mode` / `com.samsung.android.vr.activity`) : le framework Samsung
  (`GearVrManagerService`) refuse alors de lancer l'écran tant que l'assistant Gear VR n'est pas terminé
  (« GearVR not ready: not allowed to start VR Activity »).
- Le téléphone reste en mode d'affichage VR (basse persistance) quand il est dans le casque, ce qui est
  souhaitable. Les captures d'écran adb ne fonctionnent pas dans ce mode (image blanche).

## Mise en route

1. Désactiver le service Samsung (voir ci-dessus).
2. Installer l'APK (identifiant `org.opengvr.moonlight`, il cohabite avec le Moonlight officiel).
3. Appairer la manette Gear VR dans Réglages > Bluetooth (maintenir Home jusqu'au clignotement), ou laisser
   l'appli la trouver toute seule.
4. Dans MoonlightGVR : Paramètres > **Casque Gear VR** > cocher **Mode Gear VR**.
5. *Réglage optique dans le casque* : une mire permet d'ajuster la distorsion, l'écart des lentilles et l'écran
   virtuel avec la manette (glisser ←/→ pour choisir, ↑/↓ pour modifier, Home pour recentrer).
6. *Diagnostic* : affiche l'état de la manette et les événements des boutons du casque.
7. Appairer le PC comme dans Moonlight, choisir le jeu sur le téléphone, puis glisser le téléphone dans le casque.

## Organisation du code

- `gvrcore/` : bibliothèque VR réutilisable, partagée avec le lanceur OpenGVR (rendu stéréo et distorsion,
  suivi de la tête, pilote de la manette, pavé du casque, écran de cinéma virtuel, écrans de diagnostic et
  de réglage).
- `app/src/main/java/com/limelight/vr/GameVr.java` : intégration dans Moonlight (surface vidéo, souris, touches).
- Modifications de `Game.java` limitées à quelques crochets marqués `gameVr`.

## Compilation

JDK 17+ (avec javac), SDK Android (plateforme 37) et NDK 30 :

```
./gradlew assembleNonRootDebug
```

## Licence

GPL v3, comme Moonlight.
