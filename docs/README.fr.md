# TrudelSleep

[English](../README.md) · [Deutsch](README.de.md) · **Français**

**Une application Android minimaliste et douce pour les yeux dédiée au suivi du sommeil de bébé — gratuite, sans publicité, 100 % hors ligne et Open Source (FOSS).**

[![Licence : MIT](https://img.shields.io/badge/Licence-MIT%20(FOSS)-46509A.svg)](../LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](#installation)
[![Sans pub ni suivi](https://img.shields.io/badge/Pub%20%26%20Tracking-Aucun-2E7D32.svg)](#vie-priv%C3%A9e--foss)
[![Langues](https://img.shields.io/badge/Langues-EN%20%7C%20DE%20%7C%20FR-6A7BE8.svg)](#fonctionnalit%C3%A9s)
[![Dernière version](https://img.shields.io/badge/Version-v1.1.0-D98A36.svg)](https://github.com/RRothfeld/TrudelSleep/releases/latest)

---

> ### Télécharger la dernière APK Android
>
> **[Télécharger TrudelSleep-v1.1.0.apk (GitHub Release)](https://github.com/RRothfeld/TrudelSleep/releases/latest/download/TrudelSleep-v1.1.0.apk)**
>
> Toutes les versions : **[GitHub Releases](https://github.com/RRothfeld/TrudelSleep/releases/latest)** · Fichier direct dans le dépôt : [`apk/TrudelSleep-v1.1.0.apk`](../apk/TrudelSleep-v1.1.0.apk)

---

## Vie privée & FOSS

- **100 % gratuit & Open Source :** Publié sous [licence MIT](../LICENSE) — tout le code source est ouvert et vérifiable.
- **Aucune publicité, aucun abonnement, aucun achat intégré.**
- **Aucun tracking & aucun compte :** Pas de SDK d'analyse, pas de cloud obligatoire, pas d'inscription.
- **100 % hors ligne :** TrudelSleep ne demande même pas l'autorisation `INTERNET` dans [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml). Toutes les données restent uniquement sur votre appareil et peuvent être sauvegardées à tout moment au format CSV.

## Captures d'écran

| Aujourd'hui & Estimation | Vue sur 7 jours | Widgets d'écran d'accueil (`1×1`–`4×1`) | Options & Langue |
| :---: | :---: | :---: | :---: |
| ![Écran Aujourd'hui](screenshots/fr/01_aujourdhui.png) | ![Vue sur 7 jours](screenshots/fr/02_sept_jours.png) | ![Widgets](screenshots/fr/03_widgets.png) | ![Options et langue](screenshots/fr/04_options.png) |

## Fonctionnalités

- **Plusieurs enfants :** Basculez rapidement dans l'application et ajoutez des widgets dédiés pour chaque enfant.
- **Suivi en un geste :** Grand bouton *« Endormi(e) maintenant »* / *« Réveillé(e) maintenant »* avec minuteur en direct, plus saisie et modification manuelles par date et heure.
- **Ajustement rapide :** Les boutons `-15 min`, `-5 min` et `+5 min` décalent le dernier horaire enregistré (endormissement en cours de sommeil ou dernier réveil) — cliquables plusieurs fois.
- **Widget redimensionnable :** Affiche uniquement le prénom de l'enfant et le bouton sommeil/éveil ; s'adapte librement de **`1×1`** à `2×2` et `4×1` ainsi qu'au thème clair/sombre du système.
- **Vue sur 7 jours :** Frise visuelle sur 24 heures (jour vs. nuit séparés proprement à minuit) avec moyennes et entrées modifiables. L'historique plus ancien est conservé localement.
- **Estimation du prochain sommeil :** Calcul basé sur les fenêtres d'éveil des 7 derniers jours avec séparation jour/nuit (avec un message discret tant que les données sont insuffisantes).
- **Rappels :** Notification optionnelle avant la prochaine sieste estimée (par défaut `30 min` avant), avec un interrupteur séparé pour désactiver le rappel du coucher du soir.
- **Export & Import CSV :** Exportez tous les enfants ensemble en CSV UTF-8 et importez vos sauvegardes en fusionnant sans doublons.
- **Multilingue & Mode nuit :** Disponible en **Français**, **English** et **Deutsch** (langue système automatique ou sélection directe dans les options), avec thèmes Sombre, Clair et Système.

## Installation

Prérequis : **Android 8.0 (API 26)** ou plus récent.

1. Téléchargez la dernière APK via le lien ci-dessus ([`TrudelSleep-v1.1.0.apk`](https://github.com/RRothfeld/TrudelSleep/releases/latest/download/TrudelSleep-v1.1.0.apk)).
2. Ouvrez le fichier téléchargé sur votre smartphone Android (depuis les notifications ou l'application *Téléchargements*).
3. Lors de la première installation, autorisez ponctuellement **« Installer des applis inconnues »** pour votre navigateur ou gestionnaire de fichiers.
4. Appuyez sur **Installer** — c'est prêt !

> **Mises à jour :** Depuis la version `1.0.2`, toutes les APK officielles sont signées avec la même clé de release. Les nouvelles versions s'installent directement par-dessus l'ancienne sans perdre vos données.

## Compiler depuis les sources

Prérequis : JDK 17+ (JDK 21 recommandé) et Android SDK (API 35).

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

## Licence

Ce projet est distribué sous [licence MIT](../LICENSE).

## Note sur l'utilisation de l'IA

Cette application a été développée avec l'aide de **Google Antigravity (Gemini)**.
