Voici le résumé des fonctionnalités actuellement implémentées dans le prototype :
    Architecture:
        Application Kotlin Multiplatform (KMP) + Compose Multiplatform ciblant Android, Desktop (JVM) et iOS depuis une base de code commune
    Authentification
        *   Connexion email/mot de passe
        *   Vérification en deux étapes par OTP (code à 6 chiffres)
        *   Génération et stockage persistant du token JWT
        *   Déconnexion avec effacement de session
    Lecture musicale
        *   Catalogue local de 10 pistes de démonstration (SoundHelix)
        *   Contrôles lecture/pause/suivant/précédent
        *   Avance/recul dans la piste (`seekTo`) — Android & Desktop ; iOS à venir
        *   Gestion de file d'attente ("Up Next")
        *   Lecteur audio natif par plateforme : Media3/ExoPlayer (Android), javax.sound + mp3spi (JVM), AVPlayer (iOS)
    Lecture en arrière-plan (Android)
        *   Service en premier plan (`MusicPlaybackService`, `MediaSessionService`) : la lecture continue après fermeture de l'écran ou sortie de l'app
        *   Notification persistante générée automatiquement par Media3 (titre, artiste, contrôles play/pause/suivant)
        *   Affichage sur l'écran de verrouillage via la `MediaSession`
        *   Gestion du focus audio : pause automatique sur appel entrant (`handleAudioFocus = true`)
        *   Pause automatique au débranchement du casque (`handleAudioBecomingNoisy = true`)
        *   Comportement au swipe : le service continue si lecture en cours, s'arrête proprement si en pause
    Interface utilisateur
        *   Écran d'auth (login + OTP)
        *   Écran catalogue listant les morceaux (titre, artiste, album, durée)
        *   Barre "Now Playing" en bas avec les contrôles de lecture
        *   Notification système et écran de verrouillage (Android, via Media3)
    Couche données
        *   Abstraction clé-valeur (KeyValueStorage) avec implémentations natives : SharedPreferences (Android), Preferences (JVM), NSUserDefaults (iOS)
        *   Modèles : Song, PlayerState, AuthModels (LoginRequest, OtpVerifyRequest, AuthResponse)