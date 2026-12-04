# Conventions du dépôt

Ce dépôt centralise les travaux pratiques de la matière **Architecture Microservices**. Il est conçu pour accueillir de nouveaux TP sans jamais réorganiser l'existant.

## Règles

- **Nommage** : un dossier par TP, nommé `TP<N>-MS` (`TP5-MS`, `TP6-MS`, ...), directement à la racine. Une variante d'un même TP est un dossier voisin `TP<N>-MS-V<Variante>` (`TP7-MS-VGroq`), déclaré dans `scripts/tps.json` par le champ facultatif `dossier`.
- **Autonomie** : chaque dossier contient un projet complet (code, `pom.xml`, configuration) qui se compile sans dépendre des autres dossiers.
- **README obligatoire** dans chaque TP, construit à partir de `templates/TP-README.md`.
- **Source de vérité** : `scripts/tps.json` liste les TP (numéro, titre, technologies, dépôt d'origine éventuel). L'index et l'arborescence du README principal en sont générés : ne pas les modifier à la main (blocs entre `<!-- TP-...:START/END -->`).
- **TP1 à TP7** sont des copies des dépôts d'origine (historique Git inclus). Seules exceptions : les liens vers un dépôt d'origine voisin, remplacés par des liens relatifs dans le TP7 (vers `TP6-MS`).
- **TP7-MS** est la version Gemini du TP7 (**TP7 — Gemini**) ; **TP7-MS-VGroq** est la version Groq (**TP7 — Groq**), copie des fichiers du dépôt `TP7-MS-VGroq` au commit `4172bed` (sans son historique Git).

## Ajouter un nouveau TP

1. Créer le dossier et son README, et mettre l'index à jour :

        powershell -ExecutionPolicy Bypass -File .\scripts\new-tp.ps1 -Numero 5 -Titre "Titre du TP" -Tech "Java, Spring Boot"

2. Copier le projet dans `TP5-MS/` et compléter son README.
3. Valider et publier :

        git add -A
        git commit -m "feat(TP5-MS): ajout du TP5"
        git push

## Modifier le titre ou les technologies d'un TP

Éditer l'entrée correspondante dans `scripts/tps.json`, puis relancer :

    powershell -ExecutionPolicy Bypass -File .\scripts\update-readme.ps1

## Messages de commit

`feat(TP<N>-MS): ...` pour un ajout, `fix(TP<N>-MS): ...` pour une correction, `docs: ...` pour la documentation générale, `chore: ...` pour le reste.