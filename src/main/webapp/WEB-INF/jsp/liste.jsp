<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>Bibliothèque NovaTech</title>
</head>
<body>
    <h1>Catalogue des livres</h1>

    <table>
        <thead>
            <tr>
                <th>Identifiant</th>
                <th>Titre</th>
                <th>Auteur</th>
                <th>Année</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach var="livre" items="${livres}">
                <tr>
                    <td><c:out value="${livre.id}" /></td>
                    <td><c:out value="${livre.titre}" /></td>
                    <td><c:out value="${livre.auteur}" /></td>
                    <td><c:out value="${livre.anneePublication}" /></td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
</body>
</html>