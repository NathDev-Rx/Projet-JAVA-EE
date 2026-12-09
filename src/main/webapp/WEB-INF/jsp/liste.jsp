<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Catalogue - Bibliotheque NovaTech</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<div class="container">
    <header>
        <h1>Bibliotheque NovaTech</h1>
        <p class="subtitle">Catalogue des ouvrages</p>
    </header>

    <!-- Messages de succes -->
    <c:if test="${not empty message}">
        <div class="alert alert-success"><c:out value="${message}"/></div>
    </c:if>

    <!-- Messages d'erreur -->
    <c:if test="${not empty erreur}">
        <div class="alert alert-error"><c:out value="${erreur}"/></div>
    </c:if>

    <!-- Barre de recherche -->
    <div class="search-bar">
        <form action="${pageContext.request.contextPath}/livres" method="get">
            <input type="hidden" name="action" value="rechercher">
            <input type="text" name="motCle" value="${fn:escapeXml(motCle)}"
                   placeholder="Rechercher par titre ou auteur..."
                   class="search-input">
            <button type="submit" class="btn btn-search">Rechercher</button>
            <c:if test="${not empty motCle}">
                <a href="${pageContext.request.contextPath}/livres"
                   class="btn btn-secondary">Tout afficher</a>
            </c:if>
        </form>
    </div>

    <!-- Bouton Ajouter -->
    <div class="actions-top">
        <a href="${pageContext.request.contextPath}/livres?action=nouveau"
           class="btn btn-primary">
            + Ajouter un livre
        </a>
    </div>

    <!-- Tableau du catalogue -->
    <c:choose>
        <c:when test="${empty livres}">
            <div class="empty-state">
                <p>Aucun livre trouve.</p>
                <c:if test="${not empty motCle}">
                    <p>Essayez avec un autre mot-cle ou
                       <a href="${pageContext.request.contextPath}/livres">
                           affichez tout le catalogue
                       </a>.
                    </p>
                </c:if>
            </div>
        </c:when>
        <c:otherwise>
            <table class="table-catalogue">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Titre</th>
                        <th>Auteur</th>
                        <th>Annee</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="livre" items="${livres}">
                        <tr>
                            <td class="col-id"><c:out value="${livre.id}"/></td>
                            <td><c:out value="${livre.titre}"/></td>
                            <td><c:out value="${livre.auteur}"/></td>
                            <td class="col-annee">
                                <c:out value="${livre.anneePublication}"/>
                            </td>
                            <td class="col-actions">
                                <a href="${pageContext.request.contextPath}/livres?action=editer&amp;id=${livre.id}"
                                   class="btn btn-small btn-edit">Modifier</a>
                                <form action="${pageContext.request.contextPath}/livres"
                                      method="post"
                                      style="display:inline"
                                      onsubmit="return confirm('Supprimer ce livre ?');">
                                    <input type="hidden" name="action" value="supprimer">
                                    <input type="hidden" name="id" value="${livre.id}">
                                    <button type="submit"
                                            class="btn btn-small btn-delete">
                                        Supprimer
                                    </button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
            <p class="count"><c:out value="${livres.size()}"/> livre(s) affiche(s)</p>
        </c:otherwise>
    </c:choose>
</div>

</body>
</html>