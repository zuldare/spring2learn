package com.spring2learn.box.mvc.before;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// @step:servlet
/** Before: a raw servlet. Routing, parsing, validation and the JSON are all done by hand. */
public class ClassesServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();                       // "/2" → routing by hand
        long id;
        try {
            id = Long.parseLong(path.substring(1));            // conversion by hand
        } catch (RuntimeException e) {
            resp.sendError(400, "bad id");                    // errors by hand
            return;
        }
        resp.setContentType("application/json");
        resp.getWriter().write("{\"id\":" + id + "}");         // JSON by hand
    }
}
// @end
