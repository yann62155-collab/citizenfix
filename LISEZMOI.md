# Citizen Fix

Correctifs du serveur Citizen (NeoForge 21.1.215 / Minecraft 1.21.1).

- **Epic Fight 21.13.5** : les combos plantaient parfois côté serveur (« Can't modify a const variable »), ce qui laissait le joueur bloqué : il pouvait marcher mais plus attaquer, casser ou ouvrir quoi que ce soit. Le correctif évite ce plantage. Quand il agit, le serveur écrit `Citizen Fix : combo Epic Fight corrigé pour <joueur>` dans ses logs.
- **WorldGuard** : on peut monter sur les dragons, dans les véhicules (avions, dirigeables) s'asseoir sur les sièges et utiliser les supports d'armure dans les zones protégées, et les arbres poussent. Le reste de la protection ne change pas ; les règles de Citizen Factions (qui monte quel dragon) restent appliquées.
- **/debloquer** (joueurs PC) : relâche toutes les touches, comme « Réinitialiser les touches », sans toucher aux réglages.

Installation : `mods/` du serveur (obligatoire pour le correctif) et Citizen Updater pour les joueurs PC (pour /debloquer). Les joueurs qui ne l'ont pas peuvent quand même se connecter.
