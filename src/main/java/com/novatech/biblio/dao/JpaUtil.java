package com.novatech.biblio.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Utilitaire JPA : gere l'EntityManagerFactory unique de l'application.
 *
 * - init()  est appele au demarrage par JpaListener.
 * - close() est appele a l'arret par JpaListener.
 * - getEntityManager() fournit un EntityManager frais a chaque appel.
 */
public class JpaUtil {

    private static EntityManagerFactory emf;

    private JpaUtil() {
        // classe utilitaire, pas d'instanciation
    }

    /** Initialise la factory a partir du persistence-unit "bibliotheque". */
    public static void init() {
        if (emf == null || !emf.isOpen()) {
            emf = Persistence.createEntityManagerFactory("bibliotheque");
        }
    }

    /** Retourne un nouvel EntityManager. L'appelant doit le fermer apres usage. */
    public static EntityManager getEntityManager() {
        if (emf == null || !emf.isOpen()) {
            throw new IllegalStateException(
                "EntityManagerFactory non initialisee. Verifiez que JpaListener est declare.");
        }
        return emf.createEntityManager();
    }

    /** Ferme la factory (appele a l'arret du serveur). */
    public static void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}
