package com.medicare.hospital.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConfigurationProperties(prefix = "medicare")
public class AppProperties {

    private String timezone = "Asia/Kolkata";
    private List<String> allowedOrigins = List.of("http://localhost:8080", "http://127.0.0.1:8080");
    private Bootstrap bootstrap = new Bootstrap();

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public List<String> getAllowedOrigins() { return allowedOrigins; }
    public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }

    public Bootstrap getBootstrap() { return bootstrap; }
    public void setBootstrap(Bootstrap bootstrap) { this.bootstrap = bootstrap; }

    public static class Bootstrap {
        private String adminEmail = "admin.medicenter@gmail.com";
        private String adminPassword;
        private String adminName = "Dr. Rajesh Krishnan";
        private String adminPhone = "+91 98400 10001";
        private boolean seedDemoData = true;

        public String getAdminEmail() { return adminEmail; }
        public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }

        public String getAdminPassword() { return adminPassword; }
        public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }

        public String getAdminName() { return adminName; }
        public void setAdminName(String adminName) { this.adminName = adminName; }

        public String getAdminPhone() { return adminPhone; }
        public void setAdminPhone(String adminPhone) { this.adminPhone = adminPhone; }

        public boolean isSeedDemoData() { return seedDemoData; }
        public void setSeedDemoData(boolean seedDemoData) { this.seedDemoData = seedDemoData; }
    }
}
