# Assets DentalPro

- `icons/lucide` : jeu homogène d'icônes PNG Lucide utilisé par `Theme`.
- `icons/auth` : anciennes icônes d'authentification conservées pour compatibilité.
- `images/auth` : illustrations et images de la vue de connexion.
- `fonts` : polices embarquées éventuelles. Optima est actuellement chargée depuis le système.
- `media/audio` et `media/video` : futurs médias de l'application.

Les vues ne doivent pas coder directement ces chemins. Elles passent par `Theme`.

Les PNG Lucide sont distribués sous licence ISC, reproduite dans
`icons/lucide/LICENSE-LUCIDE.txt`. Ils sont chargés, redimensionnés, recolorés et mis en
cache par `Theme`. L'outil `scripts/LucideIconRasterizer.java` permet de les régénérer
depuis les sources officielles.
