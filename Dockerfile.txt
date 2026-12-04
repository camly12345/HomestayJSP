# Dùng Tomcat 9 cho dự án dùng thư viện javax.servlet
# (Đổi thành tomcat:10.1-jdk17 nếu dự án của bạn dùng jakarta.servlet)
FROM tomcat:9.0-jdk17

# Xóa trang mặc định của Tomcat và đặt dự án của bạn làm trang chủ
RUN rm -rf /usr/local/tomcat/webapps/*
COPY app.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080
CMD ["catalina.sh", "run"]