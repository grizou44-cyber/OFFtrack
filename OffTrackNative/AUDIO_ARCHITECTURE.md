# OffTrack — état réel de la V1 en cours

## Fonctionnalités présentes dans le code
- Application Android native Kotlin / Jetpack Compose.
- Navigation Accueil, Explorer, Studio et Bibliothèque.
- Thème clair/sombre mémorisé.
- Import de plusieurs fichiers audio depuis le sélecteur Android.
- Conservation locale des URI et titres des fichiers importés.
- Création et sauvegarde locale de programmes composés de ces fichiers.
- Lecture en file d'attente avec Media3 / ExoPlayer.
- Service MediaSession pour poursuivre la lecture lorsque l'activité n'est plus au premier plan et exposer les commandes média Android.
- Explorer ouvre les pages officielles de RTL, Fun Radio, Chérie FM, BFM Radio, BFM Business et Spotify.

## Limites à ne pas masquer
- Les cartes radio ouvrent pour l'instant les plateformes officielles : elles ne prétendent pas lire les flux directement dans OffTrack.
- Aucun flux radio tiers n'est intégré tant que le diffuseur n'a pas fourni un flux stable et autorisé pour cet usage.
- Spotify ouvre sa plateforme officielle. Le contrôle intégré App Remote n'est pas encore connecté : il faut enregistrer l'application dans Spotify Developer Dashboard, disposer du Client ID et déclarer l'URI de redirection.
- Les programmes enregistrés assemblent les fichiers audio locaux importés. Ils ne mélangent pas de contenus Spotify et de flux radio.
- La compilation et les essais sur appareil restent nécessaires avant de déclarer cette version validée.

## Prochaines intégrations nécessaires pour une V1 complète
1. Tester et corriger la compilation et les essais réels du service MediaSession sur Android.
2. Connecteur Spotify App Remote après fourniture du Client ID et configuration du redirect URI.
3. Accords / API / flux autorisés des radios et catalogues de podcasts.
4. Métadonnées, recherche et catalogue de programmes/chroniques des éditeurs.
5. Édition complète des programmes (réordonner, supprimer, durée cible) et gestion des favoris.
6. Écran de lecture détaillé avec progression, navigation, reprise et erreurs explicites.

## Politique Spotify
Spotify impose que ses contenus ne soient pas mélangés, enchaînés ou superposés à des contenus audio externes. Le mode Spotify reste donc séparé du lecteur libre.
