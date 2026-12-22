# OffTrack V1 — intégrations et configuration

## Spotify App Remote

L'application embarque le SDK officiel Spotify App Remote 0.8.0, téléchargé depuis la release officielle Spotify pendant le build CircleCI. L'écran Explorer permet :
- de saisir le Client ID de l'application Spotify ;
- de lancer le parcours d'autorisation Spotify ;
- de saisir un URI Spotify (spotify:playlist:...) ou un lien open.spotify.com ;
- de demander la lecture ou la pause via l'application Spotify.

Configuration nécessaire :
1. Créer une application sur https://developer.spotify.com/dashboard.
2. Ajouter le package Android `fr.offtrack.app`.
3. Déclarer exactement l'URI de redirection `offtrack://callback`.
4. Ajouter le SHA-1 du certificat de signature debug affiché dans les logs CircleCI après la tâche `signingReport`.
5. Copier le Client ID dans le champ Spotify de l'écran Explorer d'OffTrack.
6. Installer Spotify sur le téléphone, ouvrir une session, puis autoriser OffTrack.

Le pipeline conserve le keystore debug dans le cache CircleCI pour stabiliser son empreinte entre les builds. Le Client ID n'est pas un mot de passe. Ne jamais saisir de Client Secret dans l'application.

Spotify a annoncé que les intégrations en Development Mode nécessitent un compte Spotify Premium développeur, avec un maximum de cinq utilisateurs autorisés et des limites d'accès API. Vérifier les conditions applicables au compte développeur. La lecture Spotify reste séparée des radios et des autres contenus audio.

## Radios

Le lecteur Media3 prend en charge les URL HTTP/HTTPS de flux audio, y compris HLS. L'écran Explorer dispose d'un champ pour lire une URL de flux autorisée. Les liens RTL, Fun Radio, Chérie FM, BFM Radio et BFM Business ouvrent les plateformes officielles.

Aucun flux direct de ces éditeurs n'est codé en dur : aucune autorisation d'intégration tierce ni interface publique de flux stable n'a été confirmée pour ces marques. Il faut obtenir de chaque éditeur l'URL de flux utilisable dans une application tierce et les conditions de réutilisation. Ne pas extraire les URL privées des applications/sites ni contourner les protections.

## Catalogue émissions / chroniques

Il n'existe pas de catalogue éditorial commun ouvert aux marques listées. Les catalogues et replays devront être alimentés par API/flux RSS officiellement proposés ou par un accord avec chaque éditeur. Les liens web actuels ne constituent pas une intégration de catalogue.

## Lecture libre

Les fichiers audio locaux restent lus par le moteur Media3. Les programmes personnalisés peuvent inclure ces fichiers. Les flux radio ajoutés manuellement sont lus dans OffTrack, sous réserve que leur éditeur autorise cet usage.


## Catalogue podcast intégré
- BFM Business — Good Morning Business : lecture du flux RSS officiel `https://feeds.simplecast.com/GwKPZCN1`, lien RSS publié depuis la page officielle de l'émission.
- OffTrack charge les épisodes et lit leur enclosure audio avec Media3.
- Les autres catalogues RTL, Fun Radio et Chérie FM ne sont pas déclarés intégrés tant que leurs flux/API officiels et leurs conditions d'usage ne sont pas confirmés.
