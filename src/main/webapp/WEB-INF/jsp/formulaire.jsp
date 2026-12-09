<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>
        <c:choose>
            <c:when test="${not empty livre.id}">Modifier un livre</c:when>
            <c:otherwise>Ajouter un livre</c:otherwise>
        </c:choose>
        - Bibliotheque NovaTech
    </title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<div class="container">
    <header>
        <h1>Bibliotheque NovaTech</h1>
        <p class="subtitle">
            <c:choose>
                <c:when test="${not empty livre.id}">Modifier un livre</c:when>
                <c:otherwise>Ajouter un nouveau livre</c:otherwise>
            </c:choose>
        </p>
    </header>

    <!-- Erreurs de validation -->
    <c:if test="${not empty erreurs}">
        <div class="alert alert-error">
            <strong>Veuillez corriger les erreurs suivantes :</strong>
            <ul>
                <c:forEach var="e" items="${erreurs}">
                    <li><c:out value="${e}"/></li>
                </c:forEach>
            </ul>
        </div>
    </c:if>

    <form action="${pageContext.request.contextPath}/livres"
          method="post" class="form-livre" novalidate>
        <!-- Action : ajouter ou modifier -->
        <c:choose>
            <c:when test="${not empty livre.id}">
                <input type="hidden" name="action" value="modifier">
                <input type="hidden" name="id" value="${livre.id}">
            </c:when>
            <c:otherwise>
                <input type="hidden" name="action" value="ajouter">
            </c:otherwise>
        </c:choose>

        <div class="form-group">
            <label for="titre">Titre <span class="required">*</span></label>
            <input type="text" id="titre" name="titre"
                   value="${fn:escapeXml(livre.titre)}"
                   maxlength="100" placeholder="Titre de l'ouvrage" required>
            <span class="hint">100 caracteres maximum</span>
        </div>

        <div class="form-group">
            <label for="auteur">Auteur <span class="required">*</span></label>
            <input type="text" id="auteur" name="auteur"
                   value="${fn:escapeXml(livre.auteur)}"
                   maxlength="60" placeholder="Nom de l'auteur" required>
            <span class="hint">60 caracteres maximum</span>
        </div>

        <div class="form-group">
            <label for="anneePublication">Annee de publication <span class="required">*</span></label>
            <input type="text" inputmode="numeric" id="anneePublication"
                   name="anneePublication"
                   value="${fn:escapeXml(not empty anneeSaisie ? anneeSaisie : livre.anneePublication)}"
                   placeholder="ex: 2024" required>
            <span class="hint">Nombre entier obligatoire</span>
        </div>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">
                <c:choose>
                    <c:when test="${not empty livre.id}">Enregistrer les modifications</c:when>
                    <c:otherwise>Ajouter le livre</c:otherwise>
                </c:choose>
            </button>
            <a href="${pageContext.request.contextPath}/livres"
               class="btn btn-secondary">Annuler</a>
        </div>
    </form>
</div>

</body>
</html>