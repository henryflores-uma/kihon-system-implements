package com.sunkku.sistema.kihonsystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
// import jakarta.annotation.PostConstruct;

@Configuration
public class SupabaseConfig {

    @Value("${supabase.project-url}")
    private String url;

    @Value("${SUNKU_SUPABASE_SECRET_KEY}")
    private String secretKey;

    public String getUrl() {
        return url;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public String getProjectUrl() {
        return url;
    }
}