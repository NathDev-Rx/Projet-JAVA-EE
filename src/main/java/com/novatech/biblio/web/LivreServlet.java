package com.novatech.biblio.web;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import com.novatech.biblio.model.Livre;

@WebServlet("/livres")
public class LivreServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
    	List<Livre> livres = new ArrayList<>();
    	livres.add(new Livre(1, "Les Misérables", "Victor Hugo", 1862));
    	livres.add(new Livre(2, "L'Étranger", "Albert Camus", 1942));
    	livres.add(new Livre(3, "Une si longue lettre", "Mariama Bâ", 1979));

    	request.setAttribute("livres", livres);
    	request.getRequestDispatcher("/WEB-INF/jsp/liste.jsp")
    	       .forward(request, response);
    }
}