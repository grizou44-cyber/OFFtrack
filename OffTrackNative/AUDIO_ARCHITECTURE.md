# OffTrack — architecture audio

## Deux modes indépendants

### Mode libre
- Moteur natif Android basé sur AndroidX Media3 / ExoPlayer.
- Destiné aux flux radio, podcasts et fichiers locaux dont l'intégration et la diffusion dans OffTrack sont autorisées.
- Les URL de flux ne sont pas codées en dur : chaque source doit être vérifiée et ses conditions d'utilisation validées.
- La classe `FreeAudioPlayer` fournit le socle de lecture, pause, reprise, recherche et écoute des changements d'état.

### Mode Spotify
- Connecteur séparé du moteur libre.
- La lecture Spotify doit rester gérée par l'application Spotify via son SDK App Remote.
- OffTrack pourra demander l'autorisation de connexion et piloter la lecture compatible avec les règles Spotify.
- Les pistes Spotify ne seront pas mixées, enchaînées ou superposées à des flux radio tiers. Le programme devra respecter cette séparation.

## État de cette première étape

- [x] Choix Libre / Spotify dans l'écran d'accueil.
- [x] Mémorisation du mode choisi sur l'appareil.
- [x] Dépendances Media3 et permission réseau.
- [x] Socle de lecteur autonome `FreeAudioPlayer`.
- [ ] Enregistrement de l'application OffTrack dans le portail développeur Spotify (Client ID et URI de redirection).
- [ ] Connexion OAuth / App Remote réelle et testée.
- [ ] Validation des flux et droits d'intégration pour RTL, Fun Radio, Chérie FM et BFM.
- [ ] Lecture réelle, commandes, progression et reprise dans l'interface.

Aucune source radio n'est considérée comme connectée tant que son flux et son autorisation ne sont pas validés. Le choix Spotify affiché dans cette version sélectionne le mode, mais ne réalise pas encore l'authentification.
