package com.novatech.biblio.dao;

import java.util.List;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

import com.novatech.biblio.model.Livre;

/** Accès transactionnel aux livres avec le contexte géré par le serveur. */
@Stateless
public class LivreDao {

    @PersistenceContext(unitName = "BibliothequePU")
    private EntityManager entityManager;

    public List<Livre> trouverTous() {
        return entityManager.createQuery(
                "SELECT l FROM Livre l ORDER BY l.id", Livre.class)
                .getResultList();
    }

    public Livre trouverParId(Long id) {
        if (id == null) {
            return null;
        }
        return entityManager.find(Livre.class, id);
    }

    /** Recherche partielle insensible à la casse sur titre et auteur. */
    public List<Livre> rechercher(String terme) {
        if (terme == null || terme.trim().isEmpty()) {
            return trouverTous();
        }

        TypedQuery<Livre> query = entityManager.createQuery(
                "SELECT l FROM Livre l "
                + "WHERE LOWER(l.titre) LIKE :terme "
                + "OR LOWER(l.auteur) LIKE :terme ORDER BY l.id",
                Livre.class);
        query.setParameter("terme", "%" + terme.trim().toLowerCase() + "%");
        return query.getResultList();
    }

    /** Insère un livre neuf ou met à jour un livre détaché. */
    public Livre enregistrer(Livre livre) {
        if (livre == null) {
            throw new IllegalArgumentException("Le livre est obligatoire.");
        }
        if (livre.getId() == null) {
            entityManager.persist(livre);
            return livre;
        }
        return entityManager.merge(livre);
    }

    /** @return true si un livre existant a été supprimé. */
    public boolean supprimer(Long id) {
        Livre livre = trouverParId(id);
        if (livre == null) {
            return false;
        }
        entityManager.remove(livre);
        return true;
    }
}