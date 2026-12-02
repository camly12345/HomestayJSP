package filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import model.User;

/**
 * AuthFilter - Bộ lọc bảo vệ cửa ngõ (Centralized Security Gatekeeper)
 * Quản lý phân quyền tập trung cho toàn bộ ứng dụng Núi Homestay.
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = {"/*"})
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Khởi tạo Filter
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String path = req.getServletPath();
        String contextPath = req.getContextPath();

        // 1. Cho phép tài nguyên tĩnh (Static assets: css, js, images, fonts...) đi qua tự do
        if (path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/")
                || path.endsWith(".css") || path.endsWith(".js")
                || path.endsWith(".jpg") || path.endsWith(".jpeg")
                || path.endsWith(".png") || path.endsWith(".gif")
                || path.endsWith(".svg") || path.endsWith(".ico")
                || path.endsWith(".woff") || path.endsWith(".woff2") || path.endsWith(".ttf")) {
            chain.doFilter(request, response);
            return;
        }

        // 2. Cho phép các API công khai và Đăng xuất (Logout) đi qua tự do
        if (path.startsWith("/api/") || path.equals("/logout")) {
            chain.doFilter(request, response);
            return;
        }

        // Lấy thông tin tài khoản hiện tại từ Session
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("user") : null;

        // ==================== A. BẢO VỆ TRANG QUẢN TRỊ ADMIN (/admin) ====================
        if (path.startsWith("/admin")) {
            if (user == null || !user.isAdmin()) {
                res.sendRedirect(contextPath + "/login");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // ==================== B. BẢO VỆ TRANG LỄ TÂN (/reception) ====================
        if (path.startsWith("/reception")) {
            if (user == null) {
                res.sendRedirect(contextPath + "/login");
                return;
            }
            if (!user.isAdmin() && !user.isReceptionist()) {
                res.sendRedirect(contextPath + "/home");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // ==================== C. TRANG ĐĂNG NHẬP & ĐĂNG KÝ (/login, /register) ====================
        if (path.equals("/login") || path.equals("/register")) {
            if (user != null) {
                // Đã đăng nhập rồi thì chuyển hướng về đúng trang vai trò
                if (user.isAdmin()) {
                    res.sendRedirect(contextPath + "/admin");
                } else if (user.isReceptionist()) {
                    res.sendRedirect(contextPath + "/reception");
                } else {
                    res.sendRedirect(contextPath + "/home");
                }
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // ==================== D. TRANG KHÁCH HÀNG (/home, /rooms, /room-detail, /booking...) ====================
        // Ràng buộc Hướng B: Admin và Lễ tân KHÔNG được vào các trang khách hàng
        boolean isCustomerPage = path.equals("/") || path.equals("/home") || path.equals("/rooms")
                || path.equals("/room-detail") || path.equals("/booking")
                || path.equals("/booking-success") || path.equals("/history");

        if (isCustomerPage && user != null) {
            if (user.isAdmin()) {
                res.sendRedirect(contextPath + "/admin");
                return;
            } else if (user.isReceptionist()) {
                res.sendRedirect(contextPath + "/reception");
                return;
            }
        }

        // 3. Cho phép request hợp lệ tiếp tục đi vào Servlet tương ứng
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // Dọn dẹp tài nguyên
    }
}
