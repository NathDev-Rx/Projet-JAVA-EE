package com.novatech.biblio.web;

import java.io.IOException;
import java.util.List;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.novatech.biblio.dao.LivreDao;
import com.novatech.biblio.model.Livre;

/**
 * Contrôleur web unique de l'application (le "C" de MVC).
 *
 * Toutes les requêtes passent par l'URL /livres ; le paramètre "action"
 * indique ce que l'utilisateur veut faire :
 *
 *   GET  /livres                              -> catalogue complet       (FR-01)
 *   GET  /livres?action=rechercher&motCle=x   -> recherche titre/auteur  (FR-05)
 *   GET  /livres?action=nouveau               -> formulaire vide         (FR-02)
 *   GET  /livres?action=editer&id=3           -> formulaire pré-rempli   (FR-03)
 *   POST /livres  action=ajouter              -> validation + ajout      (FR-02, FR-06)
 *   POST /livres  action=modifier, id=3       -> validation + mise à jour (FR-03, FR-06)
 *   POST /livres  action=supprimer, id=3      -> suppression             (FR-04)
 *
 * Règle suivie : GET pour LIRE (forward vers une JSP), POST pour ÉCRIRE
 * (puis redirect : pattern Post/Redirect/Get).
 *
 * L'URL "" (racine de l'application) est aussi mappée ici : la page
 * d'accueil http://localhost:8080/bibliotheque/ affiche donc le catalogue.
 */
@WebServlet(name = "LivreServlet", urlPatterns = { "/livres", "" })
public class LivreServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** JSP sous WEB-INF : le navigateur ne peut pas les appeler directement. */
    static final String VUE_LISTE = "/WEB-INF/jsp/liste.jsp";
    static final String VUE_FORMULAIRE = "/WEB-INF/jsp/formulaire.jsp";

    /** Clés en session pour les messages "flash" (survivent à UNE redirection). */
    static final String FLASH_MESSAGE = "flash.message";
    static final String FLASH_ERREUR = "flash.erreur";

    /**
     * DAO injecté par le conteneur : LivreDao est un EJB @Stateless,
     * WildFly fournit l'instance et ouvre/valide la transaction
     * à chaque appel de méthode.
     */
    @EJB
    private LivreDao livreDao;

    // ------------------------------------------------------------------
    // GET : lectures (catalogue, recherche, affichage des formulaires)
    // ------------------------------------------------------------------

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        transfererMessagesFlash(request);

        String action = LivreValidator.nettoyer(request.getParameter("action"));

        switch (action) {
            case "":
            case "lister":
                afficherCatalogue(request, response, livreDao.trouverTous(), null);
                break;
            case "rechercher":
                rechercher(request, response);
                break;
            case "nouveau":
                afficherFormulaire(request, response, new Livre(), null);
                break;
            case "editer":
                editer(request, response);
                break;
            case "supprimer":
                // Compatibilité avec un lien <a href="...?action=supprimer&id=..">.
                // La forme recommandée est le formulaire POST (voir la doc).
                supprimer(request, response);
                break;
            default:
                response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        "Action inconnue : " + action);
        }
    }

    // ------------------------------------------------------------------
    // POST : écritures (ajout, modification, suppression)
    // ------------------------------------------------------------------

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Doit être appelé AVANT le premier getParameter, sinon les accents
        // du formulaire sont décodés en ISO-8859-1 ("Ã©" au lieu de "é").
        request.setCharacterEncoding("UTF-8");

        String action = LivreValidator.nettoyer(request.getParameter("action"));

        switch (action) {
            case "ajouter":
                enregistrer(request, response, false);
                break;
            case "modifier":
                enregistrer(request, response, true);
                break;
            case "supprimer":
                supprimer(request, response);
                break;
            default:
                response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        "Action inconnue : " + action);
        }
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    /** FR-05 : recherche partielle, insensible à la casse (le DAO fait LOWER + LIKE). */
    private void rechercher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String motCle = LivreValidator.nettoyer(request.getParameter("motCle"));
        List<Livre> livres = livreDao.rechercher(motCle);
        afficherCatalogue(request, response, livres, motCle);
    }

    /** FR-03 (étape 1) : charge le livre et affiche le formulaire pré-rempli. */
    private void editer(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long id = lireId(request);
        Livre livre = (id == null) ? null : livreDao.trouverParId(id);
        if (livre == null) {
            redirigerVersCatalogue(request, response, null, "Livre introuvable.");
            return;
        }
        afficherFormulaire(request, response, livre, null);
    }

    /**
     * FR-02 / FR-03 (étape 2) + FR-06 : lit le formulaire, valide, puis
     * enregistre. En cas d'erreur, on réaffiche le formulaire avec la saisie
     * et les messages ; RIEN n'est écrit en base.
     */
    private void enregistrer(HttpServletRequest request, HttpServletResponse response,
            boolean modification) throws ServletException, IOException {

        // 1. Lecture des paramètres (toujours des String côté HTTP)
        String titre = LivreValidator.nettoyer(request.getParameter("titre"));
        String auteur = LivreValidator.nettoyer(request.getParameter("auteur"));
        String anneeTexte = LivreValidator.nettoyer(request.getParameter("anneePublication"));

        // 2. Reconstruction d'un objet Livre avec la saisie
        Livre livre = new Livre();
        livre.setTitre(titre);
        livre.setAuteur(auteur);
        livre.setAnneePublication(LivreValidator.convertirAnnee(anneeTexte));

        // 3. En modification : le livre doit exister (sinon merge() en créerait un nouveau)
        if (modification) {
            Long id = lireId(request);
            if (id == null || livreDao.trouverParId(id) == null) {
                redirigerVersCatalogue(request, response, null, "Livre introuvable.");
                return;
            }
            livre.setId(id);
        }

        // 4. Validation FR-06
        List<String> erreurs = LivreValidator.valider(titre, auteur, anneeTexte);
        if (!erreurs.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("anneeSaisie", anneeTexte);
            afficherFormulaire(request, response, livre, erreurs);
            return;
        }

        // 5. Écriture en base (transaction gérée par l'EJB LivreDao)
        livreDao.enregistrer(livre);

        // 6. Post/Redirect/Get
        redirigerVersCatalogue(request, response,
                modification ? "Le livre a été modifié." : "Le livre a été ajouté.", null);
    }

    /** FR-04 : la confirmation est demandée côté navigateur, ici on supprime. */
    private void supprimer(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Long id = lireId(request);
        boolean supprime = (id != null) && livreDao.supprimer(id);
        if (supprime) {
            redirigerVersCatalogue(request, response, "Le livre a été supprimé.", null);
        } else {
            redirigerVersCatalogue(request, response, null, "Livre introuvable.");
        }
    }

    // ------------------------------------------------------------------
    // Outils internes
    // ------------------------------------------------------------------

    private void afficherCatalogue(HttpServletRequest request, HttpServletResponse response,
            List<Livre> livres, String motCle) throws ServletException, IOException {
        request.setAttribute("livres", livres);
        request.setAttribute("motCle", motCle);
        request.getRequestDispatcher(VUE_LISTE).forward(request, response);
    }

    private void afficherFormulaire(HttpServletRequest request, HttpServletResponse response,
            Livre livre, List<String> erreurs) throws ServletException, IOException {
        request.setAttribute("livre", livre);
        request.setAttribute("erreurs", erreurs);
        request.getRequestDispatcher(VUE_FORMULAIRE).forward(request, response);
    }

    /** Lit le paramètre "id" ; renvoie null s'il est absent ou n'est pas un nombre. */
    private Long lireId(HttpServletRequest request) {
        String texte = LivreValidator.nettoyer(request.getParameter("id"));
        try {
            return texte.isEmpty() ? null : Long.valueOf(texte);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Mémorise un message en session puis redirige vers le catalogue.
     * Après une redirection, les attributs de REQUÊTE sont perdus : c'est
     * pourquoi on passe par la session ("message flash").
     */
    private void redirigerVersCatalogue(HttpServletRequest request, HttpServletResponse response,
            String message, String erreur) throws IOException {
        HttpSession session = request.getSession();
        if (message != null) {
            session.setAttribute(FLASH_MESSAGE, message);
        }
        if (erreur != null) {
            session.setAttribute(FLASH_ERREUR, erreur);
        }
        response.sendRedirect(request.getContextPath() + "/livres");
    }

    /** Déplace les messages flash de la session vers la requête (affichage unique). */
    private void transfererMessagesFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        request.setAttribute("message", session.getAttribute(FLASH_MESSAGE));
        request.setAttribute("erreur", session.getAttribute(FLASH_ERREUR));
        session.removeAttribute(FLASH_MESSAGE);
        session.removeAttribute(FLASH_ERREUR);
    }
}
