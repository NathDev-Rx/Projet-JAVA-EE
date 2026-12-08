# Base de données MariaDB

Le script `schema.sql` prépare le schéma dédié `bibliotheque_novatech` et la table `livre`. Il n'est pas exécuté automatiquement par l'application. Vérifiez l'instance et choisissez un compte MariaDB dédié avant de l'exécuter vous-même.

## Connexion à WildFly

La persistence unit `BibliothequePU` attend la datasource JTA `java:/jdbc/BibliothequeDS`.

1. Le pilote MariaDB Connector/J 4.0.0 est fourni à WildFly comme déploiement JDBC (`mariadb-java-client-4.0.0.jar`). N'ajoutez pas le JAR du pilote à `WEB-INF/lib`. Pour une autre installation, déployez un pilote compatible Java 21 et indiquez son nom exact au driver WildFly.
2. Dans la console CLI de WildFly, configurez la datasource avec une URL correspondant à votre serveur :

```text
/subsystem=datasources/data-source=BibliothequeDS:add(jndi-name="java:/jdbc/BibliothequeDS",driver-name="mariadb-java-client-4.0.0.jar",connection-url="jdbc:mariadb://127.0.0.1:3307/bibliotheque_novatech",user-name="VOTRE_UTILISATEUR",password="VOTRE_MOT_DE_PASSE",enabled=true,jta=true)
```

Remplacez les paramètres d'accès par ceux d'un compte dédié, limitez ses privilèges au schéma de l'application et gardez le mot de passe hors du dépôt Git. Selon la version du pilote/module, configurez le nom exact du driver déclaré dans WildFly.

3. Testez la connexion depuis l'administration WildFly ou sa CLI :

```text
/subsystem=datasources/data-source=BibliothequeDS:test-connection-in-pool
```

La création de la datasource et l'exécution de `schema.sql` sont des opérations séparées : aucune ne se produit au démarrage de l'application. Le mapping JPA ne demande pas la création ou la suppression automatique des tables.


## Instance locale configurée

Sur le poste de développement, le service NovaTechMariaDB écoute sur 127.0.0.1:3307; le schéma `bibliotheque_novatech` et la table `livre` ont été créés. Le compte `bibliotheque_app` reçoit uniquement les droits SELECT, INSERT, UPDATE et DELETE sur ce schéma. WildFly 42 utilise `java:/jdbc/BibliothequeDS`. Les identifiants locaux restent hors du dépôt Git.
