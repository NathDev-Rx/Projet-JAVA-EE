# Base de données MariaDB

Le script `schema.sql` prépare le schéma dédié `bibliotheque_novatech` et la table `livre`. Il n'est pas exécuté automatiquement par l'application. Vérifiez l'instance et choisissez un compte MariaDB dédié avant de l'exécuter vous-même.

## Connexion à WildFly

La persistence unit `BibliothequePU` attend la datasource JTA `java:/jdbc/BibliothequeDS`.

1. Installez le pilote MariaDB JDBC dans WildFly comme module (ou via le mécanisme de déploiement de pilote prévu par votre installation), puis déclarez-le comme driver `mariadb`. N'ajoutez pas le JAR du pilote à `WEB-INF/lib`.
2. Dans la console CLI de WildFly, configurez la datasource avec une URL correspondant à votre serveur :

```text
/subsystem=datasources/data-source=BibliothequeDS:add(jndi-name="java:/jdbc/BibliothequeDS",driver-name="mariadb",connection-url="jdbc:mariadb://localhost:3306/bibliotheque_novatech",user-name="VOTRE_UTILISATEUR",password="VOTRE_MOT_DE_PASSE",enabled=true,jta=true)
```

Remplacez les paramètres d'accès par ceux d'un compte dédié, limitez ses privilèges au schéma de l'application et gardez le mot de passe hors du dépôt Git. Selon la version du pilote/module, configurez le nom exact du driver déclaré dans WildFly.

3. Testez la connexion depuis l'administration WildFly ou sa CLI :

```text
/subsystem=datasources/data-source=BibliothequeDS:test-connection-in-pool
```

La création de la datasource et l'exécution de `schema.sql` sont des opérations séparées : aucune ne se produit au démarrage de l'application. Le mapping JPA ne demande pas la création ou la suppression automatique des tables.
