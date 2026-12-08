package com.novatech.biblio.web;

import java.util.ArrayList;
import java.util.List;

/**
 * Validation des données saisies dans le formulaire livre (exigence FR-06).
 *
 * Règles du sujet :
 *  - titre  : obligatoire, 100 caractères maximum ;
 *  - auteur : obligatoire, 60 caractères maximum ;
 *  - année  : obligatoire et entière.
 *
 * La classe travaille sur les TEXTES reçus du navigateur (tout paramètre HTTP
 * est une chaîne) : elle ne dépend ni de la base ni de JPA, ce qui la rend
 * simple à tester et réutilisable.
 */
public final class LivreValidator {

    public static final int TITRE_MAX = 100;
    public static final int AUTEUR_MAX = 60;

    private LivreValidator() {
        // classe utilitaire : uniquement des méthodes statiques
    }

    /**
     * Vérifie les trois champs et renvoie la liste des messages d'erreur.
     * Une liste vide signifie que la saisie est valide.
     * Les valeurs doivent déjà avoir été nettoyées (voir {@link #nettoyer(String)}).
     */
    public static List<String> valider(String titre, String auteur, String anneeTexte) {
        List<String> erreurs = new ArrayList<>();

        if (titre.isEmpty()) {
            erreurs.add("Le titre est obligatoire.");
        } else if (longueur(titre) > TITRE_MAX) {
            erreurs.add("Le titre ne doit pas dépasser " + TITRE_MAX + " caractères.");
        }

        if (auteur.isEmpty()) {
            erreurs.add("L'auteur est obligatoire.");
        } else if (longueur(auteur) > AUTEUR_MAX) {
            erreurs.add("L'auteur ne doit pas dépasser " + AUTEUR_MAX + " caractères.");
        }

        if (anneeTexte.isEmpty()) {
            erreurs.add("L'année de publication est obligatoire.");
        } else if (convertirAnnee(anneeTexte) == null) {
            erreurs.add("L'année de publication doit être un nombre entier.");
        }

        return erreurs;
    }

    /**
     * Convertit le texte de l'année en Integer.
     * @return l'entier, ou null si le texte n'est pas un entier valide
     *         (lettres, décimales comme "2020.5", nombre trop grand...).
     */
    public static Integer convertirAnnee(String anneeTexte) {
        if (anneeTexte == null) {
            return null;
        }
        try {
            return Integer.valueOf(anneeTexte.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Remplace null par "" et retire les espaces au début et à la fin. */
    public static String nettoyer(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }

    /**
     * Nombre de caractères "réels" (points de code Unicode). Un emoji compte
     * pour 1, comme dans une colonne VARCHAR utf8mb4 de MySQL/MariaDB,
     * alors que String.length() le compterait pour 2.
     */
    private static int longueur(String texte) {
        return texte.codePointCount(0, texte.length());
    }
}
