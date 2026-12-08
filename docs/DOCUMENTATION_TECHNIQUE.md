# Documentation Technique Complete
# Bibliotheque NovaTech - Application Web Java EE

**Parties documentees : Front-end / Interface et Infrastructure / Outils**
**Auteur :** Kassamba (IdrissXZero7)
**Date :** Decembre 2026

---

## Table des matieres

1. [Presentation du projet](#1-presentation-du-projet)
2. [Architecture globale de l'application](#2-architecture-globale-de-lapplication)
3. [Environnement technique](#3-environnement-technique)
4. [Arborescence du projet](#4-arborescence-du-projet)
5. [PARTIE 1 - Infrastructure / Outils](#5-partie-1---infrastructure--outils)
   - 5.1 pom.xml (Maven)
   - 5.2 persistence.xml (JPA)
   - 5.3 JpaUtil.java
   - 5.4 JpaListener.java
   - 5.5 EncodingFilter.java
   - 5.6 web.xml
6. [PARTIE 2 - Front-end / Interface](#6-partie-2---front-end--interface)
   - 6.1 liste.jsp
   - 6.2 formulaire.jsp
   - 6.3 style.css
7. [Flux de donnees entre les couches](#7-flux-de-donnees-entre-les-couches)
8. [Contrat d'interface avec les autres parties](#8-contrat-dinterface-avec-les-autres-parties)
9. [Guide de deploiement](#9-guide-de-deploiement)
10. [Guide de compilation (Maven)](#10-guide-de-compilation-maven)
11. [Erreurs courantes et solutions](#11-erreurs-courantes-et-solutions)
12. [Ecarts avec le TP original](#12-ecarts-avec-le-tp-original)

---

## 1. Presentation du projet

NovaTech Services possede une bibliotheque interne dont le catalogue est actuellement gere dans un tableur partage. L'objectif est de developper une application web Java EE pour centraliser la gestion des ouvrages.

### Fonctionnalites obligatoires

| ID    | Fonctionnalite       | Description                                                              |
|-------|----------------------|--------------------------------------------------------------------------|
| FR-01 | Consulter le catalogue | Afficher les livres dans un tableau : ID, titre, auteur, annee          |
| FR-02 | Ajouter              | Saisir un livre et l'enregistrer apres validation                       |
| FR-03 | Modifier             | Charger un livre existant, modifier ses infos, enregistrer              |
| FR-04 | Supprimer            | Confirmer puis supprimer le livre choisi                                |
| FR-05 | Rechercher           | Recherche partielle, insensible a la casse, par titre ou auteur        |
| FR-06 | Valider              | Titre obligatoire (100 car. max), auteur obligatoire (60 car. max), annee obligatoire et entiere |

### Hors perimetre

Pas d'authentification, comptes/roles, emprunts, retours, lecteurs, reservations, penalites, pagination, statistiques, export, ni tableau de bord.

---

## 2. Architecture globale de l'application

L'application suit une architecture **MVC (Modele-Vue-Controleur)** classique Java EE :

```
┌─────────────────────────────────────────────────────────────────┐
│                        NAVIGATEUR                                │
│  (l'utilisateur interagit avec les pages HTML)                   │
└──────────────────────────┬──────────────────────────────────────┘
                           │ Requete HTTP (GET/POST)
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                 COUCHE PRESENTATION (Front-end)                  │
│                                                                  │
│  liste.jsp        : affiche le tableau du catalogue              │
│  formulaire.jsp   : affiche le formulaire ajout/modification     │
│  style.css        : mise en forme visuelle                       │
│                                                                  │
│  → Les JSP sont sous WEB-INF/jsp/ (non accessibles directement) │
│  → Elles recoivent les donnees via des attributs de requete      │
└──────────────────────────┬──────────────────────────────────────┘
                           │ forward / redirect
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                COUCHE CONTROLEUR (Back-end)                       │
│                                                                  │
│  LivreServlet.java : recoit les requetes HTTP, determine         │
│                      l'action, appelle le DAO, transmet les      │
│                      donnees aux JSP                             │
│  EncodingFilter.java : force UTF-8 sur toutes les requetes       │
└──────────────────────────┬──────────────────────────────────────┘
                           │ appels Java
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                COUCHE MODELE                                     │
│                                                                  │
│  Livre.java : entite JPA representant un livre                   │
│               (id, titre, auteur, anneePublication)              │
└──────────────────────────┬──────────────────────────────────────┘
                           │ utilise
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              COUCHE ACCES AUX DONNEES (DAO)                      │
│                                                                  │
│  LivreDao.java : operations CRUD via EntityManager               │
│  JpaUtil.java  : fournit les EntityManager                       │
└──────────────────────────┬──────────────────────────────────────┘
                           │ JPQL / SQL via Hibernate
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              BASE DE DONNEES                                     │
│                                                                  │
│  MySQL 9.1.0 (WAMP) — base : bibliotheque — table : livre       │
└─────────────────────────────────────────────────────────────────┘
```

### Repartition des responsabilites dans l'equipe

| Partie                 | Responsable | Composants                                              |
|------------------------|-------------|----------------------------------------------------------|
| **Front-end / Interface**  | Kassamba    | liste.jsp, formulaire.jsp, style.css                     |
| **Infrastructure / Outils**| Kassamba    | pom.xml, persistence.xml, JpaUtil, JpaListener, EncodingFilter, web.xml |
| Back-end / Serveur     | Coequipier  | LivreServlet.java                                        |
| Modele                 | Coequipier  | Livre.java (entite JPA)                                  |
| Acces aux donnees      | Coequipier  | LivreDao.java                                            |
| Base de donnees        | Coequipier  | Creation de la base MySQL `bibliotheque`                 |

---

## 3. Environnement technique

### Versions installees (environnement reel)

| Outil       | Version installee                | Remarque                              |
|-------------|----------------------------------|---------------------------------------|
| OS          | Windows 11 Pro 10.0.26300        |                                       |
| JDK         | 21.0.13 (Eclipse Adoptium)       | JAVA_HOME configure                   |
| Maven       | 3.10.1                           |                                       |
| WildFly     | 42.0.0.Final                     | Jakarta EE 10 (utilise `jakarta.*`)   |
| MySQL       | 9.1.0 (WAMP64)                   |                                       |
| MariaDB     | 11.5.2 (WAMP64, disponible)      |                                       |
| Eclipse     | Enterprise Java and Web Developers|                                       |

### Ecart avec le TP original

| Element        | TP original       | Environnement reel    | Impact                                    |
|----------------|-------------------|-----------------------|-------------------------------------------|
| JDK            | JDK 8             | JDK 21                | Aucun impact (retrocompatible)            |
| WildFly        | 13.0.0.Final      | 42.0.0.Final          | **Majeur** : impose `jakarta.*` au lieu de `javax.*` |
| API            | Java EE 7 (`javax.*`) | Jakarta EE 10 (`jakarta.*`) | Tous les imports doivent utiliser `jakarta.*` |
| Maven          | 3.9.9             | 3.10.1                | Aucun impact                              |
| MySQL          | MySQL classique   | MySQL 9.1.0           | Connecteur `mysql-connector-j` v8.3.0     |

> **Important :** WildFly 42 ne supporte **plus** les packages `javax.servlet.*` ni `javax.persistence.*`.
> Tout le code doit utiliser `jakarta.servlet.*` et `jakarta.persistence.*`.

---

## 4. Arborescence du projet

```
Projet-JAVA-EE/
├── pom.xml                                          ← Configuration Maven (build, dependances)
├── docs/
│   └── DOCUMENTATION_TECHNIQUE.md                   ← Ce fichier
├── src/main/java/com/novatech/biblio/
│   ├── model/
│   │   └── Livre.java                               ← [Coequipier] Entite JPA
│   ├── dao/
│   │   ├── JpaUtil.java                             ← [Kassamba] Utilitaire EntityManagerFactory
│   │   └── LivreDao.java                            ← [Coequipier] Operations CRUD
│   └── web/
│       ├── LivreServlet.java                        ← [Coequipier] Controleur HTTP
│       ├── JpaListener.java                         ← [Kassamba] Listener cycle de vie JPA
│       └── EncodingFilter.java                      ← [Kassamba] Filtre UTF-8
├── src/main/resources/
│   └── META-INF/
│       └── persistence.xml                          ← [Kassamba] Configuration JPA/Hibernate
├── src/main/webapp/
│   ├── css/
│   │   └── style.css                                ← [Kassamba] Feuille de style
│   └── WEB-INF/
│       ├── web.xml                                  ← [Kassamba] Descripteur web
│       └── jsp/
│           ├── liste.jsp                            ← [Kassamba] Page du catalogue
│           └── formulaire.jsp                       ← [Kassamba] Page du formulaire
└── target/
    └── bibliotheque.war                             ← Livrable genere par Maven
```

---

## 5. PARTIE 1 - Infrastructure / Outils

### 5.1 pom.xml - Configuration Maven

**Chemin :** `pom.xml` (racine du projet)

**Role :** Fichier de configuration Maven. Il definit l'identite du projet, le type de packaging, les dependances et les plugins de compilation.

#### Structure expliquee

```xml
<groupId>com.novatech</groupId>        <!-- Organisation -->
<artifactId>bibliotheque</artifactId>   <!-- Nom du projet -->
<version>1.0-SNAPSHOT</version>         <!-- Version en developpement -->
<packaging>war</packaging>              <!-- Produit un fichier .war -->
```

- **`packaging war`** : Maven produit un fichier `bibliotheque.war` deployable sur WildFly. Un WAR (Web Application Archive) contient les classes compilees, les JSP, le CSS, les librairies et les fichiers de configuration.

#### Dependances

| Dependance              | GroupId                    | Version | Scope      | Role                                              |
|-------------------------|----------------------------|---------|------------|----------------------------------------------------|
| Jakarta EE 10 API       | `jakarta.platform`         | 10.0.0  | `provided` | API Servlet, JPA, JSTL — fournie par WildFly       |
| MySQL Connector/J       | `com.mysql`                | 8.3.0   | `compile`  | Pilote JDBC pour se connecter a MySQL              |

**Pourquoi `provided` pour Jakarta EE ?**
WildFly 42 embarque deja ces API. Le scope `provided` signifie : "utilise cette dependance pour compiler, mais ne l'inclus pas dans le WAR car le serveur la fournit". Cela evite les conflits de classes.

**Pourquoi `compile` (par defaut) pour MySQL Connector ?**
WildFly ne fournit pas le pilote MySQL. Il doit etre inclus dans le WAR (`WEB-INF/lib/mysql-connector-j-8.3.0.jar`).

#### Plugins

| Plugin                       | Version | Role                                                   |
|------------------------------|---------|--------------------------------------------------------|
| `maven-war-plugin`          | 3.4.0   | Construit le fichier WAR                               |
| `maven-compiler-plugin`     | 3.13.0  | Compile le code Java avec JDK 21, encodage UTF-8       |

#### Proprietes

```xml
<project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>  <!-- Encodage des fichiers source -->
<maven.compiler.source>21</maven.compiler.source>                   <!-- Version Java source -->
<maven.compiler.target>21</maven.compiler.target>                   <!-- Version Java cible -->
```

#### Commandes Maven essentielles

```bash
mvn clean compile      # Compile les sources
mvn clean package      # Compile + genere target/bibliotheque.war
mvn clean install      # Compile + package + installe dans le repo local
```

---

### 5.2 persistence.xml - Configuration JPA

**Chemin :** `src/main/resources/META-INF/persistence.xml`

**Role :** Fichier de configuration de JPA (Java Persistence API). Il definit comment l'application se connecte a la base de donnees et comment Hibernate (l'implementation JPA) se comporte.

#### Concepts cles

- **JPA (Java Persistence API)** : standard Java pour faire le lien entre des objets Java et des tables SQL. Au lieu d'ecrire du SQL manuellement, on manipule des objets Java et JPA les traduit en requetes SQL.
- **Hibernate** : l'implementation de JPA utilisee. WildFly 42 embarque Hibernate 6.x.
- **Persistence Unit** : un bloc de configuration nomme ("bibliotheque") qui regroupe les entites et les parametres de connexion.
- **RESOURCE_LOCAL** : les transactions sont gerees manuellement dans le code (par le DAO), et non par le serveur.

#### Parametres de connexion

| Propriete                              | Valeur                                             | Explication                                |
|----------------------------------------|----------------------------------------------------|--------------------------------------------|
| `jakarta.persistence.jdbc.url`         | `jdbc:mysql://localhost:3306/bibliotheque?...`      | URL de connexion a la base MySQL           |
| `jakarta.persistence.jdbc.user`        | `root`                                             | Utilisateur MySQL (WAMP par defaut)        |
| `jakarta.persistence.jdbc.password`    | *(vide)*                                           | Mot de passe (vide par defaut sur WAMP)    |
| `jakarta.persistence.jdbc.driver`      | `com.mysql.cj.jdbc.Driver`                         | Classe du pilote JDBC MySQL 8+             |

#### Parametres Hibernate

| Propriete                   | Valeur                             | Explication                                              |
|-----------------------------|------------------------------------|----------------------------------------------------------|
| `hibernate.dialect`         | `org.hibernate.dialect.MySQLDialect` | Indique a Hibernate de generer du SQL pour MySQL        |
| `hibernate.hbm2ddl.auto`   | `update`                           | Hibernate cree/met a jour les tables automatiquement     |
| `hibernate.show_sql`        | `true`                             | Affiche les requetes SQL dans la console (debug)         |
| `hibernate.format_sql`      | `true`                             | Formate les requetes SQL pour plus de lisibilite         |

#### Parametres de l'URL JDBC

| Parametre               | Valeur  | Explication                                            |
|--------------------------|---------|--------------------------------------------------------|
| `useSSL`                | `false` | Pas de chiffrement SSL (environnement local)           |
| `allowPublicKeyRetrieval`| `true` | Autorise la recuperation de cle publique (MySQL 8+)    |
| `characterEncoding`     | `UTF-8` | Encodage des donnees echangees (accents)               |
| `serverTimezone`        | `UTC`   | Fuseau horaire explicite (evite une erreur MySQL 8+)   |

#### Entite declaree

```xml
<class>com.novatech.biblio.model.Livre</class>
```
Cela indique a JPA que la classe `Livre` est une entite a mapper sur une table de la base.

#### Prerequis

La base de donnees `bibliotheque` doit exister dans MySQL **avant** le deploiement :
```sql
CREATE DATABASE IF NOT EXISTS bibliotheque
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```
La table `livre` sera creee automatiquement par Hibernate (`hbm2ddl.auto=update`).

---

### 5.3 JpaUtil.java - Utilitaire EntityManagerFactory

**Chemin :** `src/main/java/com/novatech/biblio/dao/JpaUtil.java`
**Package :** `com.novatech.biblio.dao`

**Role :** Classe utilitaire qui gere le cycle de vie de l'`EntityManagerFactory` (EMF). L'EMF est un objet lourd a creer (il lit la config, se connecte a la base, prepare Hibernate). On n'en cree qu'**un seul** pour toute l'application.

#### Methodes

| Methode                | Acces           | Description                                                              |
|------------------------|-----------------|--------------------------------------------------------------------------|
| `init()`               | `public static` | Cree l'EMF a partir du persistence-unit "bibliotheque"                   |
| `getEntityManager()`   | `public static` | Retourne un **nouvel** EntityManager. L'appelant doit le fermer ensuite  |
| `close()`              | `public static` | Ferme l'EMF (appele a l'arret du serveur)                                |

#### Pattern utilise

C'est un **Singleton statique** : une seule instance d'EMF partagee par toute l'application. Le constructeur est prive pour empecher l'instanciation.

#### Cycle de vie

```
Demarrage serveur → JpaListener.contextInitialized() → JpaUtil.init()
                                                          └→ Persistence.createEntityManagerFactory("bibliotheque")

Requete utilisateur → LivreDao → JpaUtil.getEntityManager()
                                   └→ emf.createEntityManager()  ← un EM par operation

Arret serveur → JpaListener.contextDestroyed() → JpaUtil.close()
                                                    └→ emf.close()
```

#### Point important

**Chaque appel a `getEntityManager()` cree un nouvel EntityManager.** L'appelant (le DAO) est responsable de le fermer dans un bloc `finally` pour eviter les fuites de connexions.

---

### 5.4 JpaListener.java - Listener du cycle de vie

**Chemin :** `src/main/java/com/novatech/biblio/web/JpaListener.java`
**Package :** `com.novatech.biblio.web`

**Role :** Detecte le demarrage et l'arret de l'application web pour initialiser et fermer JPA au bon moment.

#### Concepts cles

- **`ServletContextListener`** : interface Jakarta EE. Une classe qui l'implemente est notifiee quand l'application web demarre (`contextInitialized`) et quand elle s'arrete (`contextDestroyed`).
- **`@WebListener`** : annotation qui enregistre automatiquement le listener aupres du serveur. Pas besoin de le declarer dans `web.xml`.

#### Methodes

| Methode                 | Evenement declencheur        | Action                       |
|-------------------------|------------------------------|------------------------------|
| `contextInitialized()`  | Deploiement du WAR           | Appelle `JpaUtil.init()`     |
| `contextDestroyed()`    | Arret/redeploiement du WAR   | Appelle `JpaUtil.close()`    |

#### Messages dans la console

Lors du deploiement, vous verrez dans la console WildFly :
```
[Bibliotheque] Initialisation de JPA...
[Bibliotheque] JPA initialisee avec succes.
```

Lors de l'arret :
```
[Bibliotheque] Fermeture de JPA...
[Bibliotheque] JPA fermee.
```

---

### 5.5 EncodingFilter.java - Filtre d'encodage UTF-8

**Chemin :** `src/main/java/com/novatech/biblio/web/EncodingFilter.java`
**Package :** `com.novatech.biblio.web`

**Role :** Intercepte **toutes** les requetes HTTP et force l'encodage UTF-8 sur la requete et la reponse. Sans ce filtre, les caracteres accentues saisis dans les formulaires (e, a, e, etc.) seraient corrompus.

#### Concepts cles

- **`Filter`** : interface Jakarta EE. Un filtre intercepte les requetes avant qu'elles atteignent la Servlet et les reponses avant qu'elles soient envoyees au navigateur.
- **`FilterChain`** : represente la chaine de traitement. `chain.doFilter()` passe au filtre suivant ou a la Servlet.
- **`URL Pattern /*`** : le filtre s'applique a **toutes** les URL de l'application.

#### Flux

```
Navigateur → EncodingFilter (force UTF-8) → LivreServlet → JSP → Navigateur
```

#### Declaration dans web.xml

```xml
<filter>
    <filter-name>encodingFilter</filter-name>
    <filter-class>com.novatech.biblio.web.EncodingFilter</filter-class>
</filter>
<filter-mapping>
    <filter-name>encodingFilter</filter-name>
    <url-pattern>/*</url-pattern>
</filter-mapping>
```

---

### 5.6 web.xml - Descripteur de deploiement

**Chemin :** `src/main/webapp/WEB-INF/web.xml`

**Role :** Fichier de configuration XML de l'application web. Il declare la page d'accueil et le filtre d'encodage.

#### Elements configures

| Element            | Valeur                                      | Role                                                |
|--------------------|---------------------------------------------|-----------------------------------------------------|
| `display-name`     | `Bibliotheque NovaTech`                     | Nom affiche dans la console WildFly                 |
| `welcome-file`     | `livres`                                    | Page d'accueil : redirige vers `/livres` (la servlet) |
| `filter`           | `EncodingFilter` sur `/*`                   | Applique UTF-8 a toutes les requetes                |

#### Namespace Jakarta EE 10

```xml
<web-app xmlns="https://jakarta.ee/xml/ns/jakartaee" version="6.0">
```
Le namespace est `jakartaee` (pas `javaee`) car nous sommes sur WildFly 42 / Jakarta EE 10.

---

## 6. PARTIE 2 - Front-end / Interface

### 6.1 liste.jsp - Page du catalogue

**Chemin :** `src/main/webapp/WEB-INF/jsp/liste.jsp`

**Role :** Affiche le catalogue complet des livres dans un tableau HTML, avec une barre de recherche et des boutons d'action.

#### Pourquoi sous WEB-INF ?

Les fichiers places dans `WEB-INF/` ne sont **pas directement accessibles** par URL. L'utilisateur ne peut pas taper `http://localhost:8080/bibliotheque/WEB-INF/jsp/liste.jsp`. Seule la Servlet peut faire un `forward` vers ces pages. C'est une bonne pratique de securite : toutes les requetes passent par le controleur.

#### Directives JSP

```jsp
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
```
- `contentType` : type MIME envoye au navigateur (HTML, UTF-8)
- `pageEncoding` : encodage du fichier JSP lui-meme

```jsp
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
```
- Importe la bibliotheque **JSTL Core** (Jakarta Tags). Le prefixe `c` permet d'utiliser `<c:if>`, `<c:forEach>`, `<c:choose>`, etc.
- **Attention :** avec Jakarta EE 10 l'URI est `jakarta.tags.core` (et non `http://java.sun.com/jsp/jstl/core` comme dans le TP original).

#### Attributs de requete attendus (fournis par LivreServlet)

| Attribut    | Type               | Description                                        | Obligatoire |
|-------------|--------------------|----------------------------------------------------|-------------|
| `livres`    | `List<Livre>`      | Liste des livres a afficher                        | Oui         |
| `message`   | `String`           | Message de succes (ex: "Livre ajoute avec succes") | Non         |
| `erreur`    | `String`           | Message d'erreur                                   | Non         |
| `motCle`    | `String`           | Mot-cle de la recherche en cours                   | Non         |

#### Composants de la page

**1. Zone de messages**
```jsp
<c:if test="${not empty message}">
    <div class="alert alert-success">${message}</div>
</c:if>
```
Affiche un bandeau vert si un message de succes est present.

**2. Barre de recherche**
- Formulaire GET vers `/livres?action=rechercher&motCle=...`
- Champ texte avec placeholder
- Bouton "Tout afficher" visible uniquement quand une recherche est active

**3. Bouton "Ajouter un livre"**
- Lien GET vers `/livres?action=nouveau`
- La Servlet redirigera vers `formulaire.jsp` vide

**4. Tableau du catalogue**

| Colonne | Propriete Livre      | Largeur | Alignement |
|---------|----------------------|---------|------------|
| ID      | `livre.id`           | 60px    | Centre     |
| Titre   | `livre.titre`        | Auto    | Gauche     |
| Auteur  | `livre.auteur`       | Auto    | Gauche     |
| Annee   | `livre.anneePublication` | 90px | Centre     |
| Actions | Boutons              | 180px   | Centre     |

**5. Boutons d'action par ligne**
- **Modifier** : lien GET vers `/livres?action=editer&id={id}` (bouton orange)
- **Supprimer** : lien GET vers `/livres?action=supprimer&id={id}` (bouton rouge) avec `confirm()` JavaScript

**6. Etat vide**
Si la liste est vide, un message "Aucun livre trouve" s'affiche au lieu du tableau.

**7. Compteur**
En bas du tableau : `X livre(s) affiche(s)`.

#### Actions HTTP declenchees par cette page

| Element           | Methode | URL                                    | Parametre `action` |
|-------------------|---------|----------------------------------------|--------------------|
| Recherche         | GET     | `/livres?action=rechercher&motCle=...` | `rechercher`       |
| Tout afficher     | GET     | `/livres`                              | *(aucun)*          |
| Ajouter           | GET     | `/livres?action=nouveau`               | `nouveau`          |
| Modifier          | GET     | `/livres?action=editer&id=X`           | `editer`           |
| Supprimer         | GET     | `/livres?action=supprimer&id=X`        | `supprimer`        |

---

### 6.2 formulaire.jsp - Page d'ajout / modification

**Chemin :** `src/main/webapp/WEB-INF/jsp/formulaire.jsp`

**Role :** Affiche un formulaire HTML pour ajouter un nouveau livre ou modifier un livre existant. La meme page sert aux deux cas grace a un test conditionnel sur `livre.id`.

#### Logique de detection ajout / modification

```jsp
<c:choose>
    <c:when test="${not empty livre.id}">
        <!-- Mode modification : livre.id existe -->
        <input type="hidden" name="action" value="modifier">
        <input type="hidden" name="id" value="${livre.id}">
    </c:when>
    <c:otherwise>
        <!-- Mode ajout : pas d'id -->
        <input type="hidden" name="action" value="ajouter">
    </c:otherwise>
</c:choose>
```

- **Ajout** : la Servlet transmet un objet `Livre` vide (sans `id`). Le formulaire envoie `action=ajouter`.
- **Modification** : la Servlet transmet un `Livre` existant (avec `id`). Le formulaire envoie `action=modifier` et `id=X`.

#### Attributs de requete attendus (fournis par LivreServlet)

| Attribut   | Type            | Description                                     | Obligatoire |
|------------|-----------------|--------------------------------------------------|-------------|
| `livre`    | `Livre`         | Objet livre (vide pour ajout, rempli pour modif) | Oui         |
| `erreurs`  | `List<String>`  | Liste des messages d'erreur de validation        | Non         |

#### Champs du formulaire

| Champ             | Type HTML       | Name                | Validation                        | Placeholder          |
|-------------------|-----------------|---------------------|-----------------------------------|----------------------|
| Titre             | `text`          | `titre`             | Obligatoire, maxlength=100        | "Titre de l'ouvrage" |
| Auteur            | `text`          | `auteur`            | Obligatoire, maxlength=60         | "Nom de l'auteur"    |
| Annee publication | `number`        | `anneePublication`  | Obligatoire, nombre entier        | "ex: 2024"           |

**Note :** L'attribut `novalidate` sur le `<form>` desactive la validation HTML5 native du navigateur. La validation est faite cote serveur (dans la Servlet) pour plus de fiabilite.

#### Affichage des erreurs de validation

```jsp
<c:if test="${not empty erreurs}">
    <div class="alert alert-error">
        <strong>Veuillez corriger les erreurs suivantes :</strong>
        <ul>
            <c:forEach var="e" items="${erreurs}">
                <li>${e}</li>
            </c:forEach>
        </ul>
    </div>
</c:if>
```

Les erreurs sont affichees sous forme de liste a puces dans un bandeau rouge. Les valeurs saisies sont conservees dans les champs (grace a `value="${livre.titre}"`) pour que l'utilisateur n'ait pas a tout retaper.

#### Actions HTTP declenchees

| Cas          | Methode | URL                        | Parametres POST                              |
|--------------|---------|----------------------------|----------------------------------------------|
| Ajout        | POST    | `/livres`                  | `action=ajouter`, `titre`, `auteur`, `anneePublication` |
| Modification | POST    | `/livres`                  | `action=modifier`, `id`, `titre`, `auteur`, `anneePublication` |
| Annuler      | GET     | `/livres`                  | *(retour au catalogue)*                      |

---

### 6.3 style.css - Feuille de style

**Chemin :** `src/main/webapp/css/style.css`

**Role :** Mise en forme visuelle de toute l'application. Un seul fichier CSS est utilise par les deux JSP.

#### Charte graphique

| Element                    | Couleur          | Code      |
|----------------------------|------------------|-----------|
| Fond de page               | Gris clair       | `#f4f6f9` |
| Titres / en-tete tableau   | Bleu marine      | `#2c3e50` |
| Bouton principal           | Bleu marine      | `#2c3e50` |
| Bouton recherche           | Bleu             | `#3498db` |
| Bouton modifier            | Orange           | `#f39c12` |
| Bouton supprimer           | Rouge            | `#e74c3c` |
| Bouton secondaire/annuler  | Gris             | `#95a5a6` |
| Alerte succes              | Vert clair       | `#d4edda` |
| Alerte erreur              | Rouge clair      | `#f8d7da` |
| Texte principal            | Gris fonce       | `#333333` |

#### Sections CSS

| Section          | Classes principales                    | Description                              |
|------------------|----------------------------------------|------------------------------------------|
| Reset            | `*`                                    | Reset des marges et padding              |
| Layout           | `.container`                           | Conteneur centre, 960px max              |
| Header           | `header`, `.subtitle`                  | En-tete avec titre et sous-titre         |
| Alertes          | `.alert`, `.alert-success`, `.alert-error` | Bandeaux de messages                |
| Recherche        | `.search-bar`, `.search-input`         | Barre de recherche flexbox               |
| Boutons          | `.btn`, `.btn-primary`, `.btn-edit`, `.btn-delete`, `.btn-small` | Tous les styles de boutons |
| Tableau          | `.table-catalogue`, `.col-id`, `.col-annee`, `.col-actions` | Tableau zebré avec hover         |
| Etat vide        | `.empty-state`                         | Message quand le catalogue est vide      |
| Formulaire       | `.form-livre`, `.form-group`, `.hint`, `.required` | Formulaire avec labels et indices |

#### Particularites

- **Responsive** : `flex-wrap: wrap` sur la barre de recherche, `min-width: 200px` sur le champ
- **Effets hover** : changement de couleur sur les boutons et les lignes du tableau
- **Zebrage** : lignes paires du tableau en gris clair (`nth-child(even)`)
- **Focus** : halo bleu sur les champs de saisie en focus

---

## 7. Flux de donnees entre les couches

### Exemple 1 : Consultation du catalogue (FR-01)

```
1. Navigateur         → GET /livres
2. EncodingFilter     → force UTF-8
3. LivreServlet.doGet → action = null → appelle LivreDao.listerTous()
4. LivreDao           → JpaUtil.getEntityManager() → JPQL "SELECT l FROM Livre l"
5. Hibernate          → SQL "SELECT * FROM livre" → MySQL
6. MySQL              → retourne les lignes
7. LivreDao           → retourne List<Livre> a la Servlet
8. LivreServlet       → request.setAttribute("livres", liste)
                       → forward vers /WEB-INF/jsp/liste.jsp
9. liste.jsp          → <c:forEach> genere le tableau HTML
10. Navigateur        → affiche la page
```

### Exemple 2 : Ajout d'un livre (FR-02)

```
1. Navigateur         → GET /livres?action=nouveau
2. LivreServlet.doGet → cree un Livre vide
                       → forward vers /WEB-INF/jsp/formulaire.jsp

3. Navigateur         → affiche le formulaire vide
4. Utilisateur        → remplit les champs, clique "Ajouter"

5. Navigateur         → POST /livres (action=ajouter, titre=..., auteur=..., annee=...)
6. EncodingFilter     → force UTF-8
7. LivreServlet.doPost→ lit les parametres
                       → valide (titre, auteur, annee)
                       → si erreurs : forward vers formulaire.jsp avec erreurs
                       → si OK : appelle LivreDao.ajouter(livre)
8. LivreDao           → EntityManager.persist(livre) + transaction commit
9. LivreServlet       → redirect vers /livres (avec message de succes)
10. Navigateur        → GET /livres → affiche le catalogue mis a jour
```

### Exemple 3 : Recherche (FR-05)

```
1. Navigateur         → GET /livres?action=rechercher&motCle=java
2. LivreServlet.doGet → appelle LivreDao.rechercher("java")
3. LivreDao           → JPQL : WHERE LOWER(titre) LIKE '%java%' OR LOWER(auteur) LIKE '%java%'
4. LivreServlet       → setAttribute("livres", resultats)
                       → setAttribute("motCle", "java")
                       → forward vers liste.jsp
5. liste.jsp          → affiche les resultats + bouton "Tout afficher"
```

---

## 8. Contrat d'interface avec les autres parties

Ce contrat definit les conventions que les coequipiers doivent respecter pour que toutes les parties fonctionnent ensemble.

### 8.1 Ce que LivreServlet doit fournir aux JSP

**Pour liste.jsp :**
```java
request.setAttribute("livres", listeDeLivres);     // List<Livre>  — obligatoire
request.setAttribute("message", "Livre ajoute...");  // String       — optionnel
request.setAttribute("erreur", "Erreur...");         // String       — optionnel
request.setAttribute("motCle", motCle);              // String       — optionnel
request.getRequestDispatcher("/WEB-INF/jsp/liste.jsp").forward(request, response);
```

**Pour formulaire.jsp :**
```java
request.setAttribute("livre", unLivre);              // Livre        — obligatoire (vide ou rempli)
request.setAttribute("erreurs", listeErreurs);       // List<String> — optionnel
request.getRequestDispatcher("/WEB-INF/jsp/formulaire.jsp").forward(request, response);
```

### 8.2 Ce que les JSP envoient a LivreServlet

**Parametres GET (via liens et recherche) :**
- `action` : `rechercher`, `nouveau`, `editer`, `supprimer`
- `motCle` : texte de recherche
- `id` : identifiant du livre

**Parametres POST (via formulaire) :**
- `action` : `ajouter` ou `modifier`
- `id` : identifiant du livre (uniquement pour `modifier`)
- `titre` : titre du livre
- `auteur` : auteur du livre
- `anneePublication` : annee de publication

### 8.3 Ce que l'entite Livre doit exposer

Les JSP accedent aux proprietes du livre via Expression Language (`${livre.titre}`), ce qui appelle les getters :

| Propriete EL              | Getter attendu               | Type     |
|---------------------------|------------------------------|----------|
| `${livre.id}`             | `getId()`                    | `Long`   |
| `${livre.titre}`          | `getTitre()`                 | `String` |
| `${livre.auteur}`         | `getAuteur()`                | `String` |
| `${livre.anneePublication}` | `getAnneePublication()`    | `int`    |

### 8.4 Ce que le DAO doit utiliser de JpaUtil

```java
EntityManager em = JpaUtil.getEntityManager();
try {
    // ... operations JPA ...
} finally {
    em.close();  // TOUJOURS fermer l'EntityManager
}
```

Pour les operations d'ecriture (ajouter, modifier, supprimer) :
```java
EntityManager em = JpaUtil.getEntityManager();
try {
    em.getTransaction().begin();
    // ... persist / merge / remove ...
    em.getTransaction().commit();
} catch (Exception e) {
    if (em.getTransaction().isActive()) em.getTransaction().rollback();
    throw e;
} finally {
    em.close();
}
```

---

## 9. Guide de deploiement

### Prerequis

1. **MySQL demarre** (via WAMP64)
2. **Base `bibliotheque` creee** :
   ```sql
   CREATE DATABASE IF NOT EXISTS bibliotheque
       CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
3. **WildFly 42 demarre** :
   ```bash
   cd C:\Users\Kassamba\Documents\Codex\WildFly\wildfly-42.0.0.Final
   bin\standalone.bat
   ```

### Deploiement

**Option 1 : Copie du WAR (recommande)**
```bash
mvn clean package
cp target/bibliotheque.war C:\Users\Kassamba\Documents\Codex\WildFly\wildfly-42.0.0.Final\standalone\deployments\
```

**Option 2 : Via la console d'administration WildFly**
1. Ouvrir http://localhost:9990
2. Deployments → Add → Upload → selectionner `target/bibliotheque.war`

### Verification

- Page d'accueil : http://localhost:8080/bibliotheque/
- Catalogue : http://localhost:8080/bibliotheque/livres
- Console WildFly : verifier les messages `[Bibliotheque] JPA initialisee avec succes.`

---

## 10. Guide de compilation (Maven)

### Compilation simple

```bash
cd C:\Users\Kassamba\Documents\Codex\Eclipse\workspace\Projet-JAVA-EE
mvn clean compile
```

**Resultat attendu :** `BUILD SUCCESS`

### Generation du WAR

```bash
mvn clean package
```

**Resultat attendu :**
- `BUILD SUCCESS`
- Fichier `target/bibliotheque.war` genere

### Contenu du WAR

```
bibliotheque.war
├── css/style.css
├── META-INF/
├── WEB-INF/
│   ├── web.xml
│   ├── classes/
│   │   ├── com/novatech/biblio/dao/JpaUtil.class
│   │   ├── com/novatech/biblio/dao/LivreDao.class
│   │   ├── com/novatech/biblio/model/Livre.class
│   │   ├── com/novatech/biblio/web/EncodingFilter.class
│   │   ├── com/novatech/biblio/web/JpaListener.class
│   │   ├── com/novatech/biblio/web/LivreServlet.class
│   │   └── META-INF/persistence.xml
│   ├── jsp/
│   │   ├── liste.jsp
│   │   └── formulaire.jsp
│   └── lib/
│       └── mysql-connector-j-8.3.0.jar
```

---

## 11. Erreurs courantes et solutions

| Erreur | Cause probable | Solution |
|--------|---------------|----------|
| `ClassNotFoundException: com.mysql.cj.jdbc.Driver` | Pilote MySQL absent du WAR | Verifier que `mysql-connector-j` est en scope `compile` dans le pom.xml |
| `PersistenceException: No Persistence provider` | Hibernate non trouve | WildFly 42 embarque Hibernate ; verifier que `persistence.xml` est dans `src/main/resources/META-INF/` |
| `Unknown database 'bibliotheque'` | Base non creee | Executer `CREATE DATABASE bibliotheque` dans MySQL |
| `Access denied for user 'root'` | Mot de passe MySQL incorrect | Modifier `jakarta.persistence.jdbc.password` dans `persistence.xml` |
| Accents corrompus (?????) | Encodage manquant | Verifier que `EncodingFilter` est declare dans `web.xml` et que les JSP ont `pageEncoding="UTF-8"` |
| `javax.servlet.ServletException` | Mauvais import (javax au lieu de jakarta) | Remplacer tous les `javax.*` par `jakarta.*` |
| JSP accessible directement par URL | JSP hors de WEB-INF | Verifier que les JSP sont sous `WEB-INF/jsp/` |
| `IllegalStateException: EntityManagerFactory non initialisee` | JpaListener non detecte | Verifier l'annotation `@WebListener` sur JpaListener |
| `Communications link failure` | MySQL non demarre | Demarrer WAMP64 et verifier le port 3306 |
| `Table 'bibliotheque.livre' doesn't exist` | Table pas encore creee | Au premier deploiement, `hbm2ddl.auto=update` la cree automatiquement. Verifier que l'entite `Livre.java` est correcte |

---

## 12. Ecarts avec le TP original

| Point                | TP original                        | Notre implementation                  | Justification                                                |
|----------------------|------------------------------------|---------------------------------------|--------------------------------------------------------------|
| Namespace API        | `javax.*`                          | `jakarta.*`                           | WildFly 42 impose Jakarta EE 10                              |
| Taglib JSTL URI      | `http://java.sun.com/jsp/jstl/core`| `jakarta.tags.core`                   | Nouvelle URI avec Jakarta EE 10                              |
| web.xml namespace    | `http://xmlns.jcp.org/xml/ns/javaee` | `https://jakarta.ee/xml/ns/jakartaee` | WildFly 42 / Servlet 6.0                                   |
| persistence.xml      | `http://xmlns.jcp.org/xml/ns/persistence` | `https://jakarta.ee/xml/ns/persistence` | JPA 3.0 (Jakarta)                                      |
| JDK                  | 8                                  | 21                                    | Retrocompatible, aucun impact fonctionnel                    |
| WildFly              | 13.0.0.Final                       | 42.0.0.Final                          | Version disponible sur la machine                            |
| MySQL Connector      | `mysql-connector-java 5.1.48`      | `mysql-connector-j 8.3.0`            | Compatible avec MySQL 9.1.0 ; nouveau nom d'artefact         |
| Hibernate            | 5.4.9.Final                        | 6.x (fourni par WildFly 42)          | Fourni automatiquement par le serveur                        |
| Filtre UTF-8         | Non mentionne dans le TP           | `EncodingFilter` ajoute              | Necessaire pour les accents dans les formulaires POST        |

---

*Fin de la documentation technique.*
*Projet Bibliotheque NovaTech — Parties Front-end/Interface et Infrastructure/Outils.*
