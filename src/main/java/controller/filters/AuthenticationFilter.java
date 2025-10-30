package controller.filters;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebFilter("/*")
public class AuthenticationFilter implements Filter {

    @Override
    public void destroy() {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);

        String uri = req.getRequestURI();

        // 1. Check session status
        boolean isLoggedIn = session != null && session.getAttribute("email") != null;
        boolean isAdmin = session != null && session.getAttribute("Adminemail") != null;

        // 2. Define all public pages, servlets, and assets
        // Anyone (guest or logged in) can access these.
        boolean isPublicResource = uri.endsWith(".css") || uri.endsWith(".js")
                || uri.endsWith(".png") || uri.endsWith(".jpg") || uri.endsWith(".jpeg")
                || uri.endsWith("login.jsp") || uri.endsWith("signup.jsp")
                || uri.endsWith("home.jsp") || uri.endsWith("productDetails.jsp")
                || uri.endsWith("aboutUs.jsp") || uri.endsWith("search.jsp")
                || uri.endsWith("LoginServlet") || uri.endsWith("SignupServlet")
                || uri.endsWith("UserProductServlet") // Servlet to display products on home
                || uri.endsWith("SearchServlet") || uri.endsWith("ContactUsServlet")
                || uri.equals(req.getContextPath() + "/"); // Allow root path

        // 3. Define admin-only pages
        // Only admins can access these.
        boolean isAdminResource = uri.endsWith("admin.jsp") || uri.endsWith("CrudServlet")
                || uri.endsWith("GetUsers") || uri.endsWith("addProduct.jsp")
                || uri.endsWith("singleRegisterUser.jsp") || uri.endsWith("editProduct.jsp")
                || uri.endsWith("adminOrder.jsp") || uri.endsWith("AdminOrder")
                || uri.endsWith("CrudUserServlet") || uri.endsWith("AllContacts")
                || uri.endsWith("ProductsServlet"); // Assuming this is for admin product management

        // 4. Define user-only pages
        // Only logged-in USERS (not admins) can access these.
        boolean isUserResource = uri.endsWith("CartServlet") || uri.endsWith("OrderServlet")
                || uri.endsWith("cart.jsp") || uri.endsWith("order.jsp");

        // --- LOGIC EXECUTION ---

        // 4.1. Allow all public resources
        if (isPublicResource) {
            chain.doFilter(request, response);
            return;
        }

        // 4.2. Handle Admin Resources
        if (isAdminResource) {
            if (isAdmin) {
                chain.doFilter(request, response); // Admin is allowed
            } else {
                // Not an admin, send to login (or home if they are a user)
                res.sendRedirect(req.getContextPath() + (isLoggedIn ? "/pages/home.jsp" : "/pages/login.jsp"));
            }
            return;
        }

        // 4.3. Handle User Resources
        if (isUserResource) {
            if (isLoggedIn) {
                chain.doFilter(request, response); // User is allowed
            } else if (isAdmin) {
                // Admin is logged in but trying to access user-only page
                res.sendRedirect(req.getContextPath() + "/pages/admin.jsp");
            } else {
                // Guest is trying to access user-only page
                res.sendRedirect(req.getContextPath() + "/pages/login.jsp");
            }
            return;
        }

        // 4.4. Handle all other restricted pages (if any)
        // If not public, not admin, and not user, it's restricted.
        if (!isLoggedIn && !isAdmin) {
            res.sendRedirect(req.getContextPath() + "/pages/login.jsp");
            return;
        }

        // 4.5. Final fallback (allows access to any other page if logged in)
        chain.doFilter(request, response);
    }

    @Override
    public void init(FilterConfig arg0) throws ServletException {
    }
}