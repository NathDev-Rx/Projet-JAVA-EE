package com.novatech.biblio.web;

import com.novatech.biblio.dao.JpaUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Listener de cycle de vie de l'application web.
 *
 * - Au demarrage : initialise l'EntityManagerFactory (JpaUtil.init()).
 * - A l'arret   : ferme proprement la factory (JpaUtil.close()).
 *
 * L'annotation @WebListener evite de declarer le listener dans web.xml.
 */
@WebListener
public class JpaListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("[Bibliotheque] Initialisation de JPA...");
        JpaUtil.init();
        System.out.println("[Bibliotheque] JPA initialisee avec succes.");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("[Bibliotheque] Fermeture de JPA...");
        JpaUtil.close();
        System.out.println("[Bibliotheque] JPA fermee.");
    }
}
