# Documentation Back-end / Serveur — Bibliothèque NovaTech

**Partie :** Back-end / serveur (Servlet, contrôleur, validation, traitement des requêtes)
**Branche Git :** `backend/serveur`
**Fichiers dont je suis responsable :**

| Fichier | Rôle |
|---|---|
| `src/main/java/com/novatech/biblio/web/LivreServlet.java` | Le contrôleur : reçoit toutes les requêtes `/livres`, choisit l'action, appelle le DAO, envoie vers la bonne JSP ou redirige. |
| `src/main/java/com/novatech/biblio/web/LivreValidator.java` | Les règles de validation FR-06 (titre, auteur, année). |
| `pom.xml` | Construction Maven du `target/bibliotheque.war`. |

Les autres fichiers présents sur la branche viennent des coéquipiers (voir §9) : ils sont là pour que la branche **compile et tourne seule**.

---

## 1. Ce que fait le back-end, en une phrase

> Le navigateur ne parle jamais directement à la base ni aux JSP : il envoie une requête HTTP à **`LivreServlet`**, qui lit les paramètres, **valide**, demande au **DAO** de lire/écrire en base, puis **forward** vers une JSP (pour afficher) ou **redirige** (après une écriture).

C'est le **C** de l'architecture **MVC** :

| Lettre | Qui | Fichier |
|---|---|---|
| **M**odèle | l'objet manipulé | `Livre.java` (entité JPA) |
| **V**ue | ce qu'on affiche | `liste.jsp`, `formulaire.jsp` |
| **C**ontrôleur | qui décide quoi faire | **`LivreServlet.java`** ← ma partie |

---

## 2. Schéma : comment une action traverse l'application

```
 Navigateur
    │  GET /bibliotheque/livres?action=rechercher&motCle=hugo
    ▼
 WildFly (conteneur de servlets)
    │  trouve la servlet grâce à @WebServlet("/livres")
    ▼
 LivreServlet.doGet()
    │  1. lit action = "rechercher", motCle = "hugo"
    │  2. appelle livreDao.rechercher("hugo")
    ▼
 LivreDao (EJB @Stateless)  ── JPQL ──►  Hibernate ── SQL ──► MySQL/MariaDB
    │  renvoie une List<Livre>
    ▼
 LivreServlet
    │  3. request.setAttribute("livres", liste)
    │  4. forward vers /WEB-INF/jsp/liste.jsp
    ▼
 liste.jsp  →  génère le HTML  →  Navigateur
```

Pour un **ajout** :

```
 formulaire.jsp ──POST action=ajouter, titre, auteur, anneePublication──► LivreServlet.doPost()
      ├─ validation KO → forward formulaire.jsp avec "erreurs" (rien en base, code HTTP 400)
      └─ validation OK → livreDao.enregistrer(livre) → message flash en session
                        → redirect 302 vers /livres → GET → liste.jsp affiche "Le livre a été ajouté."
```

---

## 3. Le « contrat » de la servlet (table des routes)

Une seule URL, `/livres` ; le paramètre `action` dit quoi faire.

| Méthode | Paramètres | Action | Résultat | Exigence |
|---|---|---|---|---|
| GET | *(aucun)* ou `action=lister` | catalogue complet | forward `liste.jsp` | FR-01 |
| GET | `action=rechercher&motCle=...` | recherche titre/auteur | forward `liste.jsp` | FR-05 |
| GET | `action=nouveau` | formulaire vide | forward `formulaire.jsp` | FR-02 |
| GET | `action=editer&id=N` | formulaire pré-rempli | forward `formulaire.jsp` (ou redirect + « Livre introuvable. ») | FR-03 |
| POST | `action=ajouter`, `titre`, `auteur`, `anneePublication` | valider + insérer | redirect `/livres` ou formulaire avec erreurs | FR-02, FR-06 |
| POST | `action=modifier`, `id`, `titre`, `auteur`, `anneePublication` | valider + mettre à jour | redirect `/livres` ou formulaire avec erreurs | FR-03, FR-06 |
| POST | `action=supprimer`, `id` | supprimer | redirect `/livres` | FR-04 |
| GET | `action=supprimer&id=N` | idem (compatibilité avec un simple lien) | redirect `/livres` | FR-04 |
| GET/POST | autre `action` | — | erreur **400** « Action inconnue » | — |

La racine `http://localhost:8080/bibliotheque/` affiche aussi le catalogue, car la servlet est mappée sur `""` (voir §4.1).

**Attributs que la servlet place dans la requête pour les JSP :**

| Attribut | Type | Utilisé par | Contenu |
|---|---|---|---|
| `livres` | `List<Livre>` | `liste.jsp` | livres à afficher |
| `motCle` | `String` | `liste.jsp` | mot-clé recherché (pour le réafficher) |
| `message` | `String` | `liste.jsp` | message de succès (vient du flash) |
| `erreur` | `String` | `liste.jsp` | message d'erreur (vient du flash) |
| `livre` | `Livre` | `formulaire.jsp` | livre à éditer, ou la saisie à corriger |
| `erreurs` | `List<String>` | `formulaire.jsp` | erreurs de validation |
| `anneeSaisie` | `String` | `formulaire.jsp` | l'année *telle que tapée* (ex. « abc ») pour la réafficher |

Ces noms ont été choisis pour correspondre **exactement** aux JSP de la branche `frontend/Interface`.

---

## 4. `LivreServlet.java` expliqué bloc par bloc

### 4.1 Déclaration

```java
@WebServlet(name = "LivreServlet", urlPatterns = { "/livres", "" })
public class LivreServlet extends HttpServlet {
```

- **`HttpServlet`** : classe de l'API Servlet. On hérite d'elle et on redéfinit `doGet` (requêtes GET) et `doPost` (requêtes POST). Le conteneur (WildFly) appelle la bonne méthode selon la méthode HTTP.
- **`@WebServlet`** : déclare la servlet et ses URL **sans `web.xml`** (possible depuis Servlet 3.0).
  - `"/livres"` → `http://localhost:8080/bibliotheque/livres`
  - `""` (chaîne vide) → pattern spécial qui correspond **exactement à la racine** de l'application (`/bibliotheque/`). C'est notre page d'accueil.
- **`serialVersionUID`** : `HttpServlet` est `Serializable` ; on fixe l'identifiant de version pour éviter un avertissement. Sans importance fonctionnelle.
- **Une seule instance** : le conteneur crée **une seule** instance de la servlet, partagée par toutes les requêtes en parallèle (un thread par requête). C'est pourquoi la servlet **n'a pas d'attribut qui change** (pas de « livre courant » en champ) : tout passe par des variables locales et la requête. Le seul champ, `livreDao`, est un proxy EJB, sûr en multi-thread.

### 4.2 Les constantes

```java
static final String VUE_LISTE = "/WEB-INF/jsp/liste.jsp";
static final String VUE_FORMULAIRE = "/WEB-INF/jsp/formulaire.jsp";
static final String FLASH_MESSAGE = "flash.message";
static final String FLASH_ERREUR = "flash.erreur";
```

- Les JSP sont **sous `WEB-INF`** : tout ce qui est dans `WEB-INF` est **inaccessible directement** depuis le navigateur (`/bibliotheque/WEB-INF/jsp/liste.jsp` → 404). On est donc obligé de passer par la servlet, qui prépare les données. Exigence de la checklist du sujet.

### 4.3 L'injection du DAO

```java
@EJB
private LivreDao livreDao;
```

- `LivreDao` (branche `AccesDonnees/baseDeDonnee`) est un **EJB `@Stateless`**. On ne fait **pas** `new LivreDao()` : avec `new`, WildFly ne s'occuperait pas de l'objet, l'`EntityManager` (`@PersistenceContext`) resterait `null` → `NullPointerException`.
- Avec **`@EJB`**, WildFly injecte un *proxy* : à chaque appel de méthode du DAO, il **ouvre une transaction**, fournit l'`EntityManager`, puis **valide (commit)** ou **annule (rollback)** si une exception survient, et ferme l'`EntityManager`. C'est ce qui répond au point « EntityManager fermés et transactions d'écriture correctes » de la checklist.
- **Si l'équipe choisit plutôt la version `JpaUtil` (DAO classe simple)**, il suffit de remplacer ces deux lignes par :
  ```java
  private final LivreDao livreDao = new LivreDao();
  ```
  Le reste de la servlet ne change pas, tant que le DAO garde les mêmes méthodes (§6).

### 4.4 `doGet` : les lectures

```java
request.setCharacterEncoding("UTF-8");
transfererMessagesFlash(request);
String action = LivreValidator.nettoyer(request.getParameter("action"));
switch (action) { case "": case "lister": ... case "rechercher": ... }
```

- `request.getParameter("x")` renvoie **toujours une `String`**, ou **`null`** si le paramètre est absent. `nettoyer()` transforme `null` en `""` et enlève les espaces : on peut alors faire un `switch` sans risque de `NullPointerException` (un `switch` sur `null` plante).
- Le `switch` sur une `String` est possible depuis Java 7.
- `transfererMessagesFlash` : voir §4.8.

### 4.5 `doPost` : les écritures

- `request.setCharacterEncoding("UTF-8")` **doit être appelé avant le premier `getParameter`**. Sinon le corps du formulaire est décodé en ISO-8859-1 et « Misérables » devient « MisÃ©rables » en base. (Le filtre `EncodingFilter` du front fait la même chose pour toute l'appli ; l'appeler aussi ici rend la servlet autonome. L'appeler deux fois est sans effet.)

### 4.6 `enregistrer(...)` : ajout et modification (FR-02, FR-03, FR-06)

Étapes, dans l'ordre :

1. **Lecture** des paramètres `titre`, `auteur`, `anneePublication` (nettoyés).
2. **Construction** d'un `Livre` avec la saisie. L'année est convertie par `LivreValidator.convertirAnnee` (renvoie `null` si ce n'est pas un entier).
3. **Si modification** : on lit l'`id` et on **vérifie que le livre existe** (`trouverParId`). Pourquoi ? `enregistrer` du DAO appelle `merge()` ; un `merge()` sur un id qui n'existe plus **créerait un nouveau livre** au lieu d'échouer. On évite ce piège → message « Livre introuvable. ».
4. **Validation** avec `LivreValidator.valider(...)`. Si erreurs :
   - code HTTP **400** (Bad Request : la requête du client est invalide) ;
   - on remet le `livre` (la saisie) et la liste `erreurs` dans la requête ;
   - **forward** vers `formulaire.jsp` → l'utilisateur voit ses valeurs et les erreurs ;
   - **`return`** : on n'arrive jamais à l'appel du DAO → **rien n'est écrit**.
5. **Écriture** : `livreDao.enregistrer(livre)` (`persist` si `id == null`, sinon `merge`).
6. **Redirection** vers `/livres` avec un message flash.

### 4.7 `supprimer(...)` (FR-04)

- La **confirmation** est faite côté navigateur (`confirm('Supprimer ce livre ?')` dans le formulaire de `liste.jsp`).
- Côté serveur : lecture de l'id, `livreDao.supprimer(id)` qui renvoie `true`/`false`. Le `&&` court-circuit évite d'appeler le DAO si l'id est invalide.
- On supprime **par id**, donc toujours le bon livre (point de la checklist).

### 4.8 Forward vs Redirect, et les messages « flash »

| | **forward** | **redirect** |
|---|---|---|
| Code | `request.getRequestDispatcher(jsp).forward(req, resp)` | `response.sendRedirect(url)` |
| Où ça se passe | **dans le serveur**, même requête | le serveur répond **302**, le navigateur fait une **nouvelle** requête GET |
| URL dans le navigateur | ne change pas | change |
| Attributs de requête | **conservés** | **perdus** (nouvelle requête) |
| Quand on l'utilise | pour **afficher** (GET, ou erreur de validation) | **après une écriture réussie** |

**Pourquoi rediriger après un POST ? (pattern Post/Redirect/Get, PRG)** : si on faisait un forward après l'ajout, l'URL resterait celle du POST ; un **F5** renverrait le formulaire et **ajouterait le livre une deuxième fois**. Avec la redirection, F5 ne fait que relire le catalogue.

**Problème :** après la redirection, l'attribut de requête `message` est perdu. **Solution : le message flash.**
- `redirigerVersCatalogue` stocke le message **en session** (`flash.message` / `flash.erreur`) ;
- au GET suivant, `transfererMessagesFlash` le **copie dans la requête** (attributs `message` / `erreur`) puis le **retire de la session** → il s'affiche **une seule fois**.
- `request.getSession(false)` : récupère la session **sans en créer** une si elle n'existe pas.

### 4.9 `lireId(...)`

Convertit le paramètre `id` en `Long`. Renvoie `null` si absent ou non numérique (`?id=abc`) au lieu de laisser une `NumberFormatException` produire une erreur 500. Le type est `Long` car l'entité `Livre` a un `id` de type `Long` (colonne `BIGINT`).

---

## 5. `LivreValidator.java` expliqué (FR-06)

| Règle | Code | Message |
|---|---|---|
| titre obligatoire | `titre.isEmpty()` (après `trim`) | « Le titre est obligatoire. » |
| titre ≤ 100 | `longueur(titre) > TITRE_MAX` | « Le titre ne doit pas dépasser 100 caractères. » |
| auteur obligatoire | `auteur.isEmpty()` | « L'auteur est obligatoire. » |
| auteur ≤ 60 | `longueur(auteur) > AUTEUR_MAX` | « L'auteur ne doit pas dépasser 60 caractères. » |
| année obligatoire | `anneeTexte.isEmpty()` | « L'année de publication est obligatoire. » |
| année entière | `convertirAnnee(...) == null` | « L'année de publication doit être un nombre entier. » |

Points à savoir expliquer :

- **Pourquoi `final` + constructeur `private` ?** Classe utilitaire : que des méthodes `static`, on ne doit pas l'instancier.
- **Pourquoi valider des `String` ?** Tout ce qui arrive en HTTP est du texte. On valide le texte brut **avant** de le convertir ; ainsi on distingue « champ vide » de « pas un nombre ».
- **Pourquoi `trim()` ?** Un titre composé uniquement d'espaces doit être refusé comme vide.
- **`Integer.valueOf("2020.5")`** lance `NumberFormatException` → on renvoie `null` → erreur « doit être un nombre entier ». Idem pour `"abc"` ou un nombre trop grand pour un `int` (> 2 147 483 647).
- **`codePointCount` au lieu de `length()`** : en Java, un emoji occupe 2 `char` ; `length()` le compterait 2 fois. MySQL `VARCHAR(100)` en utf8mb4 compte les vrais caractères. `codePointCount` compte comme la base.
- **Pourquoi valider côté serveur alors que le HTML a `required` / `maxlength` ?** Le contrôle du navigateur se contourne facilement (outils développeur, `curl`, formulaire `novalidate`). **Seule la validation serveur est fiable.** Le HTML ne sert qu'au confort de l'utilisateur.
- **Et les annotations `@NotBlank`, `@Size` de `Livre` ?** C'est une **2ᵉ barrière** (Bean Validation, vérifiée par Hibernate avant l'insertion). Notre validateur passe avant et produit des messages en français propres ; les annotations protègent la base si quelqu'un appelle le DAO sans passer par la servlet.
- **Pas de borne sur l'année** (ex. 0 ou 3000 acceptés) : le sujet dit seulement « obligatoire et entière » ; ajouter une borne serait une fonctionnalité hors périmètre sans accord.

---

## 6. Ce que le back-end attend des autres parties (dépendances)

**Du DAO (`com.novatech.biblio.dao.LivreDao`) :**

| Méthode | Utilisée pour |
|---|---|
| `List<Livre> trouverTous()` | FR-01 |
| `List<Livre> rechercher(String terme)` | FR-05 — doit être partielle et insensible à la casse (`LOWER(...) LIKE '%terme%'`) ; si terme vide → tout |
| `Livre trouverParId(Long id)` | FR-03, vérifier l'existence ; `null` si introuvable |
| `Livre enregistrer(Livre livre)` | FR-02 / FR-03 (`persist` si id null, sinon `merge`) |
| `boolean supprimer(Long id)` | FR-04 ; `false` si introuvable |

**Du modèle (`com.novatech.biblio.model.Livre`) :** getters/setters `id` (`Long`), `titre`, `auteur`, `anneePublication` (`Integer`), constructeur sans argument.

**Des JSP :** utiliser les attributs du §3 et envoyer les paramètres du §3.

---

## 7. Outils, versions et choix techniques

| Élément | Valeur | Pourquoi |
|---|---|---|
| API | `javax:javaee-api:8.0` (`provided`) | Le sujet impose `javax.*`. 8.0 au lieu de 7.0 car `Livre` utilise `@NotBlank` (n'existe qu'en Bean Validation 2.0 / Java EE 8). `provided` = fournie par le serveur, pas embarquée dans le WAR. |
| JSTL | `javax.servlet:jstl:1.2` (`provided`) | Pour `c:forEach`, `c:out`, `fn:escapeXml` dans les JSP ; fournie par WildFly. |
| Java | `maven.compiler.release=8` | Code compatible JDK 8 (sujet). Compile aussi avec un JDK 21. |
| `finalName` | `bibliotheque` | Produit `target/bibliotheque.war` → contexte `/bibliotheque`. |
| `failOnMissingWebXml=false` | | Pas besoin de `web.xml` : tout est en annotations. |
| Serveur | WildFly **13** (sujet) ou **26.1.3** (installé dans `java-ee-env`) | Ce sont des serveurs **`javax.*`**. |

**Attention, WildFly 42 (dans `JavaEE-2026`) est en `jakarta.*`** : un WAR `javax.*` n'y fonctionne pas tel quel (`ClassNotFoundException: javax.servlet...`). Le sujet interdit `jakarta.*` ; il faut donc déployer sur WildFly 26 (déjà installé dans `Documents\Codex\java-ee-env\tools\wildfly`) ou WildFly 13.

---

## 8. Construire, déployer, tester

### 8.1 Construire

```powershell
cd C:\Users\natha\Documents\Codex\JavaEE-2026\workspace\Projet-JAVA-EE
mvn clean package
# -> target\bibliotheque.war
```

Dans Eclipse : clic droit sur le projet → **Run As → Maven build...** → Goals : `clean package`.

### 8.2 Prérequis côté serveur (partie base de données / infra)

`persistence.xml` attend une datasource **JTA** nommée **`java:/jdbc/BibliothequeDS`** dans WildFly (voir `database/README.md` sur la branche `AccesDonnees/baseDeDonnee`) et la table `livre` créée par `database/schema.sql`.

### 8.3 Déployer

Copier `target\bibliotheque.war` dans `wildfly-26.1.3.Final\standalone\deployments\`, puis ouvrir `http://localhost:8080/bibliotheque/`.

### 8.4 Scénarios de test (tous rejoués avec succès, voir §8.5)

| # | Test | Résultat attendu |
|---|---|---|
| 1 | GET `/bibliotheque/` | 200, catalogue |
| 2 | GET `/bibliotheque/livres` | 200, catalogue (vide au départ : « Aucun livre trouve. ») |
| 3 | POST ajouter `Les Misérables / Victor Hugo / 1862` | 302 → catalogue avec « Le livre a été ajouté. », accents corrects |
| 4 | POST ajouter titre vide, année `abc` | 400, formulaire avec « Le titre est obligatoire. » et « …nombre entier. », **rien en base** |
| 5 | POST ajouter titre de 101 caractères | 400, « …100 caractères. » |
| 6 | POST ajouter auteur de 61 caractères | 400, « …60 caractères. » |
| 7 | POST ajouter année `2020.5` | 400, « …nombre entier. » |
| 8 | GET `?action=rechercher&motCle=HUGO` | trouve « Victor Hugo » (insensible à la casse) |
| 9 | GET `?action=rechercher&motCle=misé` | trouve « Les Misérables » (partiel) |
| 10 | GET `?action=editer&id=1` | formulaire pré-rempli |
| 11 | POST modifier id=1, année 1863 | 302, catalogue mis à jour, « Le livre a été modifié. » |
| 12 | POST modifier id=999 | 302, « Livre introuvable. », aucun livre créé |
| 13 | POST supprimer id=1 | 302, « Le livre a été supprimé. », livre absent |
| 14 | GET `?action=editer&id=abc` | 302, « Livre introuvable. » (pas d'erreur 500) |
| 15 | GET `?action=nimportequoi` | 400 « Action inconnue » |
| 16 | GET `/bibliotheque/WEB-INF/jsp/liste.jsp` | 404 (JSP protégées) |
| 17 | Titre `<script>alert(1)</script>` | affiché comme du texte, pas exécuté |
| 18 | F5 après un ajout | ne recrée pas le livre (PRG) |

> **Piège rencontré pendant les tests :** sous Windows, `curl --data-urlencode "titre=Misérables"` envoie le « é » en cp1252 et non en UTF-8 : le serveur reçoit un caractère invalide (« Mis�rables »). Ce n'est **pas** un bug de l'application ; avec un vrai navigateur, ou en envoyant les octets UTF-8 (`titre=Les%20Mis%C3%A9rables`), tout est correct.

Exemple de test en ligne de commande :

```bash
curl -i -c c.txt -b c.txt -X POST http://localhost:8080/bibliotheque/livres \
     --data-urlencode "action=ajouter" --data-urlencode "titre=Les Misérables" \
     --data-urlencode "auteur=Victor Hugo" --data-urlencode "anneePublication=1862"
```

### 8.5 Comment j'ai testé

Sur une **copie isolée** de WildFly 26.1.3 + JDK 8 (dans un dossier temporaire, ton serveur et ta base n'ont pas été touchés), avec une datasource **H2 en mémoire** déclarée sous le même nom JNDI `java:/jdbc/BibliothequeDS`. Le WAR testé est exactement celui produit par `mvn clean package`. Le passage à MySQL/MariaDB ne change rien côté servlet : seule la datasource change.

### 8.6 Erreurs courantes

| Symptôme | Cause | Solution |
|---|---|---|
| 404 sur `/bibliotheque/livres` | WAR non déployé, ou déployé sous un autre nom | vérifier `standalone/deployments/bibliotheque.war.deployed` |
| `ClassNotFoundException: javax.servlet...` | WAR `javax` déployé sur WildFly 27+ (jakarta) | utiliser WildFly 26 ou 13 |
| Échec de déploiement « `jboss.naming.context.java.jdbc.BibliothequeDS` missing » | datasource non créée dans WildFly | créer la datasource (§8.2) |
| Accents « Ã© » en base | `setCharacterEncoding` appelé trop tard, ou base pas en utf8mb4 | voir §4.5 ; `schema.sql` crée la base en utf8mb4 |
| `NullPointerException` dans le DAO | DAO créé avec `new` alors que c'est un EJB | utiliser `@EJB` (§4.3) |
| `<c:forEach>` affiché tel quel | taglib absente / mauvaise URI | `uri="http://java.sun.com/jsp/jstl/core"` en `javax` |
| Erreur 500 « Table 'livre' doesn't exist » | script `schema.sql` non exécuté | exécuter le script dans la bonne base |

---

## 9. Intégration avec les branches des coéquipiers (à discuter en équipe)

Pour que ma branche compile et soit testable seule, j'y ai ajouté :

| Fichier | Origine | Modifié ? |
|---|---|---|
| `model/Livre.java` | `AccesDonnees/baseDeDonnee` | **non** (copie identique → pas de conflit au merge) |
| `dao/LivreDao.java` | `AccesDonnees/baseDeDonnee` | **non** |
| `META-INF/persistence.xml` | `AccesDonnees/baseDeDonnee` | **non** |
| `css/style.css` | `frontend/Interface` | **non** |
| `jsp/liste.jsp`, `jsp/formulaire.jsp` | `frontend/Interface` | **oui**, voir ci-dessous |

**Modifications faites dans les JSP (à proposer au responsable du front) :**

1. **Taglib** : `uri="jakarta.tags.core"` → `uri="http://java.sun.com/jsp/jstl/core"`. L'URI `jakarta.tags.core` n'existe qu'en Jakarta EE 10 ; en `javax` (imposé par le sujet) les balises `c:` ne seraient pas interprétées.
2. **Échappement HTML** (`c:out`, `fn:escapeXml`) : sans lui, un titre comme `<script>...</script>` s'exécuterait dans la page (faille **XSS**).
3. **Bouton Supprimer** transformé en petit formulaire **POST** : l'ancien lien faisait `confirm('Supprimer le livre : ${livre.titre} ?')`. Avec un titre contenant une apostrophe (« L'Étranger »), le JavaScript devient invalide, `confirm` n'est jamais appelé et **le livre est supprimé sans confirmation**. De plus, une suppression ne doit pas passer par un GET (un lien peut être préchargé ou suivi par un robot). La servlet accepte quand même le GET pour rester compatible.
4. **Année** : champ en `type="text"` et réaffichage de la saisie (`anneeSaisie`) : avec `type="number"`, le navigateur bloque ou vide les saisies non entières, et on ne pouvait pas montrer l'erreur serveur.

**Incohérences entre branches à régler en équipe :**

- `outils/infrastructure` et `frontend/Interface` utilisent **`jakarta.*`** et Java 21 / WildFly 42, ce que le sujet **interdit** (« Aucun … Jakarta EE », « javax.* », WildFly 13).
- Deux façons d'accéder à la base coexistent : `LivreDao` en **EJB + JTA** (`BibliothequePU`, datasource WildFly) d'un côté, **`JpaUtil` + `RESOURCE_LOCAL`** (unité `bibliotheque`, Hibernate embarqué) de l'autre. Il faut en garder **une**. Le sujet décrit la version `JpaUtil/JpaListener` ; la servlet s'adapte à l'une ou l'autre en changeant une ligne (§4.3).
- Nom de la base : `bibliotheque_novatech` (schema.sql) vs `bibliotheque` (persistence.xml de l'infra) vs `bibliotheque` (sujet).

---

## 10. Questions qu'on peut te poser (et réponses)

**Q : Quel est le rôle d'une servlet ?**
R : C'est une classe Java exécutée par le serveur qui reçoit une requête HTTP (`HttpServletRequest`) et produit une réponse (`HttpServletResponse`). Ici elle joue le rôle de contrôleur : elle ne fait ni HTML (c'est la JSP) ni SQL (c'est le DAO), elle orchestre.

**Q : Différence entre `doGet` et `doPost` ?**
R : `doGet` traite les requêtes GET (lecture, paramètres dans l'URL, peut être mis en favori, rejoué sans danger). `doPost` traite les POST (envoi d'un formulaire qui modifie des données, paramètres dans le corps). On lit avec GET, on écrit avec POST.

**Q : Pourquoi une seule servlet avec un paramètre `action` ?**
R : Architecture simple du sujet (une `LivreServlet`). Tout le CRUD d'un livre est regroupé ; le `switch` choisit la méthode privée. Alternative : une servlet par action (`/livres/ajouter`…), plus de classes pour le même résultat.

**Q : Qui crée l'objet `LivreServlet` ?**
R : WildFly, une seule fois (au premier appel), grâce à `@WebServlet`. Il appelle ensuite `service()`, qui redirige vers `doGet`/`doPost`. Comme l'instance est partagée entre tous les utilisateurs, pas de champ modifiable dedans.

**Q : Qu'est-ce que `request.setAttribute` ? Différence avec `getParameter` ?**
R : `getParameter` lit ce que **le navigateur a envoyé** (toujours `String`). `setAttribute` dépose un **objet Java** dans la requête pour que **la JSP** le lise avec `${nom}`.

**Q : Pourquoi les JSP sont dans `WEB-INF` ?**
R : Le contenu de `WEB-INF` n'est pas servi directement. On force le passage par la servlet, qui prépare les données ; sinon la JSP s'afficherait vide ou planterait.

**Q : Forward ou redirect ?** → §4.8. Forward = interne, garde les attributs, pour afficher. Redirect = 302, nouvelle requête, après une écriture (PRG, évite le double envoi au F5).

**Q : Comment le message « Le livre a été ajouté » survit-il à la redirection ?**
R : Il est stocké en session puis déplacé dans la requête au GET suivant et supprimé de la session (message flash).

**Q : Où se trouve la validation et pourquoi côté serveur ?**
R : `LivreValidator`, appelée dans `enregistrer()` avant tout appel au DAO. Le contrôle HTML du navigateur est contournable ; seul le serveur est fiable.

**Q : Que se passe-t-il si je saisis « abc » comme année ?**
R : `convertirAnnee` attrape la `NumberFormatException` et renvoie `null` → erreur « doit être un nombre entier » → réponse 400, formulaire réaffiché avec la saisie, le DAO n'est pas appelé.

**Q : Comment la recherche est-elle insensible à la casse ?**
R : Le DAO exécute `WHERE LOWER(l.titre) LIKE :terme OR LOWER(l.auteur) LIKE :terme` avec `terme = "%" + motCle.toLowerCase() + "%"`. Les `%` rendent la recherche partielle. C'est un paramètre nommé (`:terme`), donc **pas d'injection SQL** possible.

**Q : Où sont les transactions ?**
R : `LivreDao` est un EJB `@Stateless` : chaque méthode publique s'exécute dans une transaction JTA gérée par WildFly (commit à la fin, rollback si exception). La servlet n'a donc pas de `begin/commit`. L'`EntityManager` est aussi géré et fermé par le conteneur.

**Q : Pourquoi vérifier que le livre existe avant de le modifier ?**
R : `merge()` sur un id inexistant insère un nouveau livre. On veut au contraire signaler « Livre introuvable ».

**Q : Que se passe-t-il si quelqu'un appelle `?action=editer&id=abc` ?**
R : `lireId` renvoie `null` → « Livre introuvable. » au lieu d'une erreur 500.

**Q : Et une action inconnue ?**
R : Réponse 400 « Action inconnue ». 400 = erreur du client, 500 = erreur du serveur.

**Q : Comment gères-tu les accents ?**
R : `request.setCharacterEncoding("UTF-8")` avant de lire les paramètres ; JSP en `pageEncoding="UTF-8"` et `contentType=...charset=UTF-8` ; base en utf8mb4.

**Q : Comment te protèges-tu du XSS ?**
R : Les données affichées passent par `<c:out>` ou `fn:escapeXml`, qui transforment `<` en `&lt;` etc. Les messages produits par la servlet ne contiennent jamais de saisie utilisateur.

**Q : Pourquoi `@EJB` et pas `new LivreDao()` ?**
R : → §4.3. Avec `new`, pas d'injection de l'`EntityManager` ni de transaction.

**Q : Pourquoi le scope `provided` dans le pom ?**
R : WildFly fournit déjà les API Servlet/JSP/JPA/EJB/JSTL. Si on les embarquait dans le WAR, on aurait des conflits de classes. `provided` = utilisé pour compiler, pas copié dans `WEB-INF/lib`.

**Q : Que contient le WAR ?**
R : `WEB-INF/classes` (les `.class` + `META-INF/persistence.xml`), `WEB-INF/jsp` (vues), `css/`, `META-INF/MANIFEST.MF`. Vérifiable avec `jar tf target/bibliotheque.war`. Aucun JAR dans `WEB-INF/lib` (tout est fourni par le serveur ; le pilote JDBC est installé dans WildFly).

**Q : Pourquoi `javax` et pas `jakarta` ?**
R : Imposé par le sujet (Java EE 7/8, WildFly 13). `jakarta.*` est le nouveau nom des mêmes API depuis Jakarta EE 9 ; WildFly 27+ (dont 42) n'accepte plus `javax`.

**Q : Que se passe-t-il si la base est arrêtée ?**
R : Le DAO lève une exception (`EJBException`), la transaction est annulée et WildFly renvoie une page d'erreur 500. Aucune donnée partielle n'est écrite.
