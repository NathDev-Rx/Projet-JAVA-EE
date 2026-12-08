package com.novatech.biblio.web;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/livres")
public class LivreServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
    	request.setAttribute("message", "La Servlet a préparé cette réponse.");
    	request.getRequestDispatcher("/WEB-INF/jsp/liste.jsp")
    	       .forward(request, response);
    }
}